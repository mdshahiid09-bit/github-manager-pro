package com.githubmanager.shahid.app.core.util

import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ExtractedZipEntry(
    val relativePath: String,
    val bytes: ByteArray,
    val exceeds100Mb: Boolean
)

object ZipHelper {
    const val GITHUB_MAX_FILE_BYTES = 100L * 1024L * 1024L

    fun extractEntries(inputStream: InputStream): List<ExtractedZipEntry> {
        val entries = mutableListOf<ExtractedZipEntry>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val cleanPath = entry.name.trimStart('/').replace("..", "")
                    if (cleanPath.isNotBlank() && !cleanPath.startsWith("__MACOSX")) {
                        val bytes = zis.readBytes()
                        entries.add(
                            ExtractedZipEntry(
                                relativePath = cleanPath,
                                bytes = bytes,
                                exceeds100Mb = bytes.size.toLong() > GITHUB_MAX_FILE_BYTES
                            )
                        )
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return entries
    }

    fun extractFirstApk(zipBytes: ByteArray, outputDir: File): File? {
        outputDir.mkdirs()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                    val fileName = entry.name.substringAfterLast('/')
                    val outFile = File(outputDir, fileName)
                    outFile.outputStream().use { zis.copyTo(it) }
                    return outFile
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return null
    }
}
