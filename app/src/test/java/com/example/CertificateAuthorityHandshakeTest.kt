package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.netpulse.crypto.CertificateAuthority
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileInputStream
import java.net.ServerSocket
import java.net.Socket
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CertificateAuthorityHandshakeTest {

    @Test
    fun leafCertMatchesRootCaIssuerAndCompletesTlsHandshake() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val ca = CertificateAuthority(ctx)
        assertTrue("Root CA should initialize", ca.ensureInitialized())

        val cf = CertificateFactory.getInstance("X.509")
        val rootCert = FileInputStream(ca.getCertFile()).use {
            cf.generateCertificate(it) as X509Certificate
        }

        val serverSslCtx = ca.getSslContextForHost("httpbin.org")

        val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setCertificateEntry("netpulse_ca", rootCert)
        }
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
            init(ks)
        }
        val clientSslCtx = SSLContext.getInstance("TLS").apply {
            init(null, tmf.trustManagers, null)
        }

        val serverSocket = ServerSocket(0)
        val port = serverSocket.localPort
        var serverErr: Throwable? = null
        var serverLeafIssuer: ByteArray? = null

        val serverThread = thread {
            try {
                serverSocket.accept().use { raw ->
                    val ssl = serverSslCtx.socketFactory.createSocket(raw, "httpbin.org", port, true) as SSLSocket
                    ssl.useClientMode = false
                    ssl.startHandshake()
                    val msg = ssl.inputStream.bufferedReader().readLine()
                    assertEquals("PING", msg)
                    ssl.outputStream.write("PONG\n".toByteArray())
                    ssl.outputStream.flush()
                    ssl.close()
                }
            } catch (t: Throwable) {
                serverErr = t
            } finally {
                serverSocket.close()
            }
        }

        Socket("127.0.0.1", port).use { raw ->
            val clientSsl = clientSslCtx.socketFactory.createSocket(raw, "httpbin.org", port, true) as SSLSocket
            clientSsl.useClientMode = true
            clientSsl.startHandshake()
            val chain = clientSsl.session.peerCertificates
            val leaf = chain[0] as X509Certificate
            serverLeafIssuer = leaf.issuerX500Principal.encoded
            leaf.verify(rootCert.publicKey)
            clientSsl.outputStream.write("PING\n".toByteArray())
            clientSsl.outputStream.flush()
            val reply = clientSsl.inputStream.bufferedReader().readLine()
            assertEquals("PONG", reply)
            clientSsl.close()
        }

        serverThread.join(5000)
        if (serverErr != null) throw AssertionError("Server TLS failed", serverErr)
        assertArrayEquals(
            "Leaf issuer DER must exactly match Root CA subject DER",
            rootCert.subjectX500Principal.encoded,
            serverLeafIssuer
        )
    }
}
