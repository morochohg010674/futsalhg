package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapVert
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppThemeConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.DEFAULT_TOURNAMENT_CATEGORY
import com.example.data.model.DefaultCategoryPresets
import com.example.data.model.FutsalMatch
import com.example.data.model.GuestInviteLinks
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentStatus
import com.example.ui.theme.AppBackgroundSwatches
import com.example.ui.theme.AppColorSwatch
import com.example.ui.theme.AppPrimaryColorSwatches
import com.example.ui.theme.AppSecondaryColorSwatches
import com.example.ui.theme.AppThemePresets
import com.example.ui.theme.CardBlue
import com.example.ui.theme.CardRed
import com.example.ui.theme.CardYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.TeamColorPalette
import com.example.ui.theme.ThemeColorUtils
import com.example.ui.theme.TrophyGold
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun parseHexColor(hex: String, fallback: Color = PitchEmerald): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun formatMatchDateTime(millis: Long): String {
    if (millis <= 0L) return "Por programar"
    return SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("es-ES")).format(Date(millis))
}

private fun defaultScheduledMillis(hour: Int = 9, minute: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun formatDateOnly(millis: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("es-ES")).format(Date(millis))
}

private fun formatTimeOnly(millis: Long): String {
    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-ES")).format(Date(millis))
}

private fun localMillisToUtcDateMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH)
        )
    }
    return utc.timeInMillis
}

private fun applyUtcDateToLocalMillis(utcDateMillis: Long, currentLocalMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcDateMillis }
    val local = Calendar.getInstance().apply {
        timeInMillis = currentLocalMillis
        set(Calendar.YEAR, utc.get(Calendar.YEAR))
        set(Calendar.MONTH, utc.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
    }
    return local.timeInMillis
}

private fun applyTimeToLocalMillis(hour: Int, minute: Int, currentLocalMillis: Long): Long {
    val local = Calendar.getInstance().apply {
        timeInMillis = currentLocalMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return local.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateAndTimeSelectorRow(
    scheduledMillis: Long,
    onScheduledMillisChange: (Long) -> Unit,
    dateButtonTag: String,
    timeButtonTag: String
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier
                .weight(1.15f)
                .testTag(dateButtonTag)
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(formatDateOnly(scheduledMillis), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { showTimePicker = true },
            modifier = Modifier
                .weight(0.85f)
                .testTag(timeButtonTag)
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(formatTimeOnly(scheduledMillis), maxLines = 1)
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcDateMillis(scheduledMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            onScheduledMillisChange(applyUtcDateToLocalMillis(utcMillis, scheduledMillis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(scheduledMillis) {
            Calendar.getInstance().apply { timeInMillis = scheduledMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Seleccionar hora") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onScheduledMillisChange(
                            applyTimeToLocalMillis(
                                timePickerState.hour,
                                timePickerState.minute,
                                scheduledMillis
                            )
                        )
                        showTimePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun TeamCrestBadge(
    shortName: String,
    colorHex: String,
    crestBase64: String = "",
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = parseHexColor(colorHex)
    val crestBitmap = remember(crestBase64) {
        TeamCrestImageHelper.decodeCrestImageBitmap(crestBase64)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(if (crestBitmap != null) Color.White else bgColor)
            .then(
                if (crestBitmap != null) {
                    Modifier.border(1.dp, bgColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (crestBitmap != null) {
            Image(
                bitmap = crestBitmap,
                contentDescription = "Escudo $shortName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = shortName.take(3).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MatchStatusBadge(status: MatchStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        MatchStatus.PROGRAMADO -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        MatchStatus.EN_JUEGO -> CardRed.copy(alpha = 0.14f) to CardRed
        MatchStatus.FINALIZADO -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    actionTag: String = "empty_action_button",
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_clipboard),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsSoccer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag(actionTag)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TournamentFormDialog(
    existing: Tournament? = null,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (
        name: String,
        season: String,
        venue: String,
        winPts: Int,
        drawPts: Int,
        lossPts: Int,
        maxPlayersPerTeam: Int,
        categories: List<String>,
        format: TournamentFormat,
        status: TournamentStatus
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var season by remember { mutableStateOf(existing?.season ?: "2026") }
    var venue by remember { mutableStateOf(existing?.venue ?: "") }
    var winPts by remember { mutableStateOf((existing?.winPoints ?: 3L).toString()) }
    var drawPts by remember { mutableStateOf((existing?.drawPoints ?: 1L).toString()) }
    var lossPts by remember { mutableStateOf((existing?.lossPoints ?: 0L).toString()) }
    var maxPlayersPerTeam by remember {
        mutableStateOf((existing?.maxPlayersPerTeam ?: 12L).toString())
    }
    var selectedCategories by remember(existing) {
        mutableStateOf(existing?.resolvedCategories() ?: listOf(DEFAULT_TOURNAMENT_CATEGORY))
    }
    var selectedFormat by remember(existing) {
        mutableStateOf(existing?.resolvedFormat() ?: TournamentFormat.SINGLE_GROUP_1_ROUND)
    }
    var customCategory by remember { mutableStateOf("") }
    var status by remember {
        mutableStateOf(
            existing?.let { TournamentStatus.fromRaw(it.status) } ?: TournamentStatus.ACTIVE
        )
    }

    val isValid = name.trim().length in 2..80 &&
        season.trim().length in 1..30 &&
        (winPts.toIntOrNull() ?: -1) in 1..10 &&
        (drawPts.toIntOrNull() ?: -1) in 0..5 &&
        (lossPts.toIntOrNull() ?: -1) in 0..5 &&
        (maxPlayersPerTeam.toIntOrNull() ?: -1) in 5..30 &&
        selectedCategories.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = TrophyGold) },
        title = {
            Text(if (existing == null) "Nuevo Torneo de Futsal" else "Editar Torneo")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Nombre del torneo *") },
                    placeholder = { Text("Ej: Torneo Apertura Sub 9") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_name_input")
                )
                OutlinedTextField(
                    value = season,
                    onValueChange = { if (it.length <= 30) season = it },
                    label = { Text("Temporada / Edición *") },
                    placeholder = { Text("Ej: 2026-I") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_season_input")
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { if (it.length <= 100) venue = it },
                    label = { Text("Sede o Coliseo") },
                    placeholder = { Text("Ej: Polideportivo Central") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_venue_input")
                )
                OutlinedTextField(
                    value = maxPlayersPerTeam,
                    onValueChange = { maxPlayersPerTeam = it.filter(Char::isDigit).take(2) },
                    label = { Text("Máx. jugadores por equipo (5-30) *") },
                    placeholder = { Text("Ej: 12") },
                    supportingText = { Text("Tope predeterminado al registrar cada equipo") },
                    isError = maxPlayersPerTeam.isNotEmpty() && (maxPlayersPerTeam.toIntOrNull() ?: -1) !in 5..30,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_max_players_input")
                )

                Text(
                    text = "Categorías del torneo *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val allChipOptions = (DefaultCategoryPresets + selectedCategories).distinct()
                    allChipOptions.forEach { cat ->
                        val isSelected = selectedCategories.any { it.equals(cat, ignoreCase = true) }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    if (selectedCategories.size > 1) {
                                        selectedCategories = selectedCategories.filterNot {
                                            it.equals(cat, ignoreCase = true)
                                        }
                                    }
                                } else if (selectedCategories.size < 15) {
                                    selectedCategories = selectedCategories + cat
                                }
                            },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("tournament_category_chip_$cat")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { if (it.length <= 30) customCategory = it },
                        label = { Text("Otra categoría") },
                        placeholder = { Text("Ej: Sub 17") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tournament_custom_category_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val clean = customCategory.trim()
                            if (clean.isNotEmpty() &&
                                selectedCategories.none { it.equals(clean, ignoreCase = true) } &&
                                selectedCategories.size < 15
                            ) {
                                selectedCategories = selectedCategories + clean
                            }
                            customCategory = ""
                        },
                        enabled = customCategory.trim().isNotEmpty() && selectedCategories.size < 15,
                        modifier = Modifier.testTag("add_custom_category_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar categoría", modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    text = "Orden de categorías (${selectedCategories.size}/15)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    selectedCategories.forEachIndexed { idx, cat ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. $cat",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val mutable = selectedCategories.toMutableList()
                                            mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                                            selectedCategories = mutable
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("tournament_move_cat_up_$cat")
                                ) {
                                    Icon(
                                        Icons.Default.ArrowUpward,
                                        contentDescription = "Subir $cat",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < selectedCategories.lastIndex) {
                                            val mutable = selectedCategories.toMutableList()
                                            mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                                            selectedCategories = mutable
                                        }
                                    },
                                    enabled = idx < selectedCategories.lastIndex,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("tournament_move_cat_down_$cat")
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDownward,
                                        contentDescription = "Bajar $cat",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (selectedCategories.size > 1) {
                                            selectedCategories = selectedCategories.filterIndexed { i, _ -> i != idx }
                                        }
                                    },
                                    enabled = selectedCategories.size > 1,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("tournament_remove_cat_$cat")
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Quitar $cat",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Tipo / Formato del torneo *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TournamentFormat.entries.forEach { fmt ->
                        val isFmtSelected = selectedFormat == fmt
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFmtSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            border = BorderStroke(
                                width = if (isFmtSelected) 1.5.dp else 1.dp,
                                color = if (isFmtSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedFormat = fmt }
                                .testTag("tournament_format_${fmt.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = fmt.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isFmtSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isFmtSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = fmt.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isFmtSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Seleccionado",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (existing == null) {
                    Text(
                        text = "Sistema de puntuación",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = winPts,
                            onValueChange = { winPts = it.filter(Char::isDigit).take(2) },
                            label = { Text("Victoria") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = drawPts,
                            onValueChange = { drawPts = it.filter(Char::isDigit).take(1) },
                            label = { Text("Empate") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lossPts,
                            onValueChange = { lossPts = it.filter(Char::isDigit).take(1) },
                            label = { Text("Derrota") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TournamentStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_delete_tournament_button")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Eliminar torneo")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        season.trim(),
                        venue.trim(),
                        winPts.toIntOrNull() ?: 3,
                        drawPts.toIntOrNull() ?: 1,
                        lossPts.toIntOrNull() ?: 0,
                        (maxPlayersPerTeam.toIntOrNull() ?: 12).coerceIn(5, 30),
                        selectedCategories,
                        selectedFormat,
                        status
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_tournament_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamFormDialog(
    existing: Team? = null,
    defaultMaxPlayers: Int = 12,
    categories: List<String> = listOf(DEFAULT_TOURNAMENT_CATEGORY),
    defaultCategory: String = DEFAULT_TOURNAMENT_CATEGORY,
    isTwoGroups: Boolean = false,
    defaultGroup: String = "A",
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        shortName: String,
        coachName: String,
        colorHex: String,
        crestBase64: String,
        maxPlayers: Int,
        category: String,
        group: String
    ) -> Unit
) {
    val context = LocalContext.current
    val initialMax = (existing?.maxPlayers?.toInt() ?: defaultMaxPlayers).coerceIn(5, 30)
    val categoryOptions = remember(categories, existing, defaultCategory) {
        (categories + listOfNotNull(existing?.category?.trim()?.takeIf { it.isNotBlank() }) + defaultCategory)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var shortName by remember { mutableStateOf(existing?.shortName ?: "") }
    var coachName by remember { mutableStateOf(existing?.coachName ?: "") }
    var maxPlayers by remember { mutableStateOf(initialMax.toString()) }
    var selectedCategory by remember(existing, defaultCategory) {
        mutableStateOf(
            existing?.category?.trim()?.ifBlank { defaultCategory }
                ?: defaultCategory.ifBlank { categoryOptions.firstOrNull() ?: DEFAULT_TOURNAMENT_CATEGORY }
        )
    }
    var selectedGroup by remember(existing, defaultGroup) {
        mutableStateOf(
            existing?.resolvedGroup() ?: if (defaultGroup.equals("B", ignoreCase = true)) "B" else "A"
        )
    }
    var selectedColor by remember { mutableStateOf(existing?.colorHex ?: TeamColorPalette.first()) }
    var crestBase64 by remember { mutableStateOf(existing?.crestBase64 ?: "") }
    var crestError by remember { mutableStateOf<String?>(null) }

    val crestPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = TeamCrestImageHelper.encodeCrestUriToBase64(context, uri)
            if (encoded != null) {
                crestBase64 = encoded
                crestError = null
            } else {
                crestError = "No se pudo procesar la imagen seleccionada."
            }
        }
    }

    val isValid = name.trim().length in 2..60 &&
        shortName.trim().length in 2..5 &&
        (maxPlayers.toIntOrNull() ?: -1) in 5..30

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Registrar Equipo" else "Editar Equipo") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TeamCrestBadge(
                        shortName = shortName.ifBlank { "EQ" },
                        colorHex = selectedColor,
                        crestBase64 = crestBase64,
                        size = 60.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Escudo del club",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    crestPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("upload_crest_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (crestBase64.isBlank()) "Cargar escudo" else "Cambiar")
                            }
                            if (crestBase64.isNotBlank()) {
                                IconButton(
                                    onClick = { crestBase64 = "" },
                                    modifier = Modifier.testTag("remove_crest_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Quitar escudo",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
                if (crestError != null) {
                    Text(
                        text = crestError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 60) {
                            name = it
                            if (existing == null && shortName.isBlank() && it.trim().length >= 3) {
                                shortName = it.trim().filter(Char::isLetterOrDigit).take(3).uppercase()
                            }
                        }
                    },
                    label = { Text("Nombre del equipo *") },
                    placeholder = { Text("Ej: Atlético Norte") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_name_input")
                )
                OutlinedTextField(
                    value = shortName,
                    onValueChange = {
                        shortName = it.uppercase().filter(Char::isLetterOrDigit).take(5)
                    },
                    label = { Text("Sigla (2-5 letras) *") },
                    placeholder = { Text("Ej: ATN") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_short_input")
                )
                OutlinedTextField(
                    value = coachName,
                    onValueChange = { if (it.length <= 60) coachName = it },
                    label = { Text("Director Técnico (DT)") },
                    placeholder = { Text("Nombre del entrenador") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_coach_input")
                )
                OutlinedTextField(
                    value = maxPlayers,
                    onValueChange = { maxPlayers = it.filter(Char::isDigit).take(2) },
                    label = { Text("Máx. jugadores en plantilla (5-30) *") },
                    placeholder = { Text("Ej: 12") },
                    isError = maxPlayers.isNotEmpty() && (maxPlayers.toIntOrNull() ?: -1) !in 5..30,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_max_players_input")
                )
                Text(
                    text = "Categoría *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoryOptions.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory.equals(cat, ignoreCase = true),
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("team_category_chip_$cat")
                        )
                    }
                }
                if (isTwoGroups) {
                    Text(
                        text = "Grupo del torneo *",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B").forEach { grp ->
                            FilterChip(
                                selected = selectedGroup == grp,
                                onClick = { selectedGroup = grp },
                                label = { Text("Grupo $grp") },
                                modifier = Modifier.testTag("team_group_chip_$grp")
                            )
                        }
                    }
                }
                Text(
                    text = "Color de camiseta",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TeamColorPalette.forEach { hex ->
                        val c = parseHexColor(hex)
                        val selected = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Color seleccionado",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        shortName.trim(),
                        coachName.trim(),
                        selectedColor,
                        crestBase64,
                        (maxPlayers.toIntOrNull() ?: initialMax).coerceIn(5, 30),
                        selectedCategory.trim().ifBlank { DEFAULT_TOURNAMENT_CATEGORY },
                        selectedGroup
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_team_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlayerFormDialog(
    existing: Player? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        jerseyNumber: Int,
        position: PlayerPosition,
        captain: Boolean,
        birthDate: String,
        nationalId: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var jersey by remember { mutableStateOf((existing?.jerseyNumber ?: 10L).toString()) }
    var birthDate by remember { mutableStateOf(existing?.birthDate ?: "") }
    var nationalId by remember { mutableStateOf(existing?.nationalId ?: "") }
    var showBirthDatePicker by remember { mutableStateOf(false) }
    var position by remember {
        mutableStateOf(
            existing?.let { PlayerPosition.fromRaw(it.position) } ?: PlayerPosition.ALA
        )
    }
    var captain by remember { mutableStateOf(existing?.captain ?: false) }

    val jerseyInt = jersey.toIntOrNull()
    val cleanBirthDate = birthDate.trim()
    val cleanNationalId = nationalId.trim()
    val isValid = name.trim().length in 2..60 &&
        jerseyInt != null &&
        jerseyInt in 1..99 &&
        cleanBirthDate.length in 1..15 &&
        cleanNationalId.length in 1..25

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Agregar Jugador" else "Editar Jugador") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Nombre completo *") },
                    placeholder = { Text("Ej: Mateo Silva") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_name_input")
                )
                OutlinedTextField(
                    value = nationalId,
                    onValueChange = { if (it.length <= 25) nationalId = it },
                    label = { Text("N° Cédula de identidad *") },
                    placeholder = { Text("Ej: 12345678") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_national_id_input")
                )
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { if (it.length <= 15) birthDate = it },
                    label = { Text("Fecha de nacimiento *") },
                    placeholder = { Text("dd/mm/aaaa") },
                    trailingIcon = {
                        IconButton(
                            onClick = { showBirthDatePicker = true },
                            modifier = Modifier.testTag("pick_player_birthdate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Seleccionar fecha de nacimiento"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_birthdate_input")
                )
                OutlinedTextField(
                    value = jersey,
                    onValueChange = { jersey = it.filter(Char::isDigit).take(2) },
                    label = { Text("Número de dorsal (1-99) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_jersey_input")
                )
                Text(
                    text = "Posición",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = position == pos,
                            onClick = { position = pos },
                            label = { Text(pos.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { captain = !captain }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = captain, onCheckedChange = { captain = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Capitán del equipo", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        jerseyInt ?: 10,
                        position,
                        captain,
                        cleanBirthDate,
                        cleanNationalId
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_player_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    if (showBirthDatePicker) {
        val parsedInitialUtc = remember(birthDate) {
            try {
                val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                fmt.parse(birthDate.trim())?.time
            } catch (_: Exception) {
                null
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = parsedInitialUtc)
        DatePickerDialog(
            onDismissRequest = { showBirthDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            birthDate = fmt.format(Date(utcMillis))
                        }
                        showBirthDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBirthDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchFormDialog(
    teams: List<Team>,
    defaultVenue: String,
    existing: FutsalMatch? = null,
    onDismiss: () -> Unit,
    onSave: (
        matchday: Int,
        stageLabel: String,
        homeTeam: Team?,
        awayTeam: Team?,
        venue: String,
        referee: String,
        scheduledMillis: Long
    ) -> Unit
) {
    var matchdayStr by remember { mutableStateOf((existing?.matchday ?: 1L).toString()) }
    var stageLabel by remember { mutableStateOf(existing?.stageLabel ?: "Jornada 1") }
    var venue by remember { mutableStateOf(existing?.venue?.ifBlank { defaultVenue } ?: defaultVenue) }
    var referee by remember { mutableStateOf(existing?.refereeName ?: "") }
    var scheduledMillis by remember {
        mutableLongStateOf(
            existing?.scheduledMillis?.takeIf { it > 0L } ?: defaultScheduledMillis()
        )
    }

    var homeTeam by remember {
        mutableStateOf(
            if (existing != null) teams.firstOrNull { it.id == existing.homeTeamId }
            else teams.firstOrNull()
        )
    }
    var awayTeam by remember {
        mutableStateOf(
            if (existing != null) teams.firstOrNull { it.id == existing.awayTeamId }
            else teams.getOrNull(1)
        )
    }
    var homeExpanded by remember { mutableStateOf(false) }
    var awayExpanded by remember { mutableStateOf(false) }

    val matchdayInt = matchdayStr.toIntOrNull() ?: 1
    val isValid = matchdayInt in 1..100 &&
        stageLabel.trim().isNotEmpty() &&
        (existing != null || (homeTeam != null && awayTeam != null && homeTeam?.id != awayTeam?.id))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Programar Partido" else "Editar Horario y Cancha") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing == null) {
                    ExposedDropdownMenuBox(
                        expanded = homeExpanded,
                        onExpandedChange = { homeExpanded = !homeExpanded }
                    ) {
                        OutlinedTextField(
                            value = homeTeam?.name ?: "Seleccionar equipo local",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Equipo Local *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = homeExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = homeExpanded,
                            onDismissRequest = { homeExpanded = false }
                        ) {
                            teams.forEach { team ->
                                DropdownMenuItem(
                                    text = { Text(team.name) },
                                    onClick = {
                                        homeTeam = team
                                        homeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = awayExpanded,
                        onExpandedChange = { awayExpanded = !awayExpanded }
                    ) {
                        OutlinedTextField(
                            value = awayTeam?.name ?: "Seleccionar equipo visitante",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Equipo Visitante *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = awayExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = awayExpanded,
                            onDismissRequest = { awayExpanded = false }
                        ) {
                            teams.forEach { team ->
                                DropdownMenuItem(
                                    text = { Text(team.name) },
                                    onClick = {
                                        awayTeam = team
                                        awayExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (homeTeam != null && awayTeam != null && homeTeam?.id == awayTeam?.id) {
                        Text(
                            text = "El equipo local y visitante deben ser distintos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = matchdayStr,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit).take(3)
                            matchdayStr = clean
                            val num = clean.toIntOrNull()
                            if (existing == null && num != null) {
                                stageLabel = "Jornada $num"
                            }
                        },
                        label = { Text("N° Jornada") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        value = stageLabel,
                        onValueChange = { if (it.length <= 40) stageLabel = it },
                        label = { Text("Fase / Etiqueta *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }

                Text(
                    text = "Fecha y hora del partido *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateAndTimeSelectorRow(
                    scheduledMillis = scheduledMillis,
                    onScheduledMillisChange = { scheduledMillis = it },
                    dateButtonTag = "match_date_picker_button",
                    timeButtonTag = "match_time_picker_button"
                )

                OutlinedTextField(
                    value = venue,
                    onValueChange = { if (it.length <= 100) venue = it },
                    label = { Text("Cancha / Sede") },
                    placeholder = { Text("Ej: Cancha Principal") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("match_venue_input")
                )
                OutlinedTextField(
                    value = referee,
                    onValueChange = { if (it.length <= 60) referee = it },
                    label = { Text("Árbitro asignado") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        matchdayInt.coerceIn(1, 100),
                        stageLabel.trim(),
                        homeTeam,
                        awayTeam,
                        venue.trim(),
                        referee.trim(),
                        scheduledMillis
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_match_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenerateFixtureDialog(
    teamCount: Int,
    defaultVenue: String,
    tournamentFormat: TournamentFormat = TournamentFormat.SINGLE_GROUP_1_ROUND,
    groupACount: Int = teamCount,
    groupBCount: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (
        doubleRound: Boolean,
        startMillis: Long,
        matchIntervalMinutes: Int,
        daysBetweenMatchdays: Int,
        venue: String
    ) -> Unit
) {
    var doubleRound by remember(tournamentFormat) { mutableStateOf(tournamentFormat.isDoubleRound) }
    var startMillis by remember { mutableLongStateOf(defaultScheduledMillis()) }
    var matchIntervalMinutes by remember { mutableIntStateOf(60) }
    var daysBetweenMatchdays by remember { mutableIntStateOf(7) }
    var venue by remember { mutableStateOf(defaultVenue) }

    val legMult = if (doubleRound) 2 else 1
    val totalMatches = if (tournamentFormat.isTwoGroups) {
        val matchesA = if (groupACount >= 2) (groupACount * (groupACount - 1) / 2) * legMult else 0
        val matchesB = if (groupBCount >= 2) (groupBCount * (groupBCount - 1) / 2) * legMult else 0
        matchesA + matchesB
    } else {
        if (teamCount >= 2) (teamCount * (teamCount - 1) / 2) * legMult else 0
    }
    val rounds = if (tournamentFormat.isTwoGroups) {
        val rA = if (groupACount < 2) 0 else if (groupACount % 2 == 0) groupACount - 1 else groupACount
        val rB = if (groupBCount < 2) 0 else if (groupBCount % 2 == 0) groupBCount - 1 else groupBCount
        maxOf(rA, rB) * legMult
    } else {
        (if (teamCount < 2) 0 else if (teamCount % 2 == 0) teamCount - 1 else teamCount) * legMult
    }

    val intervalOptions = listOf(0 to "Misma hora", 45 to "45 min", 60 to "60 min", 90 to "90 min")
    val roundGapOptions = listOf(1 to "1 día", 3 to "3 días", 7 to "7 días")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generar Fixture Automático") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tournamentFormat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (tournamentFormat.isTwoGroups) {
                            Text(
                                text = "Grupo A: $groupACount eq. • Grupo B: $groupBCount eq. • Clasifican los 2 primeros de cada grupo a semifinales",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Text(
                    text = if (totalMatches > 0) {
                        "Se generarán $totalMatches partidos en $rounds jornadas. Define fecha, hora y cancha:"
                    } else {
                        "Necesitas al menos 2 equipos en el mismo grupo para generar partidos."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (totalMatches > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )

                Text(
                    text = "Fecha y hora de inicio *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateAndTimeSelectorRow(
                    scheduledMillis = startMillis,
                    onScheduledMillisChange = { startMillis = it },
                    dateButtonTag = "fixture_date_picker_button",
                    timeButtonTag = "fixture_time_picker_button"
                )

                OutlinedTextField(
                    value = venue,
                    onValueChange = { if (it.length <= 100) venue = it },
                    label = { Text("Cancha / Sede de juego") },
                    placeholder = { Text("Ej: Cancha 1 - Polideportivo") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fixture_venue_input")
                )

                Text(
                    text = "Intervalo entre partidos de la jornada",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    intervalOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = matchIntervalMinutes == mins,
                            onClick = { matchIntervalMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Frecuencia entre jornadas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roundGapOptions.forEach { (days, label) ->
                        FilterChip(
                            selected = daysBetweenMatchdays == days,
                            onClick = { daysBetweenMatchdays = days },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ida y vuelta (2 vueltas)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (doubleRound) "Dos ruedas completas" else "Una sola rueda",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = doubleRound, onCheckedChange = { doubleRound = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        doubleRound,
                        startMillis,
                        matchIntervalMinutes,
                        daysBetweenMatchdays,
                        venue.trim()
                    )
                },
                enabled = totalMatches > 0,
                modifier = Modifier.testTag("confirm_generate_fixture_button")
            ) {
                Text("Generar ($totalMatches)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenerateKnockoutRoundDialog(
    title: String,
    subtitle: String,
    matchupsSummary: List<String>,
    defaultVenue: String,
    onDismiss: () -> Unit,
    onConfirm: (startMillis: Long, intervalMinutes: Int, venue: String) -> Unit
) {
    var startMillis by remember { mutableLongStateOf(defaultScheduledMillis()) }
    var matchIntervalMinutes by remember { mutableIntStateOf(60) }
    var venue by remember { mutableStateOf(defaultVenue) }
    val intervalOptions = listOf(0 to "Misma hora", 45 to "45 min", 60 to "60 min", 90 to "90 min")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = TrophyGold) },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        matchupsSummary.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Text(
                    text = "Fecha y hora de inicio *",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateAndTimeSelectorRow(
                    scheduledMillis = startMillis,
                    onScheduledMillisChange = { startMillis = it },
                    dateButtonTag = "knockout_date_picker_button",
                    timeButtonTag = "knockout_time_picker_button"
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { if (it.length <= 100) venue = it },
                    label = { Text("Cancha / Sede") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Intervalo entre partidos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    intervalOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = matchIntervalMinutes == mins,
                            onClick = { matchIntervalMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startMillis, matchIntervalMinutes, venue.trim()) },
                modifier = Modifier.testTag("confirm_generate_knockout_button")
            ) {
                Text("Programar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMatchEventDialog(
    match: FutsalMatch,
    homePlayers: List<Player>,
    awayPlayers: List<Player>,
    initialEventType: MatchEventType,
    onDismiss: () -> Unit,
    onSave: (
        teamId: String,
        playerId: String,
        playerName: String,
        jerseyNumber: Int,
        eventType: MatchEventType,
        minute: Int,
        ownGoal: Boolean
    ) -> Unit
) {
    var selectedTeamId by remember { mutableStateOf(match.homeTeamId) }
    var eventType by remember { mutableStateOf(initialEventType) }
    var minuteStr by remember { mutableStateOf("10") }
    var ownGoal by remember { mutableStateOf(false) }

    val activeRoster = remember(selectedTeamId, homePlayers, awayPlayers) {
        (if (selectedTeamId == match.homeTeamId) homePlayers else awayPlayers)
            .sortedBy { it.jerseyNumber }
    }
    var selectedPlayer by remember(activeRoster) { mutableStateOf(activeRoster.firstOrNull()) }
    var manualName by remember { mutableStateOf("") }
    var playerDropdownExpanded by remember { mutableStateOf(false) }

    val minuteInt = minuteStr.toIntOrNull()
    val hasPlayer = selectedPlayer != null || manualName.trim().isNotEmpty()
    val isValid = minuteInt != null && minuteInt in 0..90 && hasPlayer

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (eventType) {
                    MatchEventType.GOL -> "Registrar Gol"
                    else -> "Registrar Tarjeta"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tipo de incidencia", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MatchEventType.entries.forEach { type ->
                        FilterChip(
                            selected = eventType == type,
                            onClick = {
                                eventType = type
                                if (type != MatchEventType.GOL) ownGoal = false
                            },
                            label = {
                                Text(
                                    text = when (type) {
                                        MatchEventType.GOL -> "Gol"
                                        MatchEventType.AMARILLA -> "TA"
                                        MatchEventType.ROJA -> "TR"
                                        MatchEventType.AZUL -> "Azul"
                                    },
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                Text(
                    text = if (eventType == MatchEventType.GOL) "Gol a favor de:" else "Equipo del jugador:",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTeamId == match.homeTeamId,
                        onClick = { selectedTeamId = match.homeTeamId },
                        label = { Text(match.homeTeamName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedTeamId == match.awayTeamId,
                        onClick = { selectedTeamId = match.awayTeamId },
                        label = { Text(match.awayTeamName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (activeRoster.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = playerDropdownExpanded,
                        onExpandedChange = { playerDropdownExpanded = !playerDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedPlayer?.let { "#${it.jerseyNumber} ${it.name}" }
                                ?: "Jugador sin nómina",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Jugador") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = playerDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = playerDropdownExpanded,
                            onDismissRequest = { playerDropdownExpanded = false }
                        ) {
                            activeRoster.forEach { p ->
                                val suspTag = if (p.suspendedMatches > 0L) " (Susp. ${p.suspendedMatches}p)" else ""
                                DropdownMenuItem(
                                    text = { Text("#${p.jerseyNumber} ${p.name}$suspTag") },
                                    onClick = {
                                        selectedPlayer = p
                                        playerDropdownExpanded = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Otro / Sin nómina") },
                                onClick = {
                                    selectedPlayer = null
                                    playerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedPlayer == null) {
                    OutlinedTextField(
                        value = manualName,
                        onValueChange = { if (it.length <= 60) manualName = it },
                        label = { Text("Nombre del jugador *") },
                        placeholder = { Text("Escribe nombre o dorsal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = minuteStr,
                    onValueChange = { minuteStr = it.filter(Char::isDigit).take(2) },
                    label = { Text("Minuto (0-90) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (eventType == MatchEventType.GOL) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { ownGoal = !ownGoal },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = ownGoal, onCheckedChange = { ownGoal = it })
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Autogol (no suma en tabla de goleadores)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = selectedPlayer
                    onSave(
                        selectedTeamId,
                        p?.id ?: "UNASSIGNED",
                        p?.name ?: manualName.trim(),
                        p?.jerseyNumber?.toInt() ?: 0,
                        eventType,
                        minuteInt ?: 1,
                        ownGoal
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_match_event_button")
            ) {
                Text("Registrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun EventBadgeIcon(eventType: MatchEventType) {
    when (eventType) {
        MatchEventType.GOL -> Icon(
            imageVector = Icons.Default.SportsSoccer,
            contentDescription = "Gol",
            tint = PitchEmerald,
            modifier = Modifier.size(20.dp)
        )
        MatchEventType.AMARILLA -> Box(
            modifier = Modifier
                .size(width = 14.dp, height = 18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CardYellow)
        )
        MatchEventType.ROJA -> Box(
            modifier = Modifier
                .size(width = 14.dp, height = 18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CardRed)
        )
        MatchEventType.AZUL -> Box(
            modifier = Modifier
                .size(width = 14.dp, height = 18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CardBlue)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuspensionFormDialog(
    teams: List<Team>,
    players: List<Player>,
    initialPlayer: Player? = null,
    onDismiss: () -> Unit,
    onSave: (playerId: String, suspendedMatches: Int, reason: String) -> Unit
) {
    val teamById = remember(teams) { teams.associateBy { it.id } }
    val sortedPlayers = remember(players, teams) {
        players.sortedWith(
            compareBy<Player> { teamById[it.teamId]?.name?.lowercase() ?: "" }
                .thenBy { it.jerseyNumber }
        )
    }

    var selectedPlayer by remember {
        mutableStateOf(initialPlayer ?: sortedPlayers.firstOrNull())
    }
    var playerExpanded by remember { mutableStateOf(false) }
    var matchesCount by remember {
        mutableIntStateOf(
            initialPlayer?.suspendedMatches?.toInt()?.takeIf { it > 0 } ?: 1
        )
    }
    var reason by remember {
        mutableStateOf(initialPlayer?.suspensionReason ?: "Tarjeta roja directa")
    }

    val quickReasons = listOf("Tarjeta roja directa", "Doble amarilla", "Acumulación de tarjetas", "Falta grave")
    val canSave = selectedPlayer != null && matchesCount in 0..20

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Block, contentDescription = null, tint = CardRed) },
        title = {
            Text(
                if (initialPlayer != null && initialPlayer.suspendedMatches > 0L) {
                    "Editar Suspensión"
                } else {
                    "Registrar Suspensión"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (initialPlayer != null) {
                    val tName = teamById[initialPlayer.teamId]?.name ?: "Equipo"
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "#${initialPlayer.jerseyNumber} ${initialPlayer.name}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = tName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (sortedPlayers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = playerExpanded,
                        onExpandedChange = { playerExpanded = !playerExpanded }
                    ) {
                        val currentLabel = selectedPlayer?.let { p ->
                            val tShort = teamById[p.teamId]?.shortName ?: "EQ"
                            "[$tShort] #${p.jerseyNumber} ${p.name}"
                        } ?: "Selecciona jugador"
                        OutlinedTextField(
                            value = currentLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Jugador *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = playerExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("suspension_player_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = playerExpanded,
                            onDismissRequest = { playerExpanded = false }
                        ) {
                            sortedPlayers.forEach { p ->
                                val tShort = teamById[p.teamId]?.shortName ?: "EQ"
                                DropdownMenuItem(
                                    text = { Text("[$tShort] #${p.jerseyNumber} ${p.name}") },
                                    onClick = {
                                        selectedPlayer = p
                                        if (p.suspendedMatches > 0L) {
                                            matchesCount = p.suspendedMatches.toInt().coerceIn(1, 20)
                                            if (p.suspensionReason.isNotBlank()) reason = p.suspensionReason
                                        }
                                        playerExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Número de partidos de suspensión",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = { if (matchesCount > 0) matchesCount-- },
                        enabled = matchesCount > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("decrement_suspension_button")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar partido")
                    }
                    Surface(
                        color = if (matchesCount > 0) CardRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "$matchesCount ${if (matchesCount == 1) "partido" else "partidos"}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (matchesCount > 0) CardRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    IconButton(
                        onClick = { if (matchesCount < 20) matchesCount++ },
                        enabled = matchesCount < 20,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("increment_suspension_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar partido")
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 80) reason = it },
                    label = { Text("Motivo (opcional)") },
                    placeholder = { Text("Ej: Tarjeta roja directa") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suspension_reason_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickReasons.forEach { preset ->
                        FilterChip(
                            selected = reason == preset,
                            onClick = { reason = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = selectedPlayer ?: return@Button
                    onSave(p.id, matchesCount, reason.trim())
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_suspension_button")
            ) {
                Text(if (matchesCount == 0) "Habilitar" else "Guardar")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialPlayer != null && initialPlayer.suspendedMatches > 0L) {
                    TextButton(
                        onClick = { onSave(initialPlayer.id, 0, "") },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Habilitar (0)")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}

@Composable
fun AppLogoBadge(
    logoBase64: String,
    size: Dp = 36.dp,
    iconPreset: LauncherIconPreset? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePreset = iconPreset ?: remember(context, logoBase64) {
        LauncherIconManager.getCurrentPreset(context)
    }
    val logoBitmap = remember(logoBase64) {
        TeamCrestImageHelper.decodeCrestImageBitmap(logoBase64)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (logoBitmap != null) Color.White else Color(0xFF09331F)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (logoBitmap != null) {
            Image(
                bitmap = logoBitmap,
                contentDescription = "Logo de FUTSALHG",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = activePreset.previewRes),
                contentDescription = "Logo predeterminado de FUTSALHG",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun AppLogoDialog(
    currentAppName: String = DEFAULT_APP_DISPLAY_NAME,
    currentLogoBase64: String,
    currentIconPreset: LauncherIconPreset = LauncherIconPreset.DEFAULT,
    onDismiss: () -> Unit,
    onSave: (
        appName: String,
        logoBase64: String,
        selectedPreset: LauncherIconPreset,
        pinCustomHomeIcon: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var draftAppName by remember(currentAppName) {
        mutableStateOf(currentAppName.ifBlank { DEFAULT_APP_DISPLAY_NAME })
    }
    var draftLogoBase64 by remember(currentLogoBase64) { mutableStateOf(currentLogoBase64) }
    var draftIconPreset by remember(currentIconPreset) { mutableStateOf(currentIconPreset) }
    val supportsPinShortcut = remember(context) { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }
    val alreadyPinned = remember(context) { LauncherIconManager.isCustomShortcutPinned(context) }
    var pinCustomToHome by remember(currentLogoBase64, alreadyPinned) {
        mutableStateOf(false)
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val cleanAppName = draftAppName.trim()
    val isAppNameValid = cleanAppName.length in 2..30
    val effectivePreviewName = cleanAppName.ifBlank { DEFAULT_APP_DISPLAY_NAME }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = TeamCrestImageHelper.encodeCrestUriToBase64(context, uri)
            if (encoded != null) {
                draftLogoBase64 = encoded
                if (supportsPinShortcut && !alreadyPinned) {
                    pinCustomToHome = true
                }
                statusMessage = null
                isError = false
            } else {
                statusMessage = "No se pudo procesar la imagen seleccionada."
                isError = true
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nombre, logo e ícono de la app") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Phone screen app icon preview
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLogoBadge(
                            logoBase64 = draftLogoBase64,
                            size = 76.dp,
                            iconPreset = draftIconPreset
                        )
                        Text(
                            text = effectivePreviewName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (draftLogoBase64.isNotBlank()) "Vista previa con ícono personalizado"
                            else "Vista previa con ícono ${draftIconPreset.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = draftAppName,
                    onValueChange = { if (it.length <= 30) draftAppName = it },
                    label = { Text("Nombre de la aplicación *") },
                    placeholder = { Text(DEFAULT_APP_DISPLAY_NAME) },
                    supportingText = { Text("2 a 30 caracteres (${draftAppName.length}/30)") },
                    isError = draftAppName.isNotEmpty() && !isAppNameValid,
                    trailingIcon = if (draftAppName.trim() != DEFAULT_APP_DISPLAY_NAME) {
                        {
                            IconButton(
                                onClick = { draftAppName = DEFAULT_APP_DISPLAY_NAME },
                                modifier = Modifier.testTag("reset_app_name_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Restaurar nombre predeterminado")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_name_input")
                )

                OutlinedButton(
                    onClick = {
                        logoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_app_logo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (draftLogoBase64.isBlank()) "Elegir ícono personalizado" else "Cambiar ícono personalizado")
                }

                val canOfferShortcutCheckbox = supportsPinShortcut &&
                    !alreadyPinned &&
                    (draftLogoBase64.isNotBlank() || cleanAppName != DEFAULT_APP_DISPLAY_NAME)
                if (canOfferShortcutCheckbox) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { pinCustomToHome = !pinCustomToHome }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = pinCustomToHome,
                            onCheckedChange = { pinCustomToHome = it },
                            modifier = Modifier.testTag("pin_custom_icon_checkbox")
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Colocar este nombre e ícono en la pantalla del celular",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else if (supportsPinShortcut && alreadyPinned) {
                    Text(
                        text = "El acceso en la pantalla del celular se actualizará con el nombre e ícono al guardar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "O elige un estilo oficial predefinido",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LauncherIconPreset.entries.forEach { preset ->
                        val selected = draftIconPreset == preset
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { draftIconPreset = preset }
                                .padding(6.dp)
                                .testTag("launcher_preset_${preset.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = preset.previewRes),
                                contentDescription = preset.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (supportsPinShortcut) {
                    OutlinedButton(
                        onClick = {
                            val ok = LauncherIconManager.requestPinCustomShortcut(
                                context = context,
                                logoBase64 = draftLogoBase64,
                                preset = draftIconPreset,
                                appName = effectivePreviewName
                            )
                            isError = !ok
                            statusMessage = if (ok) {
                                if (LauncherIconManager.isCustomShortcutPinned(context)) {
                                    "Nombre e ícono en la pantalla de inicio actualizados."
                                } else {
                                    "Confirma en tu celular para fijar este acceso en la pantalla de inicio."
                                }
                            } else {
                                "El lanzador de tu celular no permitió crear el acceso directo."
                            }
                        },
                        enabled = isAppNameValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_app_logo_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (alreadyPinned) "Actualizar acceso en pantalla del celular"
                            else "Fijar acceso en pantalla del celular"
                        )
                    }
                }

                if (draftLogoBase64.isNotBlank()) {
                    TextButton(
                        onClick = {
                            draftLogoBase64 = ""
                            pinCustomToHome = false
                            statusMessage = null
                            isError = false
                        },
                        modifier = Modifier.testTag("reset_app_logo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Quitar ícono personalizado",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (statusMessage != null) {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cleanAppName, draftLogoBase64, draftIconPreset, pinCustomToHome) },
                enabled = isAppNameValid,
                modifier = Modifier.testTag("save_app_logo_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCategoryDialog(
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var categoryName by remember { mutableStateOf("") }
    val suggested = remember(existingCategories) {
        DefaultCategoryPresets.filter { preset ->
            existingCategories.none { it.equals(preset, ignoreCase = true) }
        }
    }
    val clean = categoryName.trim()
    val isValid = clean.length in 1..30

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar Categoría al Torneo") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (suggested.isNotEmpty()) {
                    Text(
                        text = "Categorías sugeridas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggested.forEach { preset ->
                            FilterChip(
                                selected = clean.equals(preset, ignoreCase = true),
                                onClick = { categoryName = preset },
                                label = { Text(preset) },
                                modifier = Modifier.testTag("suggested_category_chip_$preset")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { if (it.length <= 30) categoryName = it },
                    label = { Text("Nombre de la categoría *") },
                    placeholder = { Text("Ej: Sub 11, Femenino, Libre") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_category_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(clean) },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_add_category_button")
            ) {
                Text("Agregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageCategoriesDialog(
    categories: List<String>,
    teamCountsByCategory: Map<String, Int>,
    onDismiss: () -> Unit,
    onSaveOrderAndNew: (List<String>) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var draftCategories by remember(categories) {
        mutableStateOf(
            categories.map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .ifEmpty { listOf(DEFAULT_TOURNAMENT_CATEGORY) }
        )
    }
    var newCategoryInput by remember { mutableStateOf("") }
    var categoryPendingDelete by remember { mutableStateOf<String?>(null) }

    val unusedPresets = remember(draftCategories) {
        DefaultCategoryPresets.filter { preset ->
            draftCategories.none { it.equals(preset, ignoreCase = true) }
        }
    }
    val cleanInput = newCategoryInput.trim()
    val canAddInput = cleanInput.length in 1..30 &&
        draftCategories.none { it.equals(cleanInput, ignoreCase = true) } &&
        draftCategories.size < 15

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.SwapVert, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Gestionar categorías") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ordena las categorías con las flechas, agrega nuevas o elimina las que ya no necesites (${draftCategories.size}/15).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    draftCategories.forEachIndexed { idx, cat ->
                        val teamCount = teamCountsByCategory.entries
                            .firstOrNull { it.key.equals(cat, ignoreCase = true) }
                            ?.value ?: 0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. $cat",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (teamCount == 1) "1 equipo" else "$teamCount equipos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val mutable = draftCategories.toMutableList()
                                            mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                                            draftCategories = mutable
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.testTag("move_category_up_$cat")
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Subir $cat")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < draftCategories.lastIndex) {
                                            val mutable = draftCategories.toMutableList()
                                            mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                                            draftCategories = mutable
                                        }
                                    },
                                    enabled = idx < draftCategories.lastIndex,
                                    modifier = Modifier.testTag("move_category_down_$cat")
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Bajar $cat")
                                }
                                IconButton(
                                    onClick = { categoryPendingDelete = cat },
                                    enabled = draftCategories.size > 1,
                                    modifier = Modifier.testTag("delete_category_$cat")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Eliminar $cat",
                                        tint = if (draftCategories.size > 1) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (draftCategories.size < 15) {
                    if (unusedPresets.isNotEmpty()) {
                        Text(
                            text = "Agregar rápida",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            unusedPresets.forEach { preset ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (draftCategories.size < 15 &&
                                            draftCategories.none { it.equals(preset, ignoreCase = true) }
                                        ) {
                                            draftCategories = draftCategories + preset
                                        }
                                    },
                                    label = { Text("+ $preset") },
                                    modifier = Modifier.testTag("manage_quick_add_chip_$preset")
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newCategoryInput,
                            onValueChange = { if (it.length <= 30) newCategoryInput = it },
                            label = { Text("Nueva categoría") },
                            placeholder = { Text("Ej: Sub 17, Master") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_add_category_input")
                        )
                        OutlinedButton(
                            onClick = {
                                if (canAddInput) {
                                    draftCategories = draftCategories + cleanInput
                                    newCategoryInput = ""
                                }
                            },
                            enabled = canAddInput,
                            modifier = Modifier.testTag("manage_add_category_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar categoría", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveOrderAndNew(draftCategories) },
                enabled = draftCategories.isNotEmpty(),
                modifier = Modifier.testTag("save_categories_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    categoryPendingDelete?.let { catToDelete ->
        val teamCount = teamCountsByCategory.entries
            .firstOrNull { it.key.equals(catToDelete, ignoreCase = true) }
            ?.value ?: 0
        AlertDialog(
            onDismissRequest = { categoryPendingDelete = null },
            title = { Text("Eliminar categoría") },
            text = {
                Text(
                    if (teamCount > 0) {
                        "Se eliminará la categoría '$catToDelete' junto con $teamCount equipo(s), sus nóminas y partidos."
                    } else {
                        "¿Deseas eliminar la categoría '$catToDelete' del torneo?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        categoryPendingDelete = null
                        draftCategories = draftCategories.filterNot { it.equals(catToDelete, ignoreCase = true) }
                        onDeleteCategory(catToDelete)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryPendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun AdminLockSetupDialog(
    hasExistingPin: Boolean,
    onDismiss: () -> Unit,
    onLockWithPin: (String?) -> Unit,
    onClearPin: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val needsNewPin = !hasExistingPin || pin.isNotEmpty()
    val isPinValid = !needsNewPin || (pin.length in 4..6 && pin.all(Char::isDigit))

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Bloqueo de Administrador") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Activa el modo solo consulta para que únicamente el administrador con el PIN pueda eliminar torneos, gestionar categorías, cargar jugadores o editar horarios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                    label = {
                        Text(
                            if (hasExistingPin) "Nuevo PIN (dejar vacío para usar el actual)"
                            else "PIN de administrador (4-6 dígitos) *"
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_setup_pin_input")
                )
                if (hasExistingPin) {
                    TextButton(
                        onClick = onClearPin,
                        modifier = Modifier.testTag("clear_admin_pin_button")
                    ) {
                        Text("Eliminar PIN guardado", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onLockWithPin(pin.ifBlank { null }) },
                enabled = isPinValid,
                modifier = Modifier.testTag("confirm_lock_admin_button")
            ) {
                Text("Bloquear ahora")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun AdminUnlockDialog(
    onDismiss: () -> Unit,
    onVerifyPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Acceso de Administrador") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Únicamente el administrador puede cargar jugadores en las nóminas de los equipos. Ingresa tu PIN para desbloquear la edición.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(6)
                        errorText = null
                    },
                    label = { Text("PIN de administrador *") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorText != null,
                    supportingText = errorText?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_unlock_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!onVerifyPin(pin)) {
                        errorText = "PIN incorrecto. Intenta nuevamente."
                    }
                },
                enabled = pin.length >= 4,
                modifier = Modifier.testTag("confirm_unlock_admin_button")
            ) {
                Text("Desbloquear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun GuestInviteDialog(
    appName: String,
    isEnabled: Boolean,
    inviteCode: String,
    downloadUrl: String,
    onDismiss: () -> Unit,
    onSaveConfig: (enabled: Boolean, downloadUrl: String, regenerateCode: Boolean) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var draftEnabled by remember(isEnabled) { mutableStateOf(isEnabled) }
    var draftDownloadUrl by remember(downloadUrl) { mutableStateOf(downloadUrl) }
    val cleanUrl = draftDownloadUrl.trim()
    val urlValid = cleanUrl.isEmpty() || cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")
    val webLink = if (inviteCode.isNotBlank()) GuestInviteLinks.buildWebInviteLink(inviteCode) else ""
    val deepLink = if (inviteCode.isNotBlank()) GuestInviteLinks.buildDirectDeepLink(inviteCode) else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Enlace de descarga e invitados") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Comparte este enlace para que jugadores, delegados o público descarguen/abran la app y consulten el torneo en solo lectura. Solo el administrador puede subir datos o hacer cambios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Acceso de invitados", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (draftEnabled) "Activo (solo lectura)" else "Desactivado",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (draftEnabled) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draftEnabled,
                        onCheckedChange = { draftEnabled = it },
                        modifier = Modifier.testTag("guest_access_switch")
                    )
                }

                OutlinedTextField(
                    value = draftDownloadUrl,
                    onValueChange = { if (it.length <= 300) draftDownloadUrl = it },
                    label = { Text("URL de descarga de la app (opcional)") },
                    placeholder = { Text("https://play.google.com/... o enlace APK") },
                    supportingText = {
                        Text(
                            if (urlValid) "Enlace de Google Play, Drive o descarga APK incluido al compartir"
                            else "Debe comenzar con https:// o http://"
                        )
                    },
                    isError = !urlValid,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_download_url_input")
                )

                if (inviteCode.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Código de invitado: $inviteCode",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = webLink,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = deepLink,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val textToCopy = cleanUrl.ifBlank { webLink }
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Enlace $appName", textToCopy))
                                        onFeedback("Enlace copiado al portapapeles")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("copy_guest_link_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copiar")
                                }
                                Button(
                                    onClick = {
                                        val shareBody = GuestInviteLinks.buildShareText(
                                            appName = appName,
                                            inviteCode = inviteCode,
                                            downloadUrl = cleanUrl
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Invitación a $appName")
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Compartir enlace de descarga e invitados"))
                                    },
                                    enabled = draftEnabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_guest_invite_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Compartir")
                                }
                            }
                            TextButton(
                                onClick = { onSaveConfig(draftEnabled, cleanUrl, true) },
                                enabled = urlValid,
                                modifier = Modifier.testTag("regenerate_guest_code_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Generar nuevo código (invalida el anterior)")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Presiona \"Guardar y crear enlace\" para generar tu enlace de descarga y código único para invitados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveConfig(draftEnabled, cleanUrl, false) },
                enabled = urlValid,
                modifier = Modifier.testTag("save_guest_invite_button")
            ) {
                Text(if (inviteCode.isBlank()) "Guardar y crear enlace" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
fun EnterGuestModeDialog(
    initialInput: String = "",
    onDismiss: () -> Unit,
    onJoin: (codeOrLink: String) -> Unit
) {
    var input by remember(initialInput) { mutableStateOf(initialInput) }
    val extracted = remember(input) { GuestInviteLinks.extractInviteCode(input) }
    val isValid = extracted.length >= 4

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Entrar como invitado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pega el enlace o código enviado por el administrador para consultar el torneo en modo solo lectura.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 200) input = it },
                    label = { Text("Código o enlace de invitación *") },
                    placeholder = { Text("Ej: FHG7K2M9 o https://futsalhg.app/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_code_input")
                )
                if (isValid && input.trim() != extracted) {
                    Text(
                        text = "Código detectado: $extracted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(input.trim()) },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_join_guest_button")
            ) {
                Text("Abrir torneo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppThemeDialog(
    currentConfig: AppThemeConfig,
    appName: String = DEFAULT_APP_DISPLAY_NAME,
    onDismiss: () -> Unit,
    onSave: (AppThemeConfig) -> Unit
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val initial = remember(currentConfig) { currentConfig.sanitized() }
    var themeMode by remember(initial) { mutableStateOf(initial.resolvedMode()) }
    var primaryInput by remember(initial) { mutableStateOf(initial.primaryColorHex) }
    var secondaryInput by remember(initial) { mutableStateOf(initial.secondaryColorHex) }
    var backgroundInput by remember(initial) { mutableStateOf(initial.backgroundColorHex) }

    val primaryValid = AppThemeConfig.isValidHex(primaryInput.let { if (it.startsWith("#")) it else "#$it" })
    val secondaryValid = AppThemeConfig.isValidHex(secondaryInput.let { if (it.startsWith("#")) it else "#$it" })
    val backgroundValid = backgroundInput.trim().isEmpty() ||
        AppThemeConfig.isValidHex(backgroundInput.trim().let { if (it.startsWith("#")) it else "#$it" })

    val previewConfig = remember(themeMode, primaryInput, secondaryInput, backgroundInput) {
        AppThemeConfig(
            themeMode = themeMode.name,
            primaryColorHex = primaryInput,
            secondaryColorHex = secondaryInput,
            backgroundColorHex = backgroundInput
        ).sanitized()
    }
    val previewScheme = remember(previewConfig, systemDark) {
        ThemeColorUtils.buildColorScheme(previewConfig, systemDark)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Fondo y colores de la app") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Personaliza el fondo y la paleta de colores. Todos los usuarios e invitados verán este diseño.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Live Preview Card
                Surface(
                    color = previewScheme.background,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, previewScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_live_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = appName.ifBlank { DEFAULT_APP_DISPLAY_NAME },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = previewScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = previewScheme.secondary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "VISTA PREVIA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            color = previewScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, previewScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tabla & Partidos",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = previewScheme.onSurface
                                    )
                                    Text(
                                        text = "Contraste automático",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = previewScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = previewScheme.primary,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Botón",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = previewScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick full theme presets
                Text(
                    text = "Temas rápidos",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppThemePresets.forEach { preset ->
                        val presetSelected = previewConfig.primaryColorHex == preset.primaryHex &&
                            previewConfig.secondaryColorHex == preset.secondaryHex &&
                            previewConfig.backgroundColorHex == preset.backgroundHex &&
                            previewConfig.themeMode == preset.themeMode
                        val dotColor = ThemeColorUtils.parseHexColorOrNull(preset.primaryHex) ?: PitchEmerald
                        FilterChip(
                            selected = presetSelected,
                            onClick = {
                                themeMode = AppThemeMode.fromRaw(preset.themeMode)
                                primaryInput = preset.primaryHex
                                secondaryInput = preset.secondaryHex
                                backgroundInput = preset.backgroundHex
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("theme_preset_${preset.id}")
                        )
                    }
                }

                // Theme Mode selector
                Text(
                    text = "Modo de apariencia",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = {
                                themeMode = mode
                                val currentBgColor = ThemeColorUtils.parseHexColorOrNull(backgroundInput)
                                if (currentBgColor != null) {
                                    if (mode == AppThemeMode.DARK && !ThemeColorUtils.isDarkColor(currentBgColor)) {
                                        backgroundInput = "#0A1214"
                                    } else if (mode == AppThemeMode.LIGHT && ThemeColorUtils.isDarkColor(currentBgColor)) {
                                        backgroundInput = "#F5F8F6"
                                    }
                                }
                            },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                // Background color section
                ThemeColorSection(
                    title = "Color de fondo",
                    swatches = AppBackgroundSwatches,
                    hexValue = backgroundInput,
                    allowEmpty = true,
                    emptyLabel = "Predeterminado",
                    isValid = backgroundValid,
                    tagPrefix = "bg_color",
                    onHexChange = { newVal ->
                        backgroundInput = newVal
                        val parsed = ThemeColorUtils.parseHexColorOrNull(newVal)
                        if (parsed != null) {
                            themeMode = if (ThemeColorUtils.isDarkColor(parsed)) AppThemeMode.DARK else AppThemeMode.LIGHT
                        }
                    }
                )

                // Primary color section
                ThemeColorSection(
                    title = "Color principal (botones y encabezados)",
                    swatches = AppPrimaryColorSwatches,
                    hexValue = primaryInput,
                    allowEmpty = false,
                    emptyLabel = "",
                    isValid = primaryValid,
                    tagPrefix = "primary_color",
                    onHexChange = { primaryInput = it }
                )

                // Secondary color section
                ThemeColorSection(
                    title = "Color secundario (insignias y detalles)",
                    swatches = AppSecondaryColorSwatches,
                    hexValue = secondaryInput,
                    allowEmpty = false,
                    emptyLabel = "",
                    isValid = secondaryValid,
                    tagPrefix = "secondary_color",
                    onHexChange = { secondaryInput = it }
                )

                TextButton(
                    onClick = {
                        themeMode = AppThemeMode.SYSTEM
                        primaryInput = AppThemeConfig.DEFAULT_PRIMARY_HEX
                        secondaryInput = AppThemeConfig.DEFAULT_SECONDARY_HEX
                        backgroundInput = ""
                    },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .testTag("reset_app_theme_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restaurar colores predeterminados")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(previewConfig) },
                enabled = primaryValid && secondaryValid && backgroundValid,
                modifier = Modifier.testTag("save_app_theme_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeColorSection(
    title: String,
    swatches: List<AppColorSwatch>,
    hexValue: String,
    allowEmpty: Boolean,
    emptyLabel: String,
    isValid: Boolean,
    tagPrefix: String,
    onHexChange: (String) -> Unit
) {
    val normalizedCurrent = if (allowEmpty) {
        AppThemeConfig.normalizeOptionalHex(hexValue)
    } else {
        AppThemeConfig.normalizeHexOrFallback(hexValue, "")
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEachIndexed { index, swatch ->
                val isSelected = if (swatch.hex.isEmpty()) {
                    normalizedCurrent.isEmpty()
                } else {
                    normalizedCurrent.equals(swatch.hex, ignoreCase = true)
                }
                val dotColor = if (swatch.hex.isEmpty()) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    ThemeColorUtils.parseHexColorOrNull(swatch.hex) ?: MaterialTheme.colorScheme.primary
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onHexChange(swatch.hex) }
                        .testTag("${tagPrefix}_swatch_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "${swatch.label} seleccionado",
                            tint = if (swatch.hex.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else ThemeColorUtils.bestContrastInk(dotColor),
                            modifier = Modifier.size(20.dp)
                        )
                    } else if (swatch.hex.isEmpty()) {
                        Text(
                            text = "Auto",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = hexValue,
            onValueChange = { raw ->
                val filtered = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                onHexChange(filtered)
            },
            label = {
                Text(if (allowEmpty) "Hex personalizado (vacío = $emptyLabel)" else "Código Hex (#RRGGBB)")
            },
            placeholder = { Text(if (allowEmpty) "#0A1214" else "#0E7C5B") },
            isError = !isValid,
            supportingText = if (!isValid) {
                { Text("Usa formato #RRGGBB (ej. #1D4ED8)") }
            } else null,
            leadingIcon = {
                val previewDot = ThemeColorUtils.parseHexColorOrNull(hexValue)
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(previewDot ?: MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_hex_input")
        )
    }
}


