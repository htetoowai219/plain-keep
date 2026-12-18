package com.plainsuite.plainkeep.domain

enum class EntryCategory(val label: String) {
    LOGINS("Logins"),
    KEYS("Keys"),
    NOTES("Notes")
}

data class VaultEntry(
    val id: String,
    val category: EntryCategory,
    val title: String,
    val username: String = "",
    val secret: String = "",
    val url: String = "",
    val recoveryCodes: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun primaryCopySecret(): String = when (category) {
        EntryCategory.LOGINS -> secret
        EntryCategory.KEYS -> secret
        EntryCategory.NOTES -> notes
    }

    fun subtitle(): String = when (category) {
        EntryCategory.LOGINS -> username.ifBlank { url.ifBlank { "Login" } }
        EntryCategory.KEYS -> username.ifBlank { "Secret key" }
        EntryCategory.NOTES -> notes.lineSequence().firstOrNull { it.isNotBlank() }?.take(48) ?: "Secure note"
    }
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AutoLockTimer(val label: String, val millis: Long) {
    IMMEDIATE("Immediate", 0L),
    ONE_MINUTE("1 minute", 60_000L),
    FIVE_MINUTES("5 minutes", 300_000L)
}

enum class ClipboardTimeout(val label: String, val seconds: Int) {
    THIRTY_SECONDS("30 seconds", 30),
    SIXTY_SECONDS("60 seconds", 60),
    OFF("Off", 0)
}
