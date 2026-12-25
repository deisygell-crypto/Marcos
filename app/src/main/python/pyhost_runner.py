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
import sqlite3
import sys
import tempfile
import threading
import time
import traceback
import urllib.error
import urllib.request
import weakref
import zipfile
from datetime import datetime

_MAX_LOG_BYTES = 2 * 1024 * 1024  # 2 MB auto-rotation per project
_MAX_CONCURRENT_PROJECTS = 15
_PKG_DIR_NAME = ".pyhost_pkgs"
_TMP_DIR_NAME = ".pyhost_tmp"
_DATA_DIR_NAME = ".pyhost_data"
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
_orig_chdir = os.chdir
_orig_abspath = os.path.abspath
_orig_realpath = os.path.realpath
_orig_open = builtins.open
_orig_io_open = io.open
_orig_sqlite_connect = sqlite3.connect
_orig_argv = list(sys.argv)
_orig_import = builtins.__import__
_orig_thread_start = threading.Thread.start
_orig_listdir = os.listdir
_orig_scandir = os.scandir
_orig_mkdir = os.mkdir
_orig_makedirs = os.makedirs
_orig_remove = os.remove
_orig_unlink = os.unlink
_orig_rmdir = os.rmdir
_orig_stat = os.stat
_orig_lstat = os.lstat
_orig_rename = os.rename
_orig_replace = os.replace
_orig_chmod = os.chmod
_orig_utime = os.utime
_isolation_installed = False


class _ProjectRecord:
    def __init__(self, project_id, project_dir, entry_file, env_dict, args_list, assigned_port=0, section_slot=0):
        self.project_id = project_id
        self.project_dir = _orig_abspath(project_dir)
        entry_abs = _orig_abspath(os.path.join(self.project_dir, str(entry_file)))
        entry_parent = os.path.dirname(entry_abs)
        root_real = _orig_realpath(self.project_dir)
        parent_real = _orig_realpath(entry_parent)
        if parent_real == root_real or parent_real.startswith(root_real + os.sep):
            self.entry_dir = entry_parent
        else:
            self.entry_dir = self.project_dir
        self.current_dir = self.entry_dir
        self.pkgs_dir = os.path.join(self.project_dir, _PKG_DIR_NAME)
        self.tmp_dir = os.path.join(self.project_dir, _TMP_DIR_NAME)
        self.data_dir = os.path.join(self.project_dir, _DATA_DIR_NAME)
        self.entry_file = entry_file
        self.env_dict = dict(env_dict)
        self.args_list = list(args_list)
        self.assigned_port = int(assigned_port or 0)
        self.section_slot = int(section_slot or 0)
        self.section_id = f"SEC-{self.section_slot:02d}" if self.section_slot > 0 else "SEC-AUTO"
        self.stop_event = threading.Event()
        self.thread = None
        self.child_threads = weakref.WeakSet()
        self.started_at = time.time()
        self.line_count = 0
        self.error_count = 0
        self.exit_code = None
        self.private_modules = {}  # module_name -> module object isolated per project

    def search_dirs(self):
        dirs = []
        for d in (self.entry_dir, self.current_dir, self.project_dir, self.pkgs_dir):
            if d and d not in dirs:
                dirs.append(d)
        return dirs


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


def _resolve_project_path(path, allow_none=False):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None:
        return path
    if path is None:
        return rec.current_dir if allow_none else None
    if isinstance(path, int):
        return path
    raw = os.fspath(path)
    if isinstance(raw, (bytes, bytearray)):
        if os.path.isabs(raw):
            return raw
        return os.path.join(os.fsencode(rec.current_dir), raw)
    if isinstance(raw, str):
        if os.path.isabs(raw):
            return raw
        return os.path.join(rec.current_dir, raw)
    return path


def _isolated_getcwd():
    rec = getattr(_thread_ctx, "record", None)
    if rec is not None and os.path.isdir(rec.current_dir):
        return rec.current_dir
    return _orig_getcwd()


def _isolated_chdir(path):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None:
        return _orig_chdir(path)
    resolved = _orig_abspath(_resolve_project_path(path))
    if isinstance(resolved, (bytes, bytearray)):
        resolved = os.fsdecode(resolved)
    root_real = _orig_realpath(rec.project_dir)
    target_real = _orig_realpath(resolved)
    if target_real != root_real and not target_real.startswith(root_real + os.sep):
        raise PermissionError(f"ممنوع الخروج من القسم المعزول ({rec.section_id}): {path}")
    if not os.path.isdir(resolved):
        raise FileNotFoundError(f"المجلد غير موجود: {path}")
    rec.current_dir = resolved


def _isolated_abspath(path):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None:
        return _orig_abspath(path)
    return _orig_abspath(_resolve_project_path(path))


def _isolated_realpath(path, *, strict=False):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None:
        return _orig_realpath(path, strict=strict)
    return _orig_realpath(_resolve_project_path(path), strict=strict)


def _isolated_open(file, *args, **kwargs):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None or isinstance(file, int):
        return _orig_open(file, *args, **kwargs)
    return _orig_open(_resolve_project_path(file), *args, **kwargs)


def _isolated_io_open(file, *args, **kwargs):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None or isinstance(file, int):
        return _orig_io_open(file, *args, **kwargs)
    return _orig_io_open(_resolve_project_path(file), *args, **kwargs)


def _isolated_sqlite_connect(database, *args, **kwargs):
    rec = getattr(_thread_ctx, "record", None)
    if rec is None:
        return _orig_sqlite_connect(database, *args, **kwargs)
    try:
        db_raw = os.fspath(database)
    except TypeError:
        return _orig_sqlite_connect(database, *args, **kwargs)
    if isinstance(db_raw, str):
        stripped = db_raw.strip()
        if not stripped or stripped == ":memory:" or stripped.startswith("file:") and "mode=memory" in stripped:
            return _orig_sqlite_connect(database, *args, **kwargs)
        if not stripped.startswith("file:") and not os.path.isabs(stripped):
            return _orig_sqlite_connect(os.path.join(rec.current_dir, stripped), *args, **kwargs)
    elif isinstance(db_raw, (bytes, bytearray)):
        if db_raw and db_raw != b":memory:" and not os.path.isabs(db_raw):
            return _orig_sqlite_connect(os.path.join(os.fsencode(rec.current_dir), db_raw), *args, **kwargs)
    return _orig_sqlite_connect(database, *args, **kwargs)


def _make_single_path_wrapper(orig_fn, allow_none=False, supports_dir_fd=True):
    def _wrapped(path=None if allow_none else ..., *args, **kwargs):
        rec = getattr(_thread_ctx, "record", None)
        if rec is None or isinstance(path, int) or (supports_dir_fd and kwargs.get("dir_fd") is not None):
            if allow_none and path is None:
                return orig_fn(*args, **kwargs)
            return orig_fn(path, *args, **kwargs)
        resolved = _resolve_project_path(path, allow_none=allow_none)
        return orig_fn(resolved, *args, **kwargs)
    return _wrapped


def _make_two_path_wrapper(orig_fn):
    def _wrapped(src, dst, *args, **kwargs):
        rec = getattr(_thread_ctx, "record", None)
        if rec is None:
            return orig_fn(src, dst, *args, **kwargs)
        r_src = src if (isinstance(src, int) or kwargs.get("src_dir_fd") is not None) else _resolve_project_path(src)
        r_dst = dst if (isinstance(dst, int) or kwargs.get("dst_dir_fd") is not None) else _resolve_project_path(dst)
        return orig_fn(r_src, r_dst, *args, **kwargs)
    return _wrapped


def _isolated_thread_start(self):
    rec = getattr(_thread_ctx, "record", None)
    if rec is not None and not getattr(self, "_pyhost_wrapped", False):
        self._pyhost_wrapped = True
        orig_run = self.run

        def _scoped_run(*a, **kw):
            _thread_ctx.record = rec
            _thread_ctx.line_buf_out = ""
            _thread_ctx.line_buf_err = ""
            try:
                return orig_run(*a, **kw)
            finally:
                try:
                    sys.stdout.flush()
                    sys.stderr.flush()
                except Exception:
                    pass
                _thread_ctx.record = None

        self.run = _scoped_run
        try:
            self.daemon = True
            rec.child_threads.add(self)
        except Exception:
            pass
    return _orig_thread_start(self)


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
                p_path, p_is_pkg = _find_in_dir(rec.search_dirs(), parent_name)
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

    s_dirs = rec.search_dirs()

    # Check if already cached privately for this project
    if full_name in rec.private_modules:
        mod = rec.private_modules[full_name]
        if fromlist:
            for item in fromlist:
                if item == "*":
                    continue
                if not hasattr(mod, item):
                    sub_full = f"{full_name}.{item}"
                    sub_path, sub_pkg = _find_in_dir(s_dirs, sub_full)
                    if sub_path:
                        sub_mod = _load_private_module(rec, sub_full, sub_path, sub_pkg, globals)
                        setattr(mod, item, sub_mod)
            return mod
        top = full_name.split(".", 1)[0]
        return rec.private_modules.get(top, mod)

    # Check if exists inside THIS project's entry dir, project root, or private .pyhost_pkgs/
    top_name = full_name.split(".", 1)[0]
    top_path, top_is_pkg = _find_in_dir(s_dirs, top_name)
    if top_path is not None:
        top_mod = _load_private_module(rec, top_name, top_path, top_is_pkg, globals)
        if full_name != top_name:
            target_path, target_is_pkg = _find_in_dir(s_dirs, full_name)
            if target_path is None:
                raise ModuleNotFoundError(f"No module named '{full_name}'", name=full_name)
            # Load intermediate packages
            parts = full_name.split(".")
            cur_name = parts[0]
            cur_mod = top_mod
            for p in parts[1:]:
                nxt = f"{cur_name}.{p}"
                n_path, n_is_pkg = _find_in_dir(s_dirs, nxt)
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
                    sub_path, sub_pkg = _find_in_dir(s_dirs, sub_full)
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
                with _orig_open(log_path, "a", encoding="utf-8", errors="replace") as f:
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
        _orig_makedirs(_log_dir, exist_ok=True)
        _callback = callback
        if not _isolation_installed:
            sys.stdout = _RoutedStream(_orig_stdout, False)
            sys.stderr = _RoutedStream(_orig_stderr, True)
            os.environ = _IsolatedEnviron(_orig_environ)
            os.getcwd = _isolated_getcwd
            os.chdir = _isolated_chdir
            os.path.abspath = _isolated_abspath
            os.path.realpath = _isolated_realpath
            builtins.open = _isolated_open
            io.open = _isolated_io_open
            sqlite3.connect = _isolated_sqlite_connect
            os.listdir = _make_single_path_wrapper(_orig_listdir, allow_none=True)
            os.scandir = _make_single_path_wrapper(_orig_scandir, allow_none=True)
            os.mkdir = _make_single_path_wrapper(_orig_mkdir)
            os.makedirs = _make_single_path_wrapper(_orig_makedirs, supports_dir_fd=False)
            os.remove = _make_single_path_wrapper(_orig_remove)
            os.unlink = _make_single_path_wrapper(_orig_unlink)
            os.rmdir = _make_single_path_wrapper(_orig_rmdir)
            os.stat = _make_single_path_wrapper(_orig_stat)
            os.lstat = _make_single_path_wrapper(_orig_lstat)
            os.rename = _make_two_path_wrapper(_orig_rename)
            os.replace = _make_two_path_wrapper(_orig_replace)
            os.chmod = _make_single_path_wrapper(_orig_chmod)
            os.utime = _make_single_path_wrapper(_orig_utime)
            threading.Thread.start = _isolated_thread_start
            sys.argv = _IsolatedArgv(_orig_argv)
            builtins.__import__ = _isolated_import
            builtins.pyhost_get_stop_event = lambda: (
                getattr(_thread_ctx, "record", None).stop_event
                if getattr(_thread_ctx, "record", None) is not None
                else threading.Event()
            )
            _isolation_installed = True
    _install_network_hooks()
    return get_runtime_info_json()


_global_force_ipv4 = True
_global_proxy_url = ""
_global_tg_api_base = ""
_net_hooks_installed = False
_orig_urllib3_gai_family = None
_orig_requests_session_request = None
_orig_urllib_urlopen = urllib.request.urlopen


def _rewrite_tg_url(url, api_base):
    if not api_base or not isinstance(url, str):
        return url
    base = api_base.rstrip("/")
    if url.startswith("https://api.telegram.org"):
        return base + url[len("https://api.telegram.org"):]
    if url.startswith("http://api.telegram.org"):
        return base + url[len("http://api.telegram.org"):]
    return url


def _install_network_hooks():
    global _net_hooks_installed, _orig_urllib3_gai_family, _orig_requests_session_request
    try:
        import urllib3.util.connection as urllib3_cn
        if _orig_urllib3_gai_family is None:
            _orig_urllib3_gai_family = urllib3_cn.allowed_gai_family

        def _gai_selector():
            if _global_force_ipv4:
                return socket.AF_INET
            return _orig_urllib3_gai_family()

        urllib3_cn.allowed_gai_family = _gai_selector
    except Exception:
        pass

    if _net_hooks_installed:
        return

    try:
        import requests
        if _orig_requests_session_request is None:
            _orig_requests_session_request = requests.Session.request

        def _patched_session_request(self, method, url, *args, **kwargs):
            rec = getattr(_thread_ctx, "record", None)
            if rec is not None:
                api_base = (rec.env_dict.get("TELEGRAM_API_BASE") or _global_tg_api_base).strip()
                if api_base:
                    url = _rewrite_tg_url(url, api_base)
                proxy = (
                    rec.env_dict.get("BOT_PROXY")
                    or rec.env_dict.get("HTTPS_PROXY")
                    or rec.env_dict.get("HTTP_PROXY")
                    or _global_proxy_url
                ).strip()
                if proxy and not kwargs.get("proxies") and not getattr(self, "proxies", None):
                    kwargs["proxies"] = {"http": proxy, "https": proxy}
            else:
                if _global_tg_api_base:
                    url = _rewrite_tg_url(url, _global_tg_api_base)
            return _orig_requests_session_request(self, method, url, *args, **kwargs)

        requests.Session.request = _patched_session_request
    except Exception:
        pass

    try:
        def _patched_urlopen(url, *args, **kwargs):
            rec = getattr(_thread_ctx, "record", None)
            api_base = ((rec.env_dict.get("TELEGRAM_API_BASE") if rec is not None else "") or _global_tg_api_base).strip()
            if api_base:
                if isinstance(url, str):
                    url = _rewrite_tg_url(url, api_base)
                elif isinstance(url, urllib.request.Request):
                    new_u = _rewrite_tg_url(url.full_url, api_base)
                    if new_u != url.full_url:
                        url.full_url = new_u
            return _orig_urllib_urlopen(url, *args, **kwargs)

        urllib.request.urlopen = _patched_urlopen
    except Exception:
        pass

    _net_hooks_installed = True


def set_network_config(proxy_url="", tg_api_base="", force_ipv4=True):
    global _global_proxy_url, _global_tg_api_base, _global_force_ipv4
    with _lock:
        _global_proxy_url = str(proxy_url or "").strip()
        _global_tg_api_base = str(tg_api_base or "").strip().rstrip("/")
        _global_force_ipv4 = bool(force_ipv4)
    _install_network_hooks()
    return json.dumps({
        "ok": True,
        "proxySet": bool(_global_proxy_url),
        "apiBaseSet": bool(_global_tg_api_base),
        "forceIpv4": _global_force_ipv4,
    })


def test_telegram_connection_json(proxy_url="", tg_api_base="", force_ipv4=True):
    import requests
    p = str(proxy_url or "").strip()
    base = str(tg_api_base or "").strip().rstrip("/") or "https://api.telegram.org"
    if not base.startswith("http://") and not base.startswith("https://"):
        base = "https://" + base
    target = f"{base}/bot000000:pyhost_ping/getMe"
    proxies = {"http": p, "https": p} if p else None
    mode = (
        "وسيط + بروكسي" if (p and base != "https://api.telegram.org")
        else ("وسيط Cloudflare/API" if base != "https://api.telegram.org"
              else ("بروكسي " + p.split("://", 1)[0].upper() if p else "اتصال مباشر"))
    )

    prev_ipv4 = _global_force_ipv4
    try:
        set_network_config(_global_proxy_url, _global_tg_api_base, bool(force_ipv4))
        t0 = time.monotonic()
        # Use original request method so test strictly checks supplied params
        sess = requests.Session()
        req_fn = _orig_requests_session_request or requests.Session.request
        resp = req_fn(sess, "GET", target, proxies=proxies, timeout=12, allow_redirects=True)
        latency_ms = int((time.monotonic() - t0) * 1000)
        code = resp.status_code
        if code in (200, 401, 404):
            return json.dumps({
                "ok": True,
                "statusCode": code,
                "latencyMs": latency_ms,
                "targetUrl": base,
                "mode": mode,
                "message": f"تم الوصول إلى خوادم تليجرام بنجاح ({mode}) • زمن الاستجابة: {latency_ms} ms",
            })
        return json.dumps({
            "ok": False,
            "statusCode": code,
            "latencyMs": latency_ms,
            "targetUrl": base,
            "mode": mode,
            "message": f"استجاب الوسيط بحالة HTTP {code} ({latency_ms} ms) — تحقق من رابط الوسيط أو البروكسي.",
        })
    except Exception as exc:
        err_txt = str(exc)
        low = err_txt.lower()
        if "socks" in low and ("missing" in low or "dependencies" in low):
            msg = "دعم SOCKS غير متوفر في هذه النسخة — استخدم رابط Cloudflare Worker أو بروكسي http://."
        elif "101" in err_txt or "network is unreachable" in low:
            msg = "الشبكة غير متاحة أو محجوبة (Errno 101) — استخدم رابط Cloudflare Worker مجاني أو بروكسي HTTP/SOCKS5 أو فعّل VPN."
        elif "timed out" in low or "timeout" in low:
            msg = "انتهت مهلة الاتصال — تليجرام محظور على هذه الشبكة أو البروكسي بطيء/مغلق."
        elif "connection refused" in low or "proxyerror" in low:
            msg = f"تعذّر الاتصال بالبروكسي ({p or base}) — تحقق من العنوان والمنفذ."
        else:
            msg = f"فشل الاتصال: {err_txt[:180]}"
        return json.dumps({
            "ok": False,
            "statusCode": 0,
            "latencyMs": 0,
            "targetUrl": base,
            "mode": mode,
            "message": msg,
        })
    finally:
        set_network_config(_global_proxy_url, _global_tg_api_base, prev_ipv4)


def _parse_dotenv(project_dir):
    env_map = {}
    dotenv_path = os.path.join(project_dir, ".env")
    if os.path.isfile(dotenv_path):
        try:
            with _orig_open(dotenv_path, "r", encoding="utf-8", errors="replace") as f:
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

    entry_abs = _orig_abspath(os.path.join(rec.project_dir, rec.entry_file))

    try:
        if not os.path.isfile(entry_abs):
            _emit_log(pid, f"خطأ: ملف التشغيل غير موجود: {rec.entry_file}", True)
            rec.exit_code = 2
            _emit_status(pid, "ERROR", 2, f"Missing entry file: {rec.entry_file}")
            return

        _emit_log(
            pid,
            f"=== تشغيل معزول | {rec.section_id} | {rec.entry_file} | Python {platform.python_version()} | TID={threading.get_ident()}"
            + (f" | Port={rec.assigned_port}" if rec.assigned_port > 0 else "")
            + " ===",
            False,
        )
        _emit_status(pid, "RUNNING", 0, "Started")

        init_globals = {
            "pyhost_stop_event": rec.stop_event,
            "PYHOST_PROJECT_ID": pid,
            "PYHOST_PROJECT_DIR": rec.project_dir,
            "PYHOST_DATA_DIR": rec.data_dir,
            "PYHOST_SECTION_SLOT": rec.section_slot,
            "PYHOST_SECTION_ID": rec.section_id,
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


def start_project(project_id, project_dir, entry_file, args_json="[]", env_json="{}", preferred_port=0, section_slot=0):
    pid = str(project_id)
    with _lock:
        existing = _projects.get(pid)
        if existing is not None and existing.thread is not None and existing.thread.is_alive():
            return json.dumps({"ok": False, "error": "المشروع يعمل بالفعل"})

        alive_count = sum(
            1 for r in _projects.values()
            if r.thread is not None and r.thread.is_alive()
        )
        if alive_count >= _MAX_CONCURRENT_PROJECTS:
            return json.dumps({
                "ok": False,
                "error": f"تم بلوغ الحد الأقصى للتشغيل المتوازي ({_MAX_CONCURRENT_PROJECTS} قسم معزول). أوقف أحد الأقسام أولاً.",
            })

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

        proj_abs = _orig_abspath(str(project_dir))
        slot_num = int(section_slot or 0)
        if slot_num <= 0:
            used_slots = {
                r.section_slot for r in _projects.values()
                if r.thread is not None and r.thread.is_alive() and r.section_slot > 0
            }
            for candidate in range(1, _MAX_CONCURRENT_PROJECTS + 1):
                if candidate not in used_slots:
                    slot_num = candidate
                    break
        section_id = f"SEC-{slot_num:02d}" if slot_num > 0 else "SEC-AUTO"

        dotenv_vars, dotenv_err = _parse_dotenv(proj_abs)
        if dotenv_err:
            _emit_log(pid, f"تحذير أثناء قراءة ملف .env: {dotenv_err}", True)
        entry_abs_for_env = _orig_abspath(os.path.join(proj_abs, str(entry_file)))
        entry_parent_for_env = os.path.dirname(entry_abs_for_env)
        if entry_parent_for_env != proj_abs:
            sub_env, sub_env_err = _parse_dotenv(entry_parent_for_env)
            if sub_env_err:
                _emit_log(pid, f"تحذير أثناء قراءة .env الفرعي: {sub_env_err}", True)
            dotenv_vars.update(sub_env)

        pkgs_dir = os.path.join(proj_abs, _PKG_DIR_NAME)
        tmp_dir = os.path.join(proj_abs, _TMP_DIR_NAME)
        data_dir = os.path.join(proj_abs, _DATA_DIR_NAME)
        _orig_makedirs(pkgs_dir, exist_ok=True)
        _orig_makedirs(tmp_dir, exist_ok=True)
        _orig_makedirs(data_dir, exist_ok=True)

        _install_network_hooks()
        assigned_port = _allocate_port_locked(pid, int(preferred_port or 0))
        merged_env = dict(_orig_environ)
        merged_env.update(dotenv_vars)
        merged_env.update({str(k): str(v) for k, v in user_env.items()})
        if _global_proxy_url:
            if not (merged_env.get("BOT_PROXY") or "").strip():
                merged_env["BOT_PROXY"] = _global_proxy_url
            merged_env.setdefault("HTTP_PROXY", _global_proxy_url)
            merged_env.setdefault("HTTPS_PROXY", _global_proxy_url)
            merged_env.setdefault("ALL_PROXY", _global_proxy_url)
            merged_env.setdefault("http_proxy", _global_proxy_url)
            merged_env.setdefault("https_proxy", _global_proxy_url)
            merged_env.setdefault("all_proxy", _global_proxy_url)
        if _global_tg_api_base and not (merged_env.get("TELEGRAM_API_BASE") or "").strip():
            merged_env["TELEGRAM_API_BASE"] = _global_tg_api_base
        merged_env["PYHOST_PROJECT_ID"] = pid
        merged_env["PYHOST_PROJECT_DIR"] = proj_abs
        merged_env["PYHOST_DATA_DIR"] = data_dir
        merged_env["PYHOST_SECTION_SLOT"] = str(slot_num)
        merged_env["PYHOST_SECTION_ID"] = section_id
        merged_env["HOME"] = data_dir
        merged_env["TMPDIR"] = tmp_dir
        merged_env["TEMP"] = tmp_dir
        merged_env["TMP"] = tmp_dir
        merged_env["PYTHONUNBUFFERED"] = "1"
        if assigned_port > 0:
            merged_env["PORT"] = str(assigned_port)
            merged_env.setdefault("HOST", "127.0.0.1")

        entry_abs = _orig_abspath(os.path.join(proj_abs, str(entry_file)))
        full_argv = [entry_abs] + [str(a) for a in args_list]

        rec = _ProjectRecord(pid, proj_abs, str(entry_file), merged_env, full_argv, assigned_port, slot_num)
        t = threading.Thread(
            target=_run_project_thread,
            args=(rec,),
            name=f"PyIso-{section_id}-{pid[:6]}",
            daemon=True,
        )
        rec.thread = t
        _projects[pid] = rec
        t.start()
        return json.dumps({
            "ok": True,
            "threadId": t.ident or 0,
            "assignedPort": assigned_port,
            "sectionSlot": slot_num,
            "sectionId": section_id,
        })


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
                "sectionSlot": rec.section_slot,
                "sectionId": rec.section_id,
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
        "maxConcurrentProjects": _MAX_CONCURRENT_PROJECTS,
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
            with _orig_open(path, "r", encoding="utf-8") as f:
                data = json.load(f)
                if isinstance(data, dict):
                    return data
        except Exception:
            pass
    return {}


def _write_manifest(pkgs_dir, manifest):
    _orig_makedirs(pkgs_dir, exist_ok=True)
    path = os.path.join(pkgs_dir, _MANIFEST_NAME)
    with _orig_open(path, "w", encoding="utf-8") as f:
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
                    dest = _orig_realpath(os.path.join(pkgs_dir, member))
                    if not dest.startswith(pkgs_canon):
                        continue
                    _orig_makedirs(os.path.dirname(dest), exist_ok=True)
                    with zf.open(member) as src, _orig_open(dest, "wb") as out:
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
        with _orig_open(req_path, "r", encoding="utf-8", errors="replace") as f:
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
