package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.SmartParkUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.RoyalIndigo
import kotlinx.coroutines.delay

private const val SIDEBAR_MASCOT_ASSET_URI = "file:///android_asset/smartpark_3d_decor.png"

enum class GrabMenuAction {
    MY_QR,
    BALANCE_SECTION,
    HISTORY_ACTIVE,
    MY_ARCHIVE,
    TOP_UP,
    BIND_ID,
    SYNC_BALANCE,
    PROFILE,
    FRONT_INTRO,
}

data class GrabFlexTileItem(
    val action: GrabMenuAction,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
)

private val grabUserMenuItems = listOf(
    GrabFlexTileItem(
        action = GrabMenuAction.MY_QR,
        title = "QR Saya",
        subtitle = "Scan Petugas",
        icon = Icons.Filled.QrCode2,
        accent = EmeraldSuccess,
        testTag = "flex_menu_my_qr",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.BALANCE_SECTION,
        title = "Saldo Saya",
        subtitle = "Info Section",
        icon = Icons.Filled.AccountBalanceWallet,
        accent = ElectricCyan,
        testTag = "flex_menu_balance",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.TOP_UP,
        title = "Isi Saldo",
        subtitle = "20rb - 100rb",
        icon = Icons.Filled.AddCard,
        accent = RoyalIndigo,
        testTag = "flex_menu_topup",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.HISTORY_ACTIVE,
        title = "Riwayat",
        subtitle = "Masa Aktif 30h",
        icon = Icons.Filled.History,
        accent = AmberWarning,
        testTag = "flex_menu_history",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.MY_ARCHIVE,
        title = "Arsip Saya",
        subtitle = "Cek >30 Hari",
        icon = Icons.Filled.Inventory2,
        accent = CoralError,
        testTag = "flex_menu_archive",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.BIND_ID,
        title = "Baca QR",
        subtitle = "Impor / ID",
        icon = Icons.Filled.Badge,
        accent = Color(0xFF0D9488),
        testTag = "flex_menu_bind_id",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.SYNC_BALANCE,
        title = "Sinkron",
        subtitle = "Cek Saldo",
        icon = Icons.Filled.Sync,
        accent = Color(0xFF2563EB),
        testTag = "flex_menu_sync",
    ),
    GrabFlexTileItem(
        action = GrabMenuAction.PROFILE,
        title = "Profil",
        subtitle = "Atur Akun",
        icon = Icons.Filled.AccountCircle,
        accent = Color(0xFF9333EA),
        testTag = "flex_menu_profile",
    ),
)

private data class UnsplashSlide(
    val imageUrl: String,
    val badge: String,
    val title: String,
    val subtitle: String,
)

private val unsplashSlides = listOf(
    UnsplashSlide(
        imageUrl = "https://images.unsplash.com/photo-1506521781263-d8422e82f27a?auto=format&fit=crop&w=1200&q=80",
        badge = "SmartPark QR",
        title = "Kartu Parkir Digital Terintegrasi",
        subtitle = "Tunjukkan QR Code Anda kepada petugas gerbang saat masuk",
    ),
    UnsplashSlide(
        imageUrl = "https://images.unsplash.com/photo-1573348722427-f1d6819fdf98?auto=format&fit=crop&w=1200&q=80",
        badge = "Otomatis 5 Section",
        title = "Langsung Terhubung ke Section Anda",
        subtitle = "Saldo dan status masa aktif 30 hari terpantau real-time",
    ),
    UnsplashSlide(
        imageUrl = "https://images.unsplash.com/photo-1558981403-c5f9899a28bc?auto=format&fit=crop&w=1200&q=80",
        badge = "Roda 2",
        title = "Tarif Motor Rp 1.000 / Tap",
        subtitle = "Top-up Rp 20.000 - Rp 100.000 dengan rollover saldo sisa",
    ),
    UnsplashSlide(
        imageUrl = "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=1200&q=80",
        badge = "MPV / Wagon",
        title = "Tarif Mobil MPV Rp 5.000 / Tap",
        subtitle = "Praktis tanpa uang tunai, aman dengan token HMAC-SHA256",
    ),
    UnsplashSlide(
        imageUrl = "https://images.unsplash.com/photo-1601584115197-04ecc0da31d7?auto=format&fit=crop&w=1200&q=80",
        badge = "Niaga & Bus",
        title = "Tarif Truck, Tronton & Bus Rp 5.500",
        subtitle = "Gunakan minimal 1x dalam 30 hari agar akun tetap aktif",
    ),
)

@Composable
fun UnsplashBannerCarousel(
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { unsplashSlides.size })
    val infiniteTransition = rememberInfiniteTransition(label = "banner_mascot_float")
    val mascotOffsetY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "banner_mascot_y",
    )

    LaunchedEffect(pagerState) {
        while (true) {
            delay(4_500L)
            val next = (pagerState.currentPage + 1) % unsplashSlides.size
            pagerState.animateScrollToPage(next)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MidnightSlate)
            .testTag("unsplash_banner_slider"),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slide = unsplashSlides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = slide.imageUrl,
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MidnightSlate.copy(alpha = 0.94f),
                                    MidnightSlate.copy(alpha = 0.72f),
                                    MidnightSlate.copy(alpha = 0.32f),
                                ),
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, top = 16.dp, bottom = 16.dp, end = 114.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        color = BrightCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = slide.badge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BrightCyan,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Decorative 3D Character Accent on Banner Right Edge
        AsyncImage(
            model = SIDEBAR_MASCOT_ASSET_URI,
            contentDescription = "Ilustrasi Dekoratif SmartPark QR",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, top = 8.dp)
                .size(width = 104.dp, height = 152.dp)
                .offset(y = mascotOffsetY.dp),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(unsplashSlides.size) { index ->
                val isCurrent = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (isCurrent) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) BrightCyan else Color.White.copy(alpha = 0.45f)),
                )
            }
        }
    }
}

/**
 * Grab-inspired Flexbox Grid Menu using Compose FlowRow (flex-wrap style)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrabFlexboxMenu(
    onMenuClick: (GrabMenuAction) -> Unit,
    modifier: Modifier = Modifier,
    maxItemsInEachRow: Int = 4,
    compactDrawerMode: Boolean = false,
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (compactDrawerMode) "drawer_grab_flexbox_menu" else "home_grab_flexbox_menu"),
        maxItemsInEachRow = maxItemsInEachRow,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        grabUserMenuItems.forEach { item ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("${item.testTag}_${if (compactDrawerMode) "drawer" else "home"}")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onMenuClick(item.action) },
                color = if (compactDrawerMode) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            ) {
                if (compactDrawerMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(item.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(item.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmartParkDrawerSheetContent(
    uiState: SmartParkUiState,
    onMenuClick: (GrabMenuAction) -> Unit,
) {
    val displayName = uiState.prefs.profileName.ifBlank {
        uiState.registeredMember?.nama ?: "Pengguna SmartPark"
    }
    val displayEmail = uiState.prefs.profileEmail.ifBlank {
        uiState.registeredMember?.email ?: "Belum diatur"
    }
    val displayPlate = uiState.loggedInPlate.ifBlank {
        uiState.registeredMember?.platNomor ?: "-"
    }
    val photoUri = uiState.prefs.profilePhotoUri

    ModalDrawerSheet(
        modifier = Modifier.width(316.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Grab-style Profile Header Card inside Sidebar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onMenuClick(GrabMenuAction.PROFILE) }
                    .testTag("drawer_profile_card"),
                shape = RoundedCornerShape(22.dp),
                color = MidnightSlate,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(RoyalIndigo, BrightCyan))
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = photoUri,
                                    contentDescription = "Foto Profil $displayName",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(
                                    text = displayName.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = displayEmail,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = BrightCyan.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = uiState.activeSection.sheetName,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.sp,
                                        ),
                                        color = BrightCyan,
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = displayPlate,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.sp,
                                        ),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Atur Profil & Kendaraan",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightCyan,
                            )
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Atur Profil",
                                tint = BrightCyan,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Flexbox Menu inside Drawer
            Text(
                text = "Menu Pengguna (Flexbox)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            GrabFlexboxMenu(
                onMenuClick = onMenuClick,
                maxItemsInEachRow = 2,
                compactDrawerMode = true,
            )

            HorizontalDivider()

            // Front Page Revisit Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onMenuClick(GrabMenuAction.FRONT_INTRO) }
                    .testTag("drawer_front_intro_button"),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = "Laman Pembuka",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ganti Plat Nomor Kendaraan",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = "Masuk dengan plat lain • 6*IND.CV",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Decorative 3D Phone Character Showcase inside Sidebar Drawer
            val drawerTransition = rememberInfiniteTransition(label = "drawer_mascot_float")
            val drawerFloatY by drawerTransition.animateFloat(
                initialValue = -5f,
                targetValue = 5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "drawer_mascot_y",
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_3d_decoration"),
                shape = RoundedCornerShape(20.dp),
                color = MidnightSlate,
                border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.35f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    RoyalIndigo.copy(alpha = 0.55f),
                                    MidnightSlate,
                                ),
                            )
                        )
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AsyncImage(
                            model = SIDEBAR_MASCOT_ASSET_URI,
                            contentDescription = "Hiasan Karakter 3D SmartPark QR",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(width = 160.dp, height = 190.dp)
                                .offset(y = drawerFloatY.dp),
                        )
                        Surface(
                            color = BrightCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BrightCyan.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "SmartPark Mobile • 6*IND.CV",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = BrightCyan,
                            )
                        }
                    }
                }
            }
        }
    }
}
