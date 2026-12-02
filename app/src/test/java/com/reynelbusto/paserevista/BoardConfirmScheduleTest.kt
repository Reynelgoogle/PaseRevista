package com.reynelbusto.paserevista

import com.reynelbusto.paserevista.core.Clock
import com.reynelbusto.paserevista.domain.model.CaseCard
import com.reynelbusto.paserevista.domain.model.Patient
import com.reynelbusto.paserevista.domain.model.Procedure
import com.reynelbusto.paserevista.domain.model.ProcedureState
import com.reynelbusto.paserevista.domain.repository.CaseCardRepository
import com.reynelbusto.paserevista.domain.repository.CaseHistoryRepository
import com.reynelbusto.paserevista.domain.repository.ClinicalUnitOfWork
import com.reynelbusto.paserevista.domain.repository.PatientRepository
import com.reynelbusto.paserevista.domain.repository.ProcedureRepository
import com.reynelbusto.paserevista.domain.usecase.BoardUseCase
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private class ConfirmClock : Clock {
    override fun nowMillis(): Long = 42L
    override fun todayIso(zone: ZoneId): String = "2026-10-12"
}

private class ConfirmUow : ClinicalUnitOfWork {
    override suspend fun <T> atomic(block: suspend () -> T): T = block()
}

private class ConfirmProcedures : ProcedureRepository {
    val store = mutableMapOf<String, Procedure>()
    override fun observeByJourney(journeyId: String): Flow<List<Procedure>> = MutableStateFlow(emptyList())
    override fun observeActiveAll(): Flow<List<Procedure>> = MutableStateFlow(emptyList())
    override fun observeRecentPerformed(limit: Int): Flow<List<Procedure>> = MutableStateFlow(emptyList())
    override suspend fun getProcedure(id: String): Procedure? = store[id]
    override suspend fun findActiveByPatient(patientId: String): Procedure? = null
    override suspend fun findPerformedByPatientInJourney(patientId: String, journeyId: String): Procedure? = null
    override suspend fun create(procedure: Procedure): String {
        store[procedure.id] = procedure
        return procedure.id
    }
    override suspend fun update(procedure: Procedure) {
        store[procedure.id] = procedure
    }
    override suspend fun deleteByPatient(patientId: String) {}
}

private class ConfirmHistory : CaseHistoryRepository {
    val entries = mutableListOf<String>()
    override fun observeByPatient(patientId: String): Flow<List<com.reynelbusto.paserevista.domain.model.CaseHistoryEntry>> =
        MutableStateFlow(emptyList())
    override suspend fun getByJourney(journeyId: String): List<com.reynelbusto.paserevista.domain.model.CaseHistoryEntry> =
        emptyList()
    override suspend fun log(patientId: String, journeyId: String?, summary: String) {
        entries += summary
    }
}

private object ConfirmPatients : PatientRepository {
    override fun observeActivePatients(serviceId: String): Flow<List<Patient>> = MutableStateFlow(emptyList())
    override fun searchPatients(serviceId: String, query: String): Flow<List<Patient>> = MutableStateFlow(emptyList())
    override suspend fun getPatient(id: String): Patient? = null
    override suspend fun createPatient(patient: Patient): String = patient.id
    override suspend fun updatePatient(patient: Patient) {}
    override suspend fun getActivePatients(serviceId: String): List<Patient> = emptyList()
    override suspend fun findByHc(serviceId: String, hcNumber: String): Patient? = null
    override suspend fun delete(id: String) {}
}

private object ConfirmCards : CaseCardRepository {
    override fun observeByJourney(journeyId: String): Flow<List<CaseCard>> = MutableStateFlow(emptyList())
    override suspend fun getByPatientAndJourney(patientId: String, journeyId: String): CaseCard? = null
    override suspend fun getById(id: String): CaseCard? = null
    override suspend fun findLatestBefore(patientId: String, clinicalDate: String): CaseCard? = null
    override suspend fun findLatestByPatient(patientId: String): CaseCard? = null
    override suspend fun findByJourneyAndBed(journeyId: String, bed: String): CaseCard? = null
    override suspend fun findAllByJourneyAndBed(journeyId: String, bed: String): List<CaseCard> = emptyList()
    override suspend fun create(card: CaseCard): String = card.id
    override suspend fun update(card: CaseCard) {}
    override suspend fun deleteByPatient(patientId: String) {}
    override suspend fun countAll(): Int = 0
    override suspend fun countDistinctBeds(): Int = 0
    override suspend fun recentDiagnoses(limit: Int): List<String> = emptyList()
}

/** Tests de "Programar" con fecha/hora desde la tarjeta Propuesto. */
class BoardConfirmScheduleTest {
    private val procedures = ConfirmProcedures()
    private val history = ConfirmHistory()
    private val board = BoardUseCase(ConfirmUow(), procedures, ConfirmPatients, ConfirmCards, history, ConfirmClock())

    private fun seed(status: ProcedureState = ProcedureState.PENDING, performedAt: Long? = null) =
        Procedure(
            id = "proc1", patientId = "p1", kind = "Apendicectomía",
            status = status, performedAt = performedAt, createdAt = 1L, updatedAt = 1L,
        ).also { procedures.store[it.id] = it }

    @Test fun `programar mueve a Programado con fecha y hora`() = runTest {
        seed()
        board.confirmSchedule("proc1", "2026-10-13", "08:30")
        val updated = procedures.store.getValue("proc1")
        assertEquals(ProcedureState.PREPARATION, updated.status)
        assertEquals("2026-10-13", updated.scheduledDate)
        assertEquals("08:30", updated.scheduledTime)
        assertNull(updated.performedAt)
        assertTrue(history.entries.any { it.contains("Programado para 2026-10-13 08:30") })
    }

    @Test fun `hora en blanco es sin hora`() = runTest {
        seed()
        board.confirmSchedule("proc1", "2026-10-13", "   ")
        val updated = procedures.store.getValue("proc1")
        assertEquals(ProcedureState.PREPARATION, updated.status)
        assertEquals("2026-10-13", updated.scheduledDate)
        assertNull(updated.scheduledTime)
    }

    @Test fun `hora nula es sin hora`() = runTest {
        seed()
        board.confirmSchedule("proc1", "2026-10-13", null)
        assertNull(procedures.store.getValue("proc1").scheduledTime)
    }

    @Test fun `no toca performedAt sellado`() = runTest {
        seed(status = ProcedureState.PERFORMED, performedAt = 99L)
        board.confirmSchedule("proc1", "2026-10-14", null)
        val updated = procedures.store.getValue("proc1")
        assertEquals(ProcedureState.PREPARATION, updated.status)
        assertEquals(99L, updated.performedAt)
    }

    @Test fun `procedimiento inexistente lanza`() = runTest {
        try {
            board.confirmSchedule("no-existe", "2026-10-13", null)
            fail("debió lanzar")
        } catch (e: IllegalStateException) {
            // Esperado.
        }
        assertTrue(procedures.store.isEmpty())
    }
}
