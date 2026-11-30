import Foundation

public enum NumberTransformMode: String, CaseIterable {
    case none = "NONE"
    case reverseOnly = "REVERSE_ONLY"
    case solidPlusReverse = "SOLID_PLUS_REVERSE"
    case pairDots = "PAIR_DOTS"

    public var labelAr: String {
        switch self {
        case .none: return "عادي"
        case .reverseOnly: return "عكس"
        case .solidPlusReverse: return "عكس صريح"
        case .pairDots: return "خانتين ."
        }
    }
}

public enum NumberTransformer {
    public static func isSupportedDigit(_ ch: Character) -> Bool {
        guard let scalar = ch.unicodeScalars.first, ch.unicodeScalars.count == 1 else { return false }
        let v = scalar.value
        return (v >= 0x30 && v <= 0x39) || (v >= 0x0660 && v <= 0x0669)
    }

    public static func reverseOnly(_ digits: String) -> String {
        let only = digits.filter { isSupportedDigit($0) }
        return String(only.reversed())
    }

    public static func solidPlusReverse(_ digits: String) -> String {
        let only = digits.filter { isSupportedDigit($0) }
        guard !only.isEmpty else { return "" }
        return only + String(only.reversed())
    }

    public static func formatPairDots(_ digits: String) -> String {
        let only = Array(digits.filter { isSupportedDigit($0) })
        guard !only.isEmpty else { return "" }
        var groups: [String] = []
        var i = 0
        while i < only.count {
            let end = min(i + 2, only.count)
            groups.append(String(only[i..<end]))
            i += 2
        }
        return groups.joined(separator: ".")
    }

    public static func transformDigits(_ rawDigits: String, mode: NumberTransformMode) -> String {
        let only = rawDigits.filter { isSupportedDigit($0) }
        switch mode {
        case .none: return only
        case .reverseOnly: return reverseOnly(only)
        case .solidPlusReverse: return solidPlusReverse(only)
        case .pairDots: return formatPairDots(only)
        }
    }
}
