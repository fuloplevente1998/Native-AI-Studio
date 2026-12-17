package com.example.ui.screens
import com.repforge.app.localization.I18nOverlay

internal fun trL(lang: com.example.model.AppLanguage, hu: String, en: String, de: String, ro: String): String = when (lang) {
    com.example.model.AppLanguage.HU -> hu
    com.example.model.AppLanguage.EN -> I18nOverlay.en(en)
    com.example.model.AppLanguage.DE -> de
    com.example.model.AppLanguage.RO -> ro
}
