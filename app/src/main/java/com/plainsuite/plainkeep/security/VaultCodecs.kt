package com.plainsuite.plainkeep.security

import com.plainsuite.plainkeep.domain.EntryCategory
import com.plainsuite.plainkeep.domain.VaultEntry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import javax.crypto.AEADBadTagException

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

object VaultEntryCodec {
    private const val ENTRY_FORMAT_VERSION: Byte = 1

    fun encodeEntry(entry: VaultEntry): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeByte(ENTRY_FORMAT_VERSION.toInt())
            writeUtf(out, entry.id)
            writeUtf(out, entry.category.name)
            writeUtf(out, entry.title)
            writeUtf(out, entry.username)
            writeUtf(out, entry.secret)
            writeUtf(out, entry.url)
            writeUtf(out, entry.recoveryCodes)
            writeUtf(out, entry.notes)
            out.writeLong(entry.createdAt)
            out.writeLong(entry.updatedAt)
        }
        return baos.toByteArray()
    }

    fun decodeEntry(bytes: ByteArray): VaultEntry {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val version = input.readByte()
            if (version != ENTRY_FORMAT_VERSION) {
                throw BackupException("Unsupported entry format version: $version")
            }
            val id = readUtf(input)
            val categoryName = readUtf(input)
            val category = runCatching { EntryCategory.valueOf(categoryName) }
                .getOrElse { EntryCategory.NOTES }
            return VaultEntry(
                id = id,
                category = category,
                title = readUtf(input),
                username = readUtf(input),
                secret = readUtf(input),
                url = readUtf(input),
                recoveryCodes = readUtf(input),
                notes = readUtf(input),
                createdAt = input.readLong(),
                updatedAt = input.readLong()
            )
        }
    }

    internal fun writeUtf(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    internal fun readUtf(input: DataInputStream): String {
        val length = input.readInt()
        if (length < 0 || length > 10_000_000) {
            throw BackupException("Invalid field length in encrypted payload")
        }
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, StandardCharsets.UTF_8)
    }
}

object VaultBackupCodec {
    private val MAGIC = byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 'B'.code.toByte(), '1'.code.toByte())
    private const val BACKUP_FORMAT_VERSION: Short = 1

    fun encodeBackup(
        entries: List<VaultEntry>,
        passphrase: CharArray,
        iterations: Int = VaultCrypto.DEFAULT_PBKDF2_ITERATIONS
    ): ByteArray {
        if (passphrase.isEmpty()) {
            throw BackupException("Passphrase cannot be empty")
        }
        val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val key = VaultCrypto.deriveKey(passphrase, salt, iterations)
        val payloadBaos = ByteArrayOutputStream()
        try {
            DataOutputStream(payloadBaos).use { out ->
                out.writeShort(BACKUP_FORMAT_VERSION.toInt())
                out.writeLong(System.currentTimeMillis())
                out.writeInt(entries.size)
                entries.forEach { entry ->
                    val encoded = VaultEntryCodec.encodeEntry(entry)
                    out.writeInt(encoded.size)
                    out.write(encoded)
                }
            }
            val plaintext = payloadBaos.toByteArray()
            val headerPrefix = buildHeaderPrefix(iterations, salt)
            // Encrypt first so we get IV, then authenticate full header or use headerPrefix as AAD
            val blob = VaultCrypto.encryptAesGcm(key, plaintext, aad = headerPrefix)
            VaultCrypto.wipe(plaintext)

            val outBaos = ByteArrayOutputStream()
            DataOutputStream(outBaos).use { out ->
                out.write(headerPrefix)
                out.write(blob.iv)
                out.writeInt(blob.ciphertext.size)
                out.write(blob.ciphertext)
            }
            return outBaos.toByteArray()
        } finally {
            VaultCrypto.wipe(key)
        }
    }

    fun decodeBackup(
        backupBytes: ByteArray,
        passphrase: CharArray
    ): List<VaultEntry> {
        if (passphrase.isEmpty()) {
            throw BackupException("Passphrase cannot be empty")
        }
        if (backupBytes.size < 4 + 2 + 4 + VaultCrypto.SALT_BYTES + VaultCrypto.IV_BYTES + 4) {
            throw BackupException("Backup file is invalid or truncated")
        }

        return DataInputStream(ByteArrayInputStream(backupBytes)).use { input ->
            val magic = ByteArray(4)
            input.readFully(magic)
            if (!magic.contentEquals(MAGIC)) {
                throw BackupException("Not a valid Plain Keep backup file")
            }
            val version = input.readShort()
            if (version != BACKUP_FORMAT_VERSION) {
                throw BackupException("Unsupported backup version: $version")
            }
            val iterations = input.readInt()
            if (iterations < 10_000 || iterations > 5_000_000) {
                throw BackupException("Invalid key derivation parameters")
            }
            val salt = ByteArray(VaultCrypto.SALT_BYTES)
            input.readFully(salt)
            val iv = ByteArray(VaultCrypto.IV_BYTES)
            input.readFully(iv)
            val cipherLen = input.readInt()
            if (cipherLen <= 16 || cipherLen > backupBytes.size) {
                throw BackupException("Corrupted backup payload length")
            }
            val ciphertext = ByteArray(cipherLen)
            input.readFully(ciphertext)

            val headerPrefix = buildHeaderPrefix(iterations, salt)
            val key = VaultCrypto.deriveKey(passphrase, salt, iterations)
            var plaintext: ByteArray? = null
            try {
                plaintext = try {
                    VaultCrypto.decryptAesGcm(key, iv, ciphertext, aad = headerPrefix)
                } catch (e: AEADBadTagException) {
                    throw BackupException("Incorrect passphrase or corrupted backup file", e)
                }
                return decodePayload(plaintext)
            } finally {
                VaultCrypto.wipe(key)
                VaultCrypto.wipe(plaintext)
            }
        }
    }

    private fun buildHeaderPrefix(iterations: Int, salt: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.write(MAGIC)
            out.writeShort(BACKUP_FORMAT_VERSION.toInt())
            out.writeInt(iterations)
            out.write(salt)
        }
        return baos.toByteArray()
    }

    private fun decodePayload(plaintext: ByteArray): List<VaultEntry> {
        DataInputStream(ByteArrayInputStream(plaintext)).use { input ->
            val payloadVersion = input.readShort()
            if (payloadVersion != BACKUP_FORMAT_VERSION) {
                throw BackupException("Unsupported backup payload version: $payloadVersion")
            }
            input.readLong() // exportedAt
            val count = input.readInt()
            if (count < 0 || count > 100_000) {
                throw BackupException("Invalid entry count in backup")
            }
            val entries = ArrayList<VaultEntry>(count)
            repeat(count) {
                val len = input.readInt()
                if (len <= 0 || len > 10_000_000) {
                    throw BackupException("Invalid entry length in backup")
                }
                val entryBytes = ByteArray(len)
                input.readFully(entryBytes)
                entries += VaultEntryCodec.decodeEntry(entryBytes)
            }
            return entries
        }
    }
}
