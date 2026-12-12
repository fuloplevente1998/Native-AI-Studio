package com.example.ui.viewmodel

import com.repforge.app.NativeDataReplacement
import com.repforge.app.NativeTrainingProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.update
import org.json.JSONObject

/**
 * Saves only `gear` and `location` of the training profile ("Az eszközeim"). Every other
 * profile field and unknown future key is preserved; the profile is re-read and edited under
 * the data-replacement lease, so a concurrent profile edit is never overwritten blindly.
 */
internal fun TrainPilotViewModel.saveMyEquipment(location: String, gearLabels: List<String>,
    onResult: ((Boolean) -> Unit)? = null) {
    val store = nativeSettingsStore
    val context = nativeContext
    val scope = nativeScope
    if (store == null || context == null || scope == null) { onResult?.invoke(false); return }
    // Capture before dispatch: a queued save must never target a newly restored profile.
    val ticket = try { NativeDataReplacement.continuationForCurrentData(context) }
        catch (_: IllegalStateException) { onResult?.invoke(false); return }
    val gear = gearLabels.map(String::trim).filter(String::isNotBlank).distinct()
    scope.launch {
        val saved = try {
            withContext(Dispatchers.IO) {
                NativeDataReplacement.mutate(context) {
                    ticket.requireCurrent(context)
                    val revised = NativeTrainingProfile.edit(JSONObject(store.current().profileJson),
                        buildMap {
                            put("gear", gear.joinToString(","))
                            // Blank = the user never chose a place: do not invent one.
                            if (location.isNotBlank()) put("location", location)
                        })
                    store.saveTrainingProfile(revised)
                }
            }
            ticket.requireCurrent(context)
            true
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { false }
        if (saved) _uiState.update {
            it.copy(userSelectedEquipmentHu = gear.joinToString(", "),
                userWorkoutLocationHu = location.ifBlank { it.userWorkoutLocationHu },
                userGearConfigured = gear.isNotEmpty())
        } else _uiState.update {
            it.copy(statusBannerMessage = tr("A felszerelés nem menthető.", "Equipment could not be saved.",
                "Die Ausrüstung konnte nicht gespeichert werden.", "Echipamentul nu a putut fi salvat.", it.language))
        }
        onResult?.invoke(saved)
    }
}
