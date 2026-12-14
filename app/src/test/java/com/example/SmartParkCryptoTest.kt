package com.example

import com.example.data.crypto.SmartParkCrypto
import com.example.domain.model.ParkingSection
import com.example.domain.model.VehicleCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartParkCryptoTest {

    @Test
    fun `parseSectionFromId extracts correct section across 1 to 5`() {
        assertEquals(ParkingSection.SECTION_1, SmartParkCrypto.parseSectionFromId("PRK-S1-20261213-1234"))
        assertEquals(ParkingSection.SECTION_3, SmartParkCrypto.parseSectionFromId("PRK-S3-20261213-5555.ABCDEF1234567890"))
        assertEquals(ParkingSection.SECTION_5, SmartParkCrypto.parseSectionFromId("prk-s5-20261213-9999"))
    }

    @Test
    fun `generate and verify HMAC-SHA256 QR token succeeds for valid payload`() {
        val id = "PRK-S2-20261213103000-4821"
        val token = SmartParkCrypto.generateSecureQrToken(
            idTransaksi = id,
            kategoriApiValue = VehicleCategory.MPV_WAGON.apiValue,
            saldoAktif = 50_000,
        )
        assertTrue(SmartParkCrypto.isFullQrToken(token))
        assertTrue(
            SmartParkCrypto.verifyQrTokenSignature(
                qrToken = token,
                kategoriApiValue = VehicleCategory.MPV_WAGON.apiValue,
                saldoAktif = 50_000,
            )
        )
        assertFalse(
            SmartParkCrypto.verifyQrTokenSignature(
                qrToken = token,
                kategoriApiValue = VehicleCategory.MPV_WAGON.apiValue,
                saldoAktif = 45_000,
            )
        )
    }

    @Test
    fun `vehicle category tariffs match SmartPark Admin rules`() {
        assertEquals(1_000, VehicleCategory.MOTOR.tariff)
        assertEquals(5_000, VehicleCategory.MPV_WAGON.tariff)
        assertEquals(5_500, VehicleCategory.TRUCK_BUS.tariff)
    }

    @Test
    fun `parseAdminQrPayload resolves full Admin qrPayload and rejects invalid tokens`() {
        val parsed = SmartParkCrypto.parseAdminQrPayload("prk-s4-20261213201500-4821.a1b2c3d4e5f60718")
        assertTrue(parsed != null)
        assertEquals("PRK-S4-20261213201500-4821", parsed?.transactionId)
        assertEquals(ParkingSection.SECTION_4, parsed?.section)
        assertEquals("A1B2C3D4E5F60718", parsed?.signatureHex)
        assertTrue(parsed?.hasValidSignatureFormat == true)

        val invalidSection = SmartParkCrypto.parseAdminQrPayload("PRK-S9-20261213-1111.A1B2C3D4E5F60718")
        assertEquals(null, invalidSection)

        val invalidSig = SmartParkCrypto.parseAdminQrPayload("PRK-S1-20261213-1111.NOT_HEX!")
        assertEquals(null, invalidSig)
    }

    @Test
    fun `vehicle plate normalization and validation handles spacing and casing consistently`() {
        assertEquals("DK1234AB", SmartParkCrypto.normalizePlate("  dk   1234 ab "))
        assertEquals("DK 1234 AB", SmartParkCrypto.formatPlateDisplay("  dk   1234 ab "))
        assertTrue(SmartParkCrypto.isValidPlateFormat("L 4509 XQ"))
        assertTrue(SmartParkCrypto.isValidPlateFormat("B1A"))
        assertFalse(SmartParkCrypto.isValidPlateFormat("ABC"))
        assertFalse(SmartParkCrypto.isValidPlateFormat("1234"))
        assertFalse(SmartParkCrypto.isValidPlateFormat("  "))
    }

    @Test
    fun `topup payment method and verification status parse API values safely`() {
        assertEquals(
            com.example.domain.model.TopUpPaymentMethod.TRANSFER_BANK,
            com.example.domain.model.TopUpPaymentMethod.fromApiValue("TRANSFER"),
        )
        assertEquals(
            com.example.domain.model.TopUpPaymentMethod.BAYAR_COUNTER,
            com.example.domain.model.TopUpPaymentMethod.fromApiValue("COUNTER"),
        )
        assertEquals(
            com.example.domain.model.TopUpRequestStatus.MENUNGGU_VERIFIKASI,
            com.example.domain.model.TopUpRequestStatus.fromApiValue("MENUNGGU_VERIFIKASI"),
        )
        assertEquals(
            com.example.domain.model.TopUpRequestStatus.DISETUJUI,
            com.example.domain.model.TopUpRequestStatus.fromApiValue("DISETUJUI"),
        )
        assertEquals(
            com.example.domain.model.TopUpRequestStatus.DITOLAK,
            com.example.domain.model.TopUpRequestStatus.fromApiValue("DITOLAK"),
        )
    }

    @Test
    fun `security PIN validation rejects weak or non-6-digit PINs and accepts strong PINs`() {
        assertFalse(SmartParkCrypto.isStrongSecurityPin("123456"))
        assertFalse(SmartParkCrypto.isStrongSecurityPin("654321"))
        assertFalse(SmartParkCrypto.isStrongSecurityPin("000000"))
        assertFalse(SmartParkCrypto.isStrongSecurityPin("112211"))
        assertFalse(SmartParkCrypto.isStrongSecurityPin("12345"))
        assertFalse(SmartParkCrypto.isStrongSecurityPin("12a456"))
        assertTrue(SmartParkCrypto.isStrongSecurityPin("492817"))
        assertTrue(SmartParkCrypto.isStrongSecurityPin("837194"))
    }

    @Test
    fun `PBKDF2 salted credential hash matches identical inputs and verifies constant-time`() {
        val saltA = SmartParkCrypto.generateRandomSaltHex()
        val saltB = SmartParkCrypto.generateRandomSaltHex()
        assertFalse(saltA == saltB)

        val hash1 = SmartParkCrypto.hashCredentialWithSalt("492817", "DK1234AB", saltA)
        val hash2 = SmartParkCrypto.hashCredentialWithSalt("492817", "DK1234AB", saltA)
        val hashDifferentPlate = SmartParkCrypto.hashCredentialWithSalt("492817", "L4509XQ", saltA)
        val hashWrongPin = SmartParkCrypto.hashCredentialWithSalt("837194", "DK1234AB", saltA)

        assertTrue(SmartParkCrypto.constantTimeEquals(hash1, hash2))
        assertFalse(SmartParkCrypto.constantTimeEquals(hash1, hashDifferentPlate))
        assertFalse(SmartParkCrypto.constantTimeEquals(hash1, hashWrongPin))
    }

    @Test
    fun `owner email validation and spreadsheet formula injection sanitization work safely`() {
        assertTrue(SmartParkCrypto.isValidOwnerEmail("pemilik.kendaraan@domain.co.id"))
        assertFalse(SmartParkCrypto.isValidOwnerEmail("invalid-email"))
        assertFalse(SmartParkCrypto.isValidOwnerEmail("a@b"))

        assertEquals("CMD|calc", SmartParkCrypto.sanitizeSpreadsheetInput("=CMD|calc"))
        assertEquals("100000", SmartParkCrypto.sanitizeSpreadsheetInput("+@=-100000"))
        assertEquals("Budi Santoso", SmartParkCrypto.sanitizeSpreadsheetInput("  Budi\n\tSantoso  "))
    }
}

