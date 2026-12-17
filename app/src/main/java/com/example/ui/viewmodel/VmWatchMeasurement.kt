package com.example.ui.viewmodel

import android.app.Activity
import com.google.android.gms.wearable.Wearable
import com.repforge.app.ActiveWorkoutStore
import com.repforge.app.NativeWearCompanion
import com.repforge.app.PhoneMeasurementReconnect351
import com.repforge.app.WearLiveHealthStore
import com.repforge.app.WearSyncRepository
import com.repforge.shared.WearMeasurementRequest351
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private fun TrainPilotViewModel.watchMeasurementChecking() =
    tr("Órás mérés ellenőrzése…", "Checking watch recording…", "Uhrmessung wird geprüft…", "Se verifică măsurarea ceasului…")

/** Only an unpaused phone-owned workout can request recording. */
internal fun watchMeasurementEligible(frame: JSONObject?, workoutId: String): Boolean =
    frame != null && workoutId.isNotBlank() && frame.optBoolean("active") &&
        frame.optString("workoutId") == workoutId && !frame.optBoolean("workoutPaused") &&
        !frame.optBoolean("finalizationPending") && !frame.optBoolean("discardPending") &&
        frame.optString("timerOwner", "phone") == "phone" &&
        !com.repforge.shared.WorkoutOwnership193.pending(frame)

internal fun watchMeasurementReply(health: JSONObject?, workoutId: String): String? =
    health?.takeIf { workoutId.isNotBlank() && it.optString("workoutId") == workoutId }
        ?.optString("state")?.takeIf { it in setOf("active", "paused", "starting", "disabled", "permissionRequired", "error", "ended", "foregroundRequired") }

/**
 * FIXES 206: no fresh receipt shows a recorder for this workout yet (its first start), so the phone opens TrainPilot on the
 * watch right away instead of trying the background start first. A recorder that is already running, paused or starting
 * (resume after pause, repeated request) is never interrupted by an Activity launch.
 */
internal fun watchAppOpensFirst(reply: String?): Boolean = reply !in setOf("active", "paused", "starting")

/** FIXES 208: the first-start open is tried a few times (about 3 s in total) before the background request. */
internal const val WATCH_OPEN_ATTEMPTS = 4
internal const val WATCH_OPEN_RETRY_MS = 1000L

/**
 * FIXES 209 (#600): periodic tick while a workout session is active. The bounded re-request
 * policy (attempts, backoff, stale test) lives in [PhoneMeasurementReconnect351.maybeReRequest].
 */
internal fun TrainPilotViewModel.watchMeasurementStaleTick() {
    val ctx = nativeContext ?: return
    PhoneMeasurementReconnect351.maybeReRequest(ctx, WearLiveHealthStore.expectedNode351.value)
}

internal fun TrainPilotViewModel.queueWatchMeasurementStart(frame: JSONObject) {
    val ctx = nativeContext ?: return
    val id = frame.optString("workoutId")
    if (!watchMeasurementEligible(frame, id)) return
    if (pendingWatchMeasurementStart.value?.frame(ctx, frame) != null) return
    val admission = PhoneMeasurementReconnect351.admit(ctx, frame) ?: return
    _uiState.update { it.copy(watchMeasurementStatusId = id, watchMeasurementStatus = watchMeasurementChecking()) }
    PhoneMeasurementReconnect351.arm(admission)
    pendingWatchMeasurementStart.value = admission
}

/** Remote open is not a recording receipt. The existing live-health channel is authoritative. */
internal suspend fun TrainPilotViewModel.launchPendingWatchMeasurement(activity: Activity?, admission: PhoneMeasurementReconnect351.Admission) {
    val ctx = nativeContext ?: return
    val id = admission.workoutId
    val checking = watchMeasurementChecking()
    fun activeFrame(): JSONObject? = if (pendingWatchMeasurementStart.value === admission)
        admission.frame(ctx, ActiveWorkoutStore.current(ctx)) else null
    fun eligible() = activeFrame() != null
    fun status(message: String?) {
        if (eligible())
            _uiState.update { it.copy(watchMeasurementStatusId = id, watchMeasurementStatus = message) }
    }
    fun reply(node: String): String? {
        if (WearLiveHealthStore.expectedNode351.value != node) return null
        val frame = activeFrame() ?: return null
        return watchMeasurementReply(PhoneMeasurementReconnect351.freshReceipt(
            WearLiveHealthStore.current(ctx), id, frame.optLong("ownerEpoch193"), node, System.currentTimeMillis()), id)
    }
    fun manual() = status(tr("Az órás mérés nincs visszaigazolva. Nyisd meg a TrainPilotot az órán.",
        "Watch recording not confirmed. Open TrainPilot on the watch.",
        "Uhrmessung nicht bestätigt. TrainPilot auf der Uhr öffnen.",
        "Măsurarea nu este confirmată. Deschide TrainPilot pe ceas."))
    try {
        if (!eligible()) return
        val nodes = withTimeout(5000) { Wearable.getNodeClient(ctx).connectedNodes.await() }
        if (nodes.size != 1) {
            status(tr("Órás mérés: nincs egyértelmű órakapcsolat.", "Watch recording: no unique watch connection.",
                "Uhrmessung: keine eindeutige Verbindung.", "Măsurare ceas: conexiune neclară."))
            return
        }
        if (!withTimeout(5000) { NativeWearCompanion.reachable(ctx, nodes.single().id) }) {
            status(tr("A TrainPilot óraalkalmazás nem érhető el.", "TrainPilot watch app unavailable.",
                "TrainPilot-Uhr-App nicht verfügbar.", "Aplicația TrainPilot de pe ceas nu este disponibilă."))
            return
        }
        val node = nodes.single().id
        val frame = activeFrame() ?: return
        WearLiveHealthStore.expectNode351(node)
        val request = WearMeasurementRequest351.fromFrame(frame, System.currentTimeMillis()) ?: return
        // FIXES 206 (user request): the first start of a workout opens TrainPilot on the watch at once. The visible
        // watch app starts its recorder in the foreground, the path that measured reliably. A watch that already
        // records this workout (resume after pause) keeps the quiet background request below; so does a failed open.
        if (activity != null && watchAppOpensFirst(reply(node))) {
            // FIXES 208: a start sheet still closing or a short focus change must not skip the open, so it is retried.
            var opened = false
            for (attempt in 0 until WATCH_OPEN_ATTEMPTS) {
                if (attempt > 0) delay(WATCH_OPEN_RETRY_MS)
                if (!eligible() || !watchAppOpensFirst(reply(node))) break
                opened = try {
                    withTimeout(15000) {
                        WearSyncRepository.startWatchMeasurementRemotely(activity, id, requestOwnership = false,
                            expectedNode = node, stillRequested = ::eligible, ownSheetMayHoldFocus = true)
                    }.isSuccess
                } catch (_: TimeoutCancellationException) { false }
                if (opened) break
            }
            if (!eligible()) return
            if (opened) {
                repeat(60) {
                    if (!eligible()) return
                    if (PhoneMeasurementReconnect351.confirmsRunningRequest(reply(node))) {
                        status(null); return
                    }
                    delay(250)
                }
                manual(); return
            }
        }
        // Target the verified companion; message delivery is not a measurement acknowledgement.
        try {
            // Wear matches the request with an admitted snapshot, which may need refreshing after restart.
            WearSyncRepository.publishBeforeWatchStart(ctx, frame)
            if (!eligible()) return
            withTimeout(3000) { Wearable.getMessageClient(ctx).sendMessage(node,
                WearMeasurementRequest351.PATH,request.encode()).await() }
        } catch (_: TimeoutCancellationException) {
            // Older companions or failed delivery still use the existing visible fallback.
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { }
        // Allow background promotion and an actual Health Services acknowledgement first.
        for (attempt in 0 until 20) {
            if (!eligible()) return
            val state = reply(node)
            // #510: a still-fresh "paused" receipt from before the resume is not a resumed recorder.
            if (PhoneMeasurementReconnect351.confirmsRunningRequest(state)) {
                status(null); return
            }
            if (state == "foregroundRequired") break
            delay(250)
        }
        if (!eligible()) return
        // When the existing service is starting, don't open another Activity.
        if (reply(node) != "starting") {
            if (activity == null) { manual(); return }
            withTimeout(15000) {
                WearSyncRepository.startWatchMeasurementRemotely(activity, id, requestOwnership = false,
                    expectedNode = node, stillRequested = ::eligible, ownSheetMayHoldFocus = true).getOrThrow()
            }
        }
        repeat(60) {
            if (!eligible()) return
            if (PhoneMeasurementReconnect351.confirmsRunningRequest(reply(node))) {
                status(null); return
            }
            delay(250)
        }
        manual()
    } catch (_: TimeoutCancellationException) {
        manual()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        manual()
    } finally {
        if (pendingWatchMeasurementStart.compareAndSet(admission, null)) {
            _uiState.update { state ->
                if (state.watchMeasurementStatusId == id && state.watchMeasurementStatus == checking)
                    state.copy(watchMeasurementStatusId = "", watchMeasurementStatus = null)
                else state
            }
        }
    }
}
