package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.domain.model.TopUpPaymentMethod
import com.example.domain.model.TopUpRequestRecord
import com.example.domain.model.TopUpRequestStatus
import com.example.ui.SmartParkUiState
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoseTint
import com.example.ui.theme.RoyalIndigo
import com.example.ui.util.FormatUtils

private enum class UserHistoryFilter(val label: String) {
    ALL("Semua"),
    REQUESTS("Permohonan"),
    TOPUP("Top-Up"),
    DEDUCT("Potong Saldo"),
    ARCHIVE("Arsip Saya"),
}

@Composable
fun HistoryScreen(
    uiState: SmartParkUiState,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(UserHistoryFilter.ALL) }

    val filteredLogs = remember(uiState.userBalanceHistory, filter) {
        when (filter) {
            UserHistoryFilter.ALL -> uiState.userBalanceHistory
            UserHistoryFilter.REQUESTS -> emptyList()
            UserHistoryFilter.TOPUP -> uiState.userBalanceHistory.filter { it.isSuccess && it.tariffDeducted == 0 }
            UserHistoryFilter.DEDUCT -> uiState.userBalanceHistory.filter { it.isSuccess && it.tariffDeducted > 0 }
            UserHistoryFilter.ARCHIVE -> uiState.userBalanceHistory.filter { !it.isSuccess }
        }
    }

    val showRequests = filter == UserHistoryFilter.ALL || filter == UserHistoryFilter.REQUESTS
    val hasRequests = showRequests && uiState.userTopUpRequests.isNotEmpty()
    val hasArchiveCards = (filter == UserHistoryFilter.ARCHIVE || filter == UserHistoryFilter.ALL) &&
        uiState.userArchivedRecords.isNotEmpty()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val plateLabel = uiState.loggedInPlate.ifBlank { uiState.registeredMember?.platNomor ?: "-" }
                Text(
                    text = "Riwayat Saldo & Verifikasi Top-Up",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Data transaksi khusus plat $plateLabel (${uiState.registeredMember?.nama ?: "Pemilik Kendaraan"}) • ${uiState.activeSection.sheetName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 30-Day Active / Expired Status Card
            item {
                UserValidityStatusCard(
                    isExpiredOver30Days = uiState.isExpiredOver30Days,
                    daysRemaining = uiState.daysRemaining,
                    idleDays = uiState.idleDays,
                    memberId = uiState.registeredMember?.id ?: "-",
                )
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UserHistoryFilter.entries.forEach { item ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("filter_${item.name.lowercase()}"),
                        )
                    }
                }
            }

            if (hasRequests) {
                items(
                    items = uiState.userTopUpRequests,
                    key = { "hist_req_${it.requestId}" },
                ) { req ->
                    TopUpRequestHistoryCard(request = req)
                }
            }

            // Dedicated User Archive Cards when viewing Archive or All
            if (hasArchiveCards) {
                items(
                    items = uiState.userArchivedRecords,
                    key = { "user_arch_${it.id}" },
                ) { arch ->
                    UserArchiveCard(archived = arch)
                }
            }

            if (filteredLogs.isEmpty() && !hasRequests && !hasArchiveCards) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp),
                            )
                            Text(
                                text = "Belum ada riwayat pada kategori ini",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Riwayat permohonan top-up, verifikasi Admin, dan pemotongan saldo gate akan tampil di sini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredLogs,
                    key = { it.logId },
                ) { log ->
                    UserBalanceLogCard(log = log)
                }
            }
        }
    }
}

@Composable
private fun TopUpRequestHistoryCard(request: TopUpRequestRecord) {
    val accent = when (request.status) {
        TopUpRequestStatus.MENUNGGU_VERIFIKASI -> Color(0xFFB45309)
        TopUpRequestStatus.DISETUJUI -> EmeraldSuccess
        TopUpRequestStatus.DITOLAK -> CoralError
    }
    val tint = when (request.status) {
        TopUpRequestStatus.MENUNGGU_VERIFIKASI -> AmberTint.copy(alpha = 0.45f)
        TopUpRequestStatus.DISETUJUI -> EmeraldTint.copy(alpha = 0.45f)
        TopUpRequestStatus.DITOLAK -> RoseTint.copy(alpha = 0.45f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_req_card_${request.requestId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = tint),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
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
                    .background(Color.White.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (request.status) {
                        TopUpRequestStatus.MENUNGGU_VERIFIKASI -> Icons.Filled.HourglassTop
                        TopUpRequestStatus.DISETUJUI -> Icons.Filled.CheckCircle
                        TopUpRequestStatus.DITOLAK -> Icons.Filled.WarningAmber
                    },
                    contentDescription = null,
                    tint = accent,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = request.status.displayLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
                Text(
                    text = "${request.requestId} • ${request.paymentMethod.displayTitle}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = Color(0xFF0F172A),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (request.paymentMethod == TopUpPaymentMethod.TRANSFER_BANK) {
                            Icons.Filled.AccountBalance
                        } else {
                            Icons.Filled.Storefront
                        },
                        contentDescription = null,
                        tint = RoyalIndigo,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = request.bankTujuan.ifBlank { "Counter Kantor Pusat" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1E293B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (request.catatanAdmin.isNotBlank()) {
                    Text(
                        text = "Catatan Admin: ${request.catatanAdmin}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Text(
                    text = FormatUtils.formatDateTime(request.createdAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = FormatUtils.formatRupiah(request.nominalTopup),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = JetBrainsMono,
                ),
                color = accent,
            )
        }
    }
}

@Composable
private fun UserArchiveCard(archived: ParkingMember) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_archive_card_${archived.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RoseTint.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                        text = "Arsip Akun Anda (Lewat 30 Hari)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CoralError,
                    )
                    Text(
                        text = "${archived.id} • Asal ${archived.section.sheetName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = Color(0xFF1E293B),
                    )
                }
            }
            Text(
                text = "Saldo Mengendap: ${FormatUtils.formatRupiah(archived.saldoAktif)} (${archived.platNomor})",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF0F172A),
            )
            Surface(
                color = Color.White.copy(alpha = 0.8f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = CoralError,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Saldo tidak digunakan >= 30 hari. Harap ke Kantor Pusat membawa ID Transaksi di atas untuk aktivasi ulang.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1E293B),
                    )
                }
            }
        }
    }
}

@Composable
private fun UserBalanceLogCard(log: GateTapLog) {
    val isTopUp = log.isSuccess && log.tariffDeducted == 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (log.isSuccess) EmeraldTint else RoseTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when {
                        !log.isSuccess -> Icons.Filled.Inventory2
                        isTopUp -> Icons.Filled.AddCard
                        else -> Icons.Filled.CheckCircle
                    },
                    contentDescription = null,
                    tint = if (log.isSuccess) EmeraldSuccess else CoralError,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = log.section.sheetName,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        )
                    }
                    Text(
                        text = log.transactionId,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = log.statusMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (log.isSuccess) {
                    Text(
                        text = "Saldo: ${FormatUtils.formatRupiah(log.balanceBefore)} → ${FormatUtils.formatRupiah(log.balanceAfter)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = FormatUtils.formatDateTime(log.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = when {
                    !log.isSuccess -> "ARSIP"
                    isTopUp -> "+${FormatUtils.formatRupiah(log.balanceAfter - log.balanceBefore)}"
                    else -> "-${FormatUtils.formatRupiah(log.tariffDeducted)}"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = JetBrainsMono,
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
