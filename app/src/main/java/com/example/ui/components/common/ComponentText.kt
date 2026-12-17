package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.model.AppLanguage

internal fun tr(lang: AppLanguage, hu: String, en: String, de: String, ro: String): String = when (lang) {
    AppLanguage.HU -> hu
    AppLanguage.EN -> I18nOverlay.en(en)
    AppLanguage.DE -> de
    AppLanguage.RO -> ro
}
