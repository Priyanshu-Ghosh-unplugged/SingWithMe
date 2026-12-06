package com.example.singwithme.net

actual object PlatformHttpClient {
    actual fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse? = null
    actual fun post(url: String, body: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse? = null
    actual fun downloadBytes(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int,
        maxBytes: Int,
        onProgress: ((downloaded: Long, total: Long) -> Unit)?
    ): ByteArray? = null

    actual fun urlEncode(value: String): String = encodePercent(value)
}

private fun encodePercent(value: String): String {
    val sb = StringBuilder()
    for (b in value.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        val ch = c.toChar()
        if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
            sb.append(ch)
        } else if (ch == ' ') {
            sb.append('+')
        } else {
            sb.append('%')
            sb.append(c.toString(16).uppercase().padStart(2, '0'))
        }
    }
    return sb.toString()
}
