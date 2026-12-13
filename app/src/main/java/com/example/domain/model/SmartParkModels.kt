package com.example.domain.model

import kotlin.math.max

enum class VehicleCategory(
    val apiValue: String,
    val displayTitle: String,
    val subtitle: String,
    val tariff: Int,
) {
    MOTOR(
        apiValue = "Motor",
        displayTitle = "Motor",
        subtitle = "Roda 2 • Rp 1.000 / tap",
        tariff = 1_000,
    ),
    MPV_WAGON(
        apiValue = "MPV/Wagon",
        displayTitle = "MPV / Wagon",
        subtitle = "Mobil Penumpang • Rp 5.000 / tap",
        tariff = 5_000,
    ),
    TRUCK_BUS(
        apiValue = "Truck/Tronton/Bus",
        displayTitle = "Truck / Tronton / Bus",
        subtitle = "Kendaraan Niaga • Rp 5.500 / tap",
        tariff = 5_500,
    );

    companion object {
        fun fromApiValue(value: String): VehicleCategory {
            return entries.firstOrNull {
                it.apiValue.equals(value.trim(), ignoreCase = true)
            } ?: MOTOR
        }
    }
}

enum class PassStatus(val apiValue: String) {
    AKTIF("AKTIF"),
    DIGABUNG_ROLLOVER("DIGABUNG_ROLLOVER"),
    NONAKTIF_ARSIP("NONAKTIF_ARSIP");

    companion object {
        fun fromApiValue(value: String): PassStatus {
            return entries.firstOrNull {
                it.apiValue.equals(value.trim(), ignoreCase = true)
            } ?: AKTIF
        }
    }
}

enum class ServerSyncState {
    UNKNOWN,
    SYNCED,
    PORTAL_ONLY_NO_API,
    OFFLINE_OR_ERROR,
}

enum class ParkingSection(
    val number: Int,
    val sheetName: String,
    val zoneLabel: String,
) {
    SECTION_1(1, "Section_1", "Zona A • Gerbang Utama"),
    SECTION_2(2, "Section_2", "Zona B • Sayap Timur"),
    SECTION_3(3, "Section_3", "Zona C • Sayap Barat"),
    SECTION_4(4, "Section_4", "Zona D • Area Niaga"),
    SECTION_5(5, "Section_5", "Zona E • Prioritas & VIP");

    companion object {
        const val MAX_ROWS_PER_SECTION = 1000
        const val INACTIVE_DAYS_LIMIT = 30

        fun fromNumber(num: Int): ParkingSection {
            return entries.firstOrNull { it.number == num } ?: SECTION_1
        }

        fun fromSheetName(name: String): ParkingSection {
            val cleaned = name.trim()
            return entries.firstOrNull {
                it.sheetName.equals(cleaned, ignoreCase = true)
            } ?: SECTION_1
        }
    }
}

data class ParkingMember(
    val id: String,
    val section: ParkingSection,
    val nama: String,
    val platNomor: String,
    val email: String,
    val alamat: String,
    val kategori: VehicleCategory,
    val topupBaru: Int,
    val rolloverLama: Int,
    val saldoAktif: Int,
    val status: PassStatus,
    val waktuDaftarMillis: Long,
    val terakhirAktifMillis: Long,
    val qrToken: String,
) {
    fun idleDays(nowMillis: Long = System.currentTimeMillis()): Int {
        val msPerDay = 86_400_000L
        return max(0L, (nowMillis - terakhirAktifMillis) / msPerDay).toInt()
    }

    fun sisaHariAktif(nowMillis: Long = System.currentTimeMillis()): Int {
        return max(0, ParkingSection.INACTIVE_DAYS_LIMIT - idleDays(nowMillis))
    }

    fun estimasiTap(tariff: Int = kategori.tariff): Int {
        if (tariff <= 0) return 0
        return saldoAktif / tariff
    }
}

data class SectionSummary(
    val section: ParkingSection,
    val usedRows: Int,
    val maxRows: Int = ParkingSection.MAX_ROWS_PER_SECTION,
    val activeMemberCount: Int,
    val totalSaldoSection: Int,
) {
    val fillPercent: Int
        get() = ((usedRows.toFloat() / maxRows.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

data class GateTapLog(
    val logId: Long = 0,
    val transactionId: String,
    val section: ParkingSection,
    val platNomor: String,
    val nama: String,
    val selectedCategory: VehicleCategory,
    val tariffDeducted: Int,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val isSuccess: Boolean,
    val statusMessage: String,
    val timestampMillis: Long,
)

sealed interface GateTapResult {
    data class Success(
        val member: ParkingMember,
        val chargedCategory: VehicleCategory,
        val tarifDipotong: Int,
        val saldoSebelum: Int,
        val sisaSaldo: Int,
        val newQrToken: String,
        val message: String,
        val timestampMillis: Long,
    ) : GateTapResult

    data class InsufficientBalance(
        val idTransaksi: String,
        val section: ParkingSection,
        val platNomor: String,
        val sisaSaldo: Int,
        val tarif: Int,
        val message: String,
    ) : GateTapResult

    data class ArchivedAccount(
        val idTransaksi: String,
        val sectionAsal: ParkingSection,
        val platNomor: String,
        val saldoMengendap: Int,
        val message: String,
    ) : GateTapResult

    data class InvalidOrNotFound(
        val inputCode: String,
        val message: String,
    ) : GateTapResult
}

enum class TopUpPaymentMethod(
    val apiValue: String,
    val displayTitle: String,
    val subtitle: String,
) {
    TRANSFER_BANK(
        apiValue = "TRANSFER",
        displayTitle = "Transfer Bank + Bukti",
        subtitle = "Transfer ke rekening CV Enam Bintan Indonesia & unggah bukti",
    ),
    BAYAR_COUNTER(
        apiValue = "COUNTER",
        displayTitle = "Bayar di Counter / Loket",
        subtitle = "Bayar tunai di loket kantor pusat untuk diverifikasi Admin",
    );

    companion object {
        fun fromApiValue(value: String): TopUpPaymentMethod {
            return entries.firstOrNull {
                it.apiValue.equals(value.trim(), ignoreCase = true)
            } ?: TRANSFER_BANK
        }
    }
}

enum class TopUpRequestStatus(
    val apiValue: String,
    val displayLabel: String,
) {
    MENUNGGU_VERIFIKASI("MENUNGGU_VERIFIKASI", "Menunggu Verifikasi Admin"),
    DISETUJUI("DISETUJUI", "Disetujui & Saldo Masuk"),
    DITOLAK("DITOLAK", "Ditolak Admin");

    companion object {
        fun fromApiValue(value: String): TopUpRequestStatus {
            return entries.firstOrNull {
                it.apiValue.equals(value.trim(), ignoreCase = true)
            } ?: MENUNGGU_VERIFIKASI
        }
    }
}

data class BankAccountInfo(
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String,
)

data class TopUpRequestRecord(
    val requestId: String,
    val platNomor: String,
    val nama: String,
    val email: String,
    val alamat: String,
    val kategori: VehicleCategory,
    val nominalTopup: Int,
    val paymentMethod: TopUpPaymentMethod,
    val bankTujuan: String,
    val buktiTransferUri: String,
    val catatanUser: String,
    val status: TopUpRequestStatus,
    val catatanAdmin: String,
    val createdAtMillis: Long,
    val verifiedAtMillis: Long? = null,
)

