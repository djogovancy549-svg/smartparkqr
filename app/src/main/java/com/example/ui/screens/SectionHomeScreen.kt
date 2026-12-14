package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.MidnightSlate
import com.example.domain.model.GateTapLog
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.domain.model.ServerSyncState
import com.example.domain.model.TopUpPaymentMethod
import com.example.domain.model.TopUpRequestRecord
import com.example.domain.model.TopUpRequestStatus
import com.example.ui.SmartParkUiState
import com.example.ui.components.DigitalPassCard
import com.example.ui.components.GrabFlexboxMenu
import com.example.ui.components.GrabMenuAction
import com.example.ui.components.QrDetailDialog
import com.example.ui.components.UnsplashBannerCarousel
import com.example.ui.theme.AmberTint
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseTint
import com.example.ui.theme.RoyalIndigo
import com.example.ui.util.FormatUtils

@Composable
fun SectionHomeScreen(
    uiState: SmartParkUiState,
    onShowFullQrScreen: () -> Unit,
    onOpenTopUp: () -> Unit,
    onOpenReadQr: () -> Unit,
    onOpenHistory: () -> Unit,
    onSyncServer: () -> Unit,
    onSwitchPlate: () -> Unit,
    onGrabMenuAction: (GrabMenuAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var inspectingQrMember by remember { mutableStateOf<ParkingMember?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 5-Image Unsplash Slide Banner
            item {
                UnsplashBannerCarousel()
            }

            // Compact Mini-Welcome Showcase Panel (5 attached images + Back to Welcome button)
            item {
                DashboardMiniWelcomePanel(
                    activePlate = uiState.loggedInPlate,
                    onBackToWelcome = onSwitchPlate,
                )
            }

            // Grab-Style Flexbox Menu
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Menu Layanan SmartPark",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    GrabFlexboxMenu(
                        onMenuClick = onGrabMenuAction,
                        maxItemsInEachRow = 4,
                        compactDrawerMode = false,
                    )
                }
            }

            // User's Auto-Detected Registered Section & Vehicle Plate Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonPinCircle,
                                contentDescription = "Section Terdaftar Otomatis",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (uiState.registeredMember != null) {
                                    "Plat ${uiState.loggedInPlate} • ${uiState.activeSection.sheetName}"
                                } else {
                                    "Plat Aktif: ${uiState.loggedInPlate.ifBlank { "-" }}"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = if (uiState.registeredMember != null) {
                                uiState.activeSection.zoneLabel
                            } else {
                                "Belum Ada Kartu Terdaftar"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onSwitchPlate,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_home_switch_plate"),
                        ) {
                            Text("Ganti Plat")
                        }

                        FilledTonalIconButton(
                            onClick = onSyncServer,
                            enabled = !uiState.isSyncing,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_sync_server"),
                        ) {
                            if (uiState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CloudSync,
                                    contentDescription = "Perbarui Saldo",
                                )
                            }
                        }
                    }
                }
            }

            // Honest Admin Server Sync Indicator
            if (uiState.serverSyncState == ServerSyncState.PORTAL_ONLY_NO_API ||
                uiState.serverSyncState == ServerSyncState.OFFLINE_OR_ERROR
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_sync_warning_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = AmberTint.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = "Status Sinkronisasi Admin",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (uiState.serverSyncState == ServerSyncState.PORTAL_ONLY_NO_API) {
                                    "Mode Lokal: Data belum masuk ke Google Sheet Admin karena Web App Apps Script baru melayani halaman portal HTML (belum ada handler doGet/doPost)."
                                } else {
                                    "Offline: Menampilkan cache perangkat. Ketuk ikon awan di atas untuk menyinkronkan ulang ke Admin."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF78350F),
                            )
                        }
                    }
                }
            }

            // User's Own Digital QR Pass Card
            uiState.registeredMember?.let { member ->
                item {
                    DigitalPassCard(
                        member = member,
                        isExpiredOver30Days = uiState.isExpiredOver30Days,
                        daysRemaining = uiState.daysRemaining,
                        onShowFullQr = onShowFullQrScreen,
                        onTopUpClick = onOpenTopUp,
                    )
                }
            } ?: item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = "Belum ada transaksi untuk plat ${uiState.loggedInPlate}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Daftar & isi saldo untuk kendaraan ini atau impor voucher QR Admin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenTopUp,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text("Daftar & Top-Up untuk ${uiState.loggedInPlate}")
                        }
                        TextButton(
                            onClick = onOpenReadQr,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Baca / Impor QR dari Admin")
                        }
                    }
                }
            }

            // Pending / Recent Top-Up Payment Verification Requests
            val highlightedRequests = uiState.userTopUpRequests.filter {
                it.status == TopUpRequestStatus.MENUNGGU_VERIFIKASI ||
                    it.status == TopUpRequestStatus.DITOLAK
            }.take(3)
            if (highlightedRequests.isNotEmpty()) {
                item {
                    Text(
                        text = "Permohonan Isi Saldo (Verifikasi Admin)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(
                    items = highlightedRequests,
                    key = { "home_req_${it.requestId}" },
                ) { req ->
                    HomeTopUpVerificationCard(
                        request = req,
                        isSyncing = uiState.isSyncing,
                        onCheckStatus = onSyncServer,
                    )
                }
            }

            // Active Status / 30-Day Validity Countdown Card (Only for This User)
            item {
                UserValidityStatusCard(
                    isExpiredOver30Days = uiState.isExpiredOver30Days,
                    daysRemaining = uiState.daysRemaining,
                    idleDays = uiState.idleDays,
                    memberId = uiState.registeredMember?.id ?: "-",
                )
            }

            // User's Own Archived Pass Alert (Only if this user has an archived pass)
            if (uiState.userArchivedRecords.isNotEmpty()) {
                item {
                    val arch = uiState.userArchivedRecords.first()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = RoseTint.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CoralError.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Inventory2,
                                    contentDescription = "Arsip Akun Anda",
                                    tint = CoralError,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Arsip Saldo Anda (> 30 Hari)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CoralError,
                                )
                                Text(
                                    text = "ID ${arch.id} (${arch.section.sheetName}) • Saldo Mengendap ${FormatUtils.formatRupiah(arch.saldoAktif)}. Bawa ID ini ke Kantor Pusat untuk aktivasi ulang.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF1E293B),
                                )
                            }
                        }
                    }
                }
            }

            // Recent User Balance History (Strictly This User Only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Riwayat Saldo Terbaru Anda",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = onOpenHistory) {
                        Text("Lihat Semua")
                    }
                }
            }

            if (uiState.userBalanceHistory.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada riwayat transaksi saldo untuk akun Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = uiState.userBalanceHistory.take(4),
                    key = { it.logId },
                ) { log ->
                    UserCompactHistoryRow(log = log)
                }
            }
        }
    }

    inspectingQrMember?.let { member ->
        QrDetailDialog(
            member = member,
            isExpiredOver30Days = uiState.isExpiredOver30Days,
            onDismiss = { inspectingQrMember = null },
        )
    }
}

@Composable
fun UserValidityStatusCard(
    isExpiredOver30Days: Boolean,
    daysRemaining: Int,
    idleDays: Int,
    memberId: String,
    modifier: Modifier = Modifier,
) {
    val progress = (daysRemaining.toFloat() / ParkingSection.INACTIVE_DAYS_LIMIT.toFloat()).coerceIn(0f, 1f)
    val accent = when {
        isExpiredOver30Days -> CoralError
        daysRemaining <= 5 -> AmberWarning
        else -> EmeraldSuccess
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isExpiredOver30Days) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isExpiredOver30Days) {
                            "Lewat 30 Hari • Perlu Aktivasi Ulang"
                        } else {
                            "Status Saldo Aktif ($daysRemaining / 30 Hari)"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                    Text(
                        text = if (isExpiredOver30Days) {
                            "Tidak ada pemakaian selama $idleDays hari. Tunjukkan ID $memberId ke Kantor Pusat untuk aktivasi ulang."
                        } else {
                            "Terakhir digunakan $idleDays hari lalu. Gunakan minimal 1× sebelum 30 hari agar tidak masuk arsip."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { if (isExpiredOver30Days) 0f else progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
private fun UserCompactHistoryRow(log: GateTapLog) {
    val isTopUp = log.tariffDeducted == 0 && log.isSuccess
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (log.isSuccess) EmeraldTint else RoseTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (log.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = if (log.isSuccess) EmeraldSuccess else CoralError,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.statusMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = FormatUtils.formatDateTime(log.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = when {
                    !log.isSuccess -> "ARSIP"
                    isTopUp -> "+${FormatUtils.formatRupiah(log.balanceAfter - log.balanceBefore)}"
                    else -> "-${FormatUtils.formatRupiah(log.tariffDeducted)}"
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = when {
                    !log.isSuccess -> CoralError
                    isTopUp -> EmeraldSuccess
                    else -> CoralError
                },
            )
        }
    }
}

@Composable
private fun HomeTopUpVerificationCard(
    request: TopUpRequestRecord,
    isSyncing: Boolean,
    onCheckStatus: () -> Unit,
) {
    val isPending = request.status == TopUpRequestStatus.MENUNGGU_VERIFIKASI
    val isRejected = request.status == TopUpRequestStatus.DITOLAK
    val accent = when {
        isRejected -> CoralError
        isPending -> Color(0xFFB45309)
        else -> EmeraldSuccess
    }
    val bgTint = when {
        isRejected -> RoseTint.copy(alpha = 0.6f)
        isPending -> AmberTint.copy(alpha = 0.65f)
        else -> EmeraldTint.copy(alpha = 0.6f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_topup_request_${request.requestId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bgTint),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isRejected) Icons.Filled.WarningAmber else Icons.Filled.HourglassTop,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = request.status.displayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                }
                Text(
                    text = FormatUtils.formatRupiah(request.nominalTopup),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = accent,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (request.buktiTransferUri.isNotBlank() &&
                    !request.buktiTransferUri.startsWith("data:")
                ) {
                    AsyncImage(
                        model = request.buktiTransferUri,
                        contentDescription = "Bukti Transfer ${request.requestId}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.75f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (request.paymentMethod == TopUpPaymentMethod.TRANSFER_BANK) {
                                Icons.Filled.AccountBalance
                            } else {
                                Icons.Filled.Storefront
                            },
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${request.requestId} • ${request.paymentMethod.displayTitle}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = Color(0xFF0F172A),
                    )
                    Text(
                        text = if (request.paymentMethod == TopUpPaymentMethod.TRANSFER_BANK) {
                            "Tujuan: ${request.bankTujuan}"
                        } else {
                            "Bayar tunai di Counter Kantor Pusat lalu Admin verifikasi"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1E293B),
                    )
                    if (isRejected && request.catatanAdmin.isNotBlank()) {
                        Text(
                            text = "Alasan Admin: ${request.catatanAdmin}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralError,
                        )
                    }
                }
            }

            if (isPending) {
                OutlinedButton(
                    onClick = onCheckStatus,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Cek Status Verifikasi Admin")
                }
            }
        }
    }
}

private data class DashboardShowcaseImage(
    val assetUri: String,
    val label: String,
)

private val dashboardShowcaseImages = listOf(
    DashboardShowcaseImage(
        assetUri = "file:///android_asset/dashboard_showcase_1.jpg",
        label = "Analitik",
    ),
    DashboardShowcaseImage(
        assetUri = "file:///android_asset/dashboard_showcase_2.jpg",
        label = "SmartPark",
    ),
    DashboardShowcaseImage(
        assetUri = "file:///android_asset/dashboard_showcase_3.jpg",
        label = "Nusantara",
    ),
    DashboardShowcaseImage(
        assetUri = "file:///android_asset/dashboard_showcase_4.jpg",
        label = "Layanan",
    ),
    DashboardShowcaseImage(
        assetUri = "file:///android_asset/dashboard_showcase_5.jpg",
        label = "Petugas",
    ),
)

@Composable
private fun DashboardMiniWelcomePanel(
    activePlate: String,
    onBackToWelcome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewImage by remember { mutableStateOf<DashboardShowcaseImage?>(null) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_mini_welcome_panel"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightSlate),
        border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = "file:///android_asset/welcome_geometric_bg.jpg",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0F172A).copy(alpha = 0.82f),
                                Color(0xFF0F172A).copy(alpha = 0.94f),
                            ),
                        )
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Mini Welcome Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = BrightCyan.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "6*IND.CV",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                ),
                                color = BrightCyan,
                            )
                        }
                        Column {
                            Text(
                                text = "Laman Pembuka • SmartPark QR",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = if (activePlate.isNotBlank()) {
                                    "Sesi Terproteksi • Plat $activePlate"
                                } else {
                                    "CV Enam Bintan Indonesia"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                    }

                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Keamanan Aktif",
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Aman",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = Color(0xFF6EE7B7),
                            )
                        }
                    }
                }

                // All 5 Compact Images in One Single Row inside the Panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_showcase_five_images"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dashboardShowcaseImages.forEachIndexed { index, item ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(78.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { previewImage = item }
                                .testTag("dashboard_showcase_img_${index + 1}"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            color = Color(0xFF1E293B),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = item.assetUri,
                                    contentDescription = item.label,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(Color(0xFF0F172A).copy(alpha = 0.72f))
                                        .padding(horizontal = 3.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Button to Return to Welcome/Front Screen
                Button(
                    onClick = onBackToWelcome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_dashboard_back_to_welcome"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrightCyan,
                        contentColor = MidnightSlate,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Kembali ke Laman Pembuka",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }

    previewImage?.let { item ->
        Dialog(onDismissRequest = { previewImage = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MidnightSlate,
                border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = item.assetUri,
                        contentDescription = item.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Text(
                        text = "${item.label} • SmartPark QR 6*IND.CV",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Button(
                        onClick = { previewImage = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrightCyan,
                            contentColor = MidnightSlate,
                        ),
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

