package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CardLeaderRow
import com.example.data.model.FutsalMatch
import com.example.data.model.GroupStandingsResult
import com.example.data.model.MatchPhase
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.StandingRow
import com.example.data.model.SuggestedSuspensionRow
import com.example.data.model.SuspendedPlayerRow
import com.example.data.model.Team
import com.example.data.model.TopScorerRow
import com.example.data.model.Tournament
import com.example.data.model.TournamentFormat
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MatchStatusBadge
import com.example.ui.components.TeamCrestBadge
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.CardBlue
import com.example.ui.theme.CardRed
import com.example.ui.theme.CardYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.ThemeColorUtils
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TrophyGoldBright

@Composable
fun StandingsTab(
    tournament: Tournament,
    activeCategory: String = "",
    standings: List<StandingRow>,
    matches: List<FutsalMatch>,
    isAdmin: Boolean = true,
    groupStandings: GroupStandingsResult = GroupStandingsResult(emptyList(), emptyList(), emptyList()),
    isTwoGroups: Boolean = tournament.resolvedFormat().isTwoGroups,
    onAddTeam: () -> Unit,
    onPrintStandings: () -> Unit,
    onGenerateSemifinals: (() -> Unit)? = null,
    onGenerateFinals: (() -> Unit)? = null
) {
    val playedMatches = matches.count { MatchStatus.fromRaw(it.status) == MatchStatus.FINALIZADO }
    val totalGoals = matches.sumOf { it.homeGoals + it.awayGoals }
    val format = tournament.resolvedFormat()

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Stadium Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_stadium),
                    contentDescription = "Banner del torneo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                val bannerBase = ThemeColorUtils.darken(MaterialTheme.colorScheme.primary, 0.56f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    bannerBase.copy(alpha = 0.94f),
                                    bannerBase.copy(alpha = 0.68f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildString {
                                append("TEMPORADA ${tournament.season.uppercase()}")
                                if (activeCategory.isNotBlank()) {
                                    append("  •  CAT. ${activeCategory.uppercase()}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = tournament.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${format.shortLabel} • ${standings.size} eq. • $playedMatches jug. • $totalGoals goles",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    if (standings.isNotEmpty()) {
                        IconButton(
                            onClick = onPrintStandings,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .testTag("print_standings_button")
                        ) {
                            Icon(
                                Icons.Default.Print,
                                contentDescription = "Imprimir tabla de posiciones",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        if (standings.isEmpty()) {
            item {
                val catSuffix = if (activeCategory.isNotBlank()) " en $activeCategory" else ""
                EmptyStateCard(
                    title = "Aún no hay equipos inscritos$catSuffix",
                    subtitle = if (isAdmin) {
                        "Registra al menos 2 equipos$catSuffix para generar el fixture y calcular la tabla de posiciones."
                    } else {
                        "Solo el administrador puede registrar equipos y nóminas de jugadores."
                    },
                    actionLabel = if (isAdmin) "Registrar Equipo" else null,
                    actionTag = "standings_add_team_button",
                    onAction = if (isAdmin) onAddTeam else null
                )
            }
        } else if (!isTwoGroups) {
            item {
                StandingsTableCard(
                    title = null,
                    rows = standings,
                    qualifierCut = 4,
                    zoneLabel = "Zona clasificación"
                )
            }
        } else {
            if (groupStandings.groupA.isNotEmpty()) {
                item {
                    StandingsTableCard(
                        title = "GRUPO A",
                        rows = groupStandings.groupA,
                        qualifierCut = 2,
                        zoneLabel = "1°-2° Clasifica a Semifinales"
                    )
                }
            }
            if (groupStandings.groupB.isNotEmpty()) {
                item {
                    StandingsTableCard(
                        title = "GRUPO B",
                        rows = groupStandings.groupB,
                        qualifierCut = 2,
                        zoneLabel = "1°-2° Clasifica a Semifinales"
                    )
                }
            }

            item {
                val existingSemis = matches.filter { it.resolvedPhase() == MatchPhase.SEMIFINAL }
                val existingFinals = matches.filter {
                    it.resolvedPhase() == MatchPhase.FINAL || it.resolvedPhase() == MatchPhase.THIRD_PLACE
                }
                val finishedNonDrawSemis = existingSemis.filter {
                    MatchStatus.fromRaw(it.status) == MatchStatus.FINALIZADO && it.homeGoals != it.awayGoals
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = TrophyGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "FASE FINAL • SEMIFINALES (TOP 2 POR GRUPO)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        groupStandings.semifinals.forEach { sf ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${sf.label}: ${sf.homeSeedLabel} vs ${sf.awaySeedLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${sf.homeTeam?.name ?: "Por definir"}  vs  ${sf.awayTeam?.name ?: "Por definir"}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }

                        if (existingSemis.isNotEmpty() || existingFinals.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            (existingSemis + existingFinals).forEach { m ->
                                val st = MatchStatus.fromRaw(m.status)
                                val scoreStr = if (st == MatchStatus.PROGRAMADO) "VS" else "${m.homeGoals} - ${m.awayGoals}"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.stageLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${m.homeTeamName} $scoreStr ${m.awayTeamName}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    MatchStatusBadge(status = st)
                                }
                            }
                        }

                        if (isAdmin && existingSemis.isEmpty() &&
                            groupStandings.groupA.size >= 2 && groupStandings.groupB.size >= 2 &&
                            onGenerateSemifinals != null
                        ) {
                            FilledTonalButton(
                                onClick = onGenerateSemifinals,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_semifinals_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Programar Semifinales (Top 2)")
                            }
                        }

                        if (isAdmin && existingFinals.isEmpty() &&
                            finishedNonDrawSemis.size >= 2 &&
                            onGenerateFinals != null
                        ) {
                            Button(
                                onClick = onGenerateFinals,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_finals_button")
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Programar Final y 3er Puesto")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandingsTableCard(
    title: String?,
    rows: List<StandingRow>,
    qualifierCut: Int,
    zoneLabel: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableCell("#", width = 28.dp, bold = true)
                    TableCell("Equipo", width = 148.dp, bold = true, align = TextAlign.Start)
                    TableCell("PJ", width = 34.dp, bold = true)
                    TableCell("PG", width = 34.dp, bold = true)
                    TableCell("PE", width = 34.dp, bold = true)
                    TableCell("PP", width = 34.dp, bold = true)
                    TableCell("GF", width = 36.dp, bold = true)
                    TableCell("GC", width = 36.dp, bold = true)
                    TableCell("DG", width = 40.dp, bold = true)
                    TableCell("PTS", width = 44.dp, bold = true)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                rows.forEach { row ->
                    val rankColor = when {
                        row.rank == 1 -> TrophyGold
                        row.rank in 2..qualifierCut -> PitchEmerald
                        else -> Color.Transparent
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.width(28.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(rankColor)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = row.rank.toString(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.width(148.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TeamCrestBadge(
                                shortName = row.team.shortName,
                                colorHex = row.team.colorHex,
                                crestBase64 = row.team.crestBase64,
                                size = 24.dp
                            )
                            Text(
                                text = row.team.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        MonoStatCell(row.played.toString(), 34.dp)
                        MonoStatCell(row.won.toString(), 34.dp)
                        MonoStatCell(row.drawn.toString(), 34.dp)
                        MonoStatCell(row.lost.toString(), 34.dp)
                        MonoStatCell(row.goalsFor.toString(), 36.dp)
                        MonoStatCell(row.goalsAgainst.toString(), 36.dp)
                        val dgText = if (row.goalDifference > 0) "+${row.goalDifference}" else row.goalDifference.toString()
                        MonoStatCell(dgText, 40.dp)
                        MonoStatCell(
                            text = row.points.toString(),
                            width = 44.dp,
                            bold = true,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LegendDot(color = TrophyGold, label = "Líder")
                LegendDot(color = PitchEmerald, label = zoneLabel)
            }
        }
    }
}

@Composable
fun MatchesTab(
    teams: List<Team>,
    matches: List<FutsalMatch>,
    activeCategory: String = "",
    isAdmin: Boolean = true,
    onOpenMatch: (FutsalMatch) -> Unit,
    onEditMatch: (FutsalMatch) -> Unit,
    onPrintMatchSheet: (FutsalMatch) -> Unit,
    onCreateMatch: () -> Unit,
    onGenerateFixture: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<MatchStatus?>(null) }
    val teamById = remember(teams) { teams.associateBy { it.id } }

    val filteredMatches = remember(matches, selectedFilter) {
        if (selectedFilter == null) matches
        else matches.filter { MatchStatus.fromRaw(it.status) == selectedFilter }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Filter Chips + Auto Fixture Action
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("Todos (${matches.size})") }
                )
                MatchStatus.entries.forEach { st ->
                    val count = matches.count { MatchStatus.fromRaw(it.status) == st }
                    FilterChip(
                        selected = selectedFilter == st,
                        onClick = { selectedFilter = if (selectedFilter == st) null else st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }
        }

        if (isAdmin && teams.size >= 2) {
            item {
                OutlinedButton(
                    onClick = onGenerateFixture,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_fixture_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generar Fixture Automático (${teams.size} equipos)")
                }
            }
        }

        if (filteredMatches.isEmpty()) {
            item {
                val catSuffix = if (activeCategory.isNotBlank()) " en $activeCategory" else ""
                EmptyStateCard(
                    title = if (teams.size < 2) "Necesitas 2 o más equipos$catSuffix" else "Sin partidos programados$catSuffix",
                    subtitle = if (teams.size < 2) {
                        "Ve a la pestaña Equipos y registra al menos dos clubes$catSuffix para programar partidos y generar planillas."
                    } else {
                        "Programa un partido manual o genera el fixture completo automáticamente."
                    },
                    actionLabel = if (isAdmin && teams.size >= 2) "Programar Partido" else null,
                    actionTag = "empty_create_match_button",
                    onAction = if (isAdmin && teams.size >= 2) onCreateMatch else null
                )
            }
        } else {
            items(filteredMatches, key = { it.id }) { match ->
                MatchCard(
                    match = match,
                    homeTeam = teamById[match.homeTeamId],
                    awayTeam = teamById[match.awayTeamId],
                    canEditSchedule = isAdmin,
                    onClick = { onOpenMatch(match) },
                    onEdit = { onEditMatch(match) },
                    onPrintSheet = { onPrintMatchSheet(match) }
                )
            }
        }
    }
}

@Composable
private fun MatchCard(
    match: FutsalMatch,
    homeTeam: Team?,
    awayTeam: Team?,
    canEditSchedule: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onPrintSheet: () -> Unit
) {
    val status = MatchStatus.fromRaw(match.status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("match_card_${match.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.stageLabel} • ${formatMatchDateTime(match.scheduledMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MatchStatusBadge(status = status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TeamCrestBadge(
                        shortName = homeTeam?.shortName ?: match.homeTeamName.take(3),
                        colorHex = homeTeam?.colorHex ?: "#0E7C5B",
                        crestBase64 = homeTeam?.crestBase64.orEmpty(),
                        size = 34.dp
                    )
                    Text(
                        text = match.homeTeamName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = if (status == MatchStatus.PROGRAMADO) "VS" else "${match.homeGoals} - ${match.awayGoals}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = match.awayTeamName,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TeamCrestBadge(
                        shortName = awayTeam?.shortName ?: match.awayTeamName.take(3),
                        colorHex = awayTeam?.colorHex ?: "#D97706",
                        crestBase64 = awayTeam?.crestBase64.orEmpty(),
                        size = 34.dp
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.venue.ifBlank { "Cancha por definir" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (canEditSchedule && status != MatchStatus.FINALIZADO) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onEdit)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("match_card_edit_${match.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar fecha, hora o cancha",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Horario",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPrintSheet)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("match_card_print_${match.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "Imprimir planilla",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Planilla",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeamsTab(
    teams: List<Team>,
    players: List<Player>,
    activeCategory: String = "",
    isAdmin: Boolean = true,
    isTwoGroups: Boolean = false,
    onOpenTeam: (Team) -> Unit,
    onCreateTeam: () -> Unit
) {
    var selectedGroupFilter by remember(isTwoGroups) { mutableStateOf<String?>(null) }
    val displayedTeams = remember(teams, isTwoGroups, selectedGroupFilter) {
        if (!isTwoGroups || selectedGroupFilter == null) teams
        else teams.filter { it.resolvedGroup() == selectedGroupFilter }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isTwoGroups && teams.isNotEmpty()) {
            item {
                val countA = teams.count { it.resolvedGroup() == "A" }
                val countB = teams.count { it.resolvedGroup() == "B" }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGroupFilter == null,
                        onClick = { selectedGroupFilter = null },
                        label = { Text("Todos (${teams.size})") }
                    )
                    FilterChip(
                        selected = selectedGroupFilter == "A",
                        onClick = { selectedGroupFilter = if (selectedGroupFilter == "A") null else "A" },
                        label = { Text("Grupo A ($countA)") }
                    )
                    FilterChip(
                        selected = selectedGroupFilter == "B",
                        onClick = { selectedGroupFilter = if (selectedGroupFilter == "B") null else "B" },
                        label = { Text("Grupo B ($countB)") }
                    )
                }
            }
        }

        if (displayedTeams.isEmpty()) {
            item {
                val catSuffix = if (activeCategory.isNotBlank()) " en $activeCategory" else ""
                EmptyStateCard(
                    title = if (teams.isEmpty()) "No hay equipos registrados$catSuffix" else "Sin equipos en este grupo",
                    subtitle = if (isAdmin) {
                        "Crea los clubes participantes$catSuffix y arma sus nóminas de jugadores para imprimir planillas."
                    } else {
                        "Únicamente el administrador puede registrar equipos y cargar jugadores en sus nóminas."
                    },
                    actionLabel = if (isAdmin && teams.isEmpty()) "Registrar Equipo" else null,
                    actionTag = "empty_create_team_button",
                    onAction = if (isAdmin && teams.isEmpty()) onCreateTeam else null
                )
            }
        } else {
            items(displayedTeams, key = { it.id }) { team ->
                val rosterCount = players.count { it.teamId == team.id }
                val maxAllowed = team.maxPlayers.toInt().coerceIn(5, 30)
                val isFull = rosterCount >= maxAllowed
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTeam(team) }
                        .testTag("team_card_${team.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TeamCrestBadge(
                            shortName = team.shortName,
                            colorHex = team.colorHex,
                            crestBase64 = team.crestBase64,
                            size = 48.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isTwoGroups) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Grupo ${team.resolvedGroup()}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = buildString {
                                    append("$rosterCount / $maxAllowed jug.")
                                    if (isFull) append(" (Completo)")
                                    if (team.coachName.isNotBlank()) append(" • DT: ${team.coachName}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isFull) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Ver plantilla",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScorersTab(
    topScorers: List<TopScorerRow>,
    cardLeaders: List<CardLeaderRow>
) {
    var showCardsMode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showCardsMode,
                    onClick = { showCardsMode = false },
                    label = { Text("Goleadores (${topScorers.size})") },
                    leadingIcon = { Icon(Icons.Default.SportsSoccer, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = showCardsMode,
                    onClick = { showCardsMode = true },
                    label = { Text("Tarjetas (${cardLeaders.size})") },
                    leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        if (!showCardsMode) {
            if (topScorers.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Sin goles registrados",
                        subtitle = "Anota goles dentro de cualquier partido en curso para construir la tabla de goleadores del torneo."
                    )
                }
            } else {
                items(topScorers, key = { it.playerId }) { scorer ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (scorer.rank == 1) 1.5.dp else 1.dp,
                            color = if (scorer.rank == 1) TrophyGold else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RankBadge(rank = scorer.rank)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "#${scorer.jerseyNumber} ${scorer.playerName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = scorer.team?.name ?: "Equipo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${scorer.goals} ${if (scorer.goals == 1) "GOL" else "GOLES"}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (cardLeaders.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Juego limpio",
                        subtitle = "No hay tarjetas amarillas, azules ni rojas registradas en este torneo."
                    )
                }
            } else {
                items(cardLeaders, key = { it.playerId }) { row ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RankBadge(rank = row.rank)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${row.jerseyNumber} ${row.playerName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = row.team?.name ?: "Equipo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (row.yellowCards > 0) CardCountPill(CardYellow, row.yellowCards)
                                if (row.blueCards > 0) CardCountPill(CardBlue, row.blueCards)
                                if (row.redCards > 0) CardCountPill(CardRed, row.redCards)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SuspendedPlayersTab(
    suspendedPlayers: List<SuspendedPlayerRow>,
    suggestedSuspensions: List<SuggestedSuspensionRow>,
    hasPlayers: Boolean,
    isAdmin: Boolean = true,
    onRegisterSuspension: () -> Unit,
    onEditSuspension: (Player) -> Unit,
    onQuickServeOneMatch: (Player) -> Unit,
    onApplySuggested: (SuggestedSuspensionRow) -> Unit
) {
    val totalPendingMatches = suspendedPlayers.sumOf { it.suspendedMatches }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 900.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (suspendedPlayers.isNotEmpty()) {
            item {
                Surface(
                    color = CardRed.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CardRed.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardRed.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = CardRed
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jugadores Suspendidos (${suspendedPlayers.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardRed
                            )
                            Text(
                                text = "$totalPendingMatches ${if (totalPendingMatches == 1) "partido de suspensión pendiente" else "partidos de suspensión pendientes"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (suspendedPlayers.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Sin jugadores suspendidos",
                    subtitle = if (hasPlayers) {
                        "Todos los jugadores están habilitados. Registra una sanción para llevar el control de los partidos de suspensión."
                    } else {
                        "Registra equipos y jugadores primero para poder asignar sanciones o suspensiones."
                    },
                    actionLabel = if (isAdmin && hasPlayers) "Registrar Suspensión" else null,
                    actionTag = "empty_add_suspension_button",
                    onAction = if (isAdmin && hasPlayers) onRegisterSuspension else null
                )
            }
        } else {
            items(suspendedPlayers, key = { it.player.id }) { row ->
                val team = row.team
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suspended_card_${row.player.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CardRed.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TeamCrestBadge(
                                shortName = team?.shortName ?: "EQ",
                                colorHex = team?.colorHex ?: "#B91C1C",
                                crestBase64 = team?.crestBase64.orEmpty(),
                                size = 44.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "#${row.player.jerseyNumber} ${row.player.name}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = buildString {
                                        append(team?.name ?: "Equipo")
                                        if (row.reason.isNotBlank()) append(" • ${row.reason}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = CardRed.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${row.suspendedMatches} ${if (row.suspendedMatches == 1) "PARTIDO" else "PARTIDOS"}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = CardRed
                                    )
                                    Text(
                                        text = "suspensión",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CardRed
                                    )
                                }
                            }
                        }

                        if (isAdmin) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onQuickServeOneMatch(row.player) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("serve_match_${row.player.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (row.suspendedMatches <= 1) "Cumplir y habilitar" else "Cumplir fecha (-1)"
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onEditSuspension(row.player) },
                                    modifier = Modifier.testTag("edit_suspension_${row.player.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar suspensión",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Editar")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin && suggestedSuspensions.isNotEmpty()) {
            item {
                Text(
                    text = "SUGERIDOS POR TARJETAS ROJA / AZUL (${suggestedSuspensions.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }
            items(suggestedSuspensions, key = { "sug_${it.player.id}" }) { sug ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamCrestBadge(
                            shortName = sug.team?.shortName ?: "EQ",
                            colorHex = sug.team?.colorHex ?: "#0E7C5B",
                            crestBase64 = sug.team?.crestBase64.orEmpty(),
                            size = 36.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${sug.player.jerseyNumber} ${sug.player.name}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = buildString {
                                    append(sug.team?.name ?: "Equipo")
                                    if (sug.redCards > 0) append(" • ${sug.redCards} TR")
                                    if (sug.blueCards > 0) append(" • ${sug.blueCards} Azul")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { onApplySuggested(sug) },
                            modifier = Modifier.testTag("apply_suggested_${sug.player.id}")
                        ) {
                            Text("Suspender 1p")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val bg = when (rank) {
        1 -> TrophyGoldBright
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFB45309)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = if (rank <= 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${rank}°",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg
        )
    }
}

@Composable
private fun CardCountPill(color: Color, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 11.dp, height = 15.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily)
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun MonoStatCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        ),
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
