import Foundation

public enum SplitPatternMode: String, CaseIterable {
    case allSplit = "ALL_SPLIT"
    case firstSolidRestSplit = "FIRST_SOLID_REST_SPLIT"
    case allSplitLastSolid = "ALL_SPLIT_LAST_SOLID"
    case firstSplitRestSolid = "FIRST_SPLIT_REST_SOLID"

    public var labelAr: String {
        switch self {
        case .allSplit: return "كله مفكك"
        case .firstSolidRestSplit: return "أول صريح + مفكك"
        case .allSplitLastSolid: return "مفكك + آخر صريح"
        case .firstSplitRestSolid: return "أول مفكك + صريح"
        }
    }
}

public struct TrailingWordMatch {
    public let word: String
    public let trailingSpacesLength: Int
}

public enum TextSplitter {
    public static func splitText(
        _ input: String,
        wordSpacingMode: WordSpacingMode = .singleSpace,
        patternMode: SplitPatternMode = .allSplit
    ) -> String {
        let trimmed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return "" }

        let wordSep = wordSpacingMode == .doubleSpace ? "  " : " "
        let lines = trimmed.components(separatedBy: "\n")
        return lines.map { line in
            let cleanLine = line.trimmingCharacters(in: .whitespaces)
            if cleanLine.isEmpty { return "" }
            let words = cleanLine.split(whereSeparator: { $0.isWhitespace }).map(String.init)
            let lastIdx = words.count - 1
            return words.enumerated().map { index, word in
                let shouldSplit: Bool
                switch patternMode {
                case .allSplit:
                    shouldSplit = true
                case .firstSolidRestSplit:
                    shouldSplit = index > 0
                case .allSplitLastSolid:
                    shouldSplit = index < lastIdx
                case .firstSplitRestSolid:
                    shouldSplit = index == 0
                }
                return shouldSplit ? splitWord(word) : word
            }.joined(separator: wordSep)
        }.joined(separator: "\n")
    }

    public static func splitWord(_ word: String) -> String {
        word.filter { !$0.isWhitespace }.map { String($0) }.joined(separator: " ")
    }

    public static func findTrailingWordBeforeSpaces(_ line: String) -> TrailingWordMatch? {
        guard let last = line.last, last.isWhitespace else { return nil }
        var idx = line.endIndex
        var spacesLen = 0
        while idx > line.startIndex {
            let prev = line.index(before: idx)
            let ch = line[prev]
            if ch == "\n" { return nil }
            if ch.isWhitespace {
                spacesLen += 1
                idx = prev
            } else {
                break
            }
        }
        guard spacesLen > 0, idx > line.startIndex else { return nil }
        let wordEnd = idx
        while idx > line.startIndex {
            let prev = line.index(before: idx)
            if line[prev].isWhitespace { break }
            idx = prev
        }
        let word = String(line[idx..<wordEnd])
        guard !word.isEmpty else { return nil }
        return TrailingWordMatch(word: word, trailingSpacesLength: spacesLen)
    }

    public static func formatKeyForLiveSplit(charBeforeCursor: Character?, keyText: String) -> String {
        guard !keyText.isEmpty else { return "" }
        if let prev = charBeforeCursor, !prev.isWhitespace {
            return " " + keyText
        }
        return keyText
    }
}
