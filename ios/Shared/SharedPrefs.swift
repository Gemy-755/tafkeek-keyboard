import CoreGraphics
import Foundation

public enum KeyboardMode: String, CaseIterable {
    case split = "SPLIT"
    case capitals = "CAPITALS"
    case wordGame = "WORD_GAME"
    case unscramble = "UNSCRAMBLE"
    case flags = "FLAGS"
    case calculator = "CALCULATOR"
    case normal = "NORMAL"

    public var labelAr: String {
        switch self {
        case .split: return "تفكيك"
        case .capitals: return "عواصم"
        case .wordGame: return "أوتوبيس"
        case .unscramble: return "مبعثرة"
        case .flags: return "أعلام"
        case .calculator: return "حاسبة"
        case .normal: return "عادي"
        }
    }
}

public enum KeyboardSize: String, CaseIterable {
    case medium = "MEDIUM"
    case large = "LARGE"
    case xlarge = "XLARGE"

    public var rowHeight: CGFloat {
        switch self {
        case .medium: return 46
        case .large: return 54
        case .xlarge: return 62
        }
    }

    public var keyFontSize: CGFloat {
        switch self {
        case .medium: return 21
        case .large: return 23
        case .xlarge: return 25
        }
    }

    public var labelAr: String {
        switch self {
        case .medium: return "عادي"
        case .large: return "كبير"
        case .xlarge: return "كبير جداً"
        }
    }
}

public enum UnscrambleWordCountFilter: String, CaseIterable {
    case any = "ANY"
    case one = "ONE"
    case two = "TWO"
    case three = "THREE"

    public var targetWordCount: Int? {
        switch self {
        case .any: return nil
        case .one: return 1
        case .two: return 2
        case .three: return 3
        }
    }

    public var labelAr: String {
        switch self {
        case .any: return "الكل"
        case .one: return "1 كلمة"
        case .two: return "2 كلمتين"
        case .three: return "3 كلمات"
        }
    }
}

public enum WordSpacingMode: String, CaseIterable {
    case singleSpace = "SINGLE_SPACE"
    case doubleSpace = "DOUBLE_SPACE"
}

public final class SharedPrefs {
    public static let shared = SharedPrefs()
    public static let appGroupId = "group.com.tafkeek.keyboard"

    private let defaults: UserDefaults

    public init(defaults: UserDefaults = UserDefaults(suiteName: SharedPrefs.appGroupId) ?? .standard) {
        self.defaults = defaults
    }

    public var mode: KeyboardMode {
        get { KeyboardMode(rawValue: defaults.string(forKey: "keyboard_mode") ?? "") ?? .split }
        set { defaults.set(newValue.rawValue, forKey: "keyboard_mode") }
    }

    public var keyboardSize: KeyboardSize {
        get { KeyboardSize(rawValue: defaults.string(forKey: "keyboard_size") ?? "") ?? .large }
        set { defaults.set(newValue.rawValue, forKey: "keyboard_size") }
    }

    public var wordSpacingMode: WordSpacingMode {
        get { WordSpacingMode(rawValue: defaults.string(forKey: "word_spacing_mode") ?? "") ?? .singleSpace }
        set { defaults.set(newValue.rawValue, forKey: "word_spacing_mode") }
    }

    public var splitPatternMode: SplitPatternMode {
        get { SplitPatternMode(rawValue: defaults.string(forKey: "split_pattern_mode") ?? "") ?? .allSplit }
        set { defaults.set(newValue.rawValue, forKey: "split_pattern_mode") }
    }

    public var fastTouchOnDown: Bool {
        get { defaults.bool(forKey: "fast_touch_on_down") }
        set { defaults.set(newValue, forKey: "fast_touch_on_down") }
    }

    public var longPressDelayMs: Int {
        get {
            let val = defaults.integer(forKey: "long_press_delay_ms")
            return val == 0 ? 220 : min(max(val, 120), 600)
        }
        set { defaults.set(min(max(newValue, 120), 600), forKey: "long_press_delay_ms") }
    }

    public var deleteRepeatIntervalSeconds: TimeInterval {
        if longPressDelayMs <= 160 { return 0.035 }
        if longPressDelayMs <= 240 { return 0.050 }
        if longPressDelayMs <= 340 { return 0.070 }
        return 0.095
    }

    public var autoCorrectEnabled: Bool {
        get { defaults.object(forKey: "auto_correct_enabled") as? Bool ?? true }
        set { defaults.set(newValue, forKey: "auto_correct_enabled") }
    }

    public var autoReplaceCapital: Bool {
        get { defaults.object(forKey: "auto_replace_capital") as? Bool ?? true }
        set { defaults.set(newValue, forKey: "auto_replace_capital") }
    }

    public var wordGameAutoInsert: Bool {
        get { defaults.bool(forKey: "word_game_auto_insert") }
        set { defaults.set(newValue, forKey: "word_game_auto_insert") }
    }

    public var unscrambleWordCountFilter: UnscrambleWordCountFilter {
        get { UnscrambleWordCountFilter(rawValue: defaults.string(forKey: "unscramble_filter") ?? "") ?? .any }
        set { defaults.set(newValue.rawValue, forKey: "unscramble_filter") }
    }

    public var numberTransformMode: NumberTransformMode {
        get { NumberTransformMode(rawValue: defaults.string(forKey: "number_transform_mode") ?? "") ?? .none }
        set { defaults.set(newValue.rawValue, forKey: "number_transform_mode") }
    }

    public var keyboardLanguage: String {
        get { defaults.string(forKey: "keyboard_language") ?? "AR" }
        set { defaults.set(newValue, forKey: "keyboard_language") }
    }

    public var voiceLanguage: String {
        get { defaults.string(forKey: "voice_language") ?? "ar-EG" }
        set { defaults.set(newValue, forKey: "voice_language") }
    }

    public var gameSeparator: String {
        get { defaults.string(forKey: "game_separator") ?? " " }
        set { defaults.set(newValue, forKey: "game_separator") }
    }

    public var pendingVoiceText: String? {
        get { defaults.string(forKey: "pending_voice_text") }
        set { defaults.set(newValue, forKey: "pending_voice_text") }
    }

    public func getGameCategoryCount(_ cat: GameCategory) -> Int {
        let key = "game_count_\(cat.rawValue)"
        if defaults.object(forKey: key) == nil { return 1 }
        return min(max(defaults.integer(forKey: key), 0), 2)
    }

    public func setGameCategoryCount(_ cat: GameCategory, count: Int) {
        defaults.set(min(max(count, 0), 2), forKey: "game_count_\(cat.rawValue)")
    }

    public func getGameCategorySplit(_ cat: GameCategory) -> Bool {
        defaults.bool(forKey: "game_split_\(cat.rawValue)")
    }

    public func setGameCategorySplit(_ cat: GameCategory, split: Bool) {
        defaults.set(split, forKey: "game_split_\(cat.rawValue)")
    }

    public func getAllGameCategoryConfigs() -> [GameCategory: GameCategoryConfig] {
        var map: [GameCategory: GameCategoryConfig] = [:]
        for cat in GameCategory.allCases {
            map[cat] = GameCategoryConfig(count: getGameCategoryCount(cat), split: getGameCategorySplit(cat))
        }
        return map
    }

    public func getClipboardHistory() -> [String] {
        (defaults.stringArray(forKey: "clipboard_history") ?? [])
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
    }

    public func addClipboardItem(_ text: String) {
        let clean = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        var list = getClipboardHistory()
        list.removeAll { $0 == clean }
        list.insert(clean, at: 0)
        defaults.set(Array(list.prefix(20)), forKey: "clipboard_history")
    }

    public func removeClipboardItem(at index: Int) {
        var list = getClipboardHistory()
        guard list.indices.contains(index) else { return }
        list.remove(at: index)
        defaults.set(list, forKey: "clipboard_history")
    }

    public func clearClipboardHistory() {
        defaults.removeObject(forKey: "clipboard_history")
    }
}
