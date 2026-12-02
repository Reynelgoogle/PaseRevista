package com.reynelbusto.paserevista

import com.reynelbusto.paserevista.domain.model.BoardColumn
import com.reynelbusto.paserevista.presentation.board.dropTargetFor
import com.reynelbusto.paserevista.presentation.board.shortDateLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Regla de destino del arrastre entre columnas y etiqueta de fecha corta. */
class BoardDragTargetTest {

    @Test fun `soltar en otra columna es destino valido`() {
        assertEquals(BoardColumn.SCHEDULED, dropTargetFor(BoardColumn.PROPOSED, BoardColumn.SCHEDULED))
        assertEquals(BoardColumn.PROPOSED, dropTargetFor(BoardColumn.DONE, BoardColumn.PROPOSED))
        assertEquals(BoardColumn.DONE, dropTargetFor(BoardColumn.SCHEDULED, BoardColumn.DONE))
    }

    @Test fun `soltar en la columna de origen no mueve`() {
        assertNull(dropTargetFor(BoardColumn.PROPOSED, BoardColumn.PROPOSED))
        assertNull(dropTargetFor(BoardColumn.DONE, BoardColumn.DONE))
    }

    @Test fun `soltar fuera de cualquier columna no mueve`() {
        assertNull(dropTargetFor(BoardColumn.PROPOSED, null))
        assertNull(dropTargetFor(BoardColumn.SCHEDULED, null))
    }

    @Test fun `fecha corta en espanol`() {
        assertEquals("12 oct", shortDateLabel("2026-10-12"))
        assertEquals("5 ene", shortDateLabel("2026-01-05"))
        assertEquals("5 ene", shortDateLabel("2026-1-5"))
    }

    @Test fun `fecha invalida se devuelve tal cual`() {
        assertEquals("basura", shortDateLabel("basura"))
        assertEquals("", shortDateLabel(""))
    }
}
