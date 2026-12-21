package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaudePairTest {
    @Test
    fun challengeMatchesTheRfc7636Example() {
        // RFC 7636, appendix B.
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", challengeOf("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test
    fun verifierIsLongAndUrlSafe() {
        val v = newVerifier()
        assertTrue(v.length >= 43)
        assertTrue(v.matches(Regex("[A-Za-z0-9_-]+")))
        assertTrue(newVerifier() != v)
    }

    @Test
    fun pairUrlCarriesOnlyTheChallenge() {
        assertEquals("https://x.dev/pair/start?challenge=abc", pairUrl("https://x.dev", "abc"))
    }

    @Test
    fun codeIsTakenOnlyFromTheRephusLink() {
        val code = "A".repeat(24)
        assertEquals(code, codeFromLink("rephus://pair?code=$code"))
        assertNull(codeFromLink("https://evil.example/pair?code=$code"))
        assertNull(codeFromLink("rephus://other?code=$code"))
        assertNull(codeFromLink("rephus://pair?code=short"))
        assertNull(codeFromLink("rephus://pair"))
        assertNull(codeFromLink("not a link"))
    }

    @Test
    fun syncBodyLeavesPrivateFieldsOut() {
        val task = Task(3, "Pagar luz", "Abrir o app do banco", "SEGREDO-NOTA", 9, 0, setOf(1), obstacle = "SEGREDO-OBST", voice = "SEGREDO-VOZ", version = 4, updatedAt = 99)
        val text = syncBody(listOf(task))
        assertFalse("SEGREDO" in text)
        val sent = JSONObject(text).getJSONArray("tasks").getJSONObject(0)
        assertEquals(3, sent.getInt("id"))
        assertEquals(4, sent.getInt("version"))
        assertEquals("Pagar luz", sent.getString("title"))
        assertFalse(sent.has("note"))
        assertFalse(sent.has("voice"))
    }
}
