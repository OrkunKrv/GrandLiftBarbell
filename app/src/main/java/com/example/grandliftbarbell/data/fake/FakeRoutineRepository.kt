package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.domain.model.RoutineDraft
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/** Bellekte çalışan [RoutineRepository]. Hareketleri [exercises] üzerinden çözer. */
class FakeRoutineRepository(
    private val exercises: FakeExerciseRepository,
    initial: List<RoutineRecord> = emptyList(),
    /** Gerçek implementasyondaki "antrenmanların routineId'si null olur" davranışı için. */
    private val onRoutineDeleted: (Long) -> Unit = {},
) : RoutineRepository {

    /** Rutinin saklanan hali: hareketler id olarak tutulur. */
    data class RoutineRecord(val id: Long, val draft: RoutineDraft)

    private val records = MutableStateFlow(initial)
    private val nextId = AtomicLong((initial.maxOfOrNull { it.id } ?: 0L) + 1)

    override fun observeRoutines(): Flow<List<Routine>> =
        combine(records, exercises.allExercises) { routines, all ->
            val byId = all.associateBy { it.id }
            routines.map { record ->
                Routine(
                    id = record.id,
                    name = record.draft.name.trim(),
                    note = record.draft.note,
                    exercises = record.draft.exerciseIds.mapNotNull(byId::get),
                )
            }
        }.distinctUntilChanged()

    override fun observeRoutine(id: Long): Flow<Routine?> =
        observeRoutines().map { list -> list.find { it.id == id } }.distinctUntilChanged()

    override suspend fun createRoutine(draft: RoutineDraft): Long {
        val id = nextId.getAndIncrement()
        records.update { it + RoutineRecord(id, draft) }
        return id
    }

    override suspend fun updateRoutine(id: Long, draft: RoutineDraft) {
        records.update { list -> list.map { if (it.id == id) RoutineRecord(id, draft) else it } }
    }

    override suspend fun deleteRoutine(id: Long) {
        records.update { list -> list.filterNot { it.id == id } }
        onRoutineDeleted(id)
    }
}
