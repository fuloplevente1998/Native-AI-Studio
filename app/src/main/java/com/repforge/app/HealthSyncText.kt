package com.repforge.app

import com.repforge.app.localization.I18nOverlay
import com.repforge.app.ui.health.NativeHealthForegroundAdmission
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * FIXES 201 (user feedback, English UI): the health sync status lines in the app language. They were
 * Hungarian in every language. Hungarian keeps the earlier wording; only the text changes, never the
 * sync, the admission or the stored data.
 */
internal object HealthSyncText {
    private fun pick(language: String, hu: String, en: String, de: String, ro: String): String =
        when (language.lowercase(Locale.ROOT)) { "en" -> I18nOverlay.en(en); "de" -> de; "ro" -> ro; else -> hu }

    fun running(label: String, language: String): String = "$label: " +
        pick(language, "szinkronizálás…", "syncing…", "Synchronisierung…", "sincronizare…")

    fun succeeded(label: String, language: String): String = "$label: " +
        pick(language, "sikeres szinkron", "sync completed", "Synchronisierung abgeschlossen", "sincronizare finalizată")

    fun partial(label: String, language: String): String = "$label: " + pick(language,
        "részleges szinkron; ellenőrizd az engedélyeket és a forrás hibáit", "partial sync; check permissions and source errors",
        "teilweise synchronisiert; Berechtigungen und Quellfehler prüfen", "sincronizare parțială; verifică permisiunile și erorile sursei")

    /** Not an error: the recent days are read, and every following sync takes the next older ones. */
    fun olderDaysPending(language: String): String = pick(language,
        "a friss napok szinkronja kész; a régebbi napokat a következő szinkronok olvassák be",
        "recent days synced; older days will follow in the next syncs",
        "aktuelle Tage synchronisiert; ältere Tage folgen bei den nächsten Synchronisierungen",
        "zilele recente sunt sincronizate; zilele mai vechi urmează la sincronizările următoare")

    fun failed(label: String, detail: String, language: String): String = "$label: " +
        pick(language, "sikertelen", "failed", "fehlgeschlagen", "eșuat") + " • $detail"

    fun notStarted(label: String, block: NativeHealthForegroundAdmission.Block?, language: String): String = "$label: " +
        pick(language, "a szinkron nem indult el", "sync did not start", "Synchronisierung nicht gestartet", "sincronizarea nu a pornit") +
        " • " + (block?.let { blockMessage(it, language) } ?: pick(language,
            "Hiányzó szolgáltató/engedély vagy másik folyamatban lévő művelet.",
            "Missing provider or permission, or another operation is in progress.",
            "Anbieter oder Berechtigung fehlt, oder ein anderer Vorgang läuft.",
            "Sursă sau permisiune lipsă ori altă operațiune în curs."))

    fun visibleScreenRequired(language: String): String = pick(language, "Látható egészségképernyő szükséges.",
        "The health screen must be open.", "Der Gesundheitsbildschirm muss geöffnet sein.", "Ecranul de sănătate trebuie să fie deschis.")

    fun cannotStartNow(language: String): String = pick(language, "A frissítés most nem indítható.",
        "The refresh cannot start right now.", "Die Aktualisierung kann gerade nicht starten.", "Actualizarea nu poate porni acum.")

    fun providerStatus(granted: Boolean, language: String): String = "Health Connect • " + if (granted)
        pick(language, "olvasási hozzáférés engedélyezett", "read access granted", "Lesezugriff erlaubt", "acces de citire permis")
    else pick(language, "hiányzó támogatás vagy engedély", "not supported or permission missing",
        "nicht unterstützt oder Berechtigung fehlt", "neacceptat sau permisiune lipsă")

    /** The stored read time is an ISO instant; show it like the last successful sync line, in local time. */
    fun readAt(raw: String): String = runCatching {
        DateTimeFormatter.ofPattern("yyyy.MM.dd. HH:mm").withZone(ZoneId.systemDefault()).format(Instant.parse(raw))
    }.getOrDefault(raw)

    fun blockMessage(block: NativeHealthForegroundAdmission.Block, language: String): String = when (block) {
        NativeHealthForegroundAdmission.Block.RESTORE -> pick(language, block.message,
            "A data restore or data exchange is in progress. Wait for it to finish, then refresh again.",
            "Eine Datenwiederherstellung oder ein Datenaustausch läuft. Warte das Ende ab und aktualisiere dann erneut.",
            "O restaurare sau un schimb de date este în curs. Așteaptă finalizarea, apoi actualizează din nou.")
        NativeHealthForegroundAdmission.Block.BACKUP -> pick(language, block.message,
            "A backup is in progress. The daily sync can start after it.",
            "Eine Sicherung läuft. Die tägliche Synchronisierung kann danach starten.",
            "O copie de rezervă este în curs. Sincronizarea zilnică poate porni după aceea.")
        NativeHealthForegroundAdmission.Block.HANDOVER -> pick(language, block.message,
            "The watch handover or takeback is not finished yet. Wait for the confirmation.",
            "Die Übergabe an die Uhr oder die Rücknahme ist noch nicht abgeschlossen. Warte auf die Bestätigung.",
            "Predarea către ceas sau preluarea înapoi nu s-a încheiat. Așteaptă confirmarea.")
        NativeHealthForegroundAdmission.Block.SUSPENDED -> pick(language, block.message,
            "Workout control is busy with a save, discard or watch handover. Finish it on the Workout page or wait for the handover confirmation.",
            "Die Trainingssteuerung ist durch Speichern, Verwerfen oder eine Uhrübergabe belegt. Schließe den Vorgang auf der Trainingsseite ab oder warte auf die Bestätigung.",
            "Controlul antrenamentului este ocupat de o salvare, o renunțare sau o predare către ceas. Finalizează pe pagina Antrenament sau așteaptă confirmarea.")
        NativeHealthForegroundAdmission.Block.FINALIZING -> pick(language, block.message,
            "Saving or discarding the workout is not finished yet. Finish it on the workout screen.",
            "Das Speichern oder Verwerfen des Trainings ist noch nicht abgeschlossen. Schließe es auf dem Trainingsbildschirm ab.",
            "Salvarea sau renunțarea la antrenament nu s-a încheiat. Finalizeaz-o pe ecranul antrenamentului.")
        NativeHealthForegroundAdmission.Block.ACTIVE -> pick(language, block.message,
            "A workout is in progress or paused. The full daily sync can start after it ends.",
            "Ein Training läuft oder ist pausiert. Die vollständige Tagessynchronisierung startet nach seinem Ende.",
            "Un antrenament este în curs sau în pauză. Sincronizarea zilnică completă poate porni după încheierea lui.")
        NativeHealthForegroundAdmission.Block.UNREADABLE -> pick(language, block.message,
            "The workout or data exchange state cannot be read. For safety, the sync did not start.",
            "Der Trainings- oder Datenaustauschstatus ist nicht lesbar. Aus Sicherheitsgründen wurde nicht synchronisiert.",
            "Starea antrenamentului sau a schimbului de date nu poate fi citită. Din motive de siguranță, sincronizarea nu a pornit.")
    }
}
