package com.spacedrep.app.core.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationSupportTest {

    @Test
    fun testAllThirtyTwoSupportedLanguagesAreRegisteredWithUniqueTagsAndNativeNames() {
        assertEquals(32, SupportedLanguages.ALL.size)
        assertEquals(32, SupportedLanguages.ALL_TAGS.size)
        assertEquals(22, SupportedLanguages.ALL.count { it.isIndianScheduled })
        assertEquals(10, SupportedLanguages.ALL.count { !it.isIndianScheduled })

        SupportedLanguages.ALL.forEach { lang ->
            assertTrue("Native name empty for ${lang.tag}", lang.nativeName.isNotBlank())
            assertTrue("English name empty for ${lang.tag}", lang.englishName.isNotBlank())
        }
    }

    @Test
    fun testCanonicalIndonesianIdentifierAndObsoleteInNormalization() {
        assertTrue(SupportedLanguages.ALL_TAGS.contains("id"))
        assertFalse("Obsolete Indonesian code 'in' must never be listed", SupportedLanguages.ALL_TAGS.contains("in"))
        assertEquals("id", SupportedLanguages.normalizeTag("in"))
        assertEquals("id", SupportedLanguages.normalizeTag("in-ID"))
        assertEquals("id", SupportedLanguages.normalizeTag("id"))
        assertEquals("id", SupportedLanguages.normalizeTag("id_ID"))
    }

    @Test
    fun testChineseScriptAndRegionalBcp47Normalization() {
        assertEquals("zh-CN", SupportedLanguages.normalizeTag("zh-CN"))
        assertEquals("zh-CN", SupportedLanguages.normalizeTag("zh-Hans"))
        assertEquals("zh-CN", SupportedLanguages.normalizeTag("zh-Hans-CN"))
        assertEquals("brx", SupportedLanguages.normalizeTag("brx_IN"))
        assertEquals("mni", SupportedLanguages.normalizeTag("mni-Mtei"))
        assertEquals("en", SupportedLanguages.normalizeTag(null))
        assertEquals("en", SupportedLanguages.normalizeTag("xx-UNKNOWN"))
    }

    @Test
    fun testRtlDetectionCoversExactFourRtlLanguagesOnly() {
        val rtlTags = setOf("ar", "ur", "ks", "sd")
        SupportedLanguages.ALL.forEach { lang ->
            val expectedRtl = lang.tag in rtlTags
            assertEquals("Mismatch RTL for ${lang.tag}", expectedRtl, lang.isRtl)
            assertEquals("Mismatch isRtl() for ${lang.tag}", expectedRtl, SupportedLanguages.isRtl(lang.tag))
        }
        assertTrue(SupportedLanguages.isRtl("ar-SA"))
        assertTrue(SupportedLanguages.isRtl("ur_PK"))
        assertFalse(SupportedLanguages.isRtl("hi"))
        assertFalse(SupportedLanguages.isRtl("mr"))
    }

    @Test
    fun testInstantSearchMatchesNativeScriptEnglishNameAndCode() {
        assertEquals(32, SupportedLanguages.search("").size)

        val marathiByNative = SupportedLanguages.search("मराठी")
        assertTrue(marathiByNative.any { it.tag == "mr" })

        val tamilByEnglish = SupportedLanguages.search("Tamil")
        assertEquals(listOf("ta"), tamilByEnglish.map { it.tag })

        val indonesianByTag = SupportedLanguages.search("id")
        assertTrue(indonesianByTag.any { it.tag == "id" })
    }
}
