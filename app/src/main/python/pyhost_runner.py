import ast
import builtins
from collections.abc import MutableMapping
import ctypes
import importlib.abc
import importlib.machinery
import importlib.metadata
import importlib.util
import io
import json
import os
import platform
import re
import runpy
import shutil
import socket
import sys
import tempfile
import threading
import time
import traceback
import urllib.error
import urllib.request
import zipfile
from datetime import datetime

_MAX_LOG_BYTES = 2 * 1024 * 1024  # 2 MB auto-rotation per project
_PKG_DIR_NAME = ".pyhost_pkgs"
_MANIFEST_NAME = "pyhost_manifest.json"

_thread_ctx = threading.local()
_lock = threading.RLock()
_import_lock = threading.RLock()
_log_dir = ""
_callback = None
_projects = {}  # project_id -> _ProjectRecord
_port_claims = {}  # port -> project_id
_orig_stdout = sys.stdout
_orig_stderr = sys.stderr
_orig_environ = dict(os.environ)
_orig_getcwd = os.getcwd
_orig_argv = list(sys.argv)
_orig_import = builtins.__import__
_isolation_installed = False


class _ProjectRecord:
    def __init__(self, project_id, project_dir, entry_file, env_dict, args_list, assigned_port=0):
        self.project_id = project_id
        self.project_dir = os.path.abspath(project_dir)
        self.pkgs_dir = os.path.join(self.project_dir, _PKG_DIR_NAME)
        self.entry_file = entry_file
        self.env_dict = dict(env_dict)
        self.args_list = list(args_list)
        self.assigned_port = int(assigned_port or 0)
        self.stop_event = threading.Event()
        self.thread = None
        self.started_at = time.time()
        self.line_count = 0
        self.error_count = 0
        self.exit_code = None
        self.private_modules = {}  # module_name -> module object isolated per project


class _IsolatedEnviron(MutableMapping):
    """Per-project isolated os.environ proxy so concurrent projects never leak or overwrite env vars."""

    def __init__(self, base_env):
        self._base = dict(base_env)

    def _active_map(self):
        rec = getattr(_thread_ctx, "record", None)
        return rec.env_dict if rec is not None else self._base

    def encodekey(self, key):
        return key.decode("utf-8", "surrogateescape") if isinstance(key, (bytes, bytearray)) else str(key)

    def encodevalue(self, value):
        return value.decode("utf-8", "surrogateescape") if isinstance(value, (bytes, bytearray)) else str(value)

    def __getitem__(self, key):
        return self._active_map()[self.encodekey(key)]

    def __setitem__(self, key, value):
        self._active_map()[self.encodekey(key)] = self.encodevalue(value)

    def __delitem__(self, key):
        del self._active_map()[self.encodekey(key)]

    def __iter__(self):
        return iter(list(self._active_map().keys()))

    def __len__(self):
        return len(self._active_map())

    def __contains__(self, key):
        try:
            return self.encodekey(key) in self._active_map()
        except Exception:
            return False

    def copy(self):
        return dict(self._active_map())

    def __repr__(self):
        return repr(self._active_map())


class _IsolatedArgv(list):
    """Per-project isolated sys.argv proxy delegating all common list operations safely."""

    def _current(self):
        rec = getattr(_thread_ctx, "record", None)
        return rec.args_list if rec is not None else _orig_argv

    def __getitem__(self, idx):
        return self._current()[idx]

    def __setitem__(self, idx, value):
        self._current()[idx] = value

    def __delitem__(self, idx):
        del self._current()[idx]

    def __len__(self):
        return len(self._current())

    def __bool__(self):
        return bool(self._current())

    def __iter__(self):
        return iter(list(self._current()))

    def __contains__(self, item):
        return item in self._current()

    def __eq__(self, other):
        return self._current() == other

    def __add__(self, other):
        return list(self._current()) + list(other)

    def copy(self):
        return list(self._current())

    def append(self, item):
        self._current().append(item)

    def extend(self, items):
        self._current().extend(items)

    def insert(self, index, item):
        self._current().insert(index, item)

    def pop(self, index=-1):
        return self._current().pop(index)

    def clear(self):
        self._current().clear()

    def __str__(self):
        return str(self._current())

    def __repr__(self):
        return repr(self._current())


def _isolated_getcwd():
    rec = getattr(_thread_ctx, "record", None)
    if rec is not None and os.path.isdir(rec.project_dir):
        return rec.project_dir
    return _orig_getcwd()


def _find_in_dir(search_dirs, fullname):
    """Look for a Python module or package inside project-private directories only."""
    parts = fullname.split(".")
    rel_base = os.path.join(*parts)
    for base in search_dirs:
        if not base or not os.path.isdir(base):
            continue
        pkg_init = os.path.join(base, rel_base, "__init__.py")
        if os.path.isfile(pkg_init):
            return pkg_init, True
        mod_file = os.path.join(base, rel_base + ".py")
        if os.path.isfile(mod_file):
            return mod_file, False
    return None, False


def _load_private_module(rec, fullname, file_path, is_pkg, globals_ref):
    with _import_lock:
        if fullname in rec.private_modules:
            return rec.private_modules[fullname]

        # Ensure parent package exists privately if dotted import
        if "." in fullname:
            parent_name = fullname.rsplit(".", 1)[0]
            if parent_name not in rec.private_modules:
                p_path, p_is_pkg = _find_in_dir([rec.project_dir, rec.pkgs_dir], parent_name)
                if p_path is not None:
                    _load_private_module(rec, parent_name, p_path, p_is_pkg, globals_ref)

        spec = importlib.util.spec_from_file_location(
            fullname,
            file_path,
            submodule_search_locations=[os.path.dirname(file_path)] if is_pkg else None,
        )
        if spec is None or spec.loader is None:
            raise ImportError(f"Cannot create spec for isolated module {fullname}")
        module = importlib.util.module_from_spec(spec)
        module.__package__ = fullname if is_pkg else fullname.rpartition(".")[0]
        rec.private_modules[fullname] = module

        # Temporarily bind in sys.modules during exec so dataclasses/typing/namedtuple/sys.modules[__name__] work safely
        had_prev = fullname in sys.modules
        prev_mod = sys.modules.get(fullname)
        sys.modules[fullname] = module
        try:
            spec.loader.exec_module(module)
        except Exception:
            rec.private_modules.pop(fullname, None)
            raise
        finally:
            if had_prev:
                sys.modules[fullname] = prev_mod
            else:
                sys.modules.pop(fullname, None)
        return module


def _isolated_import(name, globals=None, locals=None, fromlist=(), level=0):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None:
        return _orig_import(name, globals, locals, fromlist, level)

    # Resolve relative import name if needed
    full_name = name
    if level > 0 and globals is not None:
        pkg = globals.get("__package__") or ""
        if not pkg:
            mod_name = globals.get("__name__", "")
            pkg = mod_name.rpartition(".")[0]
        parts = pkg.split(".") if pkg else []
        if level - 1 <= len(parts):
            prefix = ".".join(parts[: len(parts) - (level - 1)])
            full_name = f"{prefix}.{name}" if (prefix and name) else (prefix or name)

    # Check if already cached privately for this project
    if full_name in rec.private_modules:
        mod = rec.private_modules[full_name]
        if fromlist:
            for item in fromlist:
                if item == "*":
                    continue
                if not hasattr(mod, item):
                    sub_full = f"{full_name}.{item}"
                    sub_path, sub_pkg = _find_in_dir([rec.project_dir, rec.pkgs_dir], sub_full)
                    if sub_path:
                        sub_mod = _load_private_module(rec, sub_full, sub_path, sub_pkg, globals)
                        setattr(mod, item, sub_mod)
            return mod
        top = full_name.split(".", 1)[0]
        return rec.private_modules.get(top, mod)

    # Check if exists inside THIS project's folder or private .pyhost_pkgs/
    top_name = full_name.split(".", 1)[0]
    top_path, top_is_pkg = _find_in_dir([rec.project_dir, rec.pkgs_dir], top_name)
    if top_path is not None:
        top_mod = _load_private_module(rec, top_name, top_path, top_is_pkg, globals)
        if full_name != top_name:
            target_path, target_is_pkg = _find_in_dir([rec.project_dir, rec.pkgs_dir], full_name)
            if target_path is None:
                raise ModuleNotFoundError(f"No module named '{full_name}'", name=full_name)
            # Load intermediate packages
            parts = full_name.split(".")
            cur_name = parts[0]
            cur_mod = top_mod
            for p in parts[1:]:
                nxt = f"{cur_name}.{p}"
                n_path, n_is_pkg = _find_in_dir([rec.project_dir, rec.pkgs_dir], nxt)
                if n_path is None:
                    raise ModuleNotFoundError(f"No module named '{nxt}'", name=nxt)
                nxt_mod = _load_private_module(rec, nxt, n_path, n_is_pkg, globals)
                setattr(cur_mod, p, nxt_mod)
                cur_name = nxt
                cur_mod = nxt_mod
            target_mod = cur_mod
        else:
            target_mod = top_mod

        if fromlist:
            for item in fromlist:
                if item == "*":
                    continue
                if not hasattr(target_mod, item):
                    sub_full = f"{full_name}.{item}"
                    sub_path, sub_pkg = _find_in_dir([rec.project_dir, rec.pkgs_dir], sub_full)
                    if sub_path:
                        sub_mod = _load_private_module(rec, sub_full, sub_path, sub_pkg, globals)
                        setattr(target_mod, item, sub_mod)
            return target_mod
        return top_mod

    # Fall back to global stdlib & pre-bundled Chaquopy libraries
    return _orig_import(name, globals, locals, fromlist, level)


def _timestamp():
    return datetime.now().strftime("%H:%M:%S")


def _emit_log(project_id, text, is_error=False):
    if not text:
        return
    ts = _timestamp()
    with _lock:
        rec = _projects.get(project_id)
        if rec is not None:
            rec.line_count += 1
            if is_error:
                rec.error_count += 1
        if _log_dir:
            try:
                os.makedirs(_log_dir, exist_ok=True)
                log_path = os.path.join(_log_dir, f"{project_id}.log")
                if os.path.exists(log_path) and os.path.getsize(log_path) > _MAX_LOG_BYTES:
                    backup = log_path + ".old"
                    try:
                        if os.path.exists(backup):
                            os.remove(backup)
                        os.rename(log_path, backup)
                    except OSError:
                        pass
                prefix = "[ERR]" if is_error else "[OUT]"
                with open(log_path, "a", encoding="utf-8", errors="replace") as f:
                    f.write(f"{ts} {prefix} {text}\n")
            except Exception:
                pass
    cb = _callback
    if cb is not None:
        try:
            cb.onLog(project_id, f"[{ts}] {text}", bool(is_error))
        except Exception:
            pass


def _emit_status(project_id, state, exit_code=0, message=""):
    cb = _callback
    if cb is not None:
        try:
            cb.onStatusChange(project_id, state, int(exit_code), str(message))
        except Exception:
            pass


class _RoutedStream(io.TextIOBase):
    def __init__(self, orig_stream, is_error):
        self._orig = orig_stream
        self._is_error = is_error

    def write(self, s):
        if not s:
            return 0
        text = s.decode("utf-8", "replace") if isinstance(s, (bytes, bytearray)) else str(s)
        rec = getattr(_thread_ctx, "record", None)
        if rec is not None:
            attr = "line_buf_err" if self._is_error else "line_buf_out"
            buf = getattr(_thread_ctx, attr, "")
            buf += text
            while "\n" in buf:
                line, buf = buf.split("\n", 1)
                _emit_log(rec.project_id, line.rstrip("\r"), self._is_error)
            setattr(_thread_ctx, attr, buf)
            return len(text)
        try:
            if self._orig is not None:
                return self._orig.write(text)
        except Exception:
            pass
        return len(text)

    def flush(self):
        rec = getattr(_thread_ctx, "record", None)
        if rec is not None:
            attr = "line_buf_err" if self._is_error else "line_buf_out"
            buf = getattr(_thread_ctx, attr, "")
            if buf:
                _emit_log(rec.project_id, buf.rstrip("\r"), self._is_error)
                setattr(_thread_ctx, attr, "")
        try:
            if self._orig is not None:
                self._orig.flush()
        except Exception:
            pass

    @property
    def encoding(self):
        return "utf-8"

    def isatty(self):
        return False

    def writable(self):
        return True

    def readable(self):
        return False

    def seekable(self):
        return False


def init_engine(log_dir, callback):
    global _log_dir, _callback, _isolation_installed
    with _lock:
        _log_dir = str(log_dir)
        os.makedirs(_log_dir, exist_ok=True)
        _callback = callback
        if not _isolation_installed:
            sys.stdout = _RoutedStream(_orig_stdout, False)
            sys.stderr = _RoutedStream(_orig_stderr, True)
            os.environ = _IsolatedEnviron(_orig_environ)
            os.getcwd = _isolated_getcwd
            sys.argv = _IsolatedArgv(_orig_argv)
            builtins.__import__ = _isolated_import
            builtins.pyhost_get_stop_event = lambda: (
                getattr(_thread_ctx, "record", None).stop_event
                if getattr(_thread_ctx, "record", None) is not None
                else threading.Event()
            )
            _isolation_installed = True
    return get_runtime_info_json()


def _parse_dotenv(project_dir):
    env_map = {}
    dotenv_path = os.path.join(project_dir, ".env")
    if os.path.isfile(dotenv_path):
        try:
            with open(dotenv_path, "r", encoding="utf-8", errors="replace") as f:
                for raw in f:
                    line = raw.strip()
                    if not line or line.startswith("#") or "=" not in line:
                        continue
                    k, v = line.split("=", 1)
                    k = k.strip()
                    v = v.strip().strip('"').strip("'")
                    if k:
                        env_map[k] = v
        except Exception as exc:
            return env_map, str(exc)
    return env_map, None


def _run_project_thread(rec):
    pid = rec.project_id
    _thread_ctx.record = rec
    _thread_ctx.line_buf_out = ""
    _thread_ctx.line_buf_err = ""

    entry_abs = os.path.abspath(os.path.join(rec.project_dir, rec.entry_file))

    try:
        if not os.path.isfile(entry_abs):
            _emit_log(pid, f"خطأ: ملف التشغيل غير موجود: {rec.entry_file}", True)
            rec.exit_code = 2
            _emit_status(pid, "ERROR", 2, f"Missing entry file: {rec.entry_file}")
            return

        _emit_log(
            pid,
            f"=== تشغيل معزول | {rec.entry_file} | Python {platform.python_version()} | TID={threading.get_ident()}"
            + (f" | Port={rec.assigned_port}" if rec.assigned_port > 0 else "")
            + " ===",
            False,
        )
        _emit_status(pid, "RUNNING", 0, "Started")

        init_globals = {
            "pyhost_stop_event": rec.stop_event,
            "PYHOST_PROJECT_ID": pid,
            "PYHOST_PROJECT_DIR": rec.project_dir,
            "PYHOST_PORT": rec.assigned_port,
        }
        runpy.run_path(entry_abs, init_globals=init_globals, run_name="__main__")

        sys.stdout.flush()
        sys.stderr.flush()
        rec.exit_code = 0
        _emit_log(pid, "=== انتهى التنفيذ بنجاح (exit code: 0) ===", False)
        _emit_status(pid, "STOPPED", 0, "Completed")

    except SystemExit as e:
        sys.stdout.flush()
        sys.stderr.flush()
        code = e.code if isinstance(e.code, int) else (0 if e.code is None else 1)
        rec.exit_code = code
        if rec.stop_event.is_set():
            _emit_log(pid, "=== تم إيقاف المشروع المعزول بنظافة ===", False)
            _emit_status(pid, "STOPPED", 0, "Stopped by user")
        else:
            _emit_log(pid, f"=== انتهى السكربت (SystemExit: {e.code}) ===", code != 0)
            _emit_status(pid, "STOPPED" if code == 0 else "ERROR", code, f"SystemExit({e.code})")

    except KeyboardInterrupt:
        sys.stdout.flush()
        sys.stderr.flush()
        rec.exit_code = 130
        _emit_log(pid, "=== تم إيقاف العملية (KeyboardInterrupt) ===", False)
        _emit_status(pid, "STOPPED", 130, "Interrupted")

    except BaseException:
        sys.stdout.flush()
        sys.stderr.flush()
        tb = traceback.format_exc()
        for line in tb.splitlines():
            _emit_log(pid, line, True)
        rec.exit_code = 1
        _emit_status(pid, "ERROR", 1, "Runtime exception")

    finally:
        rec.private_modules.clear()
        with _lock:
            if rec.assigned_port > 0 and _port_claims.get(rec.assigned_port) == pid:
                del _port_claims[rec.assigned_port]
            current = _projects.get(pid)
            if current is rec:
                del _projects[pid]
        _thread_ctx.record = None


def _allocate_port_locked(project_id, preferred_port):
    if preferred_port <= 0:
        return 0
    candidate = int(preferred_port)
    for offset in range(100):
        port = candidate + offset
        if port > 65500:
            break
        owner = _port_claims.get(port)
        if owner is not None and owner != project_id:
            continue
        try:
            with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
                s.bind(("127.0.0.1", port))
            _port_claims[port] = project_id
            return port
        except OSError:
            continue
    # Fallback OS-assigned ephemeral free port
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        port = s.getsockname()[1]
    _port_claims[port] = project_id
    return port


def start_project(project_id, project_dir, entry_file, args_json="[]", env_json="{}", preferred_port=0):
    pid = str(project_id)
    with _lock:
        existing = _projects.get(pid)
        if existing is not None and existing.thread is not None and existing.thread.is_alive():
            return json.dumps({"ok": False, "error": "المشروع يعمل بالفعل"})

        try:
            args_list = json.loads(args_json) if args_json else []
            if not isinstance(args_list, list):
                args_list = []
        except Exception:
            args_list = []

        try:
            user_env = json.loads(env_json) if env_json else {}
            if not isinstance(user_env, dict):
                user_env = {}
        except Exception:
            user_env = {}

        dotenv_vars, dotenv_err = _parse_dotenv(str(project_dir))
        if dotenv_err:
            _emit_log(pid, f"تحذير أثناء قراءة ملف .env: {dotenv_err}", True)

        assigned_port = _allocate_port_locked(pid, int(preferred_port or 0))
        merged_env = dict(_orig_environ)
        merged_env.update(dotenv_vars)
        merged_env.update({str(k): str(v) for k, v in user_env.items()})
        merged_env["PYHOST_PROJECT_ID"] = pid
        merged_env["PYHOST_PROJECT_DIR"] = os.path.abspath(str(project_dir))
        merged_env["PYTHONUNBUFFERED"] = "1"
        if assigned_port > 0:
            merged_env["PORT"] = str(assigned_port)
            merged_env.setdefault("HOST", "127.0.0.1")

        entry_abs = os.path.abspath(os.path.join(str(project_dir), str(entry_file)))
        full_argv = [entry_abs] + [str(a) for a in args_list]

        rec = _ProjectRecord(pid, str(project_dir), str(entry_file), merged_env, full_argv, assigned_port)
        os.makedirs(rec.pkgs_dir, exist_ok=True)
        t = threading.Thread(
            target=_run_project_thread,
            args=(rec,),
            name=f"PyIso-{pid[:8]}",
            daemon=True,
        )
        rec.thread = t
        _projects[pid] = rec
        t.start()
        return json.dumps({"ok": True, "threadId": t.ident or 0, "assignedPort": assigned_port})


def _inject_exception(thread_obj, exc_type):
    if thread_obj is None or not thread_obj.is_alive():
        return False
    tid = thread_obj.ident
    if tid is None:
        return False
    try:
        func = ctypes.pythonapi.PyThreadState_SetAsyncExc
        func.argtypes = [ctypes.c_ulong, ctypes.py_object]
        func.restype = ctypes.c_int
        res = func(ctypes.c_ulong(tid), ctypes.py_object(exc_type))
        if res == 0:
            return False
        if res > 1:
            func(ctypes.c_ulong(tid), ctypes.py_object(None))
            return False
        return True
    except Exception:
        return False


def stop_project(project_id):
    pid = str(project_id)
    with _lock:
        rec = _projects.get(pid)
        if rec is None:
            return json.dumps({"ok": True, "wasRunning": False})
        rec.stop_event.set()
        t = rec.thread

    _inject_exception(t, SystemExit)
    if t is not None:
        t.join(timeout=1.5)
        if t.is_alive():
            _inject_exception(t, KeyboardInterrupt)
            t.join(timeout=0.8)

    with _lock:
        if rec.assigned_port > 0 and _port_claims.get(rec.assigned_port) == pid:
            del _port_claims[rec.assigned_port]
        if pid in _projects and (_projects[pid].thread is None or not _projects[pid].thread.is_alive()):
            del _projects[pid]
    return json.dumps({"ok": True, "wasRunning": True})


def stop_all_projects():
    with _lock:
        ids = list(_projects.keys())
    for pid in ids:
        stop_project(pid)
    return json.dumps({"stopped": len(ids)})


def is_running(project_id):
    with _lock:
        rec = _projects.get(str(project_id))
        return bool(rec is not None and rec.thread is not None and rec.thread.is_alive())


def get_running_ids_json():
    with _lock:
        active = [
            {
                "id": pid,
                "startedAt": int(rec.started_at * 1000),
                "entryFile": rec.entry_file,
                "lineCount": rec.line_count,
                "errorCount": rec.error_count,
                "assignedPort": rec.assigned_port,
                "threadId": rec.thread.ident if rec.thread else 0,
            }
            for pid, rec in _projects.items()
            if rec.thread is not None and rec.thread.is_alive()
        ]
    return json.dumps(active)


def get_runtime_info_json():
    pkgs = []
    try:
        for dist in sorted(
            importlib.metadata.distributions(),
            key=lambda d: (d.metadata.get("Name") or "").lower(),
        ):
            name = dist.metadata.get("Name") or ""
            ver = dist.version or ""
            if name:
                pkgs.append({"name": name, "version": ver})
    except Exception:
        pass

    info = {
        "pythonVersion": platform.python_version(),
        "implementation": platform.python_implementation(),
        "machine": platform.machine(),
        "platform": sys.platform,
        "cpuCount": os.cpu_count() or 1,
        "packages": pkgs,
        "activeThreads": threading.active_count(),
        "claimedPorts": list(_port_claims.keys()),
    }
    return json.dumps(info)


# ============================================================
# Per-Project Isolated Pure-Python PyPI Package Installer
# ============================================================

def _normalize_pkg_name(name):
    return re.sub(r"[-_.]+", "-", name.strip()).lower()


def _parse_req_name(req_str):
    if not req_str:
        return ""
    if ";" in req_str:
        base, marker = req_str.split(";", 1)
        if "extra" in marker:
            return ""
        # Skip platform markers that don't match linux/android
        if "win32" in marker or "darwin" in marker or "sys_platform == 'win" in marker:
            return ""
        req_str = base
    m = re.match(r"^\s*([A-Za-z0-9][A-Za-z0-9._-]*)", req_str)
    return m.group(1) if m else ""


def _read_manifest(pkgs_dir):
    path = os.path.join(pkgs_dir, _MANIFEST_NAME)
    if os.path.isfile(path):
        try:
            with open(path, "r", encoding="utf-8") as f:
                data = json.load(f)
                if isinstance(data, dict):
                    return data
        except Exception:
            pass
    return {}


def _write_manifest(pkgs_dir, manifest):
    os.makedirs(pkgs_dir, exist_ok=True)
    path = os.path.join(pkgs_dir, _MANIFEST_NAME)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)


def _global_bundled_names():
    names = set()
    try:
        for dist in importlib.metadata.distributions():
            n = dist.metadata.get("Name")
            if n:
                names.add(_normalize_pkg_name(n))
    except Exception:
        pass
    return names


def list_project_packages_json(project_dir):
    pkgs_dir = os.path.join(os.path.abspath(str(project_dir)), _PKG_DIR_NAME)
    manifest = _read_manifest(pkgs_dir)
    result = [
        {
            "name": v.get("name", k),
            "version": v.get("version", ""),
            "summary": v.get("summary", ""),
            "filesCount": len(v.get("files", [])),
        }
        for k, v in sorted(manifest.items())
    ]
    return json.dumps(result)


def install_project_package_json(project_dir, pkg_spec):
    """
    Real PyPI pure-Python wheel installer isolated to ONE project's .pyhost_pkgs/ directory.
    Refuses native C/platform wheels cleanly (stays safe & Google Play DCL compliant).
    """
    pkgs_dir = os.path.join(os.path.abspath(str(project_dir)), _PKG_DIR_NAME)
    os.makedirs(pkgs_dir, exist_ok=True)
    manifest = _read_manifest(pkgs_dir)
    global_pkgs = _global_bundled_names()

    installed_summary = []
    skipped_native = []
    errors = []
    visited = set()

    def _install_one(raw_spec, depth=0):
        if depth > 2:
            return
        spec = raw_spec.strip()
        if not spec:
            return
        if "==" in spec:
            req_name, req_ver = spec.split("==", 1)
            req_name = req_name.strip()
            req_ver = req_ver.strip()
        else:
            req_name = _parse_req_name(spec)
            req_ver = ""
        if not req_name:
            return
        norm = _normalize_pkg_name(req_name)
        if norm in visited:
            return
        visited.add(norm)
        if depth > 0 and (norm in global_pkgs or norm in manifest):
            return

        url = (
            f"https://pypi.org/pypi/{req_name}/{req_ver}/json"
            if req_ver
            else f"https://pypi.org/pypi/{req_name}/json"
        )
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "PyHostVPS/2.0"})
            with urllib.request.urlopen(req, timeout=20) as resp:
                data = json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            errors.append(f"{req_name}: غير موجود على PyPI (HTTP {e.code})")
            return
        except Exception as e:
            errors.append(f"{req_name}: فشل الاتصال بـ PyPI ({e})")
            return

        info = data.get("info", {})
        actual_name = info.get("name", req_name)
        actual_ver = info.get("version", req_ver or "unknown")
        summary = info.get("summary", "") or ""
        urls = data.get("urls", [])

        # Pick pure-Python universal wheel ONLY (none-any.whl)
        chosen = None
        for u in urls:
            fn = u.get("filename", "")
            if fn.endswith("-none-any.whl"):
                if "py3-" in fn or "py2.py3-" in fn:
                    chosen = u
                    break
        if chosen is None:
            skipped_native.append(actual_name)
            return

        whl_url = chosen["url"]
        whl_name = chosen["filename"]
        tmp_path = None
        extracted_files = []
        try:
            with tempfile.NamedTemporaryFile(suffix=".whl", delete=False) as tf:
                tmp_path = tf.name
                dl_req = urllib.request.Request(whl_url, headers={"User-Agent": "PyHostVPS/2.0"})
                with urllib.request.urlopen(dl_req, timeout=30) as dl_resp:
                    shutil.copyfileobj(dl_resp, tf)

            pkgs_canon = os.path.realpath(pkgs_dir) + os.sep
            with zipfile.ZipFile(tmp_path, "r") as zf:
                for member in zf.namelist():
                    if member.endswith("/") or ".." in member:
                        continue
                    # Never extract native .so binaries from downloaded wheels
                    if member.endswith(".so") or ".so." in member or member.endswith(".pyd"):
                        continue
                    dest = os.path.realpath(os.path.join(pkgs_dir, member))
                    if not dest.startswith(pkgs_canon):
                        continue
                    os.makedirs(os.path.dirname(dest), exist_ok=True)
                    with zf.open(member) as src, open(dest, "wb") as out:
                        shutil.copyfileobj(src, out)
                    extracted_files.append(member)
        except Exception as e:
            errors.append(f"{actual_name}: تعذّر تحميل أو فك الحزمة ({e})")
            return
        finally:
            if tmp_path and os.path.exists(tmp_path):
                try:
                    os.remove(tmp_path)
                except OSError:
                    pass

        manifest[norm] = {
            "name": actual_name,
            "version": actual_ver,
            "summary": summary[:160],
            "wheel": whl_name,
            "files": extracted_files,
        }
        installed_summary.append(f"{actual_name}=={actual_ver}")

        # Install direct pure-Python dependencies
        requires = info.get("requires_dist") or []
        for dep in requires[:12]:
            dep_name = _parse_req_name(dep)
            if dep_name:
                _install_one(dep_name, depth + 1)

    _install_one(pkg_spec, 0)
    _write_manifest(pkgs_dir, manifest)

    if installed_summary:
        msg = "تم تثبيت: " + "، ".join(installed_summary)
        if skipped_native:
            msg += f" (تم تخطي حزم تتطلب ترجمة C: {', '.join(skipped_native)})"
        return json.dumps({"ok": True, "installed": installed_summary, "skippedNative": skipped_native, "message": msg})
    if skipped_native:
        return json.dumps({
            "ok": False,
            "skippedNative": skipped_native,
            "message": f"الحزمة ({', '.join(skipped_native)}) تحتوي على كود C/Native ولا يمكن تشغيلها كـ pure-Python على الهاتف. شغّلها على سيرفر VPS عبر SSH باستخدام pip3.",
        })
    return json.dumps({
        "ok": False,
        "message": " | ".join(errors) if errors else "تعذّر تثبيت الحزمة المطلوبة",
    })


def uninstall_project_package_json(project_dir, pkg_name):
    pkgs_dir = os.path.join(os.path.abspath(str(project_dir)), _PKG_DIR_NAME)
    manifest = _read_manifest(pkgs_dir)
    norm = _normalize_pkg_name(pkg_name)
    entry = manifest.pop(norm, None)
    if entry is None:
        return json.dumps({"ok": False, "message": "الحزمة غير موجودة في هذا المشروع"})
    removed = 0
    for rel in entry.get("files", []):
        fp = os.path.join(pkgs_dir, rel)
        if os.path.isfile(fp):
            try:
                os.remove(fp)
                removed += 1
            except OSError:
                pass
    _write_manifest(pkgs_dir, manifest)
    return json.dumps({"ok": True, "removed": removed, "message": f"تمت إزالة {entry.get('name', pkg_name)} من المشروع"})


def install_requirements_json(project_dir, project_id=""):
    """
    Parses requirements.txt inside project_dir and installs all pure-Python packages
    into that project's isolated .pyhost_pkgs/ directory, emitting live logs.
    """
    proj_abs = os.path.abspath(str(project_dir))
    req_path = os.path.join(proj_abs, "requirements.txt")
    if not os.path.isfile(req_path):
        return json.dumps({"ok": True, "found": False, "installed": [], "skippedNative": [], "message": "لا يوجد ملف requirements.txt"})

    global_pkgs = _global_bundled_names()
    specs = []
    try:
        with open(req_path, "r", encoding="utf-8", errors="replace") as f:
            for raw in f:
                line = raw.split("#", 1)[0].strip()
                if not line or line.startswith("-"):
                    continue
                pkg_name = _parse_req_name(line)
                if not pkg_name:
                    continue
                if _normalize_pkg_name(pkg_name) in global_pkgs:
                    if project_id:
                        _emit_log(str(project_id), f"✓ مكتبة مدمجة جاهزة: {pkg_name}", False)
                    continue
                specs.append(line)
    except Exception as e:
        return json.dumps({"ok": False, "found": True, "message": f"تعذّر قراءة requirements.txt: {e}"})

    all_installed = []
    all_skipped = []
    all_errors = []

    if project_id and specs:
        _emit_log(str(project_id), f"=== فحص وتثبيت {len(specs)} حزمة من requirements.txt (معزولة) ===", False)

    for spec in specs:
        if project_id:
            _emit_log(str(project_id), f"↓ تثبيت {spec}...", False)
        res = json.loads(install_project_package_json(proj_abs, spec))
        if res.get("ok"):
            inst = res.get("installed", [])
            all_installed.extend(inst)
            if project_id:
                _emit_log(str(project_id), f"✓ {res.get('message', '')}", False)
        else:
            skipped = res.get("skippedNative", [])
            if skipped:
                all_skipped.extend(skipped)
                if project_id:
                    _emit_log(str(project_id), f"⚠ تم تخطي حزمة Native (لـ VPS): {', '.join(skipped)}", True)
            else:
                msg = res.get("message", "فشل التثبيت")
                all_errors.append(msg)
                if project_id:
                    _emit_log(str(project_id), f"✗ {msg}", True)

    summary = f"تم تثبيت {len(all_installed)} حزمة"
    if all_skipped:
        summary += f" • تخطي {len(all_skipped)} حزمة Native"
    return json.dumps({
        "ok": True,
        "found": True,
        "installed": all_installed,
        "skippedNative": all_skipped,
        "errors": all_errors,
        "message": summary,
    })


def check_syntax_json(code):
    try:
        ast.parse(code or "")
        return json.dumps({"valid": True, "message": "الكود خالٍ من أخطاء الصياغة (Syntax OK)"})
    except SyntaxError as e:
        return json.dumps({
            "valid": False,
            "line": e.lineno or 1,
            "column": e.offset or 1,
            "message": f"خطأ في السطر {e.lineno or '?'}: {e.msg}",
        })


_repl_globals = {"__name__": "__console__", "__builtins__": builtins}


def run_repl_command(code):
    src = (code or "").strip()
    if not src:
        return json.dumps({"output": "", "isError": False})

    buf_out = io.StringIO()
    buf_err = io.StringIO()
    prev_out, prev_err = sys.stdout, sys.stderr
    prev_rec = getattr(_thread_ctx, "record", None)
    _thread_ctx.record = None
    is_error = False
    try:
        sys.stdout = buf_out
        sys.stderr = buf_err
        try:
            compiled = compile(src, "<console>", "eval")
            val = eval(compiled, _repl_globals)
            if val is not None:
                print(repr(val))
        except SyntaxError:
            compiled = compile(src, "<console>", "exec")
            exec(compiled, _repl_globals)
    except Exception:
        is_error = True
        traceback.print_exc(file=buf_err)
    finally:
        sys.stdout = prev_out
        sys.stderr = prev_err
        _thread_ctx.record = prev_rec

    out = buf_out.getvalue()
    err = buf_err.getvalue()
    combined = (out + ("\n" if out and err else "") + err).rstrip("\n")
    return json.dumps({"output": combined, "isError": is_error})


def get_free_port(preferred=8080):
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
            s.bind(("127.0.0.1", int(preferred)))
            return int(preferred)
    except OSError:
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
            s.bind(("127.0.0.1", 0))
            return s.getsockname()[1]
