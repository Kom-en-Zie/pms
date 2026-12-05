package nl.komenzie.pms.attachment

import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import jakarta.enterprise.event.TransactionPhase
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID

@ConfigMapping(prefix = "pms.attachments")
interface AttachmentConfig {
    /** Directory for uploaded files (a Docker volume in production). */
    fun storageDir(): String

    /** Largest accepted upload, in bytes (default 50 MiB). */
    @WithDefault("52428800")
    fun maxSize(): Long
}

/** Fired when an attachment row is removed for good; its bytes go after the commit. */
data class AttachmentPurged(
    val storageKey: String,
)

/** A file written to storage. */
data class StoredBlob(
    val key: String,
    val size: Long,
    val sha256: String,
)

/**
 * Keeps attachment bytes on the local file system, under `<storage-dir>/<2 chars>/<uuid>`.
 * The database row holds `storage_backend = LOCAL` and the key; another backend (S3) can be added
 * behind the same methods.
 */
@ApplicationScoped
class LocalAttachmentStorage(
    config: AttachmentConfig,
) {
    private val root: Path = Path.of(config.storageDir()).toAbsolutePath().normalize()

    fun store(source: Path): StoredBlob {
        val id = UUID.randomUUID().toString()
        val key = "${id.take(2)}/$id"
        val target = resolve(key)
        Files.createDirectories(target.parent)
        val temp = Files.createTempFile(target.parent, ".upload-", ".tmp")
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            DigestInputStream(Files.newInputStream(source), digest).use { input ->
                Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING)
            }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temp)
        }
        return StoredBlob(key, Files.size(target), HexFormat.of().formatHex(digest.digest()))
    }

    fun path(key: String): Path = resolve(key)

    fun delete(key: String) {
        Files.deleteIfExists(resolve(key))
    }

    /** Deletes the bytes of a purged file once the transaction that removed its row committed. */
    fun onPurged(
        @Observes(during = TransactionPhase.AFTER_SUCCESS) event: AttachmentPurged,
    ) = delete(event.storageKey)

    private fun resolve(key: String): Path {
        val path = root.resolve(key).normalize()
        require(path.startsWith(root)) { "Invalid storage key" }
        return path
    }
}
