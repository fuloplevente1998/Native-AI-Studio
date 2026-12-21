package com.repforge.app.wear

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.*
import android.os.*
import com.repforge.shared.GpsRoutePacket193
import com.repforge.shared.GpsRouteSampler193
import org.json.JSONObject

/** User-armed coordinate recording, independent of Health Services and the workout timer. */
class WearGpsRouteService193 : Service() {
    private val callbacks = WearGpsCallbacks193(this)
    @Volatile private var workoutId=""
    private var sourceNode=""
    private var targetNode=""
    private data class Binding(
        val workout: String, val epoch: Long, val exercise: String, val setId: String,
        val source: String, val target: String
    )
    private var binding: Binding? = null
    private var sampler: GpsRouteSampler193?=null
    private var lapTarget: Binding? = null
    private var laps = com.repforge.shared.KilometerLaps()
    private var priorMeters = 0.0
    private var activeMs = 0L
    private var previousFix = 0L
    private var autoPause = false
    private var motion = com.repforge.shared.MotionPause()
    private var listening=false

    private fun publishMotion() {
        val scope = binding ?: return
        motionState.value = MotionUi(scope.workout, scope.setId, scope.epoch, autoPause, motion.stopped, activeMs / 1000)
    }

    @Volatile private var stopping=false
    private var foregroundStarted=false
    private var totalPoints=0
    private var manager: LocationManager?=null
    override fun onBind(intent: Intent?)=null
    override fun onCreate() {
        super.onCreate();instance=this;WearOverlay.init(this);manager=getSystemService(LocationManager::class.java)
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("gps-route193","TrainPilot GPS",NotificationManager.IMPORTANCE_LOW))
    }
    @Synchronized override fun onStartCommand(intent: Intent?,flags: Int,startId: Int): Int {
        if(intent?.action==STOP) {
            val requested=intent.getStringExtra("workoutId").orEmpty();val scoped=workoutId.ifBlank { WearGps193.scope(this).optString("workoutId") }
            if(requested!=scoped)return START_NOT_STICKY
            workoutId=requested
            try{WearGps193.arm(this,workoutId,false);finish(false,"stopped")}catch(_:Exception){finish(true,"storage")};return START_NOT_STICKY
        }
        val current=WorkoutSnapshotStore.load(this)
        if(intent==null||current==null||current.workoutId!=intent.getStringExtra("workoutId")||!WearGps193.armed(this,current.workoutId)||!owned(current)) {
            if(workoutId.isEmpty()) { promoteBeforeRefusal();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf() }
            return START_NOT_STICKY
        }
        workoutId=current.workoutId;sourceNode=intent.getStringExtra("sourceNode").orEmpty();targetNode=intent.getStringExtra("targetNode").orEmpty()
        if(!GpsRoutePacket193.id(sourceNode)||!GpsRoutePacket193.id(targetNode)||sourceNode==targetNode) { promoteBeforeRefusal();finish(true,"unavailable");return START_NOT_STICKY }
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) { promoteBeforeRefusal();finish(true,"permission");return START_NOT_STICKY }
        try {
            promote()
            if(manager?.allProviders?.contains(LocationManager.GPS_PROVIDER)!=true) { finish(true,"unavailable");return START_NOT_STICKY }
            if(!locationAvailable()) { finish(true,"locationOff");return START_NOT_STICKY }
            if(binding==null&&sampler==null)WearGps193.recover(this,true)
            totalPoints=WearGps193.status(this,workoutId).optInt("points")
            stopping=false
            callbacks.startPolling(::reconcile)
        }catch(_:SecurityException){finish(true,"permission")}catch(_:Exception){finish(true,"storage")}
        return START_NOT_STICKY
    }
    private fun promote() {
        val notice=notification()
        if(Build.VERSION.SDK_INT>=34)startForeground(193,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)else startForeground(193,notice)
        foregroundStarted=true
    }
    /** startForegroundService obliges a fresh service to become foreground once, even when it then refuses the start. From API 34
     *  the location-typed promotion needs the location permission, so without it that refusal stops as before. */
    private fun promoteBeforeRefusal() {
        if(foregroundStarted||(Build.VERSION.SDK_INT>=34&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED))return
        try{promote()}catch(_:Exception){}
    }
    private fun owned(w: WearWorkout)=WearGps193.owns(w)
    private fun locationAvailable()=manager?.isLocationEnabled==true&&manager?.isProviderEnabled(LocationManager.GPS_PROVIDER)==true
    private fun eligible(w: WearWorkout): Boolean {
        if(!WearGps193.distance(w.exercise)||w.currentSet==null||w.currentSet!!.done)return false
        val a=w.automation;return a?.enabled!=true||!a.paused&&a.phase !in listOf("rest","complete")
    }
    private fun matchesHandoff(workout: WearWorkout): Boolean {
        val handoff = workout.handoff193?.let(::JSONObject) ?: return workout.ownerEpoch193 == 0L
        return handoff.optString("target") == "watch" && handoff.optString("state") == "committed" &&
            handoff.optString("targetNode") == sourceNode && handoff.optString("sourceNode") == targetNode
    }
    private fun bindingFor(workout: WearWorkout) = Binding(
        workout.workoutId, workout.ownerEpoch193, requireNotNull(workout.exercise).id,
        requireNotNull(workout.currentSet).setId, sourceNode, targetNode
    )
    private fun reconcile() {
        try {
            val current=WorkoutSnapshotStore.load(this)
            if(current==null||current.workoutId!=workoutId||!owned(current)||!WearGps193.armed(this,workoutId)) { finish(false,"paused");return }
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) { finish(true,"permission");return }
            if(!locationAvailable()) { finish(true,"locationOff");return }
            if(!eligible(current)) { stopLocations();close(false);WearGps193.update(this,workoutId,"paused",totalPoints);return }
            if (!matchesHandoff(current)) { finish(true,"unavailable");return }
            val exercise=current.exercise!!;val set=current.currentSet!!
            val next = bindingFor(current)
            if(next!=binding) {
                stopLocations();close(false)
                val meta=JSONObject().put("routeKey",GpsRoutePacket193.key(workoutId,set.setId)).put("workoutId",workoutId).put("exerciseId",exercise.id).put("setId",set.setId)
                    .put("sourceNode",sourceNode).put("targetNode",targetNode).put("ownerEpoch193",current.ownerEpoch193)
                if(WearGps193.spool(this).revoked(meta.getString("routeKey"))) { finish(false,"deleted");return }
                WearGps193.spool(this).begin(meta,WearGps193.queue(this));binding=next
                if (lapTarget != next) {
                    lapTarget = next
                    autoPause = false
                    laps = com.repforge.shared.KilometerLaps()
                    priorMeters = 0.0
                    activeMs = 0L
                    lastLap.value = null
                }
                motion = com.repforge.shared.MotionPause()
                publishMotion()
                sampler=GpsRouteSampler193 { point -> WearGps193.spool(this).append(point,WearGps193.queue(this)) }
                WearGps193.update(this,workoutId,"acquiring",totalPoints)
            }
            if (!listening) {
                val listener = callbacks.bind(::recordFix) { finish(true, "locationOff") }
                manager!!.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, if (autoPause) 0f else 3f, callbacks, listener)
                listening = true
            }
        }catch(_:SecurityException){finish(true,"permission")}catch(_:Exception){finish(true,"storage")}
    }
    private fun recordFix(location: Location) {
        if(stopping||!listening)return
        try {
            if (!WearGps193.armed(this, workoutId) ||
                checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                !locationAvailable()) {
                reconcile()
                return
            }
            val current=WorkoutSnapshotStore.load(this) ?: return
            if (current.workoutId != workoutId || !owned(current) || !eligible(current) ||
                !matchesHandoff(current) || bindingFor(current) != binding) {
                reconcile()
                return
            }
            val mock=if(Build.VERSION.SDK_INT>=31)location.isMock else location.isFromMockProvider
            val elapsed=location.elapsedRealtimeNanos/1000000L;val age=SystemClock.elapsedRealtime()-elapsed
            val rejection=when {mock->"mock";location.provider!=LocationManager.GPS_PROVIDER->"provider";!location.hasAccuracy()->"accuracy";age !in 0..15000->"stale";else->""}
            if(rejection.isNotEmpty()) { WearGps193.received(this,workoutId,rejection);sampler?.breakSegment();return }
            WearGps193.received(this,workoutId,"filtered")
            val capture = sampler ?: return
            val speed = if (location.hasSpeed()) location.speed.toDouble() else Double.NaN
            if (autoPause) {
                val previous = motion.stopped
                val stopped = motion.pauseRoute(capture, elapsed, location.accuracy.toDouble(), speed)
                if (previous != stopped) publishMotion()
                if (stopped) return
            }
            val segment = capture.segmentCount()
            val accepted = capture.add(location.latitude, location.longitude, location.accuracy.toDouble(), elapsed, location.time, speed)
            if (accepted) {
                totalPoints++
                WearGps193.update(this,workoutId,"recording",totalPoints,location.accuracy.toDouble())
                if (segment == capture.segmentCount()) activeMs += elapsed - previousFix
                previousFix = elapsed
                publishMotion()
                if (laps.update(priorMeters + capture.distanceMeters(), activeMs)) {
                    lastLap.value = workoutId to laps.latest
                    if (current.automation?.vibration != false) runCatching {
                        getSystemService(Vibrator::class.java)?.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                }
            }
            else if(sampler?.partial()==true)finish(true,"storage")
        }catch(_:SecurityException){finish(true,"permission")}catch(_:Exception){finish(true,"storage")}
    }
    private fun stopLocations() {
        listening = false
        val previous = callbacks.detach() ?: return
        try { manager?.removeUpdates(previous) }
        catch (_: Exception) { android.util.Log.w("TrainPilotGPS", "Location listener removal failed") }
    }
    private fun close(partial: Boolean) {
        if (instance === this) motionState.value = null
        WearGps193.spool(this).close(partial,WearGps193.queue(this))
        priorMeters += sampler?.distanceMeters() ?: 0.0
        sampler = null
        binding = null
    }
    @Synchronized private fun finish(partial: Boolean,state: String) {
        if(stopping)return;stopping=true;callbacks.stopPolling();stopLocations()
        var result=state;try{close(partial)}catch(_:Exception){result="storage"}
        if(workoutId.isNotBlank())WearGps193.update(this,workoutId,result,totalPoints)
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()
    }
    private fun notification(): Notification {
        val open=PendingIntent.getActivity(this,193,Intent(this,MainActivity::class.java).putExtra("destination","gpsRoute193"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,193,Intent(this,WearGpsRouteService193::class.java).setAction(STOP).putExtra("workoutId",workoutId),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,"gps-route193").setSmallIcon(R.drawable.ic_workout_recording).setContentTitle(WearGpsText193.text("title"))
            .setContentText(WearGpsText193.text("notification")).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause,WearGpsText193.text("stop"),stop).build()).build()
    }
    @Synchronized override fun onDestroy() {
        try {
            if (!stopping) finish(true, "interrupted")
        } finally {
            stopLocations()
            callbacks.close()
            if (instance === this) instance = null
            super.onDestroy()
        }
    }
    internal data class MotionUi(val workout: String, val setId: String, val epoch: Long, val enabled: Boolean,
        val paused: Boolean, val seconds: Long) {
        fun matches(current: WearWorkout?) = current != null && current.workoutId == workout &&
            current.currentSet?.setId == setId && current.ownerEpoch193 == epoch && WearGps193.owns(current)
    }

    companion object {
        internal val motionState = kotlinx.coroutines.flow.MutableStateFlow<MotionUi?>(null)

        internal fun setAutoPause(expected: MotionUi, enabled: Boolean) {
            val service = instance ?: return
            service.callbacks.execute {
                synchronized(service) {
                    val scope = service.binding ?: return@synchronized
                    if (instance !== service || service.stopping || scope.workout != expected.workout ||
                        scope.epoch != expected.epoch || scope.setId != expected.setId || service.autoPause == enabled) return@synchronized
                    service.stopLocations()
                    if (service.motion.stopped) service.sampler?.breakSegment()
                    service.motion = com.repforge.shared.MotionPause()
                    service.autoPause = enabled
                    service.reconcile()
                    service.publishMotion()
                }
            }
        }

        internal val lastLap = kotlinx.coroutines.flow.MutableStateFlow<Pair<String, String>?>(null)
        const val STOP="com.repforge.app.wear.STOP_ROUTE193"
        @Volatile private var instance: WearGpsRouteService193?=null
        fun active(workoutId: String)=instance?.let { it.workoutId==workoutId&&!it.stopping }==true
        fun freeze(context: Context) {
            val live=instance
            if(live!=null)live.finish(false,"paused")
            else WearGps193.spool(context).close(true,WearGps193.queue(context))
        }
        fun start(context: Context,workout: WearWorkout,sourceNode: String,targetNode: String) {
            if(active(workout.workoutId))return
            context.startForegroundService(Intent(context,WearGpsRouteService193::class.java).putExtra("workoutId",workout.workoutId).putExtra("sourceNode",sourceNode).putExtra("targetNode",targetNode))
        }
    }
}


// Keep the listener active so movement can resume GPS. Manual workout pauses still win.
internal fun com.repforge.shared.MotionPause.pauseRoute(
    capture: GpsRouteSampler193, elapsed: Long, accuracy: Double, speed: Double
): Boolean {
    val previous = stopped
    val paused = sample(elapsed, accuracy, speed)
    if (previous != paused) capture.breakSegment()
    return paused
}
