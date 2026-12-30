package com.example

import com.example.lockphone.crypto.AesVaultEngine
import com.example.lockphone.crypto.CorruptedVaultFileException
import com.example.lockphone.crypto.InvalidVaultPasswordException
import com.example.lockphone.crypto.VaultFileMetadata
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AesVaultEngineTest {

    @Test
    fun `encrypt and decrypt multi-chunk file matches byte for byte`() {
        val salt = AesVaultEngine.generateSalt()
        val key = AesVaultEngine.deriveAesKey("MyStrong@2026".toCharArray(), salt, iterations = 10_000)
        val verifier = AesVaultEngine.createKeyVerifier(key)
        assertTrue(AesVaultEngine.verifyKey(key, verifier))

        // > 2 chunks of 256 KB so multi-chunk nonce/AAD sequencing is exercised
        val plaintext = Random(42).nextBytes(600 * 1024 + 137)
        val meta = VaultFileMetadata(
            originalName = "صورة_خاصة.jpg",
            mimeType = "image/jpeg",
            originalSize = plaintext.size.toLong()
        )

        val encryptedOut = ByteArrayOutputStream()
        val (readBytes, writtenBytes) = AesVaultEngine.encryptStream(
            input = ByteArrayInputStream(plaintext),
            output = encryptedOut,
            keyBytes = key,
            metadata = meta
        )
        assertEquals(plaintext.size.toLong(), readBytes)
        assertTrue(writtenBytes > plaintext.size)

        val ciphertext = encryptedOut.toByteArray()
        val readMeta = AesVaultEngine.readMetadata(ByteArrayInputStream(ciphertext), key)
        assertEquals(meta.originalName, readMeta.originalName)
        assertEquals(meta.mimeType, readMeta.mimeType)
        assertEquals(meta.originalSize, readMeta.originalSize)

        val decryptedOut = ByteArrayOutputStream()
        val (_, decBytes) = AesVaultEngine.decryptStream(
            input = ByteArrayInputStream(ciphertext),
            output = decryptedOut,
            keyBytes = key
        )
        assertEquals(plaintext.size.toLong(), decBytes)
        assertArrayEquals(plaintext, decryptedOut.toByteArray())
    }

    @Test(expected = InvalidVaultPasswordException::class)
    fun `wrong password rejects decryption immediately`() {
        val salt = AesVaultEngine.generateSalt()
        val key = AesVaultEngine.deriveAesKey("CorrectPass".toCharArray(), salt, iterations = 10_000)
        val wrongKey = AesVaultEngine.deriveAesKey("WrongPass!".toCharArray(), salt, iterations = 10_000)

        assertFalse(AesVaultEngine.verifyKey(wrongKey, AesVaultEngine.createKeyVerifier(key)))

        val encOut = ByteArrayOutputStream()
        AesVaultEngine.encryptStream(
            ByteArrayInputStream("top secret".toByteArray()),
            encOut,
            key,
            VaultFileMetadata("secret.txt", "text/plain", 10L)
        )

        AesVaultEngine.decryptStream(
            ByteArrayInputStream(encOut.toByteArray()),
            ByteArrayOutputStream(),
            wrongKey
        )
    }

    @Test(expected = CorruptedVaultFileException::class)
    fun `truncated encrypted file fails authentication`() {
        val salt = AesVaultEngine.generateSalt()
        val key = AesVaultEngine.deriveAesKey("Pass1234".toCharArray(), salt, iterations = 10_000)
        val plaintext = Random(7).nextBytes(300 * 1024)

        val encOut = ByteArrayOutputStream()
        AesVaultEngine.encryptStream(
            ByteArrayInputStream(plaintext),
            encOut,
            key,
            VaultFileMetadata("big.bin", "application/octet-stream", plaintext.size.toLong())
        )

        val full = encOut.toByteArray()
        val truncated = full.copyOfRange(0, full.size - 10)
        AesVaultEngine.decryptStream(ByteArrayInputStream(truncated), ByteArrayOutputStream(), key)
    }

    @Test(expected = InvalidVaultPasswordException::class)
    fun `single flipped bit in ciphertext triggers GCM auth failure`() {
        val salt = AesVaultEngine.generateSalt()
        val key = AesVaultEngine.deriveAesKey("BitFlip!9".toCharArray(), salt, iterations = 10_000)
        val plaintext = "hello encrypted vault!".toByteArray()

        val encOut = ByteArrayOutputStream()
        AesVaultEngine.encryptStream(
            ByteArrayInputStream(plaintext),
            encOut,
            key,
            VaultFileMetadata("msg.txt", "text/plain", plaintext.size.toLong())
        )

        val tampered = encOut.toByteArray()
        tampered[tampered.size - 12] = (tampered[tampered.size - 12].toInt() xor 0xFF).toByte()
        AesVaultEngine.decryptStream(ByteArrayInputStream(tampered), ByteArrayOutputStream(), key)
    }
}
