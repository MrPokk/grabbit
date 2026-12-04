package com.grabbit.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.grabbit.core.Languages

/**
 * Applies the per-app locale. Lives in `ui`, not `core`: it mutates global `AppCompatDelegate` state.
 * `null` clears the per-app locale so the system language is used; a tag falls back via [Languages.tagOf].
 */
fun applyLanguage(tag: String?) {
    if (tag == null) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    } else {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(Languages.tagOf(tag)))
    }
}
