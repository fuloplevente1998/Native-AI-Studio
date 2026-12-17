package com.repforge.app.localization

/**
 * FIXES 205 – the languages offered by the app-language picker (approved mockup A): the four built-in
 * languages, then the shipped overlay languages ([I18nOverlay.SHIPPED]). Names are each language's own name.
 */
data class AppLanguageOption(val code: String, val nativeName: String, val flag: String, val englishName: String)

object AppLanguageOptions {
    val BUILT_IN = listOf("hu", "en", "de", "ro")

    private val known = listOf(
        AppLanguageOption("hu", "Magyar", "🇭🇺", "Hungarian"),
        AppLanguageOption("en", "English", "🇬🇧", "English"),
        AppLanguageOption("de", "Deutsch", "🇩🇪", "German"),
        AppLanguageOption("ro", "Română", "🇷🇴", "Romanian"),
        AppLanguageOption("es", "Español", "🇪🇸", "Spanish"),
        AppLanguageOption("fr", "Français", "🇫🇷", "French"),
        AppLanguageOption("it", "Italiano", "🇮🇹", "Italian"),
        AppLanguageOption("pt", "Português (Brasil)", "🇧🇷", "Portuguese"),
        AppLanguageOption("pl", "Polski", "🇵🇱", "Polish"),
        AppLanguageOption("nl", "Nederlands", "🇳🇱", "Dutch"),
        AppLanguageOption("cs", "Čeština", "🇨🇿", "Czech"),
        AppLanguageOption("sk", "Slovenčina", "🇸🇰", "Slovak"),
        AppLanguageOption("hr", "Hrvatski", "🇭🇷", "Croatian"),
        AppLanguageOption("sv", "Svenska", "🇸🇪", "Swedish"),
        AppLanguageOption("tr", "Türkçe", "🇹🇷", "Turkish"),
        AppLanguageOption("uk", "Українська", "🇺🇦", "Ukrainian"),
        AppLanguageOption("ja", "日本語", "🇯🇵", "Japanese"),
        AppLanguageOption("ko", "한국어", "🇰🇷", "Korean"),
        AppLanguageOption("zh", "中文（简体）", "🇨🇳", "Chinese (Simplified)"),
        AppLanguageOption("id", "Bahasa Indonesia", "🇮🇩", "Indonesian"),
    )

    /** Built-in languages first, then the shipped overlays in the planned order. */
    val available: List<AppLanguageOption> get() = known.filter { it.code in BUILT_IN || it.code in I18nOverlay.SHIPPED }

    val codes: List<String> get() = available.map { it.code }

    fun option(code: String?): AppLanguageOption = available.firstOrNull { it.code == code } ?: known[1]

    /** The built-in language that carries [code]: overlays run on English. */
    fun base(code: String): String = if (code in BUILT_IN) code else "en"

    /** Phone/system language code -> offered code ("in" is Android's legacy code for Indonesian). */
    fun fromLanguage(language: String?): String? {
        val code = when (val lower = language?.lowercase(java.util.Locale.ROOT)) { "mo" -> "ro"; "in" -> "id"; else -> lower }
        return code?.takeIf { it in codes }
    }

    /** Case-insensitive search over the native, English name and code (picker search field). */
    fun matches(option: AppLanguageOption, query: String): Boolean {
        val q = query.trim()
        return q.isEmpty() || option.nativeName.contains(q, true) || option.englishName.contains(q, true) || option.code.equals(q, true)
    }
}
