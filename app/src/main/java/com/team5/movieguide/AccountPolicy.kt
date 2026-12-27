package com.team5.movieguide

import java.security.MessageDigest

internal enum class Strength { WEAK, MEDIUM, STRONG }

internal fun passwordStrength(password: String): Strength {
    val length = password.codePointCount(0, password.length)
    if (length !in 12..128 || password.toSet().size < 6 ||
        password.none(Char::isLowerCase) || password.none(Char::isUpperCase) ||
        password.none(Char::isDigit) || password.none { !it.isLetterOrDigit() && !it.isWhitespace() }
    ) return Strength.WEAK
    return if (length >= 16 && password.toSet().size >= 10) Strength.STRONG else Strength.MEDIUM
}

// Empty suffix keeps the original guest database, preferences and offline files intact.
internal fun accountSuffix(project: String, uid: String?): String {
    if (uid == null) return ""
    val bytes = MessageDigest.getInstance("SHA-256").digest("$project:$uid".toByteArray())
    return bytes.joinToString(separator = "", prefix = "_") { "%02x".format(it) }
}
