package app.obsiread.web

import java.io.IOException

/** What went wrong while a page was read, in words a person can act on. Raw browser errors never show. */
object WebWords {
    /** The page could not be reached because there is no connection, or the address leads nowhere. */
    class NoConnection(message: String) : IOException(message)

    const val TOO_LONG = "The page took too long to load. Try again."
    const val OFFLINE = "No internet, or the address is wrong. Check your connection, then try again."

    /** A browser error such as "net::ERR_NAME_NOT_RESOLVED" as an error with plain words. */
    fun net(description: String?): IOException {
        val d = description.orEmpty().uppercase()
        return when {
            listOf("INTERNET_DISCONNECTED", "NAME_NOT_RESOLVED", "ADDRESS_UNREACHABLE", "NETWORK_CHANGED", "NAME_RESOLUTION_FAILED", "PROXY_CONNECTION_FAILED", "NETWORK_ACCESS_DENIED").any { it in d } -> NoConnection(OFFLINE)
            "TIMED_OUT" in d -> IOException(TOO_LONG)
            "SSL" in d || "CERT" in d -> IOException("The secure connection failed. Check the address, or try again later.")
            "TOO_MANY_REDIRECTS" in d -> IOException("The page kept sending the app somewhere else, so it could not be read.")
            "BLOCKED" in d -> IOException("The page was blocked, so it could not be read.")
            "INVALID_URL" in d || "UNKNOWN_URL_SCHEME" in d || "FILE_NOT_FOUND" in d -> IOException("That address does not work. Check it, letter for letter.")
            "CONNECTION" in d || "EMPTY_RESPONSE" in d -> IOException("Could not connect to the site. Try again later.")
            else -> IOException("The page did not load. Try again.")
        }
    }

    /** True when there is no point opening the page in the browser: the phone is offline or the address leads nowhere. */
    fun offline(e: Throwable?): Boolean {
        var c = e
        while (c != null) {
            if (c is NoConnection || c is java.net.UnknownHostException || c is java.net.ConnectException) return true
            c = c.cause
        }
        return false
    }
}
