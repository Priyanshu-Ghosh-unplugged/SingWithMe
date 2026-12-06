package com.example.singwithme.net

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

actual object PlatformHttpClient {

    actual fun get(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): HttpResponse? {
        return request("GET", url, null, headers, timeoutMs)
    }

    actual fun post(
        url: String,
        body: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): HttpResponse? {
        return request("POST", url, body, headers, timeoutMs)
    }

    private fun request(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>,
        timeoutMs: Int
    ): HttpResponse? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                useCaches = false
                for ((k, v) in headers) {
                    setRequestProperty(k, v)
                }
                if (body != null) {
                    doOutput = true
                    outputStream.use { os ->
                        os.write(body.toByteArray(Charsets.UTF_8))
                    }
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            HttpResponse(code, text)
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    actual fun downloadBytes(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int,
        maxBytes: Int,
        onProgress: ((downloaded: Long, total: Long) -> Unit)?
    ): ByteArray? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                useCaches = false
                for ((k, v) in headers) {
                    setRequestProperty(k, v)
                }
            }
            val code = conn.responseCode
            if (code !in 200..299) return null
            val totalLen = conn.contentLengthLong
            val out = ByteArrayOutputStream(if (totalLen > 0 && totalLen < maxBytes) totalLen.toInt() else 65536)
            val buf = ByteArray(16384)
            var downloaded = 0L
            conn.inputStream.use { input ->
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    if (downloaded + read > maxBytes) {
                        val remain = (maxBytes - downloaded).toInt()
                        if (remain > 0) out.write(buf, 0, remain)
                        break
                    }
                    out.write(buf, 0, read)
                    downloaded += read
                    onProgress?.invoke(downloaded, totalLen)
                }
            }
            out.toByteArray()
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    actual fun urlEncode(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
    }
}
