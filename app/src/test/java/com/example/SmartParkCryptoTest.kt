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
}
