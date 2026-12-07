package com.hush.focus.data.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

class SpotifyAuthTest {

    private val random = SecureRandom()

    @Test
    fun verifierIsUrlSafeAndLongEnough() {
        val verifier = SpotifyAuth.newVerifier(random)
        assertTrue(verifier.length in 43..128)
        assertTrue(verifier.all { it.isLetterOrDigit() || it == '-' || it == '_' })
    }

    @Test
    fun challengeIsSha256OfVerifier() {
        val verifier = "hush-test-verifier"
        val expected = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        )
        assertEquals(expected, SpotifyAuth.challenge(verifier))
        assertNotEquals(verifier, SpotifyAuth.challenge(verifier))
    }

    @Test
    fun authorizeUrlCarriesPkceAndRedirect() {
        val url = SpotifyAuth.buildAuthorizeUrl(
            clientId = "client-id",
            redirectUri = "http://127.0.0.1:17890/callback",
            verifier = "verifier",
            state = "state"
        )
        assertTrue(url.startsWith(SpotifyAuth.AUTHORIZE_URL))
        assertTrue(url.contains("response_type=code"))
        assertTrue(url.contains("code_challenge_method=S256"))
        assertTrue(url.contains("code_challenge="))
        assertTrue(url.contains("redirect_uri=http%3A%2F%2F127.0.0.1%3A17890%2Fcallback"))
        assertTrue(url.contains("client_id=client-id"))
        assertTrue(url.contains("state=state"))
    }

    @Test
    fun redirectParsingHandlesCodeAndErrors() {
        val code = SpotifyAuth.parseRedirect("code=abc&state=xyz")
        assertEquals("abc", code?.code)
        assertEquals("xyz", code?.state)
        assertNull(code?.error)

        val denied = SpotifyAuth.parseRedirect("error=access_denied&state=xyz")
        assertEquals("access_denied", denied?.error)
        assertNull(SpotifyAuth.parseRedirect("untouched=1"))
        assertNull(SpotifyAuth.parseRedirect(""))
    }
}
