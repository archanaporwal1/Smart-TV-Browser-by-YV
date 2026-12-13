package com.example.vpn

import java.nio.ByteBuffer
import java.util.Locale

data class ParsedUdpDnsPacket(
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray,
    val queryDomain: String,
    val qType: Int
)

/**
 * Pure Kotlin IPv4 + UDP + DNS wire codec used by [BrowserVpnService] to intercept
 * virtual DNS packets (10.88.0.1:53), sinkhole ad/tracker domains, and wrap DoH replies.
 */
object DnsPacketCodec {

    private const val IPV4_HEADER_MIN = 20
    private const val UDP_HEADER_LEN = 8
    private const val UDP_PROTOCOL = 17
    private const val DNS_PORT = 53
    private const val DNS_HEADER_LEN = 12

    fun parseIpv4UdpDns(packet: ByteArray, length: Int): ParsedUdpDnsPacket? {
        if (length < IPV4_HEADER_MIN + UDP_HEADER_LEN + DNS_HEADER_LEN) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < IPV4_HEADER_MIN || length < ihl + UDP_HEADER_LEN + DNS_HEADER_LEN) return null

        val totalLen = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
        val effectiveLen = minOf(length, if (totalLen > 0) totalLen else length)
        if (effectiveLen < ihl + UDP_HEADER_LEN + DNS_HEADER_LEN) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != UDP_PROTOCOL) return null

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        if (dstPort != DNS_PORT) return null

        val udpLen = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
        if (udpLen < UDP_HEADER_LEN + DNS_HEADER_LEN) return null

        val dnsEnd = minOf(effectiveLen, ihl + udpLen)
        if (dnsEnd <= ihl + UDP_HEADER_LEN + DNS_HEADER_LEN - 1) return null

        val dnsPayload = packet.copyOfRange(ihl + UDP_HEADER_LEN, dnsEnd)
        val question = parseDnsQuestion(dnsPayload) ?: return null

        return ParsedUdpDnsPacket(
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            queryDomain = question.first,
            qType = question.second
        )
    }

    fun parseDnsQuestion(dnsPayload: ByteArray): Pair<String, Int>? {
        if (dnsPayload.size < DNS_HEADER_LEN + 5) return null
        val qdCount = ((dnsPayload[4].toInt() and 0xFF) shl 8) or (dnsPayload[5].toInt() and 0xFF)
        if (qdCount < 1) return null

        var pos = DNS_HEADER_LEN
        val labels = ArrayList<String>(6)
        var guard = 0
        while (pos < dnsPayload.size && guard < 128) {
            guard++
            val len = dnsPayload[pos].toInt() and 0xFF
            if (len == 0) {
                pos++
                break
            }
            // Reject compressed pointer in question name for safety
            if ((len and 0xC0) == 0xC0) return null
            pos++
            if (pos + len > dnsPayload.size) return null
            val label = String(dnsPayload, pos, len, Charsets.US_ASCII).lowercase(Locale.ROOT)
            labels.add(label)
            pos += len
        }
        if (labels.isEmpty() || pos + 4 > dnsPayload.size) return null
        val qType = ((dnsPayload[pos].toInt() and 0xFF) shl 8) or (dnsPayload[pos + 1].toInt() and 0xFF)
        return labels.joinToString(".") to qType
    }

    /**
     * Builds a minimal test or client DNS query payload for a hostname.
     */
    fun buildDnsQueryPayload(txId: Int, domain: String, qType: Int = 1): ByteArray {
        val labels = domain.trim().trimEnd('.').split('.').filter { it.isNotEmpty() }
        val sizeEstimate = DNS_HEADER_LEN + labels.sumOf { 1 + it.length } + 1 + 4
        val buf = ByteBuffer.allocate(sizeEstimate)
        buf.putShort(txId.toShort())
        buf.putShort(0x0100.toShort()) // RD=1
        buf.putShort(1) // QDCOUNT=1
        buf.putShort(0) // ANCOUNT=0
        buf.putShort(0) // NSCOUNT=0
        buf.putShort(0) // ARCOUNT=0
        labels.forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            buf.put(bytes.size.toByte())
            buf.put(bytes)
        }
        buf.put(0)
        buf.putShort(qType.toShort())
        buf.putShort(1) // QCLASS=IN
        return buf.array()
    }

    /**
     * Constructs an immediate local sinkhole DNS reply (0.0.0.0 for A, :: for AAAA,
     * empty NOERROR for other query types such as HTTPS/SVCB).
     */
    fun buildSinkholeDnsResponse(queryPayload: ByteArray, qType: Int): ByteArray {
        if (queryPayload.size < DNS_HEADER_LEN + 5) return ByteArray(0)
        var pos = DNS_HEADER_LEN
        while (pos < queryPayload.size) {
            val len = queryPayload[pos].toInt() and 0xFF
            pos++
            if (len == 0) break
            pos += len
        }
        val questionEnd = minOf(queryPayload.size, pos + 4)
        val questionSectionLen = questionEnd - DNS_HEADER_LEN

        val answerDataLen = when (qType) {
            1 -> 4   // IPv4 0.0.0.0
            28 -> 16 // IPv6 ::
            else -> 0
        }
        val hasAnswer = answerDataLen > 0
        val answerLen = if (hasAnswer) 12 + answerDataLen else 0
        val out = ByteArray(DNS_HEADER_LEN + questionSectionLen + answerLen)

        // Transaction ID
        out[0] = queryPayload[0]
        out[1] = queryPayload[1]
        // Flags: QR=1, preserve RD, RA=1, RCODE=0
        val rd = queryPayload[2].toInt() and 0x01
        out[2] = (0x80 or rd).toByte()
        out[3] = 0x80.toByte()
        // QDCOUNT = 1
        out[4] = 0
        out[5] = 1
        // ANCOUNT = 1 or 0
        out[6] = 0
        out[7] = if (hasAnswer) 1 else 0
        // NSCOUNT = 0, ARCOUNT = 0 (already 0)

        System.arraycopy(queryPayload, DNS_HEADER_LEN, out, DNS_HEADER_LEN, questionSectionLen)

        if (hasAnswer) {
            var aPos = DNS_HEADER_LEN + questionSectionLen
            // Name pointer to offset 12 (0xC00C)
            out[aPos++] = 0xC0.toByte()
            out[aPos++] = 0x0C.toByte()
            // TYPE
            out[aPos++] = ((qType ushr 8) and 0xFF).toByte()
            out[aPos++] = (qType and 0xFF).toByte()
            // CLASS IN (1)
            out[aPos++] = 0
            out[aPos++] = 1
            // TTL = 120s
            out[aPos++] = 0
            out[aPos++] = 0
            out[aPos++] = 0
            out[aPos++] = 120
            // RDLENGTH
            out[aPos++] = ((answerDataLen ushr 8) and 0xFF).toByte()
            out[aPos++] = (answerDataLen and 0xFF).toByte()
            // RDATA bytes remain all zeros (0.0.0.0 or ::)
        }
        return out
    }

    /**
     * Constructs an immediate SERVFAIL (RCODE = 2) reply so clients fail fast rather than blocking
     * when upstream DoH and fallback UDP DNS are unreachable.
     */
    fun buildServfailDnsResponse(queryPayload: ByteArray): ByteArray {
        if (queryPayload.size < DNS_HEADER_LEN + 5) return ByteArray(0)
        var pos = DNS_HEADER_LEN
        while (pos < queryPayload.size) {
            val len = queryPayload[pos].toInt() and 0xFF
            pos++
            if (len == 0) break
            if ((len and 0xC0) == 0xC0) return ByteArray(0)
            pos += len
        }
        val questionEnd = minOf(queryPayload.size, pos + 4)
        val out = ByteArray(questionEnd)
        System.arraycopy(queryPayload, 0, out, 0, questionEnd)
        val rd = queryPayload[2].toInt() and 0x01
        out[2] = (0x80 or rd).toByte()
        out[3] = 0x82.toByte() // RA=1, RCODE=2 (SERVFAIL)
        out[4] = 0
        out[5] = 1
        out[6] = 0
        out[7] = 0
        out[8] = 0
        out[9] = 0
        out[10] = 0
        out[11] = 0
        return out
    }

    /**
     * Extracts IPv4 A-record bytes from a DNS response payload for bootstrap resolution.
     */
    fun extractARecordBytes(dnsResponse: ByteArray): List<ByteArray> {
        if (dnsResponse.size < DNS_HEADER_LEN) return emptyList()
        val qdCount = ((dnsResponse[4].toInt() and 0xFF) shl 8) or (dnsResponse[5].toInt() and 0xFF)
        val anCount = ((dnsResponse[6].toInt() and 0xFF) shl 8) or (dnsResponse[7].toInt() and 0xFF)
        if (anCount <= 0) return emptyList()

        var pos = DNS_HEADER_LEN
        repeat(qdCount) {
            pos = skipDnsName(dnsResponse, pos) ?: return emptyList()
            if (pos + 4 > dnsResponse.size) return emptyList()
            pos += 4
        }

        val ips = ArrayList<ByteArray>(anCount)
        repeat(anCount) {
            pos = skipDnsName(dnsResponse, pos) ?: return ips
            if (pos + 10 > dnsResponse.size) return ips
            val type = ((dnsResponse[pos].toInt() and 0xFF) shl 8) or (dnsResponse[pos + 1].toInt() and 0xFF)
            val rdLength = ((dnsResponse[pos + 8].toInt() and 0xFF) shl 8) or (dnsResponse[pos + 9].toInt() and 0xFF)
            pos += 10
            if (pos + rdLength > dnsResponse.size) return ips
            if (type == 1 && rdLength == 4) {
                ips.add(dnsResponse.copyOfRange(pos, pos + 4))
            }
            pos += rdLength
        }
        return ips
    }

    private fun skipDnsName(data: ByteArray, startPos: Int): Int? {
        var pos = startPos
        var guard = 0
        while (pos < data.size && guard < 128) {
            guard++
            val len = data[pos].toInt() and 0xFF
            if (len == 0) return pos + 1
            if ((len and 0xC0) == 0xC0) {
                return if (pos + 2 <= data.size) pos + 2 else null
            }
            pos += 1 + len
        }
        return null
    }

    /**
     * Wraps a DNS wire response inside a complete IPv4 + UDP packet addressed back to the client.
     */
    fun buildIpv4UdpResponse(
        srcIp: ByteArray,
        dstIp: ByteArray,
        srcPort: Int,
        dstPort: Int,
        dnsResponse: ByteArray
    ): ByteArray {
        val udpLen = UDP_HEADER_LEN + dnsResponse.size
        val totalLen = IPV4_HEADER_MIN + udpLen
        val out = ByteArray(totalLen)

        // IPv4 Header (20 bytes)
        out[0] = 0x45.toByte() // Version 4, IHL 5
        out[1] = 0x00
        out[2] = ((totalLen ushr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = 0
        out[5] = 1
        out[6] = 0x40.toByte() // Don't fragment
        out[7] = 0
        out[8] = 64 // TTL
        out[9] = UDP_PROTOCOL.toByte()
        // Bytes 10..11 checksum computed below
        System.arraycopy(srcIp, 0, out, 12, 4)
        System.arraycopy(dstIp, 0, out, 16, 4)

        val ipSum = onesComplementChecksum(out, 0, IPV4_HEADER_MIN)
        out[10] = ((ipSum ushr 8) and 0xFF).toByte()
        out[11] = (ipSum and 0xFF).toByte()

        // UDP Header (8 bytes) at offset 20
        val uOff = IPV4_HEADER_MIN
        out[uOff] = ((srcPort ushr 8) and 0xFF).toByte()
        out[uOff + 1] = (srcPort and 0xFF).toByte()
        out[uOff + 2] = ((dstPort ushr 8) and 0xFF).toByte()
        out[uOff + 3] = (dstPort and 0xFF).toByte()
        out[uOff + 4] = ((udpLen ushr 8) and 0xFF).toByte()
        out[uOff + 5] = (udpLen and 0xFF).toByte()
        // Bytes uOff+6..uOff+7 UDP checksum

        System.arraycopy(dnsResponse, 0, out, uOff + UDP_HEADER_LEN, dnsResponse.size)

        val udpSum = computeUdpChecksum(srcIp, dstIp, out, uOff, udpLen)
        out[uOff + 6] = ((udpSum ushr 8) and 0xFF).toByte()
        out[uOff + 7] = (udpSum and 0xFF).toByte()

        return out
    }

    private fun onesComplementChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        val end = offset + length
        while (i + 1 < end) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if (i < end) {
            sum += (data[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFFL) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFFL).toInt()
    }

    private fun computeUdpChecksum(
        srcIp: ByteArray,
        dstIp: ByteArray,
        packet: ByteArray,
        udpOffset: Int,
        udpLen: Int
    ): Int {
        var sum = 0L
        sum += ((srcIp[0].toInt() and 0xFF) shl 8) or (srcIp[1].toInt() and 0xFF)
        sum += ((srcIp[2].toInt() and 0xFF) shl 8) or (srcIp[3].toInt() and 0xFF)
        sum += ((dstIp[0].toInt() and 0xFF) shl 8) or (dstIp[1].toInt() and 0xFF)
        sum += ((dstIp[2].toInt() and 0xFF) shl 8) or (dstIp[3].toInt() and 0xFF)
        sum += UDP_PROTOCOL.toLong()
        sum += udpLen.toLong()

        var i = udpOffset
        val end = udpOffset + udpLen
        while (i + 1 < end) {
            val word = ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if (i < end) {
            sum += (packet[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFFL) + (sum ushr 16)
        }
        val result = (sum.inv() and 0xFFFFL).toInt()
        return if (result == 0) 0xFFFF else result
    }
}

object VpnDohBootstrap {
    private val hostToIps: Map<String, List<String>> = mapOf(
        "dns.adguard-dns.com" to listOf("94.140.14.14", "94.140.15.15"),
        "security.cloudflare-dns.com" to listOf("1.1.1.2", "1.0.0.2"),
        "dns.quad9.net" to listOf("9.9.9.9", "149.112.112.112"),
        "dns.google" to listOf("8.8.8.8", "8.8.4.4")
    )

    fun isDohBootstrapHost(host: String?): Boolean {
        val clean = host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
        return clean in hostToIps
    }

    fun lookupBootstrapIps(host: String?): List<String> {
        val clean = host?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
        return hostToIps[clean].orEmpty()
    }
}
