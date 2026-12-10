package com.example

import com.repforge.app.BackupFileName
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BackupFileNameTest {
    private val moment = LocalDateTime.of(2026, 12, 10, 8, 5, 59)

    @Test fun zipAndJsonNamesCarryTheLocalDateAndMinute() {
        assertEquals("trainpilot-backup-2026-12-10_08-05.zip", BackupFileName.suggested(zip = true, now = moment))
        assertEquals("trainpilot-backup-2026-12-10_08-05.json", BackupFileName.suggested(zip = false, now = moment))
    }

    @Test fun differentMinutesGiveDifferentNamesAndTheNameHasNoSeparatorsThatBreakFiles() {
        val later = moment.plusMinutes(1)
        assertNotEquals(BackupFileName.suggested(true, moment), BackupFileName.suggested(true, later))
        val name = BackupFileName.suggested(zip = true, now = moment)
        assertEquals(false, name.any { it in "/\\:*?\"<>| " })
    }
}
