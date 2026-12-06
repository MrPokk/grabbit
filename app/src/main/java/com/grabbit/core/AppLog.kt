package com.grabbit.core

import android.util.Log
import com.grabbit.BuildConfig

/** The only place that reads [BuildConfig.DEBUG] or calls [Log] directly. */
object AppLog {
    private const val REDACTED = "<redacted>"

    /** Flags whose following argv value (or `=value`) must never reach logs. */
    private val SECRET_FLAGS = setOf("--proxy", "--cookies", "--cookies-from-browser", "--proxy-server")

    // user:pass@ in URLs; scheme://host?... query; sensitive key=value; auth/cookie headers.
    private val USERINFO_IN_URL = Regex("""(?i)(https?://)([^/\s@]+)@""")
    private val URL_QUERY = Regex("""(?i)(https?://[^\s?]+)\?\S+""")
    private val SECRET_PARAM =
        Regex("""(?i)\b(password|passwd|pwd|token|access_token|secret|sig|signature|lsig|pot|key|auth)\s*=\s*[^\s&]+""")
    private val SECRET_HEADER = Regex("""(?i)\b(authorization|proxy-authorization|cookie|set-cookie)\s*[:=]\s*\S+""")

    inline fun d(
        tag: String,
        message: () -> String,
    ) {
        if (BuildConfig.DEBUG) Log.d(tag, redact(message()))
    }

    fun e(
        tag: String,
        message: String,
        t: Throwable? = null,
    ) {
        Log.e(tag, redact(message), t)
    }

    /** Scrub proxy creds, tokens, signed-URL queries and auth/cookie data from a message before logging. */
    fun redact(message: String): String {
        var out = USERINFO_IN_URL.replace(message) { match -> match.groupValues[1] }
        out = URL_QUERY.replace(out) { match -> match.groupValues[1] + "?" + REDACTED }
        out = SECRET_PARAM.replace(out) { match -> match.groupValues[1] + "=" + REDACTED }
        out = SECRET_HEADER.replace(out) { match -> match.groupValues[1] + "=" + REDACTED }
        return out
    }

    /** Redact values of secret-bearing argv flags in a yt-dlp-style command list. */
    fun redactCommand(command: List<String>): List<String> {
        val out = ArrayList<String>(command.size)
        var hideNext = false
        for (token in command) {
            when {
                hideNext -> {
                    out.add(REDACTED)
                    hideNext = false
                }

                token in SECRET_FLAGS -> {
                    out.add(token)
                    hideNext = true
                }

                else -> out.add(redactToken(token))
            }
        }
        return out
    }

    private fun redactToken(token: String): String {
        val eq = token.indexOf('=')
        if (eq > 0 && token.substring(0, eq) in SECRET_FLAGS) return token.substring(0, eq + 1) + REDACTED
        return redact(token)
    }
}
