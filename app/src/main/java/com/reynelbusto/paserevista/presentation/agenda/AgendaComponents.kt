package com.reynelbusto.paserevista.presentation.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reynelbusto.paserevista.core.IsoDate
import com.reynelbusto.paserevista.domain.model.ClinicalPriority
import com.reynelbusto.paserevista.presentation.board.CalendarDay
import com.reynelbusto.paserevista.presentation.board.WEEKDAY_LETTERS
import com.reynelbusto.paserevista.presentation.board.dayCountLabel
import com.reynelbusto.paserevista.presentation.board.dayTitle
import com.reynelbusto.paserevista.presentation.board.monthGrid
import com.reynelbusto.paserevista.presentation.board.monthTitle
import com.reynelbusto.paserevista.presentation.camas.CardRow
import com.reynelbusto.paserevista.presentation.components.DialogShape28
import com.reynelbusto.paserevista.presentation.components.EmptyState
import com.reynelbusto.paserevista.presentation.components.ExpressiveDialogTitle
import com.reynelbusto.paserevista.presentation.components.PriorityChip
import com.reynelbusto.paserevista.presentation.components.TintedCircleIcon
import com.reynelbusto.paserevista.presentation.components.mapsPrimaryColors
import com.reynelbusto.paserevista.presentation.theme.ClinicalCritical
import com.reynelbusto.paserevista.presentation.theme.ClinicalStable
import com.reynelbusto.paserevista.presentation.theme.ClinicalWatch
import com.reynelbusto.paserevista.presentation.theme.MapsBlue
import com.reynelbusto.paserevista.presentation.theme.PaseRevistaPrimary
import com.reynelbusto.paserevista.presentation.theme.TextPrimary
import com.reynelbusto.paserevista.presentation.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val ISO: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

/* ── Tira de fechas ─────────────────────────────────────────────── */

/**
 * Tira horizontal con los días cargados para saltar a cualquiera de un toque.
 * El día de hoy va resaltado.
 */
@Composable
fun DateStrip(
    sections: List<AgendaDaySection>,
    dayIndices: Map<String, Int>,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(sections, key = { "strip-${it.journeyId}" }) { section ->
            FilterChip(
                selected = section.isToday,
                onClick = { dayIndices[section.journeyId]?.let(onSelectDay) },
                label = {
                    Text(
                        if (section.isToday) "Hoy" else dayOfMonth(section.date),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                leadingIcon = null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MapsBlue,
                    selectedLabelColor = Color.White,
                ),
            )
        }
    }
}

/* ── Línea de tiempo ──────────────────────────────────────────── */

/** Punto de color sobre la línea vertical de la bitácora. */
@Composable
fun TimelineRail(
    color: Color,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        if (!isLast) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(color.copy(alpha = 0.35f)),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun eventColor(type: DayEventType): Color = when (type) {
    DayEventType.INGRESO -> ClinicalStable
    DayEventType.ALTA -> TextSecondary
    DayEventType.PENDIENTE -> ClinicalWatch
    DayEventType.PIZARRA -> PaseRevistaPrimary
    DayEventType.CAMBIO -> MaterialTheme.colorScheme.outline
}

/** Una entrada de "Lo que pasó": hora + texto sobre la línea de tiempo. */
@Composable
fun DayEventRow(
    event: DayEvent,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        TimelineRail(color = eventColor(event.type), isLast = isLast)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 10.dp),
        ) {
            Text(
                formatHour(event.occurredAt),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                buildString {
                    if (event.bed != null) append("Cama ${event.bed} · ")
                    append(event.text)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
        }
    }
}

/* ── Fila compacta de cama ────────────────────────────────────── */

/**
 * Una cama como entrada de la bitácora: punto en la línea de tiempo + una
 * línea ("CAMA 4 · colecistectomía · ⚠2"). El toque la expande inline a la
 * tarjeta completa (lo maneja la pantalla).
 */
@Composable
fun AgendaBedRow(
    row: CardRow,
    originMark: String?,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (row.card.ready) ClinicalStable else ClinicalCritical
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onExpand),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Franja de color a la izquierda, como en la pizarra.
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(56.dp)
                    .background(accent),
            )
            Spacer(Modifier.width(10.dp))
            TintedCircleIcon(
                icon = Icons.Filled.Person,
                iconColor = accent,
                circleSize = 36.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "CAMA ${row.card.bed}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    if (!row.card.diagnosis.isNullOrBlank()) {
                        Text(
                            " · ${row.card.diagnosis}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (row.openPendings.isNotEmpty()) {
                        Text(
                            "⚠ ${row.openPendings.size} pendiente" +
                                if (row.openPendings.size == 1) "" else "s",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ClinicalCritical,
                        )
                    }
                    if (originMark != null) {
                        Text(
                            (if (row.openPendings.isNotEmpty()) " · " else "") + originMark,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = TextSecondary,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

/* ── Nota del día ─────────────────────────────────────────────── */

/** Renglón de la nota libre del día (o insinuación sutil para agregarla). */
@Composable
fun DayNoteRow(
    note: String?,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (note != null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Edit,
                contentDescription = null,
                tint = MapsBlue,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                note,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = TextPrimary,
            )
        }
    } else {
        TextButton(onClick = onEdit) {
            Text(
                "＋ Nota del día",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

/** Diálogo simple para escribir la nota del día. Todo opcional (regla de oro). */
@Composable
fun NoteEditDialog(
    initial: String,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape28,
        title = {
            ExpressiveDialogTitle(
                icon = Icons.Filled.Edit,
                iconColor = MapsBlue,
                title = "Nota del día",
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Nota del día (opcional)") },
                placeholder = { Text("Ej.: hoy faltó el anestesista") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = mapsPrimaryColors(),
            ) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                if (initial.isNotBlank()) {
                    TextButton(onClick = onClear) { Text("Limpiar") }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}

/* ── Selector de vista ─────────────────────────────────────────── */

/** Selector Timeline / Calendario / Hoy (el timeline sigue por defecto). */
@Composable
fun AgendaViewSelector(
    view: AgendaView,
    onSelect: (AgendaView) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        AgendaView.entries.forEachIndexed { index, v ->
            SegmentedButton(
                selected = view == v,
                onClick = { onSelect(v) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = AgendaView.entries.size,
                ),
                label = { Text(v.title) },
            )
        }
    }
}

/* ── Vista Calendario ─────────────────────────────────────────── */

/**
 * Calendario mensual de la agenda: rejilla reutilizada de la pizarra
 * (monthGrid/monthTitle). Cada día muestra el conteo de camas +
 * procedimientos programados. Tocar un día con camas salta a ese día en
 * el timeline; un día sin jornada (futuro o vacío) muestra su detalle
 * en una hoja inferior (procedimientos y pendientes de ese día).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaCalendarView(
    sections: List<AgendaDaySection>,
    dueItems: List<DueItemInput>,
    todayIso: String,
    onJumpToDay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember(todayIso) {
        runCatching { LocalDate.parse(todayIso, ISO) }.getOrNull() ?: LocalDate.now()
    }
    val todayKey: IsoDate = remember(today) { today.format(ISO) }
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var month by rememberSaveable { mutableIntStateOf(today.monthValue) }
    var selectedIso by rememberSaveable { mutableStateOf(todayKey) }
    var sheetIso by rememberSaveable { mutableStateOf<String?>(null) }

    val dayCounts = remember(sections, dueItems) {
        combineDayCounts(bedsByDate(sections), proceduresByDate(dueItems))
    }
    val journeyByDate = remember(sections) { sections.associateBy { it.date } }
    val monthCells = remember(year, month) { monthGrid(year, month) }

    fun shiftMonth(delta: Int) {
        val shifted = LocalDate.of(year, month, 1).plusMonths(delta.toLong())
        year = shifted.year
        month = shifted.monthValue
    }

    fun goToday() {
        year = today.year
        month = today.monthValue
        selectedIso = todayKey
    }

    fun selectDay(key: IsoDate) {
        selectedIso = key
        val journey = journeyByDate[key]
        if (journey != null) onJumpToDay(journey.journeyId) else sheetIso = key
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Cabecera: ← título →
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { shiftMonth(-1) }) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                }
                Text(
                    monthTitle(year, month),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { shiftMonth(1) }) {
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                }
            }
        }
        // Hoy
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { goToday() }) {
                    Text("Hoy")
                }
            }
        }
        // Letras L M M J V S D
        item {
            Row(Modifier.fillMaxWidth()) {
                WEEKDAY_LETTERS.forEach { letter ->
                    Text(
                        letter,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // Rejilla mensual 6×7 (lunes primero).
        items(monthCells.chunked(7)) { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val key = day.date.format(ISO)
                    AgendaCalendarCell(
                        day = day,
                        count = dayCounts[key] ?: 0,
                        isToday = day.date == today,
                        isSelected = key == selectedIso,
                        onSelect = { selectDay(key) },
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    // Detalle del día sin jornada: procedimientos y pendientes de ese día.
    val sheetKey = sheetIso
    if (sheetKey != null) {
        val dayItems = dueItems.filter { it.date == sheetKey }
        ModalBottomSheet(onDismissRequest = { sheetIso = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TintedCircleIcon(
                        icon = Icons.Filled.CalendarMonth,
                        iconColor = MapsBlue,
                        circleSize = 44.dp,
                        iconSize = 22.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        dayTitle(sheetKey),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                }
                if (dayItems.isEmpty()) {
                    Text(
                        "Sin camas este día.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    dayItems.forEach { item ->
                        DueItemRow(item = item, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** Celda del calendario: número + punto (1) o conteo (varios). */
@Composable
private fun RowScope.AgendaCalendarCell(
    day: CalendarDay,
    count: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val background = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isToday -> MaterialTheme.colorScheme.secondaryContainer
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .alpha(if (day.inMonth) 1f else 0.35f)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onSelect),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            )
            val label = dayCountLabel(count)
            if (count > 0) {
                if (label.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                } else {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Spacer(Modifier.size(8.dp))
            }
        }
    }
}

/* ── Vista Hoy ────────────────────────────────────────────────── */

/**
 * Hoy: procedimientos programados y pendientes abiertos agrupados por
 * vencimiento — Vencidas / Hoy / Próximos 7 días / Más adelante /
 * Sin fecha — con contadores. Solo lectura: no edita ni da altas.
 */
@Composable
fun AgendaTodayView(
    dueItems: List<DueItemInput>,
    todayIso: String,
    modifier: Modifier = Modifier,
) {
    val groups = remember(dueItems, todayIso) { bucketDueItems(dueItems, todayIso) }
    if (groups.isEmpty()) {
        EmptyState(
            title = "Nada pendiente",
            message = "Sin procedimientos programados ni pendientes abiertos.",
            modifier = modifier.fillMaxSize(),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DueBucket.entries.forEach { bucket ->
            val bucketItems = groups[bucket] ?: return@forEach
            item(key = "header-${bucket.name}") {
                Text(
                    "${dueBucketTitle(bucket)} (${bucketItems.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(bucketItems, key = { "due-${it.id}" }) { item ->
                DueItemRow(item = item, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Una fila de la vista Hoy: procedimiento o pendiente con su cama y fecha. */
@Composable
fun DueItemRow(
    item: DueItemInput,
    modifier: Modifier = Modifier,
) {
    val icon = if (item.isProcedure) Icons.Filled.MedicalServices else Icons.Filled.PendingActions
    val accent = if (item.isProcedure) MapsBlue else ClinicalWatch
    // displayName ya es "Cama N" cuando no hay nombre: no duplicarlo.
    val who = if (item.patientName.startsWith("Cama ")) item.patientName
    else "Cama ${item.bed ?: "—"} · ${item.patientName}"
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(10.dp))
            TintedCircleIcon(
                icon = icon,
                iconColor = accent,
                circleSize = 36.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Text(
                    who,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Text(
                    (if (item.isProcedure) "Procedimiento" else "Pendiente") +
                        (item.date?.let { " · ${prettyDayEs(it)}" } ?: " · Sin fecha"),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (item.priority != ClinicalPriority.P3) {
                PriorityChip(item.priority)
                Spacer(Modifier.width(10.dp))
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}
