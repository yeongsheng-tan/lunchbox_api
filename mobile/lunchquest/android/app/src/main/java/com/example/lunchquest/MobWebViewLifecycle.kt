package com.example.lunchquest

internal enum class MobWebViewAction { IDLE, LOAD, BLOCK }

internal data class MobWebViewRequest(
    val requestedUrl: String,
    val allowedPrefixes: List<String>?,
) {
    val isIdle: Boolean get() = requestedUrl.isEmpty()

    fun allows(url: String): Boolean =
        allowedPrefixes?.any { url.startsWith(it) } ?: true

    // Whether a page on `origin` (scheme://host[:port], as the web view
    // reports it) could have been reached through `allows`: some URL on that
    // origin starts with an allowed prefix. A prefix ending inside the origin
    // ("https://a.com") covers it as it covers every URL there; a longer one
    // ("https://a.com/app") puts at least one of its pages there.
    fun allowsOrigin(origin: String): Boolean {
        val prefixes = allowedPrefixes ?: return true
        val root = "$origin/"
        return prefixes.any { root.startsWith(it) || it.startsWith(root) }
    }

    // Only the main frame's page may message the screen (MOB-634). Android
    // doesn't ask the client about a main-frame POST navigation, so that page
    // may be on an unlisted origin; its message is dropped too. With `allow`
    // set, an opaque origin ("null": file:, content:, a CSP-sandboxed page) is
    // never accepted. It can't be judged by the WebView's URL: the listener
    // runs later than the send, when a newer page may have committed.
    fun acceptsMessage(isMainFrame: Boolean, sourceOrigin: String): Boolean =
        isMainFrame && allowsOrigin(sourceOrigin)

    fun initialAction(): MobWebViewAction = when {
        isIdle -> MobWebViewAction.IDLE
        allows(requestedUrl) -> MobWebViewAction.LOAD
        else -> MobWebViewAction.BLOCK
    }

    companion object {
        fun from(url: String?, allow: String?): MobWebViewRequest = MobWebViewRequest(
            requestedUrl = url ?: "",
            allowedPrefixes = allow?.takeUnless { it.isEmpty() }?.split(","),
        )
    }
}

internal class MobWebViewLifecycle(val request: MobWebViewRequest) {
    private var applied = false
    private var released = false

    fun apply(effect: (MobWebViewAction) -> Unit) {
        if (applied || released) return
        applied = true
        effect(request.initialAction())
    }

    fun release(cleanup: () -> Unit) {
        if (released) return
        released = true
        cleanup()
    }
}
