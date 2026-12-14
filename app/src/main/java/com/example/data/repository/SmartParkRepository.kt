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
        // Privacy-by-design: do not pre-seed other users' vehicle plates, emails, or balances locally.
    }

    suspend fun hasBoundSecurityPin(rawPlate: String): Boolean {
        if (!SmartParkCrypto.isValidPlateFormat(rawPlate)) return false
        val prefs = prefsRepo.prefsFlow.first()
        val normalizedPlate = SmartParkCrypto.normalizePlate(rawPlate)
        val plateKey = SmartParkCrypto.hashPlateLookupKey(normalizedPlate, prefs.secretKey)
        return prefsRepo.getPlateSecurityRecord(plateKey) != null
    }

    /**
     * Masuk / Login aman dengan Plat Nomor Kendaraan + PIN Keamanan Pribadi (6 digit)
     * + Verifikasi Pemilik (Email Terdaftar / ID Transaksi) untuk aktivasi perangkat baru atau pendaftaran.
     */
    suspend fun loginWithVehiclePlate(
        rawPlate: String,
        securityPin: String,
        ownerVerification: String = "",
    ): Result<ParkingMember?> {
        if (!SmartParkCrypto.isValidPlateFormat(rawPlate)) {
            return Result.failure(
                IllegalArgumentException("Masukkan plat nomor kendaraan yang valid (contoh: B 1234 ABC atau DK 1234 AB).")
            )
        }
        val formattedPlate = SmartParkCrypto.formatPlateDisplay(rawPlate)
        val normalizedPlate = SmartParkCrypto.normalizePlate(rawPlate)
        val prefs = prefsRepo.prefsFlow.first()
        val plateKey = SmartParkCrypto.hashPlateLookupKey(normalizedPlate, prefs.secretKey)

        // 1. Brute-force lockout check
        val lockout = prefsRepo.getAuthLockoutState(plateKey)
        val lockSeconds = lockout.remainingLockSeconds()
        if (lockSeconds > 0) {
            return Result.failure(
                IllegalStateException("Akses sementara dikunci demi keamanan. Coba lagi dalam $lockSeconds detik.")
            )
        }

        // 2. Strong 6-digit PIN policy validation
        val pinInput = securityPin.trim()
        val pinError = SmartParkCrypto.validateSecurityPinError(pinInput)
        if (pinError != null) {
            return Result.failure(IllegalArgumentException(pinError))
        }

        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        val existingSecurity = prefsRepo.getPlateSecurityRecord(plateKey)

        // Case A: Vehicle already has a salted PBKDF2 PIN bound on this device
        if (existingSecurity != null) {
            val candidateHash = SmartParkCrypto.hashCredentialWithSalt(
                rawCredential = pinInput,
                normalizedPlate = normalizedPlate,
                saltHex = existingSecurity.saltHex,
            )
            if (!SmartParkCrypto.constantTimeEquals(candidateHash, existingSecurity.pinHash)) {
                val updatedLock = prefsRepo.recordFailedAuthAttempt(plateKey)
                val waitSec = updatedLock.remainingLockSeconds()
                val msg = if (waitSec > 0) {
                    "Verifikasi gagal terlalu sering. Akun dikunci selama $waitSec detik."
                } else {
                    "Verifikasi gagal. Periksa kembali plat nomor dan PIN keamanan Anda."
                }
                return Result.failure(SecurityException(msg))
            }

            prefsRepo.clearAuthAttempts(plateKey)

            if (url.isNotBlank()) {
                when (val fetchResult = tryFetchDashboardJsonStatus(url = url, memberId = null, platNomor = formattedPlate)) {
                    is DashboardFetchOutcome.Success -> {
                        _serverSyncState.value = ServerSyncState.SYNCED
                        upsertAllMatchingPlateFromServer(
                            dashboard = fetchResult.response,
                            normalizedPlate = normalizedPlate,
                            secretKey = prefs.secretKey,
                            expectedOwnerEmailHash = existingSecurity.ownerEmailHash,
                            securitySalt = existingSecurity.saltHex,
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

        // Case B: First-time login / activation on this device — require owner proof (Email or Transaction ID)
        val ownerProof = ownerVerification.trim()
        if (ownerProof.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Untuk aktivasi awal di perangkat ini, masukkan Email Pemilik (atau ID Transaksi resmi jika kendaraan sudah terdaftar).")
            )
        }

        // Check server records in memory BEFORE writing anything to Room
        var fetchedDashboard: AppsScriptDashboardResponse? = null
        if (url.isNotBlank()) {
            when (val fetchResult = tryFetchDashboardJsonStatus(url = url, memberId = null, platNomor = formattedPlate)) {
                is DashboardFetchOutcome.Success -> {
                    _serverSyncState.value = ServerSyncState.SYNCED
                    fetchedDashboard = fetchResult.response
                }
                DashboardFetchOutcome.HtmlPortalOnly -> {
                    _serverSyncState.value = ServerSyncState.PORTAL_ONLY_NO_API
                }
                DashboardFetchOutcome.Failed -> {
                    _serverSyncState.value = ServerSyncState.OFFLINE_OR_ERROR
                }
            }
        }

        val serverActive = fetchedDashboard?.transaksi.orEmpty()
            .filter { SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate }
        val serverArchive = fetchedDashboard?.arsip.orEmpty()
            .filter { SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate }
        val serverTopUps = fetchedDashboard?.effectiveTopUps.orEmpty()
            .filter { SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate }
        val localExisting = dao.getMembersByPlateOnce(normalizedPlate)
        val localTopUps = dao.getTopUpRequestsByPlateOnce(normalizedPlate)

        val hasExistingAccount = serverActive.isNotEmpty() ||
            serverArchive.isNotEmpty() ||
            serverTopUps.isNotEmpty() ||
            localExisting.isNotEmpty() ||
            localTopUps.isNotEmpty()

        var verifiedEmailForHash = ""

        if (hasExistingAccount) {
            val candidateEmails = buildList {
                serverActive.forEach { add(it.email) }
                serverArchive.forEach { add(it.email) }
                serverTopUps.forEach { add(it.email) }
                localExisting.forEach { add(it.email) }
                localTopUps.forEach { add(it.email) }
            }.map { it.trim().lowercase() }
                .filter { it.isNotBlank() && it != "-" && !it.contains("***") }
                .distinct()

            val candidateIds = buildList {
                serverActive.forEach { add(it.id) }
                serverArchive.forEach { add(it.id) }
                serverTopUps.forEach { add(it.requestId) }
                localExisting.forEach { add(it.id) }
                localTopUps.forEach { add(it.requestId) }
            }.map { it.trim().uppercase() }
                .filter { it.isNotBlank() }
                .distinct()

            val emailMatched = candidateEmails.firstOrNull { knownEmail ->
                SmartParkCrypto.constantTimeEquals(ownerProof.lowercase(), knownEmail)
            }
            val idMatched = candidateIds.any { knownId ->
                SmartParkCrypto.constantTimeEquals(ownerProof.uppercase(), knownId)
            }

            if (emailMatched == null && !idMatched) {
                val updatedLock = prefsRepo.recordFailedAuthAttempt(plateKey)
                val waitSec = updatedLock.remainingLockSeconds()
                val msg = if (waitSec > 0) {
                    "Verifikasi kepemilikan gagal berulang kali. Akses dikunci selama $waitSec detik."
                } else {
                    "Verifikasi pemilik gagal. Pastikan Email terdaftar atau ID Transaksi sesuai dengan kendaraan Anda."
                }
                return Result.failure(SecurityException(msg))
            }

            verifiedEmailForHash = emailMatched
                ?: candidateEmails.firstOrNull()
                ?: if (SmartParkCrypto.isValidOwnerEmail(ownerProof)) ownerProof.lowercase() else ""
        } else {
            if (!SmartParkCrypto.isValidOwnerEmail(ownerProof)) {
                return Result.failure(
                    IllegalArgumentException("Masukkan alamat Email valid untuk mendaftarkan proteksi pemilik kendaraan ini.")
                )
            }
            verifiedEmailForHash = ownerProof.lowercase()
        }

        // Bind new salted PBKDF2 security record for this plate
        val saltHex = SmartParkCrypto.generateRandomSaltHex()
        val pinHash = SmartParkCrypto.hashCredentialWithSalt(
            rawCredential = pinInput,
            normalizedPlate = normalizedPlate,
            saltHex = saltHex,
        )
        val emailHash = if (verifiedEmailForHash.isNotBlank()) {
            SmartParkCrypto.hashOwnerEmail(verifiedEmailForHash, saltHex)
        } else {
            ""
        }
        prefsRepo.savePlateSecurityRecord(
            plateLookupKey = plateKey,
            pinHash = pinHash,
            saltHex = saltHex,
            ownerEmailHash = emailHash,
        )

        if (fetchedDashboard != null) {
            upsertAllMatchingPlateFromServer(
                dashboard = fetchedDashboard,
                normalizedPlate = normalizedPlate,
                secretKey = prefs.secretKey,
                expectedOwnerEmailHash = emailHash,
                securitySalt = saltHex,
            )
        }

        val matchingLocal = dao.getMembersByPlateOnce(normalizedPlate)
        val primary = matchingLocal.firstOrNull { it.statusApi == PassStatus.AKTIF.apiValue }
            ?: matchingLocal.firstOrNull { it.statusApi == PassStatus.NONAKTIF_ARSIP.apiValue }
            ?: matchingLocal.firstOrNull()

        prefsRepo.setLoggedInVehicle(
            plate = formattedPlate,
            memberId = primary?.id ?: "",
        )
        if (prefs.profileEmail.isBlank() && verifiedEmailForHash.isNotBlank()) {
            prefsRepo.updateProfile(
                name = prefs.profileName.ifBlank { primary?.nama ?: "" },
                phone = prefs.profilePhone,
                email = verifiedEmailForHash,
                photoUri = prefs.profilePhotoUri,
            )
        }
        return Result.success(primary?.toDomain())
    }

    suspend fun logoutVehiclePlate() {
        prefsRepo.clearPlateSession()
    }

    /**
     * Membaca/mengimpor QR Voucher dari Admin (QR-Parkir-{id}.png atau token PRK-S{1..5}-....SIG)
     * maupun ID Transaksi, dengan validasi kepemilikan agar tidak bisa mengambil kartu kendaraan lain.
     */
    suspend fun bindRegisteredMember(rawIdOrToken: String): Result<ParkingMember> {
        val parsed = SmartParkCrypto.parseAdminQrPayload(rawIdOrToken)
        val cleanId = parsed?.transactionId ?: SmartParkCrypto.extractTransactionId(rawIdOrToken)
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Masukkan ID Transaksi atau Token QR yang valid."))
        }

        val prefs = prefsRepo.prefsFlow.first()
        val activePlateNorm = SmartParkCrypto.normalizePlate(prefs.loggedInPlate)
        if (activePlateNorm.isBlank()) {
            return Result.failure(IllegalStateException("Masuk terlebih dahulu dengan plat nomor & PIN keamanan Anda."))
        }

        // 1. Try syncing from deployed Apps Script JSON endpoint if configured
        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        if (url.isNotBlank()) {
            val serverDashboard = tryFetchDashboardJson(url = url, memberId = cleanId, platNomor = prefs.loggedInPlate)
            if (serverDashboard != null && serverDashboard.status.equals("success", ignoreCase = true)) {
                val activeDto = serverDashboard.transaksi.orEmpty().firstOrNull {
                    it.id.equals(cleanId, ignoreCase = true)
                }
                val archiveDto = serverDashboard.arsip.orEmpty().firstOrNull {
                    it.id.equals(cleanId, ignoreCase = true)
                }
                val remotePlate = activeDto?.plat ?: archiveDto?.plat ?: ""
                val remotePlateNorm = SmartParkCrypto.normalizePlate(remotePlate)
                if (remotePlateNorm.isNotBlank() && remotePlate != "-" && remotePlateNorm != activePlateNorm) {
                    return Result.failure(
                        SecurityException("ID Transaksi $cleanId terdaftar untuk kendaraan lain dan ditolak demi keamanan.")
                    )
                }

                val synced = upsertSingleUserFromServerDtos(
                    activeDto = activeDto,
                    archiveDto = archiveDto,
                    secretKey = prefs.secretKey,
                    overrideQrToken = parsed?.takeIf { it.hasValidSignatureFormat }?.rawToken,
                )
                if (synced != null) {
                    prefsRepo.setLoggedInVehicle(prefs.loggedInPlate, synced.id)
                    return Result.success(synced.toDomain())
                }
            }
        }

        // 2. Check existing local cache (strictly scoped to active vehicle plate)
        val existing = dao.getMemberById(cleanId)
        if (existing != null) {
            if (SmartParkCrypto.normalizePlate(existing.platNomor) != activePlateNorm) {
                return Result.failure(
                    SecurityException("ID Transaksi $cleanId milik kendaraan lain dan tidak dapat diakses.")
                )
            }
            val updated = if (parsed != null && parsed.hasValidSignatureFormat && existing.qrToken != parsed.rawToken) {
                existing.copy(qrToken = parsed.rawToken).also { dao.upsertMember(it) }
            } else {
                existing
            }
            prefsRepo.setLoggedInVehicle(prefs.loggedInPlate, updated.id)
            return Result.success(updated.toDomain())
        }

        // 3. Import fresh Admin-generated QR Token / ID bound strictly to the authenticated vehicle plate
        if (parsed != null) {
            val currentMember = dao.getMemberById(prefs.registeredMemberId)
                ?.takeIf { SmartParkCrypto.normalizePlate(it.platNomor) == activePlateNorm }
            val now = System.currentTimeMillis()
            val ownerName = prefs.profileName.ifBlank { currentMember?.nama ?: "Pemilik QR" }
            val ownerPlate = prefs.loggedInPlate
            val ownerEmail = prefs.profileEmail.ifBlank { currentMember?.email ?: "-" }
            val ownerAddress = currentMember?.alamat ?: "Terdaftar via Voucher QR Admin"
            val category = currentMember?.let { VehicleCategory.fromApiValue(it.kategoriApi) }
                ?: VehicleCategory.MOTOR
            val initialBalance = currentMember?.saldoAktif ?: 0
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
            prefsRepo.setLoggedInVehicle(ownerPlate, importedEntity.id)
            dao.insertTapLog(
                GateTapLogEntity(
                    transactionId = importedEntity.id,
                    sectionNumber = parsed.section.number,
                    platNomor = ownerPlate,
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

    suspend fun updateUserProfile(
        name: String,
        phone: String,
        email: String,
        platNomor: String,
        kategori: VehicleCategory,
        photoUri: String,
    ) {
        val cleanName = SmartParkCrypto.sanitizeSpreadsheetInput(name)
        val cleanEmail = SmartParkCrypto.sanitizeSpreadsheetInput(email).lowercase()
        prefsRepo.updateProfile(
            name = cleanName,
            phone = phone.trim(),
            email = cleanEmail,
            photoUri = photoUri,
        )
        val prefs = prefsRepo.prefsFlow.first()
        val activePlateNorm = SmartParkCrypto.normalizePlate(prefs.loggedInPlate)
        val currentMember = dao.getMemberById(prefs.registeredMemberId)
            ?.takeIf { activePlateNorm.isBlank() || SmartParkCrypto.normalizePlate(it.platNomor) == activePlateNorm }
        if (currentMember != null) {
            val newQr = SmartParkCrypto.generateSecureQrToken(
                idTransaksi = currentMember.id,
                kategoriApiValue = kategori.apiValue,
                saldoAktif = currentMember.saldoAktif,
                secretKey = prefs.secretKey,
            )
            dao.upsertMember(
                currentMember.copy(
                    nama = cleanName.ifBlank { currentMember.nama },
                    email = cleanEmail.ifBlank { currentMember.email },
                    kategoriApi = kategori.apiValue,
                    qrToken = newQr,
                )
            )
        }
    }

    /**
     * Sinkronisasi saldo & semua riwayat transaksi berdasarkan Plat Nomor Kendaraan yang sedang terautentikasi.
     */
    suspend fun syncUserBalanceFromServer(): Result<String> {
        val prefs = prefsRepo.prefsFlow.first()
        val url = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }
        val activePlate = prefs.loggedInPlate
        val normalizedPlate = SmartParkCrypto.normalizePlate(activePlate)
        if (normalizedPlate.isBlank()) {
            return Result.failure(IllegalStateException("Masuk terlebih dahulu dengan plat nomor kendaraan Anda."))
        }
        val plateKey = SmartParkCrypto.hashPlateLookupKey(normalizedPlate, prefs.secretKey)
        val securityRec = prefsRepo.getPlateSecurityRecord(plateKey)
        val memberId = prefs.registeredMemberId

        // Always update 30-day local expiry check for all records matching this vehicle plate
        val now = System.currentTimeMillis()
        val matchingLocal = dao.getMembersByPlateOnce(normalizedPlate)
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
                adminPin = "",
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
                expectedOwnerEmailHash = securityRec?.ownerEmailHash.orEmpty(),
                securitySalt = securityRec?.saltHex.orEmpty(),
            )
            val primary = syncedList.firstOrNull { it.statusApi == PassStatus.AKTIF.apiValue }
                ?: syncedList.firstOrNull()

            if (primary != null) {
                prefsRepo.setLoggedInVehicle(activePlate.ifBlank { primary.platNomor }, primary.id)
                Result.success("Data plat $activePlate tersinkron dengan Admin (${primary.sectionNumber.let { "Section_$it" }}).")
            } else {
                Result.success("Terhubung ke Admin. Belum ada transaksi terverifikasi untuk plat $activePlate di Google Sheet.")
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
                adminPin = "",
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
        expectedOwnerEmailHash: String = "",
        securitySalt: String = "",
    ): List<ParkingMemberEntity> {
        if (normalizedPlate.isBlank()) return emptyList()
        val results = mutableListOf<ParkingMemberEntity>()

        fun matchesVerifiedOwner(remoteEmail: String): Boolean {
            if (expectedOwnerEmailHash.isBlank() || securitySalt.isBlank()) return true
            val clean = remoteEmail.trim().lowercase()
            if (clean.isBlank() || clean == "-" || clean.contains("***")) return true
            val candidateHash = SmartParkCrypto.hashOwnerEmail(clean, securitySalt)
            return SmartParkCrypto.constantTimeEquals(candidateHash, expectedOwnerEmailHash)
        }

        dashboard.transaksi.orEmpty()
            .filter {
                SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate &&
                    matchesVerifiedOwner(it.email)
            }
            .forEach { dto ->
                upsertSingleUserFromServerDtos(
                    activeDto = dto,
                    archiveDto = null,
                    secretKey = secretKey,
                )?.let { results.add(it) }
            }

        dashboard.arsip.orEmpty()
            .filter {
                SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate &&
                    matchesVerifiedOwner(it.email)
            }
            .forEach { archDto ->
                upsertSingleUserFromServerDtos(
                    activeDto = null,
                    archiveDto = archDto,
                    secretKey = secretKey,
                )?.let { results.add(it) }
            }

        val now = System.currentTimeMillis()
        dashboard.effectiveTopUps
            .filter {
                SmartParkCrypto.normalizePlate(it.plat) == normalizedPlate &&
                    it.requestId.isNotBlank() &&
                    matchesVerifiedOwner(it.email)
            }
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
        val cleanNama = SmartParkCrypto.sanitizeSpreadsheetInput(nama)
        val cleanEmail = SmartParkCrypto.sanitizeSpreadsheetInput(email).lowercase()
        if (cleanNama.isBlank() || cleanPlat.isBlank() || cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama, Plat Nomor, dan Email wajib diisi."))
        }
        val prefs = prefsRepo.prefsFlow.first()
        val activeNorm = SmartParkCrypto.normalizePlate(prefs.loggedInPlate)
        if (activeNorm.isNotBlank() && SmartParkCrypto.normalizePlate(cleanPlat) != activeNorm) {
            return Result.failure(
                SecurityException("Demi keamanan, pengajuan top-up hanya diperbolehkan untuk plat kendaraan aktif (${prefs.loggedInPlate}).")
            )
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

        val cleanAlamat = SmartParkCrypto.sanitizeSpreadsheetInput(alamat).ifBlank { "Terdaftar via SmartPark User" }
        val cleanNote = SmartParkCrypto.sanitizeSpreadsheetInput(catatanUser)
        val deployUrl = AppsScriptConfig.DEPLOYED_WEB_APP_URL.ifBlank { prefs.appsScriptWebAppUrl }

        if (deployUrl.isNotBlank()) {
            try {
                val rawRemote = apiService.submitUserTopUpRaw(
                    url = deployUrl,
                    body = UserTopUpRequest(
                        action = "ajukanTopUpParkir",
                        kategori = kategori.apiValue,
                        nominalTopup = nominalTopup,
                        nama = cleanNama,
                        plat = cleanPlat,
                        email = cleanEmail,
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
