package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TournamentStatus(val label: String) {
    ACTIVE("En curso"),
    FINISHED("Finalizado");

    companion object {
        fun fromRaw(raw: String): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TournamentFormat(
    val label: String,
    val shortLabel: String,
    val description: String,
    val isTwoGroups: Boolean,
    val isDoubleRound: Boolean,
    val hasSemifinals: Boolean
) {
    SINGLE_GROUP_1_ROUND(
        label = "1 grupo • Todos contra todos (1 vuelta)",
        shortLabel = "1 Grupo • 1 Vuelta",
        description = "Todos los equipos en un solo grupo a una sola rueda.",
        isTwoGroups = false,
        isDoubleRound = false,
        hasSemifinals = false
    ),
    SINGLE_GROUP_2_ROUNDS(
        label = "1 grupo • Todos contra todos (2 vueltas)",
        shortLabel = "1 Grupo • 2 Vueltas",
        description = "Todos los equipos en un solo grupo a ida y vuelta.",
        isTwoGroups = false,
        isDoubleRound = true,
        hasSemifinals = false
    ),
    TWO_GROUPS_1_ROUND_SEMI(
        label = "2 grupos • Todos contra todos (1 vuelta) + Semifinales",
        shortLabel = "2 Grupos • 1V + Semis",
        description = "Grupos A y B a 1 vuelta; clasifican los 2 primeros de cada grupo a semifinales.",
        isTwoGroups = true,
        isDoubleRound = false,
        hasSemifinals = true
    ),
    TWO_GROUPS_2_ROUNDS_SEMI(
        label = "2 grupos • Todos contra todos (2 vueltas) + Semifinales",
        shortLabel = "2 Grupos • 2V + Semis",
        description = "Grupos A y B a 2 vueltas (ida y vuelta); clasifican los 2 primeros de cada grupo a semifinales.",
        isTwoGroups = true,
        isDoubleRound = true,
        hasSemifinals = true
    );

    companion object {
        fun fromRaw(raw: String): TournamentFormat =
            entries.firstOrNull { it.name == raw } ?: SINGLE_GROUP_1_ROUND
    }
}

enum class MatchPhase(val label: String) {
    REGULAR("Fase Regular"),
    SEMIFINAL("Semifinal"),
    THIRD_PLACE("3er Puesto"),
    FINAL("Final");

    companion object {
        fun fromRaw(raw: String): MatchPhase =
            entries.firstOrNull { it.name == raw } ?: REGULAR
    }
}

enum class PlayerPosition(val shortCode: String, val label: String) {
    PORTERO("POR", "Portero"),
    CIERRE("CIE", "Cierre"),
    ALA("ALA", "Ala"),
    PIVOT("PIV", "Pívot"),
    UNIVERSAL("UNI", "Universal");

    companion object {
        fun fromRaw(raw: String): PlayerPosition =
            entries.firstOrNull { it.name == raw } ?: ALA
    }
}

enum class MatchStatus(val label: String) {
    PROGRAMADO("Programado"),
    EN_JUEGO("En Juego"),
    FINALIZADO("Finalizado");

    companion object {
        fun fromRaw(raw: String): MatchStatus =
            entries.firstOrNull { it.name == raw } ?: PROGRAMADO
    }
}

enum class MatchEventType(val label: String) {
    GOL("Gol"),
    AMARILLA("T. Amarilla"),
    ROJA("T. Roja"),
    AZUL("T. Azul");

    companion object {
        fun fromRaw(raw: String): MatchEventType =
            entries.firstOrNull { it.name == raw } ?: GOL
    }
}

const val DEFAULT_TOURNAMENT_CATEGORY = "Sub 9"

val DefaultCategoryPresets = listOf(
    "Sub 9",
    "Sub 11",
    "Sub 13",
    "Sub 15",
    "Femenino",
    "Libre"
)

enum class AppThemeMode(val label: String) {
    SYSTEM("Automático"),
    LIGHT("Claro"),
    DARK("Oscuro");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

data class AppThemeConfig(
    val themeMode: String = AppThemeMode.SYSTEM.name,
    val primaryColorHex: String = DEFAULT_PRIMARY_HEX,
    val secondaryColorHex: String = DEFAULT_SECONDARY_HEX,
    val backgroundColorHex: String = ""
) {
    fun resolvedMode(): AppThemeMode = AppThemeMode.fromRaw(themeMode)

    fun sanitized(): AppThemeConfig = AppThemeConfig(
        themeMode = AppThemeMode.fromRaw(themeMode).name,
        primaryColorHex = normalizeHexOrFallback(primaryColorHex, DEFAULT_PRIMARY_HEX),
        secondaryColorHex = normalizeHexOrFallback(secondaryColorHex, DEFAULT_SECONDARY_HEX),
        backgroundColorHex = normalizeOptionalHex(backgroundColorHex)
    )

    companion object {
        const val DEFAULT_PRIMARY_HEX = "#0E7C5B"
        const val DEFAULT_SECONDARY_HEX = "#D97706"
        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun isValidHex(raw: String): Boolean = HEX_REGEX.matches(raw.trim())

        fun normalizeHexOrFallback(raw: String, fallback: String): String {
            val trimmed = raw.trim().let { if (it.startsWith("#")) it else "#$it" }
            return if (HEX_REGEX.matches(trimmed)) trimmed.uppercase() else fallback
        }

        fun normalizeOptionalHex(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
            return if (HEX_REGEX.matches(withHash)) withHash.uppercase() else ""
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val season: String = "",
    val venue: String = "",
    val winPoints: Long = 3L,
    val drawPoints: Long = 1L,
    val lossPoints: Long = 0L,
    val maxPlayersPerTeam: Long = 12L,
    val categories: List<String> = listOf(DEFAULT_TOURNAMENT_CATEGORY),
    val format: String = TournamentFormat.SINGLE_GROUP_1_ROUND.name,
    val status: String = TournamentStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategories(): List<String> {
        val clean = categories.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return clean.ifEmpty { listOf(DEFAULT_TOURNAMENT_CATEGORY) }
    }

    fun resolvedFormat(): TournamentFormat = TournamentFormat.fromRaw(format)
}

@Keep
@IgnoreExtraProperties
data class Team(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val name: String = "",
    val shortName: String = "",
    val coachName: String = "",
    val colorHex: String = "#0E7C5B",
    val crestBase64: String = "",
    val maxPlayers: Long = 12L,
    val category: String = DEFAULT_TOURNAMENT_CATEGORY,
    val group: String = "A",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(fallback: String = DEFAULT_TOURNAMENT_CATEGORY): String =
        category.trim().ifBlank { fallback }

    fun resolvedGroup(): String =
        if (group.trim().equals("B", ignoreCase = true)) "B" else "A"
}

@Keep
@IgnoreExtraProperties
data class Player(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val teamId: String = "",
    val name: String = "",
    val jerseyNumber: Long = 10L,
    val position: String = PlayerPosition.ALA.name,
    val captain: Boolean = false,
    val birthDate: String = "",
    val nationalId: String = "",
    val suspendedMatches: Long = 0L,
    val suspensionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FutsalMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val matchday: Long = 1L,
    val stageLabel: String = "Jornada 1",
    val category: String = DEFAULT_TOURNAMENT_CATEGORY,
    val group: String = "",
    val phase: String = MatchPhase.REGULAR.name,
    val homeTeamId: String = "",
    val awayTeamId: String = "",
    val homeTeamName: String = "",
    val awayTeamName: String = "",
    val venue: String = "",
    val refereeName: String = "",
    val scheduledMillis: Long = 0L,
    val status: String = MatchStatus.PROGRAMADO.name,
    val homeGoals: Long = 0L,
    val awayGoals: Long = 0L,
    val homeFouls: Long = 0L,
    val awayFouls: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(fallback: String = DEFAULT_TOURNAMENT_CATEGORY): String =
        category.trim().ifBlank { fallback }

    fun resolvedGroup(): String = when (group.trim().uppercase()) {
        "A" -> "A"
        "B" -> "B"
        else -> ""
    }

    fun resolvedPhase(): MatchPhase {
        val explicit = MatchPhase.entries.firstOrNull { it.name == phase.trim() }
        if (explicit != null) return explicit
        val s = stageLabel.trim().lowercase()
        return when {
            s.startsWith("semifinal") -> MatchPhase.SEMIFINAL
            s.startsWith("3er") || s.contains("tercer") -> MatchPhase.THIRD_PLACE
            s == "final" || s.startsWith("final ") -> MatchPhase.FINAL
            else -> MatchPhase.REGULAR
        }
    }
}

@Keep
@IgnoreExtraProperties
data class MatchEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val matchId: String = "",
    val teamId: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val jerseyNumber: Long = 0L,
    val eventType: String = MatchEventType.GOL.name,
    val minute: Long = 1L,
    val ownGoal: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GuestInvite(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val inviteCode: String = "",
    val appName: String = "FUTSALHG",
    val downloadUrl: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object GuestInviteLinks {
    const val SCHEME = "futsalhg"
    const val WEB_HOST = "futsalhg.app"

    fun buildDirectDeepLink(code: String): String =
        "$SCHEME://invitado?code=${code.trim().uppercase()}"

    fun buildWebInviteLink(code: String): String =
        "https://$WEB_HOST/invitado?code=${code.trim().uppercase()}"

    fun extractInviteCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        val regex = Regex("[?&]cod(?:e|igo)=([A-Za-z0-9_\\-]+)", RegexOption.IGNORE_CASE)
        val match = regex.find(trimmed)
        if (match != null) {
            return match.groupValues[1].trim().uppercase()
        }
        val cleaned = trimmed.substringAfterLast('/').substringBefore('?').trim()
        return if (cleaned.matches(Regex("^[A-Za-z0-9_\\-]{4,32}$"))) {
            cleaned.uppercase()
        } else {
            trimmed.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(32).uppercase()
        }
    }

    fun buildShareText(
        appName: String,
        inviteCode: String,
        downloadUrl: String
    ): String = buildString {
        val title = appName.trim().ifBlank { "FUTSALHG" }
        val cleanCode = inviteCode.trim().uppercase()
        appendLine("🏆 Invitación oficial a $title (Acceso para invitados - Solo lectura)")
        appendLine()
        if (downloadUrl.isNotBlank()) {
            appendLine("📲 Descargar la aplicación:")
            appendLine(downloadUrl.trim())
            appendLine()
        }
        appendLine("🔗 Enlace para abrir el torneo:")
        appendLine(buildWebInviteLink(cleanCode))
        appendLine("Abrir directo en la app: ${buildDirectDeepLink(cleanCode)}")
        appendLine()
        appendLine("🔑 Código de invitado: $cleanCode")
        append("Solo el administrador puede subir datos y realizar cambios en el torneo.")
    }
}

data class StandingRow(
    val rank: Int,
    val team: Team,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val goalDifference: Int,
    val points: Int,
    val recentForm: List<String> // "G", "E", "P"
)

data class TopScorerRow(
    val rank: Int,
    val playerId: String,
    val playerName: String,
    val jerseyNumber: Int,
    val team: Team?,
    val goals: Int,
    val yellowCards: Int,
    val redCards: Int
)

data class CardLeaderRow(
    val rank: Int,
    val playerId: String,
    val playerName: String,
    val jerseyNumber: Int,
    val team: Team?,
    val yellowCards: Int,
    val redCards: Int,
    val blueCards: Int,
    val disciplinaryPoints: Int
)

data class SuspendedPlayerRow(
    val player: Player,
    val team: Team?,
    val suspendedMatches: Int,
    val reason: String
)

data class SuggestedSuspensionRow(
    val player: Player,
    val team: Team?,
    val redCards: Int,
    val blueCards: Int
)

data class ScheduledMatchSeed(
    val matchday: Int,
    val stageLabel: String,
    val homeTeam: Team,
    val awayTeam: Team,
    val scheduledMillis: Long,
    val group: String = "",
    val phase: MatchPhase = MatchPhase.REGULAR
)

data class SemifinalPairing(
    val label: String,
    val homeSeedLabel: String,
    val awaySeedLabel: String,
    val homeTeam: Team?,
    val awayTeam: Team?
)

data class GroupStandingsResult(
    val groupA: List<StandingRow>,
    val groupB: List<StandingRow>,
    val semifinals: List<SemifinalPairing>
)

object TournamentCalculator {

    fun calculateStandings(
        tournament: Tournament,
        teams: List<Team>,
        matches: List<FutsalMatch>
    ): List<StandingRow> {
        val winPts = tournament.winPoints.toInt()
        val drawPts = tournament.drawPoints.toInt()
        val lossPts = tournament.lossPoints.toInt()

        val finishedMatches = matches
            .filter {
                it.resolvedPhase() == MatchPhase.REGULAR &&
                    MatchStatus.fromRaw(it.status) == MatchStatus.FINALIZADO
            }
            .sortedWith(compareBy<FutsalMatch> { it.matchday }.thenBy { it.scheduledMillis })

        data class MutableStats(
            var played: Int = 0,
            var won: Int = 0,
            var drawn: Int = 0,
            var lost: Int = 0,
            var gf: Int = 0,
            var ga: Int = 0,
            var pts: Int = 0,
            val form: MutableList<String> = mutableListOf()
        )

        val statsMap = teams.associate { it.id to MutableStats() }

        for (match in finishedMatches) {
            val home = statsMap[match.homeTeamId]
            val away = statsMap[match.awayTeamId]
            val hg = match.homeGoals.toInt()
            val ag = match.awayGoals.toInt()

            if (home != null) {
                home.played++
                home.gf += hg
                home.ga += ag
                when {
                    hg > ag -> {
                        home.won++
                        home.pts += winPts
                        home.form.add("G")
                    }
                    hg == ag -> {
                        home.drawn++
                        home.pts += drawPts
                        home.form.add("E")
                    }
                    else -> {
                        home.lost++
                        home.pts += lossPts
                        home.form.add("P")
                    }
                }
            }

            if (away != null) {
                away.played++
                away.gf += ag
                away.ga += hg
                when {
                    ag > hg -> {
                        away.won++
                        away.pts += winPts
                        away.form.add("G")
                    }
                    ag == hg -> {
                        away.drawn++
                        away.pts += drawPts
                        away.form.add("E")
                    }
                    else -> {
                        away.lost++
                        away.pts += lossPts
                        away.form.add("P")
                    }
                }
            }
        }

        val sorted = teams.map { team ->
            val st = statsMap[team.id] ?: MutableStats()
            StandingRow(
                rank = 0,
                team = team,
                played = st.played,
                won = st.won,
                drawn = st.drawn,
                lost = st.lost,
                goalsFor = st.gf,
                goalsAgainst = st.ga,
                goalDifference = st.gf - st.ga,
                points = st.pts,
                recentForm = st.form.takeLast(5)
            )
        }.sortedWith(
            compareByDescending<StandingRow> { it.points }
                .thenByDescending { it.goalDifference }
                .thenByDescending { it.goalsFor }
                .thenBy { it.team.name.lowercase() }
        )

        return sorted.mapIndexed { index, row -> row.copy(rank = index + 1) }
    }

    fun calculateTopScorers(
        teams: List<Team>,
        players: List<Player>,
        events: List<MatchEvent>
    ): List<TopScorerRow> {
        val teamById = teams.associateBy { it.id }
        val playerById = players.associateBy { it.id }

        data class Accumulator(
            val playerId: String,
            var name: String,
            var jersey: Int,
            var teamId: String,
            var goals: Int = 0,
            var yellow: Int = 0,
            var red: Int = 0
        )

        val map = mutableMapOf<String, Accumulator>()

        for (event in events) {
            if (event.playerId == "UNASSIGNED" || event.playerId.isBlank()) continue
            val player = playerById[event.playerId]
            val acc = map.getOrPut(event.playerId) {
                Accumulator(
                    playerId = event.playerId,
                    name = player?.name ?: event.playerName,
                    jersey = player?.jerseyNumber?.toInt() ?: event.jerseyNumber.toInt(),
                    teamId = player?.teamId ?: event.teamId
                )
            }
            when (MatchEventType.fromRaw(event.eventType)) {
                MatchEventType.GOL -> if (!event.ownGoal) acc.goals++
                MatchEventType.AMARILLA -> acc.yellow++
                MatchEventType.ROJA -> acc.red++
                MatchEventType.AZUL -> acc.red++
            }
        }

        return map.values
            .filter { it.goals > 0 }
            .sortedWith(
                compareByDescending<Accumulator> { it.goals }
                    .thenBy { it.red }
                    .thenBy { it.yellow }
                    .thenBy { it.name.lowercase() }
            )
            .mapIndexed { index, acc ->
                TopScorerRow(
                    rank = index + 1,
                    playerId = acc.playerId,
                    playerName = acc.name,
                    jerseyNumber = acc.jersey,
                    team = teamById[acc.teamId],
                    goals = acc.goals,
                    yellowCards = acc.yellow,
                    redCards = acc.red
                )
            }
    }

    fun calculateCardLeaders(
        teams: List<Team>,
        players: List<Player>,
        events: List<MatchEvent>
    ): List<CardLeaderRow> {
        val teamById = teams.associateBy { it.id }
        val playerById = players.associateBy { it.id }

        data class CardAcc(
            val playerId: String,
            var name: String,
            var jersey: Int,
            var teamId: String,
            var yellow: Int = 0,
            var red: Int = 0,
            var blue: Int = 0
        )

        val map = mutableMapOf<String, CardAcc>()

        for (event in events) {
            if (event.playerId == "UNASSIGNED" || event.playerId.isBlank()) continue
            val type = MatchEventType.fromRaw(event.eventType)
            if (type == MatchEventType.GOL) continue
            val player = playerById[event.playerId]
            val acc = map.getOrPut(event.playerId) {
                CardAcc(
                    playerId = event.playerId,
                    name = player?.name ?: event.playerName,
                    jersey = player?.jerseyNumber?.toInt() ?: event.jerseyNumber.toInt(),
                    teamId = player?.teamId ?: event.teamId
                )
            }
            when (type) {
                MatchEventType.AMARILLA -> acc.yellow++
                MatchEventType.ROJA -> acc.red++
                MatchEventType.AZUL -> acc.blue++
                MatchEventType.GOL -> Unit
            }
        }

        return map.values
            .map { acc ->
                val pts = acc.yellow + (acc.blue * 2) + (acc.red * 3)
                CardLeaderRow(
                    rank = 0,
                    playerId = acc.playerId,
                    playerName = acc.name,
                    jerseyNumber = acc.jersey,
                    team = teamById[acc.teamId],
                    yellowCards = acc.yellow,
                    redCards = acc.red,
                    blueCards = acc.blue,
                    disciplinaryPoints = pts
                )
            }
            .filter { it.disciplinaryPoints > 0 }
            .sortedWith(
                compareByDescending<CardLeaderRow> { it.disciplinaryPoints }
                    .thenByDescending { it.redCards }
                    .thenByDescending { it.yellowCards }
                    .thenBy { it.playerName.lowercase() }
            )
            .mapIndexed { index, row -> row.copy(rank = index + 1) }
    }

    fun calculateSuspendedPlayers(
        teams: List<Team>,
        players: List<Player>
    ): List<SuspendedPlayerRow> {
        val teamById = teams.associateBy { it.id }
        return players
            .filter { it.suspendedMatches > 0L }
            .sortedWith(
                compareByDescending<Player> { it.suspendedMatches }
                    .thenBy { it.name.lowercase() }
            )
            .map { player ->
                SuspendedPlayerRow(
                    player = player,
                    team = teamById[player.teamId],
                    suspendedMatches = player.suspendedMatches.toInt().coerceIn(1, 20),
                    reason = player.suspensionReason
                )
            }
    }

    fun calculateSuggestedSuspensions(
        teams: List<Team>,
        players: List<Player>,
        events: List<MatchEvent>
    ): List<SuggestedSuspensionRow> {
        val teamById = teams.associateBy { it.id }
        val playerById = players.associateBy { it.id }
        val redsByPlayer = mutableMapOf<String, Int>()
        val bluesByPlayer = mutableMapOf<String, Int>()

        for (event in events) {
            if (event.playerId == "UNASSIGNED" || event.playerId.isBlank()) continue
            when (MatchEventType.fromRaw(event.eventType)) {
                MatchEventType.ROJA -> redsByPlayer[event.playerId] = (redsByPlayer[event.playerId] ?: 0) + 1
                MatchEventType.AZUL -> bluesByPlayer[event.playerId] = (bluesByPlayer[event.playerId] ?: 0) + 1
                else -> Unit
            }
        }

        return (redsByPlayer.keys + bluesByPlayer.keys)
            .distinct()
            .mapNotNull { pid ->
                val player = playerById[pid] ?: return@mapNotNull null
                if (player.suspendedMatches > 0L) return@mapNotNull null
                SuggestedSuspensionRow(
                    player = player,
                    team = teamById[player.teamId],
                    redCards = redsByPlayer[pid] ?: 0,
                    blueCards = bluesByPlayer[pid] ?: 0
                )
            }
            .sortedWith(
                compareByDescending<SuggestedSuspensionRow> { it.redCards }
                    .thenByDescending { it.blueCards }
                    .thenBy { it.player.name.lowercase() }
            )
    }

    /**
     * Generates a single or double round-robin schedule using the circle algorithm.
     */
    fun generateRoundRobinSchedule(
        teams: List<Team>,
        doubleRound: Boolean = false,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60,
        daysBetweenMatchdays: Int = 7
    ): List<ScheduledMatchSeed> {
        if (teams.size < 2) return emptyList()
        val list: MutableList<Team?> = teams.toMutableList()
        if (list.size % 2 != 0) {
            list.add(null) // Bye slot
        }
        val n = list.size
        val rounds = n - 1
        val matchesPerRound = n / 2
        val oneRoundMillis = daysBetweenMatchdays.coerceIn(1, 30).toLong() * 24L * 60L * 60L * 1000L
        val matchStepMillis = matchIntervalMinutes.coerceIn(0, 360).toLong() * 60L * 1000L
        val result = mutableListOf<ScheduledMatchSeed>()

        val rotating = list.drop(1).toMutableList()
        val fixed = list.first()

        for (round in 0 until rounds) {
            val matchdayNum = round + 1
            val roundTeams = listOf(fixed) + rotating
            val roundBaseTime = startMillis + (round * oneRoundMillis)

            for (i in 0 until matchesPerRound) {
                val t1 = roundTeams[i]
                val t2 = roundTeams[n - 1 - i]
                if (t1 != null && t2 != null) {
                    val home = if (round % 2 == 0 && i == 0) t1 else if (i % 2 == 1) t2 else t1
                    val away = if (home == t1) t2 else t1
                    result.add(
                        ScheduledMatchSeed(
                            matchday = matchdayNum,
                            stageLabel = "Jornada $matchdayNum",
                            homeTeam = home,
                            awayTeam = away,
                            scheduledMillis = roundBaseTime + (i * matchStepMillis)
                        )
                    )
                }
            }
            // Rotate clockwise
            val last = rotating.removeAt(rotating.lastIndex)
            rotating.add(0, last)
        }

        if (doubleRound) {
            val firstLeg = result.toList()
            for (seed in firstLeg) {
                val returnMatchday = seed.matchday + rounds
                result.add(
                    ScheduledMatchSeed(
                        matchday = returnMatchday,
                        stageLabel = "Jornada $returnMatchday",
                        homeTeam = seed.awayTeam,
                        awayTeam = seed.homeTeam,
                        scheduledMillis = seed.scheduledMillis + (rounds * oneRoundMillis)
                    )
                )
            }
        }

        return result
    }

    fun calculateGroupStandings(
        tournament: Tournament,
        teams: List<Team>,
        matches: List<FutsalMatch>
    ): GroupStandingsResult {
        val teamsA = teams.filter { it.resolvedGroup() == "A" }
        val teamsB = teams.filter { it.resolvedGroup() == "B" }
        val teamAIds = teamsA.mapTo(HashSet()) { it.id }
        val teamBIds = teamsB.mapTo(HashSet()) { it.id }

        val regularMatches = matches.filter { it.resolvedPhase() == MatchPhase.REGULAR }
        val matchesA = regularMatches.filter { m ->
            m.resolvedGroup() == "A" ||
                (m.resolvedGroup().isEmpty() && m.homeTeamId in teamAIds && m.awayTeamId in teamAIds)
        }
        val matchesB = regularMatches.filter { m ->
            m.resolvedGroup() == "B" ||
                (m.resolvedGroup().isEmpty() && m.homeTeamId in teamBIds && m.awayTeamId in teamBIds)
        }

        val groupA = calculateStandings(tournament, teamsA, matchesA)
        val groupB = calculateStandings(tournament, teamsB, matchesB)

        val sf1 = SemifinalPairing(
            label = "Semifinal 1",
            homeSeedLabel = "1° Grupo A",
            awaySeedLabel = "2° Grupo B",
            homeTeam = groupA.getOrNull(0)?.team,
            awayTeam = groupB.getOrNull(1)?.team
        )
        val sf2 = SemifinalPairing(
            label = "Semifinal 2",
            homeSeedLabel = "1° Grupo B",
            awaySeedLabel = "2° Grupo A",
            homeTeam = groupB.getOrNull(0)?.team,
            awayTeam = groupA.getOrNull(1)?.team
        )
        return GroupStandingsResult(
            groupA = groupA,
            groupB = groupB,
            semifinals = listOf(sf1, sf2)
        )
    }

    fun generateFormatSchedule(
        teams: List<Team>,
        format: TournamentFormat,
        doubleRound: Boolean = format.isDoubleRound,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60,
        daysBetweenMatchdays: Int = 7
    ): List<ScheduledMatchSeed> {
        if (!format.isTwoGroups) {
            return generateRoundRobinSchedule(
                teams = teams,
                doubleRound = doubleRound,
                startMillis = startMillis,
                matchIntervalMinutes = matchIntervalMinutes,
                daysBetweenMatchdays = daysBetweenMatchdays
            )
        }

        val teamsA = teams.filter { it.resolvedGroup() == "A" }
        val teamsB = teams.filter { it.resolvedGroup() == "B" }
        val rawA = generateRoundRobinSchedule(
            teams = teamsA,
            doubleRound = doubleRound,
            startMillis = startMillis,
            matchIntervalMinutes = matchIntervalMinutes,
            daysBetweenMatchdays = daysBetweenMatchdays
        ).map { seed ->
            seed.copy(
                stageLabel = "Grupo A • ${seed.stageLabel}",
                group = "A",
                phase = MatchPhase.REGULAR
            )
        }
        val rawB = generateRoundRobinSchedule(
            teams = teamsB,
            doubleRound = doubleRound,
            startMillis = startMillis,
            matchIntervalMinutes = matchIntervalMinutes,
            daysBetweenMatchdays = daysBetweenMatchdays
        ).map { seed ->
            seed.copy(
                stageLabel = "Grupo B • ${seed.stageLabel}",
                group = "B",
                phase = MatchPhase.REGULAR
            )
        }

        val oneRoundMillis = daysBetweenMatchdays.coerceIn(1, 30).toLong() * 24L * 60L * 60L * 1000L
        val matchStepMillis = matchIntervalMinutes.coerceIn(0, 360).toLong() * 60L * 1000L
        val allMatchdays = (rawA.map { it.matchday } + rawB.map { it.matchday }).distinct().sorted()
        val combined = mutableListOf<ScheduledMatchSeed>()
        for (day in allMatchdays) {
            val roundBaseTime = startMillis + ((day - 1) * oneRoundMillis)
            val dayMatches = rawA.filter { it.matchday == day } + rawB.filter { it.matchday == day }
            dayMatches.forEachIndexed { idx, seed ->
                combined.add(seed.copy(scheduledMillis = roundBaseTime + (idx * matchStepMillis)))
            }
        }
        return combined
    }

    fun generateSemifinalSeeds(
        groupStandings: GroupStandingsResult,
        nextMatchday: Int,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60
    ): List<ScheduledMatchSeed> {
        val a1 = groupStandings.groupA.getOrNull(0)?.team ?: return emptyList()
        val a2 = groupStandings.groupA.getOrNull(1)?.team ?: return emptyList()
        val b1 = groupStandings.groupB.getOrNull(0)?.team ?: return emptyList()
        val b2 = groupStandings.groupB.getOrNull(1)?.team ?: return emptyList()
        val step = matchIntervalMinutes.coerceIn(0, 360).toLong() * 60L * 1000L
        val day = nextMatchday.coerceIn(1, 100)
        return listOf(
            ScheduledMatchSeed(
                matchday = day,
                stageLabel = "Semifinal 1 (1°A vs 2°B)",
                homeTeam = a1,
                awayTeam = b2,
                scheduledMillis = startMillis,
                group = "",
                phase = MatchPhase.SEMIFINAL
            ),
            ScheduledMatchSeed(
                matchday = day,
                stageLabel = "Semifinal 2 (1°B vs 2°A)",
                homeTeam = b1,
                awayTeam = a2,
                scheduledMillis = startMillis + step,
                group = "",
                phase = MatchPhase.SEMIFINAL
            )
        )
    }

    fun generateFinalSeeds(
        semifinalMatches: List<FutsalMatch>,
        teamsById: Map<String, Team>,
        nextMatchday: Int,
        startMillis: Long = System.currentTimeMillis(),
        matchIntervalMinutes: Int = 60
    ): List<ScheduledMatchSeed> {
        val finishedSemis = semifinalMatches
            .filter {
                it.resolvedPhase() == MatchPhase.SEMIFINAL &&
                    MatchStatus.fromRaw(it.status) == MatchStatus.FINALIZADO &&
                    it.homeGoals != it.awayGoals
            }
            .sortedBy { it.scheduledMillis }
        if (finishedSemis.size < 2) return emptyList()

        val sf1 = finishedSemis[0]
        val sf2 = finishedSemis[1]
        val sf1Winner = teamsById[if (sf1.homeGoals > sf1.awayGoals) sf1.homeTeamId else sf1.awayTeamId] ?: return emptyList()
        val sf1Loser = teamsById[if (sf1.homeGoals > sf1.awayGoals) sf1.awayTeamId else sf1.homeTeamId] ?: return emptyList()
        val sf2Winner = teamsById[if (sf2.homeGoals > sf2.awayGoals) sf2.homeTeamId else sf2.awayTeamId] ?: return emptyList()
        val sf2Loser = teamsById[if (sf2.homeGoals > sf2.awayGoals) sf2.awayTeamId else sf2.homeTeamId] ?: return emptyList()
        if (sf1Winner.id == sf2Winner.id || sf1Loser.id == sf2Loser.id) return emptyList()

        val step = matchIntervalMinutes.coerceIn(0, 360).toLong() * 60L * 1000L
        val day = nextMatchday.coerceIn(1, 100)
        return listOf(
            ScheduledMatchSeed(
                matchday = day,
                stageLabel = "3er Puesto",
                homeTeam = sf1Loser,
                awayTeam = sf2Loser,
                scheduledMillis = startMillis,
                group = "",
                phase = MatchPhase.THIRD_PLACE
            ),
            ScheduledMatchSeed(
                matchday = day,
                stageLabel = "Final",
                homeTeam = sf1Winner,
                awayTeam = sf2Winner,
                scheduledMillis = startMillis + step,
                group = "",
                phase = MatchPhase.FINAL
            )
        )
    }
}
