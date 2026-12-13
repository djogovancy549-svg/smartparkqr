package com.example.data.crypto

import com.example.domain.model.ParkingSection
import java.nio.charset.StandardCharsets
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Mirrors SmartPark Admin Apps Script cryptography & ID conventions:
 * - ID Transaksi format: PRK-S{1..5}-{yyyyMMddHHmmss}-{4digit}
 * - QR Token format: {idTransaksi}.{16-char uppercase HMAC-SHA256 hex}
 */
object SmartParkCrypto {

    const val DEFAULT_LOCAL_SECRET = "SMARTPARK-LOCAL-GATE-KEY-2026"

    fun generateSecureQrToken(
        idTransaksi: String,
        kategoriApiValue: String,
        saldoAktif: Int,
        secretKey: String = DEFAULT_LOCAL_SECRET,
    ): String {
        val rawMessage = "$idTransaksi|$kategoriApiValue|$saldoAktif"
        val signatureHex = computeHmacSha256Hex(rawMessage, secretKey).take(16).uppercase()
        return "$idTransaksi.$signatureHex"
    }

    fun verifyQrTokenSignature(
        qrToken: String,
        kategoriApiValue: String,
        saldoAktif: Int,
        secretKey: String = DEFAULT_LOCAL_SECRET,
    ): Boolean {
        val parts = qrToken.trim().split(".")
        if (parts.size != 2) return false
        val idTransaksi = parts[0].trim().uppercase()
        val providedSig = parts[1].trim().uppercase()
        val expectedToken = generateSecureQrToken(idTransaksi, kategoriApiValue, saldoAktif, secretKey)
        val expectedSig = expectedToken.substringAfter(".")
        return providedSig == expectedSig
    }

    fun extractTransactionId(rawInput: String): String {
        val trimmed = rawInput.trim().uppercase()
        return if (trimmed.contains(".")) {
            trimmed.substringBefore(".").trim()
        } else {
            trimmed
        }
    }

    fun isFullQrToken(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        val dotIdx = trimmed.indexOf('.')
        return dotIdx > 0 && dotIdx < trimmed.length - 1
    }

    /**
     * Automatically detects which of the 5 Sections (Section_1 .. Section_5)
     * a transaction ID or QR token belongs to (e.g., PRK-S3-... -> SECTION_3).
     */
    fun parseSectionFromId(idOrToken: String): ParkingSection? {
        val id = extractTransactionId(idOrToken)
        val match = Regex("""PRK-S([1-5])-""").find(id) ?: return null
        val secNum = match.groupValues[1].toIntOrNull() ?: return null
        return ParkingSection.fromNumber(secNum)
    }

    private fun computeHmacSha256Hex(message: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val bytes = mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { byte -> "%02X".format(byte) }
    }
}
