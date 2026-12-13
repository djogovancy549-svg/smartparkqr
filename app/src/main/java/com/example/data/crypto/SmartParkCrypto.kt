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
data class ParsedQrPayload(
    val rawToken: String,
    val transactionId: String,
    val section: ParkingSection,
    val signatureHex: String?,
    val hasValidSignatureFormat: Boolean,
)

object SmartParkCrypto {

    const val DEFAULT_LOCAL_SECRET = "SMARTPARK-LOCAL-GATE-KEY-2026"
    private val ID_PATTERN = Regex("""^PRK-S([1-5])-[A-Z0-9]+(?:-[A-Z0-9]+)*$""")
    private val SIG_HEX_PATTERN = Regex("""^[A-F0-9]{8,64}$""")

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

    fun normalizePlate(rawPlate: String): String {
        return rawPlate.trim().uppercase().replace(Regex("""\s+"""), "")
    }

    fun formatPlateDisplay(rawPlate: String): String {
        return rawPlate.trim().uppercase().replace(Regex("""\s+"""), " ")
    }

    fun isValidPlateFormat(rawPlate: String): Boolean {
        val clean = normalizePlate(rawPlate)
        return clean.length >= 3 && clean.any { it.isLetter() } && clean.any { it.isDigit() }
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
     * Parses either a full Admin QR payload ("PRK-S1-20261213103000-8079.A1B2C3D4E5F60718")
     * or a raw transaction ID ("PRK-S1-20261213103000-8079") into structured metadata.
     */
    fun parseAdminQrPayload(rawInput: String): ParsedQrPayload? {
        val normalized = rawInput.trim().uppercase()
        if (normalized.isBlank()) return null

        val parts = normalized.split(".")
        if (parts.size > 2) return null

        val idPart = parts[0].trim()
        val match = ID_PATTERN.matchEntire(idPart) ?: return null
        val secNum = match.groupValues[1].toIntOrNull() ?: return null
        val section = ParkingSection.fromNumber(secNum)

        val sigPart = parts.getOrNull(1)?.trim()
        val sigValid = sigPart != null && SIG_HEX_PATTERN.matches(sigPart)
        if (parts.size == 2 && !sigValid) return null

        return ParsedQrPayload(
            rawToken = normalized,
            transactionId = idPart,
            section = section,
            signatureHex = sigPart,
            hasValidSignatureFormat = sigValid,
        )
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
