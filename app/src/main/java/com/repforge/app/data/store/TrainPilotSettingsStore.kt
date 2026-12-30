package com.repforge.app.data.store

import com.repforge.app.NativeDataReplacement
import com.repforge.app.NativeTrainingProfile
import com.repforge.app.restoreBlocked
import com.repforge.app.ui.onboarding.NativeOnboardingPolicy
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.CustomThemeCodec
import com.example.ui.theme.CustomThemeDefinition
import com.example.ui.theme.PaletteCategory
import com.example.ui.theme.TrainPilotPalette
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.resolveCustomTheme
import com.example.ui.theme.isCustomThemeKey
import com.example.ui.theme.DEFAULT_GLASS_CLARITY
import com.example.ui.theme.withGlassClarity
import org.json.JSONObject
import java.util.UUID

internal val Context.trainPilotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "trainpilot_native_settings"
)

data class ThemePaletteOption(
    val key: String,
    val nameHu: String,
    val nameEn: String,
    val accent: String,
    val accent2: String,
    val family: String, // Native legacy basic/vivid plus Studio matte/contrast/glow/light
    val nameDe: String = nameEn,
    val nameRo: String = nameEn
) {
    fun displayName(language: String): String = when (language) {
        "en" -> com.repforge.app.localization.I18nOverlay.en(nameEn); "de" -> nameDe; "ro" -> nameRo; else -> nameHu
    }
    fun toJson(): JSONObject = JSONObject()
        .put("key", key)
        .put("accent", accent)
        .put("accent2", accent2)
        .put("family", family)
}

data class TrainPilotUserSettings(
    val fontScaleMultiplier: Float = 1.0f,
    val compactPhoneMode: Boolean = false,
    val language: String = "hu",
    val languageAuto: Boolean = false, val languageCode: String = language, // FIXES 205: full code (overlay or built-in)
    val activeProgramId: String = "home-basic",
    val themeKey: String = "classicBlue",
    val themeAccent: String = "#4d8fbe",
    val themeAccent2: String = "#7cb4d6",
    val themeFamily: String = "basic",
    val restSeconds: Int = 90,
    val intervalRestSeconds: Int = restSeconds,
    val workSeconds: Int = 30,
    val rounds: Int = 1,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val intervalAutoAdvance: Boolean = true,
    val progressionSteps: Map<String, Double> = emptyMap(),
    val hapticSetRecorded227: Boolean = true,
    val healthBackupConsent: Boolean = false,
    val autoWriteWorkoutToHealthConnect: Boolean = false,
    val onboarding128: String = "complete",
    val onboardingPermissionsPending: Boolean = false,
    val profileJson: String = "{}",
    val weightRange: String = "30",
    val cloudDeviceId: String = "",
    val pendingFeedbackWorkoutId: String = "",
    val pendingFeedbackStarted: String = "",
    val migrationV1371Complete: Boolean = false,
    val gpsStartChoices216: Map<String, Boolean> = emptyMap(),
    /** Unmodified settings.trainingModes197 JSON, including unknown portable extensions. */
    val trainingModes197Json: String? = null,
    val customThemesJson: String = "[]",
    val glassClarity: Int = DEFAULT_GLASS_CLARITY,
    /** 2809/1 B: relative private path of the optional glass background image, "" = living backdrop. */
    val glassBackdropImage: String = ""
) {
    fun timerConfiguration(): JSONObject = com.repforge.app.NativeIntervalPreset.normalized(JSONObject()
        .put("work", workSeconds).put("rest", intervalRestSeconds).put("rounds", rounds)
        .put("sound", soundEnabled).put("vibration", vibrationEnabled).put("autoAdvance", intervalAutoAdvance))

    internal fun customThemes(): List<CustomThemeDefinition> = CustomThemeCodec.decode(customThemesJson)

    internal fun resolvedThemePalette(): TrainPilotPalette = customThemes().firstOrNull { it.key == themeKey }
        ?.let { resolveCustomTheme(it.draft, it.key)?.palette }
        ?: TrainPilotPalettes.getByKey(themeKey)?.withGlassClarity(glassClarity) ?: TrainPilotPalettes.getById(1)

    fun themeJson(): JSONObject {
        val palette = resolvedThemePalette()
        fun hex(color: androidx.compose.ui.graphics.Color) = "#%06x".format(java.util.Locale.ROOT, color.toArgb() and 0xFFFFFF)
        val result = JSONObject().put("key", palette.key)
            .put("accent", hex(palette.primary))
            .put("accent2", hex(palette.secondary))
            .put("family", when (palette.subGroup) {
                PaletteCategory.CONTRAST, PaletteCategory.LIQUID_GLASS -> "contrast"
                PaletteCategory.GLOW -> "glow"
                PaletteCategory.LIGHT -> "light"
                else -> "matte"
            })
        palette.let {
            result.put("background", hex(it.background)).put("surface", hex(it.surface))
                .put("elevated", hex(it.surfaceElevated)).put("text", hex(it.textPrimary))
                .put("muted", hex(it.textSecondary)).put("outline", hex(it.cardBorder))
                .put("onAccent", hex(it.onPrimary))
        }
        return result
    }

}

class TrainPilotSettingsStore(private val context: Context,
    private val publishTheme: suspend (Context) -> Unit = { com.repforge.app.WearSyncRepository.publishWatchHomeSnapshot(it) }) {
    companion object {
        val KEY_FONT_SCALE_MULTIPLIER = floatPreferencesKey("fontScaleMultiplier")
        val KEY_COMPACT_PHONE_MODE = booleanPreferencesKey("compactPhoneMode")
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_ACTIVE_PROGRAM_ID = stringPreferencesKey("activeProgramId")
        val KEY_THEME_KEY = stringPreferencesKey("themeKey")
        val KEY_THEME_ACCENT = stringPreferencesKey("themeAccent")
        val KEY_THEME_ACCENT2 = stringPreferencesKey("themeAccent2")
        val KEY_THEME_FAMILY = stringPreferencesKey("themeFamily")
        internal val KEY_CUSTOM_THEMES = stringPreferencesKey("customThemes350")
        internal val KEY_GLASS_CLARITY = intPreferencesKey("glassClarity350")
        internal val KEY_GLASS_BACKDROP_IMAGE = stringPreferencesKey(com.repforge.app.GlassBackdropImages.PORTABLE_KEY)
        val KEY_REST_SECONDS = intPreferencesKey("restSeconds")
        val KEY_INTERVAL_REST_SECONDS = intPreferencesKey("intervalRestSeconds")
        val KEY_WORK_SECONDS = intPreferencesKey("workSeconds")
        val KEY_ROUNDS = intPreferencesKey("rounds")
        val KEY_INTERVAL_AUTO_ADVANCE = booleanPreferencesKey("intervalAutoAdvance")
        val KEY_PROGRESSION_STEPS = stringPreferencesKey("progressionSteps")
        val KEY_SOUND_ENABLED = booleanPreferencesKey("soundEnabled")
        val KEY_VIBRATION_ENABLED = booleanPreferencesKey("vibrationEnabled")
        val KEY_HAPTIC_SET_RECORDED_227 = booleanPreferencesKey("hapticSetRecorded227")
        val KEY_HEALTH_BACKUP_CONSENT = booleanPreferencesKey("healthBackupConsent")
        val KEY_AUTO_WRITE_HC = booleanPreferencesKey("autoWriteWorkoutToHealthConnect")
        val KEY_ONBOARDING_128 = stringPreferencesKey("onboarding128")
        val KEY_ONBOARDING_PERMISSIONS_PENDING = booleanPreferencesKey("onboardingPermissionsPendingLocal")
        val KEY_TRAINING_PROFILE = stringPreferencesKey("trainingProfile128")
        val KEY_WEIGHT_RANGE = stringPreferencesKey("weightRange")
        val KEY_CLOUD_DEVICE_ID = stringPreferencesKey("cloudDevice")
        val KEY_PENDING_FEEDBACK_ID = stringPreferencesKey("pendingFeedbackWorkoutId")
        val KEY_PENDING_FEEDBACK_STARTED = stringPreferencesKey("pendingFeedbackStarted")
        val KEY_MIGRATION_V1371_COMPLETE = booleanPreferencesKey("migration_v1_3_71_complete")
        val KEY_GPS_START_CHOICES_216 = stringPreferencesKey("gpsStartChoices216")
        val KEY_TRAINING_MODES_197 = stringPreferencesKey("trainingModes197")
        val KEY_MAP_DARK_MODE_UI = booleanPreferencesKey("mapDarkModeUi")
        val KEY_MAP_APPEARANCE_UI = stringPreferencesKey("mapAppearanceUi")

        // Effective main 7473b30 palette: final Basic overrides + original Vivid keys.
        val AVAILABLE_THEMES = listOf(
            ThemePaletteOption("classicBlue", "Kék", "Blue", "#4d8fbe", "#7cb4d6", "basic", "Blau", "Albastru"),
            ThemePaletteOption("classicGreen", "Zöld", "Green", "#4d946a", "#7ab18d", "basic", "Grün", "Verde"),
            ThemePaletteOption("classicRed", "Piros", "Red", "#b95f63", "#d58a8d", "basic", "Rot", "Roșu"),
            ThemePaletteOption("classicOrange", "Narancs", "Orange", "#c07d45", "#d9a06e", "basic", "Orange", "Portocaliu"),
            ThemePaletteOption("classicPurple", "Lila", "Purple", "#8567b1", "#a58cc9", "basic", "Violett", "Mov"),
            ThemePaletteOption("graphite", "Grafit", "Graphite", "#687989", "#96a4b1", "basic", "Graphit", "Grafit"),
            ThemePaletteOption("classicTeal", "Türkiz", "Teal", "#3f918a", "#75b6b1", "basic", "Türkis", "Turcoaz"),
            ThemePaletteOption("classicRose", "Rózsaszín", "Rose", "#b45f82", "#d38aa5", "basic", "Rosé", "Roz"),
            ThemePaletteOption("classicAmber", "Arany", "Amber", "#ae843c", "#cca45f", "basic", "Bernstein", "Chihlimbar"),
            ThemePaletteOption("classicCyan", "Cián", "Cyan", "#4c8fa5", "#77b0c0", "basic", "Cyan", "Cian"),
            ThemePaletteOption("yellow", "Sárga", "Yellow", "#f2bd45", "#ffd975", "vivid", "Gelb", "Galben"),
            ThemePaletteOption("blue", "Kék", "Blue", "#5ca8ff", "#8bc4ff", "vivid", "Blau", "Albastru"),
            ThemePaletteOption("green", "Zöld", "Green", "#62d08a", "#92e6ad", "vivid", "Grün", "Verde"),
            ThemePaletteOption("purple", "Lila", "Purple", "#a98cff", "#c6b5ff", "vivid", "Violett", "Mov"),
            ThemePaletteOption("orange", "Narancs", "Orange", "#ff9b54", "#ffbd8d", "vivid", "Orange", "Portocaliu"),
            ThemePaletteOption("cyan", "Cián", "Cyan", "#48c6ef", "#83dcf6", "vivid", "Cyan", "Cian"),
            ThemePaletteOption("teal", "Türkiz", "Teal", "#45c6b2", "#7de0d1", "vivid", "Türkis", "Turcoaz"),
            ThemePaletteOption("pink", "Rózsaszín", "Pink", "#ff78b9", "#ffa6d0", "vivid", "Rosa", "Roz"),
            ThemePaletteOption("indigo", "Indigó", "Indigo", "#7f96ff", "#a8b8ff", "vivid", "Indigo", "Indigo"),
            ThemePaletteOption("lime", "Lime", "Lime", "#a8d75f", "#c7ea8b", "vivid", "Limette", "Lime"),
            ThemePaletteOption("red", "Piros", "Red", "#ff6b6b", "#ff9b9b", "vivid", "Rot", "Roșu"),
            ThemePaletteOption("magenta", "Magenta", "Magenta", "#e66cff", "#f1a0ff", "vivid", "Magenta", "Magenta"),
            ThemePaletteOption("lavender", "Levendula", "Lavender", "#9a86ff", "#c0b4ff", "vivid", "Lavendel", "Lavandă"),
            ThemePaletteOption("sky", "Égkék", "Sky", "#66c7ff", "#9adfff", "vivid", "Himmelblau", "Azuriu"),
            ThemePaletteOption("mint", "Menta", "Mint", "#63d9b1", "#96ead0", "vivid", "Minze", "Mentă"),
            ThemePaletteOption("coral", "Korall", "Coral", "#ff7f72", "#ffaaa0", "vivid", "Koralle", "Coral"),
            // Preserve the six extra keys already saved by native test versions.
            ThemePaletteOption("amberGold", "Arany (natív)", "Amber Gold (native)", "#f2bd45", "#ffd97d", "basic", "Gold (nativ)", "Auriu (nativ)"),
            ThemePaletteOption("emerald", "Smaragd (natív)", "Emerald (native)", "#3ca87d", "#7fd4ba", "basic", "Smaragd (nativ)", "Smarald (nativ)"),
            ThemePaletteOption("slateCoral", "Korall (natív)", "Coral (native)", "#d46a6a", "#f09c9c", "basic", "Koralle (nativ)", "Coral (nativ)"),
            ThemePaletteOption("vividCyan", "Élénk cián (natív)", "Vivid cyan (native)", "#26b6d4", "#6ee7ff", "vivid", "Leuchtendes Cyan (nativ)", "Cian intens (nativ)"),
            ThemePaletteOption("vividGold", "Élénk arany (natív)", "Vivid gold (native)", "#f3c545", "#fff1a0", "vivid", "Leuchtendes Gold (nativ)", "Auriu intens (nativ)"),
            ThemePaletteOption("vividEmerald", "Élénk smaragd (natív)", "Vivid emerald (native)", "#2dd48f", "#7bf1b8", "vivid", "Leuchtender Smaragd (nativ)", "Smarald intens (nativ)")
        )

        internal fun normalizeFontScale(scale: Float): Float =
            if (scale.isFinite()) scale.coerceIn(1.0f, 2.0f) else 1.0f

        /** Native backup keys take precedence; legacy WebView themeAccent is a KEY, not hex. */
        fun importedTheme(data: JSONObject): ThemePaletteOption? {
            val candidates = listOf(data.optJSONObject("settings")?.optString("themeKey").orEmpty(),
                data.optString("themeKey"), data.optString("themeAccent"))
            return candidates.firstNotNullOfOrNull { key ->
                AVAILABLE_THEMES.firstOrNull { it.key == key } ?: TrainPilotPalettes.getByKey(key)?.let { palette ->
                    fun hex(color: androidx.compose.ui.graphics.Color) = "#%06x".format(java.util.Locale.ROOT, color.toArgb() and 0xFFFFFF)
                    ThemePaletteOption(palette.key, palette.nameHu, palette.nameEn, hex(palette.primary),
                        hex(palette.secondary), when (palette.subGroup) {
                            PaletteCategory.CONTRAST -> "contrast"
                            PaletteCategory.GLOW -> "glow"
                            PaletteCategory.LIGHT -> "light"
                            PaletteCategory.LIQUID_GLASS -> "glass"
                            else -> "matte"
                        }, palette.nameDe, palette.nameRo)
                }
            }
        }

    }

    val settingsFlow: Flow<TrainPilotUserSettings> = kotlinx.coroutines.flow.combine(context.trainPilotDataStore.data, AppLanguagePreference.systemLanguage) { prefs, system ->
        TrainPilotUserSettings(
            fontScaleMultiplier = normalizeFontScale(prefs[KEY_FONT_SCALE_MULTIPLIER] ?: 1.0f),
            compactPhoneMode = prefs[KEY_COMPACT_PHONE_MODE] ?: false,
            language = AppLanguagePreference.effective(prefs, system), languageAuto = AppLanguagePreference.auto(prefs), languageCode = AppLanguagePreference.effectiveCode(prefs, system),
            activeProgramId = prefs[KEY_ACTIVE_PROGRAM_ID] ?: "home-basic",
            themeKey = prefs[KEY_THEME_KEY] ?: "classicBlue",
            themeAccent = prefs[KEY_THEME_ACCENT] ?: "#4d8fbe",
            themeAccent2 = prefs[KEY_THEME_ACCENT2] ?: "#7cb4d6",
            themeFamily = prefs[KEY_THEME_FAMILY] ?: "basic",
            restSeconds = (prefs[KEY_REST_SECONDS] ?: 90).coerceIn(0, 3600),
            intervalRestSeconds = (prefs[KEY_INTERVAL_REST_SECONDS] ?: prefs[KEY_REST_SECONDS] ?: 90).coerceIn(0, 3600),
            workSeconds = (prefs[KEY_WORK_SECONDS] ?: 30).coerceIn(1, 3600),
            rounds = (prefs[KEY_ROUNDS] ?: 1).coerceIn(1, 100),
            intervalAutoAdvance = prefs[KEY_INTERVAL_AUTO_ADVANCE] ?: true,
            progressionSteps = runCatching {
                val json = JSONObject(prefs[KEY_PROGRESSION_STEPS] ?: "{}")
                json.keys().asSequence().mapNotNull { key ->
                    val n = json.optDouble(key, Double.NaN)
                    if (n.isFinite() && n in .25..10.0) key to n else null
                }.toMap()
            }.getOrDefault(emptyMap()),
            soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[KEY_VIBRATION_ENABLED] ?: true,
            hapticSetRecorded227 = prefs[KEY_HAPTIC_SET_RECORDED_227] ?: true,
            healthBackupConsent = prefs[KEY_HEALTH_BACKUP_CONSENT] ?: false,
            autoWriteWorkoutToHealthConnect = prefs[KEY_AUTO_WRITE_HC] ?: false,
            onboarding128 = prefs[KEY_ONBOARDING_128] ?: "complete",
            onboardingPermissionsPending = prefs[KEY_ONBOARDING_PERMISSIONS_PENDING] ?: false,
            profileJson = prefs[KEY_TRAINING_PROFILE] ?: "{}",
            weightRange = prefs[KEY_WEIGHT_RANGE] ?: "30",
            cloudDeviceId = prefs[KEY_CLOUD_DEVICE_ID] ?: "",
            pendingFeedbackWorkoutId = prefs[KEY_PENDING_FEEDBACK_ID] ?: "",
            pendingFeedbackStarted = prefs[KEY_PENDING_FEEDBACK_STARTED] ?: "",
            migrationV1371Complete = prefs[KEY_MIGRATION_V1371_COMPLETE] ?: false,
            gpsStartChoices216 = runCatching {
                val json = JSONObject(prefs[KEY_GPS_START_CHOICES_216] ?: "{}")
                json.keys().asSequence().filter { com.repforge.app.NativeOutdoorStart.eligible(it, "distance", "km") }
                    .associateWith { json.opt(it) == true }
            }.getOrDefault(emptyMap()),
            trainingModes197Json = prefs[KEY_TRAINING_MODES_197],
            customThemesJson = prefs[KEY_CUSTOM_THEMES] ?: "[]",
            glassClarity = (prefs[KEY_GLASS_CLARITY] ?: DEFAULT_GLASS_CLARITY).coerceIn(0, 100),
            glassBackdropImage = com.repforge.app.GlassBackdropImages.portable(prefs[KEY_GLASS_BACKDROP_IMAGE].orEmpty())
        )
    }

    /** UI only. Existing explicitly saved light/dark choices survive the upgrade. */
    val mapAppearanceFlow: Flow<MapAppearance> = context.trainPilotDataStore.data.map {
        MapAppearance.fromStored(it[KEY_MAP_APPEARANCE_UI], it[KEY_MAP_DARK_MODE_UI])
    }

    suspend fun setMapAppearance(mode: MapAppearance) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit {
                it[KEY_MAP_APPEARANCE_UI] = mode.name
                it.remove(KEY_MAP_DARK_MODE_UI)
            }
        }
    }

    suspend fun current(): TrainPilotUserSettings = settingsFlow.first()

    suspend fun ensureCloudDeviceId(): String = NativeDataReplacement.mutate(context) {
        val existing = current().cloudDeviceId
        if (existing.matches(Regex("[a-f0-9-]{36}"))) return@mutate existing
        val generated = UUID.randomUUID().toString().lowercase()
        context.trainPilotDataStore.edit { it[KEY_CLOUD_DEVICE_ID] = generated }
        generated
    }

    suspend fun setFontScaleMultiplier(scale: Float) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_FONT_SCALE_MULTIPLIER] = normalizeFontScale(scale) }
        }
    }

    suspend fun setCompactPhoneMode(enabled: Boolean) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_COMPACT_PHONE_MODE] = enabled }
        }
    }

    suspend fun setLanguage(language: String, auto: Boolean = false) {
        NativeDataReplacement.mutate(context) {
            if (language !in AppLanguagePreference.SUPPORTED) return@mutate
        context.trainPilotDataStore.edit { AppLanguagePreference.write(it, language, auto) }
        }
    }

    /** FIXES 204: one transaction for the Android 13+ system app-language menu ([SystemAppLocaleSync]). */
    internal suspend fun syncSystemLocale(systemTag: String?, verifiedPush: String? = null): SystemAppLocaleSync.Step =
        NativeDataReplacement.mutate(context) { var step: SystemAppLocaleSync.Step = SystemAppLocaleSync.Step.None
            context.trainPilotDataStore.edit { step = SystemAppLocaleSync.edit(it, systemTag, verifiedPush) }; step }

    suspend fun saveTrainingProfile(profile: JSONObject) {
        // Do not promote a blank/partial profile into inferred personal details.
        val checked = NativeTrainingProfile.verified(profile)
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_TRAINING_PROFILE] = checked.toString() }
        }
    }

    /** Called under the planner's metadata write lease, before saving the program to Room. */
    internal suspend fun prepareStarterProgramModes(
        programId: String,
        trainingStyle: String?,
        progressionMode: String?
    ): JSONObject {
        requireTrainingModesEditable()
        val raw = current().trainingModes197Json
        val effective = NativeTrainingModes.resolveSavedJson(raw, programId)
        val preview = NativeTrainingModeChange.prepare(
            raw, programId, "program", programId,
            trainingStyle ?: effective.trainingStyle, progressionMode ?: effective.progressionMode
        )
        return NativeTrainingModeChange.next(preview).also {
            check(NativeTrainingModes.validForWrite(it)) { "Invalid approved training modes configuration" }
        }
    }

    internal suspend fun saveStarterProfileAndActivate(
        profile: JSONObject,
        programId: String,
        completeOnboarding: Boolean,
        ticket: NativeDataReplacement.Continuation,
        modeUpdate: JSONObject? = null
    ) {
        val checked = NativeTrainingProfile.verified(profile).toString()
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                if (completeOnboarding) {
                    check(prefs[KEY_ONBOARDING_128] == NativeOnboardingPolicy.IN_PROGRESS) {
                        "First-run profile changed before completion"
                    }
                    prefs[KEY_ONBOARDING_128] = NativeOnboardingPolicy.COMPLETE
                    prefs[KEY_ONBOARDING_PERMISSIONS_PENDING] = true
                }
                prefs[KEY_TRAINING_PROFILE] = checked
                prefs[KEY_ACTIVE_PROGRAM_ID] = programId
                if (modeUpdate != null) prefs[KEY_TRAINING_MODES_197] = modeUpdate.toString()
            }
        }
    }

    suspend fun setActiveProgramId(programId: String) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_ACTIVE_PROGRAM_ID] = programId }
        }
    }

    suspend fun setTheme(option: ThemePaletteOption) =
        setThemeForDataset(option, NativeDataReplacement.continuationForCurrentData(context))

    internal suspend fun setThemeForDataset(option: ThemePaletteOption, ticket: NativeDataReplacement.Continuation) {
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
            val glass = TrainPilotPalettes.getByKey(option.key)?.takeIf { it.isLiquidGlass }
            if (glass != null) writePaletteSelection(prefs, glass.withGlassClarity(prefs[KEY_GLASS_CLARITY] ?: DEFAULT_GLASS_CLARITY))
            else {
                prefs[KEY_THEME_KEY] = option.key
                prefs[KEY_THEME_ACCENT] = option.accent
                prefs[KEY_THEME_ACCENT2] = option.accent2
                prefs[KEY_THEME_FAMILY] = option.family
            }
        }
        }
        publishThemeAfterCommit()
    }

    private suspend fun publishThemeAfterCommit() {
        // Commit first; Data Layer keeps the last snapshot for reconnect/restart.
        // A transport failure never rolls back the selected palette.
        try { publishTheme(context) }
        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { /* Normal reconnect/home refresh retries the persisted palette. */ }
    }

    internal suspend fun setGlassClarityForDataset(clarity: Int, ticket: NativeDataReplacement.Continuation) {
        require(clarity in 0..100)
        var active = false
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                prefs[KEY_GLASS_CLARITY] = clarity
                val palette = TrainPilotPalettes.getByKey(prefs[KEY_THEME_KEY].orEmpty())
                active = palette?.isLiquidGlass == true
                if (active && palette != null) writePaletteSelection(prefs, palette.withGlassClarity(clarity))
            }
        }
        if (active) publishThemeAfterCommit()
    }

    /** 2809/1 B: "" clears. Returns the previous path so the caller deletes that file only after commit. */
    internal suspend fun setGlassBackdropImageForDataset(path: String, ticket: NativeDataReplacement.Continuation): String {
        require(path.isEmpty() || com.repforge.app.GlassBackdropImages.isValidPath(path))
        var previous = ""
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                previous = com.repforge.app.GlassBackdropImages.portable(prefs[KEY_GLASS_BACKDROP_IMAGE].orEmpty())
                if (path.isEmpty()) prefs.remove(KEY_GLASS_BACKDROP_IMAGE) else prefs[KEY_GLASS_BACKDROP_IMAGE] = path
            }
        }
        return previous
    }

    /** Save alone does not apply a new theme. Editing the active theme refreshes it atomically. */
    internal suspend fun saveCustomThemeForDataset(definition: CustomThemeDefinition,
        ticket: NativeDataReplacement.Continuation) {
        val checked = requireNotNull(definition.draft.toDefinition(definition.key))
        val resolved = requireNotNull(resolveCustomTheme(checked.draft, checked.key))
        require(resolved.correctedRoles.isEmpty()) { "Custom theme needs contrast correction" }
        var active = false
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                val themes = CustomThemeCodec.decode(prefs[KEY_CUSTOM_THEMES] ?: "[]").toMutableList()
                val index = themes.indexOfFirst { it.key == checked.key }
                if (index < 0) themes.add(checked) else themes[index] = checked
                prefs[KEY_CUSTOM_THEMES] = CustomThemeCodec.encode(themes)
                active = prefs[KEY_THEME_KEY] == checked.key
                if (active) writePaletteSelection(prefs, resolved.palette)
            }
        }
        if (active) publishThemeAfterCommit()
    }

    internal suspend fun applyCustomThemeForDataset(key: String, ticket: NativeDataReplacement.Continuation) {
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                val theme = requireNotNull(CustomThemeCodec.decode(prefs[KEY_CUSTOM_THEMES] ?: "[]")
                    .firstOrNull { it.key == key }) { "Custom theme missing" }
                val resolved = requireNotNull(resolveCustomTheme(theme.draft, theme.key))
                writePaletteSelection(prefs, resolved.palette)
            }
        }
        publishThemeAfterCommit()
    }

    internal suspend fun deleteCustomThemeForDataset(key: String, ticket: NativeDataReplacement.Continuation) {
        require(com.example.ui.theme.isCustomThemeKey(key))
        var active = false
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                val themes = CustomThemeCodec.decode(prefs[KEY_CUSTOM_THEMES] ?: "[]")
                prefs[KEY_CUSTOM_THEMES] = CustomThemeCodec.encode(themes.filterNot { it.key == key })
                active = prefs[KEY_THEME_KEY] == key
                if (active) writePaletteSelection(prefs, TrainPilotPalettes.getById(1))
            }
        }
        if (active) publishThemeAfterCommit()
    }

    private fun writePaletteSelection(prefs: androidx.datastore.preferences.core.MutablePreferences, palette: TrainPilotPalette) {
        fun hex(color: androidx.compose.ui.graphics.Color) = "#%06x".format(java.util.Locale.ROOT, color.toArgb() and 0xFFFFFF)
        prefs[KEY_THEME_KEY] = palette.key
        prefs[KEY_THEME_ACCENT] = hex(palette.primary)
        prefs[KEY_THEME_ACCENT2] = hex(palette.secondary)
        prefs[KEY_THEME_FAMILY] = when (palette.subGroup) {
            PaletteCategory.CONTRAST -> "contrast"
            PaletteCategory.GLOW -> "glow"
            PaletteCategory.LIGHT -> "light"
            PaletteCategory.LIQUID_GLASS -> "glass"
            else -> "matte"
        }
    }

    suspend fun setTimerDefaults(workSeconds: Int, restSeconds: Int, rounds: Int, sound: Boolean, vibration: Boolean,
        autoAdvance: Boolean? = null) {
        com.repforge.app.NativeIntervalPreset.normalized(JSONObject().put("work", workSeconds).put("rest", restSeconds)
            .put("rounds", rounds).put("sound", sound).put("vibration", vibration))
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { prefs ->
            prefs[KEY_WORK_SECONDS] = workSeconds.coerceIn(1, 3600)
            prefs[KEY_REST_SECONDS] = restSeconds.coerceIn(0, 3600)
            prefs[KEY_INTERVAL_REST_SECONDS] = restSeconds.coerceIn(0, 3600)
            prefs[KEY_ROUNDS] = rounds.coerceIn(1, 100)
            prefs[KEY_SOUND_ENABLED] = sound
            prefs[KEY_VIBRATION_ENABLED] = vibration
            if (autoAdvance != null) prefs[KEY_INTERVAL_AUTO_ADVANCE] = autoAdvance
        }
        }
    }

    /** Save an interval preset without changing the strength workout rest default. */
    suspend fun setIntervalPreset(workSeconds: Int, restSeconds: Int, rounds: Int,
        sound: Boolean, vibration: Boolean, autoAdvance: Boolean) {
        val config = com.repforge.app.NativeIntervalPreset.normalized(JSONObject()
            .put("work", workSeconds).put("rest", restSeconds).put("rounds", rounds)
            .put("sound", sound).put("vibration", vibration).put("autoAdvance", autoAdvance))
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { prefs ->
                prefs[KEY_WORK_SECONDS] = config.getInt("work")
                prefs[KEY_INTERVAL_REST_SECONDS] = config.getInt("rest")
                prefs[KEY_ROUNDS] = config.getInt("rounds")
                prefs[KEY_SOUND_ENABLED] = config.getBoolean("sound")
                prefs[KEY_VIBRATION_ENABLED] = config.getBoolean("vibration")
                prefs[KEY_INTERVAL_AUTO_ADVANCE] = config.getBoolean("autoAdvance")
            }
        }
    }

    /** Update supplied shared controls and the strength rest default only. */
    suspend fun updateTimerPreferences(restSeconds: Int? = null, sound: Boolean? = null,
        vibration: Boolean? = null) {
        require(restSeconds == null || restSeconds in 0..3600)
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { prefs ->
                if (restSeconds != null) {
                    // Freeze the legacy fallback before changing the strength default.
                    if (prefs[KEY_INTERVAL_REST_SECONDS] == null)
                        prefs[KEY_INTERVAL_REST_SECONDS] = (prefs[KEY_REST_SECONDS] ?: 90).coerceIn(0, 3600)
                    prefs[KEY_REST_SECONDS] = restSeconds
                }
                if (sound != null) prefs[KEY_SOUND_ENABLED] = sound
                if (vibration != null) prefs[KEY_VIBRATION_ENABLED] = vibration
            }
        }
    }

    /** Explicit Settings save: stale dialogs cannot overwrite another edit or a restored dataset. */
    internal suspend fun updateTimerDefaults(expected: String, proposed: JSONObject,
        ticket: NativeDataReplacement.Continuation) {
        val config = com.repforge.app.NativeIntervalPreset.normalized(proposed)
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            check(current().timerConfiguration().toString() == expected) { "Timer defaults changed; reopen editor" }
            setIntervalPreset(config.getInt("work"), config.getInt("rest"), config.getInt("rounds"),
                config.getBoolean("sound"), config.getBoolean("vibration"), config.getBoolean("autoAdvance"))
        }
    }

    suspend fun setHapticSetRecorded227(enabled: Boolean) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_HAPTIC_SET_RECORDED_227] = enabled }
        }
    }

    suspend fun setHealthBackupConsent(consented: Boolean) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_HEALTH_BACKUP_CONSENT] = consented }
        }
    }

    suspend fun setAutoWriteWorkoutToHealthConnect(enabled: Boolean) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_AUTO_WRITE_HC] = enabled }
        }
    }

    suspend fun setWeightRange(range: String) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_WEIGHT_RANGE] = range }
        }
    }

    suspend fun setPendingFeedback(workoutId: String?, started: String?) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { prefs ->
            prefs[KEY_PENDING_FEEDBACK_ID] = workoutId.orEmpty()
            prefs[KEY_PENDING_FEEDBACK_STARTED] = started.orEmpty()
        }
        }
    }

    /**
     * Called only after a successful legacy extraction/import, before migration
     * is marked complete. Existing native settings and imported profiles win.
     * Do not infer a new user from the synthetic legacyStorageRaw entry.
     */
    internal suspend fun initializeOnboardingForMigration(legacyEvidence: Boolean, phoneLanguageForFreshInstall: Boolean = false) {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { prefs ->
                val existing = prefs[KEY_ONBOARDING_128]
                val status = NativeOnboardingPolicy.initialState(
                    existing, legacyEvidence, prefs[KEY_TRAINING_PROFILE] ?: "{}"
                )
                prefs[KEY_ONBOARDING_128] = status
                if (phoneLanguageForFreshInstall && status == NativeOnboardingPolicy.WELCOME) AppLanguagePreference.startFreshInstall(prefs)
            }
        }
    }

    /** First-run appearance persists before advancing. Same settings keys and replacement lease. */
    internal suspend fun setOnboardingAppearance(ticket: NativeDataReplacement.Continuation,
        language: String? = null, paletteId: Int? = null, languageAuto: Boolean = false): Boolean {
        require(language == null || language in AppLanguagePreference.SUPPORTED)
        require(paletteId == null || paletteId in 1..40)
        var changed = false
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            context.trainPilotDataStore.edit { prefs ->
                if (NativeOnboardingPolicy.destination(prefs[KEY_ONBOARDING_128] ?: NativeOnboardingPolicy.COMPLETE)
                    != NativeOnboardingPolicy.Destination.WELCOME) return@edit
                if (language != null) AppLanguagePreference.write(prefs, language, languageAuto)
                if (paletteId != null) {
                    val palette = TrainPilotPalettes.getById(paletteId)
                    writePaletteSelection(prefs, palette.withGlassClarity(prefs[KEY_GLASS_CLARITY] ?: DEFAULT_GLASS_CLARITY))
                }
                changed = true
            }
        }
        if (changed && paletteId != null) publishThemeAfterCommit()
        return changed
    }

    /** Compare-and-set under the same replacement lease as restore/erase. */
    internal suspend fun transitionOnboarding(expected: String, next: String,
        ticket: NativeDataReplacement.Continuation): Boolean {
        require(NativeOnboardingPolicy.canTransition(expected, next))
        return NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            var changed = false
            context.trainPilotDataStore.edit { prefs ->
                if ((prefs[KEY_ONBOARDING_128] ?: "complete") == expected) {
                    prefs[KEY_ONBOARDING_128] = next
                    prefs[KEY_ONBOARDING_PERMISSIONS_PENDING] = next != NativeOnboardingPolicy.WELCOME
                    changed = true
                }
            }
            changed
        }
    }

    /** Local final-step marker is committed with the profile/skip transition, never imported. */
    internal suspend fun finishOnboardingPermissions(ticket: NativeDataReplacement.Continuation): Boolean =
        NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            var changed = false
            context.trainPilotDataStore.edit { prefs ->
                if (prefs[KEY_ONBOARDING_PERMISSIONS_PENDING] == true &&
                    NativeOnboardingPolicy.destination(prefs[KEY_ONBOARDING_128] ?: "complete") == NativeOnboardingPolicy.Destination.HOME) {
                    prefs.remove(KEY_ONBOARDING_PERMISSIONS_PENDING)
                    changed = true
                }
            }
            changed
        }

    /** One atomic profile+completion write; never starts a program or touches a draft. */
    internal suspend fun completeOnboarding(expectedProfileJson: String, fields: Map<String, String>,
        ticket: NativeDataReplacement.Continuation): Boolean {
        val checked = NativeTrainingProfile.edit(JSONObject(expectedProfileJson), fields)
        return NativeDataReplacement.mutate(context) {
            ticket.requireCurrent(context)
            var changed = false
            context.trainPilotDataStore.edit { prefs ->
                if (prefs[KEY_ONBOARDING_128] == NativeOnboardingPolicy.IN_PROGRESS &&
                    (prefs[KEY_TRAINING_PROFILE] ?: "{}") == expectedProfileJson) {
                    prefs[KEY_TRAINING_PROFILE] = checked.toString()
                    prefs[KEY_ONBOARDING_128] = NativeOnboardingPolicy.COMPLETE
                    prefs[KEY_ONBOARDING_PERMISSIONS_PENDING] = true
                    changed = true
                }
            }
            changed
        }
    }

    suspend fun markMigrationComplete() {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { it[KEY_MIGRATION_V1371_COMPLETE] = true }
        }
    }

    suspend fun setGpsStartChoice(activityId: String, enabled: Boolean) {
        NativeDataReplacement.mutate(context) {
            require(com.repforge.app.NativeOutdoorStart.eligible(activityId, "distance", "km"))
        context.trainPilotDataStore.edit { prefs ->
            val choices = runCatching { JSONObject(prefs[KEY_GPS_START_CHOICES_216] ?: "{}") }.getOrElse { JSONObject() }
            prefs[KEY_GPS_START_CHOICES_216] = choices.put(activityId, enabled).toString()
        }
        }
    }

    private suspend fun requireTrainingModesEditable() {
        // Also protect paused sessions, ownership transfer and native execution
        // that may not be visible to the currently displayed UI.
        val noActiveWorkout = withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
            // PhoneWorkoutExecution.store is explicitly main-looper only.
            // Run this short, synchronous admission while holding metadata lease,
            // then leave the DataStore edit on its normal suspending IO path.
            val activeUi = com.repforge.app.ActiveWorkoutStore.current(context)
                ?.optBoolean("active") == true
            val execution = com.repforge.app.PhoneWorkoutExecution.store(context)
            check(!execution.restoreBlocked() && !execution.commandsSuspended()) {
                "Native workout execution is temporarily unavailable"
            }
            !activeUi && execution.snapshot()?.optBoolean("active") != true
        }
        check(noActiveWorkout) { "Finish the active workout before changing training modes" }
    }

    /**
     * Persists only an already approved v1 mode-settings change.
     * Raw JSON compare-and-set rejects previews based on obsolete settings; it never
     * modifies a workout, program prescription, draft or journal.
     * The caller must separately enforce explicit confirmation and active-session guards.
     */
    internal suspend fun saveApprovedTrainingModes197(expectedRaw: String?, approved: JSONObject?,
        expectedActiveProgramId: String? = null, restoringUndo: Boolean = false): Boolean {
        if (restoringUndo) {
            // Restoring a previously imported malformed document is permitted solely
            // if it is precisely the undo snapshot of the currently saved version.
            // The resolver still treats it as legacy; no malformed mode can activate.
            val previous = runCatching { expectedRaw?.let(::JSONObject) }
                .getOrNull()?.optJSONObject("undo")?.opt("previous")
            val expectedPrevious = (previous as? JSONObject)?.let {
                JSONObject(it.toString()).apply { remove("undo") }
            }
            require((previous == JSONObject.NULL && approved == null) ||
                (expectedPrevious != null && approved?.toString() == expectedPrevious.toString())) {
                "Undo did not match the last saved mode"
            }
        } else {
            require(approved == null || NativeTrainingModes.validForWrite(approved)) {
                "Invalid approved training modes configuration"
            }
        }
        val replacement = approved?.toString()
        return NativeDataReplacement.mutate(context) {
            requireTrainingModesEditable()
            var updated = false
            context.trainPilotDataStore.edit { prefs ->
                if (prefs[KEY_TRAINING_MODES_197] == expectedRaw &&
                    (expectedActiveProgramId == null || (prefs[KEY_ACTIVE_PROGRAM_ID] ?: "home-basic") == expectedActiveProgramId)) {
                    if (replacement == null) prefs.remove(KEY_TRAINING_MODES_197)
                    else prefs[KEY_TRAINING_MODES_197] = replacement
                    updated = true
                }
            }
            updated
        }
    }

    /** One atomic portable-settings update, invoked only after the Room import commits. */
    internal suspend fun importPortableSettings(data: JSONObject, replaceTrainingModesOnMissing: Boolean = false) {
        val source = data.optJSONObject("settings") ?: JSONObject()
        val language = source.optString(AppLanguagePreference.EXPORT_CODE_KEY).ifBlank { source.optString("language", source.optString("lang", data.optString("language"))) }
        val theme = importedTheme(data)
        val importedThemeKey = listOf(source.optString("themeKey"), data.optString("themeKey"), data.optString("themeAccent"))
            .firstOrNull { it.isNotBlank() }
        val incomingCustomThemes = source.optJSONArray("customThemes350")?.let { CustomThemeCodec.decode(it.toString()) }
        val preset = source.optJSONObject("intervalPreset110")?.let {
            com.repforge.app.NativeIntervalPreset.normalized(it, defaultAutoAdvance = false)
        }
        context.trainPilotDataStore.edit { prefs ->
            val importedScale = source.opt("fontScaleMultiplier")
            if (importedScale is Number && importedScale.toDouble().isFinite()) {
                prefs[KEY_FONT_SCALE_MULTIPLIER] = normalizeFontScale(importedScale.toDouble().coerceIn(1.0, 2.0).toFloat())
            }
            if (source.opt("compactPhoneMode") is Boolean) prefs[KEY_COMPACT_PHONE_MODE] = source.getBoolean("compactPhoneMode")
            MeasurementUnitPreferences.importPortable(prefs, source)
            if (language in AppLanguagePreference.SUPPORTED) AppLanguagePreference.write(prefs, language, source.optBoolean(AppLanguagePreference.EXPORT_KEY, false))
            if (data.optString("activeProgramId").isNotBlank()) prefs[KEY_ACTIVE_PROGRAM_ID] = data.getString("activeProgramId")
            val importedClarity = source.opt("glassClarity350")
            if (importedClarity is Number && importedClarity.toDouble().isFinite() &&
                importedClarity.toDouble() == importedClarity.toInt().toDouble() && importedClarity.toInt() in 0..100) {
                prefs[KEY_GLASS_CLARITY] = importedClarity.toInt()
            } else if (replaceTrainingModesOnMissing) prefs[KEY_GLASS_CLARITY] = DEFAULT_GLASS_CLARITY
            // 2809/1 B: only a validated private path (never image data); missing on a full restore = none.
            val importedBackdrop = source.opt(com.repforge.app.GlassBackdropImages.PORTABLE_KEY)
            if (importedBackdrop is String && (importedBackdrop.isEmpty() || com.repforge.app.GlassBackdropImages.isValidPath(importedBackdrop))) {
                if (importedBackdrop.isEmpty()) prefs.remove(KEY_GLASS_BACKDROP_IMAGE) else prefs[KEY_GLASS_BACKDROP_IMAGE] = importedBackdrop
            } else if (replaceTrainingModesOnMissing) prefs.remove(KEY_GLASS_BACKDROP_IMAGE)
            val previousCustomThemes = CustomThemeCodec.decode(prefs[KEY_CUSTOM_THEMES] ?: "[]")
            val customThemes = when {
                replaceTrainingModesOnMissing -> incomingCustomThemes ?: emptyList()
                incomingCustomThemes != null -> (previousCustomThemes + incomingCustomThemes).associateBy { it.key }.values.toList()
                else -> previousCustomThemes
            }
            if (incomingCustomThemes != null || replaceTrainingModesOnMissing) {
                prefs[KEY_CUSTOM_THEMES] = CustomThemeCodec.encode(customThemes)
            }
            val selectedCustom = customThemes.firstOrNull { it.key == importedThemeKey }
            when {
                selectedCustom != null -> writePaletteSelection(prefs,
                    requireNotNull(resolveCustomTheme(selectedCustom.draft, selectedCustom.key)).palette)
                importedThemeKey != null && isCustomThemeKey(importedThemeKey) ->
                    writePaletteSelection(prefs, TrainPilotPalettes.getById(1))
                theme != null && TrainPilotPalettes.getByKey(theme.key)?.isLiquidGlass == true ->
                    writePaletteSelection(prefs, requireNotNull(TrainPilotPalettes.getByKey(theme.key))
                        .withGlassClarity(prefs[KEY_GLASS_CLARITY] ?: DEFAULT_GLASS_CLARITY))
                theme != null -> {
                    prefs[KEY_THEME_KEY] = theme.key; prefs[KEY_THEME_ACCENT] = theme.accent
                    prefs[KEY_THEME_ACCENT2] = theme.accent2; prefs[KEY_THEME_FAMILY] = theme.family
                }
                isCustomThemeKey(prefs[KEY_THEME_KEY].orEmpty()) -> {
                    val retained = customThemes.firstOrNull { it.key == prefs[KEY_THEME_KEY] }
                    val palette = retained?.let { resolveCustomTheme(it.draft, it.key)?.palette }
                    writePaletteSelection(prefs, palette ?: TrainPilotPalettes.getById(1))
                }
            }
            if (source.has("restSeconds")) {
                prefs[KEY_REST_SECONDS] = source.optInt("restSeconds", 90).coerceIn(0, 3600)
                // Legacy backups used one rest value for both purposes.
                prefs[KEY_INTERVAL_REST_SECONDS] = prefs[KEY_REST_SECONDS]!!
                prefs[KEY_WORK_SECONDS] = source.optInt("workSeconds", 30).coerceIn(1, 3600)
                prefs[KEY_ROUNDS] = source.optInt("rounds", 1).coerceIn(1, 100)
                prefs[KEY_SOUND_ENABLED] = source.optBoolean("sound", true)
                prefs[KEY_VIBRATION_ENABLED] = source.optBoolean("vibration", true)
            }
            if (preset != null) {
                prefs[KEY_WORK_SECONDS] = preset.getInt("work"); prefs[KEY_INTERVAL_REST_SECONDS] = preset.getInt("rest")
                if (!source.has("restSeconds")) prefs[KEY_REST_SECONDS] = preset.getInt("rest")
                prefs[KEY_ROUNDS] = preset.getInt("rounds"); prefs[KEY_SOUND_ENABLED] = preset.getBoolean("sound")
                prefs[KEY_VIBRATION_ENABLED] = preset.getBoolean("vibration")
                prefs[KEY_INTERVAL_AUTO_ADVANCE] = preset.getBoolean("autoAdvance")
            } else if (source.opt("intervalAutoAdvance") is Boolean) {
                prefs[KEY_INTERVAL_AUTO_ADVANCE] = source.getBoolean("intervalAutoAdvance")
            }
            if (preset == null && source.opt("intervalRestSeconds") is Number) {
                prefs[KEY_INTERVAL_REST_SECONDS] = source.optInt("intervalRestSeconds", 90).coerceIn(0, 3600)
            }
            source.optJSONObject("progressionSteps")?.let { steps ->
                val portable = JSONObject()
                for (key in steps.keys()) {
                    val n = steps.optDouble(key, Double.NaN)
                    if (n.isFinite() && n in .25..10.0) portable.put(key, n)
                }
                prefs[KEY_PROGRESSION_STEPS] = portable.toString()
            }
            if (source.has("trainingModes197")) {
                // A valid JSON object is retained byte-for-byte at the field level
                // (unknown future keys included); the resolver handles malformed v1 safely.
                val mode = source.opt("trainingModes197")
                if (mode is JSONObject) prefs[KEY_TRAINING_MODES_197] = mode.toString()
                else prefs.remove(KEY_TRAINING_MODES_197)
            } else if (replaceTrainingModesOnMissing) {
                // Full restore of a legacy backup must not retain a newer local mode.
                prefs.remove(KEY_TRAINING_MODES_197)
            }
            if (source.has("hapticSetRecorded227")) prefs[KEY_HAPTIC_SET_RECORDED_227] = source.optBoolean("hapticSetRecorded227", true)
            if (source.has("healthBackupConsent")) prefs[KEY_HEALTH_BACKUP_CONSENT] = source.optBoolean("healthBackupConsent")
            if (source.has("autoWriteWorkoutToHealthConnect")) prefs[KEY_AUTO_WRITE_HC] = source.optBoolean("autoWriteWorkoutToHealthConnect")
            if (source.has("weightRange")) prefs[KEY_WEIGHT_RANGE] = source.optString("weightRange", "30")
            if (source.has("onboarding128")) prefs[KEY_ONBOARDING_128] =
                NativeOnboardingPolicy.normalizedImportedState(
                    source.optString("onboarding128", "complete"),
                    data.has("draft") && !data.isNull("draft"))
            else if (replaceTrainingModesOnMissing) prefs[KEY_ONBOARDING_128] = NativeOnboardingPolicy.COMPLETE
            if (replaceTrainingModesOnMissing) prefs.remove(KEY_ONBOARDING_PERMISSIONS_PENDING)
            // Main #128 profile is a separate document under portable settings,
            // not Google account identity. An explicit empty object clears it.
            if (source.has("profile")) {
                val profile = source.optJSONObject("profile")
                    ?: throw IllegalArgumentException("Invalid training profile")
                prefs[KEY_TRAINING_PROFILE] = NativeTrainingProfile.verified(profile).toString()
            }
            source.optJSONObject("gpsStartChoices216")?.let { choices ->
                val valid = JSONObject()
                for (key in choices.keys()) if (com.repforge.app.NativeOutdoorStart.eligible(key, "distance", "km") && choices.opt(key) is Boolean)
                    valid.put(key, choices.getBoolean(key))
                prefs[KEY_GPS_START_CHOICES_216] = valid.toString()
            }
            // Device identity and migration/runtime flags are local, never taken from a foreign backup.
        }
    }

    suspend fun resetAllSettingsForEraseLocal() {
        NativeDataReplacement.mutate(context) {
            context.trainPilotDataStore.edit { prefs ->
            prefs.clear()
            prefs[KEY_MIGRATION_V1371_COMPLETE] = true
            prefs[KEY_ONBOARDING_128] = NativeOnboardingPolicy.WELCOME
        }
        }
    }
}
