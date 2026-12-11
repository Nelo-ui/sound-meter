package com.vibe.soundmeter.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** CSV export of recorded sessions and point-in-time readings. */
object SessionCsv {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun build(sessions: List<SessionEntity>, readings: List<ReadingEntity>): String = buildString {
        appendLine("[sessions]")
        appendLine("started_at,duration_s,min_db,leq_db,max_db")
        sessions.forEach { s ->
            appendLine(
                listOf(
                    dateFormat.format(Date(s.startedAt)),
                    "%.1f".format(s.durationMs / 1000.0),
                    "%.1f".format(s.minDb),
                    "%.1f".format(s.leqDb),
                    "%.1f".format(s.maxDb)
                ).joinToString(",")
            )
        }
        appendLine()
        appendLine("[readings]")
        appendLine("recorded_at,db,leq_db,min_db,max_db")
        readings.forEach { r ->
            appendLine(
                listOf(
                    dateFormat.format(Date(r.timestamp)),
                    "%.1f".format(r.aDb),
                    "%.1f".format(r.leqDb),
                    "%.1f".format(r.minDb),
                    "%.1f".format(r.maxDb)
                ).joinToString(",")
            )
        }
    }
}
