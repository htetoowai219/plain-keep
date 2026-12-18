package com.plainsuite.plainkeep.security

import com.plainsuite.plainkeep.data.local.VaultMetadata
import com.plainsuite.plainkeep.data.local.VaultMetadataStore
import com.plainsuite.plainkeep.domain.EntryCategory
import com.plainsuite.plainkeep.domain.VaultEntry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import javax.crypto.AEADBadTagException

class VaultCryptoAndBackupTest {

    @Test
    fun metadataStoreWriteSyncAndReadRoundTripSucceeds() {
        val tempDir = Files.createTempDirectory("plainkeep_meta_test").toFile()
        try {
            val store = VaultMetadataStore(tempDir)
            assertFalse(store.exists())

            val metadata = VaultMetadata(
                salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES),
                iterations = VaultCrypto.DEFAULT_PBKDF2_ITERATIONS,
                wrappedDekIv = VaultCrypto.randomBytes(VaultCrypto.IV_BYTES),
                wrappedDekCiphertext = VaultCrypto.randomBytes(48),
                bioWrappedDekIv = VaultCrypto.randomBytes(VaultCrypto.IV_BYTES),
                bioWrappedDekCiphertext = VaultCrypto.randomBytes(48)
            )
            store.write(metadata)
            assertTrue(store.exists())
            assertEquals(metadata, store.read())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun aesGcmRoundTripWithPbkdf2KeySucceeds() {
        val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val passphrase = "correct-horse-battery-staple".toCharArray()
        val key = VaultCrypto.deriveKey(passphrase, salt, iterations = 10_000)
        val plaintext = "secret-vault-payload-123".toByteArray(StandardCharsets.UTF_8)
        val aad = "entry-id-1".toByteArray(StandardCharsets.UTF_8)

        val blob = VaultCrypto.encryptAesGcm(key, plaintext, aad = aad)
        val decrypted = VaultCrypto.decryptAesGcm(key, blob.iv, blob.ciphertext, aad = aad)

        assertEquals(VaultCrypto.IV_BYTES, blob.iv.size)
        assertArrayEquals(plaintext, decrypted)

        VaultCrypto.wipe(key)
        assertTrue(key.all { it == 0.toByte() })
        VaultCrypto.wipe(passphrase)
        assertTrue(passphrase.all { it == '\u0000' })
    }

    @Test
    fun aesGcmRejectsWrongKeyOrTamperedAad() {
        val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val key = VaultCrypto.deriveKey("master-passphrase".toCharArray(), salt, iterations = 10_000)
        val wrongKey = VaultCrypto.deriveKey("wrong-passphrase".toCharArray(), salt, iterations = 10_000)
        val plaintext = "sensitive-token".toByteArray(StandardCharsets.UTF_8)
        val aad = "entry-1".toByteArray(StandardCharsets.UTF_8)

        val blob = VaultCrypto.encryptAesGcm(key, plaintext, aad = aad)

        try {
            VaultCrypto.decryptAesGcm(wrongKey, blob.iv, blob.ciphertext, aad = aad)
            fail("Expected AEADBadTagException with wrong key")
        } catch (_: AEADBadTagException) {
            // expected
        }

        try {
            VaultCrypto.decryptAesGcm(key, blob.iv, blob.ciphertext, aad = "entry-2".toByteArray())
            fail("Expected AEADBadTagException with wrong AAD")
        } catch (_: AEADBadTagException) {
            // expected
        }
    }

    @Test
    fun backupCodecRoundTripPreservesAllEntryCategories() {
        val entries = listOf(
            VaultEntry(
                id = "id-1",
                category = EntryCategory.LOGINS,
                title = "GitHub",
                username = "octocat@github.com",
                secret = "vK9#mR7\$pX2!wB8^tY4",
                url = "https://github.com",
                recoveryCodes = "4k9m-82pq\n7r2x-19nz",
                notes = "2FA hardware key attached",
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_500_000L
            ),
            VaultEntry(
                id = "id-2",
                category = EntryCategory.KEYS,
                title = "AWS Access Key",
                username = "iam-deploy-token",
                secret = "AKIAIOSFODNN7EXAMPLE",
                notes = "Production read-only",
                createdAt = 1_700_001_000_000L,
                updatedAt = 1_700_002_000_000L
            ),
            VaultEntry(
                id = "id-3",
                category = EntryCategory.NOTES,
                title = "Safe Combination",
                notes = "Dial left 3x 14\nRight 2x 28\nLeft 07",
                createdAt = 1_700_003_000_000L,
                updatedAt = 1_700_004_000_000L
            )
        )

        val encoded = VaultBackupCodec.encodeBackup(
            entries = entries,
            passphrase = "backup-passphrase-2026".toCharArray(),
            iterations = 10_000
        )

        assertTrue(encoded.size > 40)
        assertEquals('P'.code.toByte(), encoded[0])
        assertEquals('K'.code.toByte(), encoded[1])
        assertEquals('B'.code.toByte(), encoded[2])
        assertEquals('1'.code.toByte(), encoded[3])

        val decoded = VaultBackupCodec.decodeBackup(
            backupBytes = encoded,
            passphrase = "backup-passphrase-2026".toCharArray()
        )
        assertEquals(entries, decoded)
    }

    @Test
    fun backupCodecRejectsWrongPassphraseAndCorruptedBytes() {
        val entries = listOf(
            VaultEntry(
                id = "id-1",
                category = EntryCategory.NOTES,
                title = "Note",
                notes = "Private"
            )
        )
        val encoded = VaultBackupCodec.encodeBackup(
            entries = entries,
            passphrase = "correct-pass".toCharArray(),
            iterations = 10_000
        )

        try {
            VaultBackupCodec.decodeBackup(encoded, "wrong-pass".toCharArray())
            fail("Expected BackupException on wrong passphrase")
        } catch (_: BackupException) {
            // expected
        }

        val tampered = encoded.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        try {
            VaultBackupCodec.decodeBackup(tampered, "correct-pass".toCharArray())
            fail("Expected BackupException on tampered ciphertext")
        } catch (_: BackupException) {
            // expected
        }

        val badHeader = encoded.copyOf()
        badHeader[0] = 'X'.code.toByte()
        try {
            VaultBackupCodec.decodeBackup(badHeader, "correct-pass".toCharArray())
            fail("Expected BackupException on invalid magic header")
        } catch (_: BackupException) {
            // expected
        }

        assertFalse(entries.isEmpty())
    }
}
