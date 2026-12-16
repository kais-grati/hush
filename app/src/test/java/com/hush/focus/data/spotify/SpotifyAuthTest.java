package com.hush.focus.data.spotify;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for spotify auth behavior.
 */
public class SpotifyAuthTest {

    private final SecureRandom random = new SecureRandom();



    /**
     * Tests verifier is url safe and long enough.
     */
    @Test
    public void verifierIsUrlSafeAndLongEnough() {
        String verifier = SpotifyAuth.newVerifier(random);
        assertTrue(verifier.length() >= 43 && verifier.length() <= 128);
        assertTrue(verifier.matches("[A-Za-z0-9_-]+"));
    }



    /**
     * Tests challenge is sha256 of verifier.
     */
    @Test
    public void challengeIsSha256OfVerifier() throws Exception {
        String verifier = "hush-test-verifier";
        String expected = Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256")
                        .digest(verifier.getBytes(StandardCharsets.US_ASCII))
        );
        assertEquals(expected, SpotifyAuth.challenge(verifier));
        assertNotEquals(verifier, SpotifyAuth.challenge(verifier));
    }



    /**
     * Tests authorize url carries pkce and redirect.
     */
    @Test
    public void authorizeUrlCarriesPkceAndRedirect() {
        String url = SpotifyAuth.buildAuthorizeUrl(
                "client-id",
                "http://127.0.0.1:17890/callback",
                "verifier",
                "state"
        );
        assertTrue(url.startsWith(SpotifyAuth.AUTHORIZE_URL));
        assertTrue(url.contains("response_type=code"));
        assertTrue(url.contains("code_challenge_method=S256"));
        assertTrue(url.contains("code_challenge="));
        assertTrue(url.contains("redirect_uri=http%3A%2F%2F127.0.0.1%3A17890%2Fcallback"));
        assertTrue(url.contains("client_id=client-id"));
        assertTrue(url.contains("state=state"));
    }



    /**
     * Tests redirect parsing handles code and errors.
     */
    @Test
    public void redirectParsingHandlesCodeAndErrors() {
        SpotifyAuth.Redirect code = SpotifyAuth.parseRedirect("code=abc&state=xyz");
        assertEquals("abc", code.getCode());
        assertEquals("xyz", code.getState());
        assertNull(code.getError());

        SpotifyAuth.Redirect denied = SpotifyAuth.parseRedirect("error=access_denied&state=xyz");
        assertEquals("access_denied", denied.getError());
        assertNull(SpotifyAuth.parseRedirect("untouched=1"));
        assertNull(SpotifyAuth.parseRedirect(""));
    }
}
