package com.repforge.app.ui.onboarding

import com.repforge.app.localization.I18nOverlay
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.ui.components.rememberStudioPermissionRequest
import com.example.ui.screens.*
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.updatePrivacyChoice
import com.example.ui.viewmodel.showBannerMessage
import com.example.ui.viewmodel.refreshAfterCloudSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.repforge.app.HealthBackgroundJob
import com.repforge.app.HealthConnectRepository
import com.repforge.app.NativePrivacyControls
import com.repforge.app.ui.health.BackgroundBlock
import com.repforge.app.ui.health.HealthDashboardViewModel
import com.repforge.app.ui.settings.NativeGoogleConsentLauncher
import com.repforge.app.ui.settings.SettingsViewModel
import com.repforge.app.ui.theme.TrainPilotButton
import com.repforge.app.ui.theme.TrainPilotTextButton

@Composable
internal fun OnboardingFullPermissions(language: AppLanguage, model: TrainPilotViewModel,
    profileSkipped: Boolean, saving: Boolean, failed: Boolean, onFinished: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalTrainPilotPalette.current
    val strings = TrainPilotStrings.forLanguage(language)
    val state by model.uiState.collectAsStateWithLifecycle()
    var choicesReady by remember { mutableStateOf(false) }
    var choicesFailed by remember { mutableStateOf(false) }
    var retryChoices by remember { mutableIntStateOf(0) }
    LaunchedEffect(retryChoices) {
        choicesFailed = false
        try {
            val choices = withContext(Dispatchers.IO) { NativePrivacyControls.initializeFirstRunChoices(context) }
            choices.forEach { (key, enabled) -> model.updatePrivacyChoice(key, enabled) }
            choicesReady = true
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled } catch (_: Exception) { choicesFailed = true }
    }
    val requestPlatform = rememberStudioPermissionRequest(context, model)
    val healthModel: HealthDashboardViewModel = viewModel()
    val settingsModel: SettingsViewModel = viewModel()
    val health by healthModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsModel.uiState.collectAsStateWithLifecycle()
    val consent by settingsModel.googleConsent.collectAsStateWithLifecycle()
    NativeGoogleConsentLauncher(consent, settingsModel::takeGoogleConsent,
        settingsModel::completeGoogleConsent, settingsModel::failGoogleConsent)
    val backgroundAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) healthModel.toggleHcBackground(true)
        else model.showBannerMessage(NativePrivacyControls.backgroundPermissionMessage(language.name))
    }
    val writeAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) model.showBannerMessage(NativePrivacyControls.writePermissionMessage(language.name))
    }
    var activityGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < 29 ||
            context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED)
    }
    val activityAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { activityGranted = it }
    LaunchedEffect(state.permissionHealthConnectEnabled, state.permissionSamsungHealthEnabled) {
        healthModel.refreshBackgroundStatus()
    }
    val busy = !choicesReady || saving || settings.googleSyncState.isBusy || settings.replacementBusy || settings.maintenanceBusy || consent != null
    fun label(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
    }
    // Back must not silently skip the permission step. All grants remain explicit.
    BackHandler { }
    CompositionLocalProvider(LocalTrainPilotStrings provides strings) {
        val wide = com.example.ui.components.landscapeWindow()
        val footer: @Composable () -> Unit = {
            val finish: @Composable () -> Unit = {
                TrainPilotButton(onClick = onFinished, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("first_run_permissions_continue")) {
                    Text(label("Befejezés", "Finish", "Fertig", "Finalizează"))
                }
            }
            val skip: @Composable () -> Unit = {
                TrainPilotTextButton(onClick = onFinished, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("first_run_permissions_skip")) {
                    Text(label("Most kihagyom", "Skip for now", "Jetzt überspringen", "Omite acum"))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (failed) Text(label("Nem sikerült menteni. Próbáld újra.", "Could not save. Try again.", "Speichern fehlgeschlagen. Erneut versuchen.", "Salvarea a eșuat. Încearcă din nou."), color = palette.danger)
                if (wide) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { skip() }
                        Box(Modifier.weight(1f)) { finish() }
                    }
                } else {
                    finish()
                    skip()
                }
            }
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).testTag("first_run_permissions")) {
            Box(Modifier.weight(1f)) {
                PermissionsScreen(
                    uiState = state.copy(language = language,
                        permissionAccess = state.permissionAccess.copy(
                            healthConnectEnabled = choicesReady && state.permissionHealthConnectEnabled,
                            samsungHealthEnabled = choicesReady && state.permissionSamsungHealthEnabled,
                            gpsEnabled = choicesReady && state.permissionGpsEnabled,
                            notificationsEnabled = choicesReady && state.permissionNotificationsEnabled)), strings = strings,
                    onBack = {}, onOpenSettings = {},
                    onTogglePermission = { key, enabled -> if (choicesReady) requestPlatform("${key}_${if (enabled) "on" else "off"}") },
                    onManagePermission = { if (choicesReady) requestPlatform(it) },
                    hcBackgroundEnabled = health.hcBackground,
                    hcBackgroundPermissionGranted = HealthBackgroundJob.permitted(context),
                    hcWorkoutWriteEnabled = settings.settings.autoWriteWorkoutToHealthConnect,
                    hcWorkoutWritePermissionGranted = Build.VERSION.SDK_INT >= 34 &&
                        context.checkSelfPermission(HealthConnectRepository.WRITE_EXERCISE_PERMISSION) == PackageManager.PERMISSION_GRANTED,
                    onToggleHcBackground = { enabled ->
                        if (!choicesReady) Unit
                        else if (enabled && health.hcBackgroundBlock == BackgroundBlock.BACKGROUND_PERMISSION)
                            backgroundAccess.launch(HealthConnectRepository.BACKGROUND_READ_PERMISSION)
                        else healthModel.toggleHcBackground(enabled)
                    },
                    onToggleHcWorkoutWrite = { enabled ->
                        if (!choicesReady) Unit
                        else if (!enabled) settingsModel.setAutoWriteHc(false)
                        else if (Build.VERSION.SDK_INT >= 34 && HealthConnectRepository.isSupported(context)) {
                            settingsModel.setAutoWriteHc(true)
                            if (context.checkSelfPermission(HealthConnectRepository.WRITE_EXERCISE_PERMISSION) != PackageManager.PERMISSION_GRANTED)
                                writeAccess.launch(HealthConnectRepository.WRITE_EXERCISE_PERMISSION)
                        } else model.showBannerMessage( label("A Health Connect nem támogatott.", "Health Connect is unsupported.",
                            "Health Connect wird nicht unterstützt.", "Health Connect nu este acceptat."))
                    },
                    onboardingHeader = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OnboardingProgress(language, stage = 4, profileSkipped = profileSkipped)
                            Text(label("Engedélyek és szinkron", "Permissions and sync", "Berechtigungen und Sync", "Permisiuni și sincronizare"),
                                style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                            Text(label("Utolsó lépés – válaszd ki, mit szeretnél használni.",
                                "Final step – choose what to use.", "Letzter Schritt – wähle, was du nutzen möchtest.",
                                "Ultimul pas – alege ce vrei să folosești."), color = palette.textSecondary)
                            if (!choicesReady) {
                                if (choicesFailed) TrainPilotButton(onClick = { retryChoices++ }) {
                                    Text(label("Újrapróbálás", "Retry", "Erneut versuchen", "Reîncearcă"))
                                } else androidx.compose.material3.CircularProgressIndicator()
                            }
                            state.statusBannerMessage?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = palette.textSecondary, modifier = Modifier.testTag("onboarding_permission_feedback"))
                            }
                        }
                    },
                    onboardingExtras = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PermissionSettingsGroup(label("Aktivitás és mozgás", "Activity and movement", "Aktivität und Bewegung", "Activitate și mișcare")) {
                                PermissionSettingsRow(label("Mozgásérzékelési engedély", "Activity recognition permission",
                                    "Berechtigung zur Aktivitätserkennung", "Permisiune detectare activitate"), "onboarding_activity_access",
                                    if (activityGranted) label("Engedélyezve", "Allowed", "Erlaubt", "Permis") else
                                        label("Nincs engedély", "Not granted", "Nicht erlaubt", "Neacordat")) {
                                    if (choicesReady && Build.VERSION.SDK_INT >= 29) activityAccess.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                }
                            }
                            if (choicesReady) StudioGoogleCloudSyncCard(onShowBanner = { model.showBannerMessage(it) },
                                onCloudSyncCompleted = { model.refreshAfterCloudSync(context) },
                                settingsViewModel = settingsModel, initiallyExpanded = true)
                        }
                    },
                    onboardingFooter = if (wide) null else footer
                )
            }
            if (wide) Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) { footer() }
        }
    }
}
