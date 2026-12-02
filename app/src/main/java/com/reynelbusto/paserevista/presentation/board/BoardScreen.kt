package com.reynelbusto.paserevista.presentation.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.reynelbusto.paserevista.core.IsoDate
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.reynelbusto.paserevista.di.AppContainer
import com.reynelbusto.paserevista.domain.model.BoardColumn
import com.reynelbusto.paserevista.domain.model.ClinicalPriority
import com.reynelbusto.paserevista.domain.model.ProcedureState
import com.reynelbusto.paserevista.domain.usecase.BoardItem
import com.reynelbusto.paserevista.presentation.components.AddProcedureDialog
import com.reynelbusto.paserevista.presentation.components.DatePickerField
import com.reynelbusto.paserevista.presentation.components.DialogShape28
import com.reynelbusto.paserevista.presentation.components.EmptyState
import com.reynelbusto.paserevista.presentation.components.ExpressiveDialogTitle
import com.reynelbusto.paserevista.presentation.components.TimePickerField
import com.reynelbusto.paserevista.presentation.components.mapsPrimaryColors
import com.reynelbusto.paserevista.presentation.theme.ClinicalStable
import com.reynelbusto.paserevista.presentation.theme.ClinicalWatch
import com.reynelbusto.paserevista.presentation.theme.MapsBlue
import com.reynelbusto.paserevista.presentation.theme.PaseRevistaPrimary
import com.reynelbusto.paserevista.presentation.theme.PriorityP1
import com.reynelbusto.paserevista.presentation.theme.PriorityP2
import com.reynelbusto.paserevista.presentation.theme.PriorityP3
import com.reynelbusto.paserevista.presentation.theme.TextPrimary
import com.reynelbusto.paserevista.presentation.theme.TextSecondary

/**
 * Pizarra quirúrgica Kanban: Propuesto → Programado → Realizado.
 * Las tarjetas marcadas Listo en Camas llegan aquí solas.
 *
 * Diseño "Identidad fija" estilo Maps: buscador flotante, píldoras de
 * estado con conteos, hoja inferior con el resumen del día y FAB para
 * agendar. El azul Maps es fijo (no sigue los colores del sistema).
 */
@Composable
fun BoardScreen(container: AppContainer) {
    val vm: BoardViewModel = viewModel(factory = BoardViewModel.Factory(container))
    val state by vm.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    val error = state.error
    if (error != null) {
        LaunchedEffect(error) {
            snackbar.showSnackbar(error)
            vm.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }

            // M7: fallo de carga → error con Reintentar (no "Pizarra vacía" engañosa).
            state.loadError != null -> EmptyState(
                title = "No se pudo cargar",
                message = state.loadError ?: "Error al cargar",
                actionLabel = "Reintentar",
                onAction = { vm.retry() },
                modifier = Modifier.padding(padding).fillMaxSize(),
            )

            else -> BoardContent(
                state = state,
                onQuery = vm::setQuery,
                onToggleColumn = vm::toggleColumnFilter,
                onMove = vm::moveTo,
                onReschedule = vm::reschedule,
                onSchedule = vm::confirmSchedule,
                onAdd = vm::openAddDialog,
                modifier = Modifier.padding(padding),
            )
        }
    }

    // FAB +: diálogo existente de agendar procedimiento en pizarra.
    if (state.showAddDialog) {
        val todayIso: IsoDate =
            remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
        AddProcedureDialog(
            patients = state.dialogPatients,
            preselectedPatientId = null,
            defaultDate = todayIso,
            onDismiss = vm::closeAddDialog,
            onConfirm = { data ->
                vm.confirmAdd(
                    data.patientId,
                    data.kind,
                    data.scheduledDate,
                    data.scheduledTime,
                    data.priority,
                    data.note,
                )
            },
        )
    }
}

/** Vistas de la pizarra. Por defecto Panel (la experiencia actual no cambia). */
private enum class BoardView(val title: String) {
    LIST("Lista"),
    PANEL("Panel"),
    CALENDAR("Calendario"),
}

@Composable
private fun BoardContent(
    state: BoardUiState,
    onQuery: (String) -> Unit,
    onToggleColumn: (BoardColumn) -> Unit,
    onMove: (String, BoardColumn) -> Unit,
    onReschedule: (String, IsoDate) -> Unit,
    onSchedule: (String, IsoDate, String?) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // rememberSaveable no persiste enums: se guarda el ordinal.
    var viewOrdinal by rememberSaveable { mutableIntStateOf(BoardView.PANEL.ordinal) }
    val view = BoardView.entries[viewOrdinal]

    // Tarjeta esperando fecha/hora en el diálogo "Programar". null = sin
    // diálogo. Cancelar lo deja en null sin mover nada.
    var scheduleTarget by remember { mutableStateOf<BoardItem?>(null) }

    // El buscador filtra en las tres vistas; la píldora solo donde hay mezcla
    // (en Panel las columnas ya separan por estado).
    val queried = BoardFilters.apply(state, state.query, null)
    val filtered = if (view == BoardView.PANEL) queried
    else BoardFilters.apply(state, state.query, state.columnFilter)

    val total = state.proposed.size + state.scheduled.size + state.done.size

    Column(modifier = modifier.fillMaxSize()) {
        FloatingSearchBar(
            query = state.query,
            onQuery = onQuery,
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            BoardView.entries.forEachIndexed { index, v ->
                SegmentedButton(
                    selected = index == viewOrdinal,
                    onClick = { viewOrdinal = index },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = BoardView.entries.size,
                    ),
                    label = { Text(v.title) },
                )
            }
        }
        // Píldoras de estado con conteos: Lista y Calendario.
        if (view != BoardView.PANEL && total > 0) {
            StatusPills(
                proposed = state.proposed.size,
                scheduled = state.scheduled.size,
                done = state.done.size,
                selected = state.columnFilter,
                onToggle = onToggleColumn,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (total == 0) {
                EmptyState(
                    title = "Pizarra vacía",
                    message = "Marque Listo en una tarjeta de Camas y aparecerá aquí, en Propuesto.",
                    modifier = Modifier.fillMaxSize(),
                )
            } else when (view) {
                BoardView.PANEL -> BoardPanelView(
                    state = queried,
                    onMove = onMove,
                    onScheduleClick = { scheduleTarget = it },
                    modifier = Modifier.fillMaxSize(),
                )
                BoardView.LIST -> BoardListView(
                    state = filtered,
                    onMove = onMove,
                    onScheduleClick = { scheduleTarget = it },
                    modifier = Modifier.fillMaxSize(),
                )
                BoardView.CALENDAR -> BoardCalendarView(
                    state = filtered,
                    onMove = onMove,
                    onReschedule = onReschedule,
                    onScheduleClick = { scheduleTarget = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // Diálogo "Programar": fecha (hoy por defecto) + hora opcional.
        // Confirmar mueve a Programado con fecha y hora; cancelar no mueve nada.
        val target = scheduleTarget
        if (target != null) {
            ScheduleProcedureDialog(
                item = target,
                onDismiss = { scheduleTarget = null },
                onConfirm = { date, time ->
                    scheduleTarget = null
                    onSchedule(target.procedure.id, date, time)
                },
            )
        }
        // Hoja inferior: resumen del día + FAB para agendar.
        DaySummarySheet(
            proposed = state.proposed.size,
            scheduled = state.scheduled.size,
            done = state.done.size,
            onAdd = onAdd,
        )
    }
}

/**
 * Diálogo "Programar": fecha (hoy por defecto, o la ya programada) y hora
 * opcional. Sin fecha no se puede confirmar; cancelar no mueve nada.
 */
@Composable
private fun ScheduleProcedureDialog(
    item: BoardItem,
    onDismiss: () -> Unit,
    onConfirm: (IsoDate, String?) -> Unit,
) {
    val todayIso: IsoDate =
        remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    var date by remember(item.procedure.id) {
        mutableStateOf<IsoDate?>(item.procedure.scheduledDate?.takeIf { it.isNotBlank() } ?: todayIso)
    }
    var time by remember(item.procedure.id) {
        mutableStateOf(item.procedure.scheduledTime)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape28,
        title = {
            ExpressiveDialogTitle(
                icon = Icons.Filled.CalendarMonth,
                iconColor = MapsBlue,
                title = "Programar",
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${item.procedure.kind} — ${item.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                DatePickerField(
                    label = "Fecha *",
                    isoDate = date,
                    onSelect = { date = it },
                )
                TimePickerField(
                    label = "Hora (opcional)",
                    time = time,
                    onSelect = { time = it },
                )
                if (date == null) {
                    Text(
                        "Elija una fecha para programar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            val picked = date
            Button(
                enabled = picked != null,
                onClick = { if (picked != null) onConfirm(picked, time) },
                colors = mapsPrimaryColors(),
            ) { Text("Programar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

/** Buscador flotante estilo Maps: filtra cama, paciente o procedimiento. */
@Composable
private fun FloatingSearchBar(
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text("Buscar cama, paciente…") },
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MapsBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "Buscar",
                    tint = MapsBlue,
                )
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = TextSecondary,
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(6.dp, RoundedCornerShape(28.dp)),
    )
}

/**
 * Píldoras de estado con conteos. Tocar filtra por ese estado, tocar de
 * nuevo limpia. Sin filtro las tres se ven sólidas (mockup); con filtro,
 * la activa queda sólida y las otras claras.
 */
@Composable
private fun StatusPills(
    proposed: Int,
    scheduled: Int,
    done: Int,
    selected: BoardColumn?,
    onToggle: (BoardColumn) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusPill(
            column = BoardColumn.PROPOSED,
            count = proposed,
            icon = Icons.Filled.Edit,
            color = ClinicalWatch,
            // Ámbar con texto blanco no contrasta: texto oscuro.
            solidContent = TextPrimary,
            selected = selected,
            onToggle = onToggle,
            modifier = Modifier.weight(1f),
        )
        StatusPill(
            column = BoardColumn.SCHEDULED,
            count = scheduled,
            icon = Icons.Filled.CalendarMonth,
            color = MapsBlue,
            solidContent = Color.White,
            selected = selected,
            onToggle = onToggle,
            modifier = Modifier.weight(1f),
        )
        StatusPill(
            column = BoardColumn.DONE,
            count = done,
            icon = Icons.Filled.CheckCircle,
            color = ClinicalStable,
            solidContent = Color.White,
            selected = selected,
            onToggle = onToggle,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatusPill(
    column: BoardColumn,
    count: Int,
    icon: ImageVector,
    color: Color,
    solidContent: Color,
    selected: BoardColumn?,
    onToggle: (BoardColumn) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSelected = selected == column
    val solid = selected == null || isSelected
    val container = if (solid) color else Color.White
    val content = if (solid) solidContent else color
    val border = if (solid) Modifier else Modifier.border(1.dp, color, CircleShape)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .then(border)
            .clickable { onToggle(column) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "${column.title} ($count)",
            color = content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Hoja inferior que asoma: "Hoy - {fecha}" con la mini tira del día
 * (puntos por estado con conteos) y el FAB azul para agendar.
 */
@Composable
private fun DaySummarySheet(
    proposed: Int,
    scheduled: Int,
    done: Int,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val title = remember(today) {
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale("es"))
        "Hoy - ${today.format(fmt)}"
    }
    Box(modifier = modifier.fillMaxWidth()) {
        Card(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Tirador.
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0E0E0)),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(10.dp))
                // Mini tira del día: puntos por estado con conteos.
                DayDots(proposed = proposed, scheduled = scheduled, done = done)
                Spacer(Modifier.height(8.dp))
            }
        }
        FloatingActionButton(
            onClick = onAdd,
            containerColor = MapsBlue,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 24.dp)
                .size(64.dp),
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "Agendar procedimiento",
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun DayDots(
    proposed: Int,
    scheduled: Int,
    done: Int,
    modifier: Modifier = Modifier,
) {
    val nodes = listOf(
        ClinicalWatch to proposed,
        MapsBlue to scheduled,
        ClinicalStable to done,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp),
        verticalAlignment = Alignment.Top,
    ) {
        nodes.forEachIndexed { index, (color, count) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "$count",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                )
            }
            if (index < nodes.lastIndex) {
                Box(
                    Modifier
                        .weight(1f)
                        .padding(top = 6.dp)
                        .height(2.dp)
                        .background(Color(0xFFE0E0E0)),
                )
            }
        }
    }
}

/**
 * Estado del arrastre de tarjetas (long-press), compartido por el Panel
 * ancho y el pager del teléfono. Las coordenadas son de la raíz
 * (`boundsInRoot` / `localToRoot`): el hit-test de columnas y el fantasma
 * usan el mismo sistema.
 */
internal class BoardDragState {
    /** Tarjeta que se arrastra, o null si no hay arrastre. */
    var dragging by mutableStateOf<BoardItem?>(null)
        private set

    /** Posición del dedo en coordenadas de la raíz. */
    var pointerOffset by mutableStateOf(Offset.Zero)
        private set

    /** Columna bajo el dedo, o null si no hay ninguna. */
    var targetColumn by mutableStateOf<BoardColumn?>(null)
        private set

    val isDragging: Boolean get() = dragging != null

    /** Límites de cada columna visible, en coordenadas de la raíz. */
    val columnBounds = mutableStateMapOf<BoardColumn, Rect>()

    /** Hasta cuándo se ignoran los toques (clic justo tras soltar). */
    private var clickGuardUntil by mutableLongStateOf(0L)

    fun start(item: BoardItem, rootOffset: Offset) {
        dragging = item
        pointerOffset = rootOffset
        targetColumn = hitTest(rootOffset)
    }

    fun move(rootOffset: Offset) {
        if (dragging == null) return
        pointerOffset = rootOffset
        targetColumn = hitTest(rootOffset)
    }

    /**
     * Suelta: devuelve (id, columna destino) si hay que mover, o null si se
     * soltó fuera de una columna o sobre la columna de origen. El clic
     * queda suprimido un instante para no abrir nada por accidente.
     */
    fun end(): Pair<String, BoardColumn>? {
        val item = dragging
        val target = targetColumn
        dragging = null
        targetColumn = null
        clickGuardUntil = System.currentTimeMillis() + 350L
        if (item == null) return null
        val from = BoardColumn.entries.firstOrNull { it.state == item.procedure.status }
            ?: return null
        val dest = dropTargetFor(from, target) ?: return null
        return item.procedure.id to dest
    }

    fun cancel() {
        dragging = null
        targetColumn = null
    }

    fun isClickSuppressed(): Boolean = System.currentTimeMillis() < clickGuardUntil

    private fun hitTest(offset: Offset): BoardColumn? =
        columnBounds.entries.firstOrNull { (_, rect) -> rect.contains(offset) }?.key
}

/**
 * Panel: el Kanban actual, intacto (responsivo ancho/teléfono como siempre),
 * ahora con arrastre long-press entre columnas y Realizado plegable.
 */
@Composable
private fun BoardPanelView(
    state: BoardUiState,
    onMove: (String, BoardColumn) -> Unit,
    onScheduleClick: (BoardItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Arrastre compartido por el layout ancho y el pager del teléfono.
    val dragState = remember { BoardDragState() }
    // Realizado plegable: sobrevive a rotación.
    var doneCollapsed by rememberSaveable { mutableStateOf(false) }
    var panelOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    val onDragStart: (BoardItem, Offset) -> Unit =
        { item, offset -> dragState.start(item, offset) }
    val onDragMove: (Offset) -> Unit = { dragState.move(it) }
    val onDragEnd: () -> Unit = { dragState.end()?.let { (id, column) -> onMove(id, column) } }
    val onDragCancel: () -> Unit = { dragState.cancel() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { panelOriginInRoot = it.boundsInRoot().topLeft },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth > 600.dp
            if (wide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BoardColumnView(
                        column = BoardColumn.PROPOSED,
                        items = state.proposed,
                        onMove = onMove,
                        onScheduleClick = onScheduleClick,
                        dragState = dragState,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier.weight(1f),
                        scrollable = true,
                    )
                    BoardColumnView(
                        column = BoardColumn.SCHEDULED,
                        items = state.scheduled,
                        onMove = onMove,
                        onScheduleClick = onScheduleClick,
                        dragState = dragState,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier.weight(1f),
                        scrollable = true,
                    )
                    if (doneCollapsed) {
                        CollapsedDoneStrip(
                            count = state.done.size,
                            onExpand = { doneCollapsed = false },
                            onPositioned = { dragState.columnBounds[BoardColumn.DONE] = it },
                        )
                    } else {
                        BoardColumnView(
                            column = BoardColumn.DONE,
                            items = state.done,
                            onMove = onMove,
                            onScheduleClick = onScheduleClick,
                            dragState = dragState,
                            onDragStart = onDragStart,
                            onDragMove = onDragMove,
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragCancel,
                            onCollapse = { doneCollapsed = true },
                            modifier = Modifier.weight(1f),
                            scrollable = true,
                        )
                    }
                }
            } else {
                // Teléfono: Kanban auténtico tipo Trello — 3 páginas de ancho
                // completo con swipe horizontal (antes: columnas apiladas, casi
                // idénticas a la vista Lista).
                BoardPagerView(
                    state = state,
                    onMove = onMove,
                    onScheduleClick = onScheduleClick,
                    dragState = dragState,
                    onDragStart = onDragStart,
                    onDragMove = onDragMove,
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragCancel,
                    doneCollapsed = doneCollapsed,
                    onToggleDoneCollapsed = { doneCollapsed = !doneCollapsed },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // Fantasma que sigue al dedo mientras se arrastra.
        val dragged = dragState.dragging
        if (dragged != null) {
            val ghostWidthPx = with(density) { 280.dp.toPx() }
            val ghostHeightPx = with(density) { 56.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragState.pointerOffset.x - panelOriginInRoot.x - ghostWidthPx / 2)
                                .roundToInt(),
                            (dragState.pointerOffset.y - panelOriginInRoot.y - ghostHeightPx / 2)
                                .roundToInt(),
                        )
                    }
                    .width(280.dp)
                    .shadow(12.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(12.dp),
            ) {
                Column {
                    Text(
                        dragged.procedure.kind,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        dragged.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Panel en teléfono: Kanban real tipo Trello. Tres páginas de ancho completo
 * (Propuesto → Programado → Realizado) con desplazamiento horizontal; cada
 * página desplaza su propia lista vertical de tarjetas.
 *
 * Arrastre: mientras se arrastra una tarjeta el swipe del pager se apaga
 * (`userScrollEnabled = false`) y acercar el dedo al borde izquierdo o
 * derecho cambia de página, para soltar en otra columna.
 */
@Composable
private fun BoardPagerView(
    state: BoardUiState,
    onMove: (String, BoardColumn) -> Unit,
    onScheduleClick: (BoardItem) -> Unit,
    dragState: BoardDragState,
    onDragStart: (BoardItem, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    doneCollapsed: Boolean,
    onToggleDoneCollapsed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Realizado oculto = pager de 2 páginas.
    val pages = remember(doneCollapsed, state) {
        val all = listOf(
            BoardColumn.PROPOSED to state.proposed,
            BoardColumn.SCHEDULED to state.scheduled,
            BoardColumn.DONE to state.done,
        )
        if (doneCollapsed) all.dropLast(1) else all
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var pagerWidthPx by remember { mutableIntStateOf(0) }
    var lastHopAt by remember { mutableLongStateOf(0L) }

    // Auto-scroll de página en los bordes durante el arrastre.
    LaunchedEffect(dragState.isDragging) {
        if (!dragState.isDragging) return@LaunchedEffect
        val edgePx = with(density) { 56.dp.toPx() }
        snapshotFlow { dragState.pointerOffset }.collect { offset ->
            val now = System.currentTimeMillis()
            if (pagerWidthPx <= 0 || now - lastHopAt < 700L) return@collect
            val page = pagerState.currentPage
            if (offset.x < edgePx && page > 0) {
                lastHopAt = now
                scope.launch { pagerState.animateScrollToPage(page - 1) }
            } else if (offset.x > pagerWidthPx - edgePx && page < pages.size - 1) {
                lastHopAt = now
                scope.launch { pagerState.animateScrollToPage(page + 1) }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Indicador de páginas: títulos con contador, tocables + control
        // para ocultar/mostrar Realizado.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            pages.forEachIndexed { index, (column, items) ->
                val selected = pagerState.currentPage == index
                TextButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        "${column.title} (${items.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
            IconButton(
                onClick = {
                    scope.launch {
                        // Si se oculta Realizado estando en su página, primero
                        // se vuelve a Programado: el pager no admite página
                        // fuera de rango al cambiar el conteo.
                        if (!doneCollapsed && pagerState.currentPage == pages.lastIndex &&
                            pages.size == 3
                        ) {
                            pagerState.scrollToPage(1)
                        }
                        onToggleDoneCollapsed()
                    }
                },
            ) {
                Icon(
                    if (doneCollapsed) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (doneCollapsed) "Mostrar Realizado"
                    else "Ocultar Realizado",
                    tint = TextSecondary,
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !dragState.isDragging,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { pagerWidthPx = it.size.width },
        ) { page ->
            val (column, items) = pages[page]
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .onGloballyPositioned {
                        dragState.columnBounds[column] = it.boundsInRoot()
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.procedure.id }) { item ->
                    ProcedureCard(
                        item = item,
                        onMove = onMove,
                        onScheduleClick = onScheduleClick,
                        dragState = dragState,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // Hueco en el destino mientras se arrastra hacia aquí.
                if (dragState.targetColumn == column &&
                    dragState.dragging?.procedure?.status != column.state
                ) {
                    item(key = "drop-placeholder") { DropPlaceholder() }
                }
            }
        }
    }
}

/** Lista: todos los procedimientos agrupados por estado, ordenados por cama. */
@Composable
private fun BoardListView(
    state: BoardUiState,
    onMove: (String, BoardColumn) -> Unit,
    onScheduleClick: (BoardItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        boardSection(BoardColumn.PROPOSED, state.proposed.sortedByBed(), onMove, onScheduleClick)
        boardSection(BoardColumn.SCHEDULED, state.scheduled.sortedByBed(), onMove, onScheduleClick)
        boardSection(BoardColumn.DONE, state.done.sortedByBed(), onMove, onScheduleClick)
    }
}

private fun LazyListScope.boardSection(
    column: BoardColumn,
    items: List<BoardItem>,
    onMove: (String, BoardColumn) -> Unit,
    onScheduleClick: (BoardItem) -> Unit,
) {
    item(key = "header-${column.name}") {
        Text(
            "${column.title} (${items.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    items(items, key = { "card-${it.procedure.id}" }) { item ->
        ProcedureCard(
            item = item,
            onMove = onMove,
            onScheduleClick = onScheduleClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BoardColumnView(
    column: BoardColumn,
    items: List<BoardItem>,
    onMove: (String, BoardColumn) -> Unit,
    onScheduleClick: (BoardItem) -> Unit,
    dragState: BoardDragState,
    onDragStart: (BoardItem, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * true: la columna tiene altura acotada (tablet) y puede desplazar su
     * propia lista. false: vive dentro de un LazyColumn padre (teléfono);
     * un LazyColumn anidado recibiría altura infinita y tumba la app
     * (IllegalStateException al medir), así que se lista con Column.
     */
    scrollable: Boolean,
    /** Solo Realizado: plegar la columna a una franja. null = sin plegado. */
    onCollapse: (() -> Unit)? = null,
) {
    val showPlaceholder = dragState.targetColumn == column &&
        dragState.dragging?.procedure?.status != column.state
    Column(
        modifier = modifier.onGloballyPositioned {
            dragState.columnBounds[column] = it.boundsInRoot()
        },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${column.title} (${items.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            if (onCollapse != null) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        Icons.Filled.KeyboardArrowRight,
                        contentDescription = "Plegar Realizado",
                        tint = TextSecondary,
                    )
                }
            }
        }
        if (!scrollable || column == BoardColumn.DONE) {
            // Sin desplazamiento propio: lista directa.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    ProcedureCard(
                        item = item,
                        onMove = onMove,
                        onScheduleClick = onScheduleClick,
                        dragState = dragState,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (showPlaceholder) DropPlaceholder()
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items, key = { it.procedure.id }) { item ->
                    ProcedureCard(
                        item = item,
                        onMove = onMove,
                        onScheduleClick = onScheduleClick,
                        dragState = dragState,
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (showPlaceholder) {
                    item(key = "drop-placeholder") { DropPlaceholder() }
                }
            }
        }
    }
}

/** Hueco que marca dónde caería la tarjeta arrastrada. */
@Composable
private fun DropPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, MapsBlue.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .background(MapsBlue.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Soltar aquí",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MapsBlue,
        )
    }
}

/**
 * Franja estrecha de Realizado plegado (ancho): título girado con conteo.
 * Tocar despliega. Sigue siendo destino de arrastre.
 */
@Composable
private fun CollapsedDoneStrip(
    count: Int,
    onExpand: () -> Unit,
    onPositioned: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(48.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onExpand)
            .onGloballyPositioned { onPositioned(it.boundsInRoot()) }
            .semantics { contentDescription = "Mostrar columna Realizado" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Realizado ($count)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            modifier = Modifier.rotate(-90f),
        )
    }
}

/** Píldora de estado pequeña en la tarjeta ("Pendiente"/"Completado"). */
@Composable
private fun StatusTag(
    text: String,
    icon: ImageVector,
    color: Color,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
internal fun ProcedureCard(
    item: BoardItem,
    onMove: (String, BoardColumn) -> Unit,
    modifier: Modifier = Modifier,
    /** "Programar" abre el diálogo de fecha/hora (no mueve directo). */
    onScheduleClick: (BoardItem) -> Unit = {},
    /** null = sin arrastre (Lista y Calendario). */
    dragState: BoardDragState? = null,
    onDragStart: ((BoardItem, Offset) -> Unit)? = null,
    onDragMove: ((Offset) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
) {
    val p = item.procedure
    val column = BoardColumn.entries.firstOrNull { it.state == p.status }
    val stateColor = boardStripeColor(p.status)
    // Botones de acción más grandes (el comportamiento onMove no cambia).
    val bigButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    // Tras soltar un arrastre, el toque inmediato se ignora: no abrir nada
    // por accidente (p. ej. el botón que quedó bajo el dedo).
    val clickBlocked: () -> Boolean = { dragState?.isClickSuppressed() == true }
    val isBeingDragged = dragState?.dragging?.procedure?.id == p.id

    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val dragModifier = if (onDragStart != null) {
        Modifier.pointerInput(p.id) {
            detectDragGesturesAfterLongPress(
                onDragStart = { local ->
                    cardCoords?.let { coords -> onDragStart(item, coords.localToRoot(local)) }
                },
                onDrag = { change, _ ->
                    change.consume()
                    onDragMove?.invoke(
                        cardCoords?.localToRoot(change.position) ?: Offset.Zero,
                    )
                },
                onDragEnd = { onDragEnd?.invoke() },
                onDragCancel = { onDragCancel?.invoke() },
            )
        }
    } else Modifier

    Card(
        modifier = modifier
            .onGloballyPositioned { cardCoords = it }
            .then(dragModifier)
            .graphicsLayer { alpha = if (isBeingDragged) 0.35f else 1f },
        colors = CardDefaults.cardColors(
            containerColor = if (p.status == BoardColumn.DONE.state)
                MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            // Cinta de estado: el color identifica la columna de un vistazo.
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(stateColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.bed != null) {
                        Text(
                            "CAMA ${item.bed}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    // Icono circular tintado con el color del estado.
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(stateColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when (column) {
                                BoardColumn.PROPOSED -> Icons.Filled.Edit
                                BoardColumn.SCHEDULED -> Icons.Filled.CalendarMonth
                                else -> Icons.Filled.CheckCircle
                            },
                            contentDescription = null,
                            tint = stateColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    p.kind,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    item.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                // Prioridad + fecha/hora programada.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PriorityPill(priority = p.priority)
                    val dateLabel = p.scheduledDate
                        ?.takeIf { it.isNotBlank() }
                        ?.let { shortDateLabel(it) }
                    val timeLabel = p.scheduledTime?.takeIf { it.isNotBlank() }
                    val dateTime = listOfNotNull(dateLabel, timeLabel).joinToString(" · ")
                    if (dateTime.isNotEmpty()) {
                        Text(
                            dateTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }
                // Nota (1-2 líneas, elipsis).
                p.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Píldora de estado (mockup): Pendiente en Programado,
                // Completado en Realizado.
                when (column) {
                    BoardColumn.SCHEDULED -> StatusTag(
                        text = "Pendiente",
                        icon = Icons.Filled.HourglassEmpty,
                        color = stateColor,
                    )
                    BoardColumn.DONE -> StatusTag(
                        text = "Completado",
                        icon = Icons.Filled.CheckCircle,
                        color = stateColor,
                    )
                    else -> {}
                }
                Spacer(Modifier.height(2.dp))
                when (p.status) {
                    BoardColumn.PROPOSED.state -> {
                        Button(
                            onClick = { if (!clickBlocked()) onScheduleClick(item) },
                            colors = ButtonDefaults.buttonColors(containerColor = MapsBlue),
                            contentPadding = bigButtonPadding,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Programar")
                        }
                    }
                    BoardColumn.SCHEDULED.state -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { if (!clickBlocked()) onMove(p.id, BoardColumn.DONE) },
                                colors = ButtonDefaults.buttonColors(containerColor = MapsBlue),
                                contentPadding = bigButtonPadding,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Realizado ✓")
                            }
                            TextButton(
                                onClick = { if (!clickBlocked()) onMove(p.id, BoardColumn.PROPOSED) },
                            ) {
                                Text("← Propuesto")
                            }
                        }
                    }
                    else -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "✓ Completado",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            TextButton(
                                onClick = { if (!clickBlocked()) onMove(p.id, BoardColumn.SCHEDULED) },
                            ) {
                                Text("← Programado")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Píldora de prioridad: P1 Alta en rojo, P2 Media en ámbar, P3 Baja neutra. */
@Composable
private fun PriorityPill(priority: ClinicalPriority) {
    val (label, color) = when (priority) {
        ClinicalPriority.P1 -> "P1 · Alta" to PriorityP1
        ClinicalPriority.P2 -> "P2 · Media" to PriorityP2
        ClinicalPriority.P3 -> "P3 · Baja" to PriorityP3
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

/** Color de la cinta lateral según la columna (paleta del sistema de diseño). */
private fun boardStripeColor(status: ProcedureState): Color = when (status) {
    BoardColumn.PROPOSED.state -> ClinicalWatch
    BoardColumn.SCHEDULED.state -> PaseRevistaPrimary
    else -> ClinicalStable
}
