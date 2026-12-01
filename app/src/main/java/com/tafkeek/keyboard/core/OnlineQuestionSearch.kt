package com.tafkeek.keyboard.core

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Collections

data class OnlineAnswer(
    val answer: String,
    val source: String
)

object OnlineQuestionSearch {

    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    private const val WIKI_UA =
        "TafkeekKeyboard/1.0 (+https://github.com/Gemy-755/tafkeek-keyboard)"

    private val QUESTION_FILLERS = setOf(
        "ما", "هو", "هي", "ماهو", "ماهي", "من", "مين", "كم", "كام", "عدد",
        "اين", "فين", "متي", "امتي", "كيف", "ازاي", "لماذا", "ليه", "هل",
        "اذكر", "سم", "اعطني", "ايه", "شو", "وش", "ايش", "الذي", "التي", "في",
        "علي", "عن", "الي", "مع", "حيث", "كل", "اي"
    )

    private val METRIC_STOP_WORDS = setOf(
        "طول", "ارتفاع", "عمق", "عرض", "مساحه", "وزن", "كتله", "سرعه", "درجه",
        "عمر", "تاريخ", "عاصمه", "سعر", "يبلغ", "تبلغ", "يصل", "تصل", "اسم", "لقب"
    )

    private val SPAM_OR_NAV_MARKERS = listOf(
        "bump topic", "add reply", "rss feed", "page 1 of", "bottom outline",
        "javascript is disabled", "enable cookies", "access denied", "cloudflare",
        "captcha", "sign in to", "log in to", "lowyat"
    )

    private val UNITS_PATTERN =
        "(?:كيلومتراً|كيلومترا|كيلومترًا|كيلومتر|متراً|مترا|مترًا|متر|سنتيمتر|سم|مم|كم|مليون|مليار|ألف|الف|طن|كجم|كيلوغرام|غرام|جم|سناً|سنا|سنًا|سن|عظمة|عضمة|عضلة|عضلات|سنة|سنوات|عاماً|عاما|عام|شهراً|شهرا|شهر|يوماً|يوما|يوم|ساعة|ساعات|دقيقة|دقائق|ثانية|ثوان|درجة|كوكب|كواكب|دولة|دول|مرة|مرات|لقب|ألقاب|بطولة|هدف|هدفاً|لاعب|لاعباً|قدم|قدماً|ميل|لتر|٪|%|م)"

    private val NUMBER_UNIT_REGEX = Regex(
        "([0-9٠-٩]+(?:[.,٫][0-9٠-٩]+)?\\s*(?:(?:و|إلى|الى|-)\\s*[0-9٠-٩]+(?:[.,٫][0-9٠-٩]+)?\\s*)?$UNITS_PATTERN)(?=\\s|$|[،.؟!])"
    )

    private val ARABIC_WORD_COUNT_REGEX = Regex(
        "((?:عشرة|عشر|تسعة|تسع|ثمانية|ثماني|ثمان|سبعة|سبع|ستة|ست|خمسة|خمس|أربعة|اربع|أربع|ثلاثة|ثلاث|اثنان|اثنين)\\s+(?:كواكب|كوكب|قارات|دول|أيام|أشهر|سنوات|لاعبين|أشواط|ألوان))(?=\\s|$|[،.؟!])"
    )

    private val FULL_DATE_REGEX = Regex(
        "((?:الأول|الاول|[0-9٠-٩]{1,2})\\s+(?:من\\s+)?(?:يناير|فبراير|مارس|أبريل|ابريل|مايو|يونيو|يوليو|أغسطس|اغسطس|سبتمبر|أكتوبر|اكتوبر|نوفمبر|ديسمبر)\\s+(?:1[0-9]{3}|20[0-9]{2}))"
    )

    private val CONTEXT_YEAR_REGEX = Regex(
        "(?:في|عام|سنة|منذ)\\s+(1[0-9]{3}|20[0-9]{2}|[1-9][0-9]{2})(?:\\s*(?:م|هـ))?"
    )

    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val WHITESPACE_REGEX = Regex("\\s+")

    private val cache: MutableMap<String, List<OnlineAnswer>> = Collections.synchronizedMap(
        object : LinkedHashMap<String, List<OnlineAnswer>>(80, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<OnlineAnswer>>?): Boolean {
                return size > 80
            }
        }
    )

    fun buildSearchKeywords(rawQuery: String): String {
        val cleaned = CountryRepository.normalizeArabic(rawQuery)
            .replace(Regex("[؟?!.,،:;\"'()\\[\\]{}]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in QUESTION_FILLERS }
        return cleaned.joinToString(" ").trim()
    }

    private data class RankedAnswer(
        val item: OnlineAnswer,
        val isDirect: Boolean
    )

    /**
     * Searches live web search engines (DuckDuckGo Lite Arabic + Arabic/English Wikipedia + Bing Arabic)
     * with strict language and topic-relevance filtering so off-topic or forum-navigation spam never leaks.
     * Safe to call only from a background thread.
     */
    fun searchOnline(
        rawQuery: String,
        maxResults: Int = 3,
        bypassCache: Boolean = false
    ): List<OnlineAnswer> {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 4) return emptyList()

        val cacheKey = CountryRepository.normalizeArabic(trimmed)
        if (!bypassCache) {
            cache[cacheKey]?.let { return it }
        }

        val collected = mutableListOf<RankedAnswer>()
        val isArabic = CountryRepository.isArabicText(trimmed)
        val keywords = buildSearchKeywords(trimmed).ifEmpty { trimmed }
        val subjectKeywords = extractSubjectKeywords(trimmed)

        // 1. DuckDuckGo Lite (clean, ad-free web snippets supporting Arabic via kl=xa-ar)
        fetchDuckDuckGoLite(trimmed, isArabic, collected)

        // 2. Wikipedia API (highly reliable direct factual extracts with compliant User-Agent)
        if (collected.none { it.isDirect } || collected.size < maxResults) {
            val host = if (isArabic) "ar.wikipedia.org" else "en.wikipedia.org"
            val wikiQuery = if (subjectKeywords.size >= 2) subjectKeywords.joinToString(" ") else keywords
            fetchWikipedia(host = host, query = wikiQuery, rawQuery = trimmed, resultsOut = collected)

            if (collected.isEmpty() && wikiQuery != keywords) {
                fetchWikipedia(host = host, query = keywords, rawQuery = trimmed, resultsOut = collected)
            }
        }

        // 3. Bing Web Search Arabic (mkt=ar-EG&setlang=ar&cc=EG) when earlier sources lack a direct hit
        if (collected.none { it.isDirect } || collected.size < 2) {
            fetchBingWeb(trimmed.trimEnd('؟', '?').trim(), collected)
        }

        // 4. DuckDuckGo Instant Answer JSON fallback
        if (collected.isEmpty()) {
            fetchDuckDuckGoInstant(keywords, trimmed, collected)
        }

        val ordered = collected.filter { it.isDirect } + collected.filter { !it.isDirect }
        val finalResults = ordered
            .map { it.item.copy(answer = it.item.answer.trim()) }
            .filter { it.answer.length >= 2 }
            .distinctBy { CountryRepository.normalizeArabic(it.answer) }
            .take(maxResults)

        if (finalResults.isNotEmpty()) {
            cache[cacheKey] = finalResults
        }
        return finalResults
    }

    private fun fetchDuckDuckGoLite(
        rawQuery: String,
        isArabic: Boolean,
        resultsOut: MutableList<RankedAnswer>
    ) {
        runCatching {
            val encoded = URLEncoder.encode(rawQuery, "UTF-8")
            val region = if (isArabic) "&kl=xa-ar" else ""
            val url = "https://lite.duckduckgo.com/lite/?q=$encoded$region"
            val body = httpGet(url, userAgent = BROWSER_UA, accept = "text/html") ?: return
            resultsOut.addAll(parseDuckDuckGoLiteRanked(body, rawQuery))
        }
    }

    private fun fetchBingWeb(rawQuery: String, resultsOut: MutableList<RankedAnswer>) {
        runCatching {
            val encoded = URLEncoder.encode(rawQuery, "UTF-8")
            val url = "https://www.bing.com/search?q=$encoded&mkt=ar-EG&setlang=ar&cc=EG"
            val body = httpGet(url, userAgent = BROWSER_UA, accept = "text/html") ?: return
            resultsOut.addAll(parseBingRanked(body, rawQuery))
        }
    }

    private fun fetchWikipedia(
        host: String,
        query: String,
        rawQuery: String,
        resultsOut: MutableList<RankedAnswer>
    ) {
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://$host/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=4&prop=extracts&exintro=1&explaintext=1&exsentences=5&utf8=1&format=json"
            val body = httpGet(url, userAgent = WIKI_UA, accept = "application/json") ?: return
            resultsOut.addAll(parseWikipediaRanked(body, rawQuery))
        }
    }

    private fun fetchDuckDuckGoInstant(
        keywords: String,
        rawQuery: String,
        resultsOut: MutableList<RankedAnswer>
    ) {
        runCatching {
            val encoded = URLEncoder.encode(keywords, "UTF-8")
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val body = httpGet(url, userAgent = WIKI_UA, accept = "application/json") ?: return
            val obj = JSONObject(body)
            val directAnswer = obj.optString("Answer", "").trim()
            if (directAnswer.isNotEmpty() && !containsSpamMarker(directAnswer)) {
                resultsOut.add(RankedAnswer(OnlineAnswer(directAnswer, "بحث"), isDirect = true))
            }
            val heading = obj.optString("Heading", "").trim()
            val abstractText = obj.optString("AbstractText", "").trim()
            if ((heading.isNotEmpty() || abstractText.isNotEmpty()) &&
                isRelevantCandidate(rawQuery, heading, abstractText)
            ) {
                val (d, f) = extractAnswerSplit(rawQuery, heading, abstractText, "بحث")
                d.forEach { resultsOut.add(RankedAnswer(it, isDirect = true)) }
                f.forEach { resultsOut.add(RankedAnswer(it, isDirect = false)) }
            }
        }
    }

    internal fun parseBingHtml(htmlBody: String, rawQuery: String): List<OnlineAnswer> {
        val ranked = parseBingRanked(htmlBody, rawQuery)
        return (ranked.filter { it.isDirect } + ranked.filter { !it.isDirect })
            .map { it.item }
            .distinctBy { CountryRepository.normalizeArabic(it.answer) }
    }

    private fun parseBingRanked(htmlBody: String, rawQuery: String): List<RankedAnswer> {
        val stripped = stripStyleAndScript(htmlBody)
        val candidates = mutableListOf<Pair<String, String>>()

        // Parse ONLY structured organic <li class="b_algo"> results so sidebar fragments cannot leak
        val algoRegex = Regex(
            "<li[^>]*class=[\"'][^\"']*b_algo[^\"']*[\"'][^>]*>(.*?)</li>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val h2Regex = Regex("<h2[^>]*>(.*?)</h2>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val pRegex = Regex("<p[^>]*>(.*?)</p>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val capRegex = Regex(
            "<div[^>]*class=[\"'][^\"']*b_caption[^\"']*[\"'][^>]*>(.*?)</div>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val citeRegex = Regex(
            "<(?:cite|div[^>]*class=[\"'][^\"']*b_attribution[^\"']*)[^>]*>.*?</(?:cite|div)>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        for (m in algoRegex.findAll(stripped).take(6)) {
            val block = m.groupValues[1]
            val title = h2Regex.find(block)?.let { cleanHtmlText(it.groupValues[1]) }.orEmpty()
            val pText = pRegex.find(block)?.let { cleanHtmlText(it.groupValues[1]) }.orEmpty()
            val snippet = if (pText.length >= 12) {
                pText
            } else {
                val capBlock = capRegex.find(block)?.groupValues?.get(1).orEmpty()
                cleanHtmlText(citeRegex.replace(capBlock, " "))
            }
            if ((title.isNotEmpty() || snippet.isNotEmpty()) && isRelevantCandidate(rawQuery, title, snippet)) {
                candidates.add(title to snippet)
            }
        }

        return rankCandidatesTagged(rawQuery, candidates, "بحث الويب")
    }

    internal fun parseDuckDuckGoLiteHtml(htmlBody: String, rawQuery: String): List<OnlineAnswer> {
        val ranked = parseDuckDuckGoLiteRanked(htmlBody, rawQuery)
        return (ranked.filter { it.isDirect } + ranked.filter { !it.isDirect })
            .map { it.item }
            .distinctBy { CountryRepository.normalizeArabic(it.answer) }
    }

    private fun parseDuckDuckGoLiteRanked(htmlBody: String, rawQuery: String): List<RankedAnswer> {
        val stripped = stripStyleAndScript(htmlBody)
        val titleRegex = Regex(
            "<a[^>]*class=[\"'][^\"']*result-link[^\"']*[\"'][^>]*>(.*?)</a>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val snipRegex = Regex(
            "<td[^>]*class=[\"'][^\"']*result-snippet[^\"']*[\"'][^>]*>(.*?)</td>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val titles = titleRegex.findAll(stripped).map { cleanHtmlText(it.groupValues[1]) }.toList()
        val snips = snipRegex.findAll(stripped).map { cleanHtmlText(it.groupValues[1]) }.toList()

        val count = maxOf(titles.size, snips.size).coerceAtMost(6)
        val candidates = mutableListOf<Pair<String, String>>()
        for (i in 0 until count) {
            val t = titles.getOrElse(i) { "" }
            val s = snips.getOrElse(i) { "" }
            if ((t.isNotEmpty() || s.isNotEmpty()) && isRelevantCandidate(rawQuery, t, s)) {
                candidates.add(t to s)
            }
        }
        return rankCandidatesTagged(rawQuery, candidates, "بحث الويب")
    }

    internal fun parseWikipediaJson(jsonBody: String, rawQuery: String): List<OnlineAnswer> {
        val ranked = parseWikipediaRanked(jsonBody, rawQuery)
        return (ranked.filter { it.isDirect } + ranked.filter { !it.isDirect })
            .map { it.item }
            .distinctBy { CountryRepository.normalizeArabic(it.answer) }
    }

    private fun parseWikipediaRanked(jsonBody: String, rawQuery: String): List<RankedAnswer> {
        val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return emptyList()
        val pagesObj = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val pages = mutableListOf<Pair<Int, JSONObject>>()
        val keys = pagesObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val page = pagesObj.optJSONObject(k) ?: continue
            pages.add(page.optInt("index", 99) to page)
        }
        pages.sortBy { it.first }

        val candidates = mutableListOf<Pair<String, String>>()
        for ((_, page) in pages) {
            val rawTitle = page.optString("title", "").trim()
            if (rawTitle.isEmpty()) continue
            if (rawTitle.startsWith("قائمة ") || rawTitle.startsWith("تصنيف:") || rawTitle.startsWith("List of ")) {
                continue
            }
            val extract = page.optString("extract", "").trim()
            if (isRelevantCandidate(rawQuery, rawTitle, extract)) {
                candidates.add(rawTitle to extract)
            }
        }
        return rankCandidatesTagged(rawQuery, candidates, "ويكيبيديا")
    }

    private fun rankCandidatesTagged(
        rawQuery: String,
        candidates: List<Pair<String, String>>,
        source: String
    ): List<RankedAnswer> {
        val tagged = mutableListOf<RankedAnswer>()
        for ((title, snippet) in candidates) {
            val (direct, fallback) = extractAnswerSplit(rawQuery, title, snippet, source)
            direct.forEach { tagged.add(RankedAnswer(it, isDirect = true)) }
            fallback.forEach { tagged.add(RankedAnswer(it, isDirect = false)) }
        }
        return tagged
    }

    internal fun isRelevantCandidate(rawQuery: String, rawTitle: String, rawSnippet: String): Boolean {
        val combined = "$rawTitle $rawSnippet".trim()
        if (combined.length < 4) return false
        if (containsSpamMarker(combined)) return false

        // Arabic queries must return Arabic-dominant results (blocks Chinese/Malay/English forum noise)
        if (CountryRepository.isArabicText(rawQuery)) {
            val arabicLetters = combined.count { it in '\u0600'..'\u06FF' }
            if (arabicLetters < 6) return false
            val snippetArabic = rawSnippet.count { it in '\u0600'..'\u06FF' }
            val snippetNonArabicLetters = rawSnippet.count { it.isLetter() && it !in '\u0600'..'\u06FF' }
            if (rawSnippet.isNotEmpty() && snippetArabic < 4 && snippetNonArabicLetters > 8) {
                return false
            }
        }

        // If query specifies a 4-digit year (e.g. "1996"), candidate must mention that year
        val queryYears = Regex("\\b(1\\d{3}|20\\d{2})\\b").findAll(rawQuery).map { it.value }.toList()
        if (queryYears.isNotEmpty() && queryYears.none { combined.contains(it) }) {
            return false
        }

        // Verify topic overlap with the core subject of the question
        val subjects = extractSubjectKeywords(rawQuery)
        if (subjects.isEmpty()) return true

        val normDoc = CountryRepository.normalizeArabic(combined)
        val docWords = normDoc.split(Regex("[\\s؟?!.,،:;\"'()\\[\\]{}\\-_/]+")).filter { it.length >= 2 }
        var hits = 0
        for (kw in subjects) {
            val matched = normDoc.contains(kw) || (kw.length >= 4 && docWords.any { dw ->
                dw.length >= 3 && editDistanceAtMostOne(kw, dw)
            })
            if (matched) hits++
        }
        return if (subjects.size == 1) hits >= 1 else (hits * 2 >= subjects.size && hits >= 1)
    }

    private fun extractSubjectKeywords(rawQuery: String): List<String> {
        return CountryRepository.normalizeArabic(rawQuery)
            .replace(Regex("[؟?!.,،:;\"'()\\[\\]{}]"), " ")
            .split(Regex("\\s+"))
            .map { tok ->
                when {
                    tok.length > 4 && (tok.startsWith("بال") || tok.startsWith("وال") || tok.startsWith("كال") || tok.startsWith("فال")) ->
                        tok.drop(1)
                    tok.length > 4 && tok.startsWith("لل") ->
                        "ال" + tok.drop(2)
                    else -> tok
                }
            }
            .filter { tok ->
                tok.length >= 2 && tok !in QUESTION_FILLERS && tok !in METRIC_STOP_WORDS
            }
            .distinct()
    }

    private fun containsSpamMarker(text: String): Boolean {
        val lower = text.lowercase()
        return SPAM_OR_NAV_MARKERS.any { lower.contains(it) }
    }

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        val diff = kotlin.math.abs(a.length - b.length)
        if (diff > 1) return false
        if (a == b) return true
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                edits++
                if (edits > 1) return false
                when {
                    a.length > b.length -> i++
                    b.length > a.length -> j++
                    else -> {
                        i++
                        j++
                    }
                }
            }
        }
        if (i < a.length || j < b.length) edits++
        return edits <= 1
    }

    private fun rankCandidates(
        rawQuery: String,
        candidates: List<Pair<String, String>>,
        source: String
    ): List<OnlineAnswer> {
        val directHits = mutableListOf<OnlineAnswer>()
        val fallbackClauses = mutableListOf<OnlineAnswer>()
        for ((title, snippet) in candidates) {
            val extracted = extractAnswerSplit(rawQuery, title, snippet, source)
            directHits.addAll(extracted.first)
            fallbackClauses.addAll(extracted.second)
        }
        return (directHits + fallbackClauses).distinctBy { CountryRepository.normalizeArabic(it.answer) }
    }

    /**
     * Extracts direct intent answers separately from general concise clauses so an exact
     * measurement/date/person match in result #2 outranks an off-topic summary in result #1.
     */
    internal fun extractAnswerFromCandidate(
        rawQuery: String,
        rawTitle: String,
        rawSnippet: String,
        source: String
    ): List<OnlineAnswer> {
        val (direct, fallback) = extractAnswerSplit(rawQuery, rawTitle, rawSnippet, source)
        return direct + fallback
    }

    private fun extractAnswerSplit(
        rawQuery: String,
        rawTitle: String,
        rawSnippet: String,
        source: String
    ): Pair<List<OnlineAnswer>, List<OnlineAnswer>> {
        val cleanTitle = stripSiteSuffix(rawTitle)
        val cleanSnippet = cleanSnippetText(rawSnippet)
        val normQ = CountryRepository.normalizeArabic(rawQuery)

        val asksWhen = normQ.contains("متي") || normQ.contains("امتي") ||
            normQ.contains("تاريخ") || normQ.contains("اي عام") || normQ.contains("اي سنه")
        val asksYearOrAge = normQ.contains("عمر") || normQ.contains("عام") || normQ.contains("سنه") || normQ.contains("سنوات")
        val asksLengthOrHeight = normQ.contains("طول") || normQ.contains("ارتفاع") || normQ.contains("عمق") || normQ.contains("عرض")
        val asksMeasurement = !asksWhen && (
            asksLengthOrHeight || normQ.contains("مساحه") || normQ.contains("وزن") ||
                normQ.contains("كتله") || normQ.contains("سرعه") || normQ.contains("درجه") ||
                normQ.contains("عمر") || normQ.contains("كم ") || normQ.contains("كم") ||
                normQ.contains("كام") || normQ.contains("عدد") || normQ.contains("يبلغ") ||
                normQ.contains("تبلغ") || normQ.contains("سعر")
            )
        val asksWho = normQ.startsWith("من ") || normQ.startsWith("مين ") ||
            normQ.contains("من هو") || normQ.contains("من هي") ||
            normQ.contains("اللاعب") || normQ.contains("مخترع") ||
            normQ.contains("مؤلف") || normQ.contains("مكتشف") ||
            normQ.contains("موسس") || normQ.contains("رئيس") || normQ.contains("ملك") ||
            normQ.contains("فائز") || normQ.contains("فاز") ||
            normQ.contains("توج") || normQ.contains("حصل") || normQ.contains("بطل")

        val direct = mutableListOf<OnlineAnswer>()
        val fallback = mutableListOf<OnlineAnswer>()

        // 1. Measurements / Counts ("ما هو ارتفاع برج ايفيل" -> "324 م" / "330 متراً")
        if (asksMeasurement && cleanSnippet.isNotEmpty()) {
            for (m in NUMBER_UNIT_REGEX.findAll(cleanSnippet)) {
                val hit = m.groupValues[1].trim()
                val normHit = CountryRepository.normalizeArabic(hit)
                val isYearUnit = normHit.endsWith(" عام") || normHit.endsWith(" عاما") ||
                    normHit.endsWith(" سنه") || normHit.endsWith(" سنوات")
                if (!asksYearOrAge && isYearUnit) continue
                if (normHit.endsWith(" م")) {
                    val numVal = hit.substringBefore(" ").replace(",", "").toDoubleOrNull()
                    if (!asksLengthOrHeight || (numVal != null && numVal in 1000.0..2150.0)) continue
                }
                direct.add(OnlineAnswer(hit, source))
                break
            }
            if (direct.isEmpty()) {
                val wordNum = ARABIC_WORD_COUNT_REGEX.find(cleanSnippet)?.groupValues?.get(1)?.trim()
                if (!wordNum.isNullOrEmpty()) {
                    direct.add(OnlineAnswer(wordNum, source))
                }
            }
        }

        // 2. Dates / Years ("متى تم افتتاح قناة السويس" -> "17 نوفمبر 1869")
        if (asksWhen && cleanSnippet.isNotEmpty()) {
            val fullDate = FULL_DATE_REGEX.find(cleanSnippet)?.groupValues?.get(1)?.trim()
            if (!fullDate.isNullOrEmpty()) {
                direct.add(OnlineAnswer(fullDate, source))
            } else {
                val year = CONTEXT_YEAR_REGEX.find(cleanSnippet)?.groupValues?.get(1)?.trim()
                if (!year.isNullOrEmpty()) {
                    direct.add(OnlineAnswer(year, source))
                }
            }
        }

        // 3. People / Winners ("من هو مخترع المصباح الكهربائي" -> "توماس إديسون", "من الفائز بالكرة الذهبية 1996" -> "ماتياس زامر")
        if (asksWho) {
            if (cleanTitle.isNotEmpty() &&
                !isQuestionTitle(cleanTitle) &&
                !titleEchoesQuery(cleanTitle, rawQuery) &&
                cleanTitle.split(' ').size in 1..5
            ) {
                direct.add(OnlineAnswer(cleanTitle, source))
            }
            if (cleanSnippet.isNotEmpty()) {
                extractPersonFromSnippet(cleanSnippet, rawQuery)?.let { person ->
                    if (!titleEchoesQuery(person, rawQuery)) {
                        direct.add(OnlineAnswer(person, source))
                    }
                }
            }
        }

        // 4. Non-echoing encyclopedic entity titles (e.g. "ما هي عاصمة كينيا" -> title "نيروبي - ويكيبيديا")
        val isWikiEntityTitle = rawTitle.contains("ويكيبيديا") || rawTitle.contains("Wikipedia")
        if (!asksMeasurement && !asksWhen && !asksWho && isWikiEntityTitle &&
            cleanTitle.isNotEmpty() &&
            !isQuestionTitle(cleanTitle) &&
            !titleEchoesQuery(cleanTitle, rawQuery) &&
            cleanTitle.split(' ').size in 1..4
        ) {
            direct.add(OnlineAnswer(cleanTitle, source))
        }

        // 5. Concise factual sentence / clause from snippet (skipping generic meta filler)
        if (cleanSnippet.isNotEmpty()) {
            val clause = extractBestConciseClause(cleanSnippet, rawQuery)
            if (clause.isNotEmpty()) {
                fallback.add(OnlineAnswer(clause, source))
            }
        }

        // 6. Never return cleanTitle if it echoes the query (like "برج إيفل" for "ما هو طول برج ايفيل")
        if (direct.isEmpty() && fallback.isEmpty() && cleanTitle.isNotEmpty() &&
            !isQuestionTitle(cleanTitle) &&
            !titleEchoesQuery(cleanTitle, rawQuery)
        ) {
            fallback.add(OnlineAnswer(cleanTitle, source))
        }

        return direct to fallback
    }

    private fun extractBestConciseClause(snippet: String, rawQuery: String): String {
        val queryKeywords = buildSearchKeywords(rawQuery)
            .split(Regex("\\s+"))
            .filter { it.length >= 3 }
        val sentences = snippet
            .split(Regex("(?<!\\d)\\.(?!\\d)|[。\n؟!؛]"))
            .map { it.trim() }
            .filter { it.length >= 6 && !isMetaFillerSentence(it) && !containsSpamMarker(it) }

        if (sentences.isEmpty()) return ""

        val bestSentence = sentences.maxByOrNull { sent ->
            val normS = CountryRepository.normalizeArabic(sent)
            var score = queryKeywords.count { normS.contains(it) } * 10
            if (sent.any { it.isDigit() }) score += 5
            score
        } ?: sentences.first()

        if (bestSentence.length <= 78) return bestSentence

        val parts = bestSentence.split('،').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val queryYears = Regex("\\b(1\\d{3}|20\\d{2})\\b").findAll(rawQuery).map { it.value }.toList()
            val bestIdx = parts.indices.maxByOrNull { idx ->
                val p = parts[idx]
                val normP = CountryRepository.normalizeArabic(p)
                var s = queryKeywords.count { normP.contains(it) } * 10
                if (queryYears.any { p.contains(it) }) s += 25
                if (p.contains("فاز") || p.contains("تُوج") || p.contains("توج") || p.contains("يبلغ") || p.contains("اخترع")) s += 12
                s
            } ?: 0
            val sb = StringBuilder()
            for (idx in bestIdx until parts.size) {
                val part = parts[idx]
                val candidate = if (sb.isEmpty()) part else "${sb}، $part"
                if (candidate.length <= 78) {
                    if (sb.isNotEmpty()) sb.append("، ")
                    sb.append(part)
                } else {
                    break
                }
            }
            if (sb.length >= 8) return sb.toString()
        }

        val cut = bestSentence.take(75)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace > 25) cut.substring(0, lastSpace) else cut
    }

    private fun extractPersonFromSnippet(snippet: String, rawQuery: String): String? {
        val queryYears = Regex("\\b(1\\d{3}|20\\d{2})\\b").findAll(rawQuery).map { it.value }.toList()
        for (yr in queryYears) {
            // Pattern A: "ماتياس زامر (1996)" or "ماتياس زامر ( 1996 )"
            val parenMatch = Regex(
                "(?:^|[\\s،و:])([\\u0600-\\u06FF]{2,}(?:\\s+[\\u0600-\\u06FF]{2,}){1,2})\\s*\\(\\s*$yr\\s*\\)"
            ).find(snippet)
            val parenName = parenMatch?.groupValues?.get(1)?.trim()
            if (!parenName.isNullOrEmpty() && !parenName.startsWith("في ") && !parenName.startsWith("عام ")) {
                return parenName
            }
        }

        // Pattern B: "فاز بالجائزة في 1996 اللاعب الألماني ماتياس زامر لاعب بوروسيا دورتموند"
        val verbRegex = Regex(
            "(?:فاز|تُوج|توج|حصل|ظفر|اخترع|اكتشف|أسس|اسس)(?:ه|ها|ت)?\\s+(?:بها\\s+|بالجائزة\\s+|باللقب\\s+|بها\\s+)?(?:في\\s+(?:عام\\s+|سنة\\s+)?\\d{4}\\s+|عام\\s+\\d{4}\\s+)?([\\u0600-\\u06FF\\s]{4,60}?)(?:\\s*(?:،|\\.|\\(|لاعب\\s+ب|نجم\\s+ب|من\\s+أجل|بعد\\s+|$))"
        )
        val roleDescriptors = setOf(
            "اللاعب", "النجم", "المدافع", "المهاجم", "الحارس", "الوسط", "المنتخب", "النادي",
            "الامريكي", "الأمريكي", "البريطاني", "الفرنسي", "الالماني", "الألماني",
            "الاسباني", "الإسباني", "الايطالي", "الإيطالي", "البرازيلي", "الارجنتيني", "الأرجنتيني",
            "الهولندي", "البرتغالي", "المصري", "العربي", "الدولي", "السويدي", "العالم", "المهندس", "الطبيب"
        )
        for (m in verbRegex.findAll(snippet)) {
            val rawPhrase = m.groupValues[1].trim()
            val words = rawPhrase.split(Regex("\\s+")).filter { it.length >= 2 }
            val filtered = words.dropWhile { w ->
                CountryRepository.normalizeArabic(w) in roleDescriptors || w in roleDescriptors
            }
            if (filtered.size in 2..3) {
                return filtered.joinToString(" ")
            } else if (filtered.size > 3) {
                return filtered.take(2).joinToString(" ")
            }
        }
        return null
    }

    private fun isMetaFillerSentence(sentence: String): Boolean {
        val norm = CountryRepository.normalizeArabic(sentence)
        return norm.startsWith("في هذا المقال") ||
            norm.startsWith("من الممكن الاجابه") ||
            norm.startsWith("يمكنك معرفه") ||
            norm.startsWith("تحدثنا في")
    }

    private fun stripSiteSuffix(rawTitle: String): String {
        var title = rawTitle
            .replace(Regex("\\s*(?:-|—|\\|)\\s*(?:ويكيبيديا|موضوع|ويكي عربي|موضوع سؤال وجواب|مفاهيم|أوربيسيكا|Wikipedia).*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val pipeIdx = title.indexOf(" | ")
        if (pipeIdx > 4) {
            title = title.substring(0, pipeIdx).trim()
        }
        return title
    }

    private fun isQuestionTitle(title: String): Boolean {
        if (title.contains('؟') || title.contains('?')) return true
        val norm = CountryRepository.normalizeArabic(title)
        return norm.startsWith("ما ") || norm.startsWith("ماهو ") || norm.startsWith("ماهي ") ||
            norm.startsWith("من ") || norm.startsWith("مين ") ||
            norm.startsWith("كم ") || norm.startsWith("كام ") ||
            norm.startsWith("متي ") || norm.startsWith("امتي ") ||
            norm.startsWith("اين ") || norm.startsWith("فين ") ||
            norm.startsWith("كيف ") || norm.startsWith("لماذا ") ||
            norm.startsWith("هل ") || norm.startsWith("اكتشاف ") ||
            norm.startsWith("قائمه ") || norm.startsWith("تصنيف:")
    }

    private fun titleEchoesQuery(title: String, rawQuery: String): Boolean {
        val normTitle = CountryRepository.normalizeArabic(title)
        val normQuery = CountryRepository.normalizeArabic(rawQuery)
        if (normTitle.length < 3) return false
        if (normQuery.contains(normTitle)) return true

        val titleWords = normTitle.split(' ').filter { it.length >= 2 && it !in QUESTION_FILLERS }
        val queryWords = normQuery.split(' ').filter { it.length >= 2 && it !in QUESTION_FILLERS }
        if (titleWords.isEmpty()) return true
        val overlap = titleWords.count { tw ->
            queryWords.any { qw ->
                tw == qw || (tw.length >= 4 && (qw.contains(tw) || tw.contains(qw) || editDistanceAtMostOne(tw, qw)))
            }
        }
        return overlap * 100 >= titleWords.size * 70
    }

    private fun cleanSnippetText(rawSnippet: String): String {
        var text = rawSnippet
            .replace(Regex("^[^·]{2,42}·\\s*"), "")
            .replace(Regex("\\([^)]{0,60}(?:بالإنجليزية|بالفرنسية|تلفظ|اسمع|نطق|لاتينية)[^)]*\\)"), "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        text = text.removeSuffix("...").removeSuffix("…").trim()
        return text
    }

    private fun stripStyleAndScript(htmlBody: String): String {
        return htmlBody
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
    }

    private fun cleanHtmlText(fragment: String): String {
        val noTags = HTML_TAG_REGEX.replace(fragment, " ")
        val decoded = decodeHtmlEntities(noTags)
        return decoded.replace(WHITESPACE_REGEX, " ").trim()
    }

    private fun decodeHtmlEntities(text: String): String {
        var out = text
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&ndash;", "-")
            .replace("&mdash;", "-")
            .replace("&hellip;", "...")
        out = Regex("&#(\\d+);").replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
        }
        out = Regex("&#x([0-9a-fA-F]+);").replace(out) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }
        return out
    }

    private fun httpGet(urlStr: String, userAgent: String, accept: String): String? {
        val conn = (URL(urlStr).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", userAgent)
            conn.setRequestProperty("Accept", accept)
            conn.setRequestProperty("Accept-Language", "ar-EG,ar;q=0.9,en;q=0.7")
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
