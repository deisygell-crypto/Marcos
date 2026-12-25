package com.example.pyhost.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.pyhost.data.CryptoHelper
import com.example.pyhost.data.VpsAuthType
import com.example.pyhost.data.VpsServerEntity
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.SftpProgressMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Properties
import java.util.Vector
import java.util.concurrent.atomic.AtomicBoolean

data class RemoteFileItem(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val permissions: String,
    val modifiedEpochSec: Int
)

data class RemoteServerMetrics(
    val osInfo: String = "—",
    val cpuCores: String = "—",
    val uptime: String = "—",
    val memorySummary: String = "—",
    val memoryUsedPercent: Float = 0f,
    val diskSummary: String = "—",
    val diskUsedPercent: Float = 0f,
    val pythonVersion: String = "—",
    val runningPythonProcs: List<String> = emptyList()
)

data class SshTerminalLine(
    val id: Long,
    val text: String,
    val isCommand: Boolean = false,
    val isError: Boolean = false
)

data class SshState(
    val connectedServer: VpsServerEntity? = null,
    val isConnecting: Boolean = false,
    val currentRemoteDir: String = "/",
    val remoteFiles: List<RemoteFileItem> = emptyList(),
    val metrics: RemoteServerMetrics = RemoteServerMetrics(),
    val terminalLines: List<SshTerminalLine> = emptyList(),
    val uploadProgress: TransferProgress = TransferProgress(),
    val error: String? = null
)

class SshVpsManager(private val context: Context) {

    private var session: Session? = null
    private var lineId = 0L
    private val cancelUploadFlag = AtomicBoolean(false)

    private val _state = MutableStateFlow(SshState())
    val state: StateFlow<SshState> = _state.asStateFlow()

    val isConnected: Boolean
        get() = session?.isConnected == true

    suspend fun connect(server: VpsServerEntity, overrideSecret: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            disconnect()
            _state.update { it.copy(isConnecting = true, error = null) }
            try {
                val secret = overrideSecret ?: CryptoHelper.decrypt(server.encryptedSecret)
                val jsch = JSch()
                val authType = runCatching { VpsAuthType.valueOf(server.authType) }
                    .getOrDefault(VpsAuthType.PASSWORD)

                if (authType == VpsAuthType.PRIVATE_KEY) {
                    jsch.addIdentity(
                        "pyhost_${server.id}",
                        secret.toByteArray(Charsets.UTF_8),
                        null,
                        null
                    )
                }

                val newSession = jsch.getSession(server.username.trim(), server.host.trim(), server.port)
                if (authType == VpsAuthType.PASSWORD) {
                    newSession.setPassword(secret)
                }

                val config = Properties().apply {
                    put("StrictHostKeyChecking", "no")
                    put("PreferredAuthentications", if (authType == VpsAuthType.PRIVATE_KEY) "publickey" else "password,keyboard-interactive")
                }
                newSession.setConfig(config)
                newSession.connect(15_000)

                session = newSession
                val homeDir = execRaw("pwd").stdout.trim().ifEmpty { "/" }
                val targetDir = server.remoteWorkDir.trim().let {
                    when {
                        it.isEmpty() || it == "~" -> homeDir
                        it.startsWith("~/") -> homeDir + it.removePrefix("~")
                        else -> it
                    }
                }

                _state.update {
                    it.copy(
                        connectedServer = server,
                        isConnecting = false,
                        currentRemoteDir = targetDir,
                        error = null
                    )
                }
                appendTerminal("متصل بنجاح بالسيرفر ${server.username}@${server.host}:${server.port}", isCommand = false, isError = false)
                refreshRemoteMetrics()
                listRemoteDirectory(targetDir)
                Result.success(Unit)
            } catch (t: Throwable) {
                val msg = t.message ?: "فشل الاتصال عبر SSH"
                _state.update { it.copy(isConnecting = false, connectedServer = null, error = msg) }
                Result.failure(t)
            }
        }

    fun disconnect() {
        runCatching { session?.disconnect() }
        session = null
        _state.update {
            SshState(terminalLines = it.terminalLines)
        }
    }

    fun cancelUpload() {
        cancelUploadFlag.set(true)
    }

    suspend fun runCommand(command: String): Result<Int> = withContext(Dispatchers.IO) {
        val active = session ?: return@withContext Result.failure(IllegalStateException("لا يوجد اتصال SSH نشط"))
        if (!active.isConnected) return@withContext Result.failure(IllegalStateException("انقطع اتصال SSH"))
        val cleanCmd = command.trim()
        if (cleanCmd.isEmpty()) return@withContext Result.success(0)

        appendTerminal("$ $cleanCmd", isCommand = true, isError = false)
        val cwd = _state.value.currentRemoteDir
        val wrapped = if (cwd.isNotBlank() && cwd != "/") {
            "cd ${shellQuote(cwd)} 2>/dev/null; $cleanCmd"
        } else cleanCmd

        runCatching {
            val channel = active.openChannel("exec") as ChannelExec
            channel.setCommand(wrapped)
            channel.inputStream = null
            val outBuf = channel.inputStream
            val errBuf = channel.errStream
            channel.connect(12_000)

            val outText = readStreamBounded(outBuf, 64 * 1024)
            val errText = readStreamBounded(errBuf, 32 * 1024)

            while (!channel.isClosed) {
                Thread.sleep(60)
            }
            val code = channel.exitStatus
            channel.disconnect()

            outText.lines().filter { it.isNotEmpty() }.forEach { appendTerminal(it, false, false) }
            errText.lines().filter { it.isNotEmpty() }.forEach { appendTerminal(it, false, true) }
            if (outText.isBlank() && errText.isBlank()) {
                appendTerminal("(تم التنفيذ • exit code: $code)", false, code != 0)
            }
            code
        }.onFailure { t ->
            appendTerminal("خطأ في تنفيذ الأمر: ${t.message}", false, true)
        }
    }

    suspend fun refreshRemoteMetrics() = withContext(Dispatchers.IO) {
        if (!isConnected) return@withContext
        val os = execRaw("uname -srm").stdout.trim().ifEmpty { "Linux" }
        val cores = execRaw("nproc 2>/dev/null || grep -c ^processor /proc/cpuinfo 2>/dev/null || echo 1").stdout.trim().ifEmpty { "—" }
        val uptime = execRaw("uptime -p 2>/dev/null || uptime").stdout.trim().ifEmpty { "—" }
        val pyVer = execRaw("python3 --version 2>&1 || python --version 2>&1 || echo 'غير مثبت'").stdout.trim()

        val memRaw = execRaw("free -m 2>/dev/null | awk 'NR==2{printf \"%s/%s MB (%.0f)\", \$3, \$2, (\$2>0?\$3*100/\$2:0)}'").stdout.trim()
        val memPct = Regex("\\((\\d+)\\)").find(memRaw)?.groupValues?.get(1)?.toFloatOrNull()?.div(100f) ?: 0f

        val diskRaw = execRaw("df -h / 2>/dev/null | awk 'NR==2{printf \"%s/%s (%s)\", \$3, \$2, \$5}'").stdout.trim()
        val diskPct = Regex("\\((\\d+)%\\)").find(diskRaw)?.groupValues?.get(1)?.toFloatOrNull()?.div(100f) ?: 0f

        val procsRaw = execRaw("ps aux 2>/dev/null | grep -E 'python[0-9.]*' | grep -v grep | head -n 15").stdout
        val procs = procsRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }

        _state.update {
            it.copy(
                metrics = RemoteServerMetrics(
                    osInfo = os,
                    cpuCores = "$cores نوى",
                    uptime = uptime,
                    memorySummary = memRaw.ifEmpty { "—" },
                    memoryUsedPercent = memPct.coerceIn(0f, 1f),
                    diskSummary = diskRaw.ifEmpty { "—" },
                    diskUsedPercent = diskPct.coerceIn(0f, 1f),
                    pythonVersion = pyVer.ifEmpty { "—" },
                    runningPythonProcs = procs
                )
            )
        }
    }

    suspend fun listRemoteDirectory(path: String): Result<List<RemoteFileItem>> = withContext(Dispatchers.IO) {
        val active = session ?: return@withContext Result.failure(IllegalStateException("لا يوجد اتصال"))
        runCatching {
            val sftp = active.openChannel("sftp") as ChannelSftp
            sftp.connect(12_000)
            try {
                val resolvedPath = if (path.isBlank() || path == "~") sftp.home else path
                @Suppress("UNCHECKED_CAST")
                val entries = sftp.ls(resolvedPath) as Vector<ChannelSftp.LsEntry>
                val items = entries
                    .filter { it.filename != "." && it.filename != ".." }
                    .map { entry ->
                        val cleanBase = if (resolvedPath.endsWith("/")) resolvedPath else "$resolvedPath/"
                        RemoteFileItem(
                            name = entry.filename,
                            fullPath = cleanBase + entry.filename,
                            isDirectory = entry.attrs.isDir,
                            sizeBytes = if (entry.attrs.isDir) 0L else entry.attrs.size,
                            permissions = entry.attrs.permissionsString,
                            modifiedEpochSec = entry.attrs.mTime
                        )
                    }.sortedWith(compareByDescending<RemoteFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })

                _state.update { it.copy(currentRemoteDir = resolvedPath, remoteFiles = items, error = null) }
                items
            } finally {
                sftp.disconnect()
            }
        }.onFailure { t ->
            _state.update { it.copy(error = t.message ?: "تعذّر تصفح المجلد البعيد") }
        }
    }

    /**
     * Real streaming SFTP upload of ANY file size directly from Android SAF URI.
     */
    suspend fun uploadUriViaSftp(uri: Uri, remoteDir: String): Result<String> = withContext(Dispatchers.IO) {
        val active = session ?: return@withContext Result.failure(IllegalStateException("لا يوجد اتصال SSH نشط"))
        cancelUploadFlag.set(false)

        val (rawName, totalSize) = queryUriMeta(uri)
        val fileName = rawName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "upload_${System.currentTimeMillis()}" }
        val base = if (remoteDir.endsWith("/")) remoteDir else "$remoteDir/"
        val remoteTarget = base + fileName

        val sftp = (active.openChannel("sftp") as ChannelSftp)
        var inStream: InputStream? = null
        try {
            sftp.connect(15_000)
            inStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("تعذّر فتح الملف المختار"))

            val startNs = System.nanoTime()
            var transferred = 0L

            _state.update {
                it.copy(
                    uploadProgress = TransferProgress(
                        active = true,
                        fileName = fileName,
                        copiedBytes = 0L,
                        totalBytes = totalSize,
                        label = "جارٍ الرفع إلى VPS عبر SFTP..."
                    )
                )
            }

            val monitor = object : SftpProgressMonitor {
                private var lastUpdate = startNs
                override fun init(op: Int, src: String?, dest: String?, max: Long) {}
                override fun count(chunk: Long): Boolean {
                    if (cancelUploadFlag.get()) return false
                    transferred += chunk
                    val now = System.nanoTime()
                    if (now - lastUpdate > 120_000_000L) {
                        val elapsed = ((now - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                        _state.update {
                            it.copy(
                                uploadProgress = TransferProgress(
                                    active = true,
                                    fileName = fileName,
                                    copiedBytes = transferred,
                                    totalBytes = if (totalSize > 0) totalSize else transferred,
                                    speedBytesPerSec = (transferred / elapsed).toLong(),
                                    label = "جارٍ الرفع إلى VPS عبر SFTP..."
                                )
                            )
                        }
                        lastUpdate = now
                    }
                    return true
                }
                override fun end() {}
            }

            sftp.put(BufferedInputStream(inStream, 64 * 1024), remoteTarget, monitor, ChannelSftp.OVERWRITE)
            appendTerminal("✓ تم رفع الملف بنجاح إلى: $remoteTarget (${formatBytes(transferred)})", false, false)
            listRemoteDirectory(remoteDir)
            Result.success(remoteTarget)
        } catch (t: Throwable) {
            appendTerminal("✗ فشل رفع $fileName: ${t.message}", false, true)
            Result.failure(t)
        } finally {
            runCatching { inStream?.close() }
            runCatching { sftp.disconnect() }
            _state.update { it.copy(uploadProgress = TransferProgress(active = false)) }
        }
    }

    suspend fun createRemoteFolder(parentDir: String, folderName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val active = session ?: return@withContext Result.failure(IllegalStateException("لا يوجد اتصال"))
            runCatching {
                val sftp = active.openChannel("sftp") as ChannelSftp
                sftp.connect(10_000)
                try {
                    val base = if (parentDir.endsWith("/")) parentDir else "$parentDir/"
                    sftp.mkdir(base + folderName.trim())
                } finally {
                    sftp.disconnect()
                }
                listRemoteDirectory(parentDir)
                Unit
            }
        }

    suspend fun deleteRemoteItem(item: RemoteFileItem): Result<Unit> = withContext(Dispatchers.IO) {
        val active = session ?: return@withContext Result.failure(IllegalStateException("لا يوجد اتصال"))
        runCatching {
            if (item.isDirectory) {
                execRaw("rm -rf ${shellQuote(item.fullPath)}")
            } else {
                val sftp = active.openChannel("sftp") as ChannelSftp
                sftp.connect(10_000)
                try {
                    sftp.rm(item.fullPath)
                } finally {
                    sftp.disconnect()
                }
            }
            listRemoteDirectory(_state.value.currentRemoteDir)
            Unit
        }
    }

    fun clearTerminal() {
        _state.update { it.copy(terminalLines = emptyList()) }
    }

    private fun appendTerminal(text: String, isCommand: Boolean, isError: Boolean) {
        val next = synchronized(this) { ++lineId }
        _state.update { state ->
            val lines = if (state.terminalLines.size > 400) {
                state.terminalLines.drop(100) + SshTerminalLine(next, text, isCommand, isError)
            } else {
                state.terminalLines + SshTerminalLine(next, text, isCommand, isError)
            }
            state.copy(terminalLines = lines)
        }
    }

    private data class ExecResult(val stdout: String, val stderr: String, val exitCode: Int)

    private fun execRaw(cmd: String): ExecResult {
        val active = session ?: return ExecResult("", "No session", -1)
        if (!active.isConnected) return ExecResult("", "Disconnected", -1)
        return runCatching {
            val ch = active.openChannel("exec") as ChannelExec
            ch.setCommand(cmd)
            val out = ch.inputStream
            val err = ch.errStream
            ch.connect(10_000)
            val stdout = readStreamBounded(out, 32 * 1024)
            val stderr = readStreamBounded(err, 16 * 1024)
            while (!ch.isClosed) {
                Thread.sleep(40)
            }
            val code = ch.exitStatus
            ch.disconnect()
            ExecResult(stdout, stderr, code)
        }.getOrElse { ExecResult("", it.message.orEmpty(), -1) }
    }

    private fun readStreamBounded(stream: InputStream, maxBytes: Int): String {
        val buf = ByteArray(4096)
        val out = ByteArrayOutputStream()
        while (true) {
            val read = stream.read(buf)
            if (read == -1) break
            if (out.size() < maxBytes) {
                val allowed = (maxBytes - out.size()).coerceAtMost(read)
                out.write(buf, 0, allowed)
            }
        }
        return out.toString("UTF-8")
    }

    private fun shellQuote(s: String): String = "'" + s.replace("'", "'\"'\"'") + "'"

    private fun queryUriMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "upload.bin"
        var size = -1L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val s = c.getColumnIndex(OpenableColumns.SIZE)
                        if (n >= 0 && !c.isNull(n)) name = c.getString(n)
                        if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                    }
                }
        }
        return name to size
    }
}
