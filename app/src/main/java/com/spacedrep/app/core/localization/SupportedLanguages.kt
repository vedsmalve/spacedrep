package com.spacedrep.app.core.localization

import androidx.compose.runtime.Immutable

@Immutable
data class SupportedLanguage(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val isIndianScheduled: Boolean,
    val isRtl: Boolean = false
)

/**
 * Authoritative registry of all 32 supported SpacedRep languages:
 * 22 Indian Scheduled Languages + 10 International Languages.
 * Uses canonical BCP 47 tag "id" for Indonesian (never obsolete "in").
 */
object SupportedLanguages {

    val RTL_LANGUAGE_CODES: Set<String> = setOf("ar", "ur", "ks", "sd")

    val ALL: List<SupportedLanguage> = listOf(
        // International Languages (10)
        SupportedLanguage("en", "English", "English", isIndianScheduled = false),
        SupportedLanguage("hi", "हिन्दी", "Hindi", isIndianScheduled = true),
        SupportedLanguage("mr", "मराठी", "Marathi", isIndianScheduled = true),
        SupportedLanguage("bn", "বাংলা", "Bengali", isIndianScheduled = true),
        SupportedLanguage("ta", "தமிழ்", "Tamil", isIndianScheduled = true),
        SupportedLanguage("te", "తెలుగు", "Telugu", isIndianScheduled = true),
        SupportedLanguage("gu", "ગુજરાતી", "Gujarati", isIndianScheduled = true),
        SupportedLanguage("kn", "ಕನ್ನಡ", "Kannada", isIndianScheduled = true),
        SupportedLanguage("ml", "മലയാളം", "Malayalam", isIndianScheduled = true),
        SupportedLanguage("pa", "ਪੰਜਾਬੀ", "Punjabi", isIndianScheduled = true),
        SupportedLanguage("or", "ଓଡ଼ିଆ", "Odia", isIndianScheduled = true),
        SupportedLanguage("as", "অসমীয়া", "Assamese", isIndianScheduled = true),
        SupportedLanguage("ur", "اردو", "Urdu", isIndianScheduled = true, isRtl = true),
        SupportedLanguage("ne", "नेपाली", "Nepali", isIndianScheduled = true),
        SupportedLanguage("sa", "संस्कृतम्", "Sanskrit", isIndianScheduled = true),
        SupportedLanguage("kok", "कोंकणी", "Konkani", isIndianScheduled = true),
        SupportedLanguage("mai", "मैथिली", "Maithili", isIndianScheduled = true),
        SupportedLanguage("doi", "डोगरी", "Dogri", isIndianScheduled = true),
        SupportedLanguage("brx", "बड़ो", "Bodo", isIndianScheduled = true),
        SupportedLanguage("mni", "ꯃꯩꯇꯩꯂꯣꯟ", "Manipuri (Meitei)", isIndianScheduled = true),
        SupportedLanguage("sat", "ᱥᱟᱱᱛᱟᱲᱤ", "Santali", isIndianScheduled = true),
        SupportedLanguage("ks", "کٲشُر", "Kashmiri", isIndianScheduled = true, isRtl = true),
        SupportedLanguage("sd", "سنڌي", "Sindhi", isIndianScheduled = true, isRtl = true),
        SupportedLanguage("es", "Español", "Spanish", isIndianScheduled = false),
        SupportedLanguage("fr", "Français", "French", isIndianScheduled = false),
        SupportedLanguage("de", "Deutsch", "German", isIndianScheduled = false),
        SupportedLanguage("pt", "Português", "Portuguese", isIndianScheduled = false),
        SupportedLanguage("ja", "日本語", "Japanese", isIndianScheduled = false),
        SupportedLanguage("ko", "한국어", "Korean", isIndianScheduled = false),
        SupportedLanguage("zh-CN", "简体中文", "Simplified Chinese", isIndianScheduled = false),
        SupportedLanguage("ar", "العربية", "Arabic", isIndianScheduled = false, isRtl = true),
        SupportedLanguage("id", "Bahasa Indonesia", "Indonesian", isIndianScheduled = false)
    )

    val ALL_TAGS: Set<String> = ALL.map { it.tag }.toSet()

    fun normalizeTag(rawTag: String?): String {
        val cleaned = rawTag?.trim()?.replace('_', '-').orEmpty()
        if (cleaned.isEmpty()) return "en"
        val lower = cleaned.lowercase()
        return when {
            lower == "in" || lower.startsWith("in-") || lower == "id" || lower.startsWith("id-") -> "id"
            lower == "zh-cn" || lower == "zh-hans" || lower == "zh-hans-cn" || lower == "zh" -> "zh-CN"
            lower.startsWith("mni") -> "mni"
            lower.startsWith("sat") -> "sat"
            lower.startsWith("brx") -> "brx"
            lower.startsWith("doi") -> "doi"
            lower.startsWith("kok") -> "kok"
            lower.startsWith("mai") -> "mai"
            else -> {
                val exact = ALL.firstOrNull { it.tag.equals(cleaned, ignoreCase = true) }
                if (exact != null) return exact.tag
                val primary = lower.substringBefore('-')
                ALL.firstOrNull { it.tag.equals(primary, ignoreCase = true) }?.tag ?: "en"
            }
        }
    }

    fun findByTag(tag: String?): SupportedLanguage {
        val normalized = normalizeTag(tag)
        return ALL.firstOrNull { it.tag.equals(normalized, ignoreCase = true) } ?: ALL.first()
    }

    fun isRtl(tag: String?): Boolean {
        val normalized = normalizeTag(tag)
        val primary = normalized.lowercase().substringBefore('-')
        return primary in RTL_LANGUAGE_CODES
    }

    fun search(query: String): List<SupportedLanguage> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return ALL
        return ALL.filter {
            it.nativeName.lowercase().contains(q) ||
                it.englishName.lowercase().contains(q) ||
                it.tag.lowercase().contains(q)
        }
    }
}
