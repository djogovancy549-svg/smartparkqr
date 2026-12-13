package com.example.data.repository

import com.example.data.crypto.SmartParkCrypto
import com.example.data.local.GateTapLogEntity
import com.example.data.local.ParkingMemberEntity
import com.example.data.local.SmartParkDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSessionPrefs
import com.example.data.remote.AppsScriptConfig
import com.example.data.remote.SmartParkApiService
import com.example.data.remote.UserTopUpRequest
import com.example.domain.model.GateTapLog
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.domain.model.PassStatus
import com.example.domain.model.SectionSummary
import com.example.domain.model.VehicleCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.random.Random

class SmartParkRepository(
    private val dao: SmartParkDao,
    private val prefsRepo: UserPreferencesRepository,
    private val apiService: SmartParkApiService,
) {
    val prefsFlow: Flow<UserSessionPrefs> = prefsRepo.prefsFlow

    val allMembersFlow: Flow<List<ParkingMember>> =
        dao.observeAllMembers().map { list -> list.map { it.toDomain() } }

    val tapLogsFlow: Flow<List<GateTapLog>> =
        dao.observeTapLogs().map { list -> list.map { it.toDomain() } }

    val sectionSummariesFlow: Flow<List<SectionSummary>> = allMembersFlow.map { members ->
        ParkingSection.entries.map { sec ->
            val inSec = members.filter { it.section == sec && it.status != PassStatus.NONAKTIF_ARSIP }
            val active = inSec.filter { it.status == PassStatus.AKTIF }
            SectionSummary(
                section = sec,
                usedRows = inSec.size,
                activeMemberCount = active.size,
                totalSaldoSection = active.sumOf { it.saldoAktif },
            )
        }
    }

    suspend fun ensureInitialized() {
        if (dao.countMembers() == 0) {
            seedUserPassAndHistory()
        }
        val prefs = prefsRepo.prefsFlow.first()
        if (prefs.registeredMemberId.isBlank()) {
            val all = dao.getAllMembersOnce()
            val firstActive = all.firstOrNull { it.statusApi == PassStatus.AKTIF.apiValue }
            if (firstActive != null) {
                prefsRepo.setRegisteredMemberId(firstActive.id)
            }
        }
    }

    private suspend fun seedUserPassAndHistory() {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val hourMs = 3_600_000L
        val secret = prefsRepo.prefsFlow.first().secretKey

        fun buildSeed(
            id: String,
            sec: Int,
            nama: String,
            plat: String,
            email: String,
            alamat: String,
            cat: VehicleCategory,
            topup: Int,
            rollover: Int,
            saldo: Int,
            status: PassStatus,
            daysAgo: Long,
        ): ParkingMemberEntity {
            val activeTime = now - (daysAgo * dayMs)
            val qr = SmartParkCrypto.generateSecureQrToken(id, cat.apiValue, saldo, secret)
            return ParkingMemberEntity(
                id = id,
                sectionNumber = sec,
                nama = nama,
                platNomor = plat,
                email = email,
                alamat = alamat,
                kategoriApi = cat.apiValue,
                topupBaru = topup,
                rolloverLama = rollover,
                saldoAktif = saldo,
                statusApi = status.apiValue,
                waktuDaftarMillis = now - ((daysAgo + 5) * dayMs),
                terakhirAktifMillis = activeTime,
                qrToken = qr,
            )
        }

        // Registered user's active pass (Section_1) + user's own archived past pass (>30 days)
        // Plus one pass per section S2..S5 so connecting a user ID from any of the 5 sections routes there automatically
        val userPassId = "PRK-S1-20261210081500-1042"
        val userArchivedId = "PRK-S1-20261015080000-9910"

        val seeds = listOf(
            buildSeed(
                id = userPassId,
                sec = 1,
                nama = "Budi Santoso",
                plat = "DK 1234 AB",
                email = "budi.santoso@email.com",
                alamat = "Jl. Merdeka No. 45, Denpasar",
                cat = VehicleCategory.MOTOR,
                topup = 50_000,
                rollover = 0,
                saldo = 47_000,
                status = PassStatus.AKTIF,
                daysAgo = 2,
            ),
            buildSeed(
                id = userArchivedId,
                sec = 1,
                nama = "Budi Santoso",
                plat = "DK 1234 AB",
                email = "budi.santoso@email.com",
                alamat = "Jl. Merdeka No. 45, Denpasar",
                cat = VehicleCategory.MOTOR,
                topup = 25_000,
                rollover = 0,
                saldo = 12_000,
                status = PassStatus.NONAKTIF_ARSIP,
                daysAgo = 34,
            ),
            buildSeed(
                id = "PRK-S2-20261208093000-3581",
                sec = 2,
                nama = "Andi Wijaya",
                plat = "L 4509 XQ",
                email = "andi.wijaya@email.com",
                alamat = "Jl. Ahmad Yani No. 88, Surabaya",
                cat = VehicleCategory.MPV_WAGON,
                topup = 100_000,
                rollover = 0,
                saldo = 85_000,
                status = PassStatus.AKTIF,
                daysAgo = 1,
            ),
            buildSeed(
                id = "PRK-S3-20261205164500-5190",
                sec = 3,
                nama = "Hendra Gunawan",
                plat = "N 7723 UV",
                email = "hendra.g@email.com",
                alamat = "Jl. Ijen No. 22, Malang",
                cat = VehicleCategory.TRUCK_BUS,
                topup = 100_000,
                rollover = 11_000,
                saldo = 99_000,
                status = PassStatus.AKTIF,
                daysAgo = 3,
            ),
            buildSeed(
                id = "PRK-S4-20261201101500-6420",
                sec = 4,
                nama = "Dewi Lestari",
                plat = "AB 5512 CD",
                email = "dewi.lestari@email.com",
                alamat = "Jl. Malioboro No. 7, Yogyakarta",
                cat = VehicleCategory.MPV_WAGON,
                topup = 50_000,
                rollover = 0,
                saldo = 40_000,
                status = PassStatus.AKTIF,
                daysAgo = 6,
            ),
            buildSeed(
                id = "PRK-S5-20261211190000-7804",
                sec = 5,
                nama = "Rizky Pratama",
                plat = "F 9091 GH",
                email = "rizky.p@email.com",
                alamat = "Jl. Pajajaran No. 101, Bogor",
                cat = VehicleCategory.MPV_WAGON,
                topup = 100_000,
                rollover = 2_500,
                saldo = 95_000,
                status = PassStatus.AKTIF,
                daysAgo = 0,
            ),
        )
        dao.upsertMembers(seeds)

        // Seed user's own balance history (Top-Up + Officer Gate Scans)
        val initialLogs = listOf(
            GateTapLogEntity(
                transactionId = userPassId,
                sectionNumber = 1,
                platNomor = "DK 1234 AB",
                nama = "Budi Santoso",
                selectedCategoryApi = VehicleCategory.MOTOR.apiValue,
                tariffDeducted = 1_000,
                balanceBefore = 48_000,
                balanceAfter = 47_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_1 • Masa aktif diperpanjang 30 hari",
                timestampMillis = now - (2 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = userPassId,
                sectionNumber = 1,
                platNomor = "DK 1234 AB",
                nama = "Budi Santoso",
                selectedCategoryApi = VehicleCategory.MOTOR.apiValue,
                tariffDeducted = 1_000,
                balanceBefore = 49_000,
                balanceAfter = 48_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_1 • Masa aktif diperpanjang 30 hari",
                timestampMillis = now - (4 * dayMs) - (3 * hourMs),
            ),
            GateTapLogEntity(
                transactionId = userPassId,
                sectionNumber = 1,
                platNomor = "DK 1234 AB",
                nama = "Budi Santoso",
                selectedCategoryApi = VehicleCategory.MOTOR.apiValue,
                tariffDeducted = 1_000,
                balanceBefore = 50_000,
                balanceAfter = 49_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_1 • Masa aktif diperpanjang 30 hari",
                timestampMillis = now - (6 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = userPassId,
                sectionNumber = 1,
                platNomor = "DK 1234 AB",
                nama = "Budi Santoso",
                selectedCategoryApi = VehicleCategory.MOTOR.apiValue,
                tariffDeducted = 0,
                balanceBefore = 0,
                balanceAfter = 50_000,
                isSuccess = true,
                statusMessage = "Top-Up Saldo Baru +Rp 50.000 (Terdaftar di Section_1)",
                timestampMillis = now - (7 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = userArchivedId,
                sectionNumber = 1,
                platNomor = "DK 1234 AB",
                nama = "Budi Santoso",
                selectedCategoryApi = VehicleCategory.MOTOR.apiValue,
                tariffDeducted = 0,
                balanceBefore = 12_000,
                balanceAfter = 12_000,
                isSuccess = false,
                statusMessage = "Masuk Arsip Sementara (>30 hari tanpa transaksi) • Perlu aktivasi ulang di Kantor Pusat",
                timestampMillis = now - (4 * dayMs),
            ),
        )
        initialLogs.forEach { dao.insertTapLog(it) }
    }

    suspend fun bindRegisteredMember(rawIdOrToken: String): Result<ParkingMember> {
        val cleanId = SmartParkCrypto.extractTransactionId(rawIdOrToken)
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Masukkan ID Transaksi yang valid."))
        }
        val found = dao.getMemberById(cleanId)?.toDomain()
            ?: return Result.failure(IllegalArgumentException("ID Transaksi \"$cleanId\" tidak ditemukan."))
        prefsRepo.setRegisteredMemberId(found.id)
        return Result.success(found)
    }

    suspend fun switchRegisteredUserToSection(section: ParkingSection): ParkingMember? {
        val all = dao.getAllMembersOnce().map { it.toDomain() }
        val candidate = all.firstOrNull {
            it.section == section && it.status == PassStatus.AKTIF
        } ?: all.firstOrNull { it.section == section }
        if (candidate != null) {
            prefsRepo.setRegisteredMemberId(candidate.id)
        }
        return candidate
    }

    suspend fun updateUserProfile(
        name: String,
        phone: String,
        email: String,
        platNomor: String,
        kategori: VehicleCategory,
        photoUri: String,
    ) {
        prefsRepo.updateProfile(
            name = name,
            phone = phone,
            email = email,
            photoUri = photoUri,
        )
        val prefs = prefsRepo.prefsFlow.first()
        val currentMember = dao.getMemberById(prefs.registeredMemberId)
        if (currentMember != null) {
            val cleanPlat = platNomor.trim().uppercase().ifBlank { currentMember.platNomor }
            val cleanName = name.trim().ifBlank { currentMember.nama }
            val cleanEmail = email.trim().lowercase().ifBlank { currentMember.email }
            val newQr = SmartParkCrypto.generateSecureQrToken(
                idTransaksi = currentMember.id,
                kategoriApiValue = kategori.apiValue,
                saldoAktif = currentMember.saldoAktif,
                secretKey = prefs.secretKey,
            )
            dao.upsertMember(
                currentMember.copy(
                    nama = cleanName,
                    platNomor = cleanPlat,
                    email = cleanEmail,
                    kategoriApi = kategori.apiValue,
                    qrToken = newQr,
                )
            )
        }
    }

    /**
     * Sinkronisasi saldo & status akun user dengan Web App Google Apps Script
     * menggunakan URL deployment internal yang dikonfigurasi di AppsScriptConfig.
     */
    suspend fun syncUserBalanceFromServer(): Result<String> {
        val prefs = prefsRepo.prefsFlow.first()
        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        val memberId = prefs.registeredMemberId

        if (url.isBlank()) {
            // Check 30-day inactivity locally when offline / before deployment URL is set
            val localMember = dao.getMemberById(memberId)
            if (localMember != null) {
                val now = System.currentTimeMillis()
                val idleDays = ((now - localMember.terakhirAktifMillis) / 86_400_000L).toInt()
                if (idleDays >= ParkingSection.INACTIVE_DAYS_LIMIT &&
                    localMember.statusApi != PassStatus.NONAKTIF_ARSIP.apiValue
                ) {
                    dao.upsertMember(localMember.copy(statusApi = PassStatus.NONAKTIF_ARSIP.apiValue))
                }
            }
            return Result.success("Status saldo & masa aktif diperiksa (Mode Lokal).")
        }

        return try {
            val response = apiService.fetchUserDashboard(
                url = url,
                transactionId = memberId,
                adminPin = AppsScriptConfig.DEFAULT_PIN,
            )
            if (!response.status.equals("success", ignoreCase = true)) {
                return Result.failure(IllegalStateException(response.message ?: "Gagal memuat data server."))
            }
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            val activeDto = response.transaksi.orEmpty().firstOrNull {
                it.id.equals(memberId, ignoreCase = true)
            }
            val archiveDto = response.arsip.orEmpty().firstOrNull {
                it.id.equals(memberId, ignoreCase = true)
            }

            if (activeDto != null) {
                val sec = ParkingSection.fromSheetName(activeDto.section)
                val lastActive = now - ((ParkingSection.INACTIVE_DAYS_LIMIT - activeDto.sisaHariAktif).coerceAtLeast(0) * dayMs)
                dao.upsertMember(
                    ParkingMemberEntity(
                        id = activeDto.id,
                        sectionNumber = sec.number,
                        nama = activeDto.nama,
                        platNomor = activeDto.plat,
                        email = activeDto.email,
                        alamat = activeDto.alamat,
                        kategoriApi = activeDto.kategori,
                        topupBaru = activeDto.topupBaru,
                        rolloverLama = activeDto.rolloverLama,
                        saldoAktif = activeDto.totalSaldoAktif,
                        statusApi = activeDto.status,
                        waktuDaftarMillis = now,
                        terakhirAktifMillis = lastActive,
                        qrToken = activeDto.qrPayload,
                    )
                )
            } else if (archiveDto != null) {
                val sec = ParkingSection.fromSheetName(archiveDto.sectionAsal)
                dao.upsertMember(
                    ParkingMemberEntity(
                        id = archiveDto.id,
                        sectionNumber = sec.number,
                        nama = archiveDto.nama,
                        platNomor = archiveDto.plat,
                        email = archiveDto.email,
                        alamat = "-",
                        kategoriApi = archiveDto.kategori,
                        topupBaru = archiveDto.saldoMengendap,
                        rolloverLama = 0,
                        saldoAktif = archiveDto.saldoMengendap,
                        statusApi = PassStatus.NONAKTIF_ARSIP.apiValue,
                        waktuDaftarMillis = now - (35 * dayMs),
                        terakhirAktifMillis = now - (31 * dayMs),
                        qrToken = SmartParkCrypto.generateSecureQrToken(
                            archiveDto.id,
                            archiveDto.kategori,
                            archiveDto.saldoMengendap,
                            prefs.secretKey,
                        ),
                    )
                )
            }
            Result.success("Saldo & status user berhasil disinkronkan.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Top-Up / Registrasi Baru (Rp 20.000 - Rp 100.000) dengan Rollover Saldo & Auto-Section
     */
    suspend fun buatTransaksiTopUp(
        nama: String,
        platNomor: String,
        email: String,
        alamat: String,
        kategori: VehicleCategory,
        nominalTopup: Int,
        preferredSection: ParkingSection? = null,
    ): Result<ParkingMember> {
        if (nominalTopup < 20_000 || nominalTopup > 100_000) {
            return Result.failure(IllegalArgumentException("Nominal top-up harus antara Rp 20.000 hingga Rp 100.000."))
        }
        val cleanPlat = platNomor.trim().uppercase()
        if (nama.isBlank() || cleanPlat.isBlank() || email.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama, Plat Nomor, dan Email wajib diisi."))
        }

        val archived = dao.getArchivedByPlate(cleanPlat)
        if (archived != null) {
            return Result.failure(
                IllegalStateException("Akun Anda (${archived.id}) sedang berada di Arsip >30 hari. Harap ke Kantor Pusat untuk aktivasi ulang terlebih dahulu.")
            )
        }

        val prefs = prefsRepo.prefsFlow.first()
        val deployUrl = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        if (deployUrl.isNotBlank()) {
            try {
                val remote = apiService.submitUserTopUp(
                    url = deployUrl,
                    body = UserTopUpRequest(
                        kategori = kategori.apiValue,
                        nominalTopup = nominalTopup,
                        nama = nama.trim(),
                        plat = cleanPlat,
                        email = email.trim().lowercase(),
                        alamat = alamat.trim().ifBlank { "Terdaftar via SmartPark User" },
                    ),
                )
                if (remote.status.equals("success", ignoreCase = true) && remote.data != null) {
                    val dto = remote.data
                    val sec = ParkingSection.fromSheetName(dto.section)
                    val now = System.currentTimeMillis()
                    val entity = ParkingMemberEntity(
                        id = dto.id,
                        sectionNumber = sec.number,
                        nama = dto.nama,
                        platNomor = dto.plat,
                        email = email.trim().lowercase(),
                        alamat = alamat.trim(),
                        kategoriApi = dto.kategori,
                        topupBaru = dto.topupBaru,
                        rolloverLama = dto.rolloverLama,
                        saldoAktif = dto.totalSaldoAktif,
                        statusApi = PassStatus.AKTIF.apiValue,
                        waktuDaftarMillis = now,
                        terakhirAktifMillis = now,
                        qrToken = dto.qrPayload,
                    )
                    dao.upsertMember(entity)
                    prefsRepo.setRegisteredMemberId(entity.id)
                    dao.insertTapLog(
                        GateTapLogEntity(
                            transactionId = entity.id,
                            sectionNumber = sec.number,
                            platNomor = entity.platNomor,
                            nama = entity.nama,
                            selectedCategoryApi = kategori.apiValue,
                            tariffDeducted = 0,
                            balanceBefore = dto.rolloverLama,
                            balanceAfter = dto.totalSaldoAktif,
                            isSuccess = true,
                            statusMessage = "Top-Up +Rp $nominalTopup (Rollover +Rp ${dto.rolloverLama})",
                            timestampMillis = now,
                        )
                    )
                    return Result.success(entity.toDomain())
                }
            } catch (_: Exception) {
                // Fall back to local persistence if offline
            }
        }

        val all = dao.getAllMembersOnce()
        val targetSection = preferredSection ?: ParkingSection.entries.firstOrNull { sec ->
            all.count { it.sectionNumber == sec.number && it.statusApi != PassStatus.NONAKTIF_ARSIP.apiValue } < ParkingSection.MAX_ROWS_PER_SECTION
        } ?: return Result.failure(IllegalStateException("Semua 5 Section penuh (5.000/5.000)."))

        val activeForPlate = dao.getActiveByPlate(cleanPlat)
        var rolloverLama = 0
        val rolledOverEntities = activeForPlate.map { old ->
            rolloverLama += old.saldoAktif
            old.copy(
                saldoAktif = 0,
                statusApi = PassStatus.DIGABUNG_ROLLOVER.apiValue,
            )
        }
        if (rolledOverEntities.isNotEmpty()) {
            dao.upsertMembers(rolledOverEntities)
        }

        val totalSaldoBaru = nominalTopup + rolloverLama
        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date(now))
        val rand = Random.nextInt(1000, 9999)
        val newId = "PRK-S${targetSection.number}-$stamp-$rand"
        val qrToken = SmartParkCrypto.generateSecureQrToken(newId, kategori.apiValue, totalSaldoBaru, prefs.secretKey)

        val newEntity = ParkingMemberEntity(
            id = newId,
            sectionNumber = targetSection.number,
            nama = nama.trim(),
            platNomor = cleanPlat,
            email = email.trim().lowercase(),
            alamat = alamat.trim().ifBlank { "Terdaftar via SmartPark User" },
            kategoriApi = kategori.apiValue,
            topupBaru = nominalTopup,
            rolloverLama = rolloverLama,
            saldoAktif = totalSaldoBaru,
            statusApi = PassStatus.AKTIF.apiValue,
            waktuDaftarMillis = now,
            terakhirAktifMillis = now,
            qrToken = qrToken,
        )
        dao.upsertMember(newEntity)
        prefsRepo.setRegisteredMemberId(newId)
        dao.insertTapLog(
            GateTapLogEntity(
                transactionId = newId,
                sectionNumber = targetSection.number,
                platNomor = cleanPlat,
                nama = nama.trim(),
                selectedCategoryApi = kategori.apiValue,
                tariffDeducted = 0,
                balanceBefore = rolloverLama,
                balanceAfter = totalSaldoBaru,
                isSuccess = true,
                statusMessage = if (rolloverLama > 0) {
                    "Top-Up +Rp $nominalTopup & Rollover +Rp $rolloverLama (${targetSection.sheetName})"
                } else {
                    "Top-Up Saldo Baru +Rp $nominalTopup (${targetSection.sheetName})"
                },
                timestampMillis = now,
            )
        )
        return Result.success(newEntity.toDomain())
    }
}
