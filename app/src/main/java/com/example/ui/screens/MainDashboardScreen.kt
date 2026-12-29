package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.data.model.FutsalMatch
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.print.MatchSheetData
import com.example.print.MatchSheetPrinter
import com.example.ui.components.AddCategoryDialog
import com.example.ui.components.AdminLockSetupDialog
import com.example.ui.components.AdminUnlockDialog
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.AppLogoCache
import com.example.ui.components.AppLogoDialog
import com.example.ui.components.AppThemeDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterGuestModeDialog
import com.example.ui.components.GenerateFixtureDialog
import com.example.ui.components.GenerateKnockoutRoundDialog
import com.example.ui.components.GuestInviteDialog
import com.example.ui.components.LauncherIconManager
import com.example.ui.components.ManageCategoriesDialog
import com.example.ui.components.MatchFormDialog
import com.example.ui.components.SuspensionFormDialog
import com.example.ui.components.TeamFormDialog
import com.example.ui.components.TournamentFormDialog
import com.example.ui.viewmodel.FutsalViewModel
import com.example.ui.viewmodel.UiState

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val DashboardTabs = listOf(
    NavTab("Posiciones", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "tab_standings"),
    NavTab("Partidos", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "tab_matches"),
    NavTab("Equipos", Icons.Filled.Groups, Icons.Outlined.Groups, "tab_teams"),
    NavTab("Goleadores", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "tab_scorers"),
    NavTab("Suspendidos", Icons.Filled.Block, Icons.Outlined.Block, "tab_suspended")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    viewModel: FutsalViewModel,
    pendingInviteInput: String? = null,
    onClearPendingInvite: () -> Unit = {},
    onEnterGuestHost: (adminUid: String) -> Unit = {},
    onExitGuestMode: () -> Unit = {},
    onOpenTeam: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenMatchSheet: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val isGuestSession = viewModel.isGuestSession

    val tournamentsState by viewModel.tournamentsState.collectAsStateWithLifecycle()
    val activeTournament by viewModel.activeTournament.collectAsStateWithLifecycle()
    val teamsState by viewModel.teamsState.collectAsStateWithLifecycle()
    val availableCategories by viewModel.availableCategories.collectAsStateWithLifecycle()
    val activeCategory by viewModel.activeCategory.collectAsStateWithLifecycle()
    val categoryTeams by viewModel.categoryTeams.collectAsStateWithLifecycle()
    val categoryPlayers by viewModel.categoryPlayers.collectAsStateWithLifecycle()
    val categoryMatches by viewModel.categoryMatches.collectAsStateWithLifecycle()
    val standings by viewModel.standings.collectAsStateWithLifecycle()
    val groupStandings by viewModel.groupStandings.collectAsStateWithLifecycle()
    val topScorers by viewModel.topScorers.collectAsStateWithLifecycle()
    val cardLeaders by viewModel.cardLeaders.collectAsStateWithLifecycle()
    val suspendedPlayers by viewModel.suspendedPlayers.collectAsStateWithLifecycle()
    val suggestedSuspensions by viewModel.suggestedSuspensions.collectAsStateWithLifecycle()
    val appBrandingState by viewModel.appBrandingState.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val hasAdminPin by viewModel.hasAdminPin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var cachedAppLogo by remember(context) { mutableStateOf(AppLogoCache.load(context)) }
    var cachedAppName by remember(context) { mutableStateOf(AppLogoCache.loadAppName(context)) }
    var activeIconPreset by remember(context) { mutableStateOf(LauncherIconManager.getCurrentPreset(context)) }
    val displayedAppLogo = appBrandingState?.appLogoBase64 ?: cachedAppLogo
    val displayedAppName = appBrandingState?.appName?.takeIf { it.isNotBlank() } ?: cachedAppName

    LaunchedEffect(appBrandingState) {
        val remote = appBrandingState
        if (remote != null) {
            cachedAppLogo = remote.appLogoBase64
            AppLogoCache.save(context, remote.appLogoBase64)
            if (remote.appName.isNotBlank()) {
                cachedAppName = remote.appName
                AppLogoCache.saveAppName(context, remote.appName)
            }
        }
    }

    LaunchedEffect(pendingInviteInput) {
        val code = pendingInviteInput?.trim().orEmpty()
        if (code.isNotEmpty()) {
            onClearPendingInvite()
            viewModel.resolveGuestInvite(code) { adminUid ->
                onEnterGuestHost(adminUid)
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showTournamentPicker by remember { mutableStateOf(false) }
    var showCreateTournament by remember { mutableStateOf(false) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var deletingTournament by remember { mutableStateOf<Tournament?>(null) }
    var showCreateTeam by remember { mutableStateOf(false) }
    var showCreateMatch by remember { mutableStateOf(false) }
    var editingMatch by remember { mutableStateOf<FutsalMatch?>(null) }
    var showGenerateFixture by remember { mutableStateOf(false) }
    var showGenerateSemifinals by remember { mutableStateOf(false) }
    var showGenerateFinals by remember { mutableStateOf(false) }
    var showAddSuspension by remember { mutableStateOf(false) }
    var editingSuspensionPlayer by remember { mutableStateOf<Player?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var showAppLogoDialog by remember { mutableStateOf(false) }
    var showAppThemeDialog by remember { mutableStateOf(false) }
    var showGuestInviteDialog by remember { mutableStateOf(false) }
    var showEnterGuestDialog by remember { mutableStateOf(false) }
    var showAdminMenu by remember { mutableStateOf(false) }
    var showAdminLockDialog by remember { mutableStateOf(false) }
    var showAdminUnlockDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val teams = (teamsState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (!isGuestSession) {
                                    if (isAdminUnlocked) showAppLogoDialog = true else showAdminUnlockDialog = true
                                }
                            },
                            modifier = Modifier.testTag("app_logo_button")
                        ) {
                            AppLogoBadge(
                                logoBase64 = displayedAppLogo,
                                size = 34.dp,
                                iconPreset = activeIconPreset
                            )
                        }
                    },
                    title = {
                        Row(
                            modifier = Modifier
                                .clickable(enabled = tournaments.isNotEmpty()) { showTournamentPicker = true }
                                .padding(vertical = 4.dp)
                                .testTag("tournament_selector_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeTournament?.name ?: displayedAppName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tournaments.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = "Cambiar torneo"
                                )
                            }
                        }
                    },
                    actions = {
                        if (isGuestSession) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .testTag("guest_mode_badge")
                            ) {
                                Text(
                                    text = "Invitado",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else if (isAdminUnlocked) {
                            if (activeTournament != null) {
                                IconButton(
                                    onClick = { editingTournament = activeTournament },
                                    modifier = Modifier.testTag("edit_active_tournament_button")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar torneo")
                                }
                            }
                            IconButton(
                                onClick = { showCreateTournament = true },
                                modifier = Modifier.testTag("new_tournament_action")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Crear torneo")
                            }
                        } else {
                            IconButton(
                                onClick = { showAdminUnlockDialog = true },
                                modifier = Modifier.testTag("unlock_admin_action")
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "Desbloquear administrador",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showAdminMenu = true },
                                modifier = Modifier.testTag("admin_menu_button")
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Opciones")
                            }
                            DropdownMenu(
                                expanded = showAdminMenu,
                                onDismissRequest = { showAdminMenu = false }
                            ) {
                                if (isGuestSession) {
                                    DropdownMenuItem(
                                        text = { Text("Cambiar enlace o código de invitado") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Link, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showEnterGuestDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_change_guest_invite")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Salir de modo invitado") },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            onExitGuestMode()
                                        },
                                        modifier = Modifier.testTag("menu_exit_guest")
                                    )
                                } else if (isAdminUnlocked) {
                                    DropdownMenuItem(
                                        text = { Text("Enlace de descarga e invitados") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Link, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showGuestInviteDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_guest_invite")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Nombre, logo e ícono de la app") },
                                        leadingIcon = {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showAppLogoDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_change_app_logo")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Fondo y colores de la app") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Palette, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showAppThemeDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_app_theme")
                                    )
                                    if (activeTournament != null) {
                                        DropdownMenuItem(
                                            text = { Text("Editar torneo") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                editingTournament = activeTournament
                                            },
                                            modifier = Modifier.testTag("menu_edit_tournament")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Gestionar categorías") },
                                            leadingIcon = {
                                                Icon(Icons.Default.SwapVert, contentDescription = null)
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                showManageCategoriesDialog = true
                                            },
                                            modifier = Modifier.testTag("menu_manage_categories")
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Eliminar torneo actual",
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                deletingTournament = activeTournament
                                            },
                                            modifier = Modifier.testTag("menu_delete_tournament")
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Bloquear nóminas (Solo consulta)") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Lock, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showAdminLockDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_lock_admin")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Entrar como invitado (enlace/código)") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Visibility, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showEnterGuestDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_join_guest")
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Desbloquear Administrador") },
                                        leadingIcon = {
                                            Icon(Icons.Default.LockOpen, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showAdminUnlockDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_unlock_admin")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Entrar como invitado (enlace/código)") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Visibility, contentDescription = null)
                                        },
                                        onClick = {
                                            showAdminMenu = false
                                            showEnterGuestDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_join_guest")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Cerrar sesión") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                    },
                                    onClick = {
                                        showAdminMenu = false
                                        showSignOutConfirm = true
                                    },
                                    modifier = Modifier.testTag("sign_out_button")
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && activeTournament != null) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        DashboardTabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val t = activeTournament
                if (t != null && isAdminUnlocked && !isGuestSession) {
                    when (selectedTab) {
                        1 -> if (categoryTeams.size >= 2) {
                            ExtendedFloatingActionButton(
                                onClick = { showCreateMatch = true },
                                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                text = { Text("Partido") },
                                modifier = Modifier.testTag("add_match_fab")
                            )
                        }
                        2 -> ExtendedFloatingActionButton(
                            onClick = { showCreateTeam = true },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text("Equipo") },
                            modifier = Modifier.testTag("add_team_fab")
                        )
                        4 -> if (categoryPlayers.isNotEmpty()) {
                            ExtendedFloatingActionButton(
                                onClick = { showAddSuspension = true },
                                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                text = { Text("Suspender") },
                                modifier = Modifier.testTag("add_suspension_fab")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && activeTournament != null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        DashboardTabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (isGuestSession || !isAdminUnlocked) {
                        Surface(
                            color = if (isGuestSession) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 900.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isGuestSession) {
                                        "Acceso de Invitado (Solo lectura) • Solo el administrador sube datos o hace cambios"
                                    } else {
                                        "Modo solo consulta • Solo el administrador sube datos, edita o elimina torneos"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isGuestSession) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isGuestSession) {
                                    TextButton(
                                        onClick = onExitGuestMode,
                                        modifier = Modifier.testTag("exit_guest_banner_button")
                                    ) {
                                        Text("Salir")
                                    }
                                } else {
                                    TextButton(
                                        onClick = { showAdminUnlockDialog = true },
                                        modifier = Modifier.testTag("unlock_admin_banner_button")
                                    ) {
                                        Text("Desbloquear")
                                    }
                                }
                            }
                        }
                    }

                    when (val tState = tournamentsState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .padding(20.dp)
                            ) {
                                EmptyStateCard(
                                    title = "Error de conexión",
                                    subtitle = tState.message
                                )
                            }
                        }

                        is UiState.Success -> {
                            val tournament = activeTournament
                            if (tournament == null) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 600.dp)
                                        .fillMaxSize()
                                        .padding(20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isGuestSession) {
                                        EmptyStateCard(
                                            title = "Sin torneos disponibles",
                                            subtitle = "El administrador aún no ha publicado torneos en este enlace o no hay torneos activos.",
                                            actionLabel = "Volver a mi cuenta",
                                            actionTag = "guest_empty_exit_button",
                                            onAction = onExitGuestMode,
                                            showIllustration = true
                                        )
                                    } else {
                                        EmptyStateCard(
                                            title = "Crea tu primer torneo de futsal",
                                            subtitle = "Inscribe equipos, arma el calendario de partidos, imprime planillas oficiales y sigue la tabla de posiciones y goleadores.",
                                            actionLabel = if (isAdminUnlocked) "Crear Torneo" else null,
                                            actionTag = "empty_create_tournament_button",
                                            onAction = if (isAdminUnlocked) ({ showCreateTournament = true }) else null,
                                            showIllustration = true
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .widthIn(max = 900.dp)
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    availableCategories.forEach { cat ->
                                        FilterChip(
                                            selected = cat.equals(activeCategory, ignoreCase = true),
                                            onClick = { viewModel.selectCategory(cat) },
                                            label = { Text(cat) },
                                            modifier = Modifier.testTag("category_chip_$cat")
                                        )
                                    }
                                    if (isAdminUnlocked && !isGuestSession && availableCategories.size < 15) {
                                        AssistChip(
                                            onClick = { showAddCategoryDialog = true },
                                            label = { Text("+ Categoría") },
                                            modifier = Modifier.testTag("add_category_chip")
                                        )
                                    }
                                    if (isAdminUnlocked && !isGuestSession) {
                                        AssistChip(
                                            onClick = { showManageCategoriesDialog = true },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.SwapVert,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("Ordenar / Editar") },
                                            modifier = Modifier.testTag("manage_categories_chip")
                                        )
                                    }
                                }
                                when (selectedTab) {
                                    0 -> StandingsTab(
                                        tournament = tournament,
                                        activeCategory = activeCategory,
                                        standings = standings,
                                        matches = categoryMatches,
                                        isAdmin = isAdminUnlocked && !isGuestSession,
                                        groupStandings = groupStandings,
                                        isTwoGroups = tournament.resolvedFormat().isTwoGroups,
                                        onAddTeam = {
                                            selectedTab = 2
                                            showCreateTeam = true
                                        },
                                        onPrintStandings = {
                                            val ok = MatchSheetPrinter.printStandingsReport(
                                                context = context,
                                                tournament = tournament,
                                                standings = standings,
                                                topScorers = topScorers,
                                                appLogoBase64 = displayedAppLogo,
                                                categoryLabel = activeCategory,
                                                groupStandings = groupStandings
                                            )
                                            if (!ok) viewModel.showMessage("No se pudo abrir la impresión.")
                                        },
                                        onGenerateSemifinals = { showGenerateSemifinals = true },
                                        onGenerateFinals = { showGenerateFinals = true }
                                    )
                                    1 -> MatchesTab(
                                        teams = categoryTeams,
                                        matches = categoryMatches,
                                        activeCategory = activeCategory,
                                        isAdmin = isAdminUnlocked && !isGuestSession,
                                        onOpenMatch = { onOpenMatch(it.id) },
                                        onEditMatch = { editingMatch = it },
                                        onPrintMatchSheet = { match -> onOpenMatchSheet(match.id) },
                                        onCreateMatch = { showCreateMatch = true },
                                        onGenerateFixture = { showGenerateFixture = true }
                                    )
                                    2 -> TeamsTab(
                                        teams = categoryTeams,
                                        players = categoryPlayers,
                                        activeCategory = activeCategory,
                                        isAdmin = isAdminUnlocked && !isGuestSession,
                                        isTwoGroups = tournament.resolvedFormat().isTwoGroups,
                                        onOpenTeam = { onOpenTeam(it.id) },
                                        onCreateTeam = { showCreateTeam = true }
                                    )
                                    3 -> ScorersTab(
                                        topScorers = topScorers,
                                        cardLeaders = cardLeaders
                                    )
                                    4 -> SuspendedPlayersTab(
                                        suspendedPlayers = suspendedPlayers,
                                        suggestedSuspensions = suggestedSuspensions,
                                        hasPlayers = categoryPlayers.isNotEmpty(),
                                        isAdmin = isAdminUnlocked,
                                        onRegisterSuspension = { showAddSuspension = true },
                                        onEditSuspension = { p -> editingSuspensionPlayer = p },
                                        onQuickServeOneMatch = { p ->
                                            val nextMatches = (p.suspendedMatches.toInt() - 1).coerceAtLeast(0)
                                            viewModel.updatePlayerSuspension(
                                                tournamentId = tournament.id,
                                                playerId = p.id,
                                                suspendedMatches = nextMatches,
                                                reason = p.suspensionReason
                                            )
                                        },
                                        onApplySuggested = { sug ->
                                            val reason = if (sug.redCards > 0) "Tarjeta roja" else "Tarjeta azul"
                                            viewModel.updatePlayerSuspension(
                                                tournamentId = tournament.id,
                                                playerId = sug.player.id,
                                                suspendedMatches = 1,
                                                reason = reason
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTournamentPicker) {
        ModalBottomSheet(onDismissRequest = { showTournamentPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mis Torneos", style = MaterialTheme.typography.titleLarge)
                    if (isAdminUnlocked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    showTournamentPicker = false
                                    showAppLogoDialog = true
                                },
                                modifier = Modifier.testTag("sheet_change_app_logo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Nombre y logo")
                            }
                            TextButton(onClick = {
                                showTournamentPicker = false
                                showCreateTournament = true
                            }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Nuevo")
                            }
                        }
                    } else {
                        Text(
                            text = "Solo admin",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    items(tournaments, key = { it.id }) { t ->
                        val isSelected = t.id == activeTournament?.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectTournament(t.id)
                                    showTournamentPicker = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.Check else Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.name, style = MaterialTheme.typography.titleSmall)
                                    val catSummary = t.resolvedCategories().joinToString(", ")
                                    Text(
                                        text = "${t.season} • ${t.resolvedFormat().shortLabel} • $catSummary • ${TournamentStatus.fromRaw(t.status).label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isAdminUnlocked && !isGuestSession) {
                                    IconButton(onClick = {
                                        showTournamentPicker = false
                                        editingTournament = t
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar torneo")
                                    }
                                    IconButton(onClick = {
                                        showTournamentPicker = false
                                        deletingTournament = t
                                    }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar torneo",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isAdminUnlocked && !isGuestSession) {
        if (showCreateTournament) {
            TournamentFormDialog(
                onDismiss = { showCreateTournament = false },
                onSave = { name, season, venue, winPts, drawPts, lossPts, maxPlayersPerTeam, categories, format, _ ->
                    showCreateTournament = false
                    viewModel.createTournament(
                        name = name,
                        season = season,
                        venue = venue,
                        winPoints = winPts,
                        drawPoints = drawPts,
                        lossPoints = lossPts,
                        maxPlayersPerTeam = maxPlayersPerTeam,
                        categories = categories,
                        format = format
                    )
                }
            )
        }

        editingTournament?.let { t ->
            TournamentFormDialog(
                existing = t,
                onDismiss = { editingTournament = null },
                onDelete = {
                    editingTournament = null
                    deletingTournament = t
                },
                onSave = { name, season, venue, _, _, _, maxPlayersPerTeam, categories, format, status ->
                    editingTournament = null
                    viewModel.updateTournament(t.id, name, season, venue, maxPlayersPerTeam, categories, format, status)
                }
            )
        }

        deletingTournament?.let { t ->
            AlertDialog(
                onDismissRequest = { deletingTournament = null },
                title = { Text("Eliminar torneo") },
                text = {
                    Text("Se eliminará '${t.name}' junto con todos sus equipos, jugadores y partidos.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingTournament = null
                            viewModel.deleteTournament(t.id)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("confirm_delete_tournament_button")
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingTournament = null }) { Text("Cancelar") }
                }
            )
        }

        if (showAddCategoryDialog && activeTournament != null) {
            val t = activeTournament!!
            AddCategoryDialog(
                existingCategories = availableCategories,
                onDismiss = { showAddCategoryDialog = false },
                onAdd = { newCat ->
                    showAddCategoryDialog = false
                    viewModel.addCategoryToTournament(t, newCat)
                }
            )
        }

        if (showManageCategoriesDialog && activeTournament != null) {
            val t = activeTournament!!
            val fallbackCat = t.resolvedCategories().firstOrNull() ?: "Sub 9"
            val teamCounts = remember(teams, fallbackCat) {
                teams.groupingBy { it.resolvedCategory(fallbackCat) }.eachCount()
            }
            ManageCategoriesDialog(
                categories = availableCategories,
                teamCountsByCategory = teamCounts,
                onDismiss = { showManageCategoriesDialog = false },
                onSaveOrderAndNew = { ordered ->
                    showManageCategoriesDialog = false
                    viewModel.updateTournamentCategories(t, ordered)
                },
                onDeleteCategory = { cat ->
                    viewModel.deleteCategoryFromTournament(t, cat)
                }
            )
        }

        if (showCreateTeam && activeTournament != null) {
            val t = activeTournament!!
            val defaultMax = t.maxPlayersPerTeam.toInt().coerceIn(5, 30)
            val isTwoGroups = t.resolvedFormat().isTwoGroups
            val groupACount = categoryTeams.count { it.resolvedGroup() == "A" }
            val groupBCount = categoryTeams.count { it.resolvedGroup() == "B" }
            TeamFormDialog(
                defaultMaxPlayers = defaultMax,
                categories = availableCategories,
                defaultCategory = activeCategory,
                isTwoGroups = isTwoGroups,
                defaultGroup = if (groupACount <= groupBCount) "A" else "B",
                onDismiss = { showCreateTeam = false },
                onSave = { name, shortName, coach, color, crestBase64, maxPlayers, category, group ->
                    showCreateTeam = false
                    viewModel.createTeam(t.id, name, shortName, coach, color, crestBase64, maxPlayers, category, group)
                }
            )
        }

        if (showAddSuspension && activeTournament != null) {
            val tid = activeTournament!!.id
            SuspensionFormDialog(
                teams = categoryTeams,
                players = categoryPlayers,
                onDismiss = { showAddSuspension = false },
                onSave = { playerId, matchesCount, reason ->
                    showAddSuspension = false
                    viewModel.updatePlayerSuspension(tid, playerId, matchesCount, reason)
                }
            )
        }

        editingSuspensionPlayer?.let { player ->
            val tid = activeTournament?.id
            if (tid != null) {
                SuspensionFormDialog(
                    teams = categoryTeams,
                    players = categoryPlayers,
                    initialPlayer = player,
                    onDismiss = { editingSuspensionPlayer = null },
                    onSave = { playerId, matchesCount, reason ->
                        editingSuspensionPlayer = null
                        viewModel.updatePlayerSuspension(tid, playerId, matchesCount, reason)
                    }
                )
            }
        }

        if (showCreateMatch && activeTournament != null) {
            val t = activeTournament!!
            MatchFormDialog(
                teams = categoryTeams,
                defaultVenue = t.venue,
                onDismiss = { showCreateMatch = false },
                onSave = { matchday, stageLabel, home, away, venue, referee, scheduledMillis ->
                    showCreateMatch = false
                    if (home != null && away != null) {
                        viewModel.createMatch(
                            tournamentId = t.id,
                            matchday = matchday,
                            stageLabel = stageLabel,
                            homeTeam = home,
                            awayTeam = away,
                            venue = venue,
                            refereeName = referee,
                            scheduledMillis = scheduledMillis,
                            category = activeCategory
                        )
                    }
                }
            )
        }

        editingMatch?.let { matchToEdit ->
            val t = activeTournament
            if (t != null) {
                MatchFormDialog(
                    teams = teams,
                    defaultVenue = t.venue,
                    existing = matchToEdit,
                    onDismiss = { editingMatch = null },
                    onSave = { matchday, stageLabel, _, _, venue, referee, scheduledMillis ->
                        editingMatch = null
                        viewModel.updateMatchSchedule(
                            tournamentId = t.id,
                            matchId = matchToEdit.id,
                            matchday = matchday,
                            stageLabel = stageLabel,
                            venue = venue,
                            refereeName = referee,
                            scheduledMillis = scheduledMillis,
                            notes = matchToEdit.notes
                        )
                    }
                )
            }
        }

        if (showGenerateFixture && activeTournament != null) {
            val t = activeTournament!!
            val fmt = t.resolvedFormat()
            val groupACount = categoryTeams.count { it.resolvedGroup() == "A" }
            val groupBCount = categoryTeams.count { it.resolvedGroup() == "B" }
            GenerateFixtureDialog(
                teamCount = categoryTeams.size,
                defaultVenue = t.venue,
                tournamentFormat = fmt,
                groupACount = groupACount,
                groupBCount = groupBCount,
                onDismiss = { showGenerateFixture = false },
                onConfirm = { doubleRound, startMillis, intervalMinutes, daysBetweenMatchdays, venue ->
                    showGenerateFixture = false
                    viewModel.generateRoundRobin(
                        tournament = t,
                        teams = categoryTeams,
                        category = activeCategory,
                        doubleRound = doubleRound,
                        startMillis = startMillis,
                        matchIntervalMinutes = intervalMinutes,
                        daysBetweenMatchdays = daysBetweenMatchdays,
                        venue = venue
                    )
                }
            )
        }

        if (showGenerateSemifinals && activeTournament != null) {
            val t = activeTournament!!
            val summary = groupStandings.semifinals.map { sf ->
                "${sf.label} (${sf.homeSeedLabel} vs ${sf.awaySeedLabel}): ${sf.homeTeam?.name ?: "?"} vs ${sf.awayTeam?.name ?: "?"}"
            }
            GenerateKnockoutRoundDialog(
                title = "Programar Semifinales",
                subtitle = "Los dos primeros de cada grupo clasifican a semifinales:",
                matchupsSummary = summary,
                defaultVenue = t.venue,
                onDismiss = { showGenerateSemifinals = false },
                onConfirm = { startMillis, intervalMinutes, venue ->
                    showGenerateSemifinals = false
                    viewModel.generateSemifinals(
                        tournament = t,
                        category = activeCategory,
                        groupStandingsResult = groupStandings,
                        existingMatches = categoryMatches,
                        startMillis = startMillis,
                        matchIntervalMinutes = intervalMinutes,
                        venue = venue
                    )
                }
            )
        }

        if (showGenerateFinals && activeTournament != null) {
            val t = activeTournament!!
            val finishedSemis = categoryMatches
                .filter {
                    it.resolvedPhase() == MatchPhase.SEMIFINAL &&
                        MatchStatus.fromRaw(it.status) == MatchStatus.FINALIZADO &&
                        it.homeGoals != it.awayGoals
                }
                .sortedBy { it.scheduledMillis }
            val sf1 = finishedSemis.getOrNull(0)
            val sf2 = finishedSemis.getOrNull(1)
            val w1 = sf1?.let { if (it.homeGoals > it.awayGoals) it.homeTeamName else it.awayTeamName } ?: "?"
            val l1 = sf1?.let { if (it.homeGoals > it.awayGoals) it.awayTeamName else it.homeTeamName } ?: "?"
            val w2 = sf2?.let { if (it.homeGoals > it.awayGoals) it.homeTeamName else it.awayTeamName } ?: "?"
            val l2 = sf2?.let { if (it.homeGoals > it.awayGoals) it.awayTeamName else it.homeTeamName } ?: "?"
            GenerateKnockoutRoundDialog(
                title = "Programar Final y 3er Puesto",
                subtitle = "Cruces según ganadores y perdedores de semifinales:",
                matchupsSummary = listOf(
                    "3er Puesto: $l1 vs $l2",
                    "Gran Final: $w1 vs $w2"
                ),
                defaultVenue = t.venue,
                onDismiss = { showGenerateFinals = false },
                onConfirm = { startMillis, intervalMinutes, venue ->
                    showGenerateFinals = false
                    viewModel.generateFinals(
                        tournament = t,
                        category = activeCategory,
                        teams = categoryTeams,
                        existingMatches = categoryMatches,
                        startMillis = startMillis,
                        matchIntervalMinutes = intervalMinutes,
                        venue = venue
                    )
                }
            )
        }

        if (showGuestInviteDialog) {
            GuestInviteDialog(
                appName = displayedAppName,
                isEnabled = appBrandingState?.guestAccessEnabled ?: false,
                inviteCode = appBrandingState?.guestInviteCode.orEmpty(),
                downloadUrl = appBrandingState?.guestDownloadUrl.orEmpty(),
                onDismiss = { showGuestInviteDialog = false },
                onSaveConfig = { enabled, downloadUrl, regenerateCode ->
                    viewModel.saveGuestInviteConfig(
                        appName = displayedAppName,
                        enabled = enabled,
                        downloadUrl = downloadUrl,
                        regenerateCode = regenerateCode
                    )
                },
                onFeedback = { msg -> viewModel.showMessage(msg) }
            )
        }

        if (showAppLogoDialog) {
            AppLogoDialog(
                currentAppName = displayedAppName,
                currentLogoBase64 = displayedAppLogo,
                currentIconPreset = activeIconPreset,
                onDismiss = { showAppLogoDialog = false },
                onSave = { newAppName, newLogoBase64, selectedPreset, pinCustomHomeIcon ->
                    showAppLogoDialog = false
                    if (selectedPreset != activeIconPreset) {
                        val changed = LauncherIconManager.applyPreset(context, selectedPreset)
                        activeIconPreset = selectedPreset
                        if (changed) {
                            viewModel.showMessage("Ícono del celular actualizado a ${selectedPreset.label}")
                        }
                    }
                    cachedAppName = newAppName
                    AppLogoCache.saveAppName(context, newAppName)
                    cachedAppLogo = newLogoBase64
                    AppLogoCache.save(context, newLogoBase64)
                    if (pinCustomHomeIcon) {
                        LauncherIconManager.requestPinCustomShortcut(
                            context = context,
                            logoBase64 = newLogoBase64,
                            preset = selectedPreset,
                            appName = newAppName
                        )
                    } else {
                        LauncherIconManager.updatePinnedCustomShortcutIfPresent(
                            context = context,
                            logoBase64 = newLogoBase64,
                            preset = selectedPreset,
                            appName = newAppName
                        )
                    }
                    if (newAppName != displayedAppName || newLogoBase64 != displayedAppLogo || appBrandingState == null) {
                        viewModel.updateAppBranding(newAppName, newLogoBase64)
                    }
                }
            )
        }

        if (showAppThemeDialog) {
            val currentThemeConfig = appBrandingState?.resolvedThemeConfig()
                ?: remember(context) { AppLogoCache.loadThemeConfig(context) }
            AppThemeDialog(
                currentConfig = currentThemeConfig,
                appName = displayedAppName,
                onDismiss = { showAppThemeDialog = false },
                onSave = { newTheme ->
                    showAppThemeDialog = false
                    AppLogoCache.saveThemeConfig(context, newTheme)
                    viewModel.updateAppTheme(newTheme)
                }
            )
        }

        if (showAdminLockDialog) {
            AdminLockSetupDialog(
                hasExistingPin = hasAdminPin,
                onDismiss = { showAdminLockDialog = false },
                onLockWithPin = { pin ->
                    if (viewModel.lockAdminMode(pin)) {
                        showAdminLockDialog = false
                    }
                },
                onClearPin = {
                    viewModel.clearAdminPin()
                    showAdminLockDialog = false
                }
            )
        }
    }

    if (showAdminUnlockDialog && !isGuestSession) {
        AdminUnlockDialog(
            onDismiss = { showAdminUnlockDialog = false },
            onVerifyPin = { pin ->
                val ok = viewModel.unlockAdminMode(pin)
                if (ok) showAdminUnlockDialog = false
                ok
            }
        )
    }

    if (showEnterGuestDialog) {
        EnterGuestModeDialog(
            initialInput = pendingInviteInput.orEmpty(),
            onDismiss = { showEnterGuestDialog = false },
            onJoin = { codeOrLink ->
                showEnterGuestDialog = false
                viewModel.resolveGuestInvite(codeOrLink) { adminUid ->
                    onEnterGuestHost(adminUid)
                }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Deseas cerrar tu sesión actual de Google?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text("Cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}
