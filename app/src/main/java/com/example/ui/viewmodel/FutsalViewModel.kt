package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAccessStore
import com.example.data.model.AppThemeConfig
import com.example.data.model.CardLeaderRow
import com.example.data.model.DEFAULT_TOURNAMENT_CATEGORY
import com.example.data.model.FutsalMatch
import com.example.data.model.GroupStandingsResult
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.data.model.StandingRow
import com.example.data.model.SuggestedSuspensionRow
import com.example.data.model.SuspendedPlayerRow
import com.example.data.model.Team
import com.example.data.model.TopScorerRow
import com.example.data.model.Tournament
import com.example.data.model.TournamentCalculator
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentStatus
import com.example.data.repository.FutsalRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class FutsalViewModel(
    private val repository: FutsalRepository,
    private val currentUserId: String,
    private val adminStore: AdminAccessStore? = null,
    private val dataOwnerId: String = currentUserId,
    isGuestMode: Boolean = false
) : ViewModel() {

    val isGuestSession: Boolean = isGuestMode || dataOwnerId != currentUserId

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    val selectedTournamentId: StateFlow<String?> = _selectedTournamentId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(!isGuestSession && !(adminStore?.isLocked() ?: false))
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _hasAdminPin = MutableStateFlow(adminStore?.hasPin() ?: false)
    val hasAdminPin: StateFlow<Boolean> = _hasAdminPin.asStateFlow()

    val appBrandingState: StateFlow<FutsalRepository.AppBranding?> =
        repository.observeAppBranding(dataOwnerId)
            .map<FutsalRepository.AppBranding, FutsalRepository.AppBranding?> { it }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    val appLogoState: StateFlow<String?> =
        appBrandingState
            .map { it?.appLogoBase64 }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        repository.observeTournaments(dataOwnerId)
            .toUiState("No se pudieron cargar los torneos.")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val activeTournament: StateFlow<Tournament?> = combine(
        tournamentsState,
        _selectedTournamentId
    ) { state, selectedId ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    private val activeTournamentIdFlow: Flow<String?> = activeTournament.map { it?.id }

    val teamsState: StateFlow<UiState<List<Team>>> = activeTournamentIdFlow
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeTeams(dataOwnerId, tid).toUiState("No se pudieron cargar los equipos.")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val playersState: StateFlow<UiState<List<Player>>> = activeTournamentIdFlow
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observePlayers(dataOwnerId, tid).toUiState("No se pudieron cargar los jugadores.")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val matchesState: StateFlow<UiState<List<FutsalMatch>>> = activeTournamentIdFlow
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeMatches(dataOwnerId, tid).toUiState("No se pudieron cargar los partidos.")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val matchEventsState: StateFlow<UiState<List<MatchEvent>>> = activeTournamentIdFlow
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeMatchEvents(dataOwnerId, tid).toUiState("No se pudieron cargar los eventos.")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedCategory = MutableStateFlow<String?>(null)

    val availableCategories: StateFlow<List<String>> = combine(
        activeTournament,
        teamsState
    ) { tournament, teamsUi ->
        val tCats = tournament?.resolvedCategories() ?: listOf(DEFAULT_TOURNAMENT_CATEGORY)
        val fallback = tCats.first()
        val teamCats = (teamsUi as? UiState.Success)?.data.orEmpty()
            .map { it.resolvedCategory(fallback) }
        (tCats + teamCats).distinct()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = listOf(DEFAULT_TOURNAMENT_CATEGORY)
    )

    val activeCategory: StateFlow<String> = combine(
        availableCategories,
        _selectedCategory
    ) { categories, selected ->
        if (selected != null && categories.any { it.equals(selected, ignoreCase = true) }) {
            categories.first { it.equals(selected, ignoreCase = true) }
        } else {
            categories.firstOrNull() ?: DEFAULT_TOURNAMENT_CATEGORY
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DEFAULT_TOURNAMENT_CATEGORY
    )

    val categoryTeams: StateFlow<List<Team>> = combine(
        activeTournament,
        teamsState,
        activeCategory
    ) { tournament, teamsUi, currentCat ->
        val fallback = tournament?.resolvedCategories()?.firstOrNull() ?: DEFAULT_TOURNAMENT_CATEGORY
        val allTeams = (teamsUi as? UiState.Success)?.data.orEmpty()
        allTeams.filter { it.resolvedCategory(fallback).equals(currentCat, ignoreCase = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val categoryPlayers: StateFlow<List<Player>> = combine(
        categoryTeams,
        playersState
    ) { catTeams, playersUi ->
        val teamIds = catTeams.mapTo(HashSet()) { it.id }
        val allPlayers = (playersUi as? UiState.Success)?.data.orEmpty()
        allPlayers.filter { it.teamId in teamIds }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val categoryMatches: StateFlow<List<FutsalMatch>> = combine(
        activeTournament,
        teamsState,
        matchesState,
        activeCategory
    ) { tournament, teamsUi, matchesUi, currentCat ->
        val fallback = tournament?.resolvedCategories()?.firstOrNull() ?: DEFAULT_TOURNAMENT_CATEGORY
        val teamById = (teamsUi as? UiState.Success)?.data.orEmpty().associateBy { it.id }
        val allMatches = (matchesUi as? UiState.Success)?.data.orEmpty()
        allMatches.filter { match ->
            val matchCat = match.category.trim().ifBlank {
                teamById[match.homeTeamId]?.resolvedCategory(fallback)
                    ?: teamById[match.awayTeamId]?.resolvedCategory(fallback)
                    ?: fallback
            }
            matchCat.equals(currentCat, ignoreCase = true)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val categoryEvents: StateFlow<List<MatchEvent>> = combine(
        categoryTeams,
        categoryMatches,
        matchEventsState
    ) { catTeams, catMatches, eventsUi ->
        val teamIds = catTeams.mapTo(HashSet()) { it.id }
        val matchIds = catMatches.mapTo(HashSet()) { it.id }
        val allEvents = (eventsUi as? UiState.Success)?.data.orEmpty()
        allEvents.filter { it.matchId in matchIds || it.teamId in teamIds }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val standings: StateFlow<List<StandingRow>> = combine(
        activeTournament,
        categoryTeams,
        categoryMatches
    ) { tournament, teams, matches ->
        val t = tournament ?: return@combine emptyList()
        TournamentCalculator.calculateStandings(t, teams, matches)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val groupStandings: StateFlow<GroupStandingsResult> = combine(
        activeTournament,
        categoryTeams,
        categoryMatches
    ) { tournament, teams, matches ->
        val t = tournament ?: return@combine GroupStandingsResult(emptyList(), emptyList(), emptyList())
        TournamentCalculator.calculateGroupStandings(t, teams, matches)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GroupStandingsResult(emptyList(), emptyList(), emptyList())
    )

    val topScorers: StateFlow<List<TopScorerRow>> = combine(
        categoryTeams,
        categoryPlayers,
        categoryEvents
    ) { teams, players, events ->
        TournamentCalculator.calculateTopScorers(teams, players, events)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val cardLeaders: StateFlow<List<CardLeaderRow>> = combine(
        categoryTeams,
        categoryPlayers,
        categoryEvents
    ) { teams, players, events ->
        TournamentCalculator.calculateCardLeaders(teams, players, events)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val suspendedPlayers: StateFlow<List<SuspendedPlayerRow>> = combine(
        categoryTeams,
        categoryPlayers
    ) { teams, players ->
        TournamentCalculator.calculateSuspendedPlayers(teams, players)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val suggestedSuspensions: StateFlow<List<SuggestedSuspensionRow>> = combine(
        categoryTeams,
        categoryPlayers,
        categoryEvents
    ) { teams, players, events ->
        TournamentCalculator.calculateSuggestedSuspensions(teams, players, events)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private fun <T> Flow<T>.toUiState(fallbackError: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }

    fun selectTournament(tournamentId: String) {
        _selectedTournamentId.value = tournamentId
        _selectedCategory.value = null
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category.trim()
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun lockAdminMode(newPin: String? = null): Boolean {
        if (isGuestSession) {
            _snackbarMessage.value = "Solo el administrador puede gestionar el bloqueo."
            return false
        }
        if (!newPin.isNullOrBlank()) {
            val clean = newPin.trim()
            if (clean.length !in 4..6 || !clean.all(Char::isDigit)) {
                _snackbarMessage.value = "El PIN de administrador debe tener 4 a 6 dígitos."
                return false
            }
            adminStore?.savePin(clean)
            _hasAdminPin.value = adminStore?.hasPin() ?: true
        } else if (adminStore != null && !adminStore.hasPin()) {
            _snackbarMessage.value = "Configura un PIN de administrador para bloquear la edición."
            return false
        }
        adminStore?.setLocked(true)
        _isAdminUnlocked.value = false
        _snackbarMessage.value = "Modo solo consulta activado. Solo el administrador puede subir datos y hacer cambios."
        return true
    }

    fun unlockAdminMode(pin: String): Boolean {
        if (isGuestSession) {
            _snackbarMessage.value = "Los invitados solo tienen acceso de lectura."
            return false
        }
        val ok = adminStore?.verifyPin(pin) ?: true
        if (ok) {
            adminStore?.setLocked(false)
            _isAdminUnlocked.value = true
            _snackbarMessage.value = "Modo Administrador activado"
        }
        return ok
    }

    fun clearAdminPin() {
        if (isGuestSession) return
        adminStore?.clearPin()
        _hasAdminPin.value = false
        _isAdminUnlocked.value = true
        _snackbarMessage.value = "PIN de administrador eliminado"
    }

    private fun ensureAdminUnlocked(actionMsg: String = "Solo el administrador puede subir datos y realizar cambios en la aplicación."): Boolean {
        if (isGuestSession || !_isAdminUnlocked.value) {
            _snackbarMessage.value = if (isGuestSession) {
                "Acceso de invitado (solo lectura). Solo el administrador puede subir datos o hacer cambios."
            } else {
                actionMsg
            }
            return false
        }
        return true
    }

    fun saveGuestInviteConfig(
        appName: String,
        enabled: Boolean,
        downloadUrl: String,
        regenerateCode: Boolean = false
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede configurar el enlace de invitados.")) return
        val existingCode = appBrandingState.value?.guestInviteCode.orEmpty()
        val msg = when {
            regenerateCode -> "Nuevo enlace de invitados generado"
            enabled -> "Enlace de acceso para invitados activado"
            else -> "Acceso de invitados desactivado"
        }
        launchBusy(msg) {
            repository.saveGuestInviteConfig(
                userId = currentUserId,
                appName = appName,
                enabled = enabled,
                currentInviteCode = existingCode,
                previousInviteCode = existingCode,
                downloadUrl = downloadUrl,
                regenerateCode = regenerateCode
            ).map { Unit }
        }
    }

    fun resolveGuestInvite(
        rawCodeOrLink: String,
        onResolved: (adminUid: String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.resolveGuestInvite(rawCodeOrLink)
                    .onSuccess { invite ->
                        onResolved(invite.adminUid)
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.localizedMessage ?: "No se pudo abrir la invitación."
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateAppBranding(appName: String, logoBase64: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede cambiar el nombre y logo de la aplicación.")) return
        val cleanName = appName.trim()
        if (cleanName.length !in 2..30) {
            _snackbarMessage.value = "El nombre de la aplicación debe tener entre 2 y 30 caracteres."
            return
        }
        launchBusy("Configuración de la aplicación actualizada") {
            repository.updateAppBranding(currentUserId, cleanName, logoBase64)
        }
    }

    fun updateAppLogo(logoBase64: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede cambiar el logo de la aplicación.")) return
        val msg = if (logoBase64.isBlank()) {
            "Logo predeterminado restaurado"
        } else {
            "Logo de la aplicación actualizado"
        }
        launchBusy(msg) {
            repository.updateAppLogo(currentUserId, logoBase64)
        }
    }

    fun updateAppTheme(themeConfig: AppThemeConfig) {
        if (!ensureAdminUnlocked("Solo el administrador puede modificar el fondo y los colores de la aplicación.")) return
        val clean = themeConfig.sanitized()
        launchBusy("Fondo y colores de la aplicación actualizados") {
            repository.updateAppTheme(currentUserId, clean)
        }
    }

    fun createTournament(
        name: String,
        season: String,
        venue: String,
        winPoints: Int,
        drawPoints: Int,
        lossPoints: Int,
        maxPlayersPerTeam: Int,
        categories: List<String> = listOf(DEFAULT_TOURNAMENT_CATEGORY),
        format: TournamentFormat = TournamentFormat.SINGLE_GROUP_1_ROUND
    ) {
        if (!ensureAdminUnlocked()) return
        launchBusy("Torneo creado correctamente") {
            val result = repository.createTournament(
                userId = currentUserId,
                name = name,
                season = season,
                venue = venue,
                winPoints = winPoints,
                drawPoints = drawPoints,
                lossPoints = lossPoints,
                maxPlayersPerTeam = maxPlayersPerTeam,
                categories = categories,
                format = format
            )
            result.onSuccess { newId ->
                _selectedTournamentId.value = newId
                _selectedCategory.value = categories.firstOrNull()
            }
            result.map { Unit }
        }
    }

    fun updateTournament(
        tournamentId: String,
        name: String,
        season: String,
        venue: String,
        maxPlayersPerTeam: Int,
        categories: List<String>,
        format: TournamentFormat,
        status: TournamentStatus
    ) {
        if (!ensureAdminUnlocked()) return
        launchBusy("Torneo actualizado") {
            repository.updateTournament(
                currentUserId, tournamentId, name, season, venue, maxPlayersPerTeam, categories, format, status
            )
        }
    }

    fun addCategoryToTournament(tournament: Tournament, categoryName: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede agregar categorías.")) return
        val clean = categoryName.trim().take(30)
        if (clean.isEmpty()) {
            _snackbarMessage.value = "Ingresa un nombre válido para la categoría."
            return
        }
        val existing = tournament.resolvedCategories()
        if (existing.any { it.equals(clean, ignoreCase = true) }) {
            val match = existing.first { it.equals(clean, ignoreCase = true) }
            _selectedCategory.value = match
            _snackbarMessage.value = "Categoría $match seleccionada"
            return
        }
        if (existing.size >= 15) {
            _snackbarMessage.value = "Máximo 15 categorías por torneo."
            return
        }
        val updated = existing + clean
        launchBusy("Categoría $clean agregada") {
            val res = repository.updateTournamentCategories(currentUserId, tournament.id, updated)
            res.onSuccess { _selectedCategory.value = clean }
            res
        }
    }

    fun updateTournamentCategories(tournament: Tournament, orderedCategories: List<String>) {
        if (!ensureAdminUnlocked("Solo el administrador puede ordenar categorías.")) return
        val cleaned = orderedCategories
            .map { it.trim().take(30) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(15)
        if (cleaned.isEmpty()) {
            _snackbarMessage.value = "Debe existir al menos una categoría."
            return
        }
        launchBusy("Categorías actualizadas") {
            val res = repository.updateTournamentCategories(currentUserId, tournament.id, cleaned)
            res.onSuccess {
                val currentSel = _selectedCategory.value
                if (currentSel != null && cleaned.none { it.equals(currentSel, ignoreCase = true) }) {
                    _selectedCategory.value = cleaned.firstOrNull()
                }
            }
            res
        }
    }

    fun deleteCategoryFromTournament(tournament: Tournament, categoryName: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede eliminar categorías.")) return
        val current = availableCategories.value
        val remaining = current.filterNot { it.equals(categoryName.trim(), ignoreCase = true) }
        if (remaining.isEmpty()) {
            _snackbarMessage.value = "El torneo debe conservar al menos una categoría."
            return
        }
        launchBusy("Categoría $categoryName eliminada") {
            val res = repository.deleteTournamentCategory(
                userId = currentUserId,
                tournamentId = tournament.id,
                categoryToDelete = categoryName,
                remainingCategories = remaining
            )
            res.onSuccess {
                if (_selectedCategory.value?.equals(categoryName.trim(), ignoreCase = true) == true) {
                    _selectedCategory.value = remaining.firstOrNull()
                }
            }
            res
        }
    }

    fun deleteTournament(tournamentId: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede eliminar torneos.")) return
        launchBusy("Torneo eliminado") {
            val res = repository.deleteTournament(currentUserId, tournamentId)
            if (res.isSuccess && _selectedTournamentId.value == tournamentId) {
                _selectedTournamentId.value = null
                _selectedCategory.value = null
            }
            res
        }
    }

    fun createTeam(
        tournamentId: String,
        name: String,
        shortName: String,
        coachName: String,
        colorHex: String,
        crestBase64: String,
        maxPlayers: Int,
        category: String = activeCategory.value,
        group: String = "A"
    ) {
        if (!ensureAdminUnlocked()) return
        launchBusy("Equipo registrado") {
            repository.createTeam(
                currentUserId, tournamentId, name, shortName, coachName, colorHex, crestBase64, maxPlayers, category, group
            ).map { Unit }
        }
    }

    fun updateTeam(
        tournamentId: String,
        teamId: String,
        name: String,
        shortName: String,
        coachName: String,
        colorHex: String,
        crestBase64: String,
        maxPlayers: Int,
        category: String = activeCategory.value,
        group: String = "A"
    ) {
        if (!ensureAdminUnlocked()) return
        launchBusy("Equipo actualizado") {
            repository.updateTeam(
                currentUserId, tournamentId, teamId, name, shortName, coachName, colorHex, crestBase64, maxPlayers, category, group
            )
        }
    }

    fun deleteTeam(tournamentId: String, teamId: String) {
        if (!ensureAdminUnlocked()) return
        launchBusy("Equipo eliminado") {
            repository.deleteTeam(currentUserId, tournamentId, teamId)
        }
    }

    fun createPlayer(
        tournamentId: String,
        teamId: String,
        name: String,
        jerseyNumber: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String,
        nationalId: String,
        maxPlayers: Int
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede cargar jugadores en las nóminas.")) return
        launchBusy("Jugador agregado") {
            repository.createPlayer(
                currentUserId, tournamentId, teamId, name, jerseyNumber, position, captain, birthDate, nationalId, maxPlayers
            ).map { Unit }
        }
    }

    fun updatePlayer(
        tournamentId: String,
        playerId: String,
        name: String,
        jerseyNumber: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String,
        nationalId: String
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede editar jugadores en las nóminas.")) return
        launchBusy("Jugador actualizado") {
            repository.updatePlayer(currentUserId, tournamentId, playerId, name, jerseyNumber, position, captain, birthDate, nationalId)
        }
    }

    fun updatePlayerSuspension(
        tournamentId: String,
        playerId: String,
        suspendedMatches: Int,
        reason: String
    ) {
        if (!ensureAdminUnlocked()) return
        val msg = if (suspendedMatches <= 0) {
            "Jugador habilitado nuevamente"
        } else {
            "Suspensión de $suspendedMatches ${if (suspendedMatches == 1) "partido" else "partidos"} registrada"
        }
        launchBusy(msg) {
            repository.updatePlayerSuspension(currentUserId, tournamentId, playerId, suspendedMatches, reason)
        }
    }

    fun deletePlayer(tournamentId: String, playerId: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede eliminar jugadores de las nóminas.")) return
        launchBusy("Jugador eliminado") {
            repository.deletePlayer(currentUserId, tournamentId, playerId)
        }
    }

    fun createMatch(
        tournamentId: String,
        matchday: Int,
        stageLabel: String,
        homeTeam: Team,
        awayTeam: Team,
        venue: String,
        refereeName: String,
        scheduledMillis: Long,
        category: String = activeCategory.value,
        group: String = "",
        phase: MatchPhase = MatchPhase.REGULAR
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede programar partidos y horarios.")) return
        launchBusy("Partido programado") {
            repository.createMatch(
                currentUserId, tournamentId, matchday, stageLabel,
                homeTeam, awayTeam, venue, refereeName, scheduledMillis, category, group, phase
            ).map { Unit }
        }
    }

    fun generateRoundRobin(
        tournament: Tournament,
        teams: List<Team>,
        category: String = activeCategory.value,
        doubleRound: Boolean = tournament.resolvedFormat().isDoubleRound,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60,
        daysBetweenMatchdays: Int = 7,
        venue: String = tournament.venue
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede generar el fixture.")) return
        val format = tournament.resolvedFormat()
        val seeds = TournamentCalculator.generateFormatSchedule(
            teams = teams,
            format = format,
            doubleRound = doubleRound,
            startMillis = startMillis,
            matchIntervalMinutes = matchIntervalMinutes,
            daysBetweenMatchdays = daysBetweenMatchdays
        )
        if (seeds.isEmpty()) {
            _snackbarMessage.value = if (format.isTwoGroups) {
                "Necesitas al menos 2 equipos en el Grupo A o en el Grupo B para generar partidos."
            } else {
                "Necesitas al menos 2 equipos para generar el fixture."
            }
            return
        }
        launchBusy("Fixture generado (${seeds.size} partidos)") {
            repository.generateRoundRobinMatches(currentUserId, tournament.id, venue, category, seeds).map { Unit }
        }
    }

    fun generateSemifinals(
        tournament: Tournament,
        category: String = activeCategory.value,
        groupStandingsResult: GroupStandingsResult,
        existingMatches: List<FutsalMatch>,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60,
        venue: String = tournament.venue
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede programar las semifinales.")) return
        val nextDay = ((existingMatches.maxOfOrNull { it.matchday } ?: 0L) + 1L).toInt().coerceIn(1, 100)
        val seeds = TournamentCalculator.generateSemifinalSeeds(
            groupStandings = groupStandingsResult,
            nextMatchday = nextDay,
            startMillis = startMillis,
            matchIntervalMinutes = matchIntervalMinutes
        )
        if (seeds.isEmpty()) {
            _snackbarMessage.value = "Se necesitan al menos 2 equipos en Grupo A y 2 en Grupo B para las semifinales."
            return
        }
        launchBusy("Semifinales programadas (1°A vs 2°B y 1°B vs 2°A)") {
            repository.generateRoundRobinMatches(currentUserId, tournament.id, venue, category, seeds).map { Unit }
        }
    }

    fun generateFinals(
        tournament: Tournament,
        category: String = activeCategory.value,
        teams: List<Team>,
        existingMatches: List<FutsalMatch>,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60,
        venue: String = tournament.venue
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede programar la final.")) return
        val nextDay = ((existingMatches.maxOfOrNull { it.matchday } ?: 0L) + 1L).toInt().coerceIn(1, 100)
        val seeds = TournamentCalculator.generateFinalSeeds(
            semifinalMatches = existingMatches,
            teamsById = teams.associateBy { it.id },
            nextMatchday = nextDay,
            startMillis = startMillis,
            matchIntervalMinutes = matchIntervalMinutes
        )
        if (seeds.isEmpty()) {
            _snackbarMessage.value = "Finaliza ambas semifinales con ganador definido para programar la Final."
            return
        }
        launchBusy("Final y 3er Puesto programados") {
            repository.generateRoundRobinMatches(currentUserId, tournament.id, venue, category, seeds).map { Unit }
        }
    }

    fun updateMatchSchedule(
        tournamentId: String,
        matchId: String,
        matchday: Int,
        stageLabel: String,
        venue: String,
        refereeName: String,
        scheduledMillis: Long,
        notes: String
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede modificar la fecha, hora y cancha.")) return
        launchBusy("Datos del partido guardados") {
            repository.updateMatchSchedule(
                currentUserId, tournamentId, matchId, matchday, stageLabel, venue, refereeName, scheduledMillis, notes
            )
        }
    }

    fun updateMatchLiveState(
        tournamentId: String,
        matchId: String,
        status: MatchStatus,
        homeGoals: Int,
        awayGoals: Int,
        homeFouls: Int,
        awayFouls: Int,
        notes: String,
        successMsg: String? = null
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede iniciar, modificar o finalizar partidos.")) return
        launchBusy(successMsg) {
            repository.updateMatchLiveState(
                currentUserId, tournamentId, matchId, status, homeGoals, awayGoals, homeFouls, awayFouls, notes
            )
        }
    }

    fun deleteMatch(tournamentId: String, matchId: String) {
        if (!ensureAdminUnlocked("Solo el administrador puede eliminar partidos.")) return
        launchBusy("Partido eliminado") {
            repository.deleteMatch(currentUserId, tournamentId, matchId)
        }
    }

    fun addMatchEvent(
        tournamentId: String,
        match: FutsalMatch,
        scoringTeamId: String,
        playerId: String,
        playerName: String,
        jerseyNumber: Int,
        eventType: MatchEventType,
        minute: Int,
        ownGoal: Boolean
    ) {
        if (!ensureAdminUnlocked("Solo el administrador puede subir goles, tarjetas o incidencias.")) return
        val label = if (eventType == MatchEventType.GOL) "¡Gol registrado!" else "${eventType.label} registrada"
        launchBusy(label) {
            repository.addMatchEventAndSyncScore(
                userId = currentUserId,
                tournamentId = tournamentId,
                match = match,
                scoringTeamId = scoringTeamId,
                playerId = playerId,
                playerName = playerName,
                jerseyNumber = jerseyNumber,
                eventType = eventType,
                minute = minute,
                ownGoal = ownGoal
            )
        }
    }

    fun deleteMatchEvent(tournamentId: String, match: FutsalMatch, event: MatchEvent) {
        if (!ensureAdminUnlocked("Solo el administrador puede eliminar incidencias del partido.")) return
        launchBusy("Incidencia eliminada") {
            repository.deleteMatchEventAndSyncScore(currentUserId, tournamentId, match, event)
        }
    }

    private fun launchBusy(successMessage: String?, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.onSuccess {
                    if (!successMessage.isNullOrBlank()) {
                        _snackbarMessage.value = successMessage
                    }
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Ocurrió un error inesperado."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "FutsalVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
