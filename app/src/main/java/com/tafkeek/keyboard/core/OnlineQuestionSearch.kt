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

    private val UNITS_PATTERN =
        "(?:كيلومتراً|كيلومترا|كيلومترًا|كيلومتر|متراً|مترا|مترًا|متر|سنتيمتر|سم|مم|كم|مليون|مليار|ألف|الف|طن|كجم|كيلوغرام|غرام|جم|سناً|سنا|سنًا|سن|عظمة|عضمة|عضلة|عضلات|سنة|سنوات|عاماً|عاما|عام|شهراً|شهرا|شهر|يوماً|يوما|يوم|ساعة|ساعات|دقيقة|دقائق|ثانية|ثوان|درجة|كوكب|كواكب|دولة|دول|مرة|مرات|لقب|ألقاب|بطولة|هدف|هدفاً|لاعب|لاعباً|قدم|قدماً|ميل|لتر|٪|%)"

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

    /**
     * Queries live web search engines directly (Bing Web Search primary, DuckDuckGo Lite secondary,
     * Wikipedia + DuckDuckGo Instant Answer fallback) and extracts concise direct answers rather than
     * returning the topic's own title. Safe to call only from a background thread.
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

        val collected = mutableListOf<OnlineAnswer>()

        // 1. Live Web Search: Bing (fast, returns direct Arabic Q&A snippets across web sources)
        fetchBingWeb(trimmed, collected)

        // 2. Live Web Search fallback: DuckDuckGo Lite
        if (collected.isEmpty()) {
            fetchDuckDuckGoLite(trimmed, collected)
        }

        // 3. Wikipedia API fallback with compliant User-Agent and longer extracts for answer parsing
        if (collected.isEmpty()) {
            val keywords = buildSearchKeywords(trimmed).ifEmpty { trimmed }
            val isArabic = CountryRepository.isArabicText(trimmed)
            val host = if (isArabic) "ar.wikipedia.org" else "en.wikipedia.org"
            fetchWikipedia(host = host, query = keywords, rawQuery = trimmed, resultsOut = collected)

            if (collected.isEmpty() && isArabic) {
                val words = keywords.split(Regex("\\s+")).filter { it.length >= 3 }
                if (words.size > 4) {
                    fetchWikipedia(
                        host = host,
                        query = words.take(4).joinToString(" "),
                        rawQuery = trimmed,
                        resultsOut = collected
                    )
                }
            }
        }

        // 4. DuckDuckGo Instant Answer JSON fallback
        if (collected.isEmpty()) {
            val keywords = buildSearchKeywords(trimmed).ifEmpty { trimmed }
            fetchDuckDuckGoInstant(keywords, trimmed, collected)
        }

        val finalResults = collected
            .map { it.copy(answer = it.answer.trim()) }
            .filter { it.answer.length >= 2 }
            .distinctBy { CountryRepository.normalizeArabic(it.answer) }
            .take(maxResults)

        if (finalResults.isNotEmpty()) {
            cache[cacheKey] = finalResults
        }
        return finalResults
    }

    private fun fetchBingWeb(rawQuery: String, resultsOut: MutableList<OnlineAnswer>) {
        runCatching {
            val encoded = URLEncoder.encode(rawQuery, "UTF-8")
            val url = "https://www.bing.com/search?q=$encoded&setlang=ar"
            val body = httpGet(url, userAgent = BROWSER_UA, accept = "text/html") ?: return
            resultsOut.addAll(parseBingHtml(body, rawQuery))
        }
    }

    private fun fetchDuckDuckGoLite(rawQuery: String, resultsOut: MutableList<OnlineAnswer>) {
        runCatching {
            val encoded = URLEncoder.encode(rawQuery, "UTF-8")
            val url = "https://lite.duckduckgo.com/lite/?q=$encoded"
            val body = httpGet(url, userAgent = BROWSER_UA, accept = "text/html") ?: return
            resultsOut.addAll(parseDuckDuckGoLiteHtml(body, rawQuery))
        }
    }

    private fun fetchWikipedia(
        host: String,
        query: String,
        rawQuery: String,
        resultsOut: MutableList<OnlineAnswer>
    ) {
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://$host/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=4&prop=extracts&exintro=1&explaintext=1&exsentences=4&utf8=1&format=json"
            val body = httpGet(url, userAgent = WIKI_UA, accept = "application/json") ?: return
            resultsOut.addAll(parseWikipediaJson(body, rawQuery))
        }
    }

    private fun fetchDuckDuckGoInstant(
        keywords: String,
        rawQuery: String,
        resultsOut: MutableList<OnlineAnswer>
    ) {
        runCatching {
            val encoded = URLEncoder.encode(keywords, "UTF-8")
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val body = httpGet(url, userAgent = WIKI_UA, accept = "application/json") ?: return
            val obj = JSONObject(body)
            val directAnswer = obj.optString("Answer", "").trim()
            if (directAnswer.isNotEmpty()) {
                resultsOut.add(OnlineAnswer(directAnswer, "بحث"))
            }
            val heading = obj.optString("Heading", "").trim()
            val abstractText = obj.optString("AbstractText", "").trim()
            if (heading.isNotEmpty() || abstractText.isNotEmpty()) {
                resultsOut.addAll(extractAnswerFromCandidate(rawQuery, heading, abstractText, "بحث"))
            }
        }
    }

    internal fun parseBingHtml(htmlBody: String, rawQuery: String): List<OnlineAnswer> {
        val stripped = stripStyleAndScript(htmlBody)
        val candidates = mutableListOf<Pair<String, String>>()

        // 1. Bing featured answer / knowledge boxes
        val focusRegex = Regex(
            "<div[^>]*class=[\"'][^\"']*(?:b_focusText(?:Large|Medium|Small)|rwrl|df_c)[^\"']*[\"'][^>]*>(.*?)</div>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        for (m in focusRegex.findAll(stripped).take(3)) {
            val txt = cleanHtmlText(m.groupValues[1])
            if (txt.length >= 2) {
                candidates.add("" to txt)
            }
        }

        // 2. Organic web results (<li class="b_algo">)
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
        val citeRegex = Regex("<(?:cite|div[^>]*class=[\"'][^\"']*b_attribution[^\"']*)[^>]*>.*?</(?:cite|div)>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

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
            if (title.isNotEmpty() || snippet.isNotEmpty()) {
                candidates.add(title to snippet)
            }
        }

        return rankCandidates(rawQuery, candidates, "بحث الويب")
    }

    internal fun parseDuckDuckGoLiteHtml(htmlBody: String, rawQuery: String): List<OnlineAnswer> {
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
        val candidates = (0 until count).map { i ->
            titles.getOrElse(i) { "" } to snips.getOrElse(i) { "" }
        }
        return rankCandidates(rawQuery, candidates, "بحث الويب")
    }

    internal fun parseWikipediaJson(jsonBody: String, rawQuery: String): List<OnlineAnswer> {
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
            candidates.add(rawTitle to extract)
        }
        return rankCandidates(rawQuery, candidates, "ويكيبيديا")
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
        val asksMeasurement = !asksWhen && (
            normQ.contains("طول") || normQ.contains("ارتفاع") || normQ.contains("عمق") ||
                normQ.contains("عرض") || normQ.contains("مساحه") || normQ.contains("وزن") ||
                normQ.contains("كتله") || normQ.contains("سرعه") || normQ.contains("درجه") ||
                normQ.contains("عمر") || normQ.contains("كم ") || normQ.contains("كم") ||
                normQ.contains("كام") || normQ.contains("عدد") || normQ.contains("يبلغ") ||
                normQ.contains("تبلغ") || normQ.contains("سعر")
            )
        val asksWho = normQ.startsWith("من ") || normQ.startsWith("مين ") ||
            normQ.contains("من هو") || normQ.contains("من هي") ||
            normQ.contains("اللاعب") || normQ.contains("مخترع") ||
            normQ.contains("مؤلف") || normQ.contains("مكتشف") ||
            normQ.contains("موسس") || normQ.contains("رئيس") || normQ.contains("ملك")

        val direct = mutableListOf<OnlineAnswer>()
        val fallback = mutableListOf<OnlineAnswer>()

        // 1. Measurements / Counts ("ما هو طول برج ايفيل" -> "324 متراً", "كم عدد اسنان" -> "32 سناً")
        if (asksMeasurement && cleanSnippet.isNotEmpty()) {
            for (m in NUMBER_UNIT_REGEX.findAll(cleanSnippet)) {
                val hit = m.groupValues[1].trim()
                val normHit = CountryRepository.normalizeArabic(hit)
                val isYearUnit = normHit.endsWith(" عام") || normHit.endsWith(" عاما") ||
                    normHit.endsWith(" سنه") || normHit.endsWith(" سنوات")
                if (!asksYearOrAge && isYearUnit) continue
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

        // 3. People ("من هو مخترع المصباح الكهربائي" -> "توماس إديسون")
        if (asksWho &&
            cleanTitle.isNotEmpty() &&
            !isQuestionTitle(cleanTitle) &&
            !titleEchoesQuery(cleanTitle, rawQuery) &&
            cleanTitle.split(' ').size in 1..5
        ) {
            direct.add(OnlineAnswer(cleanTitle, source))
        }

        // 4. For non-echoing encyclopedic titles (e.g. "ما هي عاصمة كينيا" -> title "نيروبي - ويكيبيديا")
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
            .filter { it.length >= 6 && !isMetaFillerSentence(it) }

        if (sentences.isEmpty()) return ""

        // Prefer the sentence containing numbers (if measurement) or highest keyword match
        val bestSentence = sentences.maxByOrNull { sent ->
            val normS = CountryRepository.normalizeArabic(sent)
            var score = queryKeywords.count { normS.contains(it) } * 10
            if (sent.any { it.isDigit() }) score += 5
            score
        } ?: sentences.first()

        if (bestSentence.length <= 78) return bestSentence

        // Split long sentence into natural comma clauses fitting neatly in the keyboard bar
        val parts = bestSentence.split('،').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val sb = StringBuilder()
            for (part in parts) {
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
            queryWords.any { qw -> tw == qw || (tw.length >= 4 && (qw.contains(tw) || tw.contains(qw))) }
        }
        return overlap * 100 >= titleWords.size * 70
    }

    private fun cleanSnippetText(rawSnippet: String): String {
        var text = rawSnippet
            .replace(Regex("^[^·]{2,42}·\\s*"), "")
            .replace(Regex("\\([^)]{0,60}(?:بالإنجليزية|بالفرنسية|تلفظ|اسمع|نطق|لاتينية)[^)]*\\)"), "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        // Drop trailing "..." or "…" ellipsis fragments cleanly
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
            conn.setRequestProperty("Accept-Language", "ar,en;q=0.9")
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
