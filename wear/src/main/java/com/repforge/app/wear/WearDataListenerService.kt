package com.repforge.app.wear

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.google.android.gms.wearable.MessageEvent

class WearDataListenerService : WearableListenerService() {
    override fun onPeerConnected(peer: com.google.android.gms.wearable.Node) {
        WearGps193.recover(this,!WearGpsRouteService193.active(WearGps193.scope(this).optString("workoutId")))
        WearWatchControls367.recover(this)
        WearOwnership193.recover(this)
        WearUndo188.recover(this)
        WearCommandOutbox.flush(this,true)
    }
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == com.repforge.shared.WatchDeviceInfo.REQUEST) {
            WearDeviceInfo.reply(this, event.sourceNodeId, event.data)
            return
        }

        if(event.path==com.repforge.shared.WearMeasurementRequest351.PATH) {
            val request=com.repforge.shared.WearMeasurementRequest351.parse(event.data)
            val source=event.sourceNodeId
            if(request!=null)android.os.Handler(android.os.Looper.getMainLooper()).post {
                WearBackgroundMeasurement.receive(applicationContext,source,request)
            }
            return
        }
        if(event.path!=WearWorkoutHandoff.REPLY || event.data.size>100000)return
        if(WearWorkoutHandoff.accept(this,event.sourceNodeId,event.data.toString(Charsets.UTF_8)))WearSurfaces.refresh(this)
    }
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val item = event.dataItem
            if(item.uri.path?.startsWith(com.repforge.shared.WorkoutContinuation.PATH_PREFIX)==true) {
                try { WearWorkoutContinuation.receive(this,DataMapItem.fromDataItem(item).dataMap.getString("command"),item.uri.host) }
                catch(_:Exception) { /* The owner's durable resume intent remains recoverable after a failed callback. */ }
                finally { com.google.android.gms.wearable.Wearable.getDataClient(this).deleteDataItems(item.uri) }
                continue
            }
            if(com.repforge.shared.OwnershipTransport193.receive(this,item) { message,origin,local ->
                WearOwnership193.receive(this,message,origin,local)
            })continue
            if(item.uri.path?.startsWith(WearCommandOutbox.RECEIPT_PREFIX)==true) {
                if(WearCommandOutbox.acceptReceipt(this,item.uri.path,DataMapItem.fromDataItem(item).dataMap.getString("receipt"),item.uri.host))
                    com.google.android.gms.wearable.Wearable.getDataClient(this).deleteDataItems(item.uri)
                continue
            }
            if(item.uri.path?.startsWith("/trainpilot/automatic-command/")==true){
                val command=DataMapItem.fromDataItem(item).dataMap.getString("command")
                if(command!=null&&command.length<16000)try { WearAutomaticController.remote(this,org.json.JSONObject(command)) }catch(_:Exception){}
                com.google.android.gms.wearable.Wearable.getDataClient(this).deleteDataItems(item.uri)
                continue
            }
            val data = DataMapItem.fromDataItem(item).dataMap
            val raw = if (item.uri.path == WATCH_HOME_PATH) com.repforge.shared.WatchHomePayload.read(data)
                else data.getString("snapshot")
            when (item.uri.path) {
                ACTIVE_WORKOUT_PATH -> {
                    WorkoutSnapshotStore.save(this, raw)
                    val source=item.uri.host
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        WearBackgroundMeasurement.snapshot(applicationContext,source,raw)
                    }
                }
                WearPhoneAutomatic.PATH -> WearPhoneAutomatic.receive(this,DataMapItem.fromDataItem(item).dataMap.getString("automatic"))
                WATCH_HOME_PATH -> WatchHomeStore.save(this, raw, DataMapItem.fromDataItem(item).dataMap.getLong("publishedAt"),item.uri.host)
            }
            WearCommandOutbox.flush(this)
            WearPhoneAutomatic.applyCached(this)
            WearHealthService.syncPause(this)
            val recordingId = WearHealthStore.active(this)
            if(recordingId.isNotBlank() && WorkoutSnapshotStore.load(this)?.workoutId != recordingId)WearHealthService.stop(this)
            WearSurfaces.refresh(this,true)
        }
    }

    companion object {
        const val ACTIVE_WORKOUT_PATH = "/trainpilot/active-workout"
        const val WATCH_HOME_PATH = "/trainpilot/watch-home"
        const val COMMAND_PATH_PREFIX = "/trainpilot/workout-command/"
    }
}
