package com.repforge.app

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A mentés javasolt fájlneve: dátum és idő (helyi idő) a névben, hogy a fájlok ne írják felül egymást. */
object BackupFileName {
    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", Locale.ROOT)

    fun suggested(zip: Boolean, now: LocalDateTime = LocalDateTime.now()): String =
        "trainpilot-backup-${now.format(stamp)}.${if (zip) "zip" else "json"}"
}
