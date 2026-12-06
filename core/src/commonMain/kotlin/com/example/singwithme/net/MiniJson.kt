package com.example.singwithme.net

/**
 * Lightweight, zero-dependency JSON parser & serializer for KMP commonMain.
 * Safely parses YouTube InnerTube, Spotify oEmbed, and LRCLIB responses.
 */
object MiniJson {

    fun parse(json: String): Any? {
        if (json.isBlank()) return null
        return try {
            Parser(json).parseValue()
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun asMap(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    fun asList(value: Any?): List<Any?>? = value as? List<Any?>

    fun asString(value: Any?): String? = when (value) {
        is String -> value
        is Number -> value.toString()
        is Boolean -> value.toString()
        else -> null
    }

    fun asDouble(value: Any?): Double? = when (value) {
        is Number -> value.toDouble()
        is String -> value.trim().toDoubleOrNull()
        else -> null
    }

    fun asLong(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        is String -> value.trim().toLongOrNull()
        else -> null
    }

    fun asBoolean(value: Any?): Boolean? = when (value) {
        is Boolean -> value
        is String -> value.trim().toBooleanStrictOrNull()
        else -> null
    }

    fun quote(value: String): String {
        val sb = StringBuilder(value.length + 8)
        sb.append('"')
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (c.code < 0x20) {
                        val hex = c.code.toString(16).padStart(4, '0')
                        sb.append("\\u").append(hex)
                    } else {
                        sb.append(c)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class Parser(private val s: String) {
        private var pos = 0
        private val len = s.length

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= len) return null
            return when (val c = s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // skip '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < len && s[pos] == '}') {
                pos++
                return map
            }
            while (pos < len) {
                skipWhitespace()
                if (pos >= len || s[pos] != '"') break
                val key = parseString()
                skipWhitespace()
                if (pos < len && s[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < len && s[pos] == ',') {
                    pos++
                } else if (pos < len && s[pos] == '}') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // skip '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < len && s[pos] == ']') {
                pos++
                return list
            }
            while (pos < len) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < len && s[pos] == ',') {
                    pos++
                } else if (pos < len && s[pos] == ']') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            pos++ // skip '"'
            val sb = StringBuilder()
            while (pos < len) {
                val c = s[pos++]
                if (c == '"') {
                    return sb.toString()
                }
                if (c == '\\') {
                    if (pos >= len) break
                    when (val esc = s[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= len) {
                                val code = s.substring(pos, pos + 4).toIntOrNull(16)
                                if (code != null) {
                                    sb.append(code.toChar())
                                    pos += 4
                                }
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < len && s[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < len && s[pos] == '.') {
                isFloat = true
                pos++
                while (pos < len && s[pos] in '0'..'9') pos++
            }
            if (pos < len && (s[pos] == 'e' || s[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < len && (s[pos] == '+' || s[pos] == '-')) pos++
                while (pos < len && s[pos] in '0'..'9') pos++
            }
            val token = s.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: 0.0
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
            }
        }

        private fun parseBoolean(): Boolean {
            return if (s.startsWith("true", pos)) {
                pos += 4
                true
            } else {
                pos += 5
                false
            }
        }

        private fun parseNull(): Any? {
            pos += 4
            return null
        }

        private fun skipWhitespace() {
            while (pos < len && s[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
