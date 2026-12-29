package com.arzunotch.app.core.storage

import android.content.Context
import android.content.SharedPreferences
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandProfile
import com.arzunotch.app.features.island.IslandUiState

object IslandPrefs {
    private const val PREF_NAME = "arzu_notch_prefs"

    private const val KEY_ENABLED = "is_enabled"
    private const val KEY_PROFILE = "profile"
    private const val KEY_PRESET = "preset"
    private const val KEY_OFFSET_X = "offset_x"
    private const val KEY_OFFSET_Y = "offset_y"
    private const val KEY_WIDTH = "width"
    private const val KEY_HEIGHT = "height"
    private const val KEY_RADIUS = "corner_radius"
    private const val KEY_ANIM_DURATION = "anim_duration"
    private const val KEY_BG_COLOR = "bg_color"
    private const val KEY_HAPTIC = "is_haptic"
    private const val KEY_HIDE_LANDSCAPE = "hide_landscape"
    private const val KEY_REPLACE_STATUS_BAR = "replace_status_bar"
    private const val KEY_DISABLED_MODULES = "disabled_modules"
    private const val KEY_OTP_ENABLED = "otp_enabled"

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                    )
                }
            }
        }
    }

    fun loadInto(base: IslandUiState): IslandUiState {
        val sp = prefs ?: return base
        val profile = sp.getString(KEY_PROFILE, null)?.let {
            runCatching { IslandProfile.valueOf(it) }.getOrNull()
        } ?: base.profile
        val preset = sp.getString(KEY_PRESET, null)?.let {
            runCatching { CutoutPreset.valueOf(it) }.getOrNull()
        } ?: base.preset

        return base.copy(
            isEnabled = sp.getBoolean(KEY_ENABLED, base.isEnabled),
            profile = profile,
            preset = preset,
            offsetXDp = sp.getFloat(KEY_OFFSET_X, base.offsetXDp),
            offsetYDp = sp.getFloat(KEY_OFFSET_Y, base.offsetYDp),
            widthDp = sp.getFloat(KEY_WIDTH, base.widthDp),
            heightDp = sp.getFloat(KEY_HEIGHT, base.heightDp),
            cornerRadiusDp = sp.getFloat(KEY_RADIUS, base.cornerRadiusDp),
            animDurationMs = sp.getInt(KEY_ANIM_DURATION, base.animDurationMs),
            bgColorHex = sp.getLong(KEY_BG_COLOR, base.bgColorHex),
            isHapticEnabled = sp.getBoolean(KEY_HAPTIC, base.isHapticEnabled),
            hideInLandscape = sp.getBoolean(KEY_HIDE_LANDSCAPE, base.hideInLandscape),
            replaceStatusBar = sp.getBoolean(KEY_REPLACE_STATUS_BAR, base.replaceStatusBar)
        )
    }

    fun saveIslandState(state: IslandUiState) {
        prefs?.edit()
            ?.putBoolean(KEY_ENABLED, state.isEnabled)
            ?.putString(KEY_PROFILE, state.profile.name)
            ?.putString(KEY_PRESET, state.preset.name)
            ?.putFloat(KEY_OFFSET_X, state.offsetXDp)
            ?.putFloat(KEY_OFFSET_Y, state.offsetYDp)
            ?.putFloat(KEY_WIDTH, state.widthDp)
            ?.putFloat(KEY_HEIGHT, state.heightDp)
            ?.putFloat(KEY_RADIUS, state.cornerRadiusDp)
            ?.putInt(KEY_ANIM_DURATION, state.animDurationMs)
            ?.putLong(KEY_BG_COLOR, state.bgColorHex)
            ?.putBoolean(KEY_HAPTIC, state.isHapticEnabled)
            ?.putBoolean(KEY_HIDE_LANDSCAPE, state.hideInLandscape)
            ?.putBoolean(KEY_REPLACE_STATUS_BAR, state.replaceStatusBar)
            ?.apply()
    }

    fun isModuleEnabled(id: String, defaultEnabled: Boolean = true): Boolean {
        val sp = prefs ?: return defaultEnabled
        if (id == "otp") {
            return sp.getBoolean(KEY_OTP_ENABLED, false)
        }
        val disabled = sp.getStringSet(KEY_DISABLED_MODULES, emptySet()).orEmpty()
        return !disabled.contains(id)
    }

    fun setModuleEnabled(id: String, enabled: Boolean) {
        val sp = prefs ?: return
        if (id == "otp") {
            sp.edit().putBoolean(KEY_OTP_ENABLED, enabled).apply()
            return
        }
        val current = HashSet(sp.getStringSet(KEY_DISABLED_MODULES, emptySet()).orEmpty())
        if (enabled) current.remove(id) else current.add(id)
        sp.edit().putStringSet(KEY_DISABLED_MODULES, current).apply()
    }
}