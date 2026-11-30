package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryRepositoryTest {

    @Test
    fun containsFullWorldCoverage() {
        assertTrue(
            "Expected >= 195 countries, got ${CountryRepository.allCountries.size}",
            CountryRepository.allCountries.size >= 195
        )
        val isoCodes = CountryRepository.allCountries.map { it.iso3 }
        assertEquals("ISO3 codes must be unique", isoCodes.size, isoCodes.distinct().size)
    }

    @Test
    fun threeLetterArabicPrefixReturnsCapital() {
        val france = CountryRepository.search("فرن").firstOrNull()
        assertNotNull(france)
        assertEquals("فرنسا", france?.country?.nameAr)
        assertEquals("باريس", france?.displayCapital)

        val egypt = CountryRepository.search("مصر").firstOrNull()
        assertNotNull(egypt)
        assertEquals("القاهرة", egypt?.displayCapital)

        val saudiNoAl = CountryRepository.search("سعو").firstOrNull()
        assertNotNull(saudiNoAl)
        assertEquals("السعودية", saudiNoAl?.country?.nameAr)
        assertEquals("الرياض", saudiNoAl?.displayCapital)

        val japanNoAl = CountryRepository.search("ياب").firstOrNull()
        assertNotNull(japanNoAl)
        assertEquals("اليابان", japanNoAl?.country?.nameAr)
        assertEquals("طوكيو", japanNoAl?.displayCapital)
    }

    @Test
    fun arabicNormalizationHandlesAlefAndTaMarbuta() {
        val germany = CountryRepository.search("الما").firstOrNull()
        assertNotNull(germany)
        assertEquals("ألمانيا", germany?.country?.nameAr)
        assertEquals("برلين", germany?.displayCapital)

        val emirates = CountryRepository.search("اما").firstOrNull()
        assertNotNull(emirates)
        assertEquals("الإمارات", emirates?.country?.nameAr)
        assertEquals("أبو ظبي", emirates?.displayCapital)
    }

    @Test
    fun englishAndIso3LookupWorks() {
        val egy = CountryRepository.search("egy").firstOrNull()
        assertNotNull(egy)
        assertEquals("Egypt", egy?.displayCountry)
        assertEquals("Cairo", egy?.displayCapital)

        val ksa = CountryRepository.search("ksa").firstOrNull()
        assertNotNull(ksa)
        assertEquals("Riyadh", ksa?.displayCapital)
    }

    @Test
    fun voiceQueryStripsFillerWords() {
        val match = CountryRepository.findByVoiceQuery("عاصمة اليابان")
        assertNotNull(match)
        assertEquals("طوكيو", match?.displayCapital)
    }

    @Test
    fun formatsTwoFlagEmojisFirstSplitSecondSolid() {
        val res = CountryRepository.formatFlagsSplitAndSolid("🇪🇬🇱🇧")
        assertNotNull(res)
        assertEquals("م ص ر لبنان", res?.formattedText)

        val spaced = CountryRepository.formatFlagsSplitAndSolid("🇸🇦 🇯🇴")
        assertEquals("ا ل س ع و د ي ة الأردن", spaced?.formattedText)

        // Turkmenistan + Bermuda (from user screenshot) and territory / UK subdivision flags
        val tmBm = CountryRepository.formatFlagsSplitAndSolid("🇹🇲🇧🇲")
        assertNotNull(tmBm)
        assertEquals("ت ر ك م ا ن س ت ا ن برمودا", tmBm?.formattedText)

        val bmTmWithMark = CountryRepository.formatFlagsSplitAndSolid("🇧🇲\u200F 🇹🇲")
        assertNotNull(bmTmWithMark)
        assertEquals("ب ر م و د ا تركمانستان", bmTmWithMark?.formattedText)

        val ukFlags = CountryRepository.formatFlagsSplitAndSolid("🏴󠁧󠁢󠁥󠁮󠁧󠁿🏴󠁧󠁢󠁳󠁣󠁴󠁿")
        assertNotNull(ukFlags)
        assertEquals("إ ن ج ل ت ر ا اسكتلندا", ukFlags?.formattedText)

        assertTrue(CountryRepository.allCountries.size >= 255)
        val flags = CountryRepository.allCountries.map { it.flag }
        assertEquals("Flag emojis must be unique", flags.size, flags.distinct().size)
        assertTrue(CountryRepository.trailingFlagsLength("نص 🇹🇲 🇧🇲") > 0)
    }
}
