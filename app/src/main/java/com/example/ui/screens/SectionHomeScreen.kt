package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.GateTapLog
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.ui.SmartParkUiState
import com.example.ui.components.DigitalPassCard
import com.example.ui.components.GrabFlexboxMenu
import com.example.ui.components.GrabMenuAction
import com.example.ui.components.QrDetailDialog
import com.example.ui.components.UnsplashBannerCarousel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseTint
import com.example.ui.util.FormatUtils

@Composable
fun SectionHomeScreen(
    uiState: SmartParkUiState,
    onShowFullQrScreen: () -> Unit,
    onOpenTopUp: () -> Unit,
    onOpenHistory: () -> Unit,
    onSyncServer: () -> Unit,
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

            // User's Auto-Detected Registered Section Header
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
                                text = "Terdaftar Otomatis di ${uiState.activeSection.sheetName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = uiState.activeSection.zoneLabel,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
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
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = "Belum ada kartu QR terhubung",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Button(onClick = onOpenTopUp) {
                            Text("Daftar & Top-Up Sekarang")
                        }
                    }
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
