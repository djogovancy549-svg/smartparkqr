package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.SmartParkCrypto
import com.example.data.local.UserSessionPrefs
import com.example.data.repository.SmartParkRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SmartParkUiState(
    val isLoading: Boolean = true,
    val loggedInPlate: String = "",
    val isLoggingInByPlate: Boolean = false,
    val plateLoginError: String? = null,
    val registeredMember: ParkingMember? = null,
    val platePasses: List<ParkingMember> = emptyList(),
    val activeSection: ParkingSection = ParkingSection.SECTION_1,
    val isExpiredOver30Days: Boolean = false,
    val daysRemaining: Int = 30,
    val idleDays: Int = 0,
    val userBalanceHistory: List<GateTapLog> = emptyList(),
    val userArchivedRecords: List<ParkingMember> = emptyList(),
    val userTopUpRequests: List<TopUpRequestRecord> = emptyList(),
    val pendingTopUpCount: Int = 0,
    val sectionSummaries: List<SectionSummary> = emptyList(),
    val serverSyncState: ServerSyncState = ServerSyncState.UNKNOWN,
    val isSyncing: Boolean = false,
    val snackbarMessage: String? = null,
    val prefs: UserSessionPrefs = UserSessionPrefs(),
)

private data class TransientUiState(
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val isLoggingInByPlate: Boolean = false,
    val plateLoginError: String? = null,
    val snackbarMessage: String? = null,
)

private data class CoreLocalData(
    val prefs: UserSessionPrefs,
    val allMembers: List<ParkingMember>,
    val allLogs: List<GateTapLog>,
)

private data class RequestAndSyncState(
    val allRequests: List<TopUpRequestRecord>,
    val syncState: ServerSyncState,
    val transient: TransientUiState,
)

class SmartParkViewModel(
    private val repository: SmartParkRepository,
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientUiState())

    val uiState: StateFlow<SmartParkUiState> = combine(
        combine(
            repository.prefsFlow,
            repository.allMembersFlow,
            repository.tapLogsFlow,
        ) { prefs, allMembers, allLogs ->
            CoreLocalData(prefs = prefs, allMembers = allMembers, allLogs = allLogs)
        },
        combine(
            repository.topUpRequestsFlow,
            repository.serverSyncStateFlow,
            transientState,
        ) { allRequests, syncState, transient ->
            RequestAndSyncState(allRequests = allRequests, syncState = syncState, transient = transient)
        },
    ) { core, reqSync ->
        val prefs = core.prefs
        val allMembers = core.allMembers
        val allLogs = core.allLogs
        val allRequests = reqSync.allRequests
        val syncState = reqSync.syncState
        val transient = reqSync.transient

        val normalizedPlate = SmartParkCrypto.normalizePlate(prefs.loggedInPlate)

        val platePasses = if (normalizedPlate.isBlank()) {
            emptyList()
        } else {
            allMembers.filter { member ->
                SmartParkCrypto.normalizePlate(member.platNomor) == normalizedPlate
            }
        }

        val registered = if (normalizedPlate.isBlank()) {
            null
        } else {
            platePasses.firstOrNull { it.status == PassStatus.AKTIF }
                ?: platePasses.firstOrNull { it.id.equals(prefs.registeredMemberId, ignoreCase = true) }
                ?: platePasses.firstOrNull { it.status == PassStatus.NONAKTIF_ARSIP }
                ?: platePasses.firstOrNull()
        }

        val resolvedSection = registered?.section ?: ParkingSection.SECTION_1
        val now = System.currentTimeMillis()
        val idle = registered?.idleDays(now) ?: 0
        val remaining = registered?.sisaHariAktif(now) ?: 0
        val expiredOver30 = registered != null &&
            (registered.status == PassStatus.NONAKTIF_ARSIP || idle >= ParkingSection.INACTIVE_DAYS_LIMIT)

        val plateTrxIds = platePasses.map { it.id.uppercase() }.toSet()
        val userRequests = if (normalizedPlate.isBlank()) {
            emptyList()
        } else {
            allRequests.filter { req ->
                SmartParkCrypto.normalizePlate(req.platNomor) == normalizedPlate
            }
        }
        val plateReqIds = userRequests.map { it.requestId.uppercase() }.toSet()

        val userHistory = if (normalizedPlate.isBlank()) {
            emptyList()
        } else {
            allLogs.filter { log ->
                SmartParkCrypto.normalizePlate(log.platNomor) == normalizedPlate ||
                    log.transactionId.uppercase() in plateTrxIds ||
                    log.transactionId.uppercase() in plateReqIds
            }
        }

        val userArchive = if (normalizedPlate.isBlank()) {
            emptyList()
        } else {
            platePasses.filter { member -> member.status == PassStatus.NONAKTIF_ARSIP }
        }

        SmartParkUiState(
            isLoading = transient.isLoading && allMembers.isEmpty(),
            loggedInPlate = prefs.loggedInPlate,
            isLoggingInByPlate = transient.isLoggingInByPlate,
            plateLoginError = transient.plateLoginError,
            registeredMember = registered,
            platePasses = platePasses,
            activeSection = resolvedSection,
            isExpiredOver30Days = expiredOver30,
            daysRemaining = remaining,
            idleDays = idle,
            userBalanceHistory = userHistory,
            userArchivedRecords = userArchive,
            userTopUpRequests = userRequests,
            pendingTopUpCount = userRequests.count { it.status == TopUpRequestStatus.MENUNGGU_VERIFIKASI },
            sectionSummaries = emptyList(),
            serverSyncState = syncState,
            isSyncing = transient.isSyncing,
            snackbarMessage = transient.snackbarMessage,
            prefs = prefs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SmartParkUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            transientState.update { it.copy(isLoading = false) }
        }
    }

    fun loginWithVehiclePlate(
        plateInput: String,
        securityPin: String,
        ownerVerification: String,
        onLoggedIn: () -> Unit,
    ) {
        viewModelScope.launch {
            transientState.update { it.copy(isLoggingInByPlate = true, plateLoginError = null) }
            val result = repository.loginWithVehiclePlate(
                rawPlate = plateInput,
                securityPin = securityPin,
                ownerVerification = ownerVerification,
            )
            result.onSuccess { foundMember ->
                val formattedPlate = SmartParkCrypto.formatPlateDisplay(plateInput)
                transientState.update {
                    it.copy(
                        isLoggingInByPlate = false,
                        plateLoginError = null,
                        snackbarMessage = if (foundMember != null) {
                            "Terverifikasi: Plat $formattedPlate dimuat (${foundMember.section.sheetName})"
                        } else {
                            "Terverifikasi: Masuk sebagai $formattedPlate • Siap daftar & isi saldo."
                        },
                    )
                }
                onLoggedIn()
            }.onFailure { err ->
                transientState.update {
                    it.copy(
                        isLoggingInByPlate = false,
                        plateLoginError = err.message ?: "Verifikasi gagal. Periksa plat nomor dan PIN keamanan Anda.",
                    )
                }
            }
        }
    }

    fun clearPlateLoginError() {
        transientState.update { it.copy(plateLoginError = null) }
    }

    fun switchVehiclePlate() {
        viewModelScope.launch {
            repository.logoutVehiclePlate()
        }
    }

    fun bindTransactionId(idOrToken: String) {
        viewModelScope.launch {
            val res = repository.bindRegisteredMember(idOrToken)
            transientState.update { state ->
                state.copy(
                    snackbarMessage = res.fold(
                        onSuccess = { member ->
                            "Terhubung otomatis ke ${member.section.sheetName} (${member.platNomor})"
                        },
                        onFailure = { err -> err.message ?: "ID Transaksi tidak ditemukan." },
                    ),
                )
            }
        }
    }

    fun submitTopUpRequest(
        nama: String,
        plat: String,
        email: String,
        alamat: String,
        kategori: VehicleCategory,
        nominal: Int,
        metodePembayaran: TopUpPaymentMethod,
        bankTujuan: String,
        buktiPreviewUri: String,
        buktiBase64: String,
        catatanUser: String,
    ) {
        viewModelScope.launch {
            val result = repository.ajukanPermohonanTopUp(
                nama = nama,
                platNomor = plat,
                email = email,
                alamat = alamat,
                kategori = kategori,
                nominalTopup = nominal,
                metodePembayaran = metodePembayaran,
                bankTujuan = bankTujuan,
                buktiPreviewUri = buktiPreviewUri,
                buktiBase64 = buktiBase64,
                catatanUser = catatanUser,
            )
            result.onSuccess { req ->
                val syncNote = if (repository.serverSyncStateFlow.value == ServerSyncState.SYNCED) {
                    "Permohonan ${req.requestId} terkirim ke Admin. Saldo akan bertambah setelah diverifikasi."
                } else {
                    "Permohonan ${req.requestId} dicatat (Menunggu Verifikasi Admin • aktifkan API Code.gs agar masuk Spreadsheet)."
                }
                transientState.update {
                    it.copy(snackbarMessage = syncNote)
                }
            }.onFailure { err ->
                transientState.update {
                    it.copy(snackbarMessage = err.message ?: "Gagal mengirim permohonan top-up.")
                }
            }
        }
    }

    fun updateUserProfile(
        name: String,
        phone: String,
        email: String,
        platNomor: String,
        kategori: VehicleCategory,
        photoUri: String,
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(
                name = name,
                phone = phone,
                email = email,
                platNomor = platNomor,
                kategori = kategori,
                photoUri = photoUri,
            )
            transientState.update {
                it.copy(snackbarMessage = "Profil & plat kendaraan berhasil disimpan.")
            }
        }
    }

    fun syncUserBalance() {
        viewModelScope.launch {
            transientState.update { it.copy(isSyncing = true) }
            val result = repository.syncUserBalanceFromServer()
            transientState.update { state ->
                state.copy(
                    isSyncing = false,
                    snackbarMessage = result.fold(
                        onSuccess = { msg -> msg },
                        onFailure = { err -> err.message ?: "Gagal menyinkronkan saldo." },
                    ),
                )
            }
        }
    }

    fun consumeSnackbar() {
        transientState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(private val repository: SmartParkRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SmartParkViewModel(repository) as T
        }
    }
}
