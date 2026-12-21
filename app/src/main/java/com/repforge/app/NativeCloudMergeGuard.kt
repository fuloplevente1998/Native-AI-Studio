package com.repforge.app

import android.content.Context
import com.repforge.app.data.db.KeyValueDocumentEntity
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.migration.LegacyWebViewMigrator
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.shared.LegacySyncIdentity18
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject

/** Optimistic recheck after Drive network I/O, using the existing canonical sync representation. */
internal object NativeCloudMergeGuard {
    private val _localInstallRevision = MutableStateFlow(0L)
    val localInstallRevision = _localInstallRevision.asStateFlow()

    fun requireUnchanged(beforeNetwork: JSONObject, current: JSONObject) {
        check(LegacySyncIdentity18.canonical(beforeNetwork) == LegacySyncIdentity18.canonical(current)) {
            "A helyi adatok szinkron közben megváltoztak. Indítsd újra a szinkronizálást; a helyi módosítások megmaradtak."
        }
    }

    /** Accept through the existing recoverable local importer before making a snapshot visible.
     * Failed publication leaves the accepted data durable and the old cloudBase available for retry.
     * Network I/O runs outside the workout/replacement fence; this is not a distributed transaction.
     */
    suspend fun installAndPublish(
        context: Context,
        beforeNetwork: JSONObject,
        merged: JSONObject,
        photos: NativeCloudPhotoStage,
        owner: String,
        publish: suspend (JSONObject) -> Unit
    ): NativeDataReplacement.Continuation {
        require(owner.isNotBlank()) { "Missing verified cloud owner" }
        val app = context.applicationContext
        val db = TrainPilotDatabase.getInstance(app)
        val migrator = LegacyWebViewMigrator(app, db, TrainPilotSettingsStore(app))
        val acceptedJson = merged.toString()
        val continuation = NativeDataReplacement.exclusively(app) {
            requireUnchanged(beforeNetwork, migrator.exportBackupJson(includeHealthJournal = false))
            val localInstall = JSONObject(acceptedJson)
            // Synchronization metadata belongs only to the owner's cloudBase and Drive envelope.
            localInstall.remove(DriveCollectionMerge.META)
            if (!TrainPilotSettingsStore(app).current().healthBackupConsent) {
                // Network data remains health-free; only the local install recovers local caches.
                val local = db.workoutHistoryDao().getAllWorkoutsWithDetails().map { LegacyWebViewMigrator.workoutJson(it) }
                com.repforge.app.data.migration.NativeBackupPrivacy.preserveLocalWorkoutHealth(localInstall, local)
            }
            BackupRestoreManager(app).installCloudMerge(localInstall, photos)
            NativeDataReplacement.continuationAfterReplacement()
        }
        _localInstallRevision.update { it + 1 }
        continuation.requireCurrent(app)
        publish(JSONObject(acceptedJson))
        NativeDataReplacement.mutate(app) {
            continuation.requireCurrent(app)
            db.keyValueDocumentDao().putDocument(
                KeyValueDocumentEntity("cloudBase:$owner", acceptedJson, System.currentTimeMillis()))
        }
        return continuation
    }
}
