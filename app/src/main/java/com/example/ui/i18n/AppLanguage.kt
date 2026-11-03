package com.example.ui.i18n

enum class AppLanguage(val code: String, val displayName: String, val nativeName: String) {
    MARATHI("mr", "Marathi", "मराठी"),
    ENGLISH("en", "English", "English");

    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MARATHI
        }
    }
}

enum class ThemeMode(val code: String, val labelMr: String, val labelEn: String) {
    SYSTEM("system", "सिस्टम प्रमाणे", "System Default"),
    LIGHT("light", "दिवस (Light)", "Light Mode"),
    DARK("dark", "रात्र (Dark)", "Dark Mode");

    companion object {
        fun fromCode(code: String): ThemeMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}
