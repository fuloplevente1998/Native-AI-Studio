package com.repforge.app.wear

import android.content.Context

internal object WearMenu216 {
    private val outdoor = com.repforge.shared.OutdoorActivities.ids
    fun eligible(id: String, distance: Boolean) = distance && id in outdoor
    fun eligible(ex: WearExercise?) = ex != null && eligible(ex.id, WearGps193.distance(ex))
    fun eligible(ex: WatchHomeExercise?) = ex != null && eligible(ex.id, ex.measurementType == "distance" || ex.repUnit in listOf("km", "m"))
    private fun prefs(context: Context) = context.getSharedPreferences("trainpilot_wear_gps_choice216", Context.MODE_PRIVATE)
    fun enabled(context: Context, id: String) = id in outdoor && prefs(context).getBoolean(id, false)
    fun choose(context: Context, id: String, enabled: Boolean): Boolean = id in outdoor && prefs(context).edit().putBoolean(id, enabled).commit()
    fun entries(active: Boolean, quick: Boolean): List<Pair<String,String>> = buildList {
        if (active) add("resume" to "workout")
        if (!active || quick) add((if (quick) "add" else "quick") to "quick")
        // 2777: no "Home" row (back/swipe returns home); fewer rows on a small round screen.
        addAll(listOf("planned" to "calendar", "journal" to "journal", "metrics" to "metrics", "settings" to "settings"))
    }
    private val words = mapOf(
        "hu" to listOf("Főmenü","Edzés folytatása","Gyors edzés","+ Gyakorlat","Tervezett edzések","Napló","Órás mérések","Beállítások","Kezdőlap","Naptár","Programnapok","Megnyitás telefonon","Edzés törlése","Edzés indítása","Mégse","GPS-útvonal","Be","Ki","Megjegyezzük ehhez a mozgáshoz; az automatikus GPS csak az általad elindított edzéssel indul.","A táv/sebesség mérése önmagában nem jelent GPS-útvonalat.","Következő indításkor","Vissza","Pontos, ismételt GPS-mintákból készül az útvonal és a táv; hozzávetőleges vagy egyszeri hely nem elég. A pontok az óráról a párosított telefon térképére kerülnek, a koordináták nem részei a JSON/ZIP- vagy Drive-mentésnek.","Pihenő","Kültéri","Időzített","Ismétléses"),
        "en" to listOf("Main menu","Continue workout","Quick workout","+ Exercise","Planned workouts","Journal","Watch measurements","Settings","Home","Calendar","Program days","Open on phone","Discard workout","Start workout","Cancel","GPS route","On","Off","Remembered for this activity; automatic GPS starts only with a workout you start.","Distance/speed measurements alone do not record a GPS route.","On next start","Back","The route and distance use repeated, precise GPS samples; approximate location or one fix is not enough. Points go from the watch to the paired phone map; coordinates are excluded from JSON/ZIP and Drive backups.","Rest","Outdoor","Timed","Reps"),
        "de" to listOf("Hauptmenü","Training fortsetzen","Schnelltraining","+ Übung","Geplante Trainings","Protokoll","Uhrenmessungen","Einstellungen","Startseite","Kalender","Programmtage","Am Telefon öffnen","Training verwerfen","Training starten","Abbrechen","GPS-Route","Ein","Aus","Für diese Aktivität gespeichert; automatisches GPS startet nur mit einem von dir gestarteten Training.","Distanz-/Geschwindigkeitsmessung allein zeichnet keine GPS-Route auf.","Beim nächsten Start","Zurück","Route und Distanz werden aus wiederholten, genauen GPS-Messungen berechnet; ungefährer Standort oder eine einzelne Messung reichen nicht. Punkte gelangen von der Uhr zur Karte des gekoppelten Telefons; Koordinaten sind nicht in JSON/ZIP- oder Drive-Sicherungen enthalten.","Pause","Outdoor","Zeit","Wiederholungen"),
        "ro" to listOf("Meniu principal","Continuă antrenamentul","Antrenament rapid","+ Exercițiu","Antrenamente planificate","Jurnal","Măsurători pe ceas","Setări","Acasă","Calendar","Zile de program","Deschide pe telefon","Renunță la antrenament","Începe antrenamentul","Anulează","Traseu GPS","Pornit","Oprit","Memorat pentru această activitate; GPS-ul automat pornește doar odată cu un antrenament pornit de tine.","Distanța/viteza măsurată nu înseamnă înregistrarea unui traseu GPS.","La următoarea pornire","Înapoi","Traseul și distanța se calculează din eșantioane GPS precise și repetate; locația aproximativă sau o singură poziție nu sunt suficiente. Punctele ajung de pe ceas pe harta telefonului asociat; coordonatele nu sunt incluse în copiile JSON/ZIP sau Drive.","Pauză","Exterior","Cronometrat","Repetări")
    )
    private val keys = listOf("menu","resume","quick","add","planned","journal","metrics","settings","home","calendar","days","phone","discard","start","cancel","gps","on","off","remember","aggregate","next","back","consent","rest","outdoor","timed","reps")
    fun text(key: String, language: String = java.util.Locale.getDefault().language): String {
        val index = keys.indexOf(key).also { require(it >= 0) }
        WearOverlay.tr(words.getValue("hu")[index], language)?.let { return it }
        return (words[language] ?: words.getValue("en"))[index]
    }
}
