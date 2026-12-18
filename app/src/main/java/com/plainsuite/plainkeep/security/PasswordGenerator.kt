package com.plainsuite.plainkeep.security

import java.security.SecureRandom
import kotlin.math.log2

enum class GeneratorMode(val label: String) {
    PASSWORD("Password"),
    PASSPHRASE("Passphrase")
}

enum class PassphraseSeparator(val label: String, val token: String) {
    HYPHEN("-", "-"),
    UNDERSCORE("_", "_"),
    SPACE("Space", " ")
}

data class PasswordOptions(
    val length: Int = 16,
    val includeUppercase: Boolean = true,
    val includeLowercase: Boolean = true,
    val includeNumbers: Boolean = true,
    val includeSymbols: Boolean = true
)

data class PassphraseOptions(
    val wordCount: Int = 4,
    val separator: PassphraseSeparator = PassphraseSeparator.HYPHEN
)

enum class StrengthLevel(val label: String, val progress: Float) {
    WEAK("Weak", 0.33f),
    FAIR("Fair", 0.66f),
    STRONG("Strong", 1.0f)
}

data class StrengthAssessment(
    val level: StrengthLevel,
    val entropyBits: Int
)

object PasswordGenerator {
    private const val UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWERCASE = "abcdefghijklmnopqrstuvwxyz"
    private const val NUMBERS = "0123456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{};:,.?/"

    private val secureRandom = SecureRandom()

    fun generatePassword(options: PasswordOptions): String {
        val length = options.length.coerceIn(8, 64)
        val enabledSets = buildList {
            if (options.includeUppercase) add(UPPERCASE)
            if (options.includeLowercase) add(LOWERCASE)
            if (options.includeNumbers) add(NUMBERS)
            if (options.includeSymbols) add(SYMBOLS)
        }.ifEmpty { listOf(LOWERCASE) }

        val fullPool = enabledSets.joinToString("")
        val chars = CharArray(length)

        var idx = 0
        // Guarantee at least one character from each enabled set when length permits
        for (set in enabledSets) {
            if (idx < length) {
                chars[idx++] = set[secureRandom.nextInt(set.length)]
            }
        }
        while (idx < length) {
            chars[idx++] = fullPool[secureRandom.nextInt(fullPool.length)]
        }

        // Fisher-Yates shuffle with SecureRandom
        for (i in chars.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun generatePassphrase(options: PassphraseOptions): String {
        val count = options.wordCount.coerceIn(3, 8)
        val words = PassphraseWordlist.WORDS
        return (0 until count)
            .joinToString(options.separator.token) {
                words[secureRandom.nextInt(words.size)]
            }
    }

    fun assessPassword(password: String): StrengthAssessment {
        if (password.isEmpty()) return StrengthAssessment(StrengthLevel.WEAK, 0)
        var poolSize = 0
        if (password.any { it in 'A'..'Z' }) poolSize += UPPERCASE.length
        if (password.any { it in 'a'..'z' }) poolSize += LOWERCASE.length
        if (password.any { it in '0'..'9' }) poolSize += NUMBERS.length
        if (password.any { !it.isLetterOrDigit() }) poolSize += SYMBOLS.length
        if (poolSize == 0) poolSize = 26
        val bits = (password.length * log2(poolSize.toDouble())).toInt()
        val level = when {
            bits < 45 || password.length < 10 -> StrengthLevel.WEAK
            bits < 72 || password.length < 14 -> StrengthLevel.FAIR
            else -> StrengthLevel.STRONG
        }
        return StrengthAssessment(level = level, entropyBits = bits)
    }

    fun assessPassphrase(options: PassphraseOptions): StrengthAssessment {
        val count = options.wordCount.coerceIn(3, 8)
        val bits = (count * log2(PassphraseWordlist.WORDS.size.toDouble())).toInt()
        val level = when {
            count <= 3 -> StrengthLevel.FAIR
            else -> StrengthLevel.STRONG
        }
        return StrengthAssessment(level = level, entropyBits = bits)
    }
}
