package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FutsalMatch
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.Team
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EventBadgeIcon
import com.example.ui.components.LogMatchEventDialog
import com.example.ui.components.MatchFormDialog
import com.example.ui.components.MatchStatusBadge
import com.example.ui.components.TeamCrestBadge
import com.example.ui.components.formatMatchDateTime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeColorUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailScreen(
    match: FutsalMatch?,
    homeTeam: Team?,
    awayTeam: Team?,
    homePlayers: List<Player>,
    awayPlayers: List<Player>,
    matchEvents: List<MatchEvent>,
    isAdmin: Boolean = true,
    isGuestSession: Boolean = false,
    onRequestAdminUnlock: () -> Unit = {},
    onBack: () -> Unit,
    onOpenSheetPreview: () -> Unit,
    onUpdateSchedule: (matchday: Int, stageLabel: String, venue: String, referee: String, scheduledMillis: Long, notes: String) -> Unit,
    onUpdateLiveState: (status: MatchStatus, homeGoals: Int, awayGoals: Int, notes: String, msg: String?) -> Unit,
    onAddEvent: (teamId: String, playerId: String, playerName: String, jersey: Int, type: MatchEventType, minute: Int, ownGoal: Boolean) -> Unit,
    onDeleteEvent: (MatchEvent) -> Unit,
    onDeleteMatch: () -> Unit
) {
    var eventDialogType by remember { mutableStateOf<MatchEventType?>(null) }
    var showEditSchedule by remember { mutableStateOf(false) }
    var showFinalizeConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val status = match?.let { MatchStatus.fromRaw(it.status) } ?: MatchStatus.PROGRAMADO
    val isFinalized = status == MatchStatus.FINALIZADO

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(match?.stageLabel ?: "Partido", maxLines = 1) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("match_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (match != null) {
                        IconButton(
                            onClick = onOpenSheetPreview,
                            modifier = Modifier.testTag("match_detail_print_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = "Planilla de juego")
                        }
                        if (isAdmin) {
                            if (!isFinalized) {
                                IconButton(
                                    onClick = { showEditSchedule = true },
                                    modifier = Modifier.testTag("edit_match_schedule_button")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar datos")
                                }
                            }
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("delete_match_button")
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Eliminar partido",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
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
            if (match == null) {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        title = "Partido no encontrado",
                        subtitle = "Este partido fue eliminado o no pertenece al torneo activo.",
                        actionLabel = "Volver",
                        onAction = onBack
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Scoreboard Card
                    item {
                        ScoreboardCard(
                            match = match,
                            homeTeam = homeTeam,
                            awayTeam = awayTeam,
                            status = status
                        )
                    }

                    // Read-only notice when locked or guest
                    if (!isAdmin) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isGuestSession) "Acceso de invitado (Solo lectura)" else "Partido en solo lectura",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = "Solo el administrador puede subir marcadores, goles, tarjetas o editar partidos.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    if (!isGuestSession) {
                                        TextButton(
                                            onClick = onRequestAdminUnlock,
                                            modifier = Modifier.testTag("unlock_admin_match_button")
                                        ) {
                                            Text("Desbloquear")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary Planilla & Status Controls
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenSheetPreview,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_sheet_preview_button")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Planilla PDF", maxLines = 1)
                            }

                            if (isAdmin && status == MatchStatus.PROGRAMADO) {
                                Button(
                                    onClick = {
                                        onUpdateLiveState(
                                            MatchStatus.EN_JUEGO,
                                            match.homeGoals.toInt(),
                                            match.awayGoals.toInt(),
                                            match.notes,
                                            "Partido iniciado"
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("start_match_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Iniciar", maxLines = 1)
                                }
                            } else if (isAdmin && status == MatchStatus.EN_JUEGO) {
                                Button(
                                    onClick = { showFinalizeConfirm = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("finalize_match_button")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Finalizar", maxLines = 1)
                                }
                            }
                        }
                    }

                    // Quick Action Buttons for Events (when admin and not finalized)
                    if (isAdmin && !isFinalized) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { eventDialogType = MatchEventType.GOL },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_goal_event_button")
                                ) {
                                    Icon(Icons.Default.SportsSoccer, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Anotar Gol")
                                }
                                OutlinedButton(
                                    onClick = { eventDialogType = MatchEventType.AMARILLA },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_card_event_button")
                                ) {
                                    Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tarjeta")
                                }
                            }
                        }
                    }

                    // Match Events Timeline
                    item {
                        Text(
                            text = "ACTA DE INCIDENCIAS (${matchEvents.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    if (matchEvents.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = if (isFinalized) {
                                        "No se registraron incidencias individuales en este partido."
                                    } else {
                                        "Registra goles y tarjetas para alimentar automáticamente la tabla de goleadores y la planilla oficial."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(matchEvents.sortedBy { it.minute }, key = { it.id }) { event ->
                            MatchEventRow(
                                event = event,
                                teamName = if (event.teamId == match.homeTeamId) {
                                    homeTeam?.shortName ?: "LOC"
                                } else {
                                    awayTeam?.shortName ?: "VIS"
                                },
                                canDelete = isAdmin && !isFinalized,
                                onDelete = { onDeleteEvent(event) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (isAdmin) {
        eventDialogType?.let { initialType ->
            if (match != null) {
                LogMatchEventDialog(
                    match = match,
                    homePlayers = homePlayers,
                    awayPlayers = awayPlayers,
                    initialEventType = initialType,
                    onDismiss = { eventDialogType = null },
                    onSave = { teamId, playerId, playerName, jersey, type, minute, ownGoal ->
                        eventDialogType = null
                        onAddEvent(teamId, playerId, playerName, jersey, type, minute, ownGoal)
                    }
                )
            }
        }

        if (showEditSchedule && match != null) {
            val teamsList = listOfNotNull(homeTeam, awayTeam)
            MatchFormDialog(
                teams = teamsList,
                defaultVenue = match.venue,
                existing = match,
                onDismiss = { showEditSchedule = false },
                onSave = { matchday, stage, _, _, venue, referee, scheduledMillis ->
                    showEditSchedule = false
                    onUpdateSchedule(matchday, stage, venue, referee, scheduledMillis, match.notes)
                }
            )
        }

        if (showFinalizeConfirm && match != null) {
            AlertDialog(
                onDismissRequest = { showFinalizeConfirm = false },
                title = { Text("Finalizar partido") },
                text = {
                    Text(
                        "El resultado oficial ${match.homeTeamName} ${match.homeGoals} - ${match.awayGoals} ${match.awayTeamName} quedará cerrado y se sumará a la Tabla de Posiciones."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showFinalizeConfirm = false
                            onUpdateLiveState(
                                MatchStatus.FINALIZADO,
                                match.homeGoals.toInt(),
                                match.awayGoals.toInt(),
                                match.notes,
                                "Partido finalizado y sumado a la tabla"
                            )
                        },
                        modifier = Modifier.testTag("confirm_finalize_match_button")
                    ) {
                        Text("Finalizar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showFinalizeConfirm = false }) { Text("Cancelar") }
                }
            )
        }

        if (showDeleteConfirm && match != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Eliminar partido") },
                text = { Text("Se eliminará este partido y todas sus incidencias registradas.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirm = false
                            onDeleteMatch()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
                }
            )
        }
    }
}

@Composable
private fun ScoreboardCard(
    match: FutsalMatch,
    homeTeam: Team?,
    awayTeam: Team?,
    status: MatchStatus
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val darkPrimary = ThemeColorUtils.darken(primaryColor, 0.50f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(darkPrimary, primaryColor)
                    )
                )
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatMatchDateTime(match.scheduledMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    MatchStatusBadge(status = status)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TeamCrestBadge(
                            shortName = homeTeam?.shortName ?: match.homeTeamName.take(3),
                            colorHex = homeTeam?.colorHex ?: "#0E7C5B",
                            crestBase64 = homeTeam?.crestBase64.orEmpty(),
                            size = 48.dp
                        )
                        Text(
                            text = match.homeTeamName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${match.homeGoals} - ${match.awayGoals}",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TeamCrestBadge(
                            shortName = awayTeam?.shortName ?: match.awayTeamName.take(3),
                            colorHex = awayTeam?.colorHex ?: "#D97706",
                            crestBase64 = awayTeam?.crestBase64.orEmpty(),
                            size = 48.dp
                        )
                        Text(
                            text = match.awayTeamName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val metaParts = buildList {
                    if (match.venue.isNotBlank()) add("Cancha: ${match.venue}")
                    if (match.refereeName.isNotBlank()) add("Árbitro: ${match.refereeName}")
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString("  •  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchEventRow(
    event: MatchEvent,
    teamName: String,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val type = MatchEventType.fromRaw(event.eventType)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${event.minute}'",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            EventBadgeIcon(type)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "#${event.jerseyNumber} ${event.playerName}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "$teamName • ${type.label}${if (event.ownGoal) " (Autogol)" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar incidencia",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
