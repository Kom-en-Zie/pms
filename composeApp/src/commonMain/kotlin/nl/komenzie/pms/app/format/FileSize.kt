package nl.komenzie.pms.app.format

fun formatSize(bytes: Long): String =
    when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "${(bytes * 10 / (1024 * 1024)) / 10.0} MB"
    }
