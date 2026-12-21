package com.tafkeek.keyboard

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.tafkeek.keyboard.core.CountryEntry
import com.tafkeek.keyboard.core.CountryRepository
import com.tafkeek.keyboard.core.GameCategory
import com.tafkeek.keyboard.core.KeyboardMode
import com.tafkeek.keyboard.core.KeyboardPrefs
import com.tafkeek.keyboard.core.KeyboardSize
import com.tafkeek.keyboard.core.KeyboardTheme
import com.tafkeek.keyboard.core.SplitPatternMode
import com.tafkeek.keyboard.core.TextSplitter
import com.tafkeek.keyboard.core.UnscrambleWordCountFilter
import com.tafkeek.keyboard.core.UnscramblerEngine
import com.tafkeek.keyboard.core.WordGameRepository
import com.tafkeek.keyboard.core.WordSpacingMode
import com.tafkeek.keyboard.ime.TafkeekInputMethodService

class MainActivity : Activity() {

    private lateinit var prefs: KeyboardPrefs
    private lateinit var micStatusBadge: TextView
    private lateinit var enabledStatusBadge: TextView
    private lateinit var selectedStatusBadge: TextView

    private lateinit var converterInput: EditText
    private lateinit var converterOutput: TextView
    private lateinit var gameQueryInput: EditText
    private lateinit var gameQueryOutput: TextView
    private lateinit var unscrambleInput: EditText
    private lateinit var unscrambleOutput: TextView
    private lateinit var countriesListContainer: LinearLayout

    private val modeChips = linkedMapOf<KeyboardMode, TextView>()
    private lateinit var themeGboardChip: TextView
    private lateinit var themeGboardLightChip: TextView
    private lateinit var themeNeonChip: TextView

    private lateinit var spacingSingleChip: TextView
    private lateinit var spacingDoubleChip: TextView
    private val splitPatternChips = linkedMapOf<SplitPatternMode, TextView>()
    private val splitWordCountChips = linkedMapOf<Int, TextView>()
    private lateinit var splitWordCountLabel: TextView
    private lateinit var splitWordCountRow: LinearLayout

    private lateinit var autoCorrectSwitch: Switch
    private lateinit var autoCapitalSwitch: Switch
    private lateinit var vibrationSwitch: Switch
    private lateinit var showNumberRowSwitch: Switch
    private lateinit var popupOnKeypressSwitch: Switch
    private lateinit var showKeyBordersSwitch: Switch
    private lateinit var soundOnKeypressSwitch: Switch
    private lateinit var spacebarCursorSwipeSwitch: Switch
    private val vibrationStrengthChips = linkedMapOf<Int, TextView>()

    private val gameCountChips = linkedMapOf<GameCategory, TextView>()
    private val gameSplitChips = linkedMapOf<GameCategory, TextView>()
    private val sizeChips = linkedMapOf<KeyboardSize, TextView>()
    private val delayChips = linkedMapOf<Int, TextView>()
    private val unscrambleFilterChips = linkedMapOf<UnscrambleWordCountFilter, TextView>()
    private lateinit var fastTouchSwitch: Switch
    private val voiceChipMap = linkedMapOf<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = KeyboardPrefs(this)
        setContentView(buildRootView())

        if (intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true) {
            requestMicPermission()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
        refreshSettingsChips()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC) {
            refreshStatuses()
            val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
            Toast.makeText(
                this,
                if (granted) "تم تفعيل إذن الميكروفون بنجاح" else "لم يتم منح إذن الميكروفون",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VOICE_IN_APP && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotEmpty()) {
                converterInput.setText(spoken)
                converterInput.setSelection(spoken.length)
                updateConverterOutput(spoken)
            }
        }
    }

    private fun buildRootView(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(28))
        }

        // Header
        root.addView(TextView(this).apply {
            text = "⌨️ كيبورد التفكيك والعواصم والأوتوبيس"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "تفكيك الحروف (كتابة وصوت) • عواصم الدول • أوتوبيس كومبليت • حاسبة فورية • تصحيح بالمسطرة • شكلان للكيبورد"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(0, dp(4), 0, dp(16))
        })

        // Card 1: Setup & Permissions
        root.addView(createCard { card ->
            card.addView(sectionTitle("1. تفعيل الكيبورد وإذن الصوت"))

            micStatusBadge = statusRow(card, "إذن الميكروفون (للصوت):")
            enabledStatusBadge = statusRow(card, "تفعيل الكيبورد في النظام:")
            selectedStatusBadge = statusRow(card, "اختيار الكيبورد حالياً:")

            card.addView(actionButton("🎤 منح إذن الميكروفون", "#0F766E") {
                requestMicPermission()
            })
            card.addView(actionButton("⚙️ 1. تفعيل الكيبورد من الإعدادات", "#2563EB") {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            })
            card.addView(actionButton("⌨️ 2. اختيار الكيبورد الافتراضي", "#D97706") {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            })
        })

        // Card 2: Live Keyboard Test & Instant Splitter
        root.addView(createCard { card ->
            card.addView(sectionTitle("2. تجربة الكيبورد والتفكيك السريع"))
            card.addView(TextView(this).apply {
                text = "جرّب الكيبورد هنا مباشرة: اضغط ⚙️ في أعلى الكيبورد لتغيير الشكل والمود والتصحيح التلقائي."
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, 0, 0, dp(8))
            })

            val testEdit = EditText(this).apply {
                hint = "جرّب هنا... (مثلاً في الحاسبة اكتب 25*4 ثم =)"
                setHintTextColor(Color.parseColor("#64748B"))
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                minLines = 2
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#334155")
            }
            card.addView(testEdit, marginParams(bottomDp = 14))

            card.addView(subLabel("محوّل التفكيك السريع (كتابة أو صوت):"))
            converterInput = EditText(this).apply {
                hint = "اكتب جملة مثل: السلام عليكم ورحمه"
                setHintTextColor(Color.parseColor("#64748B"))
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#334155")
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        updateConverterOutput(s?.toString().orEmpty())
                    }
                })
            }
            card.addView(converterInput, marginParams(bottomDp = 8))

            val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val voiceTestBtn = actionButton("🎤 تحدّث", "#DC2626") {
                launchInAppVoice()
            }
            val copyBtn = actionButton("📋 نسخ المفكّك", "#0D9488") {
                val out = converterOutput.text?.toString().orEmpty()
                if (out.isNotEmpty()) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("tafkeek", out))
                    Toast.makeText(this, "تم نسخ النص المفكّك", Toast.LENGTH_SHORT).show()
                }
            }
            btnRow.addView(voiceTestBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, dp(4), 0)
            })
            btnRow.addView(copyBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(4), 0, 0, 0)
            })
            card.addView(btnRow, marginParams(bottomDp = 8))

            converterOutput = TextView(this).apply {
                text = "ا ل س ل ا م ع ل ي ك م و ر ح م ه"
                setTextColor(Color.parseColor("#2DD4BF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#0D9488")
            }
            card.addView(converterOutput)
        })

        // Card 3: Settings (Theme, Modes, Auto-Correct, Spacing, Voice)
        root.addView(createCard { card ->
            card.addView(sectionTitle("3. إعدادات الشكل والمود والتصحيح"))

            card.addView(subLabel("شكل الكيبورد (Gboard):"))
            val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            themeGboardChip = choiceChip("🌑 داكن") {
                prefs.theme = KeyboardTheme.GBOARD_DARK
                refreshSettingsChips()
            }
            themeGboardLightChip = choiceChip("☀️ فاتح") {
                prefs.theme = KeyboardTheme.GBOARD_LIGHT
                refreshSettingsChips()
            }
            themeNeonChip = choiceChip("🩵 نيون") {
                prefs.theme = KeyboardTheme.NEON_CYAN
                refreshSettingsChips()
            }
            themeRow.addView(themeGboardChip, chipParams())
            themeRow.addView(themeGboardLightChip, chipParams())
            themeRow.addView(themeNeonChip, chipParams())
            card.addView(themeRow, marginParams(bottomDp = 12))

            card.addView(subLabel("المود الافتراضي:"))
            val modeRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val mSplit = choiceChip("تفكيك") { prefs.mode = KeyboardMode.SPLIT; refreshSettingsChips() }
            val mCap = choiceChip("عواصم") { prefs.mode = KeyboardMode.CAPITALS; refreshSettingsChips() }
            val mNormal = choiceChip("عادي") { prefs.mode = KeyboardMode.NORMAL; refreshSettingsChips() }
            modeChips[KeyboardMode.SPLIT] = mSplit
            modeChips[KeyboardMode.CAPITALS] = mCap
            modeChips[KeyboardMode.NORMAL] = mNormal
            modeRow1.addView(mSplit, chipParams())
            modeRow1.addView(mCap, chipParams())
            modeRow1.addView(mNormal, chipParams())
            card.addView(modeRow1, marginParams(bottomDp = 6))

            val modeRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val mGame = choiceChip("🎯 أوتوبيس") { prefs.mode = KeyboardMode.WORD_GAME; refreshSettingsChips() }
            val mUnscramble = choiceChip("🧩 مبعثرة") { prefs.mode = KeyboardMode.UNSCRAMBLE; refreshSettingsChips() }
            val mCalc = choiceChip("🧮 حاسبة") { prefs.mode = KeyboardMode.CALCULATOR; refreshSettingsChips() }
            modeChips[KeyboardMode.WORD_GAME] = mGame
            modeChips[KeyboardMode.UNSCRAMBLE] = mUnscramble
            modeChips[KeyboardMode.CALCULATOR] = mCalc
            modeRow2.addView(mGame, chipParams())
            modeRow2.addView(mUnscramble, chipParams())
            modeRow2.addView(mCalc, chipParams())
            card.addView(modeRow2, marginParams(bottomDp = 6))

            val modeRow3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val mEmojis = choiceChip("😀 إيموجي وأعلام") { prefs.mode = KeyboardMode.EMOJIS; refreshSettingsChips() }
            val mQuestions = choiceChip("❓ أسئلة") { prefs.mode = KeyboardMode.QUESTIONS; refreshSettingsChips() }
            modeChips[KeyboardMode.EMOJIS] = mEmojis
            modeChips[KeyboardMode.QUESTIONS] = mQuestions
            modeRow3.addView(mEmojis, chipParams())
            modeRow3.addView(mQuestions, chipParams())
            card.addView(modeRow3, marginParams(bottomDp = 12))

            card.addView(subLabel("نمط المسافات في التفكيك:"))
            val spacingRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            spacingSingleChip = choiceChip("مسافة بين كل حرف") {
                prefs.wordSpacingMode = WordSpacingMode.SINGLE_SPACE
                refreshSettingsChips()
                updateConverterOutput(converterInput.text?.toString().orEmpty())
            }
            spacingDoubleChip = choiceChip("مسافتين بين الكلمات") {
                prefs.wordSpacingMode = WordSpacingMode.DOUBLE_SPACE
                refreshSettingsChips()
                updateConverterOutput(converterInput.text?.toString().orEmpty())
            }
            spacingRow.addView(spacingSingleChip, chipParams())
            spacingRow.addView(spacingDoubleChip, chipParams())
            card.addView(spacingRow, marginParams(bottomDp = 12))

            card.addView(subLabel("نمط تفكيك العبارات:"))
            val patternRows = SplitPatternMode.values().toList().chunked(2)
            patternRows.forEachIndexed { rowIdx, rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (sp in rowItems) {
                    val chip = choiceChip(sp.labelAr) {
                        prefs.splitPatternMode = sp
                        refreshSettingsChips()
                        updateConverterOutput(converterInput.text?.toString().orEmpty())
                    }
                    splitPatternChips[sp] = chip
                    row.addView(chip, chipParams())
                }
                val bottomGap = if (rowIdx == patternRows.lastIndex) 8 else 6
                card.addView(row, marginParams(bottomDp = bottomGap))
            }

            splitWordCountLabel = subLabel("عدد الكلمات الصريحة / المفككة (${prefs.splitWordCount}):")
            card.addView(splitWordCountLabel)
            splitWordCountRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (cnt in listOf(1, 2, 3, 4)) {
                val chip = choiceChip("$cnt") {
                    prefs.splitWordCount = cnt
                    refreshSettingsChips()
                    updateConverterOutput(converterInput.text?.toString().orEmpty())
                }
                splitWordCountChips[cnt] = chip
                splitWordCountRow.addView(chip, chipParams())
            }
            splitWordCountRow.addView(choiceChip("−") {
                if (prefs.splitWordCount > 1) {
                    prefs.splitWordCount -= 1
                    refreshSettingsChips()
                    updateConverterOutput(converterInput.text?.toString().orEmpty())
                }
            }, chipParams())
            splitWordCountRow.addView(choiceChip("+") {
                if (prefs.splitWordCount < 10) {
                    prefs.splitWordCount += 1
                    refreshSettingsChips()
                    updateConverterOutput(converterInput.text?.toString().orEmpty())
                }
            }, chipParams())
            card.addView(splitWordCountRow, marginParams(bottomDp = 12))

            card.addView(subLabel("حجم الكيبورد:"))
            val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (sz in KeyboardSize.values()) {
                val chip = choiceChip(sz.labelAr) {
                    prefs.keyboardSize = sz
                    refreshSettingsChips()
                }
                sizeChips[sz] = chip
                sizeRow.addView(chip, chipParams())
            }
            card.addView(sizeRow, marginParams(bottomDp = 12))

            card.addView(subLabel("مدة الضغط وحساسية اللمس (أسرع لمس = 150ms):"))
            val delayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (ms in listOf(150, 220, 320, 450)) {
                val chip = choiceChip("${ms}ms") {
                    prefs.longPressDelayMs = ms
                    refreshSettingsChips()
                }
                delayChips[ms] = chip
                delayRow.addView(chip, chipParams())
            }
            card.addView(delayRow, marginParams(bottomDp = 8))

            card.addView(switchRow("لمس فوري فور ملامسة المفتاح (أسرع استجابة)", prefs.fastTouchOnDown) { checked ->
                prefs.fastTouchOnDown = checked
            }.also { row ->
                fastTouchSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("صف أرقام دائم أعلى الحروف (مثل Gboard)", prefs.showNumberRow) { checked ->
                prefs.showNumberRow = checked
            }.also { row ->
                showNumberRowSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("معاينة الحرف المنبثقة عند الضغط", prefs.popupOnKeypress) { checked ->
                prefs.popupOnKeypress = checked
            }.also { row ->
                popupOnKeypressSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("إظهار حدود المفاتيح", prefs.showKeyBorders) { checked ->
                prefs.showKeyBorders = checked
            }.also { row ->
                showKeyBordersSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("صوت عند الضغط على المفاتيح", prefs.soundOnKeypress) { checked ->
                prefs.soundOnKeypress = checked
            }.also { row ->
                soundOnKeypressSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("السحب على المسطرة لتحريك المؤشر", prefs.spacebarCursorSwipe) { checked ->
                prefs.spacebarCursorSwipe = checked
            }.also { row ->
                spacebarCursorSwipeSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("التصحيح التلقائي عند الضغط على المسطرة", prefs.autoCorrectEnabled) { checked ->
                prefs.autoCorrectEnabled = checked
            }.also { row ->
                autoCorrectSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("تبديل تلقائي للعاصمة عند كتابة 3 حروف", prefs.autoReplaceCapital) { checked ->
                prefs.autoReplaceCapital = checked
            }.also { row ->
                autoCapitalSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(switchRow("اهتزاز خفيف عند لمس المفاتيح", prefs.vibrationEnabled) { checked ->
                prefs.vibrationEnabled = checked
                refreshSettingsChips()
            }.also { row ->
                vibrationSwitch = (row as ViewGroup).getChildAt(1) as Switch
            })

            card.addView(subLabel("قوة الاهتزاز (ms):"))
            val vibRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val vibOptions = listOf(0 to "إيقاف", 8 to "خفيف", 15 to "متوسط", 25 to "قوي")
            for ((ms, lbl) in vibOptions) {
                val chip = choiceChip(lbl) {
                    prefs.vibrationStrengthMs = ms
                    refreshSettingsChips()
                }
                vibrationStrengthChips[ms] = chip
                vibRow.addView(chip, chipParams())
            }
            card.addView(vibRow, marginParams(bottomDp = 12))

            card.addView(subLabel("لغة الإملاء الصوتي (للعربية):"))
            val voiceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val voiceOptions = listOf(
                "ar-EG" to "مصر",
                "ar-SA" to "السعودية",
                "ar" to "فصحى",
                "en-US" to "EN"
            )
            for ((code, label) in voiceOptions) {
                val chip = choiceChip(label) {
                    prefs.voiceLanguage = code
                    refreshSettingsChips()
                }
                voiceChipMap[code] = chip
                voiceRow.addView(chip, chipParams())
            }
            card.addView(voiceRow)
        })

        // Card 4: Word Game (أوتوبيس كومبليت) Customizer & Instant Tester
        root.addView(createCard { card ->
            card.addView(sectionTitle("4. لعبة الحروف (ولد وبنت وجماد ونبات وبلد وحيوان)"))
            card.addView(TextView(this).apply {
                text = "اختر العدد (0 أو 1 أو 2) وهل الكلمة مفككة أم عادية لكل فئة، أو اكتب طلبك مثل: 2 ولد مفكك وبنت م"
                setTextColor(Color.parseColor("#94A3B8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, 0, 0, dp(8))
            })

            val catPairs = listOf(
                GameCategory.BOY to GameCategory.GIRL,
                GameCategory.ANIMAL to GameCategory.PLANT,
                GameCategory.OBJECT to GameCategory.COUNTRY
            )
            for ((leftCat, rightCat) in catPairs) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (cat in listOf(leftCat, rightCat)) {
                    val countChip = choiceChip("${cat.labelAr}: ${prefs.getGameCategoryCount(cat)}") {
                        val next = (prefs.getGameCategoryCount(cat) + 1) % 3
                        prefs.setGameCategoryCount(cat, next)
                        refreshSettingsChips()
                        updateGameQueryOutput(gameQueryInput.text?.toString().orEmpty())
                    }
                    val splitChip = choiceChip(if (prefs.getGameCategorySplit(cat)) "مفكك" else "عادي") {
                        prefs.setGameCategorySplit(cat, !prefs.getGameCategorySplit(cat))
                        refreshSettingsChips()
                        updateGameQueryOutput(gameQueryInput.text?.toString().orEmpty())
                    }
                    gameCountChips[cat] = countChip
                    gameSplitChips[cat] = splitChip
                    row.addView(countChip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f).apply {
                        setMargins(dp(2), 0, dp(1), 0)
                    })
                    row.addView(splitChip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f).apply {
                        setMargins(dp(1), 0, dp(4), 0)
                    })
                }
                card.addView(row, marginParams(bottomDp = 6))
            }

            card.addView(actionButton("🔄 تصفير كل الاختيارات", "#991B1B") {
                prefs.resetGameCategories()
                refreshSettingsChips()
                updateGameQueryOutput(gameQueryInput.text?.toString().orEmpty())
            })

            gameQueryInput = EditText(this).apply {
                hint = "جرّب: م  أو  2 ولد مفكك وبنت و جماد مفكك م"
                setHintTextColor(Color.parseColor("#64748B"))
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#334155")
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        updateGameQueryOutput(s?.toString().orEmpty())
                    }
                })
            }
            card.addView(gameQueryInput, marginParams(topDp = 4, bottomDp = 8))

            gameQueryOutput = TextView(this).apply {
                setTextColor(Color.parseColor("#DDD6FE"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#7C3AED")
                setOnClickListener {
                    val out = text?.toString().orEmpty()
                    if (out.isNotEmpty()) {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("game", out))
                        Toast.makeText(this@MainActivity, "تم نسخ النتيجة", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            card.addView(gameQueryOutput)
            updateGameQueryOutput("2 ولد مفكك وبنت و جماد مفكك م")
        })

        // Card 5: Scrambled Letters Solver (1-3 words)
        root.addView(createCard { card ->
            card.addView(sectionTitle("5. حل الكلمات المبعثرة (كلمة أو كلمتين أو ثلاث)"))
            card.addView(TextView(this).apply {
                text = "اختر عدد الكلمات المتوقع (كلمة / كلمتين / 3 كلمات) ثم انسخ الحروف أو اكتبها هنا:"
                setTextColor(Color.parseColor("#94A3B8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, 0, 0, dp(8))
            })

            val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (f in UnscrambleWordCountFilter.values()) {
                val chip = choiceChip(f.labelAr) {
                    prefs.unscrambleWordCountFilter = f
                    refreshSettingsChips()
                    updateUnscrambleOutput(unscrambleInput.text?.toString().orEmpty())
                }
                unscrambleFilterChips[f] = chip
                filterRow.addView(chip, chipParams())
            }
            card.addView(filterRow, marginParams(bottomDp = 8))

            unscrambleInput = EditText(this).apply {
                hint = "اكتب الحروف المبعثرة أو الصقها هنا..."
                setHintTextColor(Color.parseColor("#64748B"))
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#334155")
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        updateUnscrambleOutput(s?.toString().orEmpty())
                    }
                })
            }
            card.addView(unscrambleInput, marginParams(bottomDp = 8))

            unscrambleOutput = TextView(this).apply {
                setTextColor(Color.parseColor("#6EE7B7"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#059669")
                setOnClickListener {
                    val out = text?.toString().orEmpty().lines().firstOrNull().orEmpty()
                    if (out.isNotEmpty() && !out.startsWith("لا ") && !out.startsWith("في انتظار")) {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("unscramble", out))
                        Toast.makeText(this@MainActivity, "تم نسخ الحل: $out", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            card.addView(unscrambleOutput)
            updateUnscrambleOutput("")
        })

        // Card 6: All Countries & Capitals Dictionary
        root.addView(createCard { card ->
            card.addView(sectionTitle("6. دليل كل الدول والعواصم (${CountryRepository.allCountries.size} دولة)"))
            card.addView(TextView(this).apply {
                text = "اكتب أول 3 حروف من أي دولة للبحث أو اضغط على أي دولة لنسخ عاصمتها:"
                setTextColor(Color.parseColor("#94A3B8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, 0, 0, dp(8))
            })

            val searchEdit = EditText(this).apply {
                hint = "ابحث مثلاً: فرن / سعو / مصر / egy..."
                setHintTextColor(Color.parseColor("#64748B"))
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#334155")
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        renderCountriesList(s?.toString().orEmpty())
                    }
                })
            }
            card.addView(searchEdit, marginParams(bottomDp = 10))

            countriesListContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            card.addView(countriesListContainer)
            renderCountriesList("")
        })

        scroll.addView(root)
        return scroll
    }

    private fun updateConverterOutput(raw: String) {
        val sample = raw.ifBlank { "السلام عليكم ورحمه الله" }
        converterOutput.text = TextSplitter.splitText(sample, prefs.wordSpacingMode, prefs.splitPatternMode, prefs.splitWordCount)
    }

    private fun updateGameQueryOutput(raw: String) {
        val query = raw.ifBlank { "م" }
        val sol = WordGameRepository.parseAndSolve(
            query,
            prefs.getAllGameCategoryConfigs(),
            prefs.gameSeparator
        )
        gameQueryOutput.text = sol?.formattedText ?: "اكتب حرفاً عربياً أو طلباً مثل: 2 ولد مفكك وبنت م"
    }

    private fun updateUnscrambleOutput(raw: String) {
        val query = raw.trim()
        if (query.isEmpty()) {
            unscrambleOutput.text = "في انتظار الحروف..."
            return
        }
        val solutions = UnscramblerEngine.solve(
            query,
            maxResults = 12,
            wordCountFilter = prefs.unscrambleWordCountFilter
        )
        unscrambleOutput.text = if (solutions.isEmpty()) {
            "لا يوجد تطابق في القاموس لهذه الحروف"
        } else {
            solutions.joinToString("\n") { it.text }
        }
    }

    private fun renderCountriesList(query: String) {
        countriesListContainer.removeAllViews()
        val entries: List<CountryEntry> = if (query.isBlank()) {
            CountryRepository.allCountries.take(30)
        } else {
            CountryRepository.search(query).map { it.country }.take(40)
        }

        if (entries.isEmpty()) {
            countriesListContainer.addView(TextView(this).apply {
                text = "لا توجد دولة مطابقة للبحث"
                setTextColor(Color.parseColor("#FBBF24"))
                setPadding(dp(8), dp(8), dp(8), dp(8))
            })
            return
        }

        for (entry in entries) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = roundedDrawable("#0F172A", cornerDp = 10, strokeHex = "#1E293B")
                setOnClickListener {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("capital", entry.capitalAr))
                    Toast.makeText(
                        this@MainActivity,
                        "تم نسخ العاصمة: ${entry.capitalAr}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val left = TextView(this).apply {
                text = "${entry.flag} ${entry.nameAr} (${entry.nameEn})"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            }
            val right = TextView(this).apply {
                text = "${entry.capitalAr} • ${entry.iso3}"
                setTextColor(Color.parseColor("#FCD34D"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.END
            }
            row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f))
            row.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f))

            countriesListContainer.addView(row, marginParams(bottomDp = 6))
        }

        if (query.isBlank() && CountryRepository.allCountries.size > 30) {
            countriesListContainer.addView(TextView(this).apply {
                text = "اكتب في خانة البحث بالأعلى للوصول الفوري لأي من الـ ${CountryRepository.allCountries.size} دولة..."
                setTextColor(Color.parseColor("#64748B"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(4), dp(6), dp(4), dp(2))
            })
        }
    }

    private fun refreshStatuses() {
        val micGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        setBadge(micStatusBadge, micGranted, "✅ مفعّل", "❌ غير مفعّل")

        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val expectedId = ComponentName(this, TafkeekInputMethodService::class.java).flattenToShortString()
        val isEnabled = imm.enabledInputMethodList.any {
            it.component == ComponentName(this, TafkeekInputMethodService::class.java)
        }
        setBadge(enabledStatusBadge, isEnabled, "✅ مفعّل", "⚠️ اضغط تفعيل")

        val defaultIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val isSelected = defaultIme == expectedId ||
            defaultIme == ComponentName(this, TafkeekInputMethodService::class.java).flattenToString()
        setBadge(selectedStatusBadge, isSelected, "✅ محدد", "⚠️ اختر الكيبورد")
    }

    private fun refreshSettingsChips() {
        styleChoiceChip(themeGboardChip, prefs.theme == KeyboardTheme.GBOARD_DARK, "#334155")
        styleChoiceChip(themeGboardLightChip, prefs.theme == KeyboardTheme.GBOARD_LIGHT, "#1A73E8")
        styleChoiceChip(themeNeonChip, prefs.theme == KeyboardTheme.NEON_CYAN, "#0891B2")

        for ((m, chip) in modeChips) {
            val color = when (m) {
                KeyboardMode.SPLIT -> "#0D9488"
                KeyboardMode.CAPITALS -> "#D97706"
                KeyboardMode.WORD_GAME -> "#7C3AED"
                KeyboardMode.UNSCRAMBLE -> "#059669"
                KeyboardMode.FLAGS,
                KeyboardMode.EMOJIS -> "#BE185D"
                KeyboardMode.QUESTIONS -> "#4F46E5"
                KeyboardMode.CALCULATOR -> "#0284C7"
                KeyboardMode.NORMAL -> "#2563EB"
            }
            styleChoiceChip(chip, prefs.mode == m, color)
        }

        styleChoiceChip(spacingSingleChip, prefs.wordSpacingMode == WordSpacingMode.SINGLE_SPACE, "#0D9488")
        styleChoiceChip(spacingDoubleChip, prefs.wordSpacingMode == WordSpacingMode.DOUBLE_SPACE, "#0D9488")

        for ((cat, chip) in gameCountChips) {
            val count = prefs.getGameCategoryCount(cat)
            chip.text = "${cat.labelAr}: $count"
            styleChoiceChip(chip, count > 0, "#6D28D9")
        }
        for ((cat, chip) in gameSplitChips) {
            val split = prefs.getGameCategorySplit(cat)
            chip.text = if (split) "مفكك" else "عادي"
            styleChoiceChip(chip, split, "#0D9488")
        }

        for ((code, chip) in voiceChipMap) {
            styleChoiceChip(chip, prefs.voiceLanguage == code, "#0F766E")
        }
        for ((sz, chip) in sizeChips) {
            styleChoiceChip(chip, prefs.keyboardSize == sz, "#0F766E")
        }
        for ((ms, chip) in delayChips) {
            styleChoiceChip(chip, prefs.longPressDelayMs == ms, "#0284C7")
        }
        for ((f, chip) in unscrambleFilterChips) {
            styleChoiceChip(chip, prefs.unscrambleWordCountFilter == f, "#059669")
        }
        for ((sp, chip) in splitPatternChips) {
            val active = prefs.splitPatternMode == sp
            chip.text = if (active) sp.displayLabel(prefs.splitWordCount) else sp.labelAr
            styleChoiceChip(chip, active, "#0D9488")
        }
        val showCountRow = prefs.splitPatternMode.usesWordCount
        if (::splitWordCountLabel.isInitialized && ::splitWordCountRow.isInitialized) {
            val vis = if (showCountRow) View.VISIBLE else View.GONE
            splitWordCountLabel.visibility = vis
            splitWordCountRow.visibility = vis
            splitWordCountLabel.text = if (prefs.splitPatternMode == SplitPatternMode.FIRST_SPLIT_REST_SOLID) {
                "عدد الكلمات المفككة (${prefs.splitWordCount}):"
            } else {
                "عدد الكلمات الصريحة (${prefs.splitWordCount}):"
            }
        }
        for ((cnt, chip) in splitWordCountChips) {
            styleChoiceChip(chip, prefs.splitWordCount == cnt, "#0F766E")
        }
        for ((ms, chip) in vibrationStrengthChips) {
            val active = if (ms == 0) {
                !prefs.vibrationEnabled
            } else {
                prefs.vibrationEnabled && prefs.vibrationStrengthMs == ms
            }
            styleChoiceChip(chip, active, if (ms == 0) "#475569" else "#0284C7")
        }

        if (::autoCorrectSwitch.isInitialized) {
            fastTouchSwitch.isChecked = prefs.fastTouchOnDown
            showNumberRowSwitch.isChecked = prefs.showNumberRow
            popupOnKeypressSwitch.isChecked = prefs.popupOnKeypress
            showKeyBordersSwitch.isChecked = prefs.showKeyBorders
            soundOnKeypressSwitch.isChecked = prefs.soundOnKeypress
            spacebarCursorSwipeSwitch.isChecked = prefs.spacebarCursorSwipe
            autoCorrectSwitch.isChecked = prefs.autoCorrectEnabled
            autoCapitalSwitch.isChecked = prefs.autoReplaceCapital
            vibrationSwitch.isChecked = prefs.vibrationEnabled
        }
    }

    private fun requestMicPermission() {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
    }

    private fun launchInAppVoice() {
        val micGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            requestMicPermission()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.voiceLanguage)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "تكلّم بجملة ليتم تفكيك حروفها...")
        }
        runCatching {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_VOICE_IN_APP)
        }.onFailure {
            Toast.makeText(this, "خدمة الصوت غير متوفرة على هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createCard(builder: (LinearLayout) -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedDrawable("#1E293B", cornerDp = 16, strokeHex = "#334155")
            layoutParams = marginParams(bottomDp = 14)
            builder(this)
        }
    }

    private fun sectionTitle(title: String): TextView {
        return TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(10))
        }
    }

    private fun subLabel(title: String): TextView {
        return TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, 0, 0, dp(6))
        }
    }

    private fun statusRow(parent: LinearLayout, label: String): TextView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val labelView = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        val badge = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
        }
        row.addView(labelView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f))
        row.addView(badge, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        parent.addView(row)
        return badge
    }

    private fun setBadge(view: TextView, ok: Boolean, okText: String, failText: String) {
        view.text = if (ok) okText else failText
        view.setTextColor(Color.parseColor(if (ok) "#34D399" else "#FBBF24"))
    }

    private fun actionButton(label: String, bgHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = roundedDrawable(bgHex, cornerDp = 12)
            layoutParams = marginParams(topDp = 8)
            setOnClickListener { onClick() }
        }
    }

    private fun choiceChip(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(9), dp(8), dp(9))
            setOnClickListener { onClick() }
        }
    }

    private fun styleChoiceChip(chip: TextView, selected: Boolean, activeColor: String) {
        chip.background = roundedDrawable(
            bgHex = if (selected) activeColor else "#0F172A",
            cornerDp = 10,
            strokeHex = if (selected) "#FFFFFF" else "#334155"
        )
        chip.setTextColor(if (selected) Color.WHITE else Color.parseColor("#94A3B8"))
    }

    private fun switchRow(label: String, initialValue: Boolean, onChanged: (Boolean) -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(10))
        }
        val tv = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        val sw = Switch(this).apply {
            isChecked = initialValue
            setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
        }
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(sw)
        return row
    }

    private fun chipParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(3), 0, dp(3), 0)
        }
    }

    private fun marginParams(topDp: Int = 0, bottomDp: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, dp(topDp), 0, dp(bottomDp))
        }
    }

    private fun roundedDrawable(bgHex: String, cornerDp: Int = 10, strokeHex: String? = null): RippleDrawable {
        val shape = GradientDrawable().apply {
            cornerRadius = dp(cornerDp).toFloat()
            setColor(Color.parseColor(bgHex))
            if (strokeHex != null) {
                setStroke(dp(1), Color.parseColor(strokeHex))
            }
        }
        return RippleDrawable(ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), shape, null)
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        const val EXTRA_REQUEST_MIC = "extra_request_mic"
        private const val REQ_MIC = 101
        private const val REQ_VOICE_IN_APP = 102
    }
}
