import Foundation

public struct UnscrambleSolution {
    public let text: String
    public let wordCount: Int
    public let isKnownPhrase: Bool
}

private final class UnscramblerBundleToken {}

public final class UnscramblerEngine {
    public static let shared = UnscramblerEngine()

    private let alphabet: [Character] = Array("ابتثجحخدذرزسشصضطظعغفقكلمنهوي")
    private var charToIndex: [Character: Int] = [:]

    private struct WordEntry {
        let word: String
        let length: Int
        let mask: UInt32
        let counts: [Int]
        let key: String
        let priority: Int
    }

    private struct PhraseEntry {
        let phrase: String
        let wordCount: Int
        let mask: UInt32
        let counts: [Int]
    }

    private let commonPhrases: [String] = [
        "هندسة كيميائية", "هندسة مدنية", "هندسة كهربائية", "هندسة ميكانيكية",
        "هندسة معمارية", "هندسة صناعية", "هندسة برمجيات", "هندسة زراعية",
        "ذكاء اصطناعي", "أمن سيبراني", "طاقة متجددة", "طاقة شمسية",
        "دمار شامل", "حرب عالمية", "ثورة صناعية", "أمر واقع", "حق مشروع",
        "صباح الخير", "صباح النور", "مساء الخير", "مساء النور",
        "السلام عليكم", "الحمد لله", "سبحان الله", "ما شاء الله",
        "إن شاء الله", "بسم الله", "أهلا وسهلا", "تصبح على خير",
        "عيد سعيد", "عيد ميلاد سعيد", "كل عام وأنتم بخير", "في أمان الله",
        "كرة القدم", "كرة السلة", "كرة اليد", "كرة الطائرة",
        "نهر النيل", "برج خليفة", "برج إيفل", "برج القاهرة",
        "أبو الهول", "أهرامات الجيزة", "وادي الملوك", "سور الصين العظيم",
        "البحر الأحمر", "البحر المتوسط", "الوطن العربي", "مصر أم الدنيا",
        "المسجد الحرام", "المسجد الأقصى", "مكة المكرمة", "المدينة المنورة",
        "حياة كريمة", "العلم نور", "الوقت كالسيف", "ضوء القمر", "قوس قزح",
        "الإمبراطورة العثمانية", "الإمبراطورية العثمانية", "الدولة العثمانية",
        "الدولة العباسية", "الدولة الأموية", "الدولة الفاطمية"
    ]

    private let curatedWords: [String] = [
        "هندسة", "كيمياء", "كيميائية", "كيميائي", "فيزياء", "أحياء", "رياضيات",
        "مدرسة", "جامعة", "كلية", "معهد", "مستشفى", "مستشفيات", "كهرومغناطيسية",
        "دمار", "شامل", "سلام", "حرب", "نصر", "أمل", "حلم", "فرح", "سعادة",
        "صباح", "مساء", "ليل", "نهار", "شمس", "قمر", "نجم", "سماء", "أرض",
        "بحر", "نهر", "جبل", "صحراء", "غابة", "بيت", "منزل", "مدينة", "حديقة",
        "سيارة", "قطار", "طائرة", "سفينة", "كتاب", "قلم", "مكتب", "مفتاح",
        "هاتف", "حاسوب", "شاشة", "كاميرا", "صورة", "صوت", "رسالة", "برنامج",
        "رجل", "امرأة", "ولد", "بنت", "طفل", "صديق", "وطن", "دولة", "عمل",
        "نجاح", "جديد", "جديدة", "قديم", "كبير", "كبيرة", "صغير", "جميل", "جميلة",
        "في", "من", "على", "إلى", "عن", "مع", "كل", "الإسكندرية", "القاهرة",
        "العثمانية", "العثماني", "عثمانية", "الإمبراطورة", "الإمبراطورية",
        "العباسية", "الأموية", "الفاطمية", "الأيوبية", "المملوكية", "البيزنطية",
        "كلاسيكيات", "كلاسيكو", "اسكتشات", "الاسكتشات", "شاشليك", "تكتيكات",
        "سيليكات", "بلاستيك", "أكوستيك", "جرافيكس", "إنفوجرافيك", "سيناريوهات",
        "كليشيه", "فانتازيا", "بيولوجيا", "جيولوجيا", "ديمقراطية", "بيروقراطية",
        "أولمبياد", "لوجستيات", "بروتوكول", "كوليسترول", "بروتينات", "فيتامينات",
        "ميكروسكوب", "تلسكوب", "ستالايت", "ليزر", "بودكاست", "خوارزميات"
    ]

    private lazy var phraseEntries: [PhraseEntry] = {
        commonPhrases.compactMap { phrase in
            guard let counts = toCounts(phrase) else { return nil }
            let wc = phrase.split(whereSeparator: { $0.isWhitespace }).count
            return PhraseEntry(phrase: phrase, wordCount: wc, mask: toMask(counts), counts: counts)
        }
    }()

    private lazy var lexiconEntries: [WordEntry] = {
        var priorityMap: [String: Int] = [:]
        func addWord(_ raw: String, priority: Int) {
            let clean = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !clean.isEmpty, !clean.contains(" ") else { return }
            if let existing = priorityMap[clean], existing >= priority { return }
            priorityMap[clean] = priority
        }

        curatedWords.forEach { addWord($0, priority: 110) }
        CountryRepository.allCountries.forEach {
            addWord($0.nameAr, priority: 95)
            addWord($0.capitalAr, priority: 95)
        }
        for letter in WordGameRepository.allArabicLetters {
            let allCfg = Dictionary(uniqueKeysWithValues: GameCategory.allCases.map { ($0, GameCategoryConfig(count: 6, split: false)) })
            WordGameRepository.solve(letter: letter, configs: allCfg)?.itemsByCategory.values.flatMap { $0 }.forEach {
                addWord($0, priority: 85)
            }
        }
        for (idx, word) in loadCorpusWords().enumerated() {
            let prio: Int
            if idx < 500 { prio = 100 }
            else if idx < 2000 { prio = 88 }
            else if idx < 6000 { prio = 74 }
            else if idx < 15000 { prio = 60 }
            else if idx < 28000 { prio = 46 }
            else { prio = 34 }
            addWord(word, priority: prio)
        }

        var byNormalized: [String: WordEntry] = [:]
        for (word, prio) in priorityMap {
            guard let counts = toCounts(word) else { continue }
            let norm = normalizeArabicLettersOnly(word)
            guard norm.count >= 2 else { continue }
            let entry = WordEntry(
                word: word,
                length: norm.count,
                mask: toMask(counts),
                counts: counts,
                key: keyFromCounts(counts),
                priority: prio
            )
            if let prev = byNormalized[norm], prev.priority >= entry.priority { continue }
            byNormalized[norm] = entry
        }

        return byNormalized.values.sorted {
            if $0.priority != $1.priority { return $0.priority > $1.priority }
            return $0.length > $1.length
        }
    }()

    private lazy var exactWordByKey: [String: [WordEntry]] = {
        Dictionary(grouping: lexiconEntries, by: { $0.key })
    }()

    private init() {
        for (idx, ch) in alphabet.enumerated() {
            charToIndex[ch] = idx
        }
    }

    public func warmUp() {
        _ = exactWordByKey.count
        _ = phraseEntries.count
    }

    private func loadCorpusWords() -> [String] {
        let bundle = Bundle(for: UnscramblerBundleToken.self)
        guard let url = bundle.url(forResource: "arabic_words", withExtension: "txt")
            ?? Bundle.main.url(forResource: "arabic_words", withExtension: "txt"),
              let content = try? String(contentsOf: url, encoding: .utf8) else {
            return []
        }
        return content.split(whereSeparator: { $0.isNewline })
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { $0.count >= 2 }
    }

    public func solve(
        _ rawInput: String,
        maxResults: Int = 12,
        wordCountFilter: UnscrambleWordCountFilter = .any
    ) -> [UnscrambleSolution] {
        guard let targetCounts = toCounts(rawInput) else { return [] }
        let totalLen = targetCounts.reduce(0, +)
        guard totalLen >= 2 else { return [] }
        let targetMask = toMask(targetCounts)
        let targetKey = keyFromCounts(targetCounts)
        let rawSpecials = rawInput.filter { $0 == "ئ" || $0 == "ؤ" || $0 == "ة" }

        var results: [UnscrambleSolution] = []
        var seenText = Set<String>()
        let targetWC = wordCountFilter.targetWordCount

        func appendResult(_ sol: UnscrambleSolution) {
            if seenText.insert(sol.text).inserted {
                results.append(sol)
            }
        }

        for phrase in phraseEntries {
            if let wc = targetWC, phrase.wordCount != wc { continue }
            if (phrase.mask & targetMask) == phrase.mask && phrase.counts == targetCounts {
                appendResult(UnscrambleSolution(text: phrase.phrase, wordCount: phrase.wordCount, isKnownPhrase: true))
            }
        }

        if targetWC == nil || targetWC == 1 {
            exactWordByKey[targetKey]?.forEach { entry in
                appendResult(UnscrambleSolution(text: entry.word, wordCount: 1, isKnownPhrase: false))
            }
        }

        let needTwo = (targetWC == nil || targetWC == 2) && totalLen >= 4
        let needThree = (targetWC == nil || targetWC == 3) && totalLen >= 6
        let needFour = targetWC == nil && totalLen >= 9

        if (needTwo || needThree || needFour) && targetWC != 1 && results.count < maxResults {
            let candidates = lexiconEntries.filter { entry in
                entry.length < totalLen &&
                    (entry.mask & targetMask) == entry.mask &&
                    isSubset(entry.counts, of: targetCounts)
            }

            if !candidates.isEmpty {
                let byKey = Dictionary(grouping: candidates, by: { $0.key })

                var topTwo: [String] = []
                if needTwo {
                    var seenPairs = Set<String>()
                    var twoFound: [(Int, String)] = []
                    var remBuf = Array(repeating: 0, count: 28)
                    for w1 in candidates where w1.length <= totalLen - 2 {
                        subtractInto(targetCounts, w1.counts, &remBuf)
                        let remKey = keyFromCounts(remBuf)
                        guard let matches = byKey[remKey] else { continue }
                        for w2 in matches {
                            let ordered = orderWordsArabic([w1, w2])
                            let text = ordered.map { $0.word }.joined(separator: " ")
                            let canonical = ordered.map { $0.word }.sorted().joined(separator: "|")
                            if seenPairs.insert(canonical).inserted {
                                let specialBonus = countSpecialMatches(text, rawSpecials) * 20
                                let minLen = min(w1.length, w2.length)
                                let balBonus = minLen >= 3 ? 35 : 0
                                let score = w1.priority + w2.priority + minLen * 5 + balBonus + specialBonus
                                twoFound.append((score, text))
                            }
                        }
                    }
                    topTwo = twoFound.sorted { $0.0 > $1.0 }.map { $0.1 }
                }

                var topThree: [String] = []
                if needThree {
                    var seenTriples = Set<String>()
                    var threeFound: [(Int, String)] = []
                    var rem1 = Array(repeating: 0, count: 28)
                    var rem2 = Array(repeating: 0, count: 28)
                    let pool = Array(candidates.prefix(240))
                    outer: for i in pool.indices {
                        let w1 = pool[i]
                        if w1.length > totalLen - 4 { continue }
                        subtractInto(targetCounts, w1.counts, &rem1)
                        let rem1Len = totalLen - w1.length
                        for j in i..<pool.count {
                            let w2 = pool[j]
                            if w2.length > rem1Len - 2 || !isSubset(w2.counts, of: rem1) { continue }
                            subtractInto(rem1, w2.counts, &rem2)
                            guard let thirds = byKey[keyFromCounts(rem2)] else { continue }
                            for w3 in thirds {
                                let canonical = [w1.word, w2.word, w3.word].sorted().joined(separator: "|")
                                if seenTriples.insert(canonical).inserted {
                                    let ordered = orderWordsArabic([w1, w2, w3])
                                    let text = ordered.map { $0.word }.joined(separator: " ")
                                    let specialBonus = countSpecialMatches(text, rawSpecials) * 20
                                    let minLen = min(w1.length, min(w2.length, w3.length))
                                    let balBonus = minLen >= 3 ? 30 : 0
                                    let score = w1.priority + w2.priority + w3.priority + minLen * 4 + balBonus + specialBonus
                                    threeFound.append((score, text))
                                    if threeFound.count >= 60 { break outer }
                                }
                            }
                        }
                    }
                    topThree = Array(threeFound.sorted { $0.0 > $1.0 }.map { $0.1 }.prefix(maxResults))
                }

                if targetWC == 2 {
                    for text in topTwo.prefix(maxResults) {
                        appendResult(UnscrambleSolution(text: text, wordCount: 2, isKnownPhrase: false))
                    }
                } else if targetWC == 3 {
                    for text in topThree.prefix(maxResults) {
                        appendResult(UnscrambleSolution(text: text, wordCount: 3, isKnownPhrase: false))
                    }
                } else {
                    let threeReserve = topThree.isEmpty ? 0 : min(3, maxResults / 3 + 1)
                    let twoLimit = max(1, maxResults - results.count - threeReserve)
                    for text in topTwo.prefix(twoLimit) {
                        appendResult(UnscrambleSolution(text: text, wordCount: 2, isKnownPhrase: false))
                    }
                    for text in topThree where results.count < maxResults {
                        appendResult(UnscrambleSolution(text: text, wordCount: 3, isKnownPhrase: false))
                    }
                }

                if needFour && results.count < 2 {
                    var seenQuads = Set<String>()
                    var fourFound: [(Int, String)] = []
                    var rem1 = Array(repeating: 0, count: 28)
                    var rem2 = Array(repeating: 0, count: 28)
                    var rem3 = Array(repeating: 0, count: 28)
                    let pool4 = Array(candidates.prefix(65))
                    outer4: for i in pool4.indices {
                        let w1 = pool4[i]
                        if w1.length > totalLen - 6 { continue }
                        subtractInto(targetCounts, w1.counts, &rem1)
                        for j in i..<pool4.count {
                            let w2 = pool4[j]
                            if w2.length > (totalLen - w1.length) - 4 || !isSubset(w2.counts, of: rem1) { continue }
                            subtractInto(rem1, w2.counts, &rem2)
                            for k in j..<pool4.count {
                                let w3 = pool4[k]
                                if w3.length > (totalLen - w1.length - w2.length) - 2 || !isSubset(w3.counts, of: rem2) { continue }
                                subtractInto(rem2, w3.counts, &rem3)
                                guard let fourths = byKey[keyFromCounts(rem3)] else { continue }
                                for w4 in fourths {
                                    let canonical = [w1.word, w2.word, w3.word, w4.word].sorted().joined(separator: "|")
                                    if seenQuads.insert(canonical).inserted {
                                        let ordered = orderWordsArabic([w1, w2, w3, w4])
                                        let text = ordered.map { $0.word }.joined(separator: " ")
                                        let score = w1.priority + w2.priority + w3.priority + w4.priority
                                        fourFound.append((score, text))
                                        if fourFound.count >= 16 { break outer4 }
                                    }
                                }
                            }
                        }
                    }
                    for (_, text) in fourFound.sorted(by: { $0.0 > $1.0 }).prefix(maxResults) {
                        appendResult(UnscrambleSolution(text: text, wordCount: 4, isKnownPhrase: false))
                    }
                }
            }
        }

        return results.sorted {
            if $0.isKnownPhrase != $1.isKnownPhrase { return $0.isKnownPhrase }
            return $0.wordCount < $1.wordCount
        }.prefix(maxResults).map { $0 }
    }

    private func orderWordsArabic(_ words: [WordEntry]) -> [WordEntry] {
        func rank(_ w: WordEntry) -> Int {
            if w.word.hasSuffix("ية") || w.word.hasSuffix("اء") { return 2 }
            if w.length == 2 { return 1 }
            return 0
        }
        return words.sorted {
            let r0 = rank($0), r1 = rank($1)
            if r0 != r1 { return r0 < r1 }
            if $0.priority != $1.priority { return $0.priority > $1.priority }
            return $0.length > $1.length
        }
    }

    private func countSpecialMatches(_ candidate: String, _ rawSpecials: String) -> Int {
        guard !rawSpecials.isEmpty else { return 0 }
        return rawSpecials.filter { candidate.contains($0) }.count
    }

    private func mapChar(_ ch: Character) -> Character {
        switch ch {
        case "أ", "إ", "آ", "ٱ": return "ا"
        case "ة": return "ه"
        case "ى", "ئ": return "ي"
        case "ؤ": return "و"
        default: return ch
        }
    }

    private func normalizeArabicLettersOnly(_ raw: String) -> String {
        var out = ""
        for ch in raw {
            let mapped = mapChar(ch)
            if charToIndex[mapped] != nil { out.append(mapped) }
        }
        return out
    }

    private func toCounts(_ raw: String) -> [Int]? {
        var counts = Array(repeating: 0, count: 28)
        var total = 0
        for ch in raw {
            if let idx = charToIndex[mapChar(ch)] {
                counts[idx] += 1
                total += 1
            }
        }
        return total > 0 ? counts : nil
    }

    private func toMask(_ counts: [Int]) -> UInt32 {
        var mask: UInt32 = 0
        for i in counts.indices where counts[i] > 0 {
            mask |= (UInt32(1) << i)
        }
        return mask
    }

    private func isSubset(_ sub: [Int], of sup: [Int]) -> Bool {
        for i in sub.indices where sub[i] > sup[i] { return false }
        return true
    }

    private func subtractInto(_ sup: [Int], _ sub: [Int], _ out: inout [Int]) {
        for i in sup.indices { out[i] = sup[i] - sub[i] }
    }

    private func keyFromCounts(_ counts: [Int]) -> String {
        var sb = ""
        for i in counts.indices {
            let c = counts[i]
            if c > 0 {
                sb.append(alphabet[i])
                if c > 1 { sb.append(String(c)) }
            }
        }
        return sb
    }
}
