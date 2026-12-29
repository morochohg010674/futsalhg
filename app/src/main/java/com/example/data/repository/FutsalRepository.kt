package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppThemeConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.DEFAULT_TOURNAMENT_CATEGORY
import com.example.data.model.FutsalMatch
import com.example.data.model.GuestInvite
import com.example.data.model.GuestInviteLinks
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.data.model.ScheduledMatchSeed
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FutsalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedIn(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
    }

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Solo el administrador propietario puede realizar cambios." }
        }
        return uid
    }

    private fun guestInvitesCol() =
        db.collection("guestInvites")

    private fun userDoc(userId: String) =
        db.collection("users").document(userId)

    private fun tournamentsCol(userId: String) =
        userDoc(userId).collection("tournaments")

    private fun tournamentDoc(userId: String, tournamentId: String) =
        tournamentsCol(userId).document(tournamentId)

    private fun teamsCol(userId: String, tournamentId: String) =
        tournamentDoc(userId, tournamentId).collection("teams")

    private fun playersCol(userId: String, tournamentId: String) =
        tournamentDoc(userId, tournamentId).collection("players")

    private fun matchesCol(userId: String, tournamentId: String) =
        tournamentDoc(userId, tournamentId).collection("matches")

    private fun eventsCol(userId: String, tournamentId: String) =
        tournamentDoc(userId, tournamentId).collection("matchEvents")

    private fun <T> Flow<T>.handleFirestoreStreamError(userId: String, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser != null && userId.isNotBlank()) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    data class AppBranding(
        val appName: String = "FUTSALHG",
        val appLogoBase64: String = "",
        val guestAccessEnabled: Boolean = false,
        val guestInviteCode: String = "",
        val guestDownloadUrl: String = "",
        val themeMode: String = AppThemeMode.SYSTEM.name,
        val primaryColorHex: String = AppThemeConfig.DEFAULT_PRIMARY_HEX,
        val secondaryColorHex: String = AppThemeConfig.DEFAULT_SECONDARY_HEX,
        val backgroundColorHex: String = ""
    ) {
        fun resolvedThemeConfig(): AppThemeConfig = AppThemeConfig(
            themeMode = themeMode,
            primaryColorHex = primaryColorHex,
            secondaryColorHex = secondaryColorHex,
            backgroundColorHex = backgroundColorHex
        ).sanitized()
    }

    fun observeAppBranding(userId: String): Flow<AppBranding> = flow {
        requireSignedIn()
        val targetUid = userId.trim()
        require(targetUid.isNotBlank())
        val path = "users/$targetUid"
        emitAll(
            userDoc(targetUid)
                .snapshots()
                .map { snapshot ->
                    val rawName = snapshot.getString("appName").orEmpty().trim()
                    val resolvedName = if (
                        rawName.length in 2..30 &&
                        !rawName.equals("futsalhg sub 9", ignoreCase = true)
                    ) {
                        rawName
                    } else {
                        "FUTSALHG"
                    }
                    val themeConfig = AppThemeConfig(
                        themeMode = snapshot.getString("themeMode").orEmpty(),
                        primaryColorHex = snapshot.getString("primaryColorHex").orEmpty(),
                        secondaryColorHex = snapshot.getString("secondaryColorHex").orEmpty(),
                        backgroundColorHex = snapshot.getString("backgroundColorHex").orEmpty()
                    ).sanitized()
                    AppBranding(
                        appName = resolvedName,
                        appLogoBase64 = snapshot.getString("appLogoBase64").orEmpty(),
                        guestAccessEnabled = snapshot.getBoolean("guestAccessEnabled") ?: false,
                        guestInviteCode = snapshot.getString("guestInviteCode").orEmpty(),
                        guestDownloadUrl = snapshot.getString("guestDownloadUrl").orEmpty(),
                        themeMode = themeConfig.themeMode,
                        primaryColorHex = themeConfig.primaryColorHex,
                        secondaryColorHex = themeConfig.secondaryColorHex,
                        backgroundColorHex = themeConfig.backgroundColorHex
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(AppBranding())
                }
        )
    }

    fun observeAppLogo(userId: String): Flow<String> =
        observeAppBranding(userId).map { it.appLogoBase64 }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = java.security.SecureRandom()
        return buildString {
            append("FHG")
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    suspend fun saveGuestInviteConfig(
        userId: String,
        appName: String,
        enabled: Boolean,
        currentInviteCode: String,
        previousInviteCode: String,
        downloadUrl: String,
        regenerateCode: Boolean = false
    ): Result<GuestInvite> {
        val uid = requireUserId(userId)
        val cleanName = appName.trim().ifBlank { "FUTSALHG" }.take(30)
        val cleanUrl = downloadUrl.trim()
        val code = if (regenerateCode || currentInviteCode.isBlank()) {
            generateInviteCode()
        } else {
            currentInviteCode.trim().uppercase()
        }
        val path = "guestInvites/$code"
        return try {
            require(cleanName.length in 2..30) {
                "El nombre de la aplicación debe tener entre 2 y 30 caracteres."
            }
            require(cleanUrl.length <= 300) {
                "El enlace de descarga no puede superar los 300 caracteres."
            }
            require(cleanUrl.isEmpty() || cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "El enlace de descarga debe iniciar con https:// o http://"
            }
            require(code.matches(Regex("^[A-Za-z0-9_\\-]{4,32}$"))) {
                "Código de invitación inválido."
            }

            val userRef = userDoc(uid)
            val userSnap = userRef.get().await()
            val inviteRef = guestInvitesCol().document(code)
            val inviteSnap = inviteRef.get().await()

            val batch = db.batch()
            if (userSnap.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "guestAccessEnabled" to enabled,
                        "guestInviteCode" to code,
                        "guestDownloadUrl" to cleanUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "appName" to cleanName,
                        "appLogoBase64" to "",
                        "guestAccessEnabled" to enabled,
                        "guestInviteCode" to code,
                        "guestDownloadUrl" to cleanUrl,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (inviteSnap.exists()) {
                batch.update(
                    inviteRef,
                    mapOf(
                        "appName" to cleanName,
                        "downloadUrl" to cleanUrl,
                        "active" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    inviteRef,
                    mapOf(
                        "adminUid" to uid,
                        "inviteCode" to code,
                        "appName" to cleanName,
                        "downloadUrl" to cleanUrl,
                        "active" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val oldCode = previousInviteCode.trim().uppercase()
            if (oldCode.isNotBlank() && oldCode != code) {
                batch.delete(guestInvitesCol().document(oldCode))
            }

            batch.commit().await()
            Result.success(
                GuestInvite(
                    id = code,
                    adminUid = uid,
                    inviteCode = code,
                    appName = cleanName,
                    downloadUrl = cleanUrl,
                    active = enabled
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveGuestInvite(rawCodeOrLink: String): Result<GuestInvite> {
        val code = GuestInviteLinks.extractInviteCode(rawCodeOrLink)
        val path = "guestInvites/$code"
        return try {
            requireSignedIn()
            require(code.matches(Regex("^[A-Za-z0-9_\\-]{4,32}$"))) {
                "Ingresa un código o enlace de invitación válido."
            }
            val snap = guestInvitesCol().document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No se encontró ninguna invitación con el código $code."))
            }
            val invite = snap.toObject(GuestInvite::class.java)
                ?: return Result.failure(IllegalStateException("Invitación inválida."))
            if (!invite.active || invite.adminUid.isBlank()) {
                return Result.failure(IllegalStateException("Este enlace de invitados fue desactivado por el administrador."))
            }
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppBranding(
        userId: String,
        appName: String,
        logoBase64: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = appName.trim().ifBlank { "FUTSALHG" }
            require(cleanName.length in 2..30) {
                "El nombre de la aplicación debe tener entre 2 y 30 caracteres."
            }
            require(logoBase64.length <= 100_000) { "El logo es demasiado pesado." }
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "appName" to cleanName,
                        "appLogoBase64" to logoBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "appName" to cleanName,
                        "appLogoBase64" to logoBase64,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppLogo(userId: String, logoBase64: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            require(logoBase64.length <= 100_000) { "El logo es demasiado pesado." }
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "appLogoBase64" to logoBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "appName" to "FUTSALHG",
                        "appLogoBase64" to logoBase64,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppTheme(
        userId: String,
        themeConfig: AppThemeConfig
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val clean = themeConfig.sanitized()
            require(AppThemeConfig.isValidHex(clean.primaryColorHex)) {
                "Color principal inválido."
            }
            require(AppThemeConfig.isValidHex(clean.secondaryColorHex)) {
                "Color secundario inválido."
            }
            require(clean.backgroundColorHex.isEmpty() || AppThemeConfig.isValidHex(clean.backgroundColorHex)) {
                "Color de fondo inválido."
            }
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "themeMode" to clean.themeMode,
                        "primaryColorHex" to clean.primaryColorHex,
                        "secondaryColorHex" to clean.secondaryColorHex,
                        "backgroundColorHex" to clean.backgroundColorHex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "appName" to "FUTSALHG",
                        "appLogoBase64" to "",
                        "themeMode" to clean.themeMode,
                        "primaryColorHex" to clean.primaryColorHex,
                        "secondaryColorHex" to clean.secondaryColorHex,
                        "backgroundColorHex" to clean.backgroundColorHex,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeTournaments(userId: String): Flow<List<Tournament>> = flow {
        requireSignedIn()
        val uid = userId.trim()
        require(uid.isNotBlank())
        val path = "users/$uid/tournaments"
        emitAll(
            tournamentsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Tournament::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreStreamError(uid, path)
        )
    }

    fun observeTeams(userId: String, tournamentId: String): Flow<List<Team>> = flow {
        requireSignedIn()
        val uid = userId.trim()
        require(uid.isNotBlank())
        if (tournamentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tournaments/$tournamentId/teams"
        emitAll(
            teamsCol(uid, tournamentId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Team::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .handleFirestoreStreamError(uid, path)
        )
    }

    fun observePlayers(userId: String, tournamentId: String): Flow<List<Player>> = flow {
        requireSignedIn()
        val uid = userId.trim()
        require(uid.isNotBlank())
        if (tournamentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tournaments/$tournamentId/players"
        emitAll(
            playersCol(uid, tournamentId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Player::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.jerseyNumber }
                }
                .handleFirestoreStreamError(uid, path)
        )
    }

    fun observeMatches(userId: String, tournamentId: String): Flow<List<FutsalMatch>> = flow {
        requireSignedIn()
        val uid = userId.trim()
        require(uid.isNotBlank())
        if (tournamentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tournaments/$tournamentId/matches"
        emitAll(
            matchesCol(uid, tournamentId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FutsalMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<FutsalMatch> { it.matchday }.thenBy { it.scheduledMillis })
                }
                .handleFirestoreStreamError(uid, path)
        )
    }

    fun observeMatchEvents(userId: String, tournamentId: String): Flow<List<MatchEvent>> = flow {
        requireSignedIn()
        val uid = userId.trim()
        require(uid.isNotBlank())
        if (tournamentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tournaments/$tournamentId/matchEvents"
        emitAll(
            eventsCol(uid, tournamentId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.minute }
                }
                .handleFirestoreStreamError(uid, path)
        )
    }

    private fun sanitizeCategories(rawCategories: List<String>): List<String> {
        val cleaned = rawCategories
            .map { it.trim().take(30) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(15)
        return cleaned.ifEmpty { listOf(DEFAULT_TOURNAMENT_CATEGORY) }
    }

    private fun sanitizeCategoryLabel(rawCategory: String): String =
        rawCategory.trim().take(30).ifBlank { DEFAULT_TOURNAMENT_CATEGORY }

    private fun sanitizeGroupLabel(rawGroup: String): String =
        if (rawGroup.trim().equals("B", ignoreCase = true)) "B" else "A"

    suspend fun createTournament(
        userId: String,
        name: String,
        season: String,
        venue: String,
        winPoints: Int = 3,
        drawPoints: Int = 1,
        lossPoints: Int = 0,
        maxPlayersPerTeam: Int = 12,
        categories: List<String> = listOf(DEFAULT_TOURNAMENT_CATEGORY),
        format: TournamentFormat = TournamentFormat.SINGLE_GROUP_1_ROUND
    ): Result<String> {
        var path = "users/$userId/tournaments"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanSeason = season.trim()
            val cleanVenue = venue.trim()
            val cleanCategories = sanitizeCategories(categories)
            require(cleanName.length in 2..80) { "El nombre debe tener entre 2 y 80 caracteres." }
            require(cleanSeason.length in 1..30) { "La temporada debe tener entre 1 y 30 caracteres." }
            require(cleanVenue.length <= 100) { "La sede no puede superar 100 caracteres." }
            require(winPoints in 1..10 && drawPoints in 0..5 && lossPoints in 0..5) {
                "Puntaje fuera de rango permitido."
            }
            require(maxPlayersPerTeam in 5..30) {
                "El máximo de jugadores por equipo debe estar entre 5 y 30."
            }

            val docRef = tournamentsCol(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "season" to cleanSeason,
                "venue" to cleanVenue,
                "winPoints" to winPoints.toLong(),
                "drawPoints" to drawPoints.toLong(),
                "lossPoints" to lossPoints.toLong(),
                "maxPlayersPerTeam" to maxPlayersPerTeam.toLong(),
                "categories" to cleanCategories,
                "format" to format.name,
                "status" to TournamentStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournament(
        userId: String,
        tournamentId: String,
        name: String,
        season: String,
        venue: String,
        maxPlayersPerTeam: Int,
        categories: List<String>,
        format: TournamentFormat,
        status: TournamentStatus
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanSeason = season.trim()
            val cleanVenue = venue.trim()
            val cleanCategories = sanitizeCategories(categories)
            require(tournamentId.isNotBlank())
            require(cleanName.length in 2..80) { "El nombre debe tener entre 2 y 80 caracteres." }
            require(cleanSeason.length in 1..30) { "La temporada debe tener entre 1 y 30 caracteres." }
            require(cleanVenue.length <= 100) { "La sede no puede superar 100 caracteres." }
            require(maxPlayersPerTeam in 5..30) {
                "El máximo de jugadores por equipo debe estar entre 5 y 30."
            }

            tournamentDoc(uid, tournamentId).update(
                mapOf(
                    "name" to cleanName,
                    "season" to cleanSeason,
                    "venue" to cleanVenue,
                    "maxPlayersPerTeam" to maxPlayersPerTeam.toLong(),
                    "categories" to cleanCategories,
                    "format" to format.name,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentCategories(
        userId: String,
        tournamentId: String,
        categories: List<String>
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId"
        return try {
            val uid = requireUserId(userId)
            require(tournamentId.isNotBlank())
            val cleanCategories = sanitizeCategories(categories)
            tournamentDoc(uid, tournamentId).update(
                mapOf(
                    "categories" to cleanCategories,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournamentCategory(
        userId: String,
        tournamentId: String,
        categoryToDelete: String,
        remainingCategories: List<String>
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId"
        return try {
            val uid = requireUserId(userId)
            require(tournamentId.isNotBlank())
            val cleanTarget = categoryToDelete.trim()
            val cleanRemaining = sanitizeCategories(remainingCategories)
            require(cleanRemaining.isNotEmpty()) {
                "El torneo debe conservar al menos una categoría."
            }

            val teamsSnap = teamsCol(uid, tournamentId).get().await()
            val teamIdsToDelete = teamsSnap.documents
                .filter { doc ->
                    val cat = doc.getString("category").orEmpty().trim()
                    cat.equals(cleanTarget, ignoreCase = true)
                }
                .map { it.id }
                .toSet()

            val matchesSnap = matchesCol(uid, tournamentId).get().await()
            val matchIdsToDelete = matchesSnap.documents
                .filter { doc ->
                    val cat = doc.getString("category").orEmpty().trim()
                    val homeId = doc.getString("homeTeamId").orEmpty()
                    val awayId = doc.getString("awayTeamId").orEmpty()
                    cat.equals(cleanTarget, ignoreCase = true) ||
                        homeId in teamIdsToDelete ||
                        awayId in teamIdsToDelete
                }
                .map { it.id }
                .toSet()

            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            if (teamIdsToDelete.isNotEmpty() || matchIdsToDelete.isNotEmpty()) {
                val eventsSnap = eventsCol(uid, tournamentId).get().await()
                eventsSnap.documents.forEach { doc ->
                    val mid = doc.getString("matchId").orEmpty()
                    val tid = doc.getString("teamId").orEmpty()
                    if (mid in matchIdsToDelete || tid in teamIdsToDelete) {
                        refsToDelete.add(doc.reference)
                    }
                }
                val playersSnap = playersCol(uid, tournamentId).get().await()
                playersSnap.documents.forEach { doc ->
                    if (doc.getString("teamId").orEmpty() in teamIdsToDelete) {
                        refsToDelete.add(doc.reference)
                    }
                }
                matchesSnap.documents.forEach { doc ->
                    if (doc.id in matchIdsToDelete) refsToDelete.add(doc.reference)
                }
                teamsSnap.documents.forEach { doc ->
                    if (doc.id in teamIdsToDelete) refsToDelete.add(doc.reference)
                }
            }

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            tournamentDoc(uid, tournamentId).update(
                mapOf(
                    "categories" to cleanRemaining,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(userId: String, tournamentId: String): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId"
        return try {
            val uid = requireUserId(userId)
            require(tournamentId.isNotBlank())

            // Delete subcollections first (events, matches, players, teams) then tournament
            val subRefs = listOf(
                eventsCol(uid, tournamentId),
                matchesCol(uid, tournamentId),
                playersCol(uid, tournamentId),
                teamsCol(uid, tournamentId)
            )
            val allDocRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            for (col in subRefs) {
                val snap = col.get().await()
                allDocRefs.addAll(snap.documents.map { it.reference })
            }
            allDocRefs.add(tournamentDoc(uid, tournamentId))

            allDocRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createTeam(
        userId: String,
        tournamentId: String,
        name: String,
        shortName: String,
        coachName: String,
        colorHex: String,
        crestBase64: String = "",
        maxPlayers: Int = 12,
        category: String = DEFAULT_TOURNAMENT_CATEGORY,
        group: String = "A"
    ): Result<String> {
        var path = "users/$userId/tournaments/$tournamentId/teams"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanShort = shortName.trim().uppercase()
            val cleanCoach = coachName.trim()
            val cleanCategory = sanitizeCategoryLabel(category)
            val cleanGroup = sanitizeGroupLabel(group)
            require(tournamentId.isNotBlank())
            require(cleanName.length in 2..60) { "El nombre del equipo debe tener entre 2 y 60 caracteres." }
            require(cleanShort.length in 2..5) { "La sigla debe tener entre 2 y 5 caracteres." }
            require(cleanCoach.length <= 60) { "El nombre del DT no puede superar 60 caracteres." }
            require(Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) { "Color inválido." }
            require(crestBase64.length <= 100_000) { "El escudo es demasiado pesado." }
            require(maxPlayers in 5..30) { "El máximo de jugadores debe estar entre 5 y 30." }

            val docRef = teamsCol(uid, tournamentId).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "tournamentId" to tournamentId,
                    "name" to cleanName,
                    "shortName" to cleanShort,
                    "coachName" to cleanCoach,
                    "colorHex" to colorHex,
                    "crestBase64" to crestBase64,
                    "maxPlayers" to maxPlayers.toLong(),
                    "category" to cleanCategory,
                    "group" to cleanGroup,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTeam(
        userId: String,
        tournamentId: String,
        teamId: String,
        name: String,
        shortName: String,
        coachName: String,
        colorHex: String,
        crestBase64: String = "",
        maxPlayers: Int = 12,
        category: String = DEFAULT_TOURNAMENT_CATEGORY,
        group: String = "A"
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/teams/$teamId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanShort = shortName.trim().uppercase()
            val cleanCoach = coachName.trim()
            val cleanCategory = sanitizeCategoryLabel(category)
            val cleanGroup = sanitizeGroupLabel(group)
            require(teamId.isNotBlank() && tournamentId.isNotBlank())
            require(cleanName.length in 2..60) { "El nombre del equipo debe tener entre 2 y 60 caracteres." }
            require(cleanShort.length in 2..5) { "La sigla debe tener entre 2 y 5 caracteres." }
            require(cleanCoach.length <= 60)
            require(Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex))
            require(crestBase64.length <= 100_000) { "El escudo es demasiado pesado." }
            require(maxPlayers in 5..30) { "El máximo de jugadores debe estar entre 5 y 30." }

            teamsCol(uid, tournamentId).document(teamId).update(
                mapOf(
                    "name" to cleanName,
                    "shortName" to cleanShort,
                    "coachName" to cleanCoach,
                    "colorHex" to colorHex,
                    "crestBase64" to crestBase64,
                    "maxPlayers" to maxPlayers.toLong(),
                    "category" to cleanCategory,
                    "group" to cleanGroup,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeam(userId: String, tournamentId: String, teamId: String): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/teams/$teamId"
        return try {
            val uid = requireUserId(userId)
            val playersSnap = playersCol(uid, tournamentId)
                .whereEqualTo("teamId", teamId)
                .get()
                .await()
            val refs = playersSnap.documents.map { it.reference } + teamsCol(uid, tournamentId).document(teamId)
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createPlayer(
        userId: String,
        tournamentId: String,
        teamId: String,
        name: String,
        jerseyNumber: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String = "",
        nationalId: String = "",
        maxPlayers: Int = 12
    ): Result<String> {
        var path = "users/$userId/tournaments/$tournamentId/players"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanBirthDate = birthDate.trim()
            val cleanNationalId = nationalId.trim()
            require(tournamentId.isNotBlank() && teamId.isNotBlank())
            require(cleanName.length in 2..60) { "El nombre debe tener entre 2 y 60 caracteres." }
            require(jerseyNumber in 1..99) { "El dorsal debe estar entre 1 y 99." }
            require(cleanBirthDate.length <= 15) { "Fecha de nacimiento inválida." }
            require(cleanNationalId.length <= 25) { "Número de cédula inválido." }

            val existingPlayers = playersCol(uid, tournamentId)
                .whereEqualTo("teamId", teamId)
                .get()
                .await()
            require(existingPlayers.size() < maxPlayers) {
                "El equipo ya alcanzó el máximo permitido de $maxPlayers jugadores."
            }

            val docRef = playersCol(uid, tournamentId).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "tournamentId" to tournamentId,
                    "teamId" to teamId,
                    "name" to cleanName,
                    "jerseyNumber" to jerseyNumber.toLong(),
                    "position" to position.name,
                    "captain" to captain,
                    "birthDate" to cleanBirthDate,
                    "nationalId" to cleanNationalId,
                    "suspendedMatches" to 0L,
                    "suspensionReason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayer(
        userId: String,
        tournamentId: String,
        playerId: String,
        name: String,
        jerseyNumber: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String = "",
        nationalId: String = ""
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/players/$playerId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanBirthDate = birthDate.trim()
            val cleanNationalId = nationalId.trim()
            require(playerId.isNotBlank() && tournamentId.isNotBlank())
            require(cleanName.length in 2..60) { "El nombre debe tener entre 2 y 60 caracteres." }
            require(jerseyNumber in 1..99) { "El dorsal debe estar entre 1 y 99." }
            require(cleanBirthDate.length <= 15) { "Fecha de nacimiento inválida." }
            require(cleanNationalId.length <= 25) { "Número de cédula inválido." }

            playersCol(uid, tournamentId).document(playerId).update(
                mapOf(
                    "name" to cleanName,
                    "jerseyNumber" to jerseyNumber.toLong(),
                    "position" to position.name,
                    "captain" to captain,
                    "birthDate" to cleanBirthDate,
                    "nationalId" to cleanNationalId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerSuspension(
        userId: String,
        tournamentId: String,
        playerId: String,
        suspendedMatches: Int,
        reason: String
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/players/$playerId"
        return try {
            val uid = requireUserId(userId)
            require(playerId.isNotBlank() && tournamentId.isNotBlank())
            require(suspendedMatches in 0..20) { "Las fechas de suspensión deben estar entre 0 y 20." }
            val cleanReason = if (suspendedMatches == 0) "" else reason.trim().take(80)

            playersCol(uid, tournamentId).document(playerId).update(
                mapOf(
                    "suspendedMatches" to suspendedMatches.toLong(),
                    "suspensionReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlayer(userId: String, tournamentId: String, playerId: String): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/players/$playerId"
        return try {
            val uid = requireUserId(userId)
            playersCol(uid, tournamentId).document(playerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createMatch(
        userId: String,
        tournamentId: String,
        matchday: Int,
        stageLabel: String,
        homeTeam: Team,
        awayTeam: Team,
        venue: String,
        refereeName: String,
        scheduledMillis: Long,
        category: String = homeTeam.resolvedCategory(),
        group: String = "",
        phase: MatchPhase = MatchPhase.REGULAR
    ): Result<String> {
        var path = "users/$userId/tournaments/$tournamentId/matches"
        return try {
            val uid = requireUserId(userId)
            require(homeTeam.id != awayTeam.id) { "Local y visitante deben ser equipos distintos." }
            val cleanStage = stageLabel.trim().ifBlank { "Jornada $matchday" }
            val cleanVenue = venue.trim()
            val cleanRef = refereeName.trim()
            val cleanCategory = sanitizeCategoryLabel(category)
            val cleanGroup = when (group.trim().uppercase()) {
                "A" -> "A"
                "B" -> "B"
                else -> ""
            }
            require(matchday in 1..100) { "Jornada debe estar entre 1 y 100." }
            require(cleanStage.length in 1..40)
            require(cleanVenue.length <= 100)
            require(cleanRef.length <= 60)

            val docRef = matchesCol(uid, tournamentId).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "tournamentId" to tournamentId,
                    "matchday" to matchday.toLong(),
                    "stageLabel" to cleanStage,
                    "category" to cleanCategory,
                    "group" to cleanGroup,
                    "phase" to phase.name,
                    "homeTeamId" to homeTeam.id,
                    "awayTeamId" to awayTeam.id,
                    "homeTeamName" to homeTeam.name.take(60),
                    "awayTeamName" to awayTeam.name.take(60),
                    "venue" to cleanVenue,
                    "refereeName" to cleanRef,
                    "scheduledMillis" to scheduledMillis.coerceAtLeast(0L),
                    "status" to MatchStatus.PROGRAMADO.name,
                    "homeGoals" to 0L,
                    "awayGoals" to 0L,
                    "homeFouls" to 0L,
                    "awayFouls" to 0L,
                    "notes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun generateRoundRobinMatches(
        userId: String,
        tournamentId: String,
        venue: String,
        category: String,
        seeds: List<ScheduledMatchSeed>
    ): Result<Int> {
        val path = "users/$userId/tournaments/$tournamentId/matches"
        return try {
            val uid = requireUserId(userId)
            require(seeds.isNotEmpty()) { "Se necesitan al menos 2 equipos para generar el fixture." }
            val cleanVenue = venue.trim().take(100)
            val cleanCategory = sanitizeCategoryLabel(category)

            seeds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                for (seed in chunk) {
                    val cleanSeedGroup = when (seed.group.trim().uppercase()) {
                        "A" -> "A"
                        "B" -> "B"
                        else -> ""
                    }
                    val docRef = matchesCol(uid, tournamentId).document()
                    batch.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "tournamentId" to tournamentId,
                            "matchday" to seed.matchday.toLong(),
                            "stageLabel" to seed.stageLabel.take(40),
                            "category" to cleanCategory,
                            "group" to cleanSeedGroup,
                            "phase" to seed.phase.name,
                            "homeTeamId" to seed.homeTeam.id,
                            "awayTeamId" to seed.awayTeam.id,
                            "homeTeamName" to seed.homeTeam.name.take(60),
                            "awayTeamName" to seed.awayTeam.name.take(60),
                            "venue" to cleanVenue,
                            "refereeName" to "",
                            "scheduledMillis" to seed.scheduledMillis.coerceAtLeast(0L),
                            "status" to MatchStatus.PROGRAMADO.name,
                            "homeGoals" to 0L,
                            "awayGoals" to 0L,
                            "homeFouls" to 0L,
                            "awayFouls" to 0L,
                            "notes" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(seeds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchSchedule(
        userId: String,
        tournamentId: String,
        matchId: String,
        matchday: Int,
        stageLabel: String,
        venue: String,
        refereeName: String,
        scheduledMillis: Long,
        notes: String
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/matches/$matchId"
        return try {
            val uid = requireUserId(userId)
            matchesCol(uid, tournamentId).document(matchId).update(
                mapOf(
                    "matchday" to matchday.coerceIn(1, 100).toLong(),
                    "stageLabel" to stageLabel.trim().ifBlank { "Jornada $matchday" }.take(40),
                    "venue" to venue.trim().take(100),
                    "refereeName" to refereeName.trim().take(60),
                    "scheduledMillis" to scheduledMillis.coerceAtLeast(0L),
                    "notes" to notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchLiveState(
        userId: String,
        tournamentId: String,
        matchId: String,
        status: MatchStatus,
        homeGoals: Int,
        awayGoals: Int,
        homeFouls: Int,
        awayFouls: Int,
        notes: String
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/matches/$matchId"
        return try {
            val uid = requireUserId(userId)
            matchesCol(uid, tournamentId).document(matchId).update(
                mapOf(
                    "status" to status.name,
                    "homeGoals" to homeGoals.coerceIn(0, 99).toLong(),
                    "awayGoals" to awayGoals.coerceIn(0, 99).toLong(),
                    "homeFouls" to homeFouls.coerceIn(0, 99).toLong(),
                    "awayFouls" to awayFouls.coerceIn(0, 99).toLong(),
                    "notes" to notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(userId: String, tournamentId: String, matchId: String): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/matches/$matchId"
        return try {
            val uid = requireUserId(userId)
            val eventDocs = eventsCol(uid, tournamentId)
                .whereEqualTo("matchId", matchId)
                .get()
                .await()
            val batch = db.batch()
            eventDocs.documents.forEach { batch.delete(it.reference) }
            batch.delete(matchesCol(uid, tournamentId).document(matchId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addMatchEventAndSyncScore(
        userId: String,
        tournamentId: String,
        match: FutsalMatch,
        scoringTeamId: String,
        playerId: String,
        playerName: String,
        jerseyNumber: Int,
        eventType: MatchEventType,
        minute: Int,
        ownGoal: Boolean
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/matchEvents"
        return try {
            val uid = requireUserId(userId)
            require(MatchStatus.fromRaw(match.status) != MatchStatus.FINALIZADO) {
                "El partido ya está finalizado."
            }
            val cleanPlayerName = playerName.trim().ifBlank { "Jugador" }.take(60)
            val cleanMinute = minute.coerceIn(0, 90).toLong()
            val cleanJersey = jerseyNumber.coerceIn(0, 99).toLong()

            val batch = db.batch()
            val eventRef = eventsCol(uid, tournamentId).document()
            batch.set(
                eventRef,
                mapOf(
                    "userId" to uid,
                    "tournamentId" to tournamentId,
                    "matchId" to match.id,
                    "teamId" to scoringTeamId,
                    "playerId" to playerId.ifBlank { "UNASSIGNED" },
                    "playerName" to cleanPlayerName,
                    "jerseyNumber" to cleanJersey,
                    "eventType" to eventType.name,
                    "minute" to cleanMinute,
                    "ownGoal" to ownGoal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val matchRef = matchesCol(uid, tournamentId).document(match.id)
            if (eventType == MatchEventType.GOL) {
                val isHome = scoringTeamId == match.homeTeamId
                val nextStatus = if (MatchStatus.fromRaw(match.status) == MatchStatus.PROGRAMADO) {
                    MatchStatus.EN_JUEGO.name
                } else {
                    match.status
                }
                val newHomeGoals = if (isHome) (match.homeGoals + 1).coerceAtMost(99L) else match.homeGoals
                val newAwayGoals = if (!isHome) (match.awayGoals + 1).coerceAtMost(99L) else match.awayGoals
                batch.update(
                    matchRef,
                    mapOf(
                        "status" to nextStatus,
                        "homeGoals" to newHomeGoals,
                        "awayGoals" to newAwayGoals,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (MatchStatus.fromRaw(match.status) == MatchStatus.PROGRAMADO) {
                batch.update(
                    matchRef,
                    mapOf(
                        "status" to MatchStatus.EN_JUEGO.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatchEventAndSyncScore(
        userId: String,
        tournamentId: String,
        match: FutsalMatch,
        event: MatchEvent
    ): Result<Unit> {
        val path = "users/$userId/tournaments/$tournamentId/matchEvents/${event.id}"
        return try {
            val uid = requireUserId(userId)
            require(MatchStatus.fromRaw(match.status) != MatchStatus.FINALIZADO) {
                "No se pueden modificar eventos de un partido finalizado."
            }
            val batch = db.batch()
            batch.delete(eventsCol(uid, tournamentId).document(event.id))

            if (MatchEventType.fromRaw(event.eventType) == MatchEventType.GOL) {
                val isHome = event.teamId == match.homeTeamId
                val newHomeGoals = if (isHome) (match.homeGoals - 1).coerceAtLeast(0L) else match.homeGoals
                val newAwayGoals = if (!isHome) (match.awayGoals - 1).coerceAtLeast(0L) else match.awayGoals
                batch.update(
                    matchesCol(uid, tournamentId).document(match.id),
                    mapOf(
                        "homeGoals" to newHomeGoals,
                        "awayGoals" to newAwayGoals,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
