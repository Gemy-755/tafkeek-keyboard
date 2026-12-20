package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiRepositoryTest {

    @Test
    fun hasComprehensiveEmojiCoverageAcrossCategories() {
        assertTrue(
            "Expected >= 600 emojis, got ${EmojiRepository.allEmojis.size}",
            EmojiRepository.allEmojis.size >= 600
        )
        for (cat in EmojiCategory.values()) {
            assertTrue("Category ${cat.name} must not be empty", EmojiRepository.emojisForCategory(cat).isNotEmpty())
        }
    }

    @Test
    fun extractsZwjSkinToneKeycapsAndFlags() {
        assertEquals(listOf("❤️", "🔥"), EmojiRepository.extractEmojis("❤️🔥"))
        assertEquals(listOf("🍎", "🚗"), EmojiRepository.extractEmojis("🍎 🚗"))
        assertEquals(listOf("❤️‍🔥", "👍🏽"), EmojiRepository.extractEmojis("❤️‍🔥👍🏽"))
        assertEquals(listOf("1️⃣", "⚽"), EmojiRepository.extractEmojis("1️⃣⚽"))
        assertEquals(listOf("🇪🇬", "🇱🇧"), EmojiRepository.extractEmojis("🇪🇬🇱🇧"))
    }

    @Test
    fun formatsEmojisFirstSplitSecondSolid() {
        val appleCar = EmojiRepository.formatEmojisSplitAndSolid("🍎🚗")
        assertNotNull(appleCar)
        assertEquals("ت ف ا ح ة سيارة", appleCar?.formattedText)

        val lionCrown = EmojiRepository.formatEmojisSplitAndSolid("🦁 👑")
        assertNotNull(lionCrown)
        assertEquals("أ س د تاج", lionCrown?.formattedText)

        val skinToneSupport = EmojiRepository.formatEmojisSplitAndSolid("👍🏽🚗")
        assertNotNull(skinToneSupport)
        assertEquals("إ ع ج ا ب سيارة", skinToneSupport?.formattedText)

        val doubleSpace = EmojiRepository.formatEmojisSplitAndSolid("🔥❄️", WordSpacingMode.DOUBLE_SPACE)
        assertEquals("ن ا ر  ثلج", doubleSpace?.formattedText)
    }

    @Test
    fun searchesEmojisByArabicAndEnglishAndFindsTrailingSpan() {
        val apple = EmojiRepository.search("تفاح").firstOrNull()
        assertNotNull(apple)
        assertEquals("🍎", apple?.entry?.emoji)

        val rocket = EmojiRepository.search("rocket").firstOrNull()
        assertNotNull(rocket)
        assertEquals("🚀", rocket?.entry?.emoji)

        assertTrue(EmojiRepository.trailingEmojisLength("نص 🍎 🚗") > 0)
    }

    @Test
    fun formatsCountryFlagsAndMixedEmojisFirstSplitSecondSolid() {
        assertEquals("م ص ر لبنان", EmojiRepository.formatEmojisSplitAndSolid("🇪🇬🇱🇧")?.formattedText)
        assertEquals("ت ر ك م ا ن س ت ا ن برمودا", EmojiRepository.formatEmojisSplitAndSolid("🇹🇲🇧🇲")?.formattedText)
        assertEquals("م ص ر تفاحة", EmojiRepository.formatEmojisSplitAndSolid("🇪🇬🍎")?.formattedText)
        assertEquals("ت ف ا ح ة مصر", EmojiRepository.formatEmojisSplitAndSolid("🍎🇪🇬")?.formattedText)
        assertEquals("م ص ر لبنان", EmojiRepository.formatEmojisSplitAndSolid("مصر لبنان")?.formattedText)
    }

    @Test
    fun supportsBothSplitBothSolidAndSplitPlusSolidModes() {
        assertEquals(
            "ت ف ا ح ة سيارة",
            EmojiRepository.formatEmojisSplitAndSolid("🍎🚗", formatMode = EmojiFormatMode.SPLIT_AND_SOLID)?.formattedText
        )
        assertEquals(
            "ت ف ا ح ة س ي ا ر ة",
            EmojiRepository.formatEmojisSplitAndSolid("🍎🚗", formatMode = EmojiFormatMode.BOTH_SPLIT)?.formattedText
        )
        assertEquals(
            "تفاحة سيارة",
            EmojiRepository.formatEmojisSplitAndSolid("🍎🚗", formatMode = EmojiFormatMode.BOTH_SOLID)?.formattedText
        )
        assertEquals(
            "م ص ر  ل ب ن ا ن",
            EmojiRepository.formatEmojisSplitAndSolid("🇪🇬🇱🇧", WordSpacingMode.DOUBLE_SPACE, EmojiFormatMode.BOTH_SPLIT)?.formattedText
        )
        assertEquals(
            "مصر  لبنان",
            EmojiRepository.formatEmojisSplitAndSolid("🇪🇬🇱🇧", WordSpacingMode.DOUBLE_SPACE, EmojiFormatMode.BOTH_SOLID)?.formattedText
        )
    }
}
