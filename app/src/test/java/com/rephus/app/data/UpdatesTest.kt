package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    @Test fun comparesVersionsByNumber() {
        assertTrue(isNewer("0.10.0", "0.9.9"))
        assertTrue(isNewer("1.0.0", "0.1.0"))
        assertFalse(isNewer("0.1.0", "0.1.0"))
        assertFalse(isNewer("nonsense", "0.1.0"))
    }

    @Test fun readsARelease() = assertEquals(
        Release("0.2.0", "https://example.org/r"),
        releaseFromJson("""{"tag_name":"v0.2.0","html_url":"https://example.org/r"}"""),
    )
}
