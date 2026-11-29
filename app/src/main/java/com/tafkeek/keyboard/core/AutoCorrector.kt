package com.tafkeek.keyboard.core

import kotlin.math.abs
import kotlin.math.min

data class AutoCorrectResult(
    val replacement: String?,
    val suggestions: List<String>
)

object AutoCorrector {

    // Direct common Arabic typos / missing hamza / common colloquial mistakes -> exact correction
    private val arabicDirectFixes: Map<String, String> = mapOf(
        "انا" to "أنا",
        "انت" to "أنت",
        "انتي" to "أنتِ",
        "انتم" to "أنتم",
        "احمد" to "أحمد",
        "اكثر" to "أكثر",
        "اقل" to "أقل",
        "افضل" to "أفضل",
        "اول" to "أول",
        "اخر" to "آخر",
        "ايضا" to "أيضاً",
        "ايضاً" to "أيضاً",
        "احيانا" to "أحياناً",
        "اهلا" to "أهلاً",
        "شكرا" to "شكراً",
        "عفوا" to "عفواً",
        "جدا" to "جداً",
        "فعلا" to "فعلاً",
        "طبعا" to "طبعاً",
        "دائما" to "دائماً",
        "ابدا" to "أبداً",
        "مثلا" to "مثلاً",
        "تقريبا" to "تقريباً",
        "حقا" to "حقاً",
        "اسف" to "آسف",
        "الان" to "الآن",
        "الى" to "إلى",
        "الي" to "إلى",
        "اذا" to "إذا",
        "ان" to "أن",
        "لان" to "لأن",
        "لانه" to "لأنه",
        "لاكن" to "لكن",
        "لكنن" to "لكن",
        "هاذا" to "هذا",
        "هزا" to "هذا",
        "هاذه" to "هذه",
        "هزه" to "هذه",
        "هذى" to "هذه",
        "هؤلاء" to "هؤلاء",
        "هاؤلاء" to "هؤلاء",
        "ذالك" to "ذلك",
        "كذالك" to "كذلك",
        "اللذي" to "الذي",
        "اللتي" to "التي",
        "الذى" to "الذي",
        "التى" to "التي",
        "علشان" to "عشان",
        "انشاءالله" to "إن شاء الله",
        "ماشاءالله" to "ما شاء الله",
        "اللسلام" to "السلام",
        "السلاام" to "السلام",
        "اسلام" to "السلام",
        "علليكم" to "عليكم",
        "عليكوم" to "عليكم",
        "عيكم" to "عليكم",
        "اسلم" to "أسلم",
        "ورحمه" to "ورحمة",
        "وبركاته" to "وبركاته",
        "مرحبا" to "مرحباً",
        "مرحباا" to "مرحباً",
        "اهلاا" to "أهلاً",
        "شكراا" to "شكراً",
        "مسا" to "مساء",
        "صباح" to "صباح",
        "الحمدلله" to "الحمد لله",
        "يارب" to "يا رب",
        "معلش" to "معلش",
        "ازيك" to "إزيك",
        "ازاى" to "إزاي",
        "ايه" to "إيه",
        "ازاي" to "إزاي",
        "امتى" to "إمتى",
        "انتا" to "أنت",
        "هوا" to "هو",
        "هيا" to "هي",
        "اللى" to "اللي",
        "انهارده" to "النهاردة",
        "النهارده" to "النهاردة",
        "المهم" to "المهم",
        "انترنت" to "إنترنت",
        "موبايل" to "موبايل",
        "برنامج" to "برنامج",
        "برنامح" to "برنامج",
        "اعدادات" to "إعدادات",
        "الاعدادات" to "الإعدادات",
        "تطبيق" to "تطبيق",
        "تطبق" to "تطبيق",
        "كيبورد" to "كيبورد"
    )

    // High-frequency Arabic vocabulary for prefix completion and fuzzy correction
    private val arabicDictionary: List<String> = listOf(
        "السلام", "عليكم", "ورحمة", "الله", "وبركاته", "صباح", "الخير", "مساء", "النور",
        "أهلاً", "مرحباً", "كيف", "حالك", "الحمد", "بخير", "شكراً", "جزيلاً", "عفواً",
        "من", "فضلك", "لو", "سمحت", "نعم", "لا", "ربما", "طبعاً", "أكيد", "حسناً",
        "أنا", "أنت", "هو", "هي", "نحن", "هم", "هذا", "هذه", "ذلك", "تلك",
        "الذي", "التي", "الذين", "إلى", "على", "في", "عن", "مع", "عند", "بين",
        "قبل", "بعد", "تحت", "فوق", "أمام", "خلف", "اليوم", "غداً", "أمس", "الآن",
        "دائماً", "أحياناً", "أبداً", "جداً", "كثير", "قليل", "أكثر", "أقل", "أفضل",
        "جديد", "قديم", "كبير", "صغير", "جميل", "رائع", "ممتاز", "سريع", "بطيء",
        "مهم", "سهل", "صعب", "صحيح", "خطأ", "ممكن", "مستحيل", "واضح", "جاهز",
        "البيت", "العمل", "المدرسة", "الجامعة", "الشارع", "المدينة", "البلد", "العالم",
        "الوقت", "الساعة", "اليوم", "الأسبوع", "الشهر", "السنة", "الحياة", "الناس",
        "الصديق", "الأهل", "الأسرة", "الوالد", "الوالدة", "الأخ", "الأخت", "الابن",
        "الطعام", "الماء", "القهوة", "الشاي", "الكتاب", "القلم", "الهاتف", "الرسالة",
        "الصوت", "الصورة", "الفيديو", "الإنترنت", "التطبيق", "البرنامج", "الإعدادات",
        "السؤال", "الجواب", "الموضوع", "الفكرة", "الخبر", "الاسم", "الرقم", "العنوان",
        "مصر", "القاهرة", "الإسكندرية", "السعودية", "الرياض", "جدة", "مكة", "الإمارات",
        "دبي", "أبو ظبي", "الكويت", "قطر", "البحرين", "عمان", "الأردن", "فلسطين",
        "لبنان", "سوريا", "العراق", "المغرب", "الجزائر", "تونس", "ليبيا", "السودان",
        "أريد", "أحب", "أحتاج", "أعرف", "أفهم", "أعتقد", "أظن", "أشعر", "أرى",
        "أسمع", "أقول", "أكتب", "أقرأ", "أعمل", "أذهب", "آتي", "أرسل", "أفتح",
        "انتظر", "تفضل", "مبروك", "بالتوفيق", "مع السلامة", "تصبح على خير"
    )

    private val arabicWordSet: Set<String> = arabicDictionary.toSet()

    // Direct common English typos -> correction
    private val englishDirectFixes: Map<String, String> = mapOf(
        "teh" to "the",
        "hte" to "the",
        "adn" to "and",
        "nad" to "and",
        "taht" to "that",
        "wiht" to "with",
        "wtih" to "with",
        "form" to "form",
        "fomr" to "from",
        "thsi" to "this",
        "tihs" to "this",
        "recieve" to "receive",
        "beleive" to "believe",
        "seperate" to "separate",
        "definately" to "definitely",
        "occured" to "occurred",
        "untill" to "until",
        "adress" to "address",
        "becuase" to "because",
        "beacuse" to "because",
        "freind" to "friend",
        "tommorow" to "tomorrow",
        "tomorow" to "tomorrow",
        "langauge" to "language",
        "messge" to "message",
        "mesage" to "message",
        "keybaord" to "keyboard",
        "keybord" to "keyboard",
        "im" to "I'm",
        "dont" to "don't",
        "doesnt" to "doesn't",
        "didnt" to "didn't",
        "cant" to "can't",
        "wont" to "won't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "youre" to "you're",
        "theyre" to "they're",
        "ive" to "I've",
        "id" to "I'd",
        "ill" to "I'll",
        "helol" to "hello",
        "helo" to "hello",
        "thnaks" to "thanks",
        "thanx" to "thanks",
        "plese" to "please",
        "plz" to "please",
        "sorrry" to "sorry",
        "sory" to "sorry"
    )

    private val englishDictionary: List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I",
        "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "hi", "thanks", "thank", "please", "sorry", "welcome", "morning", "night",
        "today", "tomorrow", "yesterday", "friend", "family", "home", "phone", "message",
        "keyboard", "settings", "language", "voice", "country", "capital", "world", "great",
        "happy", "love", "need", "help", "right", "best", "better", "sure", "ready"
    )

    private val englishWordSet: Set<String> = englishDictionary.map { it.lowercase() }.toSet()

    /**
     * Suggests completions & corrections for the word currently being typed.
     */
    fun suggest(word: String): AutoCorrectResult {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return AutoCorrectResult(null, emptyList())

        val isArabic = CountryRepository.isArabicText(trimmed)
        return if (isArabic) suggestArabic(trimmed) else suggestEnglish(trimmed)
    }

    /**
     * Returns auto-corrected replacement when user finishes a word (e.g. presses Space),
     * or null if the word is already valid or no confident correction exists.
     */
    fun autoCorrectWord(word: String): String? {
        val trimmed = word.trim()
        if (trimmed.length < 2) return null
        return suggest(trimmed).replacement
    }

    /**
     * Auto-corrects every whitespace-separated word in a sentence (useful for Sentence Buffer).
     */
    fun autoCorrectSentence(sentence: String): String {
        if (sentence.isBlank()) return sentence
        return sentence.trim().split(Regex("\\s+")).joinToString(" ") { token ->
            autoCorrectWord(token) ?: token
        }
    }

    private fun suggestArabic(word: String): AutoCorrectResult {
        val collapsed = word.replace(Regex("(.)\\1{2,}"), "$1")
        val lookupWord = if (collapsed != word && (arabicDirectFixes.containsKey(collapsed) || arabicWordSet.contains(collapsed))) {
            collapsed
        } else {
            word
        }

        val direct = arabicDirectFixes[lookupWord]
        if (direct != null && direct != word) {
            val prefixMatches = arabicDictionary
                .filter { it.startsWith(lookupWord) && it != direct }
                .take(3)
            return AutoCorrectResult(
                replacement = direct,
                suggestions = (listOf(direct) + prefixMatches).distinct()
            )
        }

        if (arabicWordSet.contains(lookupWord)) {
            val completions = arabicDictionary
                .filter { it.startsWith(lookupWord) && it != lookupWord }
                .take(3)
            return AutoCorrectResult(
                replacement = if (lookupWord != word) lookupWord else null,
                suggestions = (listOf(lookupWord) + completions).distinct()
            )
        }

        val normWord = CountryRepository.normalizeArabic(word)
        val normalizedExact = arabicDictionary.firstOrNull {
            CountryRepository.normalizeArabic(it) == normWord
        }
        if (normalizedExact != null && normalizedExact != word) {
            return AutoCorrectResult(
                replacement = normalizedExact,
                suggestions = listOf(normalizedExact)
            )
        }

        val prefixMatches = arabicDictionary
            .filter { CountryRepository.normalizeArabic(it).startsWith(normWord) }
            .take(4)

        var fuzzyReplacement: String? = null
        val fuzzyMatches = if (word.length >= 3) {
            arabicDictionary
                .map { cand -> cand to editDistance(normWord, CountryRepository.normalizeArabic(cand)) }
                .filter { (cand, dist) ->
                    val maxDist = if (normWord.length >= 5) 2 else 1
                    dist in 1..maxDist && abs(cand.length - word.length) <= 1
                }
                .sortedBy { it.second }
                .map { it.first }
                .take(3)
        } else {
            emptyList()
        }

        if (prefixMatches.isEmpty() && fuzzyMatches.isNotEmpty()) {
            fuzzyReplacement = fuzzyMatches.first()
        }

        val suggestions = (listOfNotNull(fuzzyReplacement) + prefixMatches + fuzzyMatches)
            .distinct()
            .take(4)

        return AutoCorrectResult(
            replacement = fuzzyReplacement,
            suggestions = suggestions
        )
    }

    private fun suggestEnglish(word: String): AutoCorrectResult {
        val lower = word.lowercase()
        val direct = englishDirectFixes[lower]
        if (direct != null) {
            val cased = matchCasing(word, direct)
            return AutoCorrectResult(
                replacement = cased,
                suggestions = listOf(cased)
            )
        }

        if (englishWordSet.contains(lower)) {
            val completions = englishDictionary
                .filter { it.lowercase().startsWith(lower) && it.lowercase() != lower }
                .take(3)
            return AutoCorrectResult(
                replacement = null,
                suggestions = listOf(word) + completions
            )
        }

        val prefixMatches = englishDictionary
            .filter { it.lowercase().startsWith(lower) }
            .take(4)

        var fuzzyReplacement: String? = null
        val fuzzyMatches = if (lower.length >= 3) {
            englishDictionary
                .map { cand -> cand to editDistance(lower, cand.lowercase()) }
                .filter { (cand, dist) ->
                    val maxDist = if (lower.length >= 5) 2 else 1
                    dist in 1..maxDist && abs(cand.length - lower.length) <= 1
                }
                .sortedBy { it.second }
                .map { matchCasing(word, it.first) }
                .take(3)
        } else {
            emptyList()
        }

        if (prefixMatches.isEmpty() && fuzzyMatches.isNotEmpty()) {
            fuzzyReplacement = fuzzyMatches.first()
        }

        val suggestions = (listOfNotNull(fuzzyReplacement) + prefixMatches + fuzzyMatches)
            .distinct()
            .take(4)

        return AutoCorrectResult(
            replacement = fuzzyReplacement,
            suggestions = suggestions
        )
    }

    private fun matchCasing(original: String, target: String): String {
        if (original.isEmpty() || target.isEmpty()) return target
        if (target.contains('\'') || target == "I") return target
        return if (original.first().isUpperCase()) {
            target.replaceFirstChar { it.uppercase() }
        } else {
            target
        }
    }

    /**
     * Damerau-Levenshtein distance (supports adjacent transpositions like "teh" -> "the").
     */
    internal fun editDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m

        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }
}
