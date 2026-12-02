package com.example.localization

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String
) {
    TAMIL("ta", "தமிழ்", "Tamil"),
    ENGLISH("en", "English", "English"),
    HINDI("hi", "हिन्दी", "Hindi"),
    MALAYALAM("ml", "മലയാളം", "Malayalam"),
    TELUGU("te", "తెలుగు", "Telugu"),
    KANNADA("kn", "ಕನ್ನಡ", "Kannada"),
    MARATHI("mr", "मराठी", "Marathi"),
    BENGALI("bn", "বাংলা", "Bengali");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.find { it.code == code } ?: ENGLISH
    }
}
