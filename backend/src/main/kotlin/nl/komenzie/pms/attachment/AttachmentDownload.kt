package nl.komenzie.pms.attachment

import java.nio.file.Path

/** What a download needs. */
class AttachmentDownload(
    val path: Path,
    val fileName: String,
    val contentType: String,
    val size: Long,
    val sha256: String,
)
