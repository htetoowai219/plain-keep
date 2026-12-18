package com.plainsuite.plainkeep.data

import com.plainsuite.plainkeep.data.local.VaultDao
import com.plainsuite.plainkeep.data.local.VaultEntryEntity
import com.plainsuite.plainkeep.data.local.VaultMetadata
import com.plainsuite.plainkeep.data.local.VaultMetadataStore
import com.plainsuite.plainkeep.domain.VaultEntry
import com.plainsuite.plainkeep.security.BiometricKeystoreManager
import com.plainsuite.plainkeep.security.VaultBackupCodec
import com.plainsuite.plainkeep.security.VaultCrypto
import com.plainsuite.plainkeep.security.VaultEntryCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher

class VaultRepository(
    private val vaultDao: VaultDao,
    private val metadataStore: VaultMetadataStore
) {
    private val mutex = Mutex()
    private var activeDek: ByteArray? = null

    private val _hasVault = MutableStateFlow(metadataStore.exists())
    val hasVault: StateFlow<Boolean> = _hasVault.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _hasBiometricWrap = MutableStateFlow(metadataStore.read()?.hasBiometricWrap == true)
    val hasBiometricWrap: StateFlow<Boolean> = _hasBiometricWrap.asStateFlow()

    private val _entries = MutableStateFlow<List<VaultEntry>>(emptyList())
    val entries: StateFlow<List<VaultEntry>> = _entries.asStateFlow()

    suspend fun createVault(passphrase: CharArray) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dek = VaultCrypto.randomBytes(VaultCrypto.KEY_BYTES)
            val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
            val iterations = VaultCrypto.DEFAULT_PBKDF2_ITERATIONS
            val kek = VaultCrypto.deriveKey(passphrase, salt, iterations)
            try {
                val wrapped = VaultCrypto.encryptAesGcm(kek, dek, aad = DEK_AAD)
                val metadata = VaultMetadata(
                    salt = salt,
                    iterations = iterations,
                    wrappedDekIv = wrapped.iv,
                    wrappedDekCiphertext = wrapped.ciphertext
                )
                metadataStore.write(metadata)
                replaceActiveDekLocked(dek)
                _hasVault.value = true
                _hasBiometricWrap.value = false
                _entries.value = emptyList()
                _isUnlocked.value = true
            } finally {
                VaultCrypto.wipe(kek)
                VaultCrypto.wipe(passphrase)
            }
        }
    }

    suspend fun unlockWithPassphrase(passphrase: CharArray): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val metadata = metadataStore.read() ?: run {
                VaultCrypto.wipe(passphrase)
                return@withContext false
            }
            val kek = VaultCrypto.deriveKey(passphrase, metadata.salt, metadata.iterations)
            return@withContext try {
                val dek = VaultCrypto.decryptAesGcm(
                    keyBytes = kek,
                    iv = metadata.wrappedDekIv,
                    ciphertext = metadata.wrappedDekCiphertext,
                    aad = DEK_AAD
                )
                replaceActiveDekLocked(dek)
                _entries.value = loadAndDecryptAllLocked(dek)
                _isUnlocked.value = true
                true
            } catch (_: AEADBadTagException) {
                false
            } finally {
                VaultCrypto.wipe(kek)
                VaultCrypto.wipe(passphrase)
            }
        }
    }

    fun getBiometricDecryptCipherOrNull(): Cipher? {
        val metadata = metadataStore.read() ?: return null
        val iv = metadata.bioWrappedDekIv ?: return null
        return runCatching { BiometricKeystoreManager.createDecryptCipher(iv) }.getOrNull()
    }

    suspend fun unlockWithBiometricCipher(cipher: Cipher): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val metadata = metadataStore.read() ?: return@withContext false
            val bioCiphertext = metadata.bioWrappedDekCiphertext ?: return@withContext false
            return@withContext try {
                val dek = cipher.doFinal(bioCiphertext)
                if (dek.size != VaultCrypto.KEY_BYTES) {
                    VaultCrypto.wipe(dek)
                    false
                } else {
                    replaceActiveDekLocked(dek)
                    _entries.value = loadAndDecryptAllLocked(dek)
                    _isUnlocked.value = true
                    true
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    suspend fun enrollBiometrics(encryptCipher: Cipher): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dek = activeDek ?: return@withContext false
            val metadata = metadataStore.read() ?: return@withContext false
            return@withContext try {
                val encryptedDek = encryptCipher.doFinal(dek)
                val iv = encryptCipher.iv
                val updated = metadata.copy(
                    bioWrappedDekIv = iv,
                    bioWrappedDekCiphertext = encryptedDek
                )
                metadataStore.write(updated)
                _hasBiometricWrap.value = true
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    suspend fun clearBiometrics() = withContext(Dispatchers.IO) {
        mutex.withLock {
            BiometricKeystoreManager.deleteKey()
            val metadata = metadataStore.read() ?: return@withLock
            if (metadata.hasBiometricWrap) {
                metadataStore.write(
                    metadata.copy(
                        bioWrappedDekIv = null,
                        bioWrappedDekCiphertext = null
                    )
                )
            }
            _hasBiometricWrap.value = false
        }
    }

    suspend fun lock() = withContext(Dispatchers.Default) {
        mutex.withLock {
            VaultCrypto.wipe(activeDek)
            activeDek = null
            _entries.value = emptyList()
            _isUnlocked.value = false
        }
    }

    suspend fun upsertEntry(entry: VaultEntry) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dek = activeDek ?: error("Vault is locked")
            val entity = encryptEntryLocked(dek, entry)
            vaultDao.upsert(entity)
            _entries.value = loadAndDecryptAllLocked(dek)
        }
    }

    suspend fun deleteEntry(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dek = activeDek ?: error("Vault is locked")
            vaultDao.deleteById(id)
            _entries.value = loadAndDecryptAllLocked(dek)
        }
    }

    suspend fun exportBackup(passphrase: CharArray): ByteArray = withContext(Dispatchers.IO) {
        mutex.withLock {
            val currentEntries = _entries.value
            try {
                VaultBackupCodec.encodeBackup(currentEntries, passphrase)
            } finally {
                VaultCrypto.wipe(passphrase)
            }
        }
    }

    suspend fun importBackup(
        backupBytes: ByteArray,
        passphrase: CharArray,
        replaceExisting: Boolean
    ): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dek = activeDek ?: error("Vault is locked")
            try {
                val imported = VaultBackupCodec.decodeBackup(backupBytes, passphrase)
                if (replaceExisting) {
                    vaultDao.deleteAll()
                }
                val entities = imported.map { encryptEntryLocked(dek, it) }
                if (entities.isNotEmpty()) {
                    vaultDao.upsertAll(entities)
                }
                _entries.value = loadAndDecryptAllLocked(dek)
                imported.size
            } finally {
                VaultCrypto.wipe(passphrase)
            }
        }
    }

    private fun replaceActiveDekLocked(newDek: ByteArray) {
        VaultCrypto.wipe(activeDek)
        activeDek = newDek
    }

    private fun encryptEntryLocked(dek: ByteArray, entry: VaultEntry): VaultEntryEntity {
        val plaintext = VaultEntryCodec.encodeEntry(entry)
        return try {
            val aad = entry.id.toByteArray(StandardCharsets.UTF_8)
            val blob = VaultCrypto.encryptAesGcm(dek, plaintext, aad = aad)
            VaultEntryEntity(
                id = entry.id,
                updatedAt = entry.updatedAt,
                iv = blob.iv,
                ciphertext = blob.ciphertext
            )
        } finally {
            VaultCrypto.wipe(plaintext)
        }
    }

    private suspend fun loadAndDecryptAllLocked(dek: ByteArray): List<VaultEntry> {
        val entities = vaultDao.getAll()
        return entities.mapNotNull { entity ->
            var plaintext: ByteArray? = null
            try {
                val aad = entity.id.toByteArray(StandardCharsets.UTF_8)
                plaintext = VaultCrypto.decryptAesGcm(
                    keyBytes = dek,
                    iv = entity.iv,
                    ciphertext = entity.ciphertext,
                    aad = aad
                )
                VaultEntryCodec.decodeEntry(plaintext)
            } catch (_: Exception) {
                null
            } finally {
                VaultCrypto.wipe(plaintext)
            }
        }
    }

    companion object {
        private val DEK_AAD = "plainkeep-dek-v1".toByteArray(StandardCharsets.UTF_8)
    }
}
