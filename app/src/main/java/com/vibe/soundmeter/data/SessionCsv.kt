package com.vibe.soundmeter.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** CSV export of recorded measurement sessions. */
object SessionCsv {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun build(sessions: List<SessionEntity>): String = buildString {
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
    }
}
