package com.example.lockphone.crypto

import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class VaultFileMetadata(
    val originalName: String,
    val mimeType: String,
    val originalSize: Long
)

class InvalidVaultPasswordException(message: String = "كلمة السر غير صحيحة") : Exception(message)
class CorruptedVaultFileException(message: String) : Exception(message)

/**
 * Hardware-friendly, chunked streaming AES-256-GCM authenticated encryption engine.
 *
 * File format (`.khlk`):
 *  - Bytes [0..3]: ASCII magic "KHLK"
 *  - Byte  [4]:    Format version (0x01)
 *  - Bytes [5..12]: Random 8-byte nonce prefix (unique per file)
 *  - Bytes [13..16]: Int32 BE encrypted metadata length
 *  - Metadata bytes: AES-256-GCM(JSON {name, mime, size}) with chunkIndex = 0
 *  - Repeated chunks until EOF:
 *      - Bytes [0..3]: Int32 BE chunk ciphertext length (> 16 for GCM tag)
 *      - Chunk bytes: AES-256-GCM(plaintext <= 256 KB) with chunkIndex = 1, 2, 3, ...
 *  - Terminal sentinel: Int32 BE = 0
 *
 * Every chunk carries its own 128-bit GCM authentication tag and binds its chunk index
 * in both nonce and AAD so truncation, reordering, or single-bit tampering fails loudly.
 */
object AesVaultEngine {

    private val MAGIC = byteArrayOf('K'.code.toByte(), 'H'.code.toByte(), 'L'.code.toByte(), 'K'.code.toByte())
    private const val VERSION: Byte = 0x01
    private const val NONCE_PREFIX_SIZE = 8
    private const val GCM_NONCE_SIZE = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val SALT_SIZE = 16
    const val DEFAULT_PBKDF2_ITERATIONS = 120_000
    const val CHUNK_SIZE = 256 * 1024 // 256 KB keeps RAM tiny while hitting max I/O throughput
    const val ENCRYPTED_EXTENSION = ".khlk"
    const val TEMP_PREFIX = ".__khlk_tmp_"
    private const val VERIFIER_PLAINTEXT = "LOCK_PHONE_KEY_VERIFIER_V1"

    private val secureRandom = SecureRandom()

    fun generateSalt(): ByteArray = ByteArray(SALT_SIZE).also { secureRandom.nextBytes(it) }

    fun deriveAesKey(
        password: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun createKeyVerifier(keyBytes: ByteArray): ByteArray {
        val nonce = ByteArray(GCM_NONCE_SIZE).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(MAGIC)
        val ct = cipher.doFinal(VERIFIER_PLAINTEXT.toByteArray(Charsets.UTF_8))
        return ByteArray(nonce.size + ct.size).also {
            System.arraycopy(nonce, 0, it, 0, nonce.size)
            System.arraycopy(ct, 0, it, nonce.size, ct.size)
        }
    }

    fun verifyKey(keyBytes: ByteArray, verifierBlob: ByteArray): Boolean {
        if (verifierBlob.size <= GCM_NONCE_SIZE + 16) return false
        return try {
            val nonce = verifierBlob.copyOfRange(0, GCM_NONCE_SIZE)
            val ct = verifierBlob.copyOfRange(GCM_NONCE_SIZE, verifierBlob.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
            cipher.updateAAD(MAGIC)
            val pt = cipher.doFinal(ct)
            String(pt, Charsets.UTF_8) == VERIFIER_PLAINTEXT
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Encrypts [input] into [output] using AES-256-GCM chunked streaming.
     * Returns total plaintext bytes read and total ciphertext bytes written.
     */
    fun encryptStream(
        input: InputStream,
        output: OutputStream,
        keyBytes: ByteArray,
        metadata: VaultFileMetadata,
        onBytesRead: (Long) -> Unit = {}
    ): Pair<Long, Long> {
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val noncePrefix = ByteArray(NONCE_PREFIX_SIZE).also { secureRandom.nextBytes(it) }
        val metaJson = JSONObject()
            .put("name", metadata.originalName)
            .put("mime", metadata.mimeType)
            .put("size", metadata.originalSize)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val metaCipher = Cipher.getInstance("AES/GCM/NoPadding")
        val metaNonce = buildChunkNonce(noncePrefix, 0)
        val metaAad = buildChunkAad(0)
        metaCipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, metaNonce))
        metaCipher.updateAAD(metaAad)
        val encryptedMeta = metaCipher.doFinal(metaJson)

        val dataOut = DataOutputStream(BufferedOutputStream(output, CHUNK_SIZE))
        var totalWritten = 0L

        dataOut.write(MAGIC)
        dataOut.writeByte(VERSION.toInt())
        dataOut.write(noncePrefix)
        dataOut.writeInt(encryptedMeta.size)
        dataOut.write(encryptedMeta)
        totalWritten += MAGIC.size + 1 + NONCE_PREFIX_SIZE + 4 + encryptedMeta.size

        val bufferedIn = BufferedInputStream(input, CHUNK_SIZE)
        val buffer = ByteArray(CHUNK_SIZE)
        var chunkIndex = 1
        var totalPlainRead = 0L
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        while (true) {
            val read = readChunkFully(bufferedIn, buffer)
            if (read <= 0) break

            val chunkNonce = buildChunkNonce(noncePrefix, chunkIndex)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, chunkNonce))
            cipher.updateAAD(buildChunkAad(chunkIndex))
            val encryptedChunk = cipher.doFinal(buffer, 0, read)

            dataOut.writeInt(encryptedChunk.size)
            dataOut.write(encryptedChunk)

            totalPlainRead += read
            totalWritten += 4 + encryptedChunk.size
            chunkIndex++
            onBytesRead(read.toLong())
        }

        // Write terminal zero-length chunk marker so truncation attacks are detected reliably.
        dataOut.writeInt(0)
        totalWritten += 4
        dataOut.flush()
        buffer.fill(0)

        return totalPlainRead to totalWritten
    }

    /**
     * Reads and authenticates only the header metadata of a `.khlk` file without decrypting content.
     */
    fun readMetadata(input: InputStream, keyBytes: ByteArray): VaultFileMetadata {
        val dataIn = DataInputStream(BufferedInputStream(input, 8192))
        val header = parseHeader(dataIn, keyBytes)
        return header.metadata
    }

    /**
     * Decrypts [input] into [output], authenticating every chunk and verifying the end sentinel.
     * Returns the authenticated metadata and total plaintext bytes written.
     */
    fun decryptStream(
        input: InputStream,
        output: OutputStream,
        keyBytes: ByteArray,
        onBytesWritten: (Long) -> Unit = {}
    ): Pair<VaultFileMetadata, Long> {
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val dataIn = DataInputStream(BufferedInputStream(input, CHUNK_SIZE))
        val header = parseHeader(dataIn, keyBytes)
        val dataOut = BufferedOutputStream(output, CHUNK_SIZE)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        var chunkIndex = 1
        var totalWritten = 0L

        while (true) {
            val chunkLen = try {
                dataIn.readInt()
            } catch (e: EOFException) {
                throw CorruptedVaultFileException("الملف المشفّر غير مكتمل أو تالف")
            }
            if (chunkLen == 0) break
            if (chunkLen < 17 || chunkLen > CHUNK_SIZE + 64) {
                throw CorruptedVaultFileException("بنية البيانات المشفّرة غير صالحة")
            }

            val encryptedChunk = ByteArray(chunkLen)
            try {
                dataIn.readFully(encryptedChunk)
            } catch (_: EOFException) {
                throw CorruptedVaultFileException("تم قطع الملف المشفّر قبل اكتماله")
            }

            val chunkNonce = buildChunkNonce(header.noncePrefix, chunkIndex)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, chunkNonce))
            cipher.updateAAD(buildChunkAad(chunkIndex))

            val decrypted = try {
                cipher.doFinal(encryptedChunk)
            } catch (_: Exception) {
                throw InvalidVaultPasswordException("فشل التحقق من سلامة الملف أو كلمة السر غير صحيحة")
            }

            dataOut.write(decrypted)
            totalWritten += decrypted.size
            chunkIndex++
            onBytesWritten(decrypted.size.toLong())
        }

        dataOut.flush()
        return header.metadata to totalWritten
    }

    private data class ParsedHeader(
        val noncePrefix: ByteArray,
        val metadata: VaultFileMetadata
    )

    private fun parseHeader(dataIn: DataInputStream, keyBytes: ByteArray): ParsedHeader {
        val magic = ByteArray(MAGIC.size)
        try {
            dataIn.readFully(magic)
        } catch (_: EOFException) {
            throw CorruptedVaultFileException("الملف ليس بصيغة خزنة خاصة صالحة")
        }
        if (!magic.contentEquals(MAGIC)) {
            throw CorruptedVaultFileException("ترويسة الملف المشفّر غير معروفة")
        }

        val version = dataIn.readByte()
        if (version != VERSION) {
            throw CorruptedVaultFileException("إصدار التشفير غير مدعوم ($version)")
        }

        val noncePrefix = ByteArray(NONCE_PREFIX_SIZE)
        dataIn.readFully(noncePrefix)

        val metaLen = dataIn.readInt()
        if (metaLen <= 16 || metaLen > 64 * 1024) {
            throw CorruptedVaultFileException("حجم بيانات الملف المشفّر غير صالح")
        }

        val encryptedMeta = ByteArray(metaLen)
        dataIn.readFully(encryptedMeta)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, buildChunkNonce(noncePrefix, 0))
        )
        cipher.updateAAD(buildChunkAad(0))

        val plainMeta = try {
            cipher.doFinal(encryptedMeta)
        } catch (_: Exception) {
            throw InvalidVaultPasswordException("كلمة السر غير مطابقة لهذا الملف")
        }

        val json = JSONObject(String(plainMeta, Charsets.UTF_8))
        val metadata = VaultFileMetadata(
            originalName = json.getString("name"),
            mimeType = json.optString("mime", "application/octet-stream").ifBlank { "application/octet-stream" },
            originalSize = json.optLong("size", 0L)
        )
        return ParsedHeader(noncePrefix, metadata)
    }

    private fun readChunkFully(input: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read == -1) break
            offset += read
        }
        return offset
    }

    private fun buildChunkNonce(prefix: ByteArray, chunkIndex: Int): ByteArray {
        val out = ByteBuffer.allocate(GCM_NONCE_SIZE)
        out.put(prefix)
        out.putInt(chunkIndex)
        return out.array()
    }

    private fun buildChunkAad(chunkIndex: Int): ByteArray {
        val out = ByteBuffer.allocate(MAGIC.size + 1 + 4)
        out.put(MAGIC)
        out.put(VERSION)
        out.putInt(chunkIndex)
        return out.array()
    }
}
