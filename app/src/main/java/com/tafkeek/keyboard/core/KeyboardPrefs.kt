package com.tafkeek.keyboard.core

import android.content.Context
import android.content.SharedPreferences

enum class KeyboardMode {
    SPLIT,      // مود التفكيك
    CAPITALS,   // مود العواصم
    WORD_GAME,  // مود أوتوبيس (ولد/بنت/جماد/نبات/بلد/حيوان)
    UNSCRAMBLE, // مود حل الكلمات المبعثرة (1-3 كلمات)
    FLAGS,      // مود علم مفكك + علم صريح
    EMOJIS,     // مود إيموجي مفكك + إيموجي صريح
    QUESTIONS,  // مود الأسئلة والإجابات الفورية
    CALCULATOR, // مود الآلة الحاسبة السريعة
    NORMAL      // الوضع العادي (مع التصحيح التلقائي)
}

enum class KeyboardTheme {
    GBOARD_DARK,  // الشكل الكلاسيكي الداكن (Gboard Material Dark)
    GBOARD_LIGHT, // الشكل الفاتح (Gboard Material Light)
    NEON_CYAN     // الشكل النيون الأسود السماوي
}

enum class UnscrambleWordCountFilter(val targetWordCount: Int?, val labelAr: String) {
    ANY(null, "الكل"),
    ONE(1, "1 كلمة"),
    TWO(2, "2 كلمتين"),
    THREE(3, "3 كلمات")
}

enum class KeyboardSize(
    val rowHeightDp: Int,
    val numberGridHeightDp: Int,
    val keyTextSp: Float,
    val labelAr: String
) {
    SMALL(45, 140, 18.5f, "صغير"),
    MEDIUM(50, 156, 20f, "عادي"),
    LARGE(58, 178, 22f, "كبير"),
    XLARGE(65, 198, 23.5f, "كبير جداً")
}

class KeyboardPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var mode: KeyboardMode
        get() {
            val raw = runCatching {
                KeyboardMode.valueOf(prefs.getString(KEY_MODE, KeyboardMode.SPLIT.name) ?: KeyboardMode.SPLIT.name)
            }.getOrDefault(KeyboardMode.SPLIT)
            return if (raw == KeyboardMode.FLAGS) KeyboardMode.EMOJIS else raw
        }
        set(value) {
            val normalized = if (value == KeyboardMode.FLAGS) KeyboardMode.EMOJIS else value
            prefs.edit().putString(KEY_MODE, normalized.name).apply()
        }

    var theme: KeyboardTheme
        get() = runCatching {
            KeyboardTheme.valueOf(
                prefs.getString(KEY_THEME, KeyboardTheme.GBOARD_DARK.name)
                    ?: KeyboardTheme.GBOARD_DARK.name
            )
        }.getOrDefault(KeyboardTheme.GBOARD_DARK)
        set(value) {
            prefs.edit().putString(KEY_THEME, value.name).apply()
        }

    var keyboardSize: KeyboardSize
        get() = runCatching {
            KeyboardSize.valueOf(
                prefs.getString(KEY_KEYBOARD_SIZE, KeyboardSize.LARGE.name)
                    ?: KeyboardSize.LARGE.name
            )
        }.getOrDefault(KeyboardSize.LARGE)
        set(value) {
            prefs.edit().putString(KEY_KEYBOARD_SIZE, value.name).apply()
        }

    var fastTouchOnDown: Boolean
        get() = prefs.getBoolean(KEY_FAST_TOUCH_ON_DOWN, true)
        set(value) {
            prefs.edit().putBoolean(KEY_FAST_TOUCH_ON_DOWN, value).apply()
        }

    var showNumberRow: Boolean
        get() = prefs.getBoolean(KEY_SHOW_NUMBER_ROW, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_NUMBER_ROW, value).apply()
        }

    var popupOnKeypress: Boolean
        get() = prefs.getBoolean(KEY_POPUP_ON_KEYPRESS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_POPUP_ON_KEYPRESS, value).apply()
        }

    var soundOnKeypress: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ON_KEYPRESS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SOUND_ON_KEYPRESS, value).apply()
        }

    var showKeyBorders: Boolean
        get() = prefs.getBoolean(KEY_SHOW_KEY_BORDERS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_KEY_BORDERS, value).apply()
        }

    var spacebarCursorSwipe: Boolean
        get() = prefs.getBoolean(KEY_SPACEBAR_CURSOR_SWIPE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SPACEBAR_CURSOR_SWIPE, value).apply()
        }

    var vibrationStrengthMs: Int
        get() = prefs.getInt(KEY_VIBRATION_STRENGTH_MS, 8).coerceIn(0, 40)
        set(value) {
            val clamped = value.coerceIn(0, 40)
            prefs.edit()
                .putInt(KEY_VIBRATION_STRENGTH_MS, clamped)
                .putBoolean(KEY_VIBRATION, clamped > 0)
                .apply()
        }

    var longPressDelayMs: Int
        get() = prefs.getInt(KEY_LONG_PRESS_DELAY_MS, 220).coerceIn(120, 600)
        set(value) {
            prefs.edit().putInt(KEY_LONG_PRESS_DELAY_MS, value.coerceIn(120, 600)).apply()
        }

    val deleteRepeatIntervalMs: Long
        get() = when {
            longPressDelayMs <= 160 -> 35L
            longPressDelayMs <= 240 -> 50L
            longPressDelayMs <= 340 -> 70L
            else -> 95L
        }

    var unscrambleWordCountFilter: UnscrambleWordCountFilter
        get() = runCatching {
            UnscrambleWordCountFilter.valueOf(
                prefs.getString(KEY_UNSCRAMBLE_FILTER, UnscrambleWordCountFilter.ANY.name)
                    ?: UnscrambleWordCountFilter.ANY.name
            )
        }.getOrDefault(UnscrambleWordCountFilter.ANY)
        set(value) {
            prefs.edit().putString(KEY_UNSCRAMBLE_FILTER, value.name).apply()
        }

    var wordSpacingMode: WordSpacingMode
        get() = runCatching {
            WordSpacingMode.valueOf(
                prefs.getString(KEY_WORD_SPACING, WordSpacingMode.SINGLE_SPACE.name)
                    ?: WordSpacingMode.SINGLE_SPACE.name
            )
        }.getOrDefault(WordSpacingMode.SINGLE_SPACE)
        set(value) {
            prefs.edit().putString(KEY_WORD_SPACING, value.name).apply()
        }

    var splitPatternMode: SplitPatternMode
        get() = runCatching {
            SplitPatternMode.valueOf(
                prefs.getString(KEY_SPLIT_PATTERN, SplitPatternMode.ALL_SPLIT.name)
                    ?: SplitPatternMode.ALL_SPLIT.name
            )
        }.getOrDefault(SplitPatternMode.ALL_SPLIT)
        set(value) {
            prefs.edit().putString(KEY_SPLIT_PATTERN, value.name).apply()
        }

    var splitWordCount: Int
        get() = prefs.getInt(KEY_SPLIT_WORD_COUNT, 1).coerceIn(1, 10)
        set(value) {
            prefs.edit().putInt(KEY_SPLIT_WORD_COUNT, value.coerceIn(1, 10)).apply()
        }

    var autoReplaceCapital: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REPLACE_CAPITAL, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_REPLACE_CAPITAL, value).apply()
        }

    var autoCorrectEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CORRECT, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_CORRECT, value).apply()
        }

    var numberTransformMode: NumberTransformMode
        get() = runCatching {
            NumberTransformMode.valueOf(
                prefs.getString(KEY_NUMBER_TRANSFORM_MODE, NumberTransformMode.NONE.name)
                    ?: NumberTransformMode.NONE.name
            )
        }.getOrDefault(NumberTransformMode.NONE)
        set(value) {
            prefs.edit().putString(KEY_NUMBER_TRANSFORM_MODE, value.name).apply()
        }

    var numberRepeatCount: Int
        get() = prefs.getInt(KEY_NUMBER_REPEAT_COUNT, 5).coerceIn(2, 20)
        set(value) {
            prefs.edit().putInt(KEY_NUMBER_REPEAT_COUNT, value.coerceIn(2, 20)).apply()
        }

    var wordGameAutoInsert: Boolean
        get() = prefs.getBoolean(KEY_WORD_GAME_AUTO_INSERT, false)
        set(value) {
            prefs.edit().putBoolean(KEY_WORD_GAME_AUTO_INSERT, value).apply()
        }

    var questionAnswerSplit: Boolean
        get() = prefs.getBoolean(KEY_QUESTION_ANSWER_SPLIT, false)
        set(value) {
            prefs.edit().putBoolean(KEY_QUESTION_ANSWER_SPLIT, value).apply()
        }

    fun getGameCategoryCount(category: GameCategory): Int {
        return prefs.getInt(KEY_GAME_COUNT_PREFIX + category.name, 1).coerceIn(0, 2)
    }

    fun setGameCategoryCount(category: GameCategory, count: Int) {
        prefs.edit().putInt(KEY_GAME_COUNT_PREFIX + category.name, count.coerceIn(0, 2)).apply()
    }

    fun getGameCategorySplit(category: GameCategory): Boolean {
        return prefs.getBoolean(KEY_GAME_SPLIT_PREFIX + category.name, false)
    }

    fun setGameCategorySplit(category: GameCategory, split: Boolean) {
        prefs.edit().putBoolean(KEY_GAME_SPLIT_PREFIX + category.name, split).apply()
    }

    fun resetGameCategories() {
        val editor = prefs.edit()
        for (cat in GameCategory.values()) {
            editor.putInt(KEY_GAME_COUNT_PREFIX + cat.name, 0)
            editor.putBoolean(KEY_GAME_SPLIT_PREFIX + cat.name, false)
        }
        editor.apply()
    }

    fun getAllGameCategoryConfigs(): Map<GameCategory, GameCategoryConfig> {
        return GameCategory.values().associateWith { cat ->
            GameCategoryConfig(
                count = getGameCategoryCount(cat),
                split = getGameCategorySplit(cat)
            )
        }
    }

    var emojiFormatMode: EmojiFormatMode
        get() = runCatching {
            EmojiFormatMode.valueOf(
                prefs.getString(KEY_EMOJI_FORMAT_MODE, EmojiFormatMode.SPLIT_AND_SOLID.name)
                    ?: EmojiFormatMode.SPLIT_AND_SOLID.name
            )
        }.getOrDefault(EmojiFormatMode.SPLIT_AND_SOLID)
        set(value) {
            prefs.edit().putString(KEY_EMOJI_FORMAT_MODE, value.name).apply()
        }

    var normalWordRepeatCount: Int
        get() = prefs.getInt(KEY_NORMAL_WORD_REPEAT_COUNT, 1).coerceIn(1, 10)
        set(value) {
            prefs.edit().putInt(KEY_NORMAL_WORD_REPEAT_COUNT, value.coerceIn(1, 10)).apply()
        }

    var gameSeparator: String
        get() = prefs.getString(KEY_GAME_SEPARATOR, " ") ?: " "
        set(value) {
            prefs.edit().putString(KEY_GAME_SEPARATOR, value).apply()
        }

    var voiceLanguage: String
        get() = prefs.getString(KEY_VOICE_LANG, "ar-EG") ?: "ar-EG"
        set(value) {
            prefs.edit().putString(KEY_VOICE_LANG, value).apply()
        }

    var vibrationEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION, true) && vibrationStrengthMs > 0
        set(value) {
            val editor = prefs.edit().putBoolean(KEY_VIBRATION, value)
            if (value && prefs.getInt(KEY_VIBRATION_STRENGTH_MS, 8) == 0) {
                editor.putInt(KEY_VIBRATION_STRENGTH_MS, 8)
            } else if (!value) {
                editor.putInt(KEY_VIBRATION_STRENGTH_MS, 0)
            }
            editor.apply()
        }

    var keyboardLanguage: String
        get() = prefs.getString(KEY_KEYBOARD_LANG, "AR") ?: "AR"
        set(value) {
            prefs.edit().putString(KEY_KEYBOARD_LANG, value).apply()
        }

    fun getClipboardHistory(): List<String> {
        val raw = prefs.getString(KEY_CLIPBOARD_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addClipboardItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val list = getClipboardHistory().toMutableList()
        list.remove(clean)
        list.add(0, clean)
        saveClipboardHistory(list.take(MAX_CLIPBOARD_ITEMS))
    }

    fun removeClipboardItem(index: Int) {
        val list = getClipboardHistory().toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            saveClipboardHistory(list)
        }
    }

    fun clearClipboardHistory() {
        prefs.edit().remove(KEY_CLIPBOARD_HISTORY).apply()
    }

    private fun saveClipboardHistory(items: List<String>) {
        val arr = org.json.JSONArray()
        items.forEach { arr.put(it) }
        prefs.edit().putString(KEY_CLIPBOARD_HISTORY, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "tafkeek_keyboard_prefs"
        private const val MAX_CLIPBOARD_ITEMS = 20
        private const val KEY_MODE = "keyboard_mode"
        private const val KEY_THEME = "keyboard_theme"
        private const val KEY_KEYBOARD_SIZE = "keyboard_size"
        private const val KEY_FAST_TOUCH_ON_DOWN = "fast_touch_on_down"
        private const val KEY_SHOW_NUMBER_ROW = "show_number_row"
        private const val KEY_POPUP_ON_KEYPRESS = "popup_on_keypress"
        private const val KEY_SOUND_ON_KEYPRESS = "sound_on_keypress"
        private const val KEY_SHOW_KEY_BORDERS = "show_key_borders"
        private const val KEY_SPACEBAR_CURSOR_SWIPE = "spacebar_cursor_swipe"
        private const val KEY_VIBRATION_STRENGTH_MS = "vibration_strength_ms"
        private const val KEY_LONG_PRESS_DELAY_MS = "long_press_delay_ms"
        private const val KEY_UNSCRAMBLE_FILTER = "unscramble_word_count_filter"
        private const val KEY_WORD_SPACING = "word_spacing_mode"
        private const val KEY_SPLIT_PATTERN = "split_pattern_mode"
        private const val KEY_SPLIT_WORD_COUNT = "split_word_count"
        private const val KEY_AUTO_REPLACE_CAPITAL = "auto_replace_capital"
        private const val KEY_AUTO_CORRECT = "auto_correct_enabled"
        private const val KEY_NUMBER_TRANSFORM_MODE = "number_transform_mode"
        private const val KEY_NUMBER_REPEAT_COUNT = "number_repeat_count"
        private const val KEY_WORD_GAME_AUTO_INSERT = "word_game_auto_insert"
        private const val KEY_EMOJI_FORMAT_MODE = "emoji_format_mode"
        private const val KEY_NORMAL_WORD_REPEAT_COUNT = "normal_word_repeat_count"
        private const val KEY_QUESTION_ANSWER_SPLIT = "question_answer_split"
        private const val KEY_GAME_COUNT_PREFIX = "game_count_"
        private const val KEY_GAME_SPLIT_PREFIX = "game_split_"
        private const val KEY_GAME_SEPARATOR = "game_separator"
        private const val KEY_VOICE_LANG = "voice_language"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_KEYBOARD_LANG = "keyboard_language"
        private const val KEY_CLIPBOARD_HISTORY = "clipboard_history_json"
    }
}
