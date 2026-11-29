import Foundation

public struct MathEvalResult {
    public let expression: String
    public let formattedResult: String
}

public enum MathEvaluator {
    private static let validChars = Set("0123456789٠١٢٣٤٥٦٧٨٩.,()+-*/×÷%^ ")
    private static let operatorChars = Set("+-*/×÷%^")

    public static func evaluateTrailingExpression(_ textBeforeCursor: String) -> MathEvalResult? {
        guard !textBeforeCursor.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return nil }
        var chars: [Character] = []
        for ch in textBeforeCursor.reversed() {
            if validChars.contains(ch) {
                chars.append(ch)
            } else {
                break
            }
        }
        let raw = String(chars.reversed()).trimmingCharacters(in: .whitespaces)
        guard raw.count >= 2, raw.contains(where: { operatorChars.contains($0) }) else { return nil }
        guard let value = evaluate(raw) else { return nil }
        return MathEvalResult(expression: raw, formattedResult: formatNumber(value))
    }

    public static func evaluate(_ input: String) -> Double? {
        let normalized = normalizeDigitsAndOps(input).filter { !$0.isWhitespace }
        guard !normalized.isEmpty else { return nil }
        var parser = Parser(Array(normalized))
        guard let result = parser.parseExpression(), parser.pos == parser.chars.count,
              !result.isNaN, !result.isInfinite else {
            return nil
        }
        return result
    }

    public static func formatNumber(_ value: Double) -> String {
        if value.isNaN || value.isInfinite { return "" }
        let rounded = Foundation.round(value)
        if abs(value - rounded) < 1e-9 && abs(rounded) < 1e15 {
            return String(Int64(rounded))
        }
        let formatter = NumberFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = 6
        formatter.usesGroupingSeparator = false
        return formatter.string(from: NSNumber(value: value)) ?? String(value)
    }

    private static func normalizeDigitsAndOps(_ text: String) -> String {
        var out = ""
        out.reserveCapacity(text.count)
        for ch in text {
            switch ch {
            case "٠": out.append("0")
            case "١": out.append("1")
            case "٢": out.append("2")
            case "٣": out.append("3")
            case "٤": out.append("4")
            case "٥": out.append("5")
            case "٦": out.append("6")
            case "٧": out.append("7")
            case "٨": out.append("8")
            case "٩": out.append("9")
            case "×": out.append("*")
            case "÷": out.append("/")
            case "،": out.append(".")
            default: out.append(ch)
            }
        }
        return out
    }

    private struct Parser {
        let chars: [Character]
        var pos = 0

        init(_ chars: [Character]) {
            self.chars = chars
        }

        mutating func parseExpression() -> Double? {
            guard var x = parseTerm() else { return nil }
            while pos < chars.count {
                let op = chars[pos]
                if op == "+" {
                    pos += 1
                    guard let rhs = parseTerm() else { return nil }
                    x += rhs
                } else if op == "-" {
                    pos += 1
                    guard let rhs = parseTerm() else { return nil }
                    x -= rhs
                } else {
                    break
                }
            }
            return x
        }

        mutating func parseTerm() -> Double? {
            guard var x = parsePower() else { return nil }
            while pos < chars.count {
                let op = chars[pos]
                if op == "*" {
                    pos += 1
                    guard let rhs = parsePower() else { return nil }
                    x *= rhs
                } else if op == "/" {
                    pos += 1
                    guard let rhs = parsePower(), abs(rhs) >= 1e-15 else { return nil }
                    x /= rhs
                } else if op == "%" {
                    pos += 1
                    if pos < chars.count && (chars[pos].isNumber || chars[pos] == "(" || chars[pos] == ".") {
                        guard let rhs = parsePower() else { return nil }
                        x = (x / 100.0) * rhs
                    } else {
                        x /= 100.0
                    }
                } else {
                    break
                }
            }
            return x
        }

        mutating func parsePower() -> Double? {
            guard var x = parseFactor() else { return nil }
            while pos < chars.count && chars[pos] == "^" {
                pos += 1
                guard let rhs = parseFactor() else { return nil }
                x = pow(x, rhs)
            }
            return x
        }

        mutating func parseFactor() -> Double? {
            if pos < chars.count && chars[pos] == "+" {
                pos += 1
                return parseFactor()
            }
            if pos < chars.count && chars[pos] == "-" {
                pos += 1
                guard let v = parseFactor() else { return nil }
                return -v
            }
            guard pos < chars.count else { return nil }
            if chars[pos] == "(" {
                pos += 1
                guard let x = parseExpression(), pos < chars.count, chars[pos] == ")" else { return nil }
                pos += 1
                return x
            }
            let start = pos
            var hasDot = false
            while pos < chars.count && (chars[pos].isNumber || chars[pos] == ".") {
                if chars[pos] == "." {
                    if hasDot { return nil }
                    hasDot = true
                }
                pos += 1
            }
            if pos == start { return nil }
            return Double(String(chars[start..<pos]))
        }
    }
}
