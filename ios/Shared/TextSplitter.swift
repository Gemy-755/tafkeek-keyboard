import Foundation

public enum TextSplitter {
    public static func splitText(
        _ input: String,
        wordSpacingMode: WordSpacingMode = .singleSpace
    ) -> String {
        let trimmed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return "" }

        let wordSep = wordSpacingMode == .doubleSpace ? "  " : " "
        let lines = trimmed.components(separatedBy: "\n")
        return lines.map { line in
            let cleanLine = line.trimmingCharacters(in: .whitespaces)
            if cleanLine.isEmpty { return "" }
            let words = cleanLine.split(whereSeparator: { $0.isWhitespace })
            return words.map { word in
                word.filter { !$0.isWhitespace }.map { String($0) }.joined(separator: " ")
            }.joined(separator: wordSep)
        }.joined(separator: "\n")
    }

    public static func formatKeyForLiveSplit(charBeforeCursor: Character?, keyText: String) -> String {
        guard !keyText.isEmpty else { return "" }
        if let prev = charBeforeCursor, !prev.isWhitespace {
            return " " + keyText
        }
        return keyText
    }
}
