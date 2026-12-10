package com.repforge.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

/**
 * A futó edzés értesítésének gombjai. A „Szünet” csak szüneteltet (a stopper checkpointja, mint eddig a
 * „Leállítás”), a „Leállítás” az appot az „Edzés befejezése” megerősítő lapon nyitja: mentés vagy elvetés csak
 * emberi jóváhagyással történik, háttérből nem.
 */
internal object WorkoutNotificationActions {
    const val PAUSE_WORKOUT: String = "interval.PAUSE_WORKOUT"
    const val FINISH_WORKOUT: String = "com.repforge.app.action.FINISH_WORKOUT"
    private const val PAUSE_CODE = 164
    private const val FINISH_CODE = 165

    fun isFinishRequest(intent: Intent?): Boolean = intent?.action == FINISH_WORKOUT

    /** Szünet gomb csak futó edzésnél; szüneteltetve már csak a Leállítás marad. */
    fun showPause(paused: Boolean): Boolean = !paused

    fun addTo(builder: NotificationCompat.Builder, context: Context, key: String, paused: Boolean,
        text: (String, String, String, String) -> String) {
        if (showPause(paused)) builder.addAction(0, text("Szünet", "Pause", "Pause", "Pauză"), PendingIntent.getService(
            context, PAUSE_CODE, Intent(context, IntervalTimerService::class.java).setAction(PAUSE_WORKOUT).putExtra("key", key),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        builder.addAction(0, text("Leállítás", "Stop", "Stoppen", "Oprește"), PendingIntent.getActivity(
            context, FINISH_CODE, Intent(context, MainActivity::class.java).setAction(FINISH_WORKOUT)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    }
}
