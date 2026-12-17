package com.repforge.app

import com.repforge.app.localization.I18nOverlay
import org.json.JSONArray
import org.json.JSONObject

/**
 * Diagnostic evidence from ONE Health Connect daily read, before journal preservation
 * of older fields. It never estimates measurements, retries through Samsung, or changes
 * the selected provider/origin. A successful SDK call with no measurements is not an error.
 */
internal object HealthConnectReadDiagnosis {
    const val DATA_PRESENT = "DATA_PRESENT"
    const val NO_DATA = "NO_DATA"
    const val NO_DATA_LIMITED_GRANTS = "NO_DATA_LIMITED_GRANTS"
    const val PARTIAL_GRANTS = "PARTIAL_GRANTS"
    const val READ_ERROR = "READ_ERROR"
    const val STEP_ORIGIN_NOT_OBSERVED = "STEP_ORIGIN_NOT_OBSERVED"
    /** FIXES 201: the read worked and found something (e.g. weight or total energy), but none of the daily
     *  basics the Today tiles show. Before this it counted as DATA_PRESENT and the screen said nothing. */
    const val CORE_DATA_MISSING = "CORE_DATA_MISSING"
    private val CORE_METRICS = listOf("steps", "activeCalories", "averageHeartRate", "restingHeartRate")
    private val CORE_COLLECTIONS = listOf("sleepSessions", "exerciseSessions", "heartRateSeries")

    fun inspect(day: JSONObject, preferredOrigin: String): JSONObject {
        val permissions = day.optJSONObject("permissions") ?: JSONObject()
        val granted = HealthConnectRepository.READ_PERMS.filter { permissions.optBoolean(it, false) }
        val missing = HealthConnectRepository.READ_PERMS.filterNot { permissions.optBoolean(it, false) }
        val warnings = day.optJSONArray("warnings") ?: JSONArray()
        val errors = (0 until warnings.length()).mapNotNull { index ->
            warnings.optString(index).takeIf { it.startsWith("READ_") && ": " in it }
        }
        val measuredFields = HealthProviderProjection.METRICS.filter { day.has(it) && !day.isNull(it) }
        val hasCollections = listOf("sleepSessions", "exerciseSessions", "heartRateSeries")
            .any { (day.optJSONArray(it)?.length() ?: 0) > 0 }
        val hasData = measuredFields.isNotEmpty() || hasCollections
        val hasCore = CORE_METRICS.any { day.has(it) && !day.isNull(it) } ||
            CORE_COLLECTIONS.any { (day.optJSONArray(it)?.length() ?: 0) > 0 }
        val origins = day.optJSONArray("availableStepOrigins") ?: JSONArray()
        val stepOrigins = (0 until origins.length()).mapNotNull { origins.optString(it).takeIf(String::isNotBlank) }
        val originSpecific = preferredOrigin.isNotEmpty() && preferredOrigin !in setOf("auto", "priority")
        val missingStepOrigin = originSpecific && stepOrigins.isNotEmpty() &&
            preferredOrigin !in stepOrigins && day.isNull("steps")

        val status = when {
            errors.isNotEmpty() -> READ_ERROR
            missingStepOrigin -> STEP_ORIGIN_NOT_OBSERVED
            !hasData && missing.isNotEmpty() -> NO_DATA_LIMITED_GRANTS
            !hasData -> NO_DATA
            missing.isNotEmpty() -> PARTIAL_GRANTS
            !hasCore -> CORE_DATA_MISSING
            else -> DATA_PRESENT
        }
        return JSONObject()
            .put("status", status)
            .put("hasMeasurements", hasData)
            .put("grantedReadPermissions", JSONArray(granted))
            .put("missingReadPermissions", JSONArray(missing))
            .put("readErrorFields", JSONArray(errors))
            .put("observedMetricKeys", JSONArray(measuredFields))
            .put("selectedStepOrigin", day.optString("activityOrigin", ""))
            .put("preferredStepOrigin", preferredOrigin)
            .put("observedStepOrigins", JSONArray(stepOrigins))
    }

    /** FIXES 201: in the app language (it was Hungarian in every language). Hungarian keeps the earlier text. */
    fun describe(diagnosis: JSONObject, language: String): String {
        fun pick(hu: String, en: String, de: String, ro: String) = when (language.lowercase(java.util.Locale.ROOT)) {
            "en" -> I18nOverlay.en(en); "de" -> de; "ro" -> ro; else -> hu
        }
        return when (diagnosis.optString("status")) {
            NO_DATA -> pick("Health Connect: a kiválasztott napon nem érkezett mérés. Ellenőrizd, hogy van-e adat a Health Connectben, és megosztja-e azt a forrásalkalmazás.",
                "Health Connect: no measurements arrived for the selected day. Check that Health Connect has data and that your source app shares it.",
                "Health Connect: Für den gewählten Tag kamen keine Messwerte. Prüfe, ob Health Connect Daten hat und deine Quell-App sie teilt.",
                "Health Connect: nu au sosit măsurători pentru ziua selectată. Verifică dacă Health Connect are date și dacă aplicația sursă le partajează.")
            NO_DATA_LIMITED_GRANTS -> pick("Health Connect: nem érkezett mérés, és nem minden olvasási engedély adott. Ellenőrizd az engedélyeket és a forrásalkalmazás adatmegosztását.",
                "Health Connect: no measurements arrived and not every read permission is granted. Check the permissions and your source app's data sharing.",
                "Health Connect: Keine Messwerte und nicht alle Leseberechtigungen erteilt. Prüfe die Berechtigungen und die Datenfreigabe der Quell-App.",
                "Health Connect: nu au sosit măsurători și nu toate permisiunile de citire sunt acordate. Verifică permisiunile și partajarea datelor din aplicația sursă.")
            PARTIAL_GRANTS -> pick("Health Connect: csak részleges olvasási engedélyek állnak rendelkezésre; a hiányzó adatok nem tekinthetők nullának.",
                "Health Connect: only some read permissions are granted; missing data is not treated as zero.",
                "Health Connect: Nur ein Teil der Leseberechtigungen ist erteilt; fehlende Daten gelten nicht als null.",
                "Health Connect: doar o parte din permisiunile de citire sunt acordate; datele lipsă nu sunt considerate zero.")
            READ_ERROR -> pick("Health Connect: legalább egy SDK-olvasás hibát jelzett; az adatok és a korábbi sikeres mérések részlegesek lehetnek.",
                "Health Connect: at least one SDK read reported an error; the data and earlier successful measurements may be partial.",
                "Health Connect: Mindestens ein SDK-Lesevorgang meldete einen Fehler; die Daten und frühere Messwerte können unvollständig sein.",
                "Health Connect: cel puțin o citire SDK a raportat o eroare; datele și măsurătorile anterioare pot fi parțiale.")
            STEP_ORIGIN_NOT_OBSERVED -> pick("Health Connect: a kiválasztott lépésadat-forrás nem szerepelt a nap megfigyelt lépésforrásai között. Ellenőrizd a forrásszűrőt.",
                "Health Connect: the selected step source was not among the day's observed step sources. Check the source filter.",
                "Health Connect: Die gewählte Schrittquelle war nicht unter den beobachteten Schrittquellen des Tages. Prüfe den Quellfilter.",
                "Health Connect: sursa de pași selectată nu a fost printre sursele de pași observate în ziua respectivă. Verifică filtrul de sursă.")
            CORE_DATA_MISSING -> pick(
                "Health Connect: a kiválasztott napon nem érkezett lépés, pulzus, alvás vagy aktív kalória. Ellenőrizd a Health Connectben, hogy a forrásalkalmazás (pl. Samsung Health, Google Fit) megosztja-e ezeket.",
                "Health Connect: no steps, heart rate, sleep or active calories arrived for the selected day. Check in Health Connect that your source app (e.g. Samsung Health, Google Fit) shares them.",
                "Health Connect: Für den gewählten Tag kamen keine Schritte, Herzfrequenz, Schlaf oder aktiven Kalorien. Prüfe in Health Connect, ob deine Quell-App (z. B. Samsung Health, Google Fit) sie teilt.",
                "Health Connect: pentru ziua selectată nu au sosit pași, puls, somn sau calorii active. Verifică în Health Connect dacă aplicația sursă (de ex. Samsung Health, Google Fit) le partajează.")
            else -> ""
        }
    }
}
