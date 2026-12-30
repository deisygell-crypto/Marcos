package com.example.lockphone.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.example.lockphone.crypto.AesVaultEngine
import com.example.lockphone.crypto.InvalidVaultPasswordException
import com.example.lockphone.crypto.VaultFileMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "FolderCryptoMgr"
private const val ENCRYPTED_MIME = "application/octet-stream"
private const val MAX_PARALLEL_FILES = 4

data class DiscoveredFile(
    val uri: Uri,
    val parentDirUri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isEncrypted: Boolean
)

data class BatchOperationResult(
    val successCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val processedBytes: Long,
    val durationMs: Long,
    val firstErrorAr: String? = null
)

/**
 * High-speed, zero-loss SAF folder encryption/decryption engine using direct DocumentsContract
 * queries and bounded parallel AES-256-GCM streaming.
 *
 * Original files are ONLY removed AFTER the new encrypted/decrypted file is completely written,
 * authenticated, renamed to its final name, and verified on disk.
 */
object FolderCryptoManager {

    fun resolveFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
        val tail = docId.substringAfter(':', docId).substringAfterLast('/').trim()
        return tail.ifBlank { "مجلد محمي" }
    }

    suspend fun scanFolder(context: Context, folder: ProtectedFolder): ProtectedFolder = withContext(Dispatchers.IO) {
        val treeUri = runCatching { Uri.parse(folder.uriString) }.getOrNull()
            ?: return@withContext folder.copy(isAccessible = false, totalFiles = 0, encryptedCount = 0, plainCount = 0, totalBytes = 0L)

        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext folder.copy(isAccessible = false, totalFiles = 0, encryptedCount = 0, plainCount = 0, totalBytes = 0L)

        val rootDirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val collected = mutableListOf<DiscoveredFile>()
        val ok = runCatching {
            collectFilesRecursively(context.contentResolver, treeUri, rootDirUri, rootDocId, collected)
        }.isSuccess

        if (!ok) {
            return@withContext folder.copy(isAccessible = false, totalFiles = 0, encryptedCount = 0, plainCount = 0, totalBytes = 0L)
        }

        val encCount = collected.count { it.isEncrypted }
        val plainCount = collected.size - encCount
        val totalBytes = collected.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        folder.copy(
            totalFiles = collected.size,
            encryptedCount = encCount,
            plainCount = plainCount,
            totalBytes = totalBytes,
            isAccessible = true
        )
    }

    suspend fun encryptFolders(
        context: Context,
        folders: List<ProtectedFolder>,
        keyBytes: ByteArray,
        hideFileNames: Boolean,
        onProgress: (OperationProgress) -> Unit
    ): BatchOperationResult = processBatch(
        context = context,
        folders = folders,
        keyBytes = keyBytes,
        isEncrypting = true,
        hideFileNames = hideFileNames,
        onProgress = onProgress
    )

    suspend fun decryptFolders(
        context: Context,
        folders: List<ProtectedFolder>,
        keyBytes: ByteArray,
        onProgress: (OperationProgress) -> Unit
    ): BatchOperationResult = processBatch(
        context = context,
        folders = folders,
        keyBytes = keyBytes,
        isEncrypting = false,
        hideFileNames = false,
        onProgress = onProgress
    )

    private suspend fun processBatch(
        context: Context,
        folders: List<ProtectedFolder>,
        keyBytes: ByteArray,
        isEncrypting: Boolean,
        hideFileNames: Boolean,
        onProgress: (OperationProgress) -> Unit
    ): BatchOperationResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val resolver = context.contentResolver

        val allFiles = mutableListOf<DiscoveredFile>()
        val folderNamesByDir = mutableMapOf<String, MutableSet<String>>()

        for (folder in folders) {
            currentCoroutineContext().ensureActive()
            val treeUri = runCatching { Uri.parse(folder.uriString) }.getOrNull() ?: continue
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: continue
            val rootDirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            runCatching {
                collectFilesRecursively(resolver, treeUri, rootDirUri, rootDocId, allFiles)
            }.onFailure { err ->
                Log.w(TAG, "Skipping inaccessible folder ${folder.displayName}: ${err.message}")
            }
        }

        // Index existing filenames per directory to prevent overwrite collisions when restoring names.
        for (file in allFiles) {
            folderNamesByDir.getOrPut(file.parentDirUri.toString()) { mutableSetOf() }.add(file.name)
        }

        val targets = allFiles.filter { if (isEncrypting) !it.isEncrypted else it.isEncrypted }
        val skippedCount = allFiles.size - targets.size

        if (targets.isEmpty()) {
            return@withContext BatchOperationResult(
                successCount = 0,
                skippedCount = skippedCount,
                failedCount = 0,
                processedBytes = 0L,
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            )
        }

        val totalBytes = targets.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val successCounter = AtomicInteger(0)
        val failCounter = AtomicInteger(0)
        val completedFiles = AtomicInteger(0)
        val bytesCounter = AtomicLong(0L)
        val firstError = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val nameLock = Any()

        onProgress(
            OperationProgress(
                isRunning = true,
                isEncrypting = isEncrypting,
                currentFileName = targets.first().name,
                processedFiles = 0,
                totalFiles = targets.size,
                processedBytes = 0L,
                totalBytes = totalBytes,
                elapsedMs = 0L
            )
        )

        val semaphore = Semaphore(MAX_PARALLEL_FILES)
        coroutineScope {
            targets.map { file ->
                async {
                    semaphore.withPermit {
                        currentCoroutineContext().ensureActive()
                        try {
                            val onBytes: (Long) -> Unit = { delta ->
                                val nowBytes = bytesCounter.addAndGet(delta)
                                onProgress(
                                    OperationProgress(
                                        isRunning = true,
                                        isEncrypting = isEncrypting,
                                        currentFileName = file.name,
                                        processedFiles = completedFiles.get(),
                                        totalFiles = targets.size,
                                        processedBytes = nowBytes,
                                        totalBytes = totalBytes,
                                        elapsedMs = System.currentTimeMillis() - startMs
                                    )
                                )
                            }

                            if (isEncrypting) {
                                encryptSingleFileAtomic(resolver, file, keyBytes, hideFileNames, onBytes)
                            } else {
                                decryptSingleFileAtomic(
                                    resolver = resolver,
                                    file = file,
                                    keyBytes = keyBytes,
                                    existingNames = folderNamesByDir.getOrPut(file.parentDirUri.toString()) { mutableSetOf() },
                                    nameLock = nameLock,
                                    onBytes = onBytes
                                )
                            }
                            successCounter.incrementAndGet()
                        } catch (e: InvalidVaultPasswordException) {
                            failCounter.incrementAndGet()
                            firstError.compareAndSet(null, e.message ?: "كلمة السر غير صحيحة لهذا الملف")
                        } catch (e: Exception) {
                            Log.e(TAG, "File op failed for ${file.name}", e)
                            failCounter.incrementAndGet()
                            firstError.compareAndSet(null, e.localizedMessage ?: "تعذّر معالجة ${file.name}")
                        } finally {
                            val done = completedFiles.incrementAndGet()
                            onProgress(
                                OperationProgress(
                                    isRunning = true,
                                    isEncrypting = isEncrypting,
                                    currentFileName = file.name,
                                    processedFiles = done,
                                    totalFiles = targets.size,
                                    processedBytes = bytesCounter.get(),
                                    totalBytes = totalBytes,
                                    elapsedMs = System.currentTimeMillis() - startMs
                                )
                            )
                        }
                    }
                }
            }.awaitAll()
        }

        BatchOperationResult(
            successCount = successCounter.get(),
            skippedCount = skippedCount,
            failedCount = failCounter.get(),
            processedBytes = bytesCounter.get(),
            durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
            firstErrorAr = firstError.get()
        )
    }

    private fun encryptSingleFileAtomic(
        resolver: ContentResolver,
        file: DiscoveredFile,
        keyBytes: ByteArray,
        hideFileNames: Boolean,
        onBytes: (Long) -> Unit
    ) {
        val tempName = "${AesVaultEngine.TEMP_PREFIX}${UUID.randomUUID().toString().take(8)}${AesVaultEngine.ENCRYPTED_EXTENSION}"
        val tempUri = DocumentsContract.createDocument(resolver, file.parentDirUri, ENCRYPTED_MIME, tempName)
            ?: throw IllegalStateException("تعذّر إنشاء الملف المؤقت داخل المجلد")

        try {
            val metadata = VaultFileMetadata(
                originalName = file.name,
                mimeType = file.mimeType.ifBlank { ENCRYPTED_MIME },
                originalSize = file.sizeBytes
            )

            val (_, writtenBytes) = resolver.openInputStream(file.uri)?.use { input ->
                resolver.openOutputStream(tempUri, "w")?.use { output ->
                    AesVaultEngine.encryptStream(input, output, keyBytes, metadata, onBytes)
                } ?: throw IllegalStateException("تعذّر فتح مسار الكتابة")
            } ?: throw IllegalStateException("تعذّر قراءة الملف الأصلي")

            if (writtenBytes <= 20L) {
                throw IllegalStateException("فشل التحقق من حجم الملف المشفّر")
            }

            val finalName = if (hideFileNames) {
                "k_${UUID.randomUUID().toString().replace("-", "").take(14)}${AesVaultEngine.ENCRYPTED_EXTENSION}"
            } else {
                "${file.name}${AesVaultEngine.ENCRYPTED_EXTENSION}"
            }

            val finalUri = DocumentsContract.renameDocument(resolver, tempUri, finalName) ?: tempUri
            val verifiedSize = queryDocumentSize(resolver, finalUri)
            if (verifiedSize <= 0L) {
                throw IllegalStateException("فشل التحقق من سلامة النسخة المشفّرة")
            }

            // Delete unencrypted original ONLY after encrypted replacement is verified on disk.
            DocumentsContract.deleteDocument(resolver, file.uri)
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, tempUri) }
            throw e
        }
    }

    private fun decryptSingleFileAtomic(
        resolver: ContentResolver,
        file: DiscoveredFile,
        keyBytes: ByteArray,
        existingNames: MutableSet<String>,
        nameLock: Any,
        onBytes: (Long) -> Unit
    ) {
        // Authenticate header first before creating any output file.
        val meta = resolver.openInputStream(file.uri)?.use { input ->
            AesVaultEngine.readMetadata(input, keyBytes)
        } ?: throw IllegalStateException("تعذّر قراءة الملف المشفّر")

        val safeOriginalName = synchronized(nameLock) {
            val candidate = ensureUniqueName(sanitizeFileName(meta.originalName), existingNames)
            existingNames.add(candidate)
            candidate
        }

        val tempName = "${AesVaultEngine.TEMP_PREFIX}${UUID.randomUUID().toString().take(8)}"
        val targetMime = meta.mimeType.ifBlank { ENCRYPTED_MIME }
        val tempUri = DocumentsContract.createDocument(resolver, file.parentDirUri, targetMime, tempName)
            ?: throw IllegalStateException("تعذّر إنشاء ملف فك التشفير")

        try {
            val (_, writtenPlainBytes) = resolver.openInputStream(file.uri)?.use { input ->
                resolver.openOutputStream(tempUri, "w")?.use { output ->
                    AesVaultEngine.decryptStream(input, output, keyBytes, onBytes)
                } ?: throw IllegalStateException("تعذّر فتح مسار الكتابة")
            } ?: throw IllegalStateException("تعذّر قراءة الملف المشفّر")

            if (meta.originalSize > 0L && writtenPlainBytes != meta.originalSize) {
                throw IllegalStateException("حجم الملف بعد فك التشفير غير مطابق للأصل")
            }

            val finalUri = DocumentsContract.renameDocument(resolver, tempUri, safeOriginalName) ?: tempUri
            val verifiedSize = queryDocumentSize(resolver, finalUri)
            if (meta.originalSize > 0L && verifiedSize != meta.originalSize) {
                throw IllegalStateException("تعذّر تأكيد حفظ الملف المستعاد بالكامل")
            }

            // Remove encrypted copy ONLY after restored plaintext copy is fully verified.
            DocumentsContract.deleteDocument(resolver, file.uri)
        } catch (e: Exception) {
            synchronized(nameLock) { existingNames.remove(safeOriginalName) }
            runCatching { DocumentsContract.deleteDocument(resolver, tempUri) }
            throw e
        }
    }

    private fun collectFilesRecursively(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDirUri: Uri,
        parentDocId: String,
        output: MutableList<DiscoveredFile>
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

            while (cursor.moveToNext()) {
                val docId = cursor.getString(idIdx) ?: continue
                val name = cursor.getString(nameIdx) ?: continue
                val mime = cursor.getString(mimeIdx).orEmpty()
                val size = if (cursor.isNull(sizeIdx)) 0L else cursor.getLong(sizeIdx)

                if (name.startsWith(AesVaultEngine.TEMP_PREFIX)) continue

                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    val subDirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    collectFilesRecursively(resolver, treeUri, subDirUri, docId, output)
                } else {
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    output.add(
                        DiscoveredFile(
                            uri = fileUri,
                            parentDirUri = parentDirUri,
                            name = name,
                            mimeType = mime.ifBlank { ENCRYPTED_MIME },
                            sizeBytes = size,
                            isEncrypted = name.endsWith(AesVaultEngine.ENCRYPTED_EXTENSION, ignoreCase = true)
                        )
                    )
                }
            }
        }
    }

    private fun queryDocumentSize(resolver: ContentResolver, docUri: Uri): Long {
        val projection = arrayOf(DocumentsContract.Document.COLUMN_SIZE)
        return runCatching {
            resolver.query(docUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                } else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace('/', '_').replace('\\', '_').trim()
        return cleaned.ifBlank { "restored_file" }
    }

    private fun ensureUniqueName(baseName: String, existing: Set<String>): String {
        if (baseName !in existing) return baseName
        val dot = baseName.lastIndexOf('.')
        val stem = if (dot > 0) baseName.substring(0, dot) else baseName
        val ext = if (dot > 0) baseName.substring(dot) else ""
        var i = 1
        while (true) {
            val candidate = "$stem ($i)$ext"
            if (candidate !in existing) return candidate
            i++
        }
    }
}
