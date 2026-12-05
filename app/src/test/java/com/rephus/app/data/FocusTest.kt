package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusTest {
    @Test fun theLastAppThatCameForwardIsOnScreen() =
        assertEquals("b", frontApp(listOf("a" to true, "b" to true, "a" to false)))

    @Test fun nothingAfterLeavingIt() = assertNull(frontApp(listOf("a" to true, "a" to false)))
}
