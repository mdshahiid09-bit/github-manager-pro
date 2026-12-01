package com.githubmanager.shahid.app

import com.githubmanager.shahid.app.core.network.LinkHeaderParser
import com.githubmanager.shahid.app.core.security.TokenRedactor
import com.githubmanager.shahid.app.core.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TimeAndSecurityTest {

    @Test
    fun `formats relative time and IST date correctly`() {
        val now = Instant.parse("2026-12-01T12:00:00Z")
        val twoMinAgo = "2026-12-01T11:58:00Z"
        assertEquals("2 min ago", TimeUtils.formatRelative(twoMinAgo, now))
        val ist = TimeUtils.formatIstDateTime(twoMinAgo)
        assertTrue(ist.contains("IST"))
        assertTrue(ist.contains("01 Dec 2026"))
    }

    @Test
    fun `redacts classic and fine-grained GitHub tokens`() {
        val raw = "Authorization: Bearer ghp_1234567890abcdefghij and github_pat_11ABCDEF1234567890"
        val redacted = TokenRedactor.redact(raw)
        assertFalse(redacted.contains("ghp_"))
        assertFalse(redacted.contains("github_pat_"))
        assertTrue(redacted.contains("[REDACTED_TOKEN]"))
    }

    @Test
    fun `parses GitHub Link pagination header`() {
        val header = "<https://api.github.com/user/repos?page=2&per_page=30>; rel=\"next\", <https://api.github.com/user/repos?page=5&per_page=30>; rel=\"last\""
        val info = LinkHeaderParser.parse(header)
        assertTrue(info.hasNext)
        assertEquals(2, info.nextPage)
        assertEquals(5, info.lastPage)
    }
}
