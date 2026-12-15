package com.smartremote.ewelink.remote

import java.math.BigInteger
import java.util.Locale

/**
 * Decodes Bytello 6-char Base32 PIN codes (RemotePinCode.kt) or plain IP[:port] strings.
 */
object BytelloPinDecoder {
    private const val BASE32_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUV"

    private val portMap = mapOf(
        "00" to 8125,
        "01" to 8126,
        "10" to 8127,
        "11" to 8128
    )

    data class Endpoint(val ip: String, val port: Int)

    fun parseInput(raw: String): Endpoint? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        // Check IP[:port] first
        val ipv4Regex = Regex("""^(\d{1,3}(?:\.\d{1,3}){3})(?::(\d{1,5}))?$""")
        val match = ipv4Regex.matchEntire(text)
        if (match != null) {
            val ip = match.groupValues[1]
            val octets = ip.split('.').mapNotNull { it.toIntOrNull() }
            if (octets.size == 4 && octets.all { it in 0..255 }) {
                val port = match.groupValues[2].toIntOrNull() ?: 8125
                return Endpoint(ip, port)
            }
            return null
        }

        return decodePinCode(text)
    }

    fun decodePinCode(rawCode: String): Endpoint? {
        val normalized = rawCode.trim()
            .uppercase(Locale.US)
            .replace('W', '0')
            .replace('X', '1')

        if (normalized.length != 6) return null

        var value = BigInteger.ZERO
        val base = BigInteger.valueOf(32)
        for (ch in normalized) {
            val idx = BASE32_ALPHABET.indexOf(ch)
            if (idx < 0) return null
            value = value.multiply(base).add(BigInteger.valueOf(idx.toLong()))
        }

        val bits = value.toString(2).padStart(30, '0')
        if (bits.length != 30) return null

        val prefixBits = bits.substring(0, 2)
        val b2 = bits.substring(2, 10).toInt(2)
        val b3 = bits.substring(10, 18).toInt(2)
        val b4 = bits.substring(18, 26).toInt(2)
        val portBits = bits.substring(26, 28)

        val ip = when (prefixBits) {
            "00" -> "10.$b2.$b3.$b4"
            "01" -> "172.$b2.$b3.$b4"
            "10" -> "192.168.$b3.$b4"
            else -> return null
        }
        val port = portMap[portBits] ?: 8125
        return Endpoint(ip, port)
    }
}
