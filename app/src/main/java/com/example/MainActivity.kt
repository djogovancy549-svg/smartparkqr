package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.ui.SmartParkViewModel
import com.example.ui.components.BindTransactionIdDialog
import com.example.ui.components.GrabMenuAction
import com.example.ui.components.SmartParkDrawerSheetContent
import com.example.ui.components.TopUpBottomSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MyQrScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SectionHomeScreen
import com.example.ui.screens.WelcomeIntroScreen
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SmartParkTheme
import kotlinx.coroutines.launch

private enum class SmartParkDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("user_home", "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    MY_QR("user_qr", "QR Saya", Icons.Filled.QrCode2, Icons.Outlined.QrCode2, "nav_my_qr"),
    HISTORY("user_history", "Riwayat", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    PROFILE("user_profile", "Profil", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle, "nav_profile"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SmartParkApplication
        setContent {
            SmartParkTheme {
                val viewModel: SmartParkViewModel = viewModel(
                    factory = SmartParkViewModel.Factory(app.repository)
                )
                SmartParkRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SmartParkRoot(viewModel: SmartParkViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showWelcomeIntro by rememberSaveable { mutableStateOf(true) }

    AnimatedContent(
        targetState = showWelcomeIntro,
        label = "welcome_transition",
    ) { onFrontPage ->
        if (onFrontPage) {
            WelcomeIntroScreen(
                initialPlate = uiState.loggedInPlate,
                isLoggingIn = uiState.isLoggingInByPlate,
                loginError = uiState.plateLoginError,
                onClearError = { viewModel.clearPlateLoginError() },
                onLoginWithPlate = { enteredPlate, securityPin, ownerProof ->
                    viewModel.loginWithVehiclePlate(
                        plateInput = enteredPlate,
                        securityPin = securityPin,
                        ownerVerification = ownerProof,
                    ) {
                        showWelcomeIntro = false
                    }
                },
            )
        } else {
            SmartParkAppShell(
                viewModel = viewModel,
                onSwitchVehiclePlate = {
                    viewModel.switchVehiclePlate()
                    viewModel.clearPlateLoginError()
                    showWelcomeIntro = true
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartParkAppShell(
    viewModel: SmartParkViewModel,
    onSwitchVehiclePlate: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var showTopUpSheet by remember { mutableStateOf(false) }
    var showBindIdDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateTo: (SmartParkDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val handleGrabMenuAction: (GrabMenuAction) -> Unit = { action ->
        coroutineScope.launch { drawerState.close() }
        when (action) {
            GrabMenuAction.MY_QR -> navigateTo(SmartParkDestination.MY_QR)
            GrabMenuAction.BALANCE_SECTION -> navigateTo(SmartParkDestination.HOME)
            GrabMenuAction.HISTORY_ACTIVE -> navigateTo(SmartParkDestination.HISTORY)
            GrabMenuAction.MY_ARCHIVE -> navigateTo(SmartParkDestination.HISTORY)
            GrabMenuAction.TOP_UP -> showTopUpSheet = true
            GrabMenuAction.BIND_ID -> showBindIdDialog = true
            GrabMenuAction.SYNC_BALANCE -> viewModel.syncUserBalance()
            GrabMenuAction.PROFILE -> navigateTo(SmartParkDestination.PROFILE)
            GrabMenuAction.FRONT_INTRO -> onSwitchVehiclePlate()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SmartParkDrawerSheetContent(
                uiState = uiState,
                onMenuClick = handleGrabMenuAction,
            )
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "SmartPark QR",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                )
                                Text(
                                    text = if (uiState.loggedInPlate.isNotBlank()) {
                                        "${uiState.loggedInPlate} • ${uiState.activeSection.sheetName}"
                                    } else {
                                        "${uiState.activeSection.sheetName} • 6*IND.CV"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { coroutineScope.launch { drawerState.open() } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_open_sidebar_drawer"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Buka Panel Bilah Samping",
                                )
                            }
                        },
                        actions = {
                            val displayName = uiState.prefs.profileName.ifBlank {
                                uiState.registeredMember?.nama ?: "SP"
                            }
                            val photoUri = uiState.prefs.profilePhotoUri
                            Surface(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { navigateTo(SmartParkDestination.PROFILE) }
                                    .testTag("topbar_profile_avatar"),
                                color = Color.Transparent,
                                shape = CircleShape,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(RoyalIndigo, BrightCyan))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (photoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = photoUri,
                                            contentDescription = "Profil $displayName",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(
                                            text = displayName.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar {
                            SmartParkDestination.entries.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                val itemLabel = if (dest == SmartParkDestination.HOME) {
                                    "Sec ${uiState.activeSection.number}"
                                } else {
                                    dest.label
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = itemLabel,
                                        )
                                    },
                                    label = { Text(itemLabel) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavigationRail) {
                        NavigationRail {
                            SmartParkDestination.entries.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                val itemLabel = if (dest == SmartParkDestination.HOME) {
                                    "Sec ${uiState.activeSection.number}"
                                } else {
                                    dest.label
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = itemLabel,
                                        )
                                    },
                                    label = { Text(itemLabel) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = SmartParkDestination.HOME.route,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(SmartParkDestination.HOME.route) {
                            SectionHomeScreen(
                                uiState = uiState,
                                onShowFullQrScreen = { navigateTo(SmartParkDestination.MY_QR) },
                                onOpenTopUp = { showTopUpSheet = true },
                                onOpenReadQr = { showBindIdDialog = true },
                                onOpenHistory = { navigateTo(SmartParkDestination.HISTORY) },
                                onSyncServer = { viewModel.syncUserBalance() },
                                onSwitchPlate = onSwitchVehiclePlate,
                                onGrabMenuAction = handleGrabMenuAction,
                            )
                        }

                        composable(SmartParkDestination.MY_QR.route) {
                            MyQrScreen(
                                uiState = uiState,
                                onSyncBalance = { viewModel.syncUserBalance() },
                                onOpenTopUp = { showTopUpSheet = true },
                                onOpenReadQr = { showBindIdDialog = true },
                            )
                        }

                        composable(SmartParkDestination.HISTORY.route) {
                            HistoryScreen(uiState = uiState)
                        }

                        composable(SmartParkDestination.PROFILE.route) {
                            ProfileScreen(
                                uiState = uiState,
                                onSaveProfile = { name, phone, email, plat, kategori, photoUri ->
                                    viewModel.updateUserProfile(
                                        name = name,
                                        phone = phone,
                                        email = email,
                                        platNomor = plat,
                                        kategori = kategori,
                                        photoUri = photoUri,
                                    )
                                },
                                onOpenBindIdDialog = { showBindIdDialog = true },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBindIdDialog) {
        BindTransactionIdDialog(
            currentId = uiState.registeredMember?.id ?: "",
            onDismiss = { showBindIdDialog = false },
            onConfirmId = { id -> viewModel.bindTransactionId(id) },
        )
    }

    if (showTopUpSheet) {
        TopUpBottomSheet(
            prefillMember = uiState.registeredMember,
            prefillPlate = uiState.loggedInPlate,
            currentSection = uiState.activeSection,
            onDismiss = { showTopUpSheet = false },
            onSubmitTopUpRequest = { nama, plat, email, alamat, kategori, nominal, metode, bank, uri, b64, note ->
                viewModel.submitTopUpRequest(
                    nama = nama,
                    plat = plat,
                    email = email,
                    alamat = alamat,
                    kategori = kategori,
                    nominal = nominal,
                    metodePembayaran = metode,
                    bankTujuan = bank,
                    buktiPreviewUri = uri,
                    buktiBase64 = b64,
                    catatanUser = note,
                )
            },
        )
    }
}
