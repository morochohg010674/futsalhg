package com.example

import com.example.data.model.AppThemeConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.FutsalMatch
import com.example.data.model.GuestInviteLinks
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentCalculator
import com.example.data.model.TournamentFormat
import com.example.ui.theme.ThemeColorUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TournamentCalculatorTest {

    private val tournament = Tournament(
        id = "t1",
        name = "Copa Apertura",
        season = "2026",
        winPoints = 3L,
        drawPoints = 1L,
        lossPoints = 0L
    )

    private val teamA = Team(id = "a", name = "Atlético Norte", shortName = "ATN")
    private val teamB = Team(id = "b", name = "Real Sur", shortName = "RSU")
    private val teamC = Team(id = "c", name = "Deportivo Centro", shortName = "DEP")

    @Test
    fun `calculateStandings computes points, W-D-L, goals, goal difference, and tie-breakers`() {
        val matches = listOf(
            // A 4 - 1 B (Finalizado)
            FutsalMatch(
                id = "m1",
                matchday = 1,
                homeTeamId = "a",
                awayTeamId = "b",
                homeGoals = 4,
                awayGoals = 1,
                status = MatchStatus.FINALIZADO.name
            ),
            // B 2 - 2 C (Finalizado)
            FutsalMatch(
                id = "m2",
                matchday = 2,
                homeTeamId = "b",
                awayTeamId = "c",
                homeGoals = 2,
                awayGoals = 2,
                status = MatchStatus.FINALIZADO.name
            ),
            // C 5 - 0 A (En Juego -> must NOT count toward official standings yet)
            FutsalMatch(
                id = "m3",
                matchday = 3,
                homeTeamId = "c",
                awayTeamId = "a",
                homeGoals = 5,
                awayGoals = 0,
                status = MatchStatus.EN_JUEGO.name
            )
        )

        val standings = TournamentCalculator.calculateStandings(
            tournament = tournament,
            teams = listOf(teamA, teamB, teamC),
            matches = matches
        )

        assertEquals(3, standings.size)

        // Rank 1: Team A (3 pts, PJ=1, PG=1, PE=0, PP=0, GF=4, GC=1, DG=+3)
        val first = standings[0]
        assertEquals("a", first.team.id)
        assertEquals(1, first.rank)
        assertEquals(3, first.points)
        assertEquals(1, first.played)
        assertEquals(1, first.won)
        assertEquals(0, first.drawn)
        assertEquals(0, first.lost)
        assertEquals(4, first.goalsFor)
        assertEquals(1, first.goalsAgainst)
        assertEquals(3, first.goalDifference)

        // Rank 2: Team C (1 pt, DG=0) beats Team B (1 pt, DG=-3)
        val second = standings[1]
        assertEquals("c", second.team.id)
        assertEquals(2, second.rank)
        assertEquals(1, second.points)
        assertEquals(0, second.goalDifference)

        val third = standings[2]
        assertEquals("b", third.team.id)
        assertEquals(3, third.rank)
        assertEquals(1, third.points)
        assertEquals(-3, third.goalDifference)
    }

    @Test
    fun `calculateTopScorers excludes own goals and ranks by goals descending`() {
        val players = listOf(
            Player(id = "p1", teamId = "a", name = "Mateo", jerseyNumber = 10),
            Player(id = "p2", teamId = "b", name = "Lucas", jerseyNumber = 7)
        )
        val events = listOf(
            MatchEvent(id = "e1", teamId = "a", playerId = "p1", playerName = "Mateo", jerseyNumber = 10, eventType = MatchEventType.GOL.name, ownGoal = false),
            MatchEvent(id = "e2", teamId = "a", playerId = "p1", playerName = "Mateo", jerseyNumber = 10, eventType = MatchEventType.GOL.name, ownGoal = false),
            MatchEvent(id = "e3", teamId = "b", playerId = "p2", playerName = "Lucas", jerseyNumber = 7, eventType = MatchEventType.GOL.name, ownGoal = true)
        )

        val scorers = TournamentCalculator.calculateTopScorers(listOf(teamA, teamB), players, events)
        assertEquals(1, scorers.size)
        assertEquals("p1", scorers[0].playerId)
        assertEquals(2, scorers[0].goals)
    }

    @Test
    fun `generateRoundRobinSchedule creates complete pairings without self-matches`() {
        val teams = listOf(teamA, teamB, teamC, Team(id = "d", name = "Equipo D", shortName = "EQD"))
        val start = 1_795_000_000_000L
        val singleLeg = TournamentCalculator.generateRoundRobinSchedule(
            teams = teams,
            doubleRound = false,
            startMillis = start,
            matchIntervalMinutes = 45,
            daysBetweenMatchdays = 3
        )
        assertEquals(6, singleLeg.size)
        singleLeg.forEach { seed ->
            assert(seed.homeTeam.id != seed.awayTeam.id)
        }
        val j1 = singleLeg.filter { it.matchday == 1 }
        val j2 = singleLeg.filter { it.matchday == 2 }
        assertEquals(start, j1[0].scheduledMillis)
        assertEquals(start + 45L * 60L * 1000L, j1[1].scheduledMillis)
        assertEquals(start + 3L * 24L * 60L * 60L * 1000L, j2[0].scheduledMillis)
    }

    @Test
    fun `calculateSuspendedPlayers returns only active suspensions sorted by matches descending`() {
        val players = listOf(
            Player(id = "p1", teamId = "a", name = "Mateo", jerseyNumber = 10, suspendedMatches = 1L, suspensionReason = "Doble amarilla"),
            Player(id = "p2", teamId = "b", name = "Lucas", jerseyNumber = 7, suspendedMatches = 0L),
            Player(id = "p3", teamId = "a", name = "Bruno", jerseyNumber = 5, suspendedMatches = 3L, suspensionReason = "Tarjeta roja directa")
        )

        val suspended = TournamentCalculator.calculateSuspendedPlayers(listOf(teamA, teamB), players)
        assertEquals(2, suspended.size)
        assertEquals("p3", suspended[0].player.id)
        assertEquals(3, suspended[0].suspendedMatches)
        assertEquals("p1", suspended[1].player.id)
        assertEquals(1, suspended[1].suspendedMatches)
    }

    @Test
    fun `calculateSuggestedSuspensions surfaces red and blue carded players not yet suspended`() {
        val players = listOf(
            Player(id = "p1", teamId = "a", name = "Mateo", jerseyNumber = 10, suspendedMatches = 0L),
            Player(id = "p2", teamId = "b", name = "Lucas", jerseyNumber = 7, suspendedMatches = 2L)
        )
        val events = listOf(
            MatchEvent(id = "e1", teamId = "a", playerId = "p1", playerName = "Mateo", jerseyNumber = 10, eventType = MatchEventType.ROJA.name),
            MatchEvent(id = "e2", teamId = "b", playerId = "p2", playerName = "Lucas", jerseyNumber = 7, eventType = MatchEventType.ROJA.name)
        )

        val suggested = TournamentCalculator.calculateSuggestedSuspensions(listOf(teamA, teamB), players, events)
        assertEquals(1, suggested.size)
        assertEquals("p1", suggested[0].player.id)
        assertEquals(1, suggested[0].redCards)
    }

    @Test
    fun `multi-category tournament keeps standings and players isolated per category`() {
        val multiTournament = Tournament(
            id = "t_multi",
            name = "Copa Nacional",
            season = "2026",
            categories = listOf("Sub 9", "Sub 11")
        )
        val sub9A = Team(id = "s9a", name = "Tigres Sub 9", shortName = "T9A", category = "Sub 9")
        val sub9B = Team(id = "s9b", name = "Leones Sub 9", shortName = "L9B", category = "Sub 9")
        val sub11A = Team(id = "s11a", name = "Halcones Sub 11", shortName = "H11", category = "Sub 11")
        val sub11B = Team(id = "s11b", name = "Águilas Sub 11", shortName = "A11", category = "Sub 11")

        val allTeams = listOf(sub9A, sub9B, sub11A, sub11B)
        val allMatches = listOf(
            FutsalMatch(
                id = "m_s9",
                category = "Sub 9",
                homeTeamId = "s9a",
                awayTeamId = "s9b",
                homeGoals = 3,
                awayGoals = 1,
                status = MatchStatus.FINALIZADO.name
            ),
            FutsalMatch(
                id = "m_s11",
                category = "Sub 11",
                homeTeamId = "s11a",
                awayTeamId = "s11b",
                homeGoals = 0,
                awayGoals = 2,
                status = MatchStatus.FINALIZADO.name
            )
        )

        val sub9Teams = allTeams.filter { it.resolvedCategory() == "Sub 9" }
        val sub9Matches = allMatches.filter { it.resolvedCategory() == "Sub 9" }
        val sub9Standings = TournamentCalculator.calculateStandings(multiTournament, sub9Teams, sub9Matches)

        assertEquals(listOf("Sub 9", "Sub 11"), multiTournament.resolvedCategories())
        assertEquals(2, sub9Standings.size)
        assertEquals("s9a", sub9Standings[0].team.id)
        assertEquals(3, sub9Standings[0].points)

        val sub11Teams = allTeams.filter { it.resolvedCategory() == "Sub 11" }
        val sub11Matches = allMatches.filter { it.resolvedCategory() == "Sub 11" }
        val sub11Standings = TournamentCalculator.calculateStandings(multiTournament, sub11Teams, sub11Matches)
        assertEquals(2, sub11Standings.size)
        assertEquals("s11b", sub11Standings[0].team.id)
        assertEquals(3, sub11Standings[0].points)

        val rosterPlayer = Player(
            id = "p_id",
            teamId = "s9a",
            name = "Mateo Gómez",
            jerseyNumber = 9,
            birthDate = "14/05/2017",
            nationalId = "8456123"
        )
        assertEquals("14/05/2017", rosterPlayer.birthDate)
        assertEquals("8456123", rosterPlayer.nationalId)
    }

    @Test
    fun `tournament categories preserve custom order across reorder and deletion`() {
        val ordered = Tournament(
            id = "t_order",
            name = "Torneo FUTSALHG",
            categories = listOf("Sub 11", "Sub 9", "Sub 13")
        )
        assertEquals(listOf("Sub 11", "Sub 9", "Sub 13"), ordered.resolvedCategories())

        val afterDelete = ordered.copy(
            categories = ordered.resolvedCategories().filterNot { it == "Sub 9" }
        )
        assertEquals(listOf("Sub 11", "Sub 13"), afterDelete.resolvedCategories())
    }

    @Test
    fun `generateFormatSchedule builds 1-round and 2-rounds schedules for 1 group and 2 groups`() {
        val tA1 = Team(id = "a1", name = "A1", shortName = "A1", group = "A")
        val tA2 = Team(id = "a2", name = "A2", shortName = "A2", group = "A")
        val tA3 = Team(id = "a3", name = "A3", shortName = "A3", group = "A")
        val tB1 = Team(id = "b1", name = "B1", shortName = "B1", group = "B")
        val tB2 = Team(id = "b2", name = "B2", shortName = "B2", group = "B")
        val tB3 = Team(id = "b3", name = "B3", shortName = "B3", group = "B")
        val sixTeams = listOf(tA1, tA2, tA3, tB1, tB2, tB3)

        val single1 = TournamentCalculator.generateFormatSchedule(sixTeams, TournamentFormat.SINGLE_GROUP_1_ROUND)
        assertEquals(15, single1.size)

        val single2 = TournamentCalculator.generateFormatSchedule(sixTeams, TournamentFormat.SINGLE_GROUP_2_ROUNDS)
        assertEquals(30, single2.size)

        val twoGrp1 = TournamentCalculator.generateFormatSchedule(sixTeams, TournamentFormat.TWO_GROUPS_1_ROUND_SEMI)
        assertEquals(6, twoGrp1.size)
        assertTrue(twoGrp1.all { it.homeTeam.resolvedGroup() == it.awayTeam.resolvedGroup() })
        assertEquals(3, twoGrp1.count { it.group == "A" })
        assertEquals(3, twoGrp1.count { it.group == "B" })

        val twoGrp2 = TournamentCalculator.generateFormatSchedule(sixTeams, TournamentFormat.TWO_GROUPS_2_ROUNDS_SEMI)
        assertEquals(12, twoGrp2.size)
        assertEquals(6, twoGrp2.count { it.group == "A" })
        assertEquals(6, twoGrp2.count { it.group == "B" })
    }

    @Test
    fun `calculateGroupStandings isolates groups, ignores knockout matches, and pairs top 2 for semifinals and finals`() {
        val tFmt = tournament.copy(format = TournamentFormat.TWO_GROUPS_1_ROUND_SEMI.name)
        val a1 = Team(id = "a1", name = "A Primero", shortName = "A1", group = "A")
        val a2 = Team(id = "a2", name = "A Segundo", shortName = "A2", group = "A")
        val a3 = Team(id = "a3", name = "A Tercero", shortName = "A3", group = "A")
        val b1 = Team(id = "b1", name = "B Primero", shortName = "B1", group = "B")
        val b2 = Team(id = "b2", name = "B Segundo", shortName = "B2", group = "B")
        val b3 = Team(id = "b3", name = "B Tercero", shortName = "B3", group = "B")
        val allTeams = listOf(a1, a2, a3, b1, b2, b3)

        val groupMatches = listOf(
            FutsalMatch(id = "ga1", group = "A", phase = MatchPhase.REGULAR.name, homeTeamId = "a1", awayTeamId = "a2", homeGoals = 3, awayGoals = 1, status = MatchStatus.FINALIZADO.name),
            FutsalMatch(id = "ga2", group = "A", phase = MatchPhase.REGULAR.name, homeTeamId = "a2", awayTeamId = "a3", homeGoals = 2, awayGoals = 0, status = MatchStatus.FINALIZADO.name),
            FutsalMatch(id = "gb1", group = "B", phase = MatchPhase.REGULAR.name, homeTeamId = "b1", awayTeamId = "b2", homeGoals = 4, awayGoals = 2, status = MatchStatus.FINALIZADO.name),
            FutsalMatch(id = "gb2", group = "B", phase = MatchPhase.REGULAR.name, homeTeamId = "b2", awayTeamId = "b3", homeGoals = 1, awayGoals = 0, status = MatchStatus.FINALIZADO.name),
            // Semifinal already finished must NOT alter Group A / Group B standings
            FutsalMatch(id = "sf_done", group = "", phase = MatchPhase.SEMIFINAL.name, homeTeamId = "a1", awayTeamId = "b2", homeGoals = 5, awayGoals = 0, status = MatchStatus.FINALIZADO.name)
        )

        val result = TournamentCalculator.calculateGroupStandings(tFmt, allTeams, groupMatches)
        assertEquals(listOf("a1", "a2", "a3"), result.groupA.map { it.team.id })
        assertEquals(3, result.groupA[0].points)
        assertEquals(listOf("b1", "b2", "b3"), result.groupB.map { it.team.id })

        assertEquals(2, result.semifinals.size)
        assertEquals("a1", result.semifinals[0].homeTeam?.id)
        assertEquals("b2", result.semifinals[0].awayTeam?.id)
        assertEquals("b1", result.semifinals[1].homeTeam?.id)
        assertEquals("a2", result.semifinals[1].awayTeam?.id)

        val sfSeeds = TournamentCalculator.generateSemifinalSeeds(result, nextMatchday = 4)
        assertEquals(2, sfSeeds.size)
        assertEquals(MatchPhase.SEMIFINAL, sfSeeds[0].phase)
        assertEquals("a1", sfSeeds[0].homeTeam.id)
        assertEquals("b2", sfSeeds[0].awayTeam.id)

        val finishedSemis = listOf(
            FutsalMatch(id = "s1", phase = MatchPhase.SEMIFINAL.name, homeTeamId = "a1", awayTeamId = "b2", homeGoals = 4, awayGoals = 2, status = MatchStatus.FINALIZADO.name, scheduledMillis = 100L),
            FutsalMatch(id = "s2", phase = MatchPhase.SEMIFINAL.name, homeTeamId = "b1", awayTeamId = "a2", homeGoals = 1, awayGoals = 3, status = MatchStatus.FINALIZADO.name, scheduledMillis = 200L)
        )
        val finalSeeds = TournamentCalculator.generateFinalSeeds(finishedSemis, allTeams.associateBy { it.id }, nextMatchday = 5)
        assertEquals(2, finalSeeds.size)
        assertEquals(MatchPhase.THIRD_PLACE, finalSeeds[0].phase)
        assertEquals("b2", finalSeeds[0].homeTeam.id)
        assertEquals("b1", finalSeeds[0].awayTeam.id)
        assertEquals(MatchPhase.FINAL, finalSeeds[1].phase)
        assertEquals("a1", finalSeeds[1].homeTeam.id)
        assertEquals("a2", finalSeeds[1].awayTeam.id)
    }

    @Test
    fun `GuestInviteLinks extracts invite code from web URL, deep link, or raw code`() {
        assertEquals("FHG7K2M9", GuestInviteLinks.extractInviteCode("https://futsalhg.app/invitado?code=fhg7k2m9"))
        assertEquals("FHG7K2M9", GuestInviteLinks.extractInviteCode("futsalhg://invitado?codigo=FHG7K2M9"))
        assertEquals("FHG7K2M9", GuestInviteLinks.extractInviteCode("  fhg7k2m9  "))

        val shareText = GuestInviteLinks.buildShareText("FUTSALHG", "FHG7K2M9", "https://play.google.com/store/apps/details?id=test")
        assertTrue(shareText.contains("https://play.google.com/store/apps/details?id=test"))
        assertTrue(shareText.contains("https://futsalhg.app/invitado?code=FHG7K2M9"))
        assertTrue(shareText.contains("FHG7K2M9"))
    }

    @Test
    fun `AppThemeConfig sanitizes hex colors and ThemeColorUtils ensures readable contrast`() {
        val raw = AppThemeConfig(
            themeMode = "dark",
            primaryColorHex = "1d4ed8",
            secondaryColorHex = "invalid",
            backgroundColorHex = "#0f172a"
        ).sanitized()

        assertEquals(AppThemeMode.DARK.name, raw.themeMode)
        assertEquals("#1D4ED8", raw.primaryColorHex)
        assertEquals(AppThemeConfig.DEFAULT_SECONDARY_HEX, raw.secondaryColorHex)
        assertEquals("#0F172A", raw.backgroundColorHex)
        assertFalse(AppThemeConfig.isValidHex("#123"))
        assertTrue(AppThemeConfig.isValidHex("#0E7C5B"))

        val darkScheme = ThemeColorUtils.buildColorScheme(raw, systemInDarkTheme = false)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0F172A), darkScheme.background)
        assertTrue(ThemeColorUtils.relativeLuminance(darkScheme.onBackground) > 0.7)

        val lightConfig = AppThemeConfig(
            themeMode = AppThemeMode.LIGHT.name,
            primaryColorHex = "#FEF08A", // very bright yellow primary
            secondaryColorHex = "#D97706",
            backgroundColorHex = "#EFF6FF"
        )
        val lightScheme = ThemeColorUtils.buildColorScheme(lightConfig, systemInDarkTheme = true)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFEFF6FF), lightScheme.background)
        assertTrue(ThemeColorUtils.relativeLuminance(lightScheme.onBackground) < 0.2)
        // Bright yellow primary must pick dark text for contrast
        assertTrue(ThemeColorUtils.relativeLuminance(lightScheme.onPrimary) < 0.2)
    }
}
