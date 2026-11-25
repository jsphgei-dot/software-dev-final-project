package com.jsphgeiger.ytdownloadium.ui.settings

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import com.jsphgeiger.ytdownloadium.R

class SettingsFragment : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
    }
}
