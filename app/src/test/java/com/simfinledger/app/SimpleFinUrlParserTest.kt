package com.simfinledger.app

import com.simfinledger.app.data.remote.SimpleFinUrlParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class SimpleFinUrlParserTest {

    @Test
    fun decodeSetupToken_handlesStandardBase64WithWhitespace() {
        val rawUrl = "https://beta-bridge.simplefin.org/simplefin/claim/abc123"
        val encoded = Base64.getEncoder().encodeToString(rawUrl.toByteArray(Charsets.UTF_8))
        val withWhitespace = "  ${encoded.take(20)}\n${encoded.drop(20)}  "

        val result = SimpleFinUrlParser.decodeSetupToken(withWhitespace)
        assertTrue(result.isSuccess)
        assertEquals(rawUrl, result.getOrThrow().toString())
    }

    @Test
    fun decodeSetupToken_handlesUrlSafeBase64() {
        val rawUrl = "https://bridge.simplefin.org/simplefin/claim/test+token/123?foo=bar"
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(rawUrl.toByteArray(Charsets.UTF_8))

        val result = SimpleFinUrlParser.decodeSetupToken(encoded)
        assertTrue(result.isSuccess)
        assertEquals(rawUrl, result.getOrThrow().toString())
    }

    @Test
    fun decodeSetupToken_rejectsHttpAndInvalidBase64() {
        val httpToken = Base64.getEncoder().encodeToString("http://example.com/claim/1".toByteArray(Charsets.UTF_8))
        assertTrue(SimpleFinUrlParser.decodeSetupToken(httpToken).isFailure)
        assertTrue(SimpleFinUrlParser.decodeSetupToken("not!!valid!!base64").isFailure)
        assertTrue(SimpleFinUrlParser.decodeSetupToken("   ").isFailure)
    }

    @Test
    fun parseAccessUrl_stripsAndPercentDecodesCredentialsIncludingPlus() {
        val raw = "https://user%2Bname:p%40ss%2Bword%21@beta-bridge.simplefin.org/simplefin/"
        val result = SimpleFinUrlParser.parseAccessUrl(raw)
        assertTrue(result.isSuccess)
        val parsed = result.getOrThrow()
        assertEquals("user+name", parsed.username)
        assertEquals("p@ss+word!", parsed.password)
        assertEquals("beta-bridge.simplefin.org", parsed.displayHost)
        assertEquals("https://beta-bridge.simplefin.org/simplefin/", parsed.baseUrl.toString())
        assertEquals("", parsed.baseUrl.username)
        assertEquals("", parsed.baseUrl.password)
    }

    @Test
    fun parseAccessUrl_requiresHttpsAndCredentials() {
        assertTrue(SimpleFinUrlParser.parseAccessUrl("http://u:p@example.com/simplefin").isFailure)
        assertTrue(SimpleFinUrlParser.parseAccessUrl("https://example.com/simplefin").isFailure)
    }

    @Test
    fun buildAccountsUrl_normalizesTrailingSlashAndAddsParams() {
        val base = "https://beta-bridge.simplefin.org/simplefin/".toHttpUrl()
        val accountsUrl = SimpleFinUrlParser.buildAccountsUrl(
            baseUrl = base,
            startDateEpochSeconds = 1700000000L,
            endDateEpochSeconds = 1700086400L,
            includePending = true,
            balancesOnly = false
        )
        assertEquals(
            "https://beta-bridge.simplefin.org/simplefin/accounts?start-date=1700000000&end-date=1700086400&pending=1",
            accountsUrl.toString()
        )
    }

    @Test
    fun redact_removesEmbeddedCredentials() {
        val redacted = SimpleFinUrlParser.redact("https://secretUser:secretPass@bridge.simplefin.org/simplefin")
        assertFalse(redacted.contains("secretUser"))
        assertFalse(redacted.contains("secretPass"))
        assertEquals("https://bridge.simplefin.org/simplefin", redacted)
    }
}
