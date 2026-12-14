package com.platinum20.dashboard

import com.platinum20.dashboard.notes.Habit
import com.platinum20.dashboard.notes.NoteLists
import com.platinum20.dashboard.ui.screens.AppuntiPart
import com.platinum20.dashboard.ui.screens.HOME_TODO_MAX
import com.platinum20.dashboard.ui.screens.LooseItem
import com.platinum20.dashboard.ui.screens.LooseKind
import com.platinum20.dashboard.ui.screens.appuntiCard
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La card Appunti in Home: le parti in ordine, il numero, una nota mai due volte. */
class AppuntiCardTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun todo(i: Int) = LooseItem("task-$i", LooseKind.TODO, "Cosa $i")

    @Test fun partiInOrdineEConto() {
        val todos = (1..7).map(::todo)
        val list = NoteLists.Row(9, "Valigia", listOf(NoteLists.Entry(0, "Ombrello", false), NoteLists.Entry(1, "Documenti", true)), pinned = false)
        fun note(id: Long, title: String) = LooseItem("note-$id", LooseKind.NOTE, title,
            row = com.platinum20.dashboard.agenda.AgendaItem.of(com.platinum20.dashboard.notes.Note(id, title), today))
        val jottings = listOf(note(9, "Valigia"), note(10, "Idea"))
        val card = appuntiCard(todos, jottings, listOf(Habit(1, "Leggere")), listOf(list), found = 1, today = today)
        assertEquals(listOf("Found", "Todos", "Habits", "Lists", "Notes"), card.parts.map { it::class.simpleName })
        val shown = card.parts[1] as AppuntiPart.Todos
        assertEquals(HOME_TODO_MAX, shown.items.size)
        assertEquals(2, shown.more)
        // La lista non torna fra le note.
        assertEquals(listOf("note-10"), (card.parts[4] as AppuntiPart.Notes).items.map { it.key })
        // 7 da fare + 1 abitudine + 1 lista aperta + 1 trovata.
        assertEquals(10, card.count)
    }

    @Test fun vuota() {
        val card = appuntiCard(emptyList(), emptyList(), emptyList(), emptyList(), found = 0, today = today)
        assertTrue(card.empty)
        assertEquals(0, card.count)
    }
}
