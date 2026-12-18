package com.plainsuite.plainkeep.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordGeneratorTest {

    @Test
    fun generatedPasswordRespectsLengthAndCharacterConstraints() {
        val options = PasswordOptions(
            length = 24,
            includeUppercase = true,
            includeLowercase = true,
            includeNumbers = true,
            includeSymbols = true
        )
        val generated = PasswordGenerator.generatePassword(options)
        assertEquals(24, generated.length)
        assertTrue(generated.any { it in 'A'..'Z' })
        assertTrue(generated.any { it in 'a'..'z' })
        assertTrue(generated.any { it in '0'..'9' })
        assertTrue(generated.any { !it.isLetterOrDigit() })
    }

    @Test
    fun generatedPasswordExcludesDisabledCharacterSets() {
        val options = PasswordOptions(
            length = 16,
            includeUppercase = false,
            includeLowercase = true,
            includeNumbers = true,
            includeSymbols = false
        )
        repeat(20) {
            val generated = PasswordGenerator.generatePassword(options)
            assertEquals(16, generated.length)
            assertTrue(generated.all { it in 'a'..'z' || it in '0'..'9' })
            assertTrue(generated.any { it in 'a'..'z' })
            assertTrue(generated.any { it in '0'..'9' })
        }
    }

    @Test
    fun generatedPasswordClampsLengthToSupportedBounds() {
        val minPw = PasswordGenerator.generatePassword(PasswordOptions(length = 2))
        val maxPw = PasswordGenerator.generatePassword(PasswordOptions(length = 128))
        assertEquals(8, minPw.length)
        assertEquals(64, maxPw.length)
    }

    @Test
    fun generatedPassphraseUsesWordlistCountAndSeparator() {
        assertTrue(PassphraseWordlist.WORDS.size >= 256)
        val wordSet = PassphraseWordlist.WORDS.toSet()

        val hyphenPhrase = PasswordGenerator.generatePassphrase(
            PassphraseOptions(wordCount = 5, separator = PassphraseSeparator.HYPHEN)
        )
        val hyphenParts = hyphenPhrase.split("-")
        assertEquals(5, hyphenParts.size)
        assertTrue(hyphenParts.all { it in wordSet })

        val spacePhrase = PasswordGenerator.generatePassphrase(
            PassphraseOptions(wordCount = 8, separator = PassphraseSeparator.SPACE)
        )
        val spaceParts = spacePhrase.split(" ")
        assertEquals(8, spaceParts.size)
        assertTrue(spaceParts.all { it in wordSet })
    }

    @Test
    fun strengthAssessmentReflectsWeakVsStrongInputs() {
        val weak = PasswordGenerator.assessPassword("abc123")
        val strong = PasswordGenerator.assessPassword("vK9#mR7\$pX2!wB8^tY4")
        assertEquals(StrengthLevel.WEAK, weak.level)
        assertEquals(StrengthLevel.STRONG, strong.level)
        assertTrue(strong.entropyBits > weak.entropyBits)

        val strongPhrase = PasswordGenerator.assessPassphrase(PassphraseOptions(wordCount = 6))
        assertEquals(StrengthLevel.STRONG, strongPhrase.level)
    }
}
