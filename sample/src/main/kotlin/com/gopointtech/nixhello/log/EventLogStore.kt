package com.gopointtech.nixhello.log

import android.content.Context
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.CopyOnWriteArrayList

/**
 * In-memory + file-backed event log for device testing. Share/export via FileProvider.
 */
class EventLogStore(context: Context) {
    private val appContext = context.applicationContext
    private val entries = CopyOnWriteArrayList<EventLogEntry>()
    private val listeners = CopyOnWriteArrayList<(List<EventLogEntry>) -> Unit>()
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
        .withZone(ZoneId.systemDefault())

    fun snapshot(): List<EventLogEntry> = entries.toList()

    fun addListener(listener: (List<EventLogEntry>) -> Unit) {
        listeners.add(listener)
        listener(snapshot())
    }

    fun removeListener(listener: (List<EventLogEntry>) -> Unit) {
        listeners.remove(listener)
    }

    fun appendHost(message: String, at: Instant = Instant.now()) {
        append(EventLogEntry(at, EventLogSource.HOST, message))
    }

    fun appendSdk(message: String, at: Instant = Instant.now()) {
        append(EventLogEntry(at, EventLogSource.SDK, message))
    }

    fun appendEvent(title: String, detail: String? = null, at: Instant = Instant.now()) {
        val msg = if (detail.isNullOrBlank()) title else "$title — $detail"
        append(EventLogEntry(at, EventLogSource.EVENT, msg))
    }

    fun clear() {
        entries.clear()
        notifyListeners()
    }

    /** Writes the full log to cache and returns the file for sharing. */
    fun exportToCacheFile(): File {
        val dir = File(appContext.cacheDir, "event_logs").apply { mkdirs() }
        val file = File(dir, "nixhello-events-${System.currentTimeMillis()}.txt")
        file.writeText(formatPlainText())
        return file
    }

    fun formatPlainText(): String = buildString {
        appendLine("NixHello event log")
        appendLine("Exported: ${Instant.now()}")
        appendLine("Package: ${appContext.packageName}")
        appendLine("---")
        for (e in entries) {
            appendLine("${timeFmt.format(e.at)}\t${e.source}\t${e.message}")
        }
    }

    private fun append(entry: EventLogEntry) {
        entries.add(entry)
        while (entries.size > MAX_ENTRIES) {
            entries.removeAt(0)
        }
        notifyListeners()
    }

    private fun notifyListeners() {
        val snap = snapshot()
        listeners.forEach { it(snap) }
    }

    companion object {
        private const val MAX_ENTRIES = 2000
    }
}

enum class EventLogSource {
    HOST,
    SDK,
    EVENT,
}

data class EventLogEntry(
    val at: Instant,
    val source: EventLogSource,
    val message: String,
)
