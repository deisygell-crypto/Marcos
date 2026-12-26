package com.example.netpulse.vpn

/**
 * Pure Kotlin binary IPv4 packet inspector extracting real destination IPs, ports,
 * DNS query hostnames (UDP 53), and TLS ClientHello SNI server names (TCP 443).
 */
data class ParsedPacket(
    val protocol: Int, // 6 = TCP, 17 = UDP
    val srcIp: String,
    val dstIp: String,
    val srcPort: Int,
    val dstPort: Int,
    val totalLength: Int,
    val dnsQueryDomain: String? = null,
    val tlsSniHost: String? = null
)

object PacketParser {
    const val PROTO_TCP = 6
    const val PROTO_UDP = 17

    fun parseIpv4(packet: ByteArray, length: Int): ParsedPacket? {
        if (length < 20) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        val proto = packet[9].toInt() and 0xFF
        if (proto != PROTO_TCP && proto != PROTO_UDP) return null

        val srcIp = "${u8(packet, 12)}.${u8(packet, 13)}.${u8(packet, 14)}.${u8(packet, 15)}"
        val dstIp = "${u8(packet, 16)}.${u8(packet, 17)}.${u8(packet, 18)}.${u8(packet, 19)}"
        val srcPort = u16(packet, ihl)
        val dstPort = u16(packet, ihl + 2)

        var dnsDomain: String? = null
        var sniHost: String? = null

        if (proto == PROTO_UDP && dstPort == 53) {
            val payloadStart = ihl + 8
            if (length > payloadStart + 12) {
                dnsDomain = parseDnsQueryName(packet, payloadStart, length)
            }
        } else if (proto == PROTO_TCP && length >= ihl + 20) {
            val dataOffset = ((packet[ihl + 12].toInt() ushr 4) and 0x0F) * 4
            val payloadStart = ihl + dataOffset
            if (length > payloadStart + 5) {
                sniHost = parseTlsClientHelloSni(packet, payloadStart, length)
            }
        }

        return ParsedPacket(
            protocol = proto,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            totalLength = length,
            dnsQueryDomain = dnsDomain,
            tlsSniHost = sniHost
        )
    }

    private fun parseDnsQueryName(buf: ByteArray, start: Int, limit: Int): String? {
        // Skip 12-byte DNS header
        var pos = start + 12
        val labels = mutableListOf<String>()
        var guard = 0
        while (pos < limit && guard++ < 64) {
            val len = u8(buf, pos)
            if (len == 0) break
            if (len > 63 || pos + 1 + len > limit) return null
            labels.add(String(buf, pos + 1, len, Charsets.US_ASCII))
            pos += 1 + len
        }
        return labels.takeIf { it.isNotEmpty() }?.joinToString(".")
    }

    /**
     * Parses TLS ClientHello record -> Handshake -> Extensions -> server_name (0x0000).
     */
    fun parseTlsClientHelloSni(buf: ByteArray, start: Int, limit: Int): String? {
        if (start + 5 > limit) return null
        val contentType = u8(buf, start)
        if (contentType != 0x16) return null // TLS Handshake
        var pos = start + 5
        if (pos + 38 > limit) return null
        if (u8(buf, pos) != 0x01) return null // ClientHello
        pos += 1 + 3 + 2 + 32 // type + len(3) + version(2) + random(32)
        if (pos >= limit) return null
        // Session ID
        val sessionIdLen = u8(buf, pos)
        pos += 1 + sessionIdLen
        if (pos + 2 > limit) return null
        // Cipher Suites
        val cipherLen = u16(buf, pos)
        pos += 2 + cipherLen
        if (pos >= limit) return null
        // Compression Methods
        val compLen = u8(buf, pos)
        pos += 1 + compLen
        if (pos + 2 > limit) return null
        // Extensions
        val extTotalLen = u16(buf, pos)
        pos += 2
        val extEnd = (pos + extTotalLen).coerceAtMost(limit)
        while (pos + 4 <= extEnd) {
            val extType = u16(buf, pos)
            val extLen = u16(buf, pos + 2)
            pos += 4
            if (pos + extLen > extEnd) break
            if (extType == 0x0000 && extLen >= 5) {
                // server_name list
                val listLen = u16(buf, pos)
                var sPos = pos + 2
                val sEnd = (sPos + listLen).coerceAtMost(pos + extLen)
                while (sPos + 3 <= sEnd) {
                    val nameType = u8(buf, sPos)
                    val nameLen = u16(buf, sPos + 1)
                    sPos += 3
                    if (sPos + nameLen > sEnd) break
                    if (nameType == 0) {
                        val host = String(buf, sPos, nameLen, Charsets.US_ASCII)
                        if (host.contains(".")) return host
                    }
                    sPos += nameLen
                }
            }
            pos += extLen
        }
        return null
    }

    private fun u8(buf: ByteArray, idx: Int): Int = buf[idx].toInt() and 0xFF
    private fun u16(buf: ByteArray, idx: Int): Int = ((buf[idx].toInt() and 0xFF) shl 8) or (buf[idx + 1].toInt() and 0xFF)
}
