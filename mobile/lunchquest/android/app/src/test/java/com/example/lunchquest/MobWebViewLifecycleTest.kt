package com.example.lunchquest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MobWebViewLifecycleTest {

    private val url = "https://allowed.example/start"

    @Test
    fun unrestrictedDefaultsLoadAndShareIdentity() {
        val absent = MobWebViewRequest.from(url, null)
        val empty = MobWebViewRequest.from(url, "")

        assertEquals(absent, empty)
        assertEquals(MobWebViewAction.LOAD, absent.initialAction())
    }

    @Test
    fun emptyUrlStaysIdle() {
        val request = MobWebViewRequest.from("", "\u0000")

        assertTrue(request.isIdle)
        assertEquals(MobWebViewAction.IDLE, request.initialAction())
    }

    @Test
    fun escapedNulBlocksEveryInitialUrl() {
        val request = MobWebViewRequest.from(url, "\u0000")

        assertEquals(MobWebViewAction.BLOCK, request.initialAction())
        assertFalse(request.allows(url))
    }

    @Test
    fun sameUrlWithNarrowedPolicyGetsNewBlockedIdentity() {
        val allowed = MobWebViewRequest.from(url, "https://allowed.example")
        val narrowed = MobWebViewRequest.from(url, "https://other.example")

        assertNotEquals(allowed, narrowed)
        assertEquals(MobWebViewAction.BLOCK, narrowed.initialAction())
    }

    @Test
    fun changedDisallowedUrlGetsNewBlockedIdentity() {
        val allowed = MobWebViewRequest.from(url, "https://allowed.example")
        val changed = MobWebViewRequest.from(
            "https://blocked.example/next",
            "https://allowed.example",
        )

        assertNotEquals(allowed, changed)
        assertEquals(MobWebViewAction.BLOCK, changed.initialAction())
    }

    @Test
    fun tighteningRejectsAnActiveRedirectAndLooseningLoadsFresh() {
        val broad = MobWebViewRequest.from(url, "https://allowed.example")
        val narrow = MobWebViewRequest.from(url, "https://allowed.example/start")
        val redirected = "https://allowed.example/redirected"
        val loosened = MobWebViewRequest.from(url, null)

        assertTrue(broad.allows(redirected))
        assertFalse(narrow.allows(redirected))
        assertNotEquals(broad, narrow)
        assertEquals(MobWebViewAction.LOAD, narrow.initialAction())
        assertNotEquals(narrow, loosened)
        assertEquals(MobWebViewAction.LOAD, loosened.initialAction())
    }

    @Test
    fun onlyTheMainFrameOnAnAllowedOriginMessagesTheScreen() {
        val request = MobWebViewRequest.from(url, "https://allowed.example")

        assertTrue(request.acceptsMessage(true, "https://allowed.example"))
        assertFalse(request.acceptsMessage(false, "https://allowed.example"))
        assertFalse(request.acceptsMessage(false, "https://ads.example"))
        assertFalse(request.acceptsMessage(true, "https://unlisted.example"))
    }

    @Test
    fun withAllowAnOpaqueOriginNeverMessages() {
        // file:, content: and CSP-sandboxed pages report "null"; even a file:
        // URL allow lists can't vouch for it (the URL is read after the send).
        val request = MobWebViewRequest.from(
            "file:///android_asset/index.html",
            "file:///android_asset/,https://a.com/",
        )

        assertFalse(request.acceptsMessage(true, "null"))
        assertFalse(request.acceptsMessage(false, "null"))
        assertTrue(request.acceptsMessage(true, "https://a.com"))
    }

    @Test
    fun withoutAllowAnyMainFrameOriginMessagesButNoIframe() {
        val request = MobWebViewRequest.from(url, null)

        assertTrue(request.acceptsMessage(true, "https://anything.example"))
        assertTrue(request.acceptsMessage(true, "null"))
        assertFalse(request.acceptsMessage(false, "https://anything.example"))
    }

    @Test
    fun originMatchesWhatTheNavigationPrefixesAdmit() {
        val path = MobWebViewRequest.from(url, "https://a.com/app,http://10.0.2.2:8001/")

        assertTrue(path.allowsOrigin("https://a.com"))
        assertFalse(path.allowsOrigin("https://a.co"))
        assertFalse(path.allowsOrigin("https://a.com:8443"))
        assertFalse(path.allowsOrigin("http://a.com"))
        assertTrue(path.allowsOrigin("http://10.0.2.2:8001"))
        assertFalse(path.allowsOrigin("http://10.0.2.2:8002"))
        assertFalse(path.allowsOrigin("http://10.0.2.2"))

        val trailingSlash = MobWebViewRequest.from(url, "https://a.com/")
        assertTrue(trailingSlash.allowsOrigin("https://a.com"))
        assertFalse(trailingSlash.allowsOrigin("https://a.com.evil.net"))
        assertFalse(trailingSlash.allowsOrigin("https://a.com:8443"))

        // A bare host prefix admits every URL that starts with it, as
        // navigation does: a.com.evil.net and any port of a.com.
        val bare = MobWebViewRequest.from(url, "https://a.com")
        assertTrue(bare.allows("https://a.com.evil.net/x"))
        assertTrue(bare.allowsOrigin("https://a.com.evil.net"))
        assertTrue(bare.allowsOrigin("https://a.com:8443"))
        assertFalse(bare.allowsOrigin("https://b.com"))
    }

    @Test
    fun blockEverythingPolicyAcceptsNoMessage() {
        val request = MobWebViewRequest.from(url, "\u0000")

        assertFalse(request.acceptsMessage(true, "https://allowed.example"))
        assertFalse(request.acceptsMessage(true, "null"))
    }

    @Test
    fun ordinaryRerenderRetainsIdentityAndAppliesOnlyOnce() {
        val first = MobWebViewRequest.from(url, "https://allowed.example")
        val rerender = MobWebViewRequest.from(url, "https://allowed.example")
        val lifecycle = MobWebViewLifecycle(first)
        val effects = mutableListOf<MobWebViewAction>()

        assertEquals(first, rerender)
        lifecycle.apply(effects::add)
        lifecycle.apply(effects::add)
        assertEquals(listOf(MobWebViewAction.LOAD), effects)
    }

    @Test
    fun repeatedBlockedRendersNotifyOnceAndReleaseRunsOnce() {
        val lifecycle = MobWebViewLifecycle(MobWebViewRequest.from(url, "\u0000"))
        val effects = mutableListOf<MobWebViewAction>()
        var releases = 0

        lifecycle.apply(effects::add)
        lifecycle.apply(effects::add)
        lifecycle.release { releases += 1 }
        lifecycle.release { releases += 1 }
        lifecycle.apply(effects::add)

        assertEquals(listOf(MobWebViewAction.BLOCK), effects)
        assertEquals(1, releases)
    }
}
