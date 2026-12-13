package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.GateTapLog
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.domain.model.PassStatus
import com.example.domain.model.VehicleCategory

@Entity(tableName = "parking_members")
data class ParkingMemberEntity(
    @PrimaryKey val id: String,
    val sectionNumber: Int,
    val nama: String,
    val platNomor: String,
    val email: String,
    val alamat: String,
    val kategoriApi: String,
    val topupBaru: Int,
    val rolloverLama: Int,
    val saldoAktif: Int,
    val statusApi: String,
    val waktuDaftarMillis: Long,
    val terakhirAktifMillis: Long,
    val qrToken: String,
) {
    fun toDomain(): ParkingMember = ParkingMember(
        id = id,
        section = ParkingSection.fromNumber(sectionNumber),
        nama = nama,
        platNomor = platNomor,
        email = email,
        alamat = alamat,
        kategori = VehicleCategory.fromApiValue(kategoriApi),
        topupBaru = topupBaru,
        rolloverLama = rolloverLama,
        saldoAktif = saldoAktif,
        status = PassStatus.fromApiValue(statusApi),
        waktuDaftarMillis = waktuDaftarMillis,
        terakhirAktifMillis = terakhirAktifMillis,
        qrToken = qrToken,
    )

    companion object {
        fun fromDomain(member: ParkingMember): ParkingMemberEntity = ParkingMemberEntity(
            id = member.id,
            sectionNumber = member.section.number,
            nama = member.nama,
            platNomor = member.platNomor,
            email = member.email,
            alamat = member.alamat,
            kategoriApi = member.kategori.apiValue,
            topupBaru = member.topupBaru,
            rolloverLama = member.rolloverLama,
            saldoAktif = member.saldoAktif,
            statusApi = member.status.apiValue,
            waktuDaftarMillis = member.waktuDaftarMillis,
            terakhirAktifMillis = member.terakhirAktifMillis,
            qrToken = member.qrToken,
        )
    }
}

@Entity(tableName = "gate_tap_logs")
data class GateTapLogEntity(
    @PrimaryKey(autoGenerate = true) val logId: Long = 0,
    val transactionId: String,
    val sectionNumber: Int,
    val platNomor: String,
    val nama: String,
    val selectedCategoryApi: String,
    val tariffDeducted: Int,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val isSuccess: Boolean,
    val statusMessage: String,
    val timestampMillis: Long,
) {
    fun toDomain(): GateTapLog = GateTapLog(
        logId = logId,
        transactionId = transactionId,
        section = ParkingSection.fromNumber(sectionNumber),
        platNomor = platNomor,
        nama = nama,
        selectedCategory = VehicleCategory.fromApiValue(selectedCategoryApi),
        tariffDeducted = tariffDeducted,
        balanceBefore = balanceBefore,
        balanceAfter = balanceAfter,
        isSuccess = isSuccess,
        statusMessage = statusMessage,
        timestampMillis = timestampMillis,
    )
}

@Entity(tableName = "topup_requests")
data class TopUpRequestEntity(
    @PrimaryKey val requestId: String,
    val platNomor: String,
    val nama: String,
    val email: String,
    val alamat: String,
    val kategoriApi: String,
    val nominalTopup: Int,
    val paymentMethodApi: String,
    val bankTujuan: String,
    val buktiTransferUri: String,
    val catatanUser: String,
    val statusApi: String,
    val catatanAdmin: String,
    val createdAtMillis: Long,
    val verifiedAtMillis: Long? = null,
) {
    fun toDomain(): com.example.domain.model.TopUpRequestRecord =
        com.example.domain.model.TopUpRequestRecord(
            requestId = requestId,
            platNomor = platNomor,
            nama = nama,
            email = email,
            alamat = alamat,
            kategori = VehicleCategory.fromApiValue(kategoriApi),
            nominalTopup = nominalTopup,
            paymentMethod = com.example.domain.model.TopUpPaymentMethod.fromApiValue(paymentMethodApi),
            bankTujuan = bankTujuan,
            buktiTransferUri = buktiTransferUri,
            catatanUser = catatanUser,
            status = com.example.domain.model.TopUpRequestStatus.fromApiValue(statusApi),
            catatanAdmin = catatanAdmin,
            createdAtMillis = createdAtMillis,
            verifiedAtMillis = verifiedAtMillis,
        )
}

