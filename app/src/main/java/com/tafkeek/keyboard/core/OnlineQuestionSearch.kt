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

    private val QUESTION_FILLERS = setOf(
        "ما", "هو", "هي", "ماهو", "ماهي", "من", "مين", "كم", "كام", "عدد",
        "اين", "فين", "متى", "امتى", "كيف", "ازاي", "لماذا", "ليه", "هل",
        "اذكر", "سم", "ايه", "شو", "وش", "ايش", "الذي", "التي", "في",
        "على", "عن", "من", "الى", "الي", "مع", "حيث", "كل", "اي"
    )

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
     * Queries Arabic Wikipedia (with keyword fallback), DuckDuckGo Instant Answer,
     * and English Wikipedia when needed. Safe to call from a background thread.
     */
    fun searchOnline(rawQuery: String, maxResults: Int = 3): List<OnlineAnswer> {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 4) return emptyList()

        val cacheKey = CountryRepository.normalizeArabic(trimmed)
        cache[cacheKey]?.let { return it }

        val keywords = buildSearchKeywords(trimmed).ifEmpty { trimmed }
        val collected = mutableListOf<OnlineAnswer>()

        val isArabic = CountryRepository.isArabicText(trimmed)
        if (isArabic) {
            // 1. Arabic Wikipedia direct search
            fetchWikipedia(host = "ar.wikipedia.org", query = keywords, rawQuery = trimmed, resultsOut = collected)

            // 2. Relaxed shorter core words if too many modifiers prevented CirrusSearch AND match
            if (collected.isEmpty()) {
                val words = keywords.split(Regex("\\s+")).filter { it.length >= 3 }
                if (words.size > 4) {
                    val shorter = words.take(4).joinToString(" ")
                    fetchWikipedia(host = "ar.wikipedia.org", query = shorter, rawQuery = trimmed, resultsOut = collected)
                }
            }
        } else {
            fetchWikipedia(host = "en.wikipedia.org", query = keywords, rawQuery = trimmed, resultsOut = collected)
        }

        // 3. DuckDuckGo Instant Answer JSON fallback
        if (collected.isEmpty()) {
            fetchDuckDuckGoInstant(keywords, collected)
        }

        val finalResults = collected
            .map { it.copy(answer = it.answer.trim()) }
            .filter { it.answer.isNotEmpty() }
            .distinctBy { CountryRepository.normalizeArabic(it.answer) }
            .take(maxResults)

        if (finalResults.isNotEmpty()) {
            cache[cacheKey] = finalResults
        }
        return finalResults
    }

    private fun fetchWikipedia(
        host: String,
        query: String,
        rawQuery: String,
        resultsOut: MutableList<OnlineAnswer>
    ) {
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://$host/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=4&prop=extracts&exintro=1&explaintext=1&exsentences=2&utf8=1&format=json"
            val body = httpGet(url) ?: return
            resultsOut.addAll(parseWikipediaJson(body, rawQuery))
        }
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

        val normQ = CountryRepository.normalizeArabic(rawQuery)
        val asksWho = normQ.startsWith("من ") || normQ.contains("من هو") || normQ.contains("من هي") || normQ.contains("اللاعب") || normQ.contains("مخترع") || normQ.contains("مؤلف") || normQ.contains("مكتشف")

        val answers = mutableListOf<OnlineAnswer>()
        for ((_, page) in pages) {
            val rawTitle = page.optString("title", "").trim()
            if (rawTitle.isEmpty()) continue
            if (rawTitle.startsWith("قائمة ") || rawTitle.startsWith("تصنيف:") || rawTitle.startsWith("List of ")) {
                continue
            }
            val cleanTitle = rawTitle.replace(Regex("\\s*\\([^)]*\\)"), "").trim()
            val extract = page.optString("extract", "").trim()

            if (asksWho && cleanTitle.isNotEmpty()) {
                answers.add(OnlineAnswer(cleanTitle, "ويكيبيديا"))
                continue
            }

            // Try to pull concise factual statement or fall back to title / first sentence
            val firstSentence = extract
                .split(Regex("[.。\n]"))
                .firstOrNull { it.trim().length >= 3 }
                ?.trim()
                .orEmpty()
            if (cleanTitle.isNotEmpty() && firstSentence.isNotEmpty()) {
                val combined = if (firstSentence.length <= 65) {
                    firstSentence
                } else {
                    cleanTitle
                }
                answers.add(OnlineAnswer(combined, "ويكيبيديا"))
            } else if (cleanTitle.isNotEmpty()) {
                answers.add(OnlineAnswer(cleanTitle, "ويكيبيديا"))
            }
        }
        return answers
    }

    private fun fetchDuckDuckGoInstant(query: String, resultsOut: MutableList<OnlineAnswer>) {
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val body = httpGet(url) ?: return
            val obj = JSONObject(body)
            val directAnswer = obj.optString("Answer", "").trim()
            if (directAnswer.isNotEmpty()) {
                resultsOut.add(OnlineAnswer(directAnswer, "بحث"))
            }
            val heading = obj.optString("Heading", "").trim()
            val abstractText = obj.optString("AbstractText", "").trim()
            if (heading.isNotEmpty()) {
                resultsOut.add(OnlineAnswer(heading, "بحث"))
            } else if (abstractText.isNotEmpty()) {
                val first = abstractText.split('.').firstOrNull()?.trim().orEmpty()
                if (first.isNotEmpty()) {
                    resultsOut.add(OnlineAnswer(first.take(75), "بحث"))
                }
            }
        }
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 3500
            conn.readTimeout = 3500
            conn.setRequestProperty("User-Agent", "TafkeekKeyboard/1.0 (Android)")
            conn.setRequestProperty("Accept", "application/json")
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
