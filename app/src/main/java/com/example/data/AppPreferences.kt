package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class BusinessProfile(
    val brandName: String = "علامتي التجارية",
    val industry: String = "التجارة الإلكترونية والتقنية",
    val isDarkTheme: Boolean = true,
    val instantNotificationsEnabled: Boolean = true,
    val lastGlobalScanAt: Long? = null,
)

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("rased_business_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): BusinessProfile = BusinessProfile(
        brandName = prefs.getString(KEY_BRAND_NAME, "علامتي التجارية").orEmpty().ifBlank { "علامتي التجارية" },
        industry = prefs.getString(KEY_INDUSTRY, "التجارة الإلكترونية والتقنية").orEmpty()
            .ifBlank { "التجارة الإلكترونية والتقنية" },
        isDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
        instantNotificationsEnabled = prefs.getBoolean(KEY_INSTANT_ALERTS, true),
        lastGlobalScanAt = prefs.getLong(KEY_LAST_SCAN, 0L).takeIf { it > 0L },
    )

    fun saveBrandProfile(brandName: String, industry: String) {
        prefs.edit()
            .putString(KEY_BRAND_NAME, brandName.trim().ifBlank { "علامتي التجارية" })
            .putString(KEY_INDUSTRY, industry.trim().ifBlank { "الأعمال والتجارة" })
            .apply()
    }

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun setInstantNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INSTANT_ALERTS, enabled).apply()
    }

    fun setLastGlobalScanAt(timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_SCAN, timestamp).apply()
    }

    private companion object {
        const val KEY_BRAND_NAME = "brand_name"
        const val KEY_INDUSTRY = "industry"
        const val KEY_DARK_THEME = "dark_theme"
        const val KEY_INSTANT_ALERTS = "instant_alerts_enabled"
        const val KEY_LAST_SCAN = "last_global_scan_at"
    }
}
