package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FutsalMatch
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.print.MatchSheetData
import com.example.print.MatchSheetPrinter
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.TrophyGoldBright
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchSheetPreviewScreen(
    tournament: Tournament?,
    match: FutsalMatch?,
    homeTeam: Team?,
    awayTeam: Team?,
    homePlayers: List<Player>,
    awayPlayers: List<Player>,
    events: List<MatchEvent>,
    appLogoBase64: String = "",
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val sheetData = if (tournament != null && match != null) {
        MatchSheetData(
            tournament = tournament,
            match = match,
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            homePlayers = homePlayers,
            awayPlayers = awayPlayers,
            events = events,
            appLogoBase64 = appLogoBase64
        )
    } else null

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && sheetData != null) {
            val saved = MatchSheetPrinter.writeMatchSheetPdfToUri(context, uri, sheetData)
            val msg = if (saved) "Planilla PDF exportada correctamente." else "No se pudo guardar el archivo PDF."
            scope.launch { snackbarHostState.showSnackbar(msg) }
            onFeedback(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Planilla de Juego") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sheet_preview_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (sheetData == null || tournament == null || match == null) {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        title = "Planilla no disponible",
                        subtitle = "Selecciona un partido válido para generar la planilla oficial.",
                        actionLabel = "Volver",
                        onAction = onBack
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Action Bar: Export PDF, Print, Share
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val fileName = "Planilla_${match.homeTeamName}_vs_${match.awayTeamName}.pdf"
                                    .replace(" ", "_")
                                exportPdfLauncher.launch(fileName)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar PDF", maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = {
                                val ok = MatchSheetPrinter.printMatchSheet(context, sheetData)
                                if (!ok) {
                                    scope.launch { snackbarHostState.showSnackbar("No se pudo abrir impresión.") }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("print_pdf_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Imprimir", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val ok = MatchSheetPrinter.shareMatchSheetPdf(context, sheetData)
                                if (!ok) {
                                    scope.launch { snackbarHostState.showSnackbar("No se pudo compartir la planilla.") }
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("share_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Compartir PDF", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Paper Sheet Preview Card (always crisp white paper styling)
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Emerald Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PitchEmeraldDark)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppLogoBadge(logoBase64 = appLogoBase64, size = 42.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "PLANILLA OFICIAL DE JUEGO • FUTSAL",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    val matchCategory = match.resolvedCategory(
                                        tournament.resolvedCategories().firstOrNull().orEmpty()
                                    )
                                    Text(
                                        text = "${tournament.name} • Cat. $matchCategory • Temp. ${tournament.season} • ${match.stageLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD1FAE5)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(TrophyGoldBright)
                            )

                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Cancha: ${match.venue.ifBlank { tournament.venue.ifBlank { "Por definir" } }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF1E293B)
                                    )
                                    Text(
                                        text = formatMatchDateTime(match.scheduledMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                                Text(
                                    text = "Árbitro: ${match.refereeName.ifBlank { "____________________" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1E293B)
                                )

                                val isScheduled = MatchStatus.fromRaw(match.status) == MatchStatus.PROGRAMADO
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                    border = BorderStroke(1.dp, Color(0xFF94A3B8))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("LOCAL", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                            Text(match.homeTeamName, style = MaterialTheme.typography.titleSmall, color = Color(0xFF0F172A))
                                        }
                                        Text(
                                            text = if (isScheduled) "[  ] - [  ]" else "${match.homeGoals} - ${match.awayGoals}",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = PitchEmeraldDark,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text("VISITANTE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                            Text(
                                                match.awayTeamName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color(0xFF0F172A),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                }

                                SheetRosterBlock(
                                    title = "NÓMINA LOCAL: ${match.homeTeamName}",
                                    coach = homeTeam?.coachName.orEmpty(),
                                    players = homePlayers,
                                    events = events.filter { it.teamId == match.homeTeamId }
                                )

                                SheetRosterBlock(
                                    title = "NÓMINA VISITANTE: ${match.awayTeamName}",
                                    coach = awayTeam?.coachName.orEmpty(),
                                    players = awayPlayers,
                                    events = events.filter { it.teamId == match.awayTeamId }
                                )

                                if (events.isNotEmpty()) {
                                    Text(
                                        text = "INCIDENCIAS REGISTRADAS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF0F172A)
                                    )
                                    events.sortedBy { it.minute }.forEach { ev ->
                                        val teamTag = if (ev.teamId == match.homeTeamId) {
                                            homeTeam?.shortName ?: "LOC"
                                        } else {
                                            awayTeam?.shortName ?: "VIS"
                                        }
                                        Text(
                                            text = "${ev.minute}' [$teamTag] ${MatchEventType.fromRaw(ev.eventType).label} — #${ev.jerseyNumber} ${ev.playerName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF334155)
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color(0xFFCBD5E1))
                                Text(
                                    text = "El archivo PDF incluye los escudos, nómina configurable con columna Firma/Asistencia, espacio para goles, tarjetas, incidencias y firmas de capitanes, árbitro y planillero.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetRosterBlock(
    title: String,
    coach: String,
    players: List<Player>,
    events: List<MatchEvent>
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFE2EFE9))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF0F172A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (coach.isNotBlank()) {
                Text(
                    text = "DT: $coach",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF334155)
                )
            }
        }

        if (players.isEmpty()) {
            Text(
                text = "Sin jugadores cargados (en el PDF se imprimirán 12 filas en blanco para completar en cancha).",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        } else {
            players.sortedBy { it.jerseyNumber }.forEach { player ->
                val goals = events.count {
                    it.playerId == player.id &&
                        MatchEventType.fromRaw(it.eventType) == MatchEventType.GOL &&
                        !it.ownGoal
                }
                val yellows = events.count {
                    it.playerId == player.id && MatchEventType.fromRaw(it.eventType) == MatchEventType.AMARILLA
                }
                val reds = events.count {
                    it.playerId == player.id && MatchEventType.fromRaw(it.eventType) == MatchEventType.ROJA
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${player.jerseyNumber}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF0F172A),
                        modifier = Modifier.width(34.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${player.name}${if (player.captain) " (C)" else ""}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "C.I.: ${player.nationalId.ifBlank { "-" }} • Nac.: ${player.birthDate.ifBlank { "-" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                    Text(
                        text = PlayerPosition.fromRaw(player.position).shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569),
                        modifier = Modifier.width(34.dp)
                    )
                    Text(
                        text = "G:$goals  TA:$yellows  TR:$reds",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color(0xFF334155)
                    )
                }
                HorizontalDivider(color = Color(0xFFE2E8F0))
            }
        }
    }
}
