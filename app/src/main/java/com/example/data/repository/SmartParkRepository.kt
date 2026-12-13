package com.example.data.repository

import com.example.data.crypto.SmartParkCrypto
import com.example.data.local.GateTapLogEntity
import com.example.data.local.ParkingMemberEntity
import com.example.data.local.SmartParkDao
import com.example.data.local.TopUpRequestEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSessionPrefs
import com.example.data.remote.AppsScriptConfig
import com.example.data.remote.AppsScriptDashboardResponse
import com.example.data.remote.SmartParkApiService
import com.example.data.remote.UserTopUpRequest
import com.example.data.remote.UserTopUpResponse
import com.example.domain.model.GateTapLog
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.domain.model.PassStatus
import com.example.domain.model.SectionSummary
import com.example.domain.model.ServerSyncState
import com.example.domain.model.TopUpPaymentMethod
import com.example.domain.model.TopUpRequestRecord
import com.example.domain.model.TopUpRequestStatus
import com.example.domain.model.VehicleCategory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.random.Random

class SmartParkRepository(
    private val dao: SmartParkDao,
    private val prefsRepo: UserPreferencesRepository,
    private val apiService: SmartParkApiService,
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build(),
) {
    private val dashboardAdapter by lazy { moshi.adapter(AppsScriptDashboardResponse::class.java) }
    private val topUpAdapter by lazy { moshi.adapter(UserTopUpResponse::class.java) }

    private val _serverSyncState = MutableStateFlow(ServerSyncState.UNKNOWN)
    val serverSyncStateFlow: StateFlow<ServerSyncState> = _serverSyncState.asStateFlow()

    val prefsFlow: Flow<UserSessionPrefs> = prefsRepo.prefsFlow

    val allMembersFlow: Flow<List<ParkingMember>> =
        dao.observeAllMembers().map { list -> list.map { it.toDomain() } }

    val tapLogsFlow: Flow<List<GateTapLog>> =
        dao.observeTapLogs().map { list -> list.map { it.toDomain() } }

    val topUpRequestsFlow: Flow<List<TopUpRequestRecord>> =
        dao.observeTopUpRequests().map { list -> list.map { it.toDomain() } }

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
        // Plus sample section passes so binding IDs across Section_1..Section_5 works offline too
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
            GateTapLogEntity(
                transactionId = "PRK-S2-20261208093000-3581",
                sectionNumber = 2,
                platNomor = "L 4509 XQ",
                nama = "Andi Wijaya",
                selectedCategoryApi = VehicleCategory.MPV_WAGON.apiValue,
                tariffDeducted = 5_000,
                balanceBefore = 90_000,
                balanceAfter = 85_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_2 • Tarif MPV/Wagon Rp 5.000",
                timestampMillis = now - (1 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = "PRK-S2-20261208093000-3581",
                sectionNumber = 2,
                platNomor = "L 4509 XQ",
                nama = "Andi Wijaya",
                selectedCategoryApi = VehicleCategory.MPV_WAGON.apiValue,
                tariffDeducted = 0,
                balanceBefore = 0,
                balanceAfter = 100_000,
                isSuccess = true,
                statusMessage = "Top-Up Saldo Baru +Rp 100.000 (Terdaftar di Section_2)",
                timestampMillis = now - (8 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = "PRK-S3-20261205164500-5190",
                sectionNumber = 3,
                platNomor = "N 7723 UV",
                nama = "Hendra Gunawan",
                selectedCategoryApi = VehicleCategory.TRUCK_BUS.apiValue,
                tariffDeducted = 5_500,
                balanceBefore = 104_500,
                balanceAfter = 99_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_3 • Tarif Niaga Rp 5.500",
                timestampMillis = now - (3 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = "PRK-S4-20261201101500-6420",
                sectionNumber = 4,
                platNomor = "AB 5512 CD",
                nama = "Dewi Lestari",
                selectedCategoryApi = VehicleCategory.MPV_WAGON.apiValue,
                tariffDeducted = 5_000,
                balanceBefore = 45_000,
                balanceAfter = 40_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_4 • Tarif MPV/Wagon Rp 5.000",
                timestampMillis = now - (6 * dayMs),
            ),
            GateTapLogEntity(
                transactionId = "PRK-S5-20261211190000-7804",
                sectionNumber = 5,
                platNomor = "F 9091 GH",
                nama = "Rizky Pratama",
                selectedCategoryApi = VehicleCategory.MPV_WAGON.apiValue,
                tariffDeducted = 5_000,
                balanceBefore = 100_000,
                balanceAfter = 95_000,
                isSuccess = true,
                statusMessage = "Scan Petugas Gate Section_5 • Tarif MPV/Wagon Rp 5.000",
                timestampMillis = now - (5 * hourMs),
            ),
        )
        initialLogs.forEach { dao.insertTapLog(it) }
    }

    /**
     * Masuk / Login user menggunakan Plat Nomor Kendaraan.
     * Menarik semua data transaksi & arsip yang cocok dengan plat nomor tersebut dari server Apps Script maupun cache lokal.
     */
    suspend fun loginWithVehiclePlate(rawPlate: String): Result<ParkingMember?> {
        if (!SmartParkCrypto.isValidPlateFormat(rawPlate)) {
            return Result.failure(
                IllegalArgumentException("Masukkan plat nomor kendaraan yang valid (contoh: B 1234 ABC atau DK 1234 AB).")
            )
        }
        val formattedPlate = SmartParkCrypto.formatPlateDisplay(rawPlate)
        val normalizedPlate = SmartParkCrypto.normalizePlate(rawPlate)

        if (dao.countMembers() == 0) {
            seedUserPassAndHistory()
        }

        val prefs = prefsRepo.prefsFlow.first()
        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        if (url.isNotBlank()) {
            when (val fetchResult = tryFetchDashboardJsonStatus(url = url, memberId = null, platNomor = formattedPlate)) {
                is DashboardFetchOutcome.Success -> {
                    _serverSyncState.value = ServerSyncState.SYNCED
                    upsertAllMatchingPlateFromServer(
                        dashboard = fetchResult.response,
                        normalizedPlate = normalizedPlate,
                        secretKey = prefs.secretKey,
                    )
                }
                DashboardFetchOutcome.HtmlPortalOnly -> {
                    _serverSyncState.value = ServerSyncState.PORTAL_ONLY_NO_API
                }
                DashboardFetchOutcome.Failed -> {
                    _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
                }
            }
        }

        val matchingLocal = dao.getMembersByPlateOnce(normalizedPlate)
        val primary = matchingLocal.firstOrNull { it.statusApi == PassStatus.AKTIF.apiValue }
            ?: matchingLocal.firstOrNull { it.statusApi == PassStatus.NONAKTIF_ARSIP.apiValue }
            ?: matchingLocal.firstOrNull()

        prefsRepo.setLoggedInVehicle(
            plate = formattedPlate,
            memberId = primary?.id ?: "",
        )
        return Result.success(primary?.toDomain())
    }

    suspend fun logoutVehiclePlate() {
        prefsRepo.clearPlateSession()
    }

    /**
     * Membaca/mengimpor QR Voucher dari Admin (QR-Parkir-{id}.png atau token PRK-S{1..5}-....SIG)
     * maupun ID Transaksi, lalu mengarahkan user otomatis ke Section_1..Section_5 yang sesuai.
     */
    suspend fun bindRegisteredMember(rawIdOrToken: String): Result<ParkingMember> {
        val parsed = SmartParkCrypto.parseAdminQrPayload(rawIdOrToken)
        val cleanId = parsed?.transactionId ?: SmartParkCrypto.extractTransactionId(rawIdOrToken)
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Masukkan ID Transaksi atau Token QR yang valid."))
        }

        // 1. Try syncing from deployed Apps Script JSON endpoint if configured
        val prefs = prefsRepo.prefsFlow.first()
        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        if (url.isNotBlank()) {
            val serverDashboard = tryFetchDashboardJson(url = url, memberId = cleanId, platNomor = prefs.loggedInPlate.ifBlank { null })
            if (serverDashboard != null && serverDashboard.status.equals("success", ignoreCase = true)) {
                val activeDto = serverDashboard.transaksi.orEmpty().firstOrNull {
                    it.id.equals(cleanId, ignoreCase = true)
                }
                val archiveDto = serverDashboard.arsip.orEmpty().firstOrNull {
                    it.id.equals(cleanId, ignoreCase = true)
                }
                val synced = upsertSingleUserFromServerDtos(
                    activeDto = activeDto,
                    archiveDto = archiveDto,
                    secretKey = prefs.secretKey,
                    overrideQrToken = parsed?.takeIf { it.hasValidSignatureFormat }?.rawToken,
                )
                if (synced != null) {
                    val syncedPlate = synced.platNomor.takeIf { it != "-" && it.isNotBlank() }
                        ?: prefs.loggedInPlate.ifBlank { synced.platNomor }
                    prefsRepo.setLoggedInVehicle(syncedPlate, synced.id)
                    return Result.success(synced.toDomain())
                }
            }
        }

        // 2. Check existing local cache
        val existing = dao.getMemberById(cleanId)
        if (existing != null) {
            val updated = if (parsed != null && parsed.hasValidSignatureFormat && existing.qrToken != parsed.rawToken) {
                existing.copy(qrToken = parsed.rawToken).also { dao.upsertMember(it) }
            } else {
                existing
            }
            prefsRepo.setLoggedInVehicle(updated.platNomor, updated.id)
            return Result.success(updated.toDomain())
        }

        // 3. Import fresh Admin-generated QR Token / ID directly into its auto-detected Section bound to logged-in plate
        if (parsed != null) {
            val currentMember = dao.getMemberById(prefs.registeredMemberId)
            val now = System.currentTimeMillis()
            val ownerName = prefs.profileName.ifBlank { currentMember?.nama ?: "Pemilik QR" }
            val ownerPlate = prefs.loggedInPlate.ifBlank { currentMember?.platNomor ?: "PLAT TERDAFTAR" }
            val ownerEmail = prefs.profileEmail.ifBlank { currentMember?.email ?: "-" }
            val ownerAddress = currentMember?.alamat ?: "Terdaftar via Voucher QR Admin"
            val category = currentMember?.let { VehicleCategory.fromApiValue(it.kategoriApi) }
                ?: VehicleCategory.MOTOR
            val initialBalance = currentMember?.saldoAktif ?: 20_000
            val qrToStore = if (parsed.hasValidSignatureFormat) {
                parsed.rawToken
            } else {
                SmartParkCrypto.generateSecureQrToken(
                    idTransaksi = parsed.transactionId,
                    kategoriApiValue = category.apiValue,
                    saldoAktif = initialBalance,
                    secretKey = prefs.secretKey,
                )
            }
            val importedEntity = ParkingMemberEntity(
                id = parsed.transactionId,
                sectionNumber = parsed.section.number,
                nama = ownerName,
                platNomor = ownerPlate,
                email = ownerEmail,
                alamat = ownerAddress,
                kategoriApi = category.apiValue,
                topupBaru = initialBalance,
                rolloverLama = 0,
                saldoAktif = initialBalance,
                statusApi = PassStatus.AKTIF.apiValue,
                waktuDaftarMillis = now,
                terakhirAktifMillis = now,
                qrToken = qrToStore,
            )
            dao.upsertMember(importedEntity)
            prefsRepo.setLoggedInVehicle(importedEntity.platNomor, importedEntity.id)
            dao.insertTapLog(
                GateTapLogEntity(
                    transactionId = importedEntity.id,
                    sectionNumber = parsed.section.number,
                    platNomor = importedEntity.platNomor,
                    nama = importedEntity.nama,
                    selectedCategoryApi = category.apiValue,
                    tariffDeducted = 0,
                    balanceBefore = 0,
                    balanceAfter = initialBalance,
                    isSuccess = true,
                    statusMessage = "QR Admin berhasil dibaca & terhubung ke ${parsed.section.sheetName}",
                    timestampMillis = now,
                )
            )
            return Result.success(importedEntity.toDomain())
        }

        return Result.failure(
            IllegalArgumentException("ID \"$cleanId\" tidak ditemukan. Gunakan format PRK-S1-... atau pindai gambar QR dari Admin.")
        )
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
            val cleanPlat = SmartParkCrypto.formatPlateDisplay(platNomor).ifBlank { currentMember.platNomor }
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
            prefsRepo.setLoggedInVehicle(cleanPlat, currentMember.id)
        } else if (platNomor.isNotBlank()) {
            prefsRepo.setLoggedInVehicle(platNomor, "")
        }
    }

    /**
     * Sinkronisasi saldo & semua riwayat transaksi berdasarkan Plat Nomor Kendaraan yang sedang masuk.
     */
    suspend fun syncUserBalanceFromServer(): Result<String> {
        val prefs = prefsRepo.prefsFlow.first()
        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        val activePlate = prefs.loggedInPlate
        val normalizedPlate = SmartParkCrypto.normalizePlate(activePlate)
        val memberId = prefs.registeredMemberId

        // Always update 30-day local expiry check for all records matching this vehicle plate
        val now = System.currentTimeMillis()
        val matchingLocal = if (normalizedPlate.isNotBlank()) {
            dao.getMembersByPlateOnce(normalizedPlate)
        } else {
            listOfNotNull(dao.getMemberById(memberId))
        }
        matchingLocal.forEach { localMember ->
            val idleDays = ((now - localMember.terakhirAktifMillis) / 86_400_000L).toInt()
            if (idleDays >= ParkingSection.INACTIVE_DAYS_LIMIT &&
                localMember.statusApi != PassStatus.NONAKTIF_ARSIP.apiValue
            ) {
                dao.upsertMember(localMember.copy(statusApi = PassStatus.NONAKTIF_ARSIP.apiValue))
            }
        }

        if (url.isBlank()) {
            _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
            return Result.success("Data plat $activePlate & masa aktif 30 hari diperiksa (Mode Lokal).")
        }

        return try {
            val rawResponse = apiService.fetchUserDashboardRaw(
                url = url,
                transactionId = memberId.ifBlank { null },
                platNomor = activePlate.ifBlank { null },
                adminPin = AppsScriptConfig.DEFAULT_PIN,
            )
            val bodyString = rawResponse.body()?.string()?.trim().orEmpty()
            if (!rawResponse.isSuccessful) {
                _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
                return Result.success("Server HTTP ${rawResponse.code()} • Data Admin belum tersinkron.")
            }
            if (!bodyString.startsWith("{")) {
                _serverSyncState.value = ServerSyncState.PORTAL_ONLY_NO_API
                return Result.success("Web App Admin aktif sebagai Portal HTML (doGet/doPost JSON belum aktif di Apps Script).")
            }

            val parsed = dashboardAdapter.fromJson(bodyString)
            if (parsed == null) {
                _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
                return Result.success("Data lokal plat $activePlate diperiksa.")
            }
            if (!parsed.status.equals("success", ignoreCase = true)) {
                _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
                return Result.failure(IllegalStateException(parsed.message ?: "Gagal memuat data server."))
            }

            _serverSyncState.value = ServerSyncState.SYNCED
            val syncedList = upsertAllMatchingPlateFromServer(
                dashboard = parsed,
                normalizedPlate = normalizedPlate,
                secretKey = prefs.secretKey,
            )
            val primary = syncedList.firstOrNull { it.statusApi == PassStatus.AKTIF.apiValue }
                ?: syncedList.firstOrNull()

            if (primary != null) {
                prefsRepo.setLoggedInVehicle(activePlate.ifBlank { primary.platNomor }, primary.id)
                Result.success("Data plat $activePlate tersinkron dengan Admin (${primary.sectionNumber.let { "Section_$it" }}).")
            } else {
                Result.success("Terhubung ke Admin. Belum ada transaksi plat $activePlate di Google Sheet.")
            }
        } catch (_: Exception) {
            _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
            Result.success("Tidak dapat menjangkau server Admin • Menampilkan data lokal plat $activePlate.")
        }
    }

    private sealed interface DashboardFetchOutcome {
        data class Success(val response: AppsScriptDashboardResponse) : DashboardFetchOutcome
        data object HtmlPortalOnly : DashboardFetchOutcome
        data object Failed : DashboardFetchOutcome
    }

    private suspend fun tryFetchDashboardJsonStatus(
        url: String,
        memberId: String?,
        platNomor: String?,
    ): DashboardFetchOutcome {
        return try {
            val rawResponse = apiService.fetchUserDashboardRaw(
                url = url,
                transactionId = memberId?.ifBlank { null },
                platNomor = platNomor?.ifBlank { null },
                adminPin = AppsScriptConfig.DEFAULT_PIN,
            )
            if (!rawResponse.isSuccessful) return DashboardFetchOutcome.Failed
            val bodyString = rawResponse.body()?.string()?.trim().orEmpty()
            if (!bodyString.startsWith("{")) return DashboardFetchOutcome.HtmlPortalOnly
            val parsed = dashboardAdapter.fromJson(bodyString) ?: return DashboardFetchOutcome.Failed
            if (!parsed.status.equals("success", ignoreCase = true)) return DashboardFetchOutcome.Failed
            DashboardFetchOutcome.Success(parsed)
        } catch (_: Exception) {
            DashboardFetchOutcome.Failed
        }
    }

    private suspend fun tryFetchDashboardJson(
        url: String,
        memberId: String?,
        platNomor: String?,
    ): AppsScriptDashboardResponse? {
        return (tryFetchDashboardJsonStatus(url, memberId, platNomor) as? DashboardFetchOutcome.Success)?.response
    }

    private suspend fun upsertAllMatchingPlateFromServer(
        dashboard: AppsScriptDashboardResponse,
        normalizedPlate: String,
        secretKey: String,
    ): List<ParkingMemberEntity> {
        if (normalizedPlate.isBlank()) return emptyList()
        val results = mutableListOf<ParkingMemberEntity>()

        dashboard.transaksi.orEmpty()
            .filter { SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate }
            .forEach { dto ->
                upsertSingleUserFromServerDtos(
                    activeDto = dto,
                    archiveDto = null,
                    secretKey = secretKey,
                )?.let { results.add(it) }
            }

        dashboard.arsip.orEmpty()
            .filter { SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate }
            .forEach { archDto ->
                upsertSingleUserFromServerDtos(
                    activeDto = null,
                    archiveDto = archDto,
                    secretKey = secretKey,
                )?.let { results.add(it) }
            }

        val now = System.currentTimeMillis()
        dashboard.permohonanTopUp.orEmpty()
            .filter { SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate && it.requestId.isNotBlank() }
            .forEach { reqDto ->
                val existingReq = dao.getTopUpRequestById(reqDto.requestId)
                val newStatus = TopUpRequestStatus.fromApiValue(reqDto.status)
                val entity = TopUpRequestEntity(
                    requestId = reqDto.requestId,
                    platNomor = SmartParkCrypto.formatPlateDisplay(reqDto.plat),
                    nama = reqDto.nama,
                    email = reqDto.email,
                    alamat = reqDto.alamat,
                    kategoriApi = reqDto.kategori,
                    nominalTopup = reqDto.nominalTopup,
                    paymentMethodApi = reqDto.metodePembayaran,
                    bankTujuan = reqDto.bankTujuan,
                    buktiTransferUri = reqDto.buktiUrl.ifBlank { existingReq?.buktiTransferUri ?: "" },
                    catatanUser = reqDto.catatanUser,
                    statusApi = newStatus.apiValue,
                    catatanAdmin = reqDto.catatanAdmin,
                    createdAtMillis = existingReq?.createdAtMillis ?: now,
                    verifiedAtMillis = if (newStatus != TopUpRequestStatus.MENUNGGU_VERIFIKASI) {
                        existingReq?.verifiedAtMillis ?: now
                    } else {
                        null
                    },
                )
                dao.upsertTopUpRequest(entity)
                if (existingReq != null && existingReq.statusApi != newStatus.apiValue) {
                    val statusMsg = when (newStatus) {
                        TopUpRequestStatus.DISETUJUI ->
                            "Top-Up ${entity.requestId} (+Rp ${entity.nominalTopup}) diverifikasi & disetujui Admin"
                        TopUpRequestStatus.DITOLAK ->
                            "Permohonan ${entity.requestId} ditolak Admin: ${entity.catatanAdmin.ifBlank { "Periksa bukti bayar" }}"
                        TopUpRequestStatus.MENUNGGU_VERIFIKASI ->
                            "Permohonan ${entity.requestId} menunggu verifikasi Admin"
                    }
                    dao.insertTapLog(
                        GateTapLogEntity(
                            transactionId = entity.requestId,
                            sectionNumber = 1,
                            platNomor = entity.platNomor,
                            nama = entity.nama,
                            selectedCategoryApi = entity.kategoriApi,
                            tariffDeducted = 0,
                            balanceBefore = 0,
                            balanceAfter = if (newStatus == TopUpRequestStatus.DISETUJUI) entity.nominalTopup else 0,
                            isSuccess = newStatus == TopUpRequestStatus.DISETUJUI,
                            statusMessage = statusMsg,
                            timestampMillis = now,
                        )
                    )
                }
            }

        return results
    }

    private suspend fun upsertSingleUserFromServerDtos(
        activeDto: com.example.data.remote.AppsScriptTrxDto?,
        archiveDto: com.example.data.remote.AppsScriptArsipDto?,
        secretKey: String,
        overrideQrToken: String? = null,
    ): ParkingMemberEntity? {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        if (activeDto != null) {
            val existingBeforeSync = dao.getMemberById(activeDto.id)
            val sec = ParkingSection.fromSheetName(activeDto.section)
            val lastActive = now - ((ParkingSection.INACTIVE_DAYS_LIMIT - activeDto.sisaHariAktif).coerceAtLeast(0) * dayMs)
            val qrToken = activeDto.qrPayload.ifBlank {
                overrideQrToken ?: SmartParkCrypto.generateSecureQrToken(
                    activeDto.id,
                    activeDto.kategori,
                    activeDto.totalSaldoAktif,
                    secretKey,
                )
            }
            val entity = ParkingMemberEntity(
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
                waktuDaftarMillis = existingBeforeSync?.waktuDaftarMillis ?: now,
                terakhirAktifMillis = lastActive,
                qrToken = qrToken,
            )
            dao.upsertMember(entity)
            if (existingBeforeSync != null && existingBeforeSync.saldoAktif > entity.saldoAktif && entity.statusApi == PassStatus.AKTIF.apiValue) {
                val deducted = existingBeforeSync.saldoAktif - entity.saldoAktif
                dao.insertTapLog(
                    GateTapLogEntity(
                        transactionId = entity.id,
                        sectionNumber = sec.number,
                        platNomor = entity.platNomor,
                        nama = entity.nama,
                        selectedCategoryApi = entity.kategoriApi,
                        tariffDeducted = deducted,
                        balanceBefore = existingBeforeSync.saldoAktif,
                        balanceAfter = entity.saldoAktif,
                        isSuccess = true,
                        statusMessage = "Pemotongan saldo tersinkron dari Gerbang Admin (${sec.sheetName})",
                        timestampMillis = now,
                    )
                )
            }
            return entity
        }

        if (archiveDto != null) {
            val sec = ParkingSection.fromSheetName(archiveDto.sectionAsal)
            val entity = ParkingMemberEntity(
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
                qrToken = overrideQrToken ?: SmartParkCrypto.generateSecureQrToken(
                    archiveDto.id,
                    archiveDto.kategori,
                    archiveDto.saldoMengendap,
                    secretKey,
                ),
            )
            dao.upsertMember(entity)
            return entity
        }
        return null
    }

    /**
     * Mengajukan Permohonan Top-Up (Rp 20.000 - Rp 100.000).
     * Saldo TIDAK langsung bertambah sebelum pembayaran (Transfer + Bukti atau Tunai Counter)
     * diverifikasi dan disetujui oleh Admin.
     */
    suspend fun ajukanPermohonanTopUp(
        nama: String,
        platNomor: String,
        email: String,
        alamat: String,
        kategori: VehicleCategory,
        nominalTopup: Int,
        metodePembayaran: TopUpPaymentMethod,
        bankTujuan: String,
        buktiPreviewUri: String,
        buktiBase64: String,
        catatanUser: String,
    ): Result<TopUpRequestRecord> {
        if (nominalTopup < 20_000 || nominalTopup > 100_000) {
            return Result.failure(IllegalArgumentException("Nominal top-up harus antara Rp 20.000 hingga Rp 100.000."))
        }
        val cleanPlat = SmartParkCrypto.formatPlateDisplay(platNomor)
        if (nama.isBlank() || cleanPlat.isBlank() || email.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama, Plat Nomor, dan Email wajib diisi."))
        }
        if (metodePembayaran == TopUpPaymentMethod.TRANSFER_BANK) {
            if (bankTujuan.isBlank()) {
                return Result.failure(IllegalArgumentException("Pilih rekening tujuan transfer terlebih dahulu."))
            }
            if (buktiBase64.isBlank()) {
                return Result.failure(IllegalArgumentException("Wajib melampirkan foto bukti transfer sebelum mengirim permohonan."))
            }
        }

        val archived = dao.getArchivedByPlate(cleanPlat)
        if (archived != null) {
            return Result.failure(
                IllegalStateException("Akun Anda (${archived.id}) sedang berada di Arsip >30 hari. Harap ke Kantor Pusat untuk aktivasi ulang terlebih dahulu.")
            )
        }

        val cleanAlamat = alamat.trim().ifBlank { "Terdaftar via SmartPark User" }
        val cleanNote = catatanUser.trim()
        val prefs = prefsRepo.prefsFlow.first()
        val deployUrl = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }

        if (deployUrl.isNotBlank()) {
            try {
                val rawRemote = apiService.submitUserTopUpRaw(
                    url = deployUrl,
                    body = UserTopUpRequest(
                        action = "ajukanTopUpParkir",
                        kategori = kategori.apiValue,
                        nominalTopup = nominalTopup,
                        nama = nama.trim(),
                        plat = cleanPlat,
                        email = email.trim().lowercase(),
                        alamat = cleanAlamat,
                        metodePembayaran = metodePembayaran.apiValue,
                        bankTujuan = if (metodePembayaran == TopUpPaymentMethod.TRANSFER_BANK) bankTujuan else "Loket Counter Kantor Pusat",
                        buktiBase64 = if (metodePembayaran == TopUpPaymentMethod.TRANSFER_BANK) buktiBase64 else "",
                        catatanUser = cleanNote,
                    ),
                )
                val bodyStr = rawRemote.body()?.string()?.trim().orEmpty()
                if (rawRemote.isSuccessful && bodyStr.startsWith("{")) {
                    val remote = topUpAdapter.fromJson(bodyStr)
                    if (remote != null && remote.status.equals("success", ignoreCase = true) && remote.data != null) {
                        _serverSyncState.value = ServerSyncState.SYNCED
                        val dto = remote.data
                        val now = System.currentTimeMillis()
                        val reqEntity = TopUpRequestEntity(
                            requestId = dto.requestId,
                            platNomor = SmartParkCrypto.formatPlateDisplay(dto.plat.ifBlank { cleanPlat }),
                            nama = dto.nama.ifBlank { nama.trim() },
                            email = dto.email.ifBlank { email.trim().lowercase() },
                            alamat = cleanAlamat,
                            kategoriApi = dto.kategori.ifBlank { kategori.apiValue },
                            nominalTopup = if (dto.nominalTopup > 0) dto.nominalTopup else nominalTopup,
                            paymentMethodApi = dto.metodePembayaran.ifBlank { metodePembayaran.apiValue },
                            bankTujuan = dto.bankTujuan.ifBlank { bankTujuan },
                            buktiTransferUri = buktiPreviewUri.ifBlank { dto.buktiUrl },
                            catatanUser = cleanNote,
                            statusApi = TopUpRequestStatus.fromApiValue(dto.status).apiValue,
                            catatanAdmin = dto.catatanAdmin,
                            createdAtMillis = now,
                            verifiedAtMillis = null,
                        )
                        dao.upsertTopUpRequest(reqEntity)
                        dao.insertTapLog(
                            GateTapLogEntity(
                                transactionId = reqEntity.requestId,
                                sectionNumber = 1,
                                platNomor = reqEntity.platNomor,
                                nama = reqEntity.nama,
                                selectedCategoryApi = reqEntity.kategoriApi,
                                tariffDeducted = 0,
                                balanceBefore = 0,
                                balanceAfter = 0,
                                isSuccess = true,
                                statusMessage = if (metodePembayaran == TopUpPaymentMethod.TRANSFER_BANK) {
                                    "Permohonan Top-Up Rp $nominalTopup (Transfer + Bukti) terkirim • Menunggu verifikasi Admin"
                                } else {
                                    "Permohonan Top-Up Rp $nominalTopup (Bayar Counter) terkirim • Bayar di loket untuk verifikasi"
                                },
                                timestampMillis = now,
                            )
                        )
                        return Result.success(reqEntity.toDomain())
                    } else if (remote != null && !remote.status.equals("success", ignoreCase = true)) {
                        _serverSyncState.value = ServerSyncState.SYNCED
                        return Result.failure(
                            IllegalStateException(remote.message ?: "Permohonan top-up ditolak oleh server Admin.")
                        )
                    }
                } else {
                    _serverSyncState.value = ServerSyncState.PORTAL_ONLY_NO_API
                }
            } catch (_: Exception) {
                _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
            }
        }

        // Fallback antrean lokal MENUNGGU_VERIFIKASI (TIDAK menambah saldo aktif sama sekali)
        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date(now))
        val rand = Random.nextInt(1000, 9999)
        val requestId = "REQ-$stamp-$rand"
        val reqEntity = TopUpRequestEntity(
            requestId = requestId,
            platNomor = cleanPlat,
            nama = nama.trim(),
            email = email.trim().lowercase(),
            alamat = cleanAlamat,
            kategoriApi = kategori.apiValue,
            nominalTopup = nominalTopup,
            paymentMethodApi = metodePembayaran.apiValue,
            bankTujuan = if (metodePembayaran == TopUpPaymentMethod.TRANSFER_BANK) bankTujuan else "Loket Counter Kantor Pusat",
            buktiTransferUri = buktiPreviewUri,
            catatanUser = cleanNote,
            statusApi = TopUpRequestStatus.MENUNGGU_VERIFIKASI.apiValue,
            catatanAdmin = "",
            createdAtMillis = now,
            verifiedAtMillis = null,
        )
        dao.upsertTopUpRequest(reqEntity)
        dao.insertTapLog(
            GateTapLogEntity(
                transactionId = requestId,
                sectionNumber = 1,
                platNomor = cleanPlat,
                nama = nama.trim(),
                selectedCategoryApi = kategori.apiValue,
                tariffDeducted = 0,
                balanceBefore = 0,
                balanceAfter = 0,
                isSuccess = true,
                statusMessage = "Permohonan Top-Up Rp $nominalTopup dicatat (Menunggu Verifikasi Admin & Sinkronisasi)",
                timestampMillis = now,
            )
        )
        return Result.success(reqEntity.toDomain())
    }
}
