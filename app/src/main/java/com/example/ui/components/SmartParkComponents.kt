package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.crypto.SmartParkCrypto
import com.example.data.remote.AppsScriptConfig
import com.example.domain.model.ParkingMember
import com.example.domain.model.ParkingSection
import com.example.domain.model.TopUpPaymentMethod
import com.example.domain.model.VehicleCategory
import com.example.ui.theme.AmberTint
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.IndigoTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.RoyalIndigo
import com.example.ui.util.FormatUtils
import com.example.ui.util.ImageProofUtils
import com.example.ui.util.QrCodeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun VehicleCategory.icon(): ImageVector = when (this) {
    VehicleCategory.MOTOR -> Icons.Filled.TwoWheeler
    VehicleCategory.MPV_WAGON -> Icons.Filled.DirectionsCar
    VehicleCategory.TRUCK_BUS -> Icons.Filled.LocalShipping
}

fun VehicleCategory.accentColor(): Color = when (this) {
    VehicleCategory.MOTOR -> ElectricCyan
    VehicleCategory.MPV_WAGON -> RoyalIndigo
    VehicleCategory.TRUCK_BUS -> CoralError
}

@Composable
fun DigitalPassCard(
    member: ParkingMember,
    isExpiredOver30Days: Boolean,
    daysRemaining: Int,
    onShowFullQr: () -> Unit,
    onTopUpClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val qrBitmap = remember(member.qrToken) {
        QrCodeUtils.generateQrBitmap(member.qrToken, sizePx = 380)
    }
    val estimasi = member.estimasiTap(member.kategori.tariff)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("digital_pass_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(MidnightSlate, DeepNavy, Color(0xFF172554)),
                    )
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Header: Registered Section badge + Active/30-day Expired badge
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
                            color = BrightCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "Terdaftar di Section",
                                    tint = BrightCyan,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = member.section.sheetName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = JetBrainsMono,
                                    ),
                                    color = BrightCyan,
                                )
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = member.platNomor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }

                    val statusColor = when {
                        isExpiredOver30Days -> CoralError
                        daysRemaining <= 5 -> AmberWarning
                        else -> EmeraldSuccess
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (isExpiredOver30Days) {
                                "LEWAT 30 HARI"
                            } else {
                                "AKTIF • ${daysRemaining}h"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                        )
                    }
                }

                // Middle: Balance + Scannable QR Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = member.nama,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Saldo Parkir Anda",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                        Text(
                            text = FormatUtils.formatRupiah(member.saldoAktif),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                            ),
                            color = if (isExpiredOver30Days) AmberWarning else Color(0xFF34D399),
                        )
                        Text(
                            text = "$estimasi× masuk ${member.kategori.displayTitle} (${FormatUtils.formatRupiah(member.kategori.tariff)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrightCyan,
                        )
                        Text(
                            text = member.id,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                            ),
                            color = Color.White.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        modifier = Modifier
                            .size(98.dp)
                            .testTag("mini_qr_button")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onShowFullQr),
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "QR Parkir ${member.id}",
                                    modifier = Modifier.size(86.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = "QR Parkir",
                                    tint = MidnightSlate,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }
                    }
                }

                // Bottom Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onShowFullQr,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_show_full_qr"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrightCyan,
                            contentColor = MidnightSlate,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tampilkan QR",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = onTopUpClick,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_card_topup"),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Isi Saldo",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TariffSelectorRow(
    selectedCategory: VehicleCategory,
    onSelectCategory: (VehicleCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VehicleCategory.entries.forEach { category ->
            val isSelected = category == selectedCategory
            val accent = category.accentColor()
            val containerColor = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
            val borderColor = if (isSelected) accent else MaterialTheme.colorScheme.outline

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("tariff_${category.name.lowercase()}")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectCategory(category) },
                color = containerColor,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = category.icon(),
                            contentDescription = category.displayTitle,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = category.displayTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = FormatUtils.formatRupiah(category.tariff),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMono,
                        ),
                        color = accent,
                    )
                }
            }
        }
    }
}

@Composable
fun QrDetailDialog(
    member: ParkingMember,
    isExpiredOver30Days: Boolean,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val qrBitmap = remember(member.qrToken) {
        QrCodeUtils.generateQrBitmap(member.qrToken, sizePx = 680)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = IndigoTint,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = "${member.section.sheetName} • ${member.kategori.apiValue.uppercase()}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalIndigo,
                    )
                }

                Text(
                    text = "Tunjukkan ke Petugas Gerbang",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${member.nama} • ${member.platNomor}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                    color = RoyalIndigo,
                )

                if (isExpiredOver30Days) {
                    Surface(
                        color = CoralError.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = CoralError,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Akun >30 hari nonaktif. Bawa ID ke Kantor Pusat.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralError,
                            )
                        }
                    }
                }

                if (qrBitmap != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR Token ${member.id}",
                            modifier = Modifier
                                .padding(14.dp)
                                .size(220.dp),
                        )
                    }
                }

                Text(
                    text = "ID: ${member.id}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Saldo Aktif: ${FormatUtils.formatRupiah(member.saldoAktif)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = EmeraldSuccess,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(member.id)) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("btn_copy_qr_id"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Salin ID")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

@Composable
fun BindTransactionIdDialog(
    currentId: String,
    onDismiss: () -> Unit,
    onConfirmId: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var idInput by remember { mutableStateOf(currentId) }
    var qrErrorMessage by remember { mutableStateOf<String?>(null) }
    var isDecodingQr by remember { mutableStateOf(false) }

    val parsedPreview = remember(idInput) {
        com.example.data.crypto.SmartParkCrypto.parseAdminQrPayload(idInput)
    }

    val qrPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isDecodingQr = true
        qrErrorMessage = null
        scope.launch {
            val decoded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                QrCodeUtils.decodeQrFromUri(context, uri)
            }
            isDecodingQr = false
            if (!decoded.isNullOrBlank()) {
                idInput = decoded.trim().uppercase()
                qrErrorMessage = null
            } else {
                qrErrorMessage = "Gambar tidak mengandung QR Code SmartPark yang terbaca."
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Baca QR / Hubungkan ID Parkir",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Pilih gambar QR voucher dari Admin (PNG/Galeri) atau tempel Token QR / ID Transaksi (PRK-S1-...) agar aplikasi membuka section akun Anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = {
                        qrPickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    enabled = !isDecodingQr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_pick_qr_image"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = "Baca Gambar QR dari Galeri",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDecodingQr) "Membaca QR..." else "Baca QR dari Galeri (PNG/Foto)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedTextField(
                    value = idInput,
                    onValueChange = {
                        idInput = it.uppercase()
                        qrErrorMessage = null
                    },
                    label = { Text("Token QR atau ID Transaksi") },
                    placeholder = { Text("PRK-S1-20261213-8079.A1B2...") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_bind_trx_id"),
                )

                if (qrErrorMessage != null) {
                    Text(
                        text = qrErrorMessage!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralError,
                    )
                } else if (parsedPreview != null) {
                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Terdeteksi: ${parsedPreview.section.sheetName} (${parsedPreview.section.zoneLabel})",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldSuccess,
                            )
                            Text(
                                text = if (parsedPreview.hasValidSignatureFormat) {
                                    "ID ${parsedPreview.transactionId} • Token HMAC-SHA256 Valid"
                                } else {
                                    "ID ${parsedPreview.transactionId}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirmId(idInput)
                            onDismiss()
                        },
                        enabled = idInput.isNotBlank() && !isDecodingQr,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_confirm_bind_id"),
                    ) {
                        Text("Hubungkan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpBottomSheet(
    prefillMember: ParkingMember?,
    prefillPlate: String = "",
    currentSection: ParkingSection,
    onDismiss: () -> Unit,
    onSubmitTopUpRequest: (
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
    ) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nama by remember { mutableStateOf(prefillMember?.nama ?: "") }
    var plat by remember { mutableStateOf((prefillMember?.platNomor ?: prefillPlate).uppercase()) }
    var email by remember { mutableStateOf(prefillMember?.email ?: "") }
    var alamat by remember { mutableStateOf(prefillMember?.alamat ?: "") }
    var kategori by remember { mutableStateOf(prefillMember?.kategori ?: VehicleCategory.MOTOR) }
    var nominal by remember { mutableIntStateOf(50_000) }
    var customNominalText by remember { mutableStateOf("50000") }

    var paymentMethod by remember { mutableStateOf(TopUpPaymentMethod.TRANSFER_BANK) }
    var selectedBank by remember { mutableStateOf(AppsScriptConfig.OFFICIAL_BANK_ACCOUNTS.first()) }
    var proofPreviewUri by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }
    var proofError by remember { mutableStateOf<String?>(null) }
    var isEncodingProof by remember { mutableStateOf(false) }
    var catatanUser by remember { mutableStateOf("") }
    var copiedAccountLabel by remember { mutableStateOf<String?>(null) }

    val proofPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isEncodingProof = true
        proofError = null
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                ImageProofUtils.encodeReceiptToBase64DataUrl(context, uri)
            }
            isEncodingProof = false
            if (!encoded.isNullOrBlank()) {
                proofPreviewUri = uri.toString()
                proofBase64 = encoded
                proofError = null
            } else {
                proofError = "Gagal memproses foto bukti transfer. Pilih foto lain (JPG/PNG)."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Ajukan Isi Saldo (Verifikasi Admin)",
                style = MaterialTheme.typography.headlineSmall,
            )

            Surface(
                color = AmberTint.copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Saldo TIDAK langsung bertambah sebelum Anda membayar di Counter atau mengunggah Bukti Transfer & diverifikasi oleh Admin (${currentSection.sheetName}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF78350F),
                    )
                }
            }

            TariffSelectorRow(
                selectedCategory = kategori,
                onSelectCategory = { kategori = it },
            )

            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama Sesuai KTP") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topup_nama_input"),
            )

            OutlinedTextField(
                value = plat,
                onValueChange = { plat = it.uppercase() },
                label = { Text("Plat Nomor Kendaraan") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topup_plat_input"),
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Aktif") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topup_email_input"),
            )

            OutlinedTextField(
                value = alamat,
                onValueChange = { alamat = it },
                label = { Text("Alamat Lengkap") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topup_alamat_input"),
            )

            OutlinedTextField(
                value = customNominalText,
                onValueChange = { text ->
                    val digits = text.filter { it.isDigit() }
                    customNominalText = digits
                    nominal = digits.toIntOrNull() ?: 0
                },
                label = { Text("Nominal Top-Up (Rp 20.000 - Rp 100.000)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topup_nominal_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(20_000, 50_000, 75_000, 100_000).forEach { preset ->
                    val selected = nominal == preset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                nominal = preset
                                customNominalText = preset.toString()
                            },
                        color = if (selected) RoyalIndigo else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${preset / 1000}rb",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Payment Method Picker
            Text(
                text = "Pilih Metode Pembayaran",
                style = MaterialTheme.typography.titleMedium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TopUpPaymentMethod.entries.forEach { method ->
                    val selected = paymentMethod == method
                    val accent = if (method == TopUpPaymentMethod.TRANSFER_BANK) RoyalIndigo else EmeraldSuccess
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("payment_method_${method.apiValue.lowercase()}")
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { paymentMethod = method },
                        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) accent else MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (method == TopUpPaymentMethod.TRANSFER_BANK) {
                                    Icons.Filled.AccountBalance
                                } else {
                                    Icons.Filled.Storefront
                                },
                                contentDescription = method.displayTitle,
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = method.displayTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = method.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (paymentMethod == TopUpPaymentMethod.TRANSFER_BANK) {
                // Destination Bank Account List + Transfer Amount + Receipt Upload
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Rekening Tujuan Resmi (${FormatUtils.formatRupiah(nominal)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalIndigo,
                        )
                        AppsScriptConfig.OFFICIAL_BANK_ACCOUNTS.forEach { bank ->
                            val isChosen = selectedBank.bankName == bank.bankName
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedBank = bank },
                                color = if (isChosen) RoyalIndigo.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) RoyalIndigo else MaterialTheme.colorScheme.outline,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bank.bankName,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        Text(
                                            text = bank.accountNumber,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = RoyalIndigo,
                                        )
                                        Text(
                                            text = "a.n. ${bank.accountHolder}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(bank.accountNumber))
                                            copiedAccountLabel = "${bank.bankName} disalin"
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Salin Rekening ${bank.bankName}",
                                            tint = RoyalIndigo,
                                        )
                                    }
                                }
                            }
                        }

                        if (copiedAccountLabel != null) {
                            Text(
                                text = "✓ $copiedAccountLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                            )
                        }

                        // Upload Transfer Proof (Photo Picker, 0 permissions required)
                        OutlinedButton(
                            onClick = {
                                proofPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isEncodingProof,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("btn_pick_transfer_proof"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = "Unggah Bukti Transfer",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isEncodingProof -> "Memproses Bukti Transfer..."
                                    proofBase64.isNotBlank() -> "Ganti Foto Bukti Transfer"
                                    else -> "Unggah Foto Bukti Transfer *"
                                }
                            )
                        }

                        if (proofError != null) {
                            Text(
                                text = proofError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralError,
                            )
                        } else if (proofPreviewUri.isNotBlank()) {
                            Surface(
                                color = EmeraldTint.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AsyncImage(
                                        model = proofPreviewUri,
                                        contentDescription = "Pratinjau Bukti Transfer",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldSuccess,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = "Bukti transfer terlampir",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color(0xFF065F46),
                                            )
                                        }
                                        Text(
                                            text = "Siap diperiksa & diverifikasi oleh Admin.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF1E293B),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Counter Cash Payment Instructions
                Surface(
                    color = EmeraldTint.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bayar Tunai di Counter / Loket Kantor Pusat",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF065F46),
                            )
                            Text(
                                text = "Setelah mengirim permohonan ini, bayar ${FormatUtils.formatRupiah(nominal)} ke petugas loket dengan menunjukkan Kode Permohonan (REQ-...) atau Plat Nomor agar Admin memverifikasi saldo Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF1E293B),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = catatanUser,
                onValueChange = { catatanUser = it },
                label = {
                    Text(
                        if (paymentMethod == TopUpPaymentMethod.TRANSFER_BANK) {
                            "Nama Pengirim / Bank Asal (Opsional)"
                        } else {
                            "Catatan untuk Petugas Counter (Opsional)"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("topup_note_input"),
            )

            val isValidNominal = nominal in 20_000..100_000
            val hasRequiredProof = paymentMethod == TopUpPaymentMethod.BAYAR_COUNTER ||
                (proofBase64.isNotBlank() && !isEncodingProof)

            Button(
                onClick = {
                    val bankLabel = if (paymentMethod == TopUpPaymentMethod.TRANSFER_BANK) {
                        "${selectedBank.bankName} (${selectedBank.accountNumber})"
                    } else {
                        "Loket Counter Kantor Pusat"
                    }
                    onSubmitTopUpRequest(
                        nama,
                        plat,
                        email,
                        alamat,
                        kategori,
                        nominal,
                        paymentMethod,
                        bankLabel,
                        proofPreviewUri,
                        proofBase64,
                        catatanUser,
                    )
                    onDismiss()
                },
                enabled = isValidNominal &&
                    nama.isNotBlank() &&
                    plat.isNotBlank() &&
                    email.isNotBlank() &&
                    hasRequiredProof,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("btn_submit_topup"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = if (paymentMethod == TopUpPaymentMethod.TRANSFER_BANK && proofBase64.isBlank()) {
                        "Lampirkan Bukti Transfer Terlebih Dahulu"
                    } else {
                        "Kirim Permohonan (${FormatUtils.formatRupiah(nominal)})"
                    }
                )
            }
        }
    }
}
