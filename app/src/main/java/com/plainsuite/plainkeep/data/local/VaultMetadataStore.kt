package com.plainsuite.plainkeep.data.local

import android.content.Context
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class VaultMetadata(
    val salt: ByteArray,
    val iterations: Int,
    val wrappedDekIv: ByteArray,
    val wrappedDekCiphertext: ByteArray,
    val bioWrappedDekIv: ByteArray? = null,
    val bioWrappedDekCiphertext: ByteArray? = null
) {
    val hasBiometricWrap: Boolean
        get() = bioWrappedDekIv != null && bioWrappedDekCiphertext != null

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VaultMetadata) return false
        return salt.contentEquals(other.salt) &&
            iterations == other.iterations &&
            wrappedDekIv.contentEquals(other.wrappedDekIv) &&
            wrappedDekCiphertext.contentEquals(other.wrappedDekCiphertext) &&
            (bioWrappedDekIv contentEqualsSafe other.bioWrappedDekIv) &&
            (bioWrappedDekCiphertext contentEqualsSafe other.bioWrappedDekCiphertext)
    }

    override fun hashCode(): Int {
        var result = salt.contentHashCode()
        result = 31 * result + iterations
        result = 31 * result + wrappedDekIv.contentHashCode()
        result = 31 * result + wrappedDekCiphertext.contentHashCode()
        result = 31 * result + (bioWrappedDekIv?.contentHashCode() ?: 0)
        result = 31 * result + (bioWrappedDekCiphertext?.contentHashCode() ?: 0)
        return result
    }
}

private infix fun ByteArray?.contentEqualsSafe(other: ByteArray?): Boolean {
    if (this == null && other == null) return true
    if (this == null || other == null) return false
    return this.contentEquals(other)
}

class VaultMetadataStore(private val baseDir: File) {
    constructor(context: Context) : this(context.filesDir)

    private val metaFile = File(baseDir, "vault_meta.dat")
    private val tempFile = File(baseDir, "vault_meta.dat.tmp")

    fun exists(): Boolean = metaFile.exists()

    @Synchronized
    fun read(): VaultMetadata? {
        if (!metaFile.exists()) return null
        return DataInputStream(FileInputStream(metaFile)).use { input ->
            val version = input.readByte().toInt()
            if (version != FORMAT_VERSION) return null
            val iterations = input.readInt()
            val salt = readBytes(input)
            val dekIv = readBytes(input)
            val dekCipher = readBytes(input)
            val hasBio = input.readBoolean()
            val bioIv = if (hasBio) readBytes(input) else null
            val bioCipher = if (hasBio) readBytes(input) else null
            VaultMetadata(
                salt = salt,
                iterations = iterations,
                wrappedDekIv = dekIv,
                wrappedDekCiphertext = dekCipher,
                bioWrappedDekIv = bioIv,
                bioWrappedDekCiphertext = bioCipher
            )
        }
    }

    @Synchronized
    fun write(metadata: VaultMetadata) {
        baseDir.mkdirs()
        FileOutputStream(tempFile).use { fos ->
            val out = DataOutputStream(fos)
            out.writeByte(FORMAT_VERSION)
            out.writeInt(metadata.iterations)
            writeBytes(out, metadata.salt)
            writeBytes(out, metadata.wrappedDekIv)
            writeBytes(out, metadata.wrappedDekCiphertext)
            val hasBio = metadata.hasBiometricWrap
            out.writeBoolean(hasBio)
            if (hasBio) {
                writeBytes(out, metadata.bioWrappedDekIv!!)
                writeBytes(out, metadata.bioWrappedDekCiphertext!!)
            }
            out.flush()
            fos.fd.sync()
        }
        if (metaFile.exists()) {
            metaFile.delete()
        }
        if (!tempFile.renameTo(metaFile)) {
            tempFile.copyTo(metaFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun writeBytes(out: DataOutputStream, bytes: ByteArray) {
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readBytes(input: DataInputStream): ByteArray {
        val len = input.readInt()
        require(len in 1..65_536) { "Invalid metadata field length: $len" }
        return ByteArray(len).also { input.readFully(it) }
    }

    companion object {
        private const val FORMAT_VERSION = 1
    }
}
