import Foundation

public struct AutoCorrectResult {
    public let replacement: String?
    public let suggestions: [String]
}

public enum AutoCorrector {
    private static let arabicDirectFixes: [String: String] = [
        "انا": "أنا", "انت": "أنت", "انتي": "أنتِ", "انتم": "أنتم",
        "احمد": "أحمد", "اكثر": "أكثر", "اقل": "أقل", "افضل": "أفضل",
        "اول": "أول", "اخر": "آخر", "ايضا": "أيضاً", "احيانا": "أحياناً",
        "اهلا": "أهلاً", "شكرا": "شكراً", "عفوا": "عفواً", "جدا": "جداً",
        "فعلا": "فعلاً", "طبعا": "طبعاً", "دائما": "دائماً", "ابدا": "أبداً",
        "اسف": "آسف", "الان": "الآن", "الى": "إلى", "الي": "إلى",
        "اذا": "إذا", "ان": "أن", "لان": "لأن", "لانه": "لأنه",
        "لاكن": "لكن", "هاذا": "هذا", "هزا": "هذا", "هاذه": "هذه",
        "هذى": "هذه", "ذالك": "ذلك", "كذالك": "كذلك", "اللذي": "الذي",
        "اللتي": "التي", "الذى": "الذي", "التى": "التي",
        "انشاءالله": "إن شاء الله", "ماشاءالله": "ما شاء الله",
        "اللسلام": "السلام", "السلاام": "السلام", "اسلام": "السلام",
        "علليكم": "عليكم", "عليكوم": "عليكم", "عيكم": "عليكم",
        "ورحمه": "ورحمة", "مرحبا": "مرحباً", "مرحباا": "مرحباً",
        "ازيك": "إزيك", "ازاى": "إزاي", "ايه": "إيه", "امتى": "إمتى",
        "انتا": "أنت", "هوا": "هو", "هيا": "هي", "اللى": "اللي",
        "برنامح": "برنامج", "اعدادات": "إعدادات", "الاعدادات": "الإعدادات"
    ]

    private static let arabicDictionary: [String] = [
        "السلام", "عليكم", "ورحمة", "الله", "وبركاته", "صباح", "الخير", "مساء", "النور",
        "أهلاً", "مرحباً", "كيف", "حالك", "الحمد", "بخير", "شكراً", "عفواً",
        "أنا", "أنت", "هو", "هي", "نحن", "هم", "هذا", "هذه", "ذلك", "تلك",
        "الذي", "التي", "إلى", "على", "في", "عن", "مع", "اليوم", "غداً", "أمس", "الآن",
        "جديد", "قديم", "كبير", "صغير", "جميل", "رائع", "ممتاز", "سريع", "مهم", "سهل",
        "مصر", "القاهرة", "السعودية", "الرياض", "الإمارات", "دبي", "الكويت", "قطر",
        "ما", "لا", "يا", "نعم", "طبعاً", "برنامج", "كيبورد", "تطبيق", "الإعدادات"
    ]

    private struct RankedArabicWord {
        let word: String
        let norm: String
        let rank: Int
    }

    private final class AutoCorrectorBundleToken {}

    private static let arabicWordSet: Set<String> = Set(arabicDictionary)

    private static let corpusEntries: [RankedArabicWord] = {
        var seen = Set<String>()
        var list: [RankedArabicWord] = []
        list.reserveCapacity(48000)

        for (idx, w) in arabicDictionary.enumerated() {
            let clean = w.trimmingCharacters(in: .whitespacesAndNewlines)
            if clean.count >= 2 && !clean.contains(" ") && seen.insert(clean).inserted {
                list.append(RankedArabicWord(word: clean, norm: CountryRepository.normalizeArabic(clean), rank: idx))
            }
        }

        let bundle = Bundle(for: AutoCorrectorBundleToken.self)
        if let url = bundle.url(forResource: "arabic_words", withExtension: "txt")
            ?? Bundle.main.url(forResource: "arabic_words", withExtension: "txt"),
           let content = try? String(contentsOf: url, encoding: .utf8) {
            var lineIdx = 0
            for raw in content.split(whereSeparator: { $0.isNewline }) {
                let clean = raw.trimmingCharacters(in: .whitespaces)
                if clean.count >= 2 && !clean.contains(" ") && seen.insert(clean).inserted {
                    let norm = CountryRepository.normalizeArabic(clean)
                    if norm.count >= 2 {
                        list.append(RankedArabicWord(word: clean, norm: norm, rank: 1000 + lineIdx))
                    }
                }
                lineIdx += 1
            }
        }
        return list
    }()

    private static let allArabicWordSet: Set<String> = {
        Set(corpusEntries.map { $0.word })
    }()

    private static let arabicPrefixBuckets: [String: [RankedArabicWord]] = {
        var map: [String: [RankedArabicWord]] = [:]
        for entry in corpusEntries where entry.norm.count >= 2 {
            let key = String(entry.norm.prefix(2))
            map[key, default: []].append(entry)
        }
        return map
    }()

    private static let arabicFuzzyPool: [RankedArabicWord] = {
        Array(corpusEntries.prefix(5500))
    }()

    public static func warmUp() {
        _ = arabicPrefixBuckets.count
        _ = allArabicWordSet.count
    }

    private static let englishDirectFixes: [String: String] = [
        "teh": "the", "hte": "the", "adn": "and", "taht": "that", "wiht": "with",
        "thsi": "this", "recieve": "receive", "beleive": "believe", "seperate": "separate",
        "definately": "definitely", "adress": "address", "becuase": "because",
        "freind": "friend", "tommorow": "tomorrow", "im": "I'm", "dont": "don't",
        "cant": "can't", "wont": "won't", "helo": "hello", "thnaks": "thanks"
    ]

    private static let englishDictionary: [String] = [
        "the", "and", "that", "with", "this", "from", "they", "have", "what", "when",
        "hello", "thanks", "please", "sorry", "morning", "night", "today", "tomorrow",
        "friend", "home", "phone", "message", "keyboard", "settings", "world", "good"
    ]

    private static let englishWordSet: Set<String> = Set(englishDictionary)

    private static let arabicTrigramNextMap: [String: [String]] = [
        "السلام عليكم": ["ورحمة", "يا", "أهلاً"],
        "عليكم ورحمه": ["الله"],
        "ورحمه الله": ["وبركاته"],
        "صباح الخير": ["يا", "عامل", "كيف"],
        "مساء الخير": ["يا", "عامل", "كيف"],
        "ان شاء": ["الله"],
        "ما شاء": ["الله"],
        "بسم الله": ["الرحمن", "توكلنا"],
        "الله الرحمن": ["الرحيم"],
        "الحمد لله": ["رب", "على", "دائماً"],
        "كل عام": ["وأنتم", "وأنت"],
        "كل سنه": ["وأنتم", "وأنت"],
        "عام وانتم": ["بخير", "طيبين"],
        "تصبح علي": ["خير"],
        "في امان": ["الله"],
        "جزاك الله": ["خيراً", "كل"],
        "لا اله": ["إلا"],
        "اله الا": ["الله"]
    ]

    private static let arabicBigramNextMap: [String: [String]] = [
        "السلام": ["عليكم", "ورحمة", "يا"],
        "عليكم": ["ورحمة", "السلام", "أهلاً"],
        "ورحمه": ["الله", "وبركاته"],
        "الله": ["وبركاته", "أكبر", "يبارك", "يرحمك", "يحفظك"],
        "صباح": ["الخير", "النور", "الفل", "الورد"],
        "مساء": ["الخير", "النور", "الفل", "الورد"],
        "اهلا": ["بك", "وسهلاً", "بيك", "حضرتك"],
        "مرحبا": ["بك", "بكم", "يا"],
        "كيف": ["حالك", "الحال", "الأخبار"],
        "ازيك": ["عامل", "يا", "أخبارك"],
        "عامل": ["إيه", "أخبارك", "شغل"],
        "الحمد": ["لله", "رب"],
        "سبحان": ["الله", "ربي"],
        "بسم": ["الله", "الرحمن"],
        "ان": ["شاء", "الله", "كان"],
        "شاء": ["الله"],
        "ما": ["شاء", "أخبارك", "رأيك", "هو"],
        "لا": ["إله", "بأس", "مشكلة", "تقلق"],
        "شكرا": ["جزيلاً", "لك", "يا", "على"],
        "عفوا": ["يا", "تحت", "أمرك"],
        "جزاك": ["الله", "خيراً"],
        "كل": ["عام", "سنة", "خير", "شيء"],
        "عام": ["وأنتم", "وأنت", "جديد"],
        "وانتم": ["بخير", "طيبين"],
        "رمضان": ["كريم", "مبارك"],
        "عيد": ["مبارك", "سعيد", "الفطر", "الأضحى"],
        "تصبح": ["على", "بخير"],
        "علي": ["خير", "حسب", "طول", "الفور"],
        "من": ["فضلك", "الممكن", "الأفضل", "جديد"],
        "لو": ["سمحت", "ممكن", "تفضلت"],
        "تحت": ["أمرك", "الطلب"],
        "مع": ["السلامة", "بعض", "الأسف"],
        "في": ["أمان", "الوقت", "البيت", "الحقيقة"],
        "امان": ["الله"],
        "يا": ["رب", "أخي", "صديقي", "غالي"],
        "انا": ["بخير", "جاهز", "أريد", "موجود"],
        "انت": ["بخير", "فين", "جاهز", "أين"],
        "ممكن": ["نتكلم", "مساعدة", "أعرف", "تبعت"],
        "عشان": ["كده", "خاطر", "نخلص"],
        "مبروك": ["عليك", "النجاح", "يا"],
        "بالتوفيق": ["إن", "دائماً", "لك"],
        "الامبراطوره": ["العثمانية"],
        "الامبراطوريه": ["العثمانية", "الرومانية"],
        "مصر": ["أم", "القاهرة", "العربية"]
    ]

    private static let englishBigramNextMap: [String: [String]] = [
        "hello": ["world", "friend", "there"],
        "hi": ["there", "friend"],
        "how": ["are", "is", "about", "to"],
        "are": ["you", "we", "they"],
        "good": ["morning", "night", "luck", "job"],
        "thank": ["you"],
        "thanks": ["for", "a", "again"],
        "please": ["send", "check", "help", "wait"],
        "see": ["you", "soon", "tomorrow"],
        "i": ["am", "will", "have", "need"],
        "happy": ["birthday", "new", "day"],
        "what": ["is", "time", "about"],
        "in": ["the", "a", "my"],
        "on": ["the", "my", "time"],
        "to": ["be", "do", "the", "go"]
    ]

    private static var learnedBigrams: [String: [String]] = [:]
    private static let lock = NSLock()

    public static func recordBigram(previousWord: String?, nextWord: String?) {
        let prev = previousWord?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let next = nextWord?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard prev.count >= 2, next.count >= 2 else { return }
        let key = CountryRepository.isArabicText(prev)
            ? CountryRepository.normalizeArabic(prev)
            : prev.lowercased()
        guard !key.isEmpty else { return }
        lock.lock()
        defer { lock.unlock() }
        var list = learnedBigrams[key] ?? []
        list.removeAll { $0 == next }
        list.insert(next, at: 0)
        if list.count > 4 { list = Array(list.prefix(4)) }
        learnedBigrams[key] = list
    }

    public static func predictNextWords(
        _ textBeforeCursor: String,
        preferEnglish: Bool = false,
        maxSuggestions: Int = 5
    ) -> [String] {
        let trimmedEnd = String(textBeforeCursor.reversed().drop(while: { $0.isWhitespace }).reversed())
        if trimmedEnd.isEmpty || textBeforeCursor.hasSuffix("\n") {
            return Array((preferEnglish ? ["Hello", "How", "Good", "Thanks", "Please"] : ["السلام", "صباح", "مساء", "أهلاً", "كيف"]).prefix(maxSuggestions))
        }
        if let lastCh = trimmedEnd.last, [".", "!", "؟", "?"].contains(lastCh) {
            return Array((preferEnglish ? ["Hello", "How", "Good", "Thanks", "Please"] : ["السلام", "صباح", "مساء", "أهلاً", "كيف"]).prefix(maxSuggestions))
        }

        let seps = CharacterSet.whitespacesAndNewlines.union(CharacterSet(charactersIn: "،,.;:!?؟()[]\""))
        let tokens = trimmedEnd.components(separatedBy: seps).filter { !$0.isEmpty }
        guard let lastWord = tokens.last else { return [] }
        let prevWord = tokens.count >= 2 ? tokens[tokens.count - 2] : nil

        var ordered: [String] = []
        func appendUnique(_ list: [String]) {
            for w in list where !ordered.contains(w) { ordered.append(w) }
        }

        if CountryRepository.isArabicText(lastWord) {
            let normLast = CountryRepository.normalizeArabic(lastWord)
            lock.lock()
            let learned = learnedBigrams[normLast] ?? []
            lock.unlock()
            appendUnique(learned)
            if let prev = prevWord {
                let trigramKey = "\(CountryRepository.normalizeArabic(prev)) \(normLast)"
                if let tri = arabicTrigramNextMap[trigramKey] { appendUnique(tri) }
            }
            if let bi = arabicBigramNextMap[normLast] { appendUnique(bi) }
            for fb in ["في", "من", "على", "يا", "و"] where ordered.count < maxSuggestions {
                if CountryRepository.normalizeArabic(fb) != normLast { appendUnique([fb]) }
            }
        } else {
            let lowerLast = lastWord.lowercased()
            lock.lock()
            let learned = learnedBigrams[lowerLast] ?? []
            lock.unlock()
            appendUnique(learned)
            if let bi = englishBigramNextMap[lowerLast] { appendUnique(bi) }
            for fb in ["the", "to", "and", "in", "for"] where ordered.count < maxSuggestions {
                if fb != lowerLast { appendUnique([fb]) }
            }
        }
        return Array(ordered.prefix(maxSuggestions))
    }

    public static func suggest(_ word: String) -> AutoCorrectResult {
        let trimmed = word.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return AutoCorrectResult(replacement: nil, suggestions: []) }
        if CountryRepository.isArabicText(trimmed) {
            return suggestArabic(trimmed)
        }
        return suggestEnglish(trimmed)
    }

    public static func autoCorrectWord(_ word: String) -> String? {
        let trimmed = word.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else { return nil }
        return suggest(trimmed).replacement
    }

    public static func autoCorrectSentence(_ sentence: String) -> String {
        let trimmed = sentence.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return sentence }
        return trimmed.split(whereSeparator: { $0.isWhitespace }).map { token in
            let s = String(token)
            return autoCorrectWord(s) ?? s
        }.joined(separator: " ")
    }

    private static func collectArabicPrefixMatches(
        normPrefix: String,
        excludeWord: String? = nil,
        limit: Int = 4
    ) -> [String] {
        guard !normPrefix.isEmpty else { return [] }
        let pool: [RankedArabicWord]
        if normPrefix.count >= 2 {
            pool = arabicPrefixBuckets[String(normPrefix.prefix(2))] ?? []
        } else {
            pool = Array(corpusEntries.prefix(250))
        }
        var out: [String] = []
        var seenNorm = Set<String>()
        if let ex = excludeWord {
            seenNorm.insert(CountryRepository.normalizeArabic(ex))
        }
        for entry in pool where entry.norm.hasPrefix(normPrefix) && entry.word != excludeWord {
            if seenNorm.insert(entry.norm).inserted {
                out.append(entry.word)
                if out.count >= limit { break }
            }
        }
        return out
    }

    private static func suggestArabic(_ word: String) -> AutoCorrectResult {
        if let direct = arabicDirectFixes[word], direct != word {
            let extra = collectArabicPrefixMatches(normPrefix: CountryRepository.normalizeArabic(word), excludeWord: direct, limit: 3)
            return AutoCorrectResult(replacement: direct, suggestions: [direct] + extra)
        }
        let norm = CountryRepository.normalizeArabic(word)
        if allArabicWordSet.contains(word) {
            let completions = collectArabicPrefixMatches(normPrefix: norm, excludeWord: word, limit: 3)
            return AutoCorrectResult(replacement: nil, suggestions: [word] + completions)
        }
        if let normExact = arabicDictionary.first(where: { CountryRepository.normalizeArabic($0) == norm }), normExact != word {
            return AutoCorrectResult(replacement: normExact, suggestions: [normExact])
        }
        let prefixes = collectArabicPrefixMatches(normPrefix: norm, limit: 4)
        var fuzzy: String? = nil
        if word.count >= 3 && prefixes.isEmpty {
            let maxDist = norm.count >= 5 ? 2 : 1
            fuzzy = arabicFuzzyPool
                .map { ($0, editDistance(norm, $0.norm)) }
                .filter { $0.1 >= 1 && $0.1 <= maxDist && abs($0.0.word.count - word.count) <= 1 }
                .sorted { lhs, rhs in
                    if lhs.1 != rhs.1 { return lhs.1 < rhs.1 }
                    return lhs.0.rank < rhs.0.rank
                }
                .first?.0.word
        }
        let rep = prefixes.isEmpty ? fuzzy : nil
        var all: [String] = []
        if let r = rep { all.append(r) }
        for p in prefixes where !all.contains(p) { all.append(p) }
        return AutoCorrectResult(replacement: rep, suggestions: Array(all.prefix(4)))
    }

    private static func suggestEnglish(_ word: String) -> AutoCorrectResult {
        let lower = word.lowercased()
        if let direct = englishDirectFixes[lower] {
            let cased = matchCasing(original: word, target: direct)
            return AutoCorrectResult(replacement: cased, suggestions: [cased])
        }
        if englishWordSet.contains(lower) {
            let completions = englishDictionary.filter { $0.hasPrefix(lower) && $0 != lower }.prefix(3)
            return AutoCorrectResult(replacement: nil, suggestions: [word] + completions)
        }
        let prefixes = Array(englishDictionary.filter { $0.hasPrefix(lower) }.prefix(3))
        var fuzzy: String? = nil
        if lower.count >= 3 {
            let maxDist = lower.count >= 5 ? 2 : 1
            fuzzy = englishDictionary
                .map { ($0, editDistance(lower, $0)) }
                .filter { $0.1 >= 1 && $0.1 <= maxDist && abs($0.0.count - lower.count) <= 1 }
                .sorted { $0.1 < $1.1 }
                .first.map { matchCasing(original: word, target: $0.0) }
        }
        let rep = prefixes.isEmpty ? fuzzy : nil
        var all: [String] = []
        if let r = rep { all.append(r) }
        for p in prefixes where !all.contains(p) { all.append(p) }
        return AutoCorrectResult(replacement: rep, suggestions: Array(all.prefix(3)))
    }

    private static func matchCasing(original: String, target: String) -> String {
        guard let first = original.first, !target.contains("'") && target != "I" else { return target }
        if first.isUppercase {
            return target.prefix(1).uppercased() + target.dropFirst()
        }
        return target
    }

    public static func editDistance(_ a: String, _ b: String) -> Int {
        let aChars = Array(a)
        let bChars = Array(b)
        let m = aChars.count
        let n = bChars.count
        if m == 0 { return n }
        if n == 0 { return m }
        var dp = Array(repeating: Array(repeating: 0, count: n + 1), count: m + 1)
        for i in 0...m { dp[i][0] = i }
        for j in 0...n { dp[0][j] = j }
        for i in 1...m {
            for j in 1...n {
                let cost = aChars[i - 1] == bChars[j - 1] ? 0 : 1
                var best = min(dp[i - 1][j] + 1, min(dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost))
                if i > 1 && j > 1 && aChars[i - 1] == bChars[j - 2] && aChars[i - 2] == bChars[j - 1] {
                    best = min(best, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }
}
