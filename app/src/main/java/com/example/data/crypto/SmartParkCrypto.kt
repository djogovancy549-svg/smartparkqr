package com.example.data.crypto

import com.example.domain.model.ParkingSection
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Mirrors SmartPark Admin Apps Script cryptography & ID conventions:
 * - ID Transaksi format: PRK-S{1..5}-{yyyyMMddHHmmss}-{4digit}
 * - QR Token format: {idTransaksi}.{16-char uppercase HMAC-SHA256 hex}
 * Plus client cybersecurity primitives (PBKDF2-HMAC-SHA256, constant-time check, brute-force & input hygiene).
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
    private val SIX_DIGIT_PIN_PATTERN = Regex("""^\d{6}$""")
    private val EMAIL_PATTERN = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
    private val WEAK_PINS = setOf(
        "000000", "111111", "222222", "333333", "444444",
        "555555", "666666", "777777", "888888", "999999",
        "123456", "654321", "012345", "543210", "234567",
        "765432", "345678", "876543", "456789", "987654",
        "123123", "112233", "121212", "102030", "696969",
    )
    private val secureRandom = SecureRandom()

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
        return constantTimeEquals(providedSig, expectedSig)
    }

    fun normalizePlate(rawPlate: String): String {
        return rawPlate.trim().uppercase().replace(Regex("""\s+"""), "")
    }

    fun formatPlateDisplay(rawPlate: String): String {
        return rawPlate.trim().uppercase().replace(Regex("""\s+"""), " ")
    }

    fun isValidPlateFormat(rawPlate: String): Boolean {
        val clean = normalizePlate(rawPlate)
        return clean.length in 3..12 &&
            clean.all { it.isLetterOrDigit() } &&
            clean.any { it.isLetter() } &&
            clean.any { it.isDigit() }
    }

    fun validateSecurityPinError(pin: String): String? {
        val trimmed = pin.trim()
        if (!SIX_DIGIT_PIN_PATTERN.matches(trimmed)) {
            return "PIN keamanan wajib 6 digit angka."
        }
        if (trimmed in WEAK_PINS || trimmed.toSet().size <= 2) {
            return "Gunakan PIN keamanan yang lebih kuat (hindari angka berulang atau berurutan seperti 123456)."
        }
        return null
    }

    fun isStrongSecurityPin(pin: String): Boolean = validateSecurityPinError(pin) == null

    fun isValidOwnerEmail(email: String): Boolean {
        val clean = email.trim()
        return clean.length in 5..120 && EMAIL_PATTERN.matches(clean)
    }

    fun sanitizeSpreadsheetInput(raw: String): String {
        var clean = raw.trim().replace(Regex("""[\r\n\t\u0000-\u001F]+"""), " ")
        while (clean.isNotEmpty() && (clean[0] == '=' || clean[0] == '+' || clean[0] == '-' || clean[0] == '@')) {
            clean = clean.substring(1).trimStart()
        }
        return clean.replace(Regex("""\s{2,}"""), " ").trim()
    }

    fun generateRandomSaltHex(byteLength: Int = 16): String {
        val bytes = ByteArray(byteLength.coerceAtLeast(8))
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02X".format(it) }
    }

    fun hashPlateLookupKey(normalizedPlate: String, secretKey: String = DEFAULT_LOCAL_SECRET): String {
        return computeHmacSha256Hex("PLATE_KEY|$normalizedPlate", secretKey).take(24)
    }

    fun hashOwnerEmail(email: String, saltHex: String): String {
        val normalized = email.trim().lowercase()
        return hashCredentialWithSalt("EMAIL|$normalized", "OWNER", saltHex)
    }

    fun hashCredentialWithSalt(
        rawCredential: String,
        normalizedPlate: String,
        saltHex: String,
    ): String {
        val combinedSalt = "SMARTPARK|$normalizedPlate|$saltHex".toByteArray(StandardCharsets.UTF_8)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val spec = PBEKeySpec(rawCredential.toCharArray(), combinedSalt, 10_000, 256)
            val derived = factory.generateSecret(spec).encoded
            spec.clearPassword()
            derived.joinToString("") { "%02X".format(it) }
        } catch (_: Exception) {
            val digest = MessageDigest.getInstance("SHA-256")
            var current = (rawCredential + "|" + String(combinedSalt, StandardCharsets.UTF_8))
                .toByteArray(StandardCharsets.UTF_8)
            repeat(1_000) {
                digest.reset()
                current = digest.digest(current)
            }
            current.joinToString("") { "%02X".format(it) }
        }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        return MessageDigest.isEqual(
            a.toByteArray(StandardCharsets.UTF_8),
            b.toByteArray(StandardCharsets.UTF_8),
        )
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

