package com.reynelbusto.paserevista

import com.reynelbusto.paserevista.presentation.agenda.AgendaDayInput
import com.reynelbusto.paserevista.presentation.agenda.AgendaDaySection
import com.reynelbusto.paserevista.presentation.agenda.BedMark
import com.reynelbusto.paserevista.presentation.agenda.DayEventType
import com.reynelbusto.paserevista.presentation.agenda.DayLayout
import com.reynelbusto.paserevista.presentation.agenda.DueBucket
import com.reynelbusto.paserevista.presentation.agenda.DueItemInput
import com.reynelbusto.paserevista.presentation.agenda.agendaDayTitle
import com.reynelbusto.paserevista.presentation.agenda.bedsByDate
import com.reynelbusto.paserevista.presentation.agenda.bucketDueItems
import com.reynelbusto.paserevista.presentation.agenda.buildDayEvents
import com.reynelbusto.paserevista.presentation.agenda.classifyDueDate
import com.reynelbusto.paserevista.presentation.agenda.classifyHistoryEvent
import com.reynelbusto.paserevista.presentation.agenda.combineDayCounts
import com.reynelbusto.paserevista.presentation.agenda.computeDayIndices
import com.reynelbusto.paserevista.presentation.agenda.computeDayMarks
import com.reynelbusto.paserevista.presentation.agenda.dayOfMonth
import com.reynelbusto.paserevista.presentation.agenda.dueBucketTitle
import com.reynelbusto.paserevista.presentation.agenda.filterAgendaSections
import com.reynelbusto.paserevista.presentation.agenda.filterCardRows
import com.reynelbusto.paserevista.presentation.agenda.foldSearchText
import com.reynelbusto.paserevista.presentation.agenda.formatHour
import com.reynelbusto.paserevista.presentation.agenda.markBeds
import com.reynelbusto.paserevista.presentation.agenda.matchesQuery
import com.reynelbusto.paserevista.presentation.agenda.prettyDayEs
import com.reynelbusto.paserevista.presentation.agenda.proceduresByDate
import com.reynelbusto.paserevista.domain.model.CaseCard
import com.reynelbusto.paserevista.domain.model.CaseHistoryEntry
import com.reynelbusto.paserevista.domain.model.ClinicalPriority
import com.reynelbusto.paserevista.domain.model.Patient
import com.reynelbusto.paserevista.presentation.camas.CardRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaLogicTest {

    @Test
    fun `markBeds distingue continuas de nuevas`() {
        val marks = markBeds(setOf("1", "2", "5"), setOf("1", "2", "3"))
        assertEquals(BedMark.CONTINUING, marks["1"])
        assertEquals(BedMark.CONTINUING, marks["2"])
        assertEquals(BedMark.NEW, marks["5"])
    }

    @Test
    fun `markBeds con día anterior vacío marca todo nuevo`() {
        val marks = markBeds(setOf("1", "2"), emptySet())
        assertTrue(marks.values.all { it == BedMark.NEW })
    }

    @Test
    fun `computeDayMarks compara cada día con el anterior de la lista`() {
        val days = listOf(
            // Hoy (lo más nuevo primero).
            AgendaDayInput("2026-10-08", setOf("1", "2", "3")),
            AgendaDayInput("2026-10-07", setOf("1", "2")),
            AgendaDayInput("2026-10-06", setOf("1", "4")),
        )
        val marks = computeDayMarks(days)
        // 8 oct: 1 y 2 vienen del 7; 3 es nueva.
        assertEquals(BedMark.CONTINUING, marks["2026-10-08"]!!["1"])
        assertEquals(BedMark.CONTINUING, marks["2026-10-08"]!!["2"])
        assertEquals(BedMark.NEW, marks["2026-10-08"]!!["3"])
        // 7 oct: 1 viene del 6; 2 es nueva.
        assertEquals(BedMark.CONTINUING, marks["2026-10-07"]!!["1"])
        assertEquals(BedMark.NEW, marks["2026-10-07"]!!["2"])
        // 6 oct: el más antiguo, sin anterior cargado → todo nuevo.
        assertTrue(marks["2026-10-06"]!!.values.all { it == BedMark.NEW })
    }

    @Test
    fun `computeDayMarks con lista vacía no falla`() {
        assertTrue(computeDayMarks(emptyList()).isEmpty())
    }

    @Test
    fun `prettyDayEs formatea en español`() {
        assertEquals("Jueves 8 de octubre", prettyDayEs("2026-10-08"))
        assertEquals("Miércoles 7 de octubre", prettyDayEs("2026-10-07"))
    }

    @Test
    fun `prettyDayEs con fecha inválida devuelve el texto tal cual`() {
        assertEquals("no-fecha", prettyDayEs("no-fecha"))
    }

    @Test
    fun `agendaDayTitle etiqueta Hoy y Ayer`() {
        assertEquals(
            "Hoy · Jueves 8 de octubre",
            agendaDayTitle("2026-10-08", "2026-10-08"),
        )
        assertEquals(
            "Ayer · Miércoles 7 de octubre",
            agendaDayTitle("2026-10-07", "2026-10-08"),
        )
        assertEquals(
            "Martes 6 de octubre",
            agendaDayTitle("2026-10-06", "2026-10-08"),
        )
    }

    /* ── Bitácora del día ── */

    @Test
    fun `classifyHistoryEvent por convenciones de texto`() {
        assertEquals(DayEventType.INGRESO, classifyHistoryEvent("Cama 5 añadida"))
        assertEquals(DayEventType.ALTA, classifyHistoryEvent("Alta — egreso"))
        assertEquals(DayEventType.ALTA, classifyHistoryEvent("Alta — a su domicilio"))
        assertEquals(
            DayEventType.PENDIENTE,
            classifyHistoryEvent("Pendiente completado: hemoglobina"),
        )
        assertEquals(
            DayEventType.PIZARRA,
            classifyHistoryEvent("Marcada LISTO — sube a la pizarra"),
        )
        assertEquals(
            DayEventType.PIZARRA,
            classifyHistoryEvent("Vuelve a Pendiente — baja de la pizarra"),
        )
        assertEquals(
            DayEventType.CAMBIO,
            classifyHistoryEvent("Diagnóstico: colecistitis → colelitiasis"),
        )
    }

    @Test
    fun `buildDayEvents ordena por hora y resuelve la cama`() {
        val entries = listOf(
            CaseHistoryEntry("h2", "p2", "j1", 2000L, "Alta — egreso"),
            CaseHistoryEntry("h1", "p1", "j1", 1000L, "Cama 5 añadida"),
            CaseHistoryEntry("h3", "p9", "j1", 1500L, "Diagnóstico: x"),
        )
        val events = buildDayEvents(entries, mapOf("p1" to "5", "p2" to "7"))
        assertEquals(3, events.size)
        assertEquals(1000L, events[0].occurredAt)
        assertEquals("5", events[0].bed)
        assertEquals(DayEventType.INGRESO, events[0].type)
        assertEquals(1500L, events[1].occurredAt)
        assertEquals(null, events[1].bed)
        assertEquals(DayEventType.CAMBIO, events[1].type)
        assertEquals(2000L, events[2].occurredAt)
        assertEquals("7", events[2].bed)
        assertEquals(DayEventType.ALTA, events[2].type)
    }

    /* ── Hora y tira de fechas ── */

    @Test
    fun `formatHour devuelve HH-mm`() {
        // 2026-10-11T14:35:00Z en cualquier zona: formato de 5 caracteres.
        val h = formatHour(1760193300000L)
        assertTrue(h.matches(Regex("\\d{2}:\\d{2}")))
    }

    @Test
    fun `dayOfMonth extrae el día`() {
        assertEquals("8", dayOfMonth("2026-10-08"))
        assertEquals("1", dayOfMonth("2026-10-01"))
        assertEquals("no-fecha", dayOfMonth("no-fecha"))
    }

    @Test
    fun `computeDayIndices respeta el orden de ítems por día`() {
        // Día 1: cabecera + nota + etiqueta + 2 eventos + 3 camas = 8 ítems.
        // Día 2: cabecera + nota + 1 cama = 3 ítems (sin eventos).
        val indices = computeDayIndices(
            listOf(
                DayLayout("j1", hasEvents = true, eventCount = 2, rowCount = 3),
                DayLayout("j2", hasEvents = false, eventCount = 0, rowCount = 1),
            ),
        )
        assertEquals(0, indices["j1"])
        assertEquals(8, indices["j2"])
    }

    @Test
    fun `computeDayIndices con lista vacía no falla`() {
        assertTrue(computeDayIndices(emptyList()).isEmpty())
    }

    /* ── Buscador (Camas y Agenda) ── */

    private fun row(
        bed: String,
        name: String? = null,
        diagnosis: String? = null,
        mainDiagnosis: String? = null,
    ) = CardRow(
        card = CaseCard(
            id = "c-$bed",
            patientId = "p-$bed",
            journeyId = "j1",
            bed = bed,
            diagnosis = diagnosis,
            createdAt = 1L,
            updatedAt = 1L,
        ),
        patient = Patient(
            id = "p-$bed",
            fullName = name,
            birthDate = null,
            sex = null,
            hcNumber = null,
            serviceId = "s1",
            admissionDate = "2026-10-08",
            mainDiagnosis = mainDiagnosis,
            createdAt = 1L,
            updatedAt = 1L,
        ),
        openPendings = emptyList(),
        customFields = emptyList(),
        history = emptyList(),
    )

    private fun section(
        journeyId: String,
        date: String,
        rows: List<CardRow>,
        isToday: Boolean = false,
    ) = AgendaDaySection(
        journeyId = journeyId,
        date = date,
        title = date,
        rows = rows,
        marks = emptyMap(),
        isToday = isToday,
        note = null,
        events = emptyList(),
    )

    @Test
    fun `foldSearchText quita tildes y minusculas`() {
        assertEquals("jose perez", foldSearchText("José Pérez"))
        assertEquals("colecistitis", foldSearchText("Colecistitis"))
    }

    @Test
    fun `matchesQuery por cama`() {
        val r = row(bed = "05", name = "José Pérez", diagnosis = "Colecistitis")
        assertTrue(r.matchesQuery("05"))
        assertFalse(r.matchesQuery("12"))
    }

    @Test
    fun `matchesQuery por paciente sin importar tildes ni mayusculas`() {
        val r = row(bed = "05", name = "José Pérez")
        assertTrue(r.matchesQuery("jose"))
        assertTrue(r.matchesQuery("PÉREZ"))
        assertFalse(r.matchesQuery("luis"))
    }

    @Test
    fun `matchesQuery por diagnostico de tarjeta o de paciente`() {
        val byCard = row(bed = "1", diagnosis = "Colecistitis")
        assertTrue(byCard.matchesQuery("colecistitis"))
        val byPatient = row(bed = "2", mainDiagnosis = "Hernia inguinal")
        assertTrue(byPatient.matchesQuery("hernia"))
        assertFalse(byPatient.matchesQuery("colecistitis"))
    }

    @Test
    fun `consulta vacia coincide con todo`() {
        val r = row(bed = "1", name = "Ana")
        assertTrue(r.matchesQuery(""))
        assertTrue(r.matchesQuery("   "))
        assertEquals(listOf(r), filterCardRows(listOf(r), ""))
    }

    @Test
    fun `filterCardRows filtra la lista`() {
        val rows = listOf(
            row(bed = "05", name = "José Pérez"),
            row(bed = "12", name = "Carlos Mendez"),
            row(bed = "08", name = "Luis Torres"),
        )
        assertEquals(listOf(rows[0]), filterCardRows(rows, "jose"))
        assertEquals(listOf(rows[1]), filterCardRows(rows, "12"))
        assertTrue(filterCardRows(rows, "zzz").isEmpty())
    }

    @Test
    fun `filterAgendaSections deja solo los dias con coincidencias`() {
        val day1 = section(
            "j1", "2026-10-08",
            listOf(row(bed = "05", name = "José Pérez"), row(bed = "12", name = "Carlos Mendez")),
            isToday = true,
        )
        val day2 = section("j2", "2026-10-07", listOf(row(bed = "08", name = "Luis Torres")))
        val filtered = filterAgendaSections(listOf(day1, day2), "jose")
        assertEquals(1, filtered.size)
        assertEquals("j1", filtered[0].journeyId)
        assertEquals(1, filtered[0].rows.size)
        assertEquals("05", filtered[0].rows[0].card.bed)
        assertTrue(filterAgendaSections(listOf(day1, day2), "zzz").isEmpty())
        assertEquals(listOf(day1, day2), filterAgendaSections(listOf(day1, day2), ""))
    }

    /* ── Vista Hoy ── */

    @Test
    fun `classifyDueDate clasifica vencidas hoy proximos y sin fecha`() {
        val today = "2026-10-08"
        assertEquals(DueBucket.OVERDUE, classifyDueDate("2026-10-07", today))
        assertEquals(DueBucket.TODAY, classifyDueDate("2026-10-08", today))
        assertEquals(DueBucket.NEXT_7_DAYS, classifyDueDate("2026-10-09", today))
        assertEquals(DueBucket.NEXT_7_DAYS, classifyDueDate("2026-10-15", today))
        assertEquals(DueBucket.LATER, classifyDueDate("2026-10-16", today))
        assertEquals(DueBucket.UNDATED, classifyDueDate(null, today))
        assertEquals(DueBucket.UNDATED, classifyDueDate("", today))
        assertEquals(DueBucket.UNDATED, classifyDueDate("no-fecha", today))
    }

    @Test
    fun `bucketDueItems agrupa y ordena P1 primero`() {
        val today = "2026-10-08"
        val items = listOf(
            DueItemInput("1", "Colecistectomía", "2026-10-08", "05", "José Pérez", true, ClinicalPriority.P3),
            DueItemInput("2", "Hemoglobina", "2026-10-07", "12", "Carlos Mendez", false, ClinicalPriority.P1),
            DueItemInput("3", "Biopsia", "2026-10-07", "08", "Luis Torres", false, ClinicalPriority.P2),
            DueItemInput("4", "Hernioplastia", "2026-10-20", "21", "Ana Ruiz", true, ClinicalPriority.P3),
            DueItemInput("5", "Sutura", null, "03", "Marta Gil", false, ClinicalPriority.P3),
        )
        val groups = bucketDueItems(items, today)
        assertEquals(
            listOf(DueBucket.OVERDUE, DueBucket.TODAY, DueBucket.LATER, DueBucket.UNDATED),
            groups.keys.toList(),
        )
        // Misma fecha: P1 antes que P2.
        assertEquals(listOf("2", "3"), groups[DueBucket.OVERDUE]!!.map { it.id })
        assertEquals(listOf("1"), groups[DueBucket.TODAY]!!.map { it.id })
        assertEquals(listOf("4"), groups[DueBucket.LATER]!!.map { it.id })
        assertEquals(listOf("5"), groups[DueBucket.UNDATED]!!.map { it.id })
        assertTrue(bucketDueItems(emptyList(), today).isEmpty())
    }

    @Test
    fun `dueBucketTitle en espanol`() {
        assertEquals("Vencidas", dueBucketTitle(DueBucket.OVERDUE))
        assertEquals("Hoy", dueBucketTitle(DueBucket.TODAY))
        assertEquals("Próximos 7 días", dueBucketTitle(DueBucket.NEXT_7_DAYS))
        assertEquals("Más adelante", dueBucketTitle(DueBucket.LATER))
        assertEquals("Sin fecha", dueBucketTitle(DueBucket.UNDATED))
    }

    /* ── Calendario ── */

    @Test
    fun `bedsByDate y proceduresByDate suman en combineDayCounts`() {
        val sections = listOf(
            section("j1", "2026-10-08", listOf(row(bed = "05"), row(bed = "12")), isToday = true),
            section("j2", "2026-10-07", listOf(row(bed = "08"))),
        )
        assertEquals(
            mapOf("2026-10-08" to 2, "2026-10-07" to 1),
            bedsByDate(sections),
        )
        val items = listOf(
            DueItemInput("1", "Colecistectomía", "2026-10-08", "05", "José Pérez", true),
            DueItemInput("2", "Hernioplastia", "2026-10-09", "21", "Ana Ruiz", true),
            // Pendiente: no cuenta como procedimiento.
            DueItemInput("3", "Hemoglobina", "2026-10-08", "12", "Carlos Mendez", false),
            // Sin fecha o inválida: no se puede ubicar en el calendario.
            DueItemInput("4", "Biopsia", null, "08", "Luis Torres", true),
            DueItemInput("5", "Sutura", "no-fecha", "03", "Marta Gil", true),
        )
        assertEquals(
            mapOf("2026-10-08" to 1, "2026-10-09" to 1),
            proceduresByDate(items),
        )
        assertEquals(
            mapOf("2026-10-08" to 3, "2026-10-07" to 1, "2026-10-09" to 1),
            combineDayCounts(bedsByDate(sections), proceduresByDate(items)),
        )
    }
}
