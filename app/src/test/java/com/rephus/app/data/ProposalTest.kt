package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProposalTest {
    private val task = Task(5, "Estudar", "Abrir o caderno", "", 19, 0, setOf(1), version = 3)

    private fun queue(vararg items: String) = "[" + items.joinToString(",") + "]"

    @Test
    fun parsesTheThreeKinds() {
        val list = parseQueue(
            queue(
                """{"id":"a1","kind":"create","taskId":0,"baseVersion":0,"reason":"conta","payload":{"title":"Pagar luz","firstStep":"Abrir o banco","hour":9,"minute":0,"days":[],"area":"","due":20812}}""",
                """{"id":"b2","kind":"move","taskId":5,"baseVersion":3,"reason":"chuva","payload":{"hour":20,"minute":30}}""",
                """{"id":"c3","kind":"step","taskId":5,"baseVersion":3,"reason":"x","payload":{"firstStep":"Sentar"}}""",
            ),
        )
        assertEquals(listOf("create", "move", "step"), list.map { it.kind })
        assertEquals(20812L, list[0].due)
        assertEquals(30, list[1].minute)
        assertEquals("chuva", list[1].reason)
    }

    @Test
    fun skipsBrokenItems() {
        val list = parseQueue(
            queue(
                """{"id":"bad id!","kind":"move","taskId":5,"baseVersion":3,"payload":{"hour":9}}""",
                """{"id":"d4","kind":"delete","taskId":5,"baseVersion":3,"payload":{}}""",
                """{"id":"e5","kind":"move","taskId":5,"baseVersion":3,"payload":{"hour":99}}""",
                """{"id":"f6","kind":"create","payload":{"title":"sem hora"}}""",
                """{"id":"g7","kind":"step","taskId":5,"baseVersion":3,"payload":{"firstStep":" "}}""",
                """{"id":"ok","kind":"move","taskId":5,"baseVersion":3,"payload":{"due":20800}}""",
            ),
        )
        assertEquals(listOf("ok"), list.map { it.id })
        assertEquals(emptyList<Proposal>(), parseQueue("not json"))
        assertEquals(emptyList<Proposal>(), parseQueue(null))
    }

    @Test
    fun moveChangesOnlyWhatWasProposed() {
        val p = Proposal("b", "move", 5, 3, hour = 20, minute = 30)
        val change = changeFor(p, listOf(task)) as ProposalChange.Edit
        val moved = change.edit(task)
        assertEquals(20, moved.hour)
        assertEquals(30, moved.minute)
        assertEquals(task.due, moved.due)
        assertEquals(task.title, moved.title)
    }

    @Test
    fun stepKeepsTheTime() {
        val change = changeFor(Proposal("c", "step", 5, 3, firstStep = "Sentar"), listOf(task)) as ProposalChange.Edit
        val edited = change.edit(task)
        assertEquals("Sentar", edited.firstStep)
        assertEquals(19, edited.hour)
    }

    @Test
    fun taskChangedOnThePhoneMakesItStale() {
        val p = Proposal("b", "move", 5, 2, hour = 20, minute = 0)
        assertTrue(changeFor(p, listOf(task)) === ProposalChange.Stale)
        assertTrue(changeFor(p.copy(baseVersion = 3, taskId = 9), listOf(task)) === ProposalChange.Stale)
    }

    @Test
    fun createBuildsANewTaskWithoutAnId() {
        val change = changeFor(Proposal("a", "create", 0, 0, title = "Pagar luz", firstStep = "Abrir o banco", hour = 9, minute = 15, due = 20812), emptyList())
        val made = (change as ProposalChange.NewTask).task
        assertEquals(0, made.id)
        assertEquals("Pagar luz", made.title)
        assertEquals(9, made.hour)
        assertEquals(15, made.minute)
        assertEquals(20812L, made.due)
    }
}
