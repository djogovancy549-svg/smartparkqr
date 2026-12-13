package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserSessionPrefs
import com.example.data.repository.SmartParkRepository
import com.example.domain.model.GateTapLog
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.domain.model.PassStatus
import com.example.domain.model.SectionSummary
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
    val registeredMember: ParkingMember? = null,
    val activeSection: ParkingSection = ParkingSection.SECTION_1,
    val isExpiredOver30Days: Boolean = false,
    val daysRemaining: Int = 30,
    val idleDays: Int = 0,
    val userBalanceHistory: List<GateTapLog> = emptyList(),
    val userArchivedRecords: List<ParkingMember> = emptyList(),
    val sectionSummaries: List<SectionSummary> = emptyList(),
    val isSyncing: Boolean = false,
    val snackbarMessage: String? = null,
    val prefs: UserSessionPrefs = UserSessionPrefs(),
)

private data class TransientUiState(
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val snackbarMessage: String? = null,
)

class SmartParkViewModel(
    private val repository: SmartParkRepository,
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientUiState())

    val uiState: StateFlow<SmartParkUiState> = combine(
        repository.prefsFlow,
        repository.allMembersFlow,
        repository.sectionSummariesFlow,
        repository.tapLogsFlow,
        transientState,
    ) { prefs, allMembers, summaries, allLogs, transient ->
        val registered = allMembers.firstOrNull {
            it.id.equals(prefs.registeredMemberId, ignoreCase = true)
        } ?: allMembers.firstOrNull { it.status == PassStatus.AKTIF }
            ?: allMembers.firstOrNull()

        val resolvedSection = registered?.section ?: ParkingSection.SECTION_1
        val now = System.currentTimeMillis()
        val idle = registered?.idleDays(now) ?: 0
        val remaining = registered?.sisaHariAktif(now) ?: 0
        val expiredOver30 = registered != null &&
            (registered.status == PassStatus.NONAKTIF_ARSIP || idle >= ParkingSection.INACTIVE_DAYS_LIMIT)

        // Strictly scope history and archive ONLY to this registered user (matching ID or normalized plate)
        val normalizedPlate = registered?.platNomor?.replace(" ", "")?.uppercase() ?: ""
        val userHistory = if (registered == null) {
            emptyList()
        } else {
            allLogs.filter { log ->
                log.transactionId.equals(registered.id, ignoreCase = true) ||
                    (normalizedPlate.isNotBlank() &&
                        log.platNomor.replace(" ", "").uppercase() == normalizedPlate)
            }
        }

        val userArchive = if (registered == null) {
            emptyList()
        } else {
            allMembers.filter { member ->
                member.status == PassStatus.NONAKTIF_ARSIP && (
                    member.id.equals(registered.id, ignoreCase = true) ||
                        (normalizedPlate.isNotBlank() &&
                            member.platNomor.replace(" ", "").uppercase() == normalizedPlate)
                    )
            }
        }

        SmartParkUiState(
            isLoading = transient.isLoading && allMembers.isEmpty(),
            registeredMember = registered,
            activeSection = resolvedSection,
            isExpiredOver30Days = expiredOver30,
            daysRemaining = remaining,
            idleDays = idle,
            userBalanceHistory = userHistory,
            userArchivedRecords = userArchive,
            sectionSummaries = summaries,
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

    fun bindTransactionId(idOrToken: String) {
        viewModelScope.launch {
            val res = repository.bindRegisteredMember(idOrToken)
            transientState.update { state ->
                state.copy(
                    snackbarMessage = res.fold(
                        onSuccess = { member ->
                            "Terhubung otomatis ke ${member.section.sheetName} (${member.id})"
                        },
                        onFailure = { err -> err.message ?: "ID Transaksi tidak ditemukan." },
                    ),
                )
            }
        }
    }

    fun switchToSection(section: ParkingSection) {
        viewModelScope.launch {
            val member = repository.switchRegisteredUserToSection(section)
            transientState.update {
                it.copy(
                    snackbarMessage = if (member != null) {
                        "Berada di ${section.sheetName} (${member.id})"
                    } else {
                        "Belum ada kartu terdaftar di ${section.sheetName}."
                    },
                )
            }
        }
    }

    fun topUpOrRegisterMember(
        nama: String,
        plat: String,
        email: String,
        alamat: String,
        kategori: VehicleCategory,
        nominal: Int,
        preferredSection: ParkingSection? = null,
    ) {
        viewModelScope.launch {
            val result = repository.buatTransaksiTopUp(
                nama = nama,
                platNomor = plat,
                email = email,
                alamat = alamat,
                kategori = kategori,
                nominalTopup = nominal,
                preferredSection = preferredSection,
            )
            result.onSuccess { newMember ->
                transientState.update {
                    it.copy(
                        snackbarMessage = "Top-Up berhasil! Terdaftar di ${newMember.section.sheetName} (${newMember.id})",
                    )
                }
            }.onFailure { err ->
                transientState.update {
                    it.copy(snackbarMessage = err.message ?: "Gagal memproses top-up.")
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
                it.copy(snackbarMessage = "Profil pengguna berhasil disimpan.")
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
