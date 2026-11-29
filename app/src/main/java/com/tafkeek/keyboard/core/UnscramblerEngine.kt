package com.tafkeek.keyboard.core

import java.io.BufferedReader
import java.io.InputStreamReader

data class UnscrambleSolution(
    val text: String,
    val wordCount: Int,
    val isKnownPhrase: Boolean
)

object UnscramblerEngine {

    private const val ALPHABET = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي"
    private val CHAR_TO_INDEX: IntArray = IntArray(65536) { -1 }.apply {
        ALPHABET.forEachIndexed { idx, ch ->
            this[ch.code] = idx
        }
    }

    private data class WordEntry(
        val word: String,
        val length: Int,
        val mask: Int,
        val counts: IntArray,
        val key: String,
        val priority: Int
    )

    private data class PhraseEntry(
        val phrase: String,
        val wordCount: Int,
        val mask: Int,
        val counts: IntArray
    )

    private val phraseEntries: List<PhraseEntry> by lazy {
        UnscramblerLexicon.commonPhrases.mapNotNull { phrase ->
            val counts = toCounts(phrase) ?: return@mapNotNull null
            val wc = phrase.trim().split(Regex("\\s+")).size
            PhraseEntry(
                phrase = phrase,
                wordCount = wc,
                mask = toMask(counts),
                counts = counts
            )
        }
    }

    private val lexiconEntries: List<WordEntry> by lazy {
        val priorityMap = LinkedHashMap<String, Int>(30000)

        fun addWord(raw: String, priority: Int) {
            val clean = raw.trim()
            if (clean.isEmpty() || clean.contains(' ')) return
            val existing = priorityMap[clean]
            if (existing == null || priority > existing) {
                priorityMap[clean] = priority
            }
        }

        // 1. Curated core vocabulary (highest priority)
        UnscramblerLexicon.highFrequencyWords.forEach { addWord(it, 110) }

        // 2. Countries & capitals
        CountryRepository.allCountries.forEach { entry ->
            addWord(entry.nameAr, 95)
            addWord(entry.capitalAr, 95)
        }

        // 3. Word-game bank (boys, girls, animals, plants, objects, cities)
        for (letter in WordGameRepository.allArabicLetters) {
            val sol = WordGameRepository.solve(
                letter,
                GameCategory.values().associateWith { GameCategoryConfig(6, false) }
            )
            sol?.itemsByCategory?.values?.flatten()?.forEach { addWord(it, 85) }
        }

        // 4. 40,000-word Arabic frequency corpus resource
        loadCorpusWords().forEachIndexed { idx, word ->
            val prio = when {
                idx < 500 -> 100
                idx < 2000 -> 88
                idx < 6000 -> 74
                idx < 15000 -> 60
                idx < 28000 -> 46
                else -> 34
            }
            addWord(word, prio)
        }

        val byNormalized = LinkedHashMap<String, WordEntry>(priorityMap.size)
        for ((word, prio) in priorityMap) {
            val counts = toCounts(word) ?: continue
            val norm = normalizeArabicLettersOnly(word)
            if (norm.length < 2) continue
            val entry = WordEntry(
                word = word,
                length = norm.length,
                mask = toMask(counts),
                counts = counts,
                key = keyFromCounts(counts),
                priority = prio
            )
            val prev = byNormalized[norm]
            if (prev == null || entry.priority > prev.priority) {
                byNormalized[norm] = entry
            }
        }

        byNormalized.values.sortedWith(
            compareByDescending<WordEntry> { it.priority }.thenByDescending { it.length }
        )
    }

    private val exactWordByKey: Map<String, List<WordEntry>> by lazy {
        lexiconEntries.groupBy { it.key }
    }

    fun warmUp() {
        exactWordByKey.size
        phraseEntries.size
    }

    private fun loadCorpusWords(): List<String> {
        val stream = UnscramblerEngine::class.java.getResourceAsStream("/arabic_words.txt")
            ?: return emptyList()
        return runCatching {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                reader.lineSequence()
                    .map { it.trim() }
                    .filter { it.length >= 2 }
                    .toList()
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Solves simple and complex scrambled Arabic letters into 1-, 2-, 3-, or 4-word solutions.
     * Supports filtering strictly by word count (1, 2, 3, or ANY).
     */
    fun solve(
        rawInput: String,
        maxResults: Int = 10,
        wordCountFilter: UnscrambleWordCountFilter = UnscrambleWordCountFilter.ANY
    ): List<UnscrambleSolution> {
        val targetCounts = toCounts(rawInput) ?: return emptyList()
        val totalLen = targetCounts.sum()
        if (totalLen < 2) return emptyList()
        val targetMask = toMask(targetCounts)
        val targetKey = keyFromCounts(targetCounts)

        val rawSpecialBonusChars = setOf('ئ', 'ؤ', 'ة')
        val rawSpecials = rawInput.filter { it in rawSpecialBonusChars }

        val results = LinkedHashMap<String, UnscrambleSolution>()
        val targetWC = wordCountFilter.targetWordCount

        // 1. Exact known multi-word phrases
        for (phrase in phraseEntries) {
            if (targetWC != null && phrase.wordCount != targetWC) continue
            if ((phrase.mask and targetMask) == phrase.mask &&
                phrase.counts.contentEquals(targetCounts)
            ) {
                results[phrase.phrase] = UnscrambleSolution(
                    text = phrase.phrase,
                    wordCount = phrase.wordCount,
                    isKnownPhrase = true
                )
            }
        }

        // 2. O(1) Single-word exact matches
        if (targetWC == null || targetWC == 1) {
            exactWordByKey[targetKey]?.forEach { entry ->
                results.putIfAbsent(
                    entry.word,
                    UnscrambleSolution(text = entry.word, wordCount = 1, isKnownPhrase = false)
                )
            }
        }

        val needTwoWord = (targetWC == null || targetWC == 2) && totalLen >= 4
        val needThreeWord = (targetWC == null || targetWC == 3) && totalLen >= 6
        val needFourWord = targetWC == null && totalLen >= 9

        if ((needTwoWord || needThreeWord || needFourWord) &&
            !(targetWC == 1) &&
            results.size < maxResults
        ) {
            val candidates = lexiconEntries.filter { entry ->
                entry.length < totalLen &&
                    (entry.mask and targetMask) == entry.mask &&
                    isSubset(entry.counts, targetCounts)
            }

            if (candidates.isNotEmpty()) {
                val byKey = HashMap<String, MutableList<WordEntry>>(candidates.size * 2)
                for (c in candidates) {
                    byKey.getOrPut(c.key) { mutableListOf() }.add(c)
                }

                // 3. Two-word solutions: w1 + w2 = target
                val topTwoWord = if (needTwoWord) {
                    val seenPairs = HashSet<String>()
                    val twoWordFound = mutableListOf<Pair<Int, String>>()
                    val remBuf = IntArray(28)

                    for (w1 in candidates) {
                        if (w1.length > totalLen - 2) continue
                        subtractInto(targetCounts, w1.counts, remBuf)
                        val remKey = keyFromCounts(remBuf)
                        val matches = byKey[remKey] ?: continue
                        for (w2 in matches) {
                            val ordered = orderWordsArabic(listOf(w1, w2))
                            val text = ordered.joinToString(" ") { it.word }
                            val canonical = ordered.map { it.word }.sorted().joinToString("|")
                            if (seenPairs.add(canonical)) {
                                val specialBonus = countSpecialCharMatches(text, rawSpecials) * 20
                                val minWordLen = minOf(w1.length, w2.length)
                                val lengthBalanceBonus = if (minWordLen >= 3) 35 else 0
                                val score = w1.priority + w2.priority + minWordLen * 5 + lengthBalanceBonus + specialBonus
                                twoWordFound.add(score to text)
                            }
                        }
                    }

                    twoWordFound.sortedByDescending { it.first }
                        .map { it.second }
                        .distinct()
                } else {
                    emptyList()
                }

                // 4. Three-word solutions: w1 + w2 + w3 = target
                val topThreeWord = mutableListOf<String>()
                if (needThreeWord) {
                    val seenTriples = HashSet<String>()
                    val threeWordFound = mutableListOf<Pair<Int, String>>()
                    val rem1 = IntArray(28)
                    val rem2 = IntArray(28)
                    val searchPool = candidates.take(240)

                    outer@ for (i in searchPool.indices) {
                        val w1 = searchPool[i]
                        if (w1.length > totalLen - 4) continue
                        subtractInto(targetCounts, w1.counts, rem1)
                        val rem1Len = totalLen - w1.length

                        for (j in i until searchPool.size) {
                            val w2 = searchPool[j]
                            if (w2.length > rem1Len - 2) continue
                            if (!isSubset(w2.counts, rem1)) continue

                            subtractInto(rem1, w2.counts, rem2)
                            val rem2Key = keyFromCounts(rem2)
                            val thirdMatches = byKey[rem2Key] ?: continue

                            for (w3 in thirdMatches) {
                                val canonical = listOf(w1.word, w2.word, w3.word).sorted().joinToString("|")
                                if (seenTriples.add(canonical)) {
                                    val ordered = orderWordsArabic(listOf(w1, w2, w3))
                                    val text = ordered.joinToString(" ") { it.word }
                                    val specialBonus = countSpecialCharMatches(text, rawSpecials) * 20
                                    val minWordLen = minOf(w1.length, w2.length, w3.length)
                                    val lengthBalanceBonus = if (minWordLen >= 3) 30 else 0
                                    val score = w1.priority + w2.priority + w3.priority +
                                        minWordLen * 4 + lengthBalanceBonus + specialBonus
                                    threeWordFound.add(score to text)
                                    if (threeWordFound.size >= 60) break@outer
                                }
                            }
                        }
                    }

                    threeWordFound.sortedByDescending { it.first }
                        .take(maxResults)
                        .forEach { (_, text) -> topThreeWord.add(text) }
                }

                if (targetWC == 2) {
                    topTwoWord.take(maxResults).forEach { text ->
                        results.putIfAbsent(text, UnscrambleSolution(text = text, wordCount = 2, isKnownPhrase = false))
                    }
                } else if (targetWC == 3) {
                    topThreeWord.take(maxResults).forEach { text ->
                        results.putIfAbsent(text, UnscrambleSolution(text = text, wordCount = 3, isKnownPhrase = false))
                    }
                } else {
                    val threeReserve = if (topThreeWord.isNotEmpty()) minOf(3, maxResults / 3 + 1) else 0
                    val twoLimit = (maxResults - results.size - threeReserve).coerceAtLeast(1)
                    topTwoWord.take(twoLimit).forEach { text ->
                        results.putIfAbsent(text, UnscrambleSolution(text = text, wordCount = 2, isKnownPhrase = false))
                    }
                    topThreeWord.forEach { text ->
                        if (results.size < maxResults) {
                            results.putIfAbsent(text, UnscrambleSolution(text = text, wordCount = 3, isKnownPhrase = false))
                        }
                    }
                }

                // 5. Four-word fallback for complex multi-word puzzles when fewer than 2 solutions found
                if (needFourWord && results.size < 2) {
                    val seenQuads = HashSet<String>()
                    val fourWordFound = mutableListOf<Pair<Int, String>>()
                    val rem1 = IntArray(28)
                    val rem2 = IntArray(28)
                    val rem3 = IntArray(28)
                    val pool4 = candidates.take(65)

                    outer4@ for (i in pool4.indices) {
                        val w1 = pool4[i]
                        if (w1.length > totalLen - 6) continue
                        subtractInto(targetCounts, w1.counts, rem1)

                        for (j in i until pool4.size) {
                            val w2 = pool4[j]
                            if (w2.length > (totalLen - w1.length) - 4) continue
                            if (!isSubset(w2.counts, rem1)) continue
                            subtractInto(rem1, w2.counts, rem2)

                            for (k in j until pool4.size) {
                                val w3 = pool4[k]
                                if (w3.length > (totalLen - w1.length - w2.length) - 2) continue
                                if (!isSubset(w3.counts, rem2)) continue
                                subtractInto(rem2, w3.counts, rem3)

                                val fourthMatches = byKey[keyFromCounts(rem3)] ?: continue
                                for (w4 in fourthMatches) {
                                    val canonical = listOf(w1.word, w2.word, w3.word, w4.word).sorted().joinToString("|")
                                    if (seenQuads.add(canonical)) {
                                        val ordered = orderWordsArabic(listOf(w1, w2, w3, w4))
                                        val text = ordered.joinToString(" ") { it.word }
                                        val score = w1.priority + w2.priority + w3.priority + w4.priority
                                        fourWordFound.add(score to text)
                                        if (fourWordFound.size >= 16) break@outer4
                                    }
                                }
                            }
                        }
                    }

                    fourWordFound.sortedByDescending { it.first }
                        .take(maxResults)
                        .forEach { (_, text) ->
                            results.putIfAbsent(
                                text,
                                UnscrambleSolution(text = text, wordCount = 4, isKnownPhrase = false)
                            )
                        }
                }
            }
        }

        return results.values
            .sortedWith(
                compareByDescending<UnscrambleSolution> { it.isKnownPhrase }
                    .thenBy { it.wordCount }
            )
            .take(maxResults)
    }

    /**
     * Orders Arabic nouns before nisba adjectives (ending in ي/ية) and colors (اء).
     */
    private fun orderWordsArabic(words: List<WordEntry>): List<WordEntry> {
        fun roleRank(w: WordEntry): Int = when {
            w.word.endsWith("ية") || w.word.endsWith("اء") -> 2
            w.length == 2 -> 1
            else -> 0
        }
        return words.sortedWith(
            compareBy<WordEntry> { roleRank(it) }
                .thenByDescending { it.priority }
                .thenByDescending { it.length }
        )
    }

    private fun countSpecialCharMatches(candidate: String, rawSpecials: String): Int {
        if (rawSpecials.isEmpty()) return 0
        var matches = 0
        for (ch in rawSpecials) {
            if (candidate.contains(ch)) matches++
        }
        return matches
    }

    internal fun normalizeArabicLettersOnly(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى', 'ئ' -> 'ي'
                'ؤ' -> 'و'
                else -> ch
            }
            if (mapped.code < CHAR_TO_INDEX.size && CHAR_TO_INDEX[mapped.code] >= 0) {
                sb.append(mapped)
            }
        }
        return sb.toString()
    }

    private fun toCounts(raw: String): IntArray? {
        val counts = IntArray(28)
        var total = 0
        for (ch in raw) {
            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى', 'ئ' -> 'ي'
                'ؤ' -> 'و'
                else -> ch
            }
            if (mapped.code < CHAR_TO_INDEX.size) {
                val idx = CHAR_TO_INDEX[mapped.code]
                if (idx >= 0) {
                    counts[idx]++
                    total++
                }
            }
        }
        return if (total > 0) counts else null
    }

    private fun toMask(counts: IntArray): Int {
        var mask = 0
        for (i in counts.indices) {
            if (counts[i] > 0) {
                mask = mask or (1 shl i)
            }
        }
        return mask
    }

    private fun isSubset(sub: IntArray, sup: IntArray): Boolean {
        for (i in sub.indices) {
            if (sub[i] > sup[i]) return false
        }
        return true
    }

    private fun subtractInto(sup: IntArray, sub: IntArray, out: IntArray) {
        for (i in sup.indices) {
            out[i] = sup[i] - sub[i]
        }
    }

    private fun keyFromCounts(counts: IntArray): String {
        val sb = StringBuilder()
        for (i in counts.indices) {
            val c = counts[i]
            if (c > 0) {
                sb.append(ALPHABET[i])
                if (c > 1) sb.append(c)
            }
        }
        return sb.toString()
    }
}
