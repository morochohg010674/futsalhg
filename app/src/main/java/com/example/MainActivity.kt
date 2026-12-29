package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.SharedPrefsAdminAccessStore
import com.example.data.model.AppThemeConfig
import com.example.data.model.GuestInviteLinks
import com.example.data.repository.FutsalRepository
import com.example.ui.components.AdminUnlockDialog
import com.example.ui.components.AppLogoCache
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchSheetPreviewScreen
import com.example.ui.screens.TeamDetailScreen
import com.example.ui.theme.CopaFutsalTheme
import com.example.ui.viewmodel.FutsalViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val DASHBOARD = "dashboard"
    const val TEAM_DETAIL = "team/{teamId}"
    const val MATCH_DETAIL = "match/{matchId}"
    const val MATCH_SHEET = "match_sheet/{matchId}"

    fun teamDetail(teamId: String) = "team/$teamId"
    fun matchDetail(matchId: String) = "match/$matchId"
    fun matchSheet(matchId: String) = "match_sheet/$matchId"
}

class MainActivity : ComponentActivity() {
    private var pendingInviteCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingInviteCode = extractInviteFromIntent(intent)
        enableEdgeToEdge()
        setContent {
            val context = androidx.compose.ui.platform.LocalContext.current
            var localThemeConfig by remember {
                mutableStateOf(AppLogoCache.loadThemeConfig(context))
            }
            AppContent(
                localThemeConfig = localThemeConfig,
                onUpdateLocalTheme = { updated ->
                    localThemeConfig = updated
                    AppLogoCache.saveThemeConfig(context, updated)
                },
                pendingInviteCode = pendingInviteCode,
                onConsumePendingInvite = { pendingInviteCode = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val extracted = extractInviteFromIntent(intent)
        if (!extracted.isNullOrBlank()) {
            pendingInviteCode = extracted
        }
    }

    private fun extractInviteFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val fromParam = data.getQueryParameter("code") ?: data.getQueryParameter("codigo")
        val candidate = fromParam?.takeIf { it.isNotBlank() }
            ?: GuestInviteLinks.extractInviteCode(data.toString())
        return candidate.trim().uppercase().takeIf { it.length >= 4 }
    }
}

@Composable
fun AppContent(
    localThemeConfig: AppThemeConfig = AppThemeConfig(),
    onUpdateLocalTheme: (AppThemeConfig) -> Unit = {},
    pendingInviteCode: String? = null,
    onConsumePendingInvite: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestHostUid by rememberSaveable(currentUser?.uid) { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        CopaFutsalTheme(themeConfig = localThemeConfig) {
            AuthScreen(
                pendingInviteCode = pendingInviteCode,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        key(user.uid, guestHostUid) {
            AuthenticatedNavGraph(
                currentUserId = user.uid,
                guestHostUid = guestHostUid,
                localThemeConfig = localThemeConfig,
                onUpdateLocalTheme = onUpdateLocalTheme,
                pendingInviteCode = pendingInviteCode,
                onConsumePendingInvite = onConsumePendingInvite,
                onEnterGuestHost = { adminUid ->
                    guestHostUid = if (adminUid == user.uid) null else adminUid
                },
                onExitGuestMode = { guestHostUid = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedNavGraph(
    currentUserId: String,
    guestHostUid: String? = null,
    localThemeConfig: AppThemeConfig = AppThemeConfig(),
    onUpdateLocalTheme: (AppThemeConfig) -> Unit = {},
    pendingInviteCode: String? = null,
    onConsumePendingInvite: () -> Unit = {},
    onEnterGuestHost: (String) -> Unit = {},
    onExitGuestMode: () -> Unit = {}
) {
    val navController = rememberNavController()
    val effectiveOwnerId = guestHostUid?.takeIf { it.isNotBlank() } ?: currentUserId
    val isGuestMode = guestHostUid != null && guestHostUid != currentUserId

    val viewModel: FutsalViewModel = viewModel(
        key = "${currentUserId}_${guestHostUid ?: "self"}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FutsalViewModel(
                    repository = FutsalRepository(db),
                    currentUserId = currentUserId,
                    adminStore = SharedPrefsAdminAccessStore(app, currentUserId),
                    dataOwnerId = effectiveOwnerId,
                    isGuestMode = isGuestMode
                )
            }
        }
    )

    val activeTournament by viewModel.activeTournament.collectAsStateWithLifecycle()
    val availableCategories by viewModel.availableCategories.collectAsStateWithLifecycle()
    val teamsState by viewModel.teamsState.collectAsStateWithLifecycle()
    val playersState by viewModel.playersState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val eventsState by viewModel.matchEventsState.collectAsStateWithLifecycle()
    val appBrandingState by viewModel.appBrandingState.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val resolvedAppLogo = appBrandingState?.appLogoBase64 ?: remember(context) { AppLogoCache.load(context) }
    val resolvedThemeConfig = appBrandingState?.resolvedThemeConfig() ?: localThemeConfig

    LaunchedEffect(appBrandingState, isGuestMode) {
        val remote = appBrandingState
        if (remote != null && !isGuestMode) {
            AppLogoCache.save(context, remote.appLogoBase64)
            if (remote.appName.isNotBlank()) {
                AppLogoCache.saveAppName(context, remote.appName)
            }
            onUpdateLocalTheme(remote.resolvedThemeConfig())
        }
    }

    val teams = (teamsState as? UiState.Success)?.data.orEmpty()
    val players = (playersState as? UiState.Success)?.data.orEmpty()
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()

    CopaFutsalTheme(themeConfig = resolvedThemeConfig) {
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD
        ) {
        composable(Routes.DASHBOARD) {
            MainDashboardScreen(
                viewModel = viewModel,
                pendingInviteInput = pendingInviteCode,
                onClearPendingInvite = onConsumePendingInvite,
                onEnterGuestHost = onEnterGuestHost,
                onExitGuestMode = onExitGuestMode,
                onOpenTeam = { teamId -> navController.navigate(Routes.teamDetail(teamId)) },
                onOpenMatch = { matchId -> navController.navigate(Routes.matchDetail(matchId)) },
                onOpenMatchSheet = { matchId -> navController.navigate(Routes.matchSheet(matchId)) }
            )
        }

        composable(
            route = Routes.TEAM_DETAIL,
            arguments = listOf(navArgument("teamId") { type = NavType.StringType })
        ) { backStackEntry ->
            val teamId = backStackEntry.arguments?.getString("teamId").orEmpty()
            val team = teams.firstOrNull { it.id == teamId }
            val teamPlayers = players.filter { it.teamId == teamId }
            val tournamentId = activeTournament?.id.orEmpty()
            val defaultMaxPlayers = activeTournament?.maxPlayersPerTeam?.toInt()?.coerceIn(5, 30) ?: 12
            val teamMaxPlayers = team?.maxPlayers?.toInt()?.coerceIn(5, 30) ?: defaultMaxPlayers
            val isTwoGroups = activeTournament?.resolvedFormat()?.isTwoGroups == true

            var showTeamAdminUnlock by remember { mutableStateOf(false) }

            TeamDetailScreen(
                team = team,
                players = teamPlayers,
                events = events,
                defaultMaxPlayers = defaultMaxPlayers,
                categories = availableCategories,
                isTwoGroups = isTwoGroups,
                isAdmin = isAdminUnlocked && !viewModel.isGuestSession,
                isGuestSession = viewModel.isGuestSession,
                onRequestAdminUnlock = { showTeamAdminUnlock = true },
                onBack = { navController.popBackStack() },
                onUpdateTeam = { name, shortName, coach, color, crestBase64, maxPlayers, category, group ->
                    if (tournamentId.isNotBlank()) {
                        viewModel.updateTeam(
                            tournamentId, teamId, name, shortName, coach, color, crestBase64, maxPlayers, category, group
                        )
                    }
                },
                onDeleteTeam = {
                    if (tournamentId.isNotBlank()) {
                        viewModel.deleteTeam(tournamentId, teamId)
                        navController.popBackStack()
                    }
                },
                onAddPlayer = { name, jersey, pos, cap, birthDate, nationalId ->
                    if (tournamentId.isNotBlank()) {
                        viewModel.createPlayer(
                            tournamentId, teamId, name, jersey, pos, cap, birthDate, nationalId, teamMaxPlayers
                        )
                    }
                },
                onUpdatePlayer = { playerId, name, jersey, pos, cap, birthDate, nationalId ->
                    if (tournamentId.isNotBlank()) {
                        viewModel.updatePlayer(
                            tournamentId, playerId, name, jersey, pos, cap, birthDate, nationalId
                        )
                    }
                },
                onDeletePlayer = { playerId ->
                    if (tournamentId.isNotBlank()) {
                        viewModel.deletePlayer(tournamentId, playerId)
                    }
                }
            )

            if (showTeamAdminUnlock && !viewModel.isGuestSession) {
                AdminUnlockDialog(
                    onDismiss = { showTeamAdminUnlock = false },
                    onVerifyPin = { pin ->
                        val ok = viewModel.unlockAdminMode(pin)
                        if (ok) showTeamAdminUnlock = false
                        ok
                    }
                )
            }
        }

        composable(
            route = Routes.MATCH_DETAIL,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getString("matchId").orEmpty()
            val match = matches.firstOrNull { it.id == matchId }
            val homeTeam = match?.let { m -> teams.firstOrNull { it.id == m.homeTeamId } }
            val awayTeam = match?.let { m -> teams.firstOrNull { it.id == m.awayTeamId } }
            val homePlayers = match?.let { m -> players.filter { it.teamId == m.homeTeamId } }.orEmpty()
            val awayPlayers = match?.let { m -> players.filter { it.teamId == m.awayTeamId } }.orEmpty()
            val matchEvents = events.filter { it.matchId == matchId }
            val tournamentId = activeTournament?.id.orEmpty()

            var showMatchAdminUnlock by remember { mutableStateOf(false) }

            MatchDetailScreen(
                match = match,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                homePlayers = homePlayers,
                awayPlayers = awayPlayers,
                matchEvents = matchEvents,
                isAdmin = isAdminUnlocked && !viewModel.isGuestSession,
                isGuestSession = viewModel.isGuestSession,
                onRequestAdminUnlock = { showMatchAdminUnlock = true },
                onBack = { navController.popBackStack() },
                onOpenSheetPreview = { navController.navigate(Routes.matchSheet(matchId)) },
                onUpdateSchedule = { matchday, stage, venue, referee, scheduledMillis, notes ->
                    if (tournamentId.isNotBlank()) {
                        viewModel.updateMatchSchedule(
                            tournamentId, matchId, matchday, stage, venue, referee, scheduledMillis, notes
                        )
                    }
                },
                onUpdateLiveState = { status, hg, ag, notes, msg ->
                    if (tournamentId.isNotBlank()) {
                        viewModel.updateMatchLiveState(
                            tournamentId, matchId, status, hg, ag, 0, 0, notes, msg
                        )
                    }
                },
                onAddEvent = { teamId, playerId, playerName, jersey, type, minute, ownGoal ->
                    if (tournamentId.isNotBlank() && match != null) {
                        viewModel.addMatchEvent(
                            tournamentId, match, teamId, playerId, playerName, jersey, type, minute, ownGoal
                        )
                    }
                },
                onDeleteEvent = { ev ->
                    if (tournamentId.isNotBlank() && match != null) {
                        viewModel.deleteMatchEvent(tournamentId, match, ev)
                    }
                },
                onDeleteMatch = {
                    if (tournamentId.isNotBlank()) {
                        viewModel.deleteMatch(tournamentId, matchId)
                        navController.popBackStack()
                    }
                }
            )

            if (showMatchAdminUnlock && !viewModel.isGuestSession) {
                AdminUnlockDialog(
                    onDismiss = { showMatchAdminUnlock = false },
                    onVerifyPin = { pin ->
                        val ok = viewModel.unlockAdminMode(pin)
                        if (ok) showMatchAdminUnlock = false
                        ok
                    }
                )
            }
        }

        composable(
            route = Routes.MATCH_SHEET,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getString("matchId").orEmpty()
            val match = matches.firstOrNull { it.id == matchId }
            val homeTeam = match?.let { m -> teams.firstOrNull { it.id == m.homeTeamId } }
            val awayTeam = match?.let { m -> teams.firstOrNull { it.id == m.awayTeamId } }
            val homePlayers = match?.let { m -> players.filter { it.teamId == m.homeTeamId } }.orEmpty()
            val awayPlayers = match?.let { m -> players.filter { it.teamId == m.awayTeamId } }.orEmpty()
            val matchEvents = events.filter { it.matchId == matchId }

            MatchSheetPreviewScreen(
                tournament = activeTournament,
                match = match,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                homePlayers = homePlayers,
                awayPlayers = awayPlayers,
                events = matchEvents,
                appLogoBase64 = resolvedAppLogo,
                onBack = { navController.popBackStack() },
                onFeedback = { msg -> viewModel.showMessage(msg) }
            )
        }
    }
    }
}
