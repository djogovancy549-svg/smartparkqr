package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.RoyalIndigo

private const val FRONT_GEOMETRIC_ASSET_URI =
    "file:///android_asset/welcome_geometric_bg.jpg"

private const val FRONT_3D_DECOR_ASSET_URI =
    "file:///android_asset/smartpark_3d_decor.png"

@Composable
fun WelcomeIntroScreen(
    initialPlate: String,
    isLoggingIn: Boolean,
    loginError: String?,
    onClearError: () -> Unit,
    onLoginWithPlate: (plate: String, securityPin: String, ownerVerification: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var plateInput by rememberSaveable { mutableStateOf(initialPlate) }
    var pinInput by rememberSaveable { mutableStateOf("") }
    var ownerProofInput by rememberSaveable { mutableStateOf("") }
    var showPin by rememberSaveable { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(initialPlate) {
        if (initialPlate.isBlank()) {
            plateInput = ""
            pinInput = ""
        } else if (plateInput.isBlank()) {
            plateInput = initialPlate
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
    ) {
        // Attached geometric graphic background
        AsyncImage(
            model = FRONT_GEOMETRIC_ASSET_URI,
            contentDescription = "Latar Geometris SmartPark QR",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Refined gradient overlay so text & plate login card stay crisp and legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A).copy(alpha = 0.28f),
                            Color(0xFF0F172A).copy(alpha = 0.78f),
                            Color(0xFF0F172A).copy(alpha = 0.96f),
                        ),
                    )
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Developer Signature Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "6*IND.CV",
                                tint = RoyalIndigo,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "6*IND.CV",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = MidnightSlate,
                            )
                        }
                    }

                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Cyber Security Aktif",
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Proteksi 2FA Aktif",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF6EE7B7),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Center Brand & Decorative 3D Showcase
                val heroTransition = rememberInfiniteTransition(label = "welcome_3d_float")
                val heroOffsetY by heroTransition.animateFloat(
                    initialValue = -5f,
                    targetValue = 5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2300, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "welcome_3d_y",
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(RoyalIndigo, BrightCyan),
                                            )
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = "Logo SmartPark QR",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = "SmartPark QR",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Kartu Parkir & Saldo",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrightCyan,
                                    )
                                }
                            }

                            Text(
                                text = "Masuk menggunakan plat nomor kendaraan, PIN keamanan pribadi, dan verifikasi pemilik agar saldo & QR Anda terlindungi penuh.",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(width = 112.dp, height = 148.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            BrightCyan.copy(alpha = 0.25f),
                                            Color.Transparent,
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = FRONT_3D_DECOR_ASSET_URI,
                                contentDescription = "Hiasan 3D SmartPark QR",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset(y = heroOffsetY.dp)
                                    .testTag("welcome_3d_decor_image"),
                            )
                        }
                    }

                    // Company Motto & Developer Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White.copy(alpha = 0.11f),
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    color = BrightCyan.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "6*IND.CV",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = BrightCyan,
                                    )
                                }
                                Text(
                                    text = "CV Enam Bintan Indonesia",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = "\"Solusi Parkir Cerdas, Cepat, Aman & Terintegrasi untuk Mobilitas Modern Indonesia.\"",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Protected Vehicle License Plate Login Card (NO quick-pick plate list!)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0B1324).copy(alpha = 0.94f),
                    ),
                    border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsCar,
                                contentDescription = null,
                                tint = BrightCyan,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Akses Pribadi Kendaraan",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }

                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Data plat bersifat pribadi. Enkripsi PBKDF2-SHA256 & penguncian otomatis aktif mencegah penyalahgunaan saldo.",
                                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                    color = Color(0xFFD1FAE5),
                                )
                            }
                        }

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrightCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            focusedLabelColor = BrightCyan,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.72f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = BrightCyan,
                            errorBorderColor = CoralError,
                            errorLabelColor = CoralError,
                            focusedContainerColor = Color.White.copy(alpha = 0.06f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                        )

                        OutlinedTextField(
                            value = plateInput,
                            onValueChange = {
                                plateInput = it.uppercase()
                                if (loginError != null) onClearError()
                            },
                            label = { Text("Plat Nomor Kendaraan") },
                            placeholder = { Text("Ketik plat kendaraan Anda") },
                            singleLine = true,
                            isError = loginError != null,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                color = Color.White,
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Next,
                            ),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_login_plate"),
                        )

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(6)
                                pinInput = digits
                                if (loginError != null) onClearError()
                            },
                            label = { Text("PIN Keamanan Pribadi (6 Digit)") },
                            placeholder = { Text("••••••") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = BrightCyan,
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPin = !showPin },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showPin) "Sembunyikan PIN" else "Tampilkan PIN",
                                        tint = Color.White.copy(alpha = 0.75f),
                                    )
                                }
                            },
                            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = loginError != null,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp,
                                color = Color.White,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Next,
                            ),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_login_pin"),
                        )

                        OutlinedTextField(
                            value = ownerProofInput,
                            onValueChange = {
                                ownerProofInput = it
                                if (loginError != null) onClearError()
                            },
                            label = { Text("Verifikasi Pemilik (Email / ID Transaksi)") },
                            placeholder = { Text("Wajib saat aktivasi awal / daftar baru") },
                            supportingText = {
                                Text(
                                    text = "Kosongkan bila PIN kendaraan ini sudah terikat di perangkat ini.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.6f),
                                )
                            },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AlternateEmail,
                                    contentDescription = null,
                                    tint = BrightCyan,
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    if (!isLoggingIn) {
                                        onLoginWithPlate(plateInput, pinInput, ownerProofInput)
                                    }
                                }
                            ),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_login_owner_proof"),
                        )

                        if (loginError != null) {
                            Surface(
                                color = CoralError.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFFDA4AF),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = loginError,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = Color(0xFFFECDD3),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                onLoginWithPlate(plateInput, pinInput, ownerProofInput)
                            },
                            enabled = !isLoggingIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_login_with_plate"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrightCyan,
                                contentColor = MidnightSlate,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp),
                        ) {
                            if (isLoggingIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MidnightSlate,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Memverifikasi Keamanan...",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            } else {
                                Text(
                                    text = "Verifikasi & Masuk",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

