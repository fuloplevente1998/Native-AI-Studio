package com.repforge.app

import com.repforge.app.localization.I18nOverlay
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.example.ui.components.CustomThemeAccess
import com.example.ui.components.LocalCustomThemeAccess
import com.example.ui.components.GlassThemeAccess
import com.example.ui.components.LocalGlassThemeAccess
import com.example.ui.theme.withGlassClarity
import com.example.ui.theme.LocalGlassOpticsEnabled
import com.example.ui.theme.GlassSceneHost
import com.example.ui.theme.glassOpticsEnabledFor
import com.example.ui.theme.isCustomThemeKey
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.migration.LegacyWebViewMigrator
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.app.ui.theme.TrainPilotTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

import androidx.activity.viewModels
import com.example.TrainPilotAppRoot
import com.example.model.MainTab
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.syncNativeSettings
import com.example.ui.viewmodel.navigateToSubScreen
import com.example.ui.viewmodel.selectTab
import com.example.ui.viewmodel.requestFinishWorkout

class MainActivity : ComponentActivity() {
    private lateinit var startupScreen: StartupScreen
    private lateinit var settingsStore: TrainPilotSettingsStore
    private lateinit var database: TrainPilotDatabase
    private lateinit var migrator: LegacyWebViewMigrator
    private val viewModel: TrainPilotViewModel by viewModels()
    private var recoveryNeeded by mutableStateOf(false)
    private var recoveryBusy by mutableStateOf(false)
    private var recoveryError by mutableStateOf(false)
    private var recoveryErrorDetails by mutableStateOf<String?>(null)
    private var migrationReady by mutableStateOf(false)
    private var migrationFailure by mutableStateOf(false)
    private var migrationJob: Job? = null
    private var widgetOpenPending by mutableStateOf(false)
    private var finishRequestPending by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == WorkoutHomeWidget.OPEN_WORKOUT) widgetOpenPending = true
        if (WorkoutNotificationActions.isFinishRequest(intent)) finishRequestPending = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(WorkoutHomeWidget.OPEN_WORKOUT, widgetOpenPending)
    }

    override fun onStop() {
        viewModel.onAppBackground()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        startupScreen = StartupScreen.install(this, restored = savedInstanceState != null)
        super.onCreate(savedInstanceState)
        widgetOpenPending = savedInstanceState?.getBoolean(WorkoutHomeWidget.OPEN_WORKOUT)
            ?: (intent.action == WorkoutHomeWidget.OPEN_WORKOUT)
        finishRequestPending = savedInstanceState == null && WorkoutNotificationActions.isFinishRequest(intent)
        WorkoutWidgetUpdates.refresh(applicationContext)
        // Establish transparent edge-to-edge bars before the selected palette is loaded.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        settingsStore = TrainPilotSettingsStore(this)
        database = TrainPilotDatabase.getInstance(this)
        migrator = LegacyWebViewMigrator(this, database, settingsStore)

        viewModel.bindNativeEnvironment(
            context = applicationContext,
            settingsStore = settingsStore,
            database = database,
            scope = lifecycleScope
        )

        recoveryNeeded = NativeDataReplacement.blocked(this) || NativeReplacementJournal(this).exists() || PhoneWorkoutExecution.store(this).restoreBlocked()
        startMigration()

        setContent {
            val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.repforge.app.data.store.TrainPilotUserSettings()
            )

            LaunchedEffect(settings.language, settings.languageAuto, settings.themeKey, settings.restSeconds, settings.soundEnabled, settings.vibrationEnabled) {
                viewModel.syncNativeSettings(
                    languageCode = settings.language,
                    themeKey = settings.themeKey,
                    restSec = settings.restSeconds,
                    sound = settings.soundEnabled,
                    vibration = settings.vibrationEnabled,
                    languageAuto = settings.languageAuto
                )
            }

            // FIXES 205: an extra language (es, fr, …) loads its table; a built-in language clears it.
            LaunchedEffect(settings.languageCode) {
                com.repforge.app.localization.I18nOverlay.select(applicationContext,
                    settings.languageCode.takeIf { it !in com.repforge.app.localization.AppLanguageOptions.BUILT_IN })
            }

            // FIXES 204: every app-side language change (selector, onboarding, restore) reaches the system menu.
            LaunchedEffect(settings.language, settings.languageAuto, settings.languageCode) {
                com.repforge.app.data.store.SystemAppLocaleSync.reconcile(applicationContext, settingsStore)
            }

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var glassPreview by remember { mutableStateOf<Int?>(null) }
            var glassWriteJob by remember { mutableStateOf<Job?>(null) }
            val clarity = glassPreview ?: settings.glassClarity
            LaunchedEffect(settings.glassClarity, glassPreview) {
                if (glassPreview == settings.glassClarity && glassWriteJob?.isActive != true) glassPreview = null
            }
            val glassAccess = GlassThemeAccess(clarity,
                preview = { glassPreview = it },
                commit = { value ->
                    val ticket = runCatching { NativeDataReplacement.continuationForCurrentData(applicationContext) }.getOrNull()
                    if (ticket != null) {
                        val previous = glassWriteJob
                        previous?.cancel()
                        glassWriteJob = lifecycleScope.launch {
                            try {
                                previous?.join()
                                withContext(Dispatchers.IO) { settingsStore.setGlassClarityForDataset(value, ticket) }
                                if (glassPreview == value) glassPreview = null
                            } catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { if (glassPreview == value) glassPreview = null }
                        }
                    } else glassPreview = null
                })
            val currentPalette = if (isCustomThemeKey(settings.themeKey)) {
                remember(settings.themeKey, settings.customThemesJson) { settings.resolvedThemePalette() }
            } else remember(uiState.selectedPaletteId, clarity) {
                TrainPilotPalettes.getById(uiState.selectedPaletteId).withGlassClarity(clarity)
            }
            val customThemeAccess = remember(settings.themeKey, settings.customThemesJson) {
                CustomThemeAccess(settings.customThemes(), settings.themeKey,
                    save = { definition ->
                        val ticket = NativeDataReplacement.continuationForCurrentData(applicationContext)
                        withContext(Dispatchers.IO) { settingsStore.saveCustomThemeForDataset(definition, ticket) }
                    },
                    apply = { key ->
                        val ticket = NativeDataReplacement.continuationForCurrentData(applicationContext)
                        withContext(Dispatchers.IO) { settingsStore.applyCustomThemeForDataset(key, ticket) }
                    },
                    delete = { key ->
                        val ticket = NativeDataReplacement.continuationForCurrentData(applicationContext)
                        withContext(Dispatchers.IO) { settingsStore.deleteCustomThemeForDataset(key, ticket) }
                    })
            }
            SideEffect { PaletteSystemBars.apply(window, currentPalette) }

            // FIXES 209 (#601): no key() rebuild on overlay-language change. The whole UI tree used to be
            // discarded and recomposed from scratch (visible flash, scroll/remember state lost). Texts now
            // swap in place: I18nOverlay.en() reads snapshot state, the per-code strings instance changes,
            // and the few remembered texts are keyed on the overlay code where they are computed.
            com.example.ui.theme.TrainPilotTheme(
                palette = currentPalette,
                fontScaleMultiplier = uiState.fontScaleMultiplier
            ) {
                if (recoveryNeeded) {
                    LaunchedEffect(Unit) { startupScreen.markNativeReady() }
                    com.repforge.app.ui.settings.ReplacementRecoveryPanel(
                        settings.language,
                        recoveryBusy,
                        recoveryError,
                        onResume = { recoverReplacement() },
                        onJson = { recoverReplacement(it, false) },
                        onZip = { recoverReplacement(it, true) },
                        errorDetails = recoveryErrorDetails
                    )
                } else if (migrationReady) {
                    LaunchedEffect(Unit) {
                        startupScreen.markNativeReady()
                    }
                    CompositionLocalProvider(LocalCustomThemeAccess provides customThemeAccess, LocalGlassThemeAccess provides glassAccess,
                        LocalGlassOpticsEnabled provides glassOpticsEnabledFor(uiState)) {
                        // FIXES 189: the own-background-image feature is gone; a photo saved earlier stays stored (no deletion,
                        // backups keep it) but is no longer drawn, so the scene is always the living backdrop.
                        GlassSceneHost("", { null }) {
                            com.repforge.app.ui.onboarding.NativeFirstLaunchGate(viewModel) {
                                LaunchedEffect(widgetOpenPending) {
                                    if (!widgetOpenPending) return@LaunchedEffect
                                    openWorkoutFromWidget()
                                    widgetOpenPending = false
                                }
                                LaunchedEffect(finishRequestPending) {
                                    if (!finishRequestPending) return@LaunchedEffect
                                    // Szüneteltetés nélkül az edzésnézetre, majd a megerősítő lapot kéri; hidegindításnál
                                    // megvárja a futó edzés visszaállítását.
                                    withTimeoutOrNull(5_000L) { viewModel.uiState.first { it.isWorkoutSessionActive } }
                                    openWorkoutFromWidget()
                                    viewModel.requestFinishWorkout()
                                    finishRequestPending = false
                                }
                                TrainPilotAppRoot(viewModel = viewModel)
                            }
                        }
                    }
                } else if (migrationFailure) {
                    LaunchedEffect(Unit) {
                        startupScreen.markNativeReady()
                    }
                    MigrationFailurePanel(
                        language = settings.language,
                        onRetry = { startMigration() }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = when (settings.language) {
                                    "en" -> I18nOverlay.en("Reading legacy data…")
                                    "de" -> "Altdaten werden geladen…"
                                    "ro" -> "Se citesc datele anterioare…"
                                    else -> "Korábbi adatok betöltése…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }
        startupScreen.attach()
    }

    private suspend fun openWorkoutFromWidget() {
        val liveSession = IntervalTimerService.widgetSession.value
        val active = liveSession?.let { session ->
            withTimeoutOrNull(3_000L) {
                viewModel.uiState.first { state ->
                    state.isWorkoutSessionActive && state.activeWorkoutId == session.workoutId &&
                        state.activeWorkoutGeneration == session.generation
                }
            }
        }
        if (active != null && IntervalTimerService.armed(active.activeWorkoutId, active.activeWorkoutGeneration)) {
            viewModel.navigateToSubScreen(active.activeWorkoutSubScreen, MainTab.WORKOUT)
        } else {
            viewModel.selectTab(MainTab.WORKOUT)
        }
    }

    private fun startMigration() {
        if (recoveryNeeded || migrationJob?.isActive == true || migrationReady) return
        migrationFailure = false
        migrationJob = lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { migrator.migrateIfNeeded() }
                viewModel.bindNativeEnvironment(
                    context = applicationContext,
                    settingsStore = settingsStore,
                    database = database,
                    scope = lifecycleScope
                )
                migrationReady = true
                withContext(Dispatchers.IO) {
                    try { HealthBackgroundService.resume(this@MainActivity) } catch (_: Throwable) {}
                    try { HealthBackgroundJob.schedule(this@MainActivity) } catch (_: Throwable) {}
                    try { WearSyncRepository.publishWatchHomeSnapshot(this@MainActivity) } catch (_: Throwable) {}
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (e: Exception) {
                android.util.Log.e("MainActivity", "Startup migration failed", e)
                migrationFailure = true
            }
        }
    }

    private fun recoverReplacement(uri: android.net.Uri? = null, zip: Boolean = false) {
        if (recoveryBusy) return
        recoveryBusy = true
        recoveryError = false
        recoveryErrorDetails = null
        lifecycleScope.launch {
            try {
                val manager = BackupRestoreManager(this@MainActivity)
                val result = when {
                    uri == null -> manager.resumeInterruptedReplacement()
                    zip -> manager.importZipArchiveFromUri(uri, recoverInterrupted = true)
                    else -> manager.importJsonBackupFromUri(uri, recoverInterrupted = true)
                }
                recoveryError = result.isFailure
                recoveryErrorDetails = result.exceptionOrNull()?.localizedMessage
                result.exceptionOrNull()?.let { android.util.Log.e("MainActivity", "Data replacement recovery returned failure", it) }
                if (result.isSuccess) {
                    recoveryNeeded = NativeDataReplacement.blocked(this@MainActivity) ||
                        NativeReplacementJournal(this@MainActivity).exists() ||
                        PhoneWorkoutExecution.store(this@MainActivity).restoreBlocked()
                    if (!recoveryNeeded) startMigration()
                    else {
                        recoveryError = true
                        recoveryErrorDetails = "A művelet befejeződött, de a helyreállítási zárolás még aktív."
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("MainActivity", "Data replacement recovery failed", error)
                recoveryError = true
                recoveryErrorDetails = error.localizedMessage ?: error.javaClass.simpleName
            } finally { recoveryBusy = false }
        }
    }

    override fun onResume() {
        super.onResume()
        PaletteSystemBars.apply(window, TrainPilotPalettes.getById(viewModel.uiState.value.selectedPaletteId))
        // 2776: re-read the stored settings on every return. The live settings collector can start with
        // its default (palette 1) and miss an already stored theme (seen in CI: stored=25, UI=1, RESUMED).
        com.repforge.app.data.store.AppLanguagePreference.refreshSystem() // FIXES 202: phone language may have changed
        lifecycleScope.launch {
            // FIXES 204: a language picked in the Android 13+ system app-language menu is adopted first.
            com.repforge.app.data.store.SystemAppLocaleSync.reconcile(applicationContext, settingsStore)
            val stored = try { withContext(Dispatchers.IO) { settingsStore.current() } }
                catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (_: Exception) { null } ?: return@launch
            viewModel.syncNativeSettings(stored.language, stored.themeKey, stored.restSeconds,
                stored.soundEnabled, stored.vibrationEnabled, stored.languageAuto)
            PaletteSystemBars.apply(window, stored.resolvedThemePalette())
        }
        if (!migrationReady) return
        HealthBackgroundService.stop(this)
        lifecycleScope.launch(Dispatchers.IO) {
            try { HealthJournalStore.get(this@MainActivity).retireWatchUi() } catch (_: Exception) {}
            try { HealthBackgroundJob.schedule(this@MainActivity) } catch (_: Exception) {}
            WearSyncRepository.refreshWatchHomeAsync(this@MainActivity)
        }
    }

    override fun onDestroy() {
        startupScreen.destroy()
        super.onDestroy()
    }
}

@Composable
fun MigrationFailurePanel(
    language: String,
    onRetry: () -> Unit
) {
    val title = when (language) {
        "en" -> I18nOverlay.en("Migration Incomplete")
        "de" -> "Datenmigration fehlgeschlagen"
        "ro" -> "Migrare incompletă"
        else -> "Adatmigrációs hiba"
    }
    val message = when (language) {
        "en" -> I18nOverlay.en("Unable to safely read your legacy workout data. Your records are intact, but migration could not finish. Please retry.")
        "de" -> "Ihre bisherigen Trainingsdaten konnten nicht sicher geladen werden. Die Daten sind intakt. Bitte versuchen Sie es erneut."
        "ro" -> "Nu s-au putut citi în siguranță datele anterioare de antrenament. Înregistrările sunt intacte. Vă rugăm să reîncercați."
        else -> "Nem sikerült a korábbi edzésadatok biztonságos beolvasása. Az adatok nem vesztek el, de a folyamat megszakadt. Kérjük, próbáld újra."
    }
    val retryLabel = when (language) {
        "en" -> I18nOverlay.en("Retry Migration")
        "de" -> "Erneut versuchen"
        "ro" -> "Reîncearcă"
        else -> "Újrapróbálás"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("migration_failure_card"),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = SoftShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("migration_retry_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = retryLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
