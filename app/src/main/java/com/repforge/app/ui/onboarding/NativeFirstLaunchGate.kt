package com.repforge.app.ui.onboarding

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.repforge.app.NativeDataReplacement
import com.repforge.app.data.store.TrainPilotSettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The production Studio root shares the existing first-run policy and persisted profile. */
@Composable
internal fun NativeFirstLaunchGate(viewModel: com.example.ui.viewmodel.TrainPilotViewModel, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { TrainPilotSettingsStore(context) }
    val loaded by store.settingsFlow.collectAsState(initial = null)
    val settings = loaded
    if (settings == null || !settings.migrationV1371Complete) {
        androidx.compose.material3.CircularProgressIndicator()
        return
    }
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    fun write(change: suspend (NativeDataReplacement.Continuation) -> Boolean) {
        if (saving) return
        val ticket = runCatching { NativeDataReplacement.continuationForCurrentData(context) }
            .getOrElse { failed = true; return }
        saving = true
        failed = false
        scope.launch {
            try { failed = !withContext(Dispatchers.IO) { change(ticket) } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { failed = true }
            finally { saving = false }
        }
    }
    val destination = NativeOnboardingPolicy.destination(settings.onboarding128)
    val preferences = remember(context) { context.getSharedPreferences("trainpilot-first-run-permissions", android.content.Context.MODE_PRIVATE) }
    var finalPending by remember(context) { mutableStateOf(preferences.getBoolean("profile_flow_pending", false)) }
    // A resumed old profile is still a first-run profile; existing HOME users never enter this flow.
    if (destination == NativeOnboardingPolicy.Destination.PROFILE && !finalPending) {
        LaunchedEffect(Unit) {
            if (withContext(Dispatchers.IO) { preferences.edit().putBoolean("profile_flow_pending", true).commit() })
                finalPending = true
            else failed = true
        }
    }
    val language = com.example.model.AppLanguage.entries.firstOrNull { it.code.equals(settings.language, true) }
        ?: com.example.model.AppLanguage.HU
    when (destination) {
        NativeOnboardingPolicy.Destination.HOME -> {
            if (finalPending) {
                OnboardingFullPermissions(language, viewModel,
                    profileSkipped = settings.onboarding128 == NativeOnboardingPolicy.SKIPPED,
                    onFinished = {
                        if (preferences.edit().putBoolean("profile_flow_pending", false)
                                .putBoolean("completed", true).commit()) finalPending = false
                    })
            } else content()
        }
        NativeOnboardingPolicy.Destination.WELCOME -> NativeOnboardingScreen(
            settings = settings, destination = destination, saving = saving, failed = failed,
            onBegin = {
                write { ticket ->
                    if (!preferences.edit().putBoolean("profile_flow_pending", true).commit()) false
                    else store.transitionOnboarding(settings.onboarding128, NativeOnboardingPolicy.IN_PROGRESS, ticket)
                }
            },
            onBack = {},
            onSelectLanguage = { lang -> write { store.setOnboardingAppearance(it, language = lang.code.lowercase()) } },
            onSelectPalette = { id -> write { store.setOnboardingAppearance(it, paletteId = id) } })
        NativeOnboardingPolicy.Destination.PROFILE -> {
            // The profile is the actual full-height editor, not another intermediary screen.
            com.example.ui.components.StudioPersonalPlannerDialog(
                viewModel = viewModel, completeOnboarding = true,
                onboardingBusy = saving || !finalPending,
                onOnboardingSkip = { write { store.transitionOnboarding(settings.onboarding128, NativeOnboardingPolicy.SKIPPED, it) } },
                onboardingHeader = { OnboardingProgress(language, stage = 3) },
                onDismiss = { write { store.transitionOnboarding(settings.onboarding128, NativeOnboardingPolicy.WELCOME, it) } }
            )
        }
    }
}
