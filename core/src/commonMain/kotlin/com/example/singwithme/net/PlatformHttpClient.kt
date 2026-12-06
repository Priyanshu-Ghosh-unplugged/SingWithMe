package com.example.singwithme.net

/**
 * Lightweight HTTP response container returned by [PlatformHttpClient].
 */
data class HttpResponse(
    val statusCode: Int,
    val body: String
)

/**
 * Multiplatform HTTP client abstraction used by track search, audio stream retrieval, and LRCLIB lyrics lookup.
 */
expect object PlatformHttpClient {
    /** Performs a synchronous HTTP GET request and returns the response body, or `null` on failure. */
    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 12000
    ): HttpResponse?

    /** Performs a synchronous HTTP POST request with a string body, or `null` on failure. */
    fun post(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 12000
    ): HttpResponse?

    /** Downloads raw binary content up to [maxBytes], optionally reporting download progress. */
    fun downloadBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 30000,
        maxBytes: Int = 45 * 1024 * 1024,
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null
    ): ByteArray?

    /** Percent-encodes a query parameter value for safe URL construction. */
    fun urlEncode(value: String): String
}
