package com.example.netpulse.crypto

import android.content.Context
import android.content.Intent
import android.security.KeyChain
import androidx.core.content.FileProvider
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.ExtendedKeyUsage
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.asn1.x509.KeyPurposeId
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.cert.jcajce.JcaX509CertificateHolder
import org.bouncycastle.cert.jcajce.JcaX509ExtensionUtils
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.openssl.jcajce.JcaPEMWriter
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FileWriter
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Security
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

data class CaInfo(
    val commonName: String,
    val sha256Fingerprint: String,
    val notBefore: String,
    val notAfter: String,
    val certFilePath: String,
    val isReady: Boolean
)

/**
 * Real X.509 Root CA and dynamic per-host leaf TLS certificate generator powered by BouncyCastle.
 * Stores the Root CA inside app-private filesDir/ca/ and caches signed leaf SSLContexts per host.
 */
class CertificateAuthority(private val context: Context) {
    private val caDir = File(context.filesDir, "ca").apply { mkdirs() }
    private val certPemFile = File(caDir, "NetPulse_CA.crt")
    private val keyDerFile = File(caDir, "NetPulse_CA.key")
    private val bcProvider = BouncyCastleProvider()

    private val leafCache = ConcurrentHashMap<String, SSLContext>()
    private var rootCert: X509Certificate? = null
    private var rootKey: PrivateKey? = null
    private val random = SecureRandom()

    init {
        // Keep Android's built-in provider intact; we use standard JCA RSA signing and
        // CertificateFactory parsing to prevent stripped-BC provider mismatches on OEM ROMs.
        if (Security.getProvider("BC") == null) {
            runCatching { Security.addProvider(bcProvider) }
        }
    }

    @Synchronized
    fun ensureInitialized(): Boolean {
        if (rootCert != null && rootKey != null) return true
        if (certPemFile.exists() && keyDerFile.exists()) {
            val loaded = runCatching {
                val cf = CertificateFactory.getInstance("X.509")
                val cert = FileInputStream(certPemFile).use { cf.generateCertificate(it) as X509Certificate }
                val keyBytes = keyDerFile.readBytes()
                val kf = KeyFactory.getInstance("RSA")
                val key = kf.generatePrivate(PKCS8EncodedKeySpec(keyBytes))
                cert to key
            }.getOrNull()
            if (loaded != null) {
                rootCert = loaded.first
                rootKey = loaded.second
                return true
            }
        }
        return regenerateRootCa()
    }

    @Synchronized
    fun regenerateRootCa(): Boolean = runCatching {
        leafCache.clear()
        val kp = generateRsaKeyPair(2048)
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 24L * 60 * 60 * 1000)
        val notAfter = Date(now + 10L * 365 * 24 * 60 * 60 * 1000)
        val subject = X500Name("CN=NetPulse Local Root CA, O=NetPulse Inspector, OU=Debug Proxy")
        val serial = BigInteger(128, random).abs().add(BigInteger.ONE)

        val builder = JcaX509v3CertificateBuilder(
            subject, serial, notBefore, notAfter, subject, kp.public
        )
        val extUtils = JcaX509ExtensionUtils()
        builder.addExtension(Extension.basicConstraints, true, BasicConstraints(true))
        builder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.keyCertSign or KeyUsage.cRLSign or KeyUsage.digitalSignature)
        )
        builder.addExtension(Extension.subjectKeyIdentifier, false, extUtils.createSubjectKeyIdentifier(kp.public))

        val signer = JcaContentSignerBuilder("SHA256withRSA").build(kp.private)
        val holder = builder.build(signer)
        val cert = parseX509(holder.encoded)

        JcaPEMWriter(FileWriter(certPemFile)).use { it.writeObject(cert) }
        FileOutputStream(keyDerFile).use { it.write(kp.private.encoded) }

        rootCert = cert
        rootKey = kp.private
        true
    }.getOrDefault(false)

    fun getCaInfo(): CaInfo {
        ensureInitialized()
        val cert = rootCert ?: return CaInfo(
            commonName = "NetPulse Local Root CA",
            sha256Fingerprint = "—",
            notBefore = "—",
            notAfter = "—",
            certFilePath = certPemFile.absolutePath,
            isReady = false
        )
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fp = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            .joinToString(":") { "%02X".format(it) }
        return CaInfo(
            commonName = cert.subjectX500Principal.name,
            sha256Fingerprint = fp,
            notBefore = fmt.format(cert.notBefore),
            notAfter = fmt.format(cert.notAfter),
            certFilePath = certPemFile.absolutePath,
            isReady = true
        )
    }

    fun getCertFile(): File {
        ensureInitialized()
        return certPemFile
    }

    fun buildInstallCertIntent(): Intent {
        ensureInitialized()
        return KeyChain.createInstallIntent().apply {
            putExtra(KeyChain.EXTRA_CERTIFICATE, certPemFile.readBytes())
            putExtra(KeyChain.EXTRA_NAME, "NetPulse Local Root CA")
        }
    }

    fun buildShareCertIntent(): Intent {
        ensureInitialized()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", certPemFile)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/x-x509-ca-cert"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "NetPulse_CA.crt")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun getSslContextForHost(host: String): SSLContext {
        val cleanHost = host.trim().lowercase(Locale.ROOT).ifBlank { "localhost" }
        leafCache[cleanHost]?.let { return it }
        ensureInitialized()
        val caCert = rootCert ?: error("Root CA not initialized")
        val caPrivateKey = rootKey ?: error("Root CA private key missing")

        if (leafCache.size > 160) {
            leafCache.clear()
        }

        val leafKp = generateRsaKeyPair(2048)
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 24L * 60 * 60 * 1000)
        val notAfter = Date(now + 365L * 24 * 60 * 60 * 1000)
        // Use exact DER-encoded Issuer DN from caCert so RFC2253 ordering never breaks validation!
        val issuer = JcaX509CertificateHolder(caCert).subject
        val subject = X500Name("CN=$cleanHost")
        val serial = BigInteger(128, random).abs().add(BigInteger.ONE)

        val extUtils = JcaX509ExtensionUtils()
        val builder = JcaX509v3CertificateBuilder(
            issuer, serial, notBefore, notAfter, subject, leafKp.public
        )
        builder.addExtension(Extension.basicConstraints, false, BasicConstraints(false))
        builder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.digitalSignature or KeyUsage.keyEncipherment)
        )
        builder.addExtension(
            Extension.extendedKeyUsage,
            false,
            ExtendedKeyUsage(KeyPurposeId.id_kp_serverAuth)
        )
        builder.addExtension(
            Extension.subjectKeyIdentifier,
            false,
            extUtils.createSubjectKeyIdentifier(leafKp.public)
        )
        builder.addExtension(
            Extension.authorityKeyIdentifier,
            false,
            extUtils.createAuthorityKeyIdentifier(caCert)
        )

        val isIp = isIpAddress(cleanHost)
        val altNames = mutableListOf(
            if (isIp) GeneralName(GeneralName.iPAddress, cleanHost)
            else GeneralName(GeneralName.dNSName, cleanHost)
        )
        if (!isIp && !cleanHost.startsWith("*.")) {
            altNames.add(GeneralName(GeneralName.dNSName, "*.$cleanHost"))
        }
        builder.addExtension(
            Extension.subjectAlternativeName,
            false,
            GeneralNames(altNames.toTypedArray())
        )

        val signer = JcaContentSignerBuilder("SHA256withRSA").build(caPrivateKey)
        val holder = builder.build(signer)
        val leafCert = parseX509(holder.encoded)

        val storePass = "netpulse".toCharArray()
        val ks = KeyStore.getInstance("PKCS12").apply {
            load(null, null)
            setKeyEntry("server", leafKp.private, storePass, arrayOf(leafCert, caCert))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(ks, storePass)
        }
        val sslCtx = SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, null, random)
        }
        leafCache[cleanHost] = sslCtx
        return sslCtx
    }

    private fun parseX509(derBytes: ByteArray): X509Certificate {
        val cf = CertificateFactory.getInstance("X.509")
        return ByteArrayInputStream(derBytes).use { cf.generateCertificate(it) as X509Certificate }
    }

    private fun generateRsaKeyPair(bits: Int): KeyPair {
        val gen = KeyPairGenerator.getInstance("RSA")
        gen.initialize(bits, random)
        return gen.generateKeyPair()
    }

    private fun isIpAddress(host: String): Boolean {
        val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        return ipv4.matches(host) || host.contains(":")
    }
}
