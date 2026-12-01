package com.githubmanager.shahid.app.core.security

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class CrashLogHandler(private val context: Context) : Thread.UncaughtExceptionHandler {
    private val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

    fun install() {
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        runCatching {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val sanitizedTrace = TokenRedactor.redact(sw.toString())
            val timestamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'IST'")
                .withZone(ZoneId.of("Asia/Kolkata"))
                .format(Instant.now())
            val entry = buildString {
                appendLine("=== CRASH @ $timestamp (Thread: ${thread.name}) ===")
                appendLine(sanitizedTrace)
                appendLine()
            }
            val file = crashLogFile(context)
            if (file.exists() && file.length() > MAX_LOG_BYTES) {
                file.writeText(entry)
            } else {
                file.appendText(entry)
            }
        }
        defaultHandler?.uncaughtException(thread, throwable)
    }

    companion object {
        private const val MAX_LOG_BYTES = 256 * 1024L
        fun crashLogFile(context: Context): File = File(context.filesDir, "crash_logs.txt")
        fun readCrashLogs(context: Context): String {
            val f = crashLogFile(context)
            return if (f.exists()) f.readText() else ""
        }
        fun clearCrashLogs(context: Context) {
            val f = crashLogFile(context)
            if (f.exists()) f.delete()
        }
    }
}
