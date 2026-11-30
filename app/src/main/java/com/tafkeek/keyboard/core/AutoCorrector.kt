package com.tafkeek.keyboard.core

import java.io.BufferedReader
import java.io.InputStreamReader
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

    private data class RankedArabicWord(
        val word: String,
        val norm: String,
        val rank: Int
    )

    private val arabicWordSet: Set<String> = arabicDictionary.toSet()

    private val corpusEntries: List<RankedArabicWord> by lazy {
        val seenWords = LinkedHashSet<String>(48000)
        val ranked = ArrayList<RankedArabicWord>(48000)

        arabicDictionary.forEachIndexed { idx, w ->
            val clean = w.trim()
            if (clean.length >= 2 && !clean.contains(' ') && seenWords.add(clean)) {
                ranked.add(RankedArabicWord(clean, CountryRepository.normalizeArabic(clean), idx))
            }
        }

        val stream = AutoCorrector::class.java.getResourceAsStream("/arabic_words.txt")
        if (stream != null) {
            runCatching {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    var lineIdx = 0
                    reader.forEachLine { raw ->
                        val clean = raw.trim()
                        if (clean.length >= 2 && !clean.contains(' ') && seenWords.add(clean)) {
                            val norm = CountryRepository.normalizeArabic(clean)
                            if (norm.length >= 2) {
                                ranked.add(RankedArabicWord(clean, norm, 1000 + lineIdx))
                            }
                        }
                        lineIdx++
                    }
                }
            }
        }
        ranked
    }

    private val allArabicWordSet: Set<String> by lazy {
        HashSet<String>(corpusEntries.size * 2).apply {
            corpusEntries.forEach { add(it.word) }
        }
    }

    private val arabicPrefixBuckets: Map<String, List<RankedArabicWord>> by lazy {
        val map = HashMap<String, MutableList<RankedArabicWord>>(1024)
        for (entry in corpusEntries) {
            if (entry.norm.length >= 2) {
                map.getOrPut(entry.norm.substring(0, 2)) { mutableListOf() }.add(entry)
            }
        }
        map
    }

    private val arabicFuzzyPool: List<RankedArabicWord> by lazy {
        corpusEntries.take(5500)
    }

    fun warmUp() {
        arabicPrefixBuckets.size
        allArabicWordSet.size
    }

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

    private val arabicTrigramNextMap: Map<String, List<String>> = mapOf(
        "السلام عليكم" to listOf("ورحمة", "يا", "أهلاً"),
        "عليكم ورحمه" to listOf("الله"),
        "ورحمه الله" to listOf("وبركاته"),
        "صباح الخير" to listOf("يا", "عامل", "كيف"),
        "مساء الخير" to listOf("يا", "عامل", "كيف"),
        "ان شاء" to listOf("الله"),
        "ما شاء" to listOf("الله"),
        "بسم الله" to listOf("الرحمن", "توكلنا"),
        "الله الرحمن" to listOf("الرحيم"),
        "الحمد لله" to listOf("رب", "على", "دائماً"),
        "كل عام" to listOf("وأنتم", "وأنت"),
        "كل سنه" to listOf("وأنتم", "وأنت"),
        "عام وانتم" to listOf("بخير", "طيبين"),
        "سنه وانتم" to listOf("بخير", "طيبين"),
        "تصبح علي" to listOf("خير"),
        "في امان" to listOf("الله"),
        "جزاك الله" to listOf("خيراً", "كل"),
        "لا اله" to listOf("إلا"),
        "اله الا" to listOf("الله"),
        "من فضلك" to listOf("ممكن", "أريد", "أرسل"),
        "لو سمحت" to listOf("ممكن", "أريد", "أرسل"),
        "عامل ايه" to listOf("النهاردة", "دلوقتي", "يا")
    )

    private val arabicBigramNextMap: Map<String, List<String>> = mapOf(
        "السلام" to listOf("عليكم", "ورحمة", "يا"),
        "عليكم" to listOf("ورحمة", "السلام", "أهلاً"),
        "ورحمه" to listOf("الله", "وبركاته"),
        "الله" to listOf("وبركاته", "أكبر", "يبارك", "يرحمك", "يحفظك"),
        "صباح" to listOf("الخير", "النور", "الفل", "الورد"),
        "مساء" to listOf("الخير", "النور", "الفل", "الورد"),
        "اهلا" to listOf("بك", "وسهلاً", "بيك", "حضرتك"),
        "مرحبا" to listOf("بك", "بكم", "يا"),
        "كيف" to listOf("حالك", "الحال", "الأخبار"),
        "ازيك" to listOf("عامل", "يا", "أخبارك"),
        "عامل" to listOf("إيه", "أخبارك", "شغل"),
        "الحمد" to listOf("لله", "رب"),
        "سبحان" to listOf("الله", "ربي"),
        "بسم" to listOf("الله", "الرحمن"),
        "ان" to listOf("شاء", "الله", "كان"),
        "شاء" to listOf("الله"),
        "ما" to listOf("شاء", "أخبارك", "رأيك", "هو"),
        "لا" to listOf("إله", "بأس", "مشكلة", "تقلق"),
        "شكرا" to listOf("جزيلاً", "لك", "يا", "على"),
        "عفوا" to listOf("يا", "تحت", "أمرك"),
        "جزاك" to listOf("الله", "خيراً"),
        "كل" to listOf("عام", "سنة", "خير", "شيء"),
        "عام" to listOf("وأنتم", "وأنت", "جديد"),
        "وانتم" to listOf("بخير", "طيبين"),
        "سنه" to listOf("وأنتم", "طيبة", "جديدة"),
        "رمضان" to listOf("كريم", "مبارك"),
        "عيد" to listOf("مبارك", "سعيد", "الفطر", "الأضحى"),
        "تصبح" to listOf("على", "بخير"),
        "علي" to listOf("خير", "حسب", "طول", "الفور"),
        "من" to listOf("فضلك", "الممكن", "الأفضل", "جديد"),
        "لو" to listOf("سمحت", "ممكن", "تفضلت"),
        "تحت" to listOf("أمرك", "الطلب"),
        "مع" to listOf("السلامة", "بعض", "الأسف"),
        "في" to listOf("أمان", "الوقت", "البيت", "الحقيقة"),
        "امان" to listOf("الله"),
        "يا" to listOf("رب", "أخي", "صديقي", "غالي"),
        "انا" to listOf("بخير", "جاهز", "أريد", "موجود"),
        "انت" to listOf("بخير", "فين", "جاهز", "أين"),
        "ممكن" to listOf("نتكلم", "مساعدة", "أعرف", "تبعت"),
        "عشان" to listOf("كده", "خاطر", "نخلص"),
        "مبروك" to listOf("عليك", "النجاح", "يا"),
        "بالتوفيق" to listOf("إن", "دائماً", "لك"),
        "فين" to listOf("أنت", "المكان", "وصلت"),
        "امتي" to listOf("الموعد", "هتيجي", "نتقابل"),
        "ابعت" to listOf("لي", "الرابط", "الصورة"),
        "ارسل" to listOf("لي", "الرابط", "الصورة"),
        "الامبراطوره" to listOf("العثمانية"),
        "الامبراطوريه" to listOf("العثمانية", "الرومانية"),
        "جمهوريه" to listOf("مصر", "العربية"),
        "مصر" to listOf("أم", "القاهرة", "العربية")
    )

    private val englishBigramNextMap: Map<String, List<String>> = mapOf(
        "hello" to listOf("world", "friend", "there"),
        "hi" to listOf("there", "friend"),
        "how" to listOf("are", "is", "about", "to"),
        "are" to listOf("you", "we", "they"),
        "good" to listOf("morning", "night", "luck", "job"),
        "thank" to listOf("you"),
        "thanks" to listOf("for", "a", "again"),
        "please" to listOf("send", "check", "help", "wait"),
        "see" to listOf("you", "soon", "tomorrow"),
        "i" to listOf("am", "will", "have", "need"),
        "happy" to listOf("birthday", "new", "day"),
        "what" to listOf("is", "time", "about"),
        "in" to listOf("the", "a", "my"),
        "on" to listOf("the", "my", "time"),
        "to" to listOf("be", "do", "the", "go")
    )

    private val learnedBigrams = LinkedHashMap<String, MutableList<String>>(64)

    fun recordBigram(previousWord: String?, nextWord: String?) {
        val prev = previousWord?.trim().orEmpty()
        val next = nextWord?.trim().orEmpty()
        if (prev.length < 2 || next.length < 2) return
        val key = if (CountryRepository.isArabicText(prev)) {
            CountryRepository.normalizeArabic(prev)
        } else {
            prev.lowercase()
        }
        if (key.isEmpty()) return
        synchronized(learnedBigrams) {
            val list = learnedBigrams.getOrPut(key) { mutableListOf() }
            list.remove(next)
            list.add(0, next)
            if (list.size > 4) list.removeAt(list.lastIndex)
            if (learnedBigrams.size > 80) {
                val oldestKey = learnedBigrams.keys.firstOrNull()
                if (oldestKey != null) learnedBigrams.remove(oldestKey)
            }
        }
    }

    /**
     * Predicts likely next words given the text before cursor (e.g. "السلام " -> ["عليكم", "ورحمة", ...]).
     */
    fun predictNextWords(
        textBeforeCursor: String,
        preferEnglish: Boolean = false,
        maxSuggestions: Int = 5
    ): List<String> {
        val trimmedEnd = textBeforeCursor.trimEnd()
        if (trimmedEnd.isEmpty() || textBeforeCursor.endsWith('\n')) {
            return if (preferEnglish) {
                listOf("Hello", "How", "Good", "Thanks", "Please").take(maxSuggestions)
            } else {
                listOf("السلام", "صباح", "مساء", "أهلاً", "كيف").take(maxSuggestions)
            }
        }

        val lastChar = trimmedEnd.last()
        if (lastChar in listOf('.', '!', '؟', '?')) {
            return if (preferEnglish) {
                listOf("Hello", "How", "Good", "Thanks", "Please").take(maxSuggestions)
            } else {
                listOf("السلام", "صباح", "مساء", "أهلاً", "كيف").take(maxSuggestions)
            }
        }

        val tokens = trimmedEnd.split(Regex("[\\s،,.;:!?؟()\\[\\]\"]+"))
            .filter { it.isNotBlank() }
        val lastWord = tokens.lastOrNull() ?: return emptyList()
        val prevWord = if (tokens.size >= 2) tokens[tokens.size - 2] else null
        val isArabic = CountryRepository.isArabicText(lastWord)

        val candidates = LinkedHashSet<String>()
        if (isArabic) {
            val normLast = CountryRepository.normalizeArabic(lastWord)
            synchronized(learnedBigrams) {
                learnedBigrams[normLast]?.let { candidates.addAll(it) }
            }
            if (prevWord != null) {
                val trigramKey = "${CountryRepository.normalizeArabic(prevWord)} $normLast"
                arabicTrigramNextMap[trigramKey]?.let { candidates.addAll(it) }
            }
            arabicBigramNextMap[normLast]?.let { candidates.addAll(it) }
            val fallbacks = listOf("في", "من", "على", "يا", "و")
            for (fb in fallbacks) {
                if (candidates.size >= maxSuggestions) break
                if (CountryRepository.normalizeArabic(fb) != normLast) candidates.add(fb)
            }
        } else {
            val lowerLast = lastWord.lowercase()
            synchronized(learnedBigrams) {
                learnedBigrams[lowerLast]?.let { candidates.addAll(it) }
            }
            englishBigramNextMap[lowerLast]?.let { candidates.addAll(it) }
            val fallbacks = listOf("the", "to", "and", "in", "for")
            for (fb in fallbacks) {
                if (candidates.size >= maxSuggestions) break
                if (fb != lowerLast) candidates.add(fb)
            }
        }
        return candidates.take(maxSuggestions)
    }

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

    private fun collectArabicPrefixMatches(
        normPrefix: String,
        excludeWord: String? = null,
        limit: Int = 4
    ): List<String> {
        if (normPrefix.isEmpty()) return emptyList()
        val pool = if (normPrefix.length >= 2) {
            arabicPrefixBuckets[normPrefix.substring(0, 2)].orEmpty()
        } else {
            corpusEntries.take(250)
        }
        val out = ArrayList<String>(limit)
        val seenNorm = HashSet<String>(limit * 2)
        if (excludeWord != null) {
            seenNorm.add(CountryRepository.normalizeArabic(excludeWord))
        }
        for (entry in pool) {
            if (entry.norm.startsWith(normPrefix) && entry.word != excludeWord) {
                if (seenNorm.add(entry.norm)) {
                    out.add(entry.word)
                    if (out.size >= limit) break
                }
            }
        }
        return out
    }

    private fun suggestArabic(word: String): AutoCorrectResult {
        val collapsed = word.replace(Regex("(.)\\1{2,}"), "$1")
        val lookupWord = if (collapsed != word && (arabicDirectFixes.containsKey(collapsed) || allArabicWordSet.contains(collapsed))) {
            collapsed
        } else {
            word
        }
        val normLookup = CountryRepository.normalizeArabic(lookupWord)

        val direct = arabicDirectFixes[lookupWord]
        if (direct != null && direct != word) {
            val prefixMatches = collectArabicPrefixMatches(normLookup, excludeWord = direct, limit = 3)
            return AutoCorrectResult(
                replacement = direct,
                suggestions = (listOf(direct) + prefixMatches).distinct()
            )
        }

        if (allArabicWordSet.contains(lookupWord)) {
            val completions = collectArabicPrefixMatches(normLookup, excludeWord = lookupWord, limit = 3)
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

        val prefixMatches = collectArabicPrefixMatches(normWord, limit = 4)

        var fuzzyReplacement: String? = null
        val fuzzyMatches = if (word.length >= 3 && prefixMatches.isEmpty()) {
            arabicFuzzyPool
                .map { cand -> cand to editDistance(normWord, cand.norm) }
                .filter { (cand, dist) ->
                    val maxDist = if (normWord.length >= 5) 2 else 1
                    dist in 1..maxDist && abs(cand.word.length - word.length) <= 1
                }
                .sortedWith(compareBy<Pair<RankedArabicWord, Int>> { it.second }.thenBy { it.first.rank })
                .map { it.first.word }
                .distinct()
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
