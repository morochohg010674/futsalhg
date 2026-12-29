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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DEFAULT_TOURNAMENT_CATEGORY
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.data.model.Team
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlayerFormDialog
import com.example.ui.components.TeamCrestBadge
import com.example.ui.components.TeamFormDialog
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TrophyGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamDetailScreen(
    team: Team?,
    players: List<Player>,
    events: List<MatchEvent>,
    defaultMaxPlayers: Int = 12,
    categories: List<String> = listOf(DEFAULT_TOURNAMENT_CATEGORY),
    isTwoGroups: Boolean = false,
    isAdmin: Boolean = true,
    isGuestSession: Boolean = false,
    onRequestAdminUnlock: () -> Unit = {},
    onBack: () -> Unit,
    onUpdateTeam: (
        name: String,
        shortName: String,
        coachName: String,
        colorHex: String,
        crestBase64: String,
        maxPlayers: Int,
        category: String,
        group: String
    ) -> Unit,
    onDeleteTeam: () -> Unit,
    onAddPlayer: (
        name: String,
        jersey: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String,
        nationalId: String
    ) -> Unit,
    onUpdatePlayer: (
        playerId: String,
        name: String,
        jersey: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String,
        nationalId: String
    ) -> Unit,
    onDeletePlayer: (playerId: String) -> Unit
) {
    var showAddPlayer by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var showEditTeam by remember { mutableStateOf(false) }
    var showDeleteTeamConfirm by remember { mutableStateOf(false) }

    val maxAllowed = team?.maxPlayers?.toInt()?.coerceIn(5, 30) ?: defaultMaxPlayers.coerceIn(5, 30)
    val isRosterFull = team != null && players.size >= maxAllowed

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(team?.name ?: "Equipo", maxLines = 1) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("team_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (team != null && isAdmin) {
                        IconButton(
                            onClick = { showEditTeam = true },
                            modifier = Modifier.testTag("edit_team_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar equipo")
                        }
                        IconButton(
                            onClick = { showDeleteTeamConfirm = true },
                            modifier = Modifier.testTag("delete_team_button")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Eliminar equipo",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (team != null && isAdmin && !isRosterFull) {
                ExtendedFloatingActionButton(
                    onClick = { showAddPlayer = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Jugador") },
                    modifier = Modifier.testTag("add_player_fab")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (team == null) {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        title = "Equipo no encontrado",
                        subtitle = "Es posible que este equipo haya sido eliminado.",
                        actionLabel = "Volver",
                        onAction = onBack
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 800.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        TeamHeaderCard(
                            team = team,
                            playerCount = players.size,
                            maxAllowed = maxAllowed,
                            isRosterFull = isRosterFull,
                            fallbackCategory = categories.firstOrNull() ?: DEFAULT_TOURNAMENT_CATEGORY,
                            isTwoGroups = isTwoGroups
                        )
                    }

                    item {
                        if (isAdmin) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Acceso de Administrador • Solo el administrador puede cargar jugadores en la nómina.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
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
                                            text = if (isGuestSession) "Acceso de invitado (Solo lectura)" else "Nómina en solo lectura",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = "Únicamente el administrador puede cargar jugadores en las nóminas de los equipos.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    if (!isGuestSession) {
                                        TextButton(
                                            onClick = onRequestAdminUnlock,
                                            modifier = Modifier.testTag("unlock_admin_roster_button")
                                        ) {
                                            Text("Desbloquear")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isRosterFull) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Cupo completo (${players.size}/$maxAllowed)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "El equipo alcanzó el máximo de jugadores permitido.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    if (isAdmin) {
                                        TextButton(
                                            onClick = { showEditTeam = true },
                                            modifier = Modifier.testTag("adjust_team_limit_button")
                                        ) {
                                            Text("Ajustar límite")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (players.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Nómina vacía",
                                subtitle = if (isAdmin) {
                                    "Agrega jugadores con su cédula, fecha de nacimiento, dorsal y posición para incluirlos en las planillas de juego."
                                } else {
                                    "Únicamente el administrador puede cargar jugadores en las nóminas de los equipos."
                                },
                                actionLabel = if (isAdmin) "Agregar Jugador" else null,
                                actionTag = "empty_add_player_button",
                                onAction = if (isAdmin) ({ showAddPlayer = true }) else null
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "NÓMINA OFICIAL (${players.size}/$maxAllowed)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                            )
                        }
                        items(players.sortedBy { it.jerseyNumber }, key = { it.id }) { player ->
                            val playerGoals = events.count {
                                it.playerId == player.id &&
                                    MatchEventType.fromRaw(it.eventType) == MatchEventType.GOL &&
                                    !it.ownGoal
                            }
                            PlayerCard(
                                player = player,
                                teamColorHex = team.colorHex,
                                goals = playerGoals,
                                canManage = isAdmin,
                                onEdit = { editingPlayer = player },
                                onDelete = { onDeletePlayer(player.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (isAdmin) {
        if (showAddPlayer) {
            PlayerFormDialog(
                onDismiss = { showAddPlayer = false },
                onSave = { name, jersey, pos, cap, birthDate, nationalId ->
                    showAddPlayer = false
                    onAddPlayer(name, jersey, pos, cap, birthDate, nationalId)
                }
            )
        }

        editingPlayer?.let { player ->
            PlayerFormDialog(
                existing = player,
                onDismiss = { editingPlayer = null },
                onSave = { name, jersey, pos, cap, birthDate, nationalId ->
                    editingPlayer = null
                    onUpdatePlayer(player.id, name, jersey, pos, cap, birthDate, nationalId)
                }
            )
        }

        if (showEditTeam && team != null) {
            val teamFallbackCat = categories.firstOrNull() ?: DEFAULT_TOURNAMENT_CATEGORY
            TeamFormDialog(
                existing = team,
                defaultMaxPlayers = defaultMaxPlayers,
                categories = categories,
                defaultCategory = team.resolvedCategory(teamFallbackCat),
                isTwoGroups = isTwoGroups,
                defaultGroup = team.resolvedGroup(),
                onDismiss = { showEditTeam = false },
                onSave = { name, short, coach, color, crestBase64, maxPlayers, category, group ->
                    showEditTeam = false
                    onUpdateTeam(name, short, coach, color, crestBase64, maxPlayers, category, group)
                }
            )
        }

        if (showDeleteTeamConfirm && team != null) {
            AlertDialog(
                onDismissRequest = { showDeleteTeamConfirm = false },
                title = { Text("Eliminar equipo") },
                text = {
                    Text("Se eliminará a ${team.name} y todos sus jugadores registrados. Esta acción no se puede deshacer.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteTeamConfirm = false
                            onDeleteTeam()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteTeamConfirm = false }) { Text("Cancelar") }
                }
            )
        }
    }
}

@Composable
private fun TeamHeaderCard(
    team: Team,
    playerCount: Int,
    maxAllowed: Int,
    isRosterFull: Boolean,
    fallbackCategory: String,
    isTwoGroups: Boolean
) {
    val color = parseHexColor(team.colorHex)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TeamCrestBadge(
                shortName = team.shortName,
                colorHex = team.colorHex,
                crestBase64 = team.crestBase64,
                size = 56.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(team.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = buildString {
                        append("Cat. ${team.resolvedCategory(fallbackCategory)}")
                        if (isTwoGroups) append(" • Grupo ${team.resolvedGroup()}")
                        append(" • ")
                        append(if (team.coachName.isNotBlank()) "DT: ${team.coachName}" else "Sin DT asignado")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = if (isRosterFull) MaterialTheme.colorScheme.secondaryContainer else color.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "$playerCount / $maxAllowed jug.",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (isRosterFull) MaterialTheme.colorScheme.onSecondaryContainer else color,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerCard(
    player: Player,
    teamColorHex: String,
    goals: Int,
    canManage: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = parseHexColor(teamColorHex)
    val pos = PlayerPosition.fromRaw(player.position)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${player.jerseyNumber}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(player.name, style = MaterialTheme.typography.titleSmall)
                    if (player.captain) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Capitán",
                            tint = TrophyGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = pos.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (goals > 0) {
                        Text(
                            text = "• $goals ${if (goals == 1) "gol" else "goles"}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (player.suspendedMatches > 0L) {
                        Text(
                            text = "• Susp. ${player.suspendedMatches} ${if (player.suspendedMatches == 1L) "partido" else "partidos"}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Text(
                    text = "C.I.: ${player.nationalId.ifBlank { "Sin C.I." }} • Nac.: ${player.birthDate.ifBlank { "Sin F. nac." }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canManage) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_player_${player.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar jugador")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_player_${player.id}")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar jugador",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
