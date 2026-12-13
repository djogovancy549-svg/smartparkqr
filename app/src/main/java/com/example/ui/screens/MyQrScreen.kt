package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.SmartParkUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.RoseTint
import com.example.ui.util.FormatUtils
import com.example.ui.util.QrCodeUtils

@Composable
fun MyQrScreen(
    uiState: SmartParkUiState,
    onSyncBalance: () -> Unit,
    onOpenTopUp: () -> Unit,
    onOpenReadQr: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val member = uiState.registeredMember
    val clipboard = LocalClipboardManager.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (member == null) {
                Text(
                    text = "Belum ada kartu QR untuk plat ${uiState.loggedInPlate.ifBlank { "-" }}",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onOpenTopUp) {
                    Text("Daftar & Isi Saldo Sekarang")
                }
                OutlinedButton(onClick = onOpenReadQr) {
                    Text("Baca / Impor QR Admin")
                }
            } else {
                val qrBitmap = remember(member.qrToken) {
                    QrCodeUtils.generateQrBitmap(member.qrToken, sizePx = 720)
                }

                // Status Banner: Active vs Expired >30 Days
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (uiState.isExpiredOver30Days) RoseTint else EmeraldTint,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isExpiredOver30Days) CoralError.copy(alpha = 0.4f) else EmeraldSuccess.copy(alpha = 0.4f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.isExpiredOver30Days) {
                                Icons.Filled.WarningAmber
                            } else {
                                Icons.Filled.CheckCircle
                            },
                            contentDescription = null,
                            tint = if (uiState.isExpiredOver30Days) CoralError else EmeraldSuccess,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isExpiredOver30Days) {
                                    "Saldo Nonaktif (> 30 Hari) • Perlu Aktivasi Ulang"
                                } else {
                                    "QR Aktif • Sisa Masa Aktif ${uiState.daysRemaining} Hari"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.isExpiredOver30Days) CoralError else Color(0xFF065F46),
                            )
                            Text(
                                text = if (uiState.isExpiredOver30Days) {
                                    "Bawa ID ${member.id} ke Kantor Pusat untuk mengaktifkan kembali saldo Anda."
                                } else {
                                    "Tunjukkan QR ini ke Petugas Gerbang Parkir untuk dipindai."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF1E293B),
                            )
                        }
                    }
                }

                // Main Scannable QR Boarding-Pass Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_qr_pass_card"),
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Dark Top Strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MidnightSlate, Color(0xFF1E3A8A))
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = BrightCyan,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = member.section.sheetName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                            color = BrightCyan,
                                        )
                                    }
                                    Text(
                                        text = member.nama,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = member.platNomor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "QR Code Parkir ${member.id}",
                                modifier = Modifier.size(236.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = "QR Code",
                                tint = MidnightSlate,
                                modifier = Modifier.size(140.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = member.id,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 13.sp,
                            ),
                            color = MidnightSlate,
                        )
                        Text(
                            text = "Scan oleh Petugas Gerbang • Token HMAC-SHA256",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = Color(0xFFE2E8F0))

                        // Balance & Tariff Info
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Saldo Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B),
                                )
                                Text(
                                    text = FormatUtils.formatRupiah(member.saldoAktif),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (uiState.isExpiredOver30Days) AmberWarning else EmeraldSuccess,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = member.kategori.displayTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MidnightSlate,
                                )
                                Text(
                                    text = "${member.estimasiTap()}× tap (${FormatUtils.formatRupiah(member.kategori.tariff)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF64748B),
                                )
                            }
                        }
                    }
                }

                // Bottom Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(member.id)) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_copy_user_id"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin ID")
                    }
                    Button(
                        onClick = onSyncBalance,
                        enabled = !uiState.isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_sync_qr_balance"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Perbarui Saldo")
                    }
                }

                OutlinedButton(
                    onClick = onOpenReadQr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_read_import_qr"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Baca / Impor QR dari Admin (PNG / Token)")
                }
            }
        }
    }
}
