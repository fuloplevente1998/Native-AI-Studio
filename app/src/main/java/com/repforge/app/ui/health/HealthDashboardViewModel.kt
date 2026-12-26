package com.repforge.app.ui.health

import android.app.Application
import android.app.Activity
import android.os.SystemClock
import java.lang.ref.WeakReference
import com.repforge.app.NativeDataReplacement
import com.repforge.app.NativeHealthSync
import com.repforge.app.NativeHealthRefresh
import com.repforge.app.NativeHealthProviderBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.repforge.app.BleDiscoveryRepository
import com.repforge.app.BleDiscoveryUiState
import com.repforge.app.HealthBackgroundJob
import com.repforge.app.HealthBackgroundService
import com.repforge.app.HealthConnectRepository
import com.repforge.app.HealthJournalStore
import com.repforge.app.SamsungHealthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.roundToInt

data class HealthMetricItemUiModel(
    val key: String,
    val label: String,
    val valueText: String,
    val unit: String,
    val sourceText: String,
    val isAvailable: Boolean
)

data class HealthDashboardUiState(
    val activeTab: String = "journal", // "journal" | "ble"
    val provider: String = "health_connect", // "health_connect" | "samsung_health"
    val dailySourcePreference: String = "auto", // "auto" | "priority" | specific origin
    val dailySourceOptions: List<String> = emptyList(),
    val logWatchSteps: Boolean = false,
    val bleBackground: Boolean = false,
    val hcBackground: Boolean = false,
    val autoOnOpen: Boolean = true,
    val autoOnOpenSaving: Boolean = false,
    val autoOnOpenSaveFailed: Boolean = false,
    val healthRefreshing: Boolean = false,
    val syncCompleted: Int = 0,
    val syncTotal: Int = 0,
    val syncPages: Int = 0,
    val syncStage: String = "",
    val syncFailed: Boolean = false,
    val syncPartial: Boolean = false,
    val syncCancelled: Boolean = false,
    val syncRetryFull: Boolean = false,
    val hcBackgroundBlock: BackgroundBlock = BackgroundBlock.UNSUPPORTED,
    val bleBackgroundBlock: BackgroundBlock = BackgroundBlock.WATCH_NOT_READY,
    val hcBackgroundScheduled: Boolean = false,
    val bleBackgroundRunning: Boolean = false,
    val backgroundSaving: Boolean = false,
    val backgroundWriteFailed: Boolean = false,
    val metrics: List<HealthMetricItemUiModel> = emptyList(),
    val sleepSessionsSummaryText: String = "—",
    val lastSyncAt: String = "—",
    val lastSyncByProvider: Map<String, String> = emptyMap(),
    val refreshRevision: Long = 0L,
    val lastReadAt: String = "—",
    val samsungGrantedCount: Int = -1,
    val syncOutcome: String = "NONE",
    val syncMessage: String = "",
    val providerReadDetails: String = "",
    val bleState: BleDiscoveryUiState = BleDiscoveryUiState(),
    val hcSupported: Boolean = false,
    val hcGranted: Boolean = false,
    val samsungInstalled: Boolean = false,
    val samsungAvailable: Boolean = false,
    val statusMessage: String? = null,
    val language: String = "hu",
    val historyMonth: String = java.time.YearMonth.now().toString(),
    val selectedDay: String = LocalDate.now().toString(),
    val availableDays: List<String> = emptyList(),
    val historyChannel: String = "journal",
    val historyLoading: Boolean = false,
    val historyError: Boolean = false,
    val historyPartial: Boolean = false,
    val sourceSaving: Boolean = false,
    val sourceSaveFailed: Boolean = false
)

class HealthDashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val healthStore = HealthJournalStore.get(context)
    val bleRepo = BleDiscoveryRepository(context)

    private val _uiState = MutableStateFlow(HealthDashboardUiState())
    val uiState: StateFlow<HealthDashboardUiState> = _uiState.asStateFlow()

    private var historyQuery = NativeHealthQuery()
    private var historyJob: Job? = null
    private val refreshGate = NativeHealthAutoRefreshCoordinator.gate
    private var screenActivity: WeakReference<Activity>? = null
    private var screenVisible = false
    private var screenGeneration = 0L
    private var providerJob: Job? = null
    private var providerJobIsApp = false
    private var appActivity: WeakReference<Activity>? = null
    private var appVisible = false
    private var appGeneration = 0L
    private var appRefreshJob: Job? = null
    private var lastAutoRetryable = false

    /** A single visible-app loop serves every destination, without opening permission UI. */
    fun appVisible(activity: Activity?) {
        if (activity == null || appVisible && appActivity?.get() === activity && appRefreshJob?.isActive == true) return
        appVisible = true
        appActivity = WeakReference(activity)
        appGeneration++
        appRefreshJob?.cancel()
        appRefreshJob = viewModelScope.launch {
            // 2805: returning to the app refreshes at once unless the last automatic read is under 2 minutes old.
            refreshGate.intervalMs = com.repforge.app.NativeSyncSchedule.foregroundMinutes(context) * 60_000L
            var first = refreshGate.autoOlderThan(SystemClock.elapsedRealtime(), com.repforge.app.NativeSyncSchedule.RESUME_MIN_GAP_MS)
            while (isActive && appVisible && appActivity?.get() === activity) {
                var attempt = 0
                do {
                    // Await a canceled blocking SDK read here, so this loop awaits the
                    // actual new flight and observes its retry outcome after re-entry.
                    while (providerJob?.isCompleted == false) providerJob?.join()
                    lastAutoRetryable = false
                    launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.AUTO,
                        allProviders = true, appAuto = true, ignoreAutoInterval = first || attempt > 0)
                    first = false
                    providerJob?.join()
                    val retryDelay = NativeHealthAppRefreshPolicy.retryDelay(attempt, lastAutoRetryable)
                    if (retryDelay == null) break
                    delay(retryDelay)
                    attempt++
                } while (isActive && appVisible && appActivity?.get() === activity)
                val minutes = com.repforge.app.NativeSyncSchedule.foregroundMinutes(context)
                refreshGate.intervalMs = minutes * 60_000L
                val revision = com.repforge.app.NativeSyncSchedule.foregroundRevision.value
                kotlinx.coroutines.withTimeoutOrNull(minutes * 60_000L) {
                    com.repforge.app.NativeSyncSchedule.foregroundRevision.first { it != revision }
                }
                refreshGate.intervalMs = com.repforge.app.NativeSyncSchedule.foregroundMinutes(context) * 60_000L
            }
        }
        refreshBackgroundStatus()
    }

    fun appHidden(activity: Activity?) {
        if (!appVisible || activity != null && appActivity?.get() !== activity) return
        appVisible = false
        appActivity = null
        appGeneration++
        appRefreshJob?.cancel()
        if (providerJobIsApp) { refreshGate.invalidate(); providerJob?.cancel() }
    }

    private var samsungPermissionPending = false
    private var manualSamsungPermissionVisible = false
    private var healthRecordDetailVisible = false

    fun refreshSamsungGrants(activity: Activity?) {
        if (activity == null) return
        if (!com.repforge.app.NativePrivacyControls.enabled(context, com.repforge.app.NativePrivacyControls.SAMSUNG_HEALTH)) {
            _uiState.update { it.copy(samsungGrantedCount = 0) }
            return
        }
        viewModelScope.launch {
            val keys = runCatching { SamsungHealthRepository.readGrantScope(context) {
                check((activity as? androidx.lifecycle.LifecycleOwner)?.lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) == true)
            } }.getOrElse { error ->
                if (error is CancellationException) throw error
                emptySet()
            }
            _uiState.update { it.copy(samsungGrantedCount = keys.size) }
        }
    }

    fun requestSamsungPermissions(activity: Activity?) {
        if (activity == null || _uiState.value.provider != HealthJournalStore.SAMSUNG) return
        refresh(activity, requestSamsungPermission = true)
    }

    fun cancelHealthSync() {
        providerJob?.cancel()
        _uiState.update { it.copy(syncCancelled = true) }
        loadHealthDashboard(allowAutoRefresh = false)
    }

    fun syncHealth(activity: Activity?, full: Boolean = false) {
        if (activity == null) { _uiState.update { it.copy(syncFailed = true, syncOutcome = "FAILED", syncMessage = com.repforge.app.HealthSyncText.visibleScreenRequired(it.language)) }; return }
        if (activity != null) {
            _uiState.update { it.copy(syncRetryFull = full) }
            launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.MANUAL,
                requestSamsungPermission = _uiState.value.provider == HealthJournalStore.SAMSUNG, fullSync = full)
        }
    }

    /** Manual page actions refresh all readable channels without changing the display source. */
    fun syncAllHealth(activity: Activity?, full: Boolean = false) {
        if (activity == null) {
            _uiState.update { it.copy(syncFailed = true, syncOutcome = "FAILED",
                syncMessage = com.repforge.app.HealthSyncText.visibleScreenRequired(it.language)) }
            return
        }
        _uiState.update { it.copy(syncRetryFull = full) }
        launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.MANUAL,
            requestSamsungPermission = true, fullSync = full, allProviders = true)
    }

    /** Home is not the journal screen. Use the same single app-visible flight and
     * admission/lease checks, without forcing a history navigation or permission dialog.
     */
    fun syncTodayFromHome(activity: Activity?) {
        if (activity == null || !appVisible || appActivity?.get() !== activity ||
            samsungPermissionPending || manualSamsungPermissionVisible) {
            _uiState.update { it.copy(syncFailed = true, syncPartial = false, syncOutcome = "BLOCKED",
                syncMessage = com.repforge.app.HealthSyncText.cannotStartNow(it.language)) }
            return
        }
        launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.MANUAL,
            fullSync = false, allProviders = true, appAuto = true)
    }

    fun syncProviderHealth(activity: Activity?, provider: String) {
        if (activity == null || provider !in NativeHealthProviderBatch.providers) return
        launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.MANUAL,
            requestSamsungPermission = provider == HealthJournalStore.SAMSUNG,
            fullSync = false, requestedProvider = provider)
    }

    fun healthRecordDetailChanged(visible: Boolean) {
        if (healthRecordDetailVisible == visible) return
        healthRecordDetailVisible = visible
        invalidateRefresh(preserveAppRefresh = true)
        if (!visible && screenVisible) screenActivity?.get()?.let {
            launchRefresh(it, NativeHealthAutoRefreshGate.Trigger.AUTO)
        }
    }

    private fun invalidateRefresh(preserveAppRefresh: Boolean = false) {
        screenGeneration++
        if (!preserveAppRefresh || !providerJobIsApp) {
            refreshGate.invalidate()
            providerJob?.cancel()
        }
    }

    /** Called from the HEALTH navigation destination's lifecycle (not MainActivity alone). */
    fun healthScreenVisible(activity: Activity?) {
        if (activity == null) return
        if (!screenVisible || screenActivity?.get() !== activity) {
            invalidateRefresh(preserveAppRefresh = true)
            screenVisible = true
            screenActivity = WeakReference(activity)
        }
        if (!_uiState.value.historyLoading && _uiState.value.activeTab == "journal" &&
            !healthRecordDetailVisible && !manualSamsungPermissionVisible) {
            launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.AUTO)
        }
    }

    fun healthScreenHidden(activity: Activity?, force: Boolean = false) {
        if (!screenVisible || (activity != null && screenActivity?.get() !== activity)) return
        // A Samsung permission dialog may STOP the activity. Preserve only this explicitly
        // requested consent; publication itself still requires a RESUMED activity.
        if (!force && manualSamsungPermissionVisible && providerJob?.isActive == true) return
        screenVisible = false
        screenActivity = null
        invalidateRefresh(preserveAppRefresh = true)
    }

    override fun onCleared() {
        appVisible = false
        appRefreshJob?.cancel()
        screenVisible = false
        invalidateRefresh()
        super.onCleared()
    }

    init {
        observeBleState()
        loadHealthDashboard()
    }

    private fun observeBleState() {
        viewModelScope.launch {
            bleRepo.uiState.collect { bleState ->
                _uiState.value = _uiState.value.copy(bleState = bleState)
            }
        }
    }

    fun setTab(tab: String) {
        if (tab != _uiState.value.activeTab) invalidateRefresh()
        _uiState.value = _uiState.value.copy(activeTab = tab)
        if (tab == "ble") bleRepo.refreshStatus()
        else screenActivity?.get()?.let { launchRefresh(it, NativeHealthAutoRefreshGate.Trigger.AUTO) }
        refreshBackgroundStatus()
    }

    fun shiftHistoryMonth(delta: Long) {
        runCatching { historyQuery.shift(delta) }.onSuccess { invalidateRefresh(); historyQuery = it; loadHealthDashboard() }
    }
    fun selectHistoryDay(day: String) {
        val parsed = runCatching { LocalDate.parse(day) }.getOrNull() ?: return
        if (java.time.YearMonth.from(parsed) != historyQuery.month || parsed > LocalDate.now()) return
        invalidateRefresh(); historyQuery = historyQuery.copy(day = parsed); loadHealthDashboard()
    }
    fun historyToday() { invalidateRefresh(); historyQuery = NativeHealthQuery(); loadHealthDashboard() }
    fun selectHistoryChannel(channel: String) {
        runCatching { historyQuery.copy(channel = channel) }.onSuccess { invalidateRefresh(); historyQuery = it; loadHealthDashboard() }
    }
    fun loadHealthDashboard(allowAutoRefresh: Boolean = true) {
        // init also calls this method; query initialization must precede init.
        val query = historyQuery
        historyJob?.cancel()
        _uiState.value = _uiState.value.copy(historyLoading = true, historyError = false, metrics = emptyList(),
            selectedDay = query.day.toString(), historyMonth = query.month.toString(), historyChannel = query.channel,
            availableDays = emptyList(), sleepSessionsSummaryText = "—", historyPartial = false)
        historyJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val access = listOf(HealthConnectRepository.isSupported(context), HealthConnectRepository.anyReadAllowed(context),
                        SamsungHealthRepository.isInstalled(context), SamsungHealthRepository.isSdkAvailable())
                    val background = NativeHealthBackgroundPolicy.snapshot(context, healthStore)
                    com.repforge.app.NativeDataReplacement.mutate(context) {
                        val language = com.repforge.app.data.store.TrainPilotSettingsStore(context).current().language
                        val prefs = healthStore.preferences()
                        val page = NativeHealthHistory(healthStore).load(if (query.channel == "journal")
                            query.copy(channel = prefs.optString("provider", HealthJournalStore.HC)) else query)
                        Triple(
                            Triple(language, prefs, page),
                            access,
                            background to NativeHealthProviderBatch.providers.associateWith { healthStore.nativeSyncLastSuccess(it) }
                        )
                    }
                }
                val (language, prefs, page) = loaded.first
                val access = loaded.second
                val background = loaded.third.first
                val text = com.repforge.app.ui.text.nativeResources(context, language)
                _uiState.value = _uiState.value.copy(language = language, historyLoading = false, historyError = false,
                    availableDays = page.days, metrics = NativeHealthMetrics.parse(context, page.selected, language),
                    historyPartial = page.selected.optBoolean("partial"),
                    provider = prefs.optString("provider", HealthJournalStore.HC),
                    dailySourcePreference = prefs.optString("hcDailySource", "auto"),
                    dailySourceOptions = page.dailyOrigins,
                    logWatchSteps = prefs.optBoolean("logWatchSteps"), bleBackground = prefs.optBoolean("bleBackground"),
                    hcBackground = prefs.optBoolean("hcBackground"),
                    autoOnOpen = prefs.optBoolean("autoOnOpen", true),
                    hcBackgroundBlock = background.health, bleBackgroundBlock = background.ble,
                    hcBackgroundScheduled = background.healthScheduled,
                    bleBackgroundRunning = background.bleRunning,
                    sleepSessionsSummaryText = text.getString(com.repforge.app.R.string.health_history_sleep,
                        page.selected.optJSONArray("sleepSessions")?.length() ?: 0),
                    lastSyncAt = loaded.third.second.getValue(prefs.optString("provider", HealthJournalStore.HC)),
                    lastSyncByProvider = loaded.third.second,
                    lastReadAt = page.selected.optString("readAt", page.selected.optString("syncedAt", "—")),
                    providerReadDetails = if (page.selected.optString("channel") == HealthJournalStore.HC)
                        com.repforge.app.HealthConnectReadDiagnosis.describe(
                            page.selected.optJSONObject("hcReadDiagnosis") ?: JSONObject(), language)
                    else page.selected.optJSONObject("errors")?.let { errors ->
                        errors.keys().asSequence().map { errors.optString(it) }.filter(String::isNotBlank).distinct().joinToString(", ")
                    }.orEmpty(),
                    hcSupported = access[0], hcGranted = access[1], samsungInstalled = access[2], samsungAvailable = access[3])
                // The first visible open can occur while preferences are still loading.
                if (allowAutoRefresh && screenVisible && _uiState.value.activeTab == "journal" && !healthRecordDetailVisible) {
                    screenActivity?.get()?.let { launchRefresh(it, NativeHealthAutoRefreshGate.Trigger.AUTO) }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.value = _uiState.value.copy(historyLoading = false, historyError = true,
                metrics = emptyList(), dailySourceOptions = emptyList())
                refreshBackgroundStatus()
            }
        }
    }

    fun setDailySourcePreference(value: String) {
        val state = _uiState.value
        if (state.sourceSaving || state.historyLoading || state.historyError ||
            (value != "auto" && value != "priority" && value !in state.dailySourceOptions)) return
        invalidateRefresh()
        _uiState.update { it.copy(sourceSaving = true, sourceSaveFailed = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    com.repforge.app.NativeDataReplacement.mutate(context) {
                        healthStore.setPreferences(JSONObject().put("hcDailySource", value))
                    }
                }
                loadHealthDashboard() // Read stored values/dirty state; no implicit SDK or permission request.
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(sourceSaveFailed = true) } }
            finally { _uiState.update { it.copy(sourceSaving = false) } }
        }
    }

    private var providerSelectionJob: Job? = null

    fun setProvider(newProvider: String, activity: Activity? = null) {
        if (newProvider !in NativeHealthProviderBatch.providers) return
        val previousRead = providerJob
        providerSelectionJob?.cancel()
        invalidateRefresh()
        val samsung = newProvider == HealthJournalStore.SAMSUNG &&
            com.repforge.app.NativePrivacyControls.enabled(context, com.repforge.app.NativePrivacyControls.SAMSUNG_HEALTH)
        samsungPermissionPending = samsung
        providerSelectionJob = viewModelScope.launch {
            try {
                val changed = withContext(Dispatchers.IO) {
                    NativeDataReplacement.mutate(context) {
                        val current = healthStore.preferences().optString("provider", HealthJournalStore.HC)
                        if (current != newProvider) healthStore.setPreferences(JSONObject().put("provider", newProvider))
                        current != newProvider
                    }
                }
                historyQuery = historyQuery.copy(channel = newProvider)
                if (changed || _uiState.value.provider != newProvider) {
                    _uiState.update { it.copy(provider = newProvider, metrics = emptyList(), lastSyncAt = "—", lastReadAt = "—",
                        syncOutcome = "NONE", syncMessage = "") }
                }
                loadHealthDashboard(allowAutoRefresh = false)
                if (changed && activity != null) {
                    previousRead?.join()
                    samsungPermissionPending = false
                    if (samsung) refresh(activity, requestSamsungPermission = true)
                    else if (newProvider == HealthJournalStore.HC) syncProviderHealth(activity, newProvider)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                val text = com.repforge.app.ui.text.nativeResources(context, _uiState.value.language)
                _uiState.update { it.copy(statusMessage = text.getString(com.repforge.app.R.string.coach_refresh_failed)) }
                loadHealthDashboard(allowAutoRefresh = false)
            } finally {
                if (currentCoroutineContext().isActive) samsungPermissionPending = false
            }
        }
    }

    fun setAutoOnOpen(enable: Boolean) {
        if (_uiState.value.autoOnOpenSaving) return
        invalidateRefresh()
        _uiState.update { it.copy(autoOnOpenSaving = true, autoOnOpenSaveFailed = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    NativeDataReplacement.mutate(context) {
                        healthStore.setPreferences(JSONObject().put("autoOnOpen", enable))
                    }
                }
                _uiState.update { it.copy(autoOnOpen = enable) }
                if (enable) {
                    appActivity?.get()?.let { appRefreshJob?.cancel(); appVisible(it) }
                        ?: screenActivity?.get()?.let { launchRefresh(it, NativeHealthAutoRefreshGate.Trigger.AUTO) }
                } else appRefreshJob?.cancel()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(autoOnOpenSaveFailed = true) } }
            finally { _uiState.update { it.copy(autoOnOpenSaving = false) } }
        }
    }

    /** 2805: one immediate automatic read after a workout was durably saved (foreground only, no prompts). */
    fun afterWorkoutSaved() {
        val activity = appActivity?.get() ?: return
        if (!appVisible || !_uiState.value.autoOnOpen) return
        viewModelScope.launch {
            while (providerJob?.isCompleted == false) providerJob?.join()
            launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.AUTO, allProviders = true, appAuto = true, ignoreAutoInterval = true)
        }
    }

    /** Manual refresh bypasses the auto timer, but shares the same single in-flight SDK gate. */
    fun refresh(activity: Activity?, requestSamsungPermission: Boolean = false) {
        if (activity != null) launchRefresh(activity, NativeHealthAutoRefreshGate.Trigger.MANUAL, requestSamsungPermission)
    }

    private fun launchRefresh(
        activity: Activity,
        trigger: NativeHealthAutoRefreshGate.Trigger,
        requestSamsungPermission: Boolean = false,
        fullSync: Boolean? = null,
        allProviders: Boolean = false,
        requestedProvider: String? = null,
        appAuto: Boolean = false,
        ignoreAutoInterval: Boolean = false
    ) {
        val requestedSource = requestedProvider ?: _uiState.value.provider
        if (!allProviders && requestedSource in setOf(HealthJournalStore.HC, HealthJournalStore.SAMSUNG)) {
            val feature = if (requestedSource == HealthJournalStore.HC)
                com.repforge.app.NativePrivacyControls.HEALTH_CONNECT
                else com.repforge.app.NativePrivacyControls.SAMSUNG_HEALTH
            if (!com.repforge.app.NativePrivacyControls.enabled(context, feature)) {
                if (trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL)
                    _uiState.update { it.copy(syncFailed = true, syncOutcome = "BLOCKED",
                        syncMessage = com.repforge.app.NativePrivacyControls.disabledMessage(it.language)) }
                return
            }
        }
        if (trigger == NativeHealthAutoRefreshGate.Trigger.AUTO && !appAuto && appVisible) return
        if (appAuto) {
            if (!appVisible || appActivity?.get() !== activity || samsungPermissionPending || manualSamsungPermissionVisible) return
        } else if (!screenVisible || screenActivity?.get() !== activity ||
            _uiState.value.activeTab != "journal" || healthRecordDetailVisible ||
            (trigger == NativeHealthAutoRefreshGate.Trigger.AUTO && samsungPermissionPending)) return
        val previous = providerJob
        if (previous != null && !previous.isCompleted) {
            if (previous.isActive) return // Repeated clicks/app events share the current flight.
            // A canceled blocking SDK read can still be unwinding. Queue the new foreground
            // event behind its completion; never overlap two reads or silently lose re-entry.
            viewModelScope.launch {
                previous.join()
                if (if (appAuto) appVisible && appActivity?.get() === activity else screenVisible && screenActivity?.get() === activity)
                    launchRefresh(activity, trigger, requestSamsungPermission, fullSync, allProviders,
                        requestedProvider, appAuto, ignoreAutoInterval)
            }
            return
        }
        providerJobIsApp = appAuto
        providerJob = viewModelScope.launch {
            var ticket: NativeHealthAutoRefreshGate.Ticket? = null
            try {
                val visibleGeneration = if (appAuto) appGeneration else screenGeneration
                val selected = if (appAuto) LocalDate.now().toString() else historyQuery.day.toString()
                fun sceneCurrent(): Boolean = if (appAuto)
                    appVisible && appActivity?.get() === activity && appGeneration == visibleGeneration
                else screenVisible && screenActivity?.get() === activity && screenGeneration == visibleGeneration &&
                    _uiState.value.activeTab == "journal" && !healthRecordDetailVisible && historyQuery.day.toString() == selected
                // PhoneWorkoutExecution.store is MAIN-ONLY; never call it inside IO/mutate.
                val executionBlock = NativeHealthForegroundAdmission.mainBlockReason(context)
                val executionSafe = executionBlock == null
                var publicationBlock: NativeHealthForegroundAdmission.Block? = null
                var providerAvailability: Map<String, Boolean> = emptyMap()
                var batchContinuation: NativeDataReplacement.Continuation? = null
                var batchSelectedProvider = ""
                val prepared = withContext(Dispatchers.IO) {
                    val hcPermitted = com.repforge.app.NativePrivacyControls.enabled(context,
                        com.repforge.app.NativePrivacyControls.HEALTH_CONNECT) &&
                        HealthConnectRepository.isSupported(context) &&
                        runCatching { HealthConnectRepository.currentlyGrantedReadKeys(context).isNotEmpty() }
                            .getOrElse { if (it is CancellationException) throw it else false }
                    val samsungPermitted = com.repforge.app.NativePrivacyControls.enabled(context,
                        com.repforge.app.NativePrivacyControls.SAMSUNG_HEALTH) &&
                        SamsungHealthRepository.isInstalled(context) && SamsungHealthRepository.isSdkAvailable()
                    providerAvailability = mapOf(HealthJournalStore.HC to hcPermitted, HealthJournalStore.SAMSUNG to samsungPermitted)
                    NativeDataReplacement.mutate(context) {
                        val prefs = healthStore.preferences()
                        batchContinuation = NativeDataReplacement.continuationForCurrentData(context)
                        batchSelectedProvider = prefs.optString("provider", HealthJournalStore.HC)
                        val provider = requestedProvider ?: if (allProviders) HealthJournalStore.HC else batchSelectedProvider
                        val permitted = if (allProviders) hcPermitted || samsungPermitted else when (provider) {
                            HealthJournalStore.HC -> hcPermitted
                            HealthJournalStore.SAMSUNG -> samsungPermitted
                            else -> false
                        }
                        publicationBlock = NativeHealthForegroundAdmission.offMainBlockReason(context)
                        Triple(
                            NativeHealthAutoRefreshGate.Snapshot(provider,
                                if (trigger == NativeHealthAutoRefreshGate.Trigger.AUTO) LocalDate.now().toString()
                                else selected,
                                healthStore.generation(), visibleGeneration),
                            prefs.optBoolean("autoOnOpen", true),
                            permitted && publicationBlock == null
                        )
                    }
                }
                val snapshot = prepared.first
                if (!sceneCurrent()) return@launch
                ticket = refreshGate.begin(trigger, SystemClock.elapsedRealtime(), prepared.second,
                    prepared.third, executionSafe && prepared.third, snapshot, ignoreAutoInterval)
                if (ticket == null) {
                    if (trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL) _uiState.update { it.copy(syncFailed = true, syncOutcome = "BLOCKED",
                        syncMessage = com.repforge.app.HealthSyncText.notStarted(com.repforge.app.NativeWorkoutHealthSource.label(snapshot.provider),
                            NativeHealthForegroundAdmission.combinedBlock(executionBlock, publicationBlock), it.language)) }
                    return@launch
                }
                val activeTicket = ticket!!
                manualSamsungPermissionVisible = trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL &&
                    requestSamsungPermission && (allProviders || snapshot.provider == HealthJournalStore.SAMSUNG)
                val day = if (appAuto || trigger == NativeHealthAutoRefreshGate.Trigger.AUTO) LocalDate.now()
                    else historyQuery.day
                _uiState.update { it.copy(healthRefreshing = true, syncFailed = false, syncPartial = false,
                    syncCancelled = false, syncCompleted = 0, syncTotal = 0, syncPages = 0, syncStage = "PREPARING",
                    syncOutcome = "RUNNING", syncMessage = com.repforge.app.HealthSyncText.running(com.repforge.app.NativeWorkoutHealthSource.label(snapshot.provider), it.language)) }
                val guard = {
                    check(sceneCurrent()) {
                        "Health screen changed while refreshing"
                    }
                    if (!allProviders) com.repforge.app.NativePrivacyControls.requireEnabled(context,
                        if (snapshot.provider == HealthJournalStore.HC) com.repforge.app.NativePrivacyControls.HEALTH_CONNECT
                        else com.repforge.app.NativePrivacyControls.SAMSUNG_HEALTH)
                    checkNotNull(batchContinuation).requireCurrent(context)
                    check(healthStore.generation() == snapshot.datasetGeneration &&
                        healthStore.preferences().optString("provider", HealthJournalStore.HC) == batchSelectedProvider) {
                        "Health batch provider or dataset changed"
                    }
                    // Synchronous guard runs on provider IO threads; main-only execution is
                    // checked by NativeHealthRefresh *before* each protected publication.
                    check(NativeHealthForegroundAdmission.safeOffMain(context)) {
                        NativeHealthForegroundAdmission.offMainBlockReason(context)?.message ?: "Az egészségügyi szinkron állapota megváltozott."
                    }
                    if (trigger == NativeHealthAutoRefreshGate.Trigger.AUTO)
                        check(day == LocalDate.now()) { "Local health day changed while refreshing" }
                    check(refreshGate.isCurrent(activeTicket, snapshot, true, true)) {
                        "Health refresh result is obsolete"
                    }
                    Unit
                }
                // The saved workout is already durable. Prioritize its exact-window read even
                // if the unrelated daily/change-feed read is slow or fails.
                com.repforge.app.WorkoutHealthAutoReconcile.attemptBeforeDaily(
                    sceneCurrent() && day == LocalDate.now() && _uiState.value.autoOnOpen) {
                    com.repforge.app.WorkoutHealthAutoReconcile.recent(context, activity,
                        providerAvailability.filterValues { it }.keys, guard)
                }
                // The history query is never replaced by sync output. Manual historical reads remain callable.
                val result = if (allProviders) {
                    val report = NativeHealthProviderBatch.run(
                        available = { providerAvailability[it] == true }, guard = guard,
                        includeSamsung = com.repforge.app.NativePrivacyControls.enabled(context,
                            com.repforge.app.NativePrivacyControls.SAMSUNG_HEALTH)
                    ) { source ->
                        _uiState.update { it.copy(syncMessage = com.repforge.app.HealthSyncText.running(com.repforge.app.NativeWorkoutHealthSource.label(source), it.language)) }
                        NativeHealthRefresh.sync(context, activity, fullSync == true,
                            requestSamsungPermission = requestSamsungPermission && trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL && source == HealthJournalStore.SAMSUNG,
                            progress = { value -> _uiState.update { it.copy(syncStage = value.stage.name,
                                syncCompleted = value.completed, syncTotal = value.total, syncPages = value.pages,
                                refreshRevision = it.refreshRevision + if (value.publishedDay == LocalDate.now()) 1L else 0L) } },
                            onPermissionFinished = { manualSamsungPermissionVisible = false },
                            requireScreenGuard = guard, providerOverride = source)
                    }
                    lastAutoRetryable = appAuto && report.retryable
                    Result.success(report.json(_uiState.value.language))
                } else if (trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL && fullSync == null && day < LocalDate.now()) {
                    NativeHealthRefresh.readDay(context, activity, day, requestSamsungPermission, guard)
                } else NativeHealthRefresh.sync(context, activity, fullSync == true,
                    requestSamsungPermission && trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL,
                    progress = { value ->
                        _uiState.update { it.copy(syncStage = value.stage.name, syncCompleted = value.completed,
                            syncTotal = value.total, syncPages = value.pages,
                            refreshRevision = it.refreshRevision + if (value.publishedDay == LocalDate.now()) 1L else 0L) }
                    }, onPermissionFinished = { manualSamsungPermissionVisible = false }, requireScreenGuard = guard,
                    providerOverride = requestedProvider)
                val failed = result.isFailure || result.getOrNull()?.optBoolean("failed") == true
                val partial = !failed && result.getOrNull()?.optBoolean("partial") == true
                val failure = result.exceptionOrNull()
                val providerLabel = com.repforge.app.NativeWorkoutHealthSource.label(snapshot.provider)
                val detail = failure?.let {
                    com.repforge.app.HealthConnectSyncRecovery.failureMessage(it, _uiState.value.language)
                }
                _uiState.update { it.copy(syncFailed = failed, syncPartial = partial,
                    syncOutcome = if (failed) "FAILED" else if (partial) "PARTIAL" else "SUCCESS",
                    syncMessage = if (allProviders && result.isSuccess) result.getOrThrow().getString("message")
                        else if (failure != null) com.repforge.app.HealthSyncText.failed(providerLabel, detail.orEmpty(), it.language)
                        else if (partial) com.repforge.app.HealthSyncText.partial(providerLabel, it.language)
                        else if ((result.getOrNull()?.optInt("pendingDays") ?: 0) > 0) "$providerLabel: " + com.repforge.app.HealthSyncText.olderDaysPending(it.language)
                        else if (result.getOrNull()?.optBoolean("changeTrackingUnavailable") == true) "$providerLabel: " + com.repforge.app.HealthConnectSyncRecovery.limitedMessage(it.language)
                        else com.repforge.app.HealthSyncText.succeeded(providerLabel, it.language)) }
                if (sceneCurrent()) {
                    if (trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL) {
                        val text = com.repforge.app.ui.text.nativeResources(context, _uiState.value.language)
                        _uiState.update { it.copy(statusMessage = text.getString(if (!failed && !partial)
                            com.repforge.app.R.string.health_read_completed else com.repforge.app.R.string.coach_refresh_failed)) }
                    }
                    refreshSamsungGrants(activity)
                    loadHealthDashboard(allowAutoRefresh = false) // Durable partial days remain visible; history selection/source/filter are retained.
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                _uiState.update { it.copy(syncFailed = true, syncOutcome = "FAILED", syncMessage = "${com.repforge.app.NativeWorkoutHealthSource.label(it.provider)}: ${com.repforge.app.HealthConnectSyncRecovery.failureMessage(failure, it.language)}") }
                if (trigger == NativeHealthAutoRefreshGate.Trigger.MANUAL && screenVisible) {
                    val text = com.repforge.app.ui.text.nativeResources(context, _uiState.value.language)
                    _uiState.update { it.copy(statusMessage = text.getString(com.repforge.app.R.string.coach_refresh_failed)) }
                }
            } finally {
                manualSamsungPermissionVisible = false
                ticket?.let { refreshGate.finish(it) }
                _uiState.update { it.copy(healthRefreshing = false, refreshRevision = it.refreshRevision + 1L) }
            }
        }
    }

    /** Refresh system permission/job status independently from the potentially large journal query. */
    fun refreshBackgroundStatus() {
        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    NativeHealthBackgroundPolicy.snapshot(context, healthStore)
                }
                _uiState.update { it.copy(hcBackgroundBlock = snapshot.health,
                    bleBackgroundBlock = snapshot.ble, hcBackgroundScheduled = snapshot.healthScheduled,
                    bleBackgroundRunning = snapshot.bleRunning) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(backgroundWriteFailed = true) } }
        }
    }

    fun toggleBleBackground(enable: Boolean) {
        if (_uiState.value.backgroundSaving) return
        _uiState.update { it.copy(backgroundSaving = true, backgroundWriteFailed = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    com.repforge.app.NativeDataReplacement.mutate(context) {
                        if (enable && NativeHealthBackgroundPolicy.snapshot(context, healthStore).ble != BackgroundBlock.READY)
                            throw IllegalStateException("BLE background prerequisites missing")
                        val previous = healthStore.preferences()
                        val oldBg = previous.optBoolean("bleBackground")
                        val oldSteps = previous.optBoolean("logWatchSteps")
                        healthStore.setPreferences(JSONObject().put("bleBackground", enable).put("logWatchSteps", enable))
                        try {
                            if (enable) {
                                check(HealthBackgroundService.resume(context)) { "BLE service could not start" }
                            } else HealthBackgroundService.stop(context)
                        } catch (failure: Exception) {
                            healthStore.setPreferences(JSONObject().put("bleBackground", oldBg).put("logWatchSteps", oldSteps))
                            throw failure
                        }
                    }
                }
                loadHealthDashboard()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(backgroundWriteFailed = true) } }
            finally {
                _uiState.update { it.copy(backgroundSaving = false) }
                refreshBackgroundStatus()
            }
        }
    }

    fun toggleHcBackground(enable: Boolean) {
        if (_uiState.value.backgroundSaving) return
        _uiState.update { it.copy(backgroundSaving = true, backgroundWriteFailed = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    com.repforge.app.NativeDataReplacement.mutate(context) {
                        if (enable && NativeHealthBackgroundPolicy.snapshot(context, healthStore).health != BackgroundBlock.READY)
                            throw IllegalStateException("Health Connect background prerequisites missing")
                        val previous = healthStore.preferences().optBoolean("hcBackground")
                        healthStore.setPreferences(JSONObject().put("hcBackground", enable))
                        try { HealthBackgroundJob.schedule(context) }
                        catch (failure: Exception) {
                            healthStore.setPreferences(JSONObject().put("hcBackground", previous))
                            try { HealthBackgroundJob.schedule(context) } catch (_: Exception) {}
                            throw failure
                        }
                    }
                }
                loadHealthDashboard()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(backgroundWriteFailed = true) } }
            finally {
                _uiState.update { it.copy(backgroundSaving = false) }
                refreshBackgroundStatus()
            }
        }
    }
}
