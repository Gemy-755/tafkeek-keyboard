package com.tafkeek.keyboard.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import com.tafkeek.keyboard.MainActivity
import com.tafkeek.keyboard.core.AutoCorrector
import com.tafkeek.keyboard.core.CountryEntry
import com.tafkeek.keyboard.core.CountryMatch
import com.tafkeek.keyboard.core.CountryRepository
import com.tafkeek.keyboard.core.EmojiCategory
import com.tafkeek.keyboard.core.EmojiEntry
import com.tafkeek.keyboard.core.EmojiFormatResult
import com.tafkeek.keyboard.core.EmojiRepository
import com.tafkeek.keyboard.core.FlagFormatResult
import com.tafkeek.keyboard.core.GameCategory
import com.tafkeek.keyboard.core.KeyboardMode
import com.tafkeek.keyboard.core.KeyboardPrefs
import com.tafkeek.keyboard.core.KeyboardSize
import com.tafkeek.keyboard.core.KeyboardTheme
import com.tafkeek.keyboard.core.MathEvalResult
import com.tafkeek.keyboard.core.MathEvaluator
import com.tafkeek.keyboard.core.NumberTransformMode
import com.tafkeek.keyboard.core.NumberTransformer
import com.tafkeek.keyboard.core.OnlineQuestionSearch
import com.tafkeek.keyboard.core.QuestionEntry
import com.tafkeek.keyboard.core.QuestionMatch
import com.tafkeek.keyboard.core.QuestionRepository
import com.tafkeek.keyboard.core.SplitPatternMode
import java.util.concurrent.Executors
import com.tafkeek.keyboard.core.TextSplitter
import com.tafkeek.keyboard.core.UnscrambleSolution
import com.tafkeek.keyboard.core.UnscrambleWordCountFilter
import com.tafkeek.keyboard.core.UnscramblerEngine
import com.tafkeek.keyboard.core.WordGameRepository
import com.tafkeek.keyboard.core.WordSpacingMode

class TafkeekInputMethodService : InputMethodService() {

    private lateinit var prefs: KeyboardPrefs
    private lateinit var voiceController: VoiceInputController
    private val mainHandler = Handler(Looper.getMainLooper())

    private enum class LayoutPage { ARABIC, ENGLISH, NUMBERS, SYMBOLS }

    private data class ThemePalette(
        val rootBg: String,
        val topStripBg: String,
        val keyBg: String,
        val keyPressedBg: String,
        val keyShadowColor: String,
        val keyStroke: String?,
        val fnKeyBg: String,
        val fnTextColor: String,
        val keyTextColor: String,
        val hintColor: String,
        val enterBg: String,
        val enterText: String,
        val enterStroke: String?,
        val dividerColor: String,
        val suggestionTextColor: String,
        val suggestionStrongColor: String,
        val popupBg: String,
        val popupTextColor: String,
        val keyCornerDp: Int,
        val pillCornerDp: Int
    )

    private var currentPage: LayoutPage = LayoutPage.ARABIC
    private var isShiftOn: Boolean = false
    private var isSettingsPanelOpen: Boolean = false
    private var isClipboardPanelOpen: Boolean = false
    private var clipboardPasteAsSplit: Boolean = false
    private var isSentenceBufferOpen: Boolean = false
    private var isGameCommandOpen: Boolean = false
    private var isFlagsTextSearchOpen: Boolean = false
    private var isEmojisTextSearchOpen: Boolean = false
    private var isInternalEdit: Boolean = false

    private val sentenceBuffer = StringBuilder()
    private val gameCommandBuffer = StringBuilder()
    private val capitalComposingBuffer = StringBuilder()
    private val normalComposingBuffer = StringBuilder()
    private val gameLetterBuffer = StringBuilder()
    private val unscrambleBuffer = StringBuilder()
    private val flagSearchBuffer = StringBuilder()
    private val flagSelectedCountries = mutableListOf<CountryEntry>()
    private val emojiSearchBuffer = StringBuilder()
    private val emojiSelectedEntries = mutableListOf<EmojiEntry>()
    private var currentEmojiCategory: EmojiCategory = EmojiCategory.ALL
    private val questionBuffer = StringBuilder()
    private val numberRawBuffer = StringBuilder()
    private var lastFormattedNumber: String = ""
    private var lastNumberUndo: Pair<String, String>? = null
    private var splitPhraseBaseline: String = ""
    private var splitSolidAnchor: String? = null
    private var splitCompletedWordCount: Int = 0
    private val splitMirrorRawBuffer = StringBuilder()
    private var lastSplitMirrorFormatted: String = ""
    private var clipboardAutoSolutions: List<UnscrambleSolution> = emptyList()
    private var lastAutoSolvedClipboardText: String? = null
    private var clipboardFlagsSolution: FlagFormatResult? = null
    private var lastFlagsUndo: String? = null
    private var clipboardEmojisSolution: EmojiFormatResult? = null
    private var lastEmojisUndo: String? = null
    private var clipboardQuestionMatches: List<QuestionMatch> = emptyList()
    private var lastCopiedQuestionClip: String? = null
    private var dismissedQuestionClip: String? = null
    private var lastQuestionUndo: Pair<String, String>? = null
    private var onlineQuestionResults: List<QuestionMatch> = emptyList()
    private var lastOnlineQuery: String = ""
    private var preferOnlineForQuery: String = ""
    private var isOnlineQuestionSearching: Boolean = false
    private var onlineSearchSeq: Int = 0
    private var onlineSearchRunnable: Runnable? = null
    private val searchExecutor = Executors.newSingleThreadExecutor()
    private var clipboardManager: ClipboardManager? = null
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncSystemClipboardToHistory()
        if (isClipboardPanelOpen && ::clipboardPanelContainer.isInitialized) {
            rebuildClipboardPanel()
        }
        if (prefs.mode == KeyboardMode.UNSCRAMBLE) {
            refreshUnscrambleFromClipboard(force = true)
        }
        if (prefs.mode == KeyboardMode.FLAGS) {
            refreshFlagsFromClipboard()
        }
        if (prefs.mode == KeyboardMode.EMOJIS) {
            refreshEmojisFromClipboard()
        }
        refreshQuestionFromClipboard(force = true)
    }

    private var lastCapitalUndo: Pair<String, String>? = null
    private var lastAutoCorrectUndo: Pair<String, String>? = null
    private var lastCalcUndo: Pair<String, String>? = null
    private var statusMessage: String = ""

    private lateinit var rootContainer: LinearLayout
    private lateinit var settingsToggleBtn: TextView
    private lateinit var quickLangTopBtn: TextView
    private lateinit var clipboardTopBtn: TextView
    private lateinit var voiceBtn: TextView
    private lateinit var contextScrollView: HorizontalScrollView
    private lateinit var contextBarContent: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var settingsPanelContainer: LinearLayout
    private lateinit var clipboardScrollContainer: ScrollView
    private lateinit var clipboardPanelContainer: LinearLayout

    private var deleteRepeatRunnable: Runnable? = null
    private var pendingTopBarRunnable: Runnable? = null
    private var lastTopChromeSignature: String = ""
    private var cachedDensity: Float = 1f
    private var cachedVibrator: Vibrator? = null
    private var cachedAudioManager: AudioManager? = null
    private var cachedClipboardText: String = ""
    private var keyPreviewPopup: PopupWindow? = null
    private var keyPreviewLabel: TextView? = null

    private fun palette(): ThemePalette {
        val borderColorDark = if (prefs.showKeyBorders) "#3C3F45" else null
        val borderColorLight = if (prefs.showKeyBorders) "#D0D7E2" else null
        return when (prefs.theme) {
            KeyboardTheme.NEON_CYAN -> ThemePalette(
                rootBg = "#050608",
                topStripBg = "#0D1014",
                keyBg = "#16181C",
                keyPressedBg = "#23303C",
                keyShadowColor = "#020304",
                keyStroke = "#2C3038",
                fnKeyBg = "#121418",
                fnTextColor = "#22D3EE",
                keyTextColor = "#FFFFFF",
                hintColor = "#22D3EE",
                enterBg = "#16181C",
                enterText = "#22D3EE",
                enterStroke = "#2C3038",
                dividerColor = "#2C3038",
                suggestionTextColor = "#CBD5E1",
                suggestionStrongColor = "#22D3EE",
                popupBg = "#1E293B",
                popupTextColor = "#22D3EE",
                keyCornerDp = 5,
                pillCornerDp = 24
            )
            KeyboardTheme.GBOARD_LIGHT -> ThemePalette(
                rootBg = "#ECEFF4",
                topStripBg = "#E2E6EE",
                keyBg = "#FFFFFF",
                keyPressedBg = "#DCE3EE",
                keyShadowColor = "#C5CCD8",
                keyStroke = borderColorLight,
                fnKeyBg = "#D5DCE8",
                fnTextColor = "#1F1F1F",
                keyTextColor = "#1F1F1F",
                hintColor = "#5F6368",
                enterBg = "#1A73E8",
                enterText = "#FFFFFF",
                enterStroke = null,
                dividerColor = "#C4CBD6",
                suggestionTextColor = "#444746",
                suggestionStrongColor = "#1F1F1F",
                popupBg = "#FFFFFF",
                popupTextColor = "#1F1F1F",
                keyCornerDp = 7,
                pillCornerDp = 24
            )
            KeyboardTheme.GBOARD_DARK -> ThemePalette(
                rootBg = "#1B1C1E",
                topStripBg = "#242629",
                keyBg = "#303236",
                keyPressedBg = "#45484F",
                keyShadowColor = "#121315",
                keyStroke = borderColorDark,
                fnKeyBg = "#25272B",
                fnTextColor = "#E8EAED",
                keyTextColor = "#E8EAED",
                hintColor = "#9AA0A6",
                enterBg = "#A8C7FA",
                enterText = "#062E6F",
                enterStroke = null,
                dividerColor = "#3F4247",
                suggestionTextColor = "#C4C7C5",
                suggestionStrongColor = "#FFFFFF",
                popupBg = "#45484F",
                popupTextColor = "#FFFFFF",
                keyCornerDp = 7,
                pillCornerDp = 24
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = KeyboardPrefs(this)
        cachedDensity = resources.displayMetrics.density
        cachedVibrator = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
        cachedAudioManager = runCatching {
            getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()
        currentPage = if (prefs.keyboardLanguage == "EN") LayoutPage.ENGLISH else LayoutPage.ARABIC
        clipboardManager = (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.also {
            it.addPrimaryClipChangedListener(clipboardListener)
        }
        Thread {
            UnscramblerEngine.warmUp()
            AutoCorrector.warmUp()
        }.start()
        voiceController = VoiceInputController(
            context = this,
            onStateChanged = { _, status ->
                statusMessage = status
                updateTopBarAndSuggestions()
            },
            onPartialResult = { partial ->
                statusMessage = "🎙️ $partial"
                updateTopBarAndSuggestions()
            },
            onFinalResult = { spoken ->
                handleVoiceFinalResult(spoken)
            },
            onError = { err ->
                statusMessage = err
                updateTopBarAndSuggestions()
            },
            onPermissionMissing = {
                statusMessage = "اضغط هنا لتفعيل إذن الميكروفون"
                updateTopBarAndSuggestions()
                openAppForMicPermission()
            }
        )
    }

    override fun onCreateInputView(): View {
        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            isMotionEventSplittingEnabled = true
            setPadding(dp(4), dp(6), dp(4), dp(8))
        }

        // Top Bar: [⚙️ المود] [En/ع] [Scrollable suggestions / calculator / game] [🎤]
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(6))
        }

        settingsToggleBtn = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(9), dp(6), dp(9), dp(6))
            setOnClickListener {
                vibrateKey()
                isSettingsPanelOpen = !isSettingsPanelOpen
                if (isSettingsPanelOpen) {
                    isClipboardPanelOpen = false
                }
                renderBodyVisibility()
                updateTopBarAndSuggestions()
            }
        }

        quickLangTopBtn = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener {
                vibrateKey()
                toggleKeyboardLanguage()
            }
        }

        clipboardTopBtn = TextView(this).apply {
            text = "📋"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setPadding(dp(7), dp(5), dp(7), dp(5))
            setOnClickListener {
                vibrateKey()
                isClipboardPanelOpen = !isClipboardPanelOpen
                if (isClipboardPanelOpen) {
                    isSettingsPanelOpen = false
                    clipboardPasteAsSplit = (prefs.mode == KeyboardMode.SPLIT)
                    syncSystemClipboardToHistory()
                }
                renderBodyVisibility()
                updateTopBarAndSuggestions()
            }
        }

        contextScrollView = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
            setPadding(dp(8), dp(2), dp(8), dp(2))
        }
        contextBarContent = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        contextScrollView.addView(
            contextBarContent,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
        )

        voiceBtn = TextView(this).apply {
            text = "🎤"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setOnClickListener {
                vibrateKey()
                val lang = if (currentPage == LayoutPage.ENGLISH) "en-US" else prefs.voiceLanguage
                voiceController.toggleListening(lang)
            }
        }

        topBar.addView(
            settingsToggleBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                setMargins(dp(2), 0, dp(3), 0)
            }
        )
        topBar.addView(
            quickLangTopBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                setMargins(0, 0, dp(3), 0)
            }
        )
        topBar.addView(
            clipboardTopBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                setMargins(0, 0, dp(4), 0)
            }
        )
        topBar.addView(
            contextScrollView,
            LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                setMargins(0, 0, dp(4), 0)
            }
        )
        topBar.addView(
            voiceBtn,
            LinearLayout.LayoutParams(dp(40), dp(38)).apply {
                setMargins(0, 0, dp(2), 0)
            }
        )

        keysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isMotionEventSplittingEnabled = true
        }

        settingsPanelContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            visibility = View.GONE
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }

        clipboardPanelContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        clipboardScrollContainer = ScrollView(this).apply {
            visibility = View.GONE
            addView(
                clipboardPanelContainer,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }

        rootContainer.addView(
            topBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        rootContainer.addView(
            keysContainer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        rootContainer.addView(
            settingsPanelContainer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        rootContainer.addView(
            clipboardScrollContainer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp((prefs.keyboardSize.rowHeightDp * 4) + 18))
        )

        applyThemeChrome()
        rebuildKeys()
        rebuildSettingsPanel()
        renderBodyVisibility()
        updateTopBarAndSuggestions()
        return rootContainer
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        capitalComposingBuffer.clear()
        normalComposingBuffer.clear()
        gameLetterBuffer.clear()
        unscrambleBuffer.clear()
        flagSearchBuffer.clear()
        flagSelectedCountries.clear()
        emojiSearchBuffer.clear()
        emojiSelectedEntries.clear()
        questionBuffer.clear()
        numberRawBuffer.clear()
        lastFormattedNumber = ""
        lastNumberUndo = null
        splitPhraseBaseline = ""
        splitSolidAnchor = null
        splitCompletedWordCount = 0
        splitMirrorRawBuffer.clear()
        lastSplitMirrorFormatted = ""
        lastCapitalUndo = null
        lastAutoCorrectUndo = null
        lastCalcUndo = null
        lastFlagsUndo = null
        lastEmojisUndo = null
        lastQuestionUndo = null
        statusMessage = ""
        isSettingsPanelOpen = false
        isClipboardPanelOpen = false
        isFlagsTextSearchOpen = false
        isEmojisTextSearchOpen = false
        currentPage = if (prefs.keyboardLanguage == "EN") LayoutPage.ENGLISH else LayoutPage.ARABIC
        syncSystemClipboardToHistory()
        if (prefs.mode == KeyboardMode.UNSCRAMBLE) {
            refreshUnscrambleFromClipboard(force = false)
        } else if (prefs.mode == KeyboardMode.FLAGS) {
            refreshFlagsFromClipboard()
        } else if (prefs.mode == KeyboardMode.EMOJIS) {
            refreshEmojisFromClipboard()
        }
        refreshQuestionFromClipboard(force = false)
        mainHandler.postDelayed({
            if (::keysContainer.isInitialized) {
                syncSystemClipboardToHistory()
                if (prefs.mode == KeyboardMode.FLAGS) refreshFlagsFromClipboard()
                if (prefs.mode == KeyboardMode.EMOJIS) refreshEmojisFromClipboard()
                refreshQuestionFromClipboard(force = false)
            }
        }, 150L)
        if (::keysContainer.isInitialized) {
            applyThemeChrome()
            rebuildKeys()
            rebuildSettingsPanel()
            renderBodyVisibility()
            updateTopBarAndSuggestions()
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        syncSystemClipboardToHistory()
        if (isClipboardPanelOpen && ::clipboardPanelContainer.isInitialized) {
            rebuildClipboardPanel()
        }
        if (prefs.mode == KeyboardMode.UNSCRAMBLE) {
            refreshUnscrambleFromClipboard(force = false)
        } else if (prefs.mode == KeyboardMode.FLAGS) {
            refreshFlagsFromClipboard()
        } else if (prefs.mode == KeyboardMode.EMOJIS) {
            refreshEmojisFromClipboard()
        }
        refreshQuestionFromClipboard(force = false)
        mainHandler.postDelayed({
            if (::contextBarContent.isInitialized) {
                syncSystemClipboardToHistory()
                refreshQuestionFromClipboard(force = false)
            }
        }, 150L)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (isInternalEdit) return
        val ic = currentInputConnection
        if (numberRawBuffer.isNotEmpty() || lastFormattedNumber.isNotEmpty()) {
            if (ic != null) {
                verifyNumberBufferAtCursor(ic)
            } else {
                numberRawBuffer.clear()
                lastFormattedNumber = ""
            }
        }
        val hasActiveBuffer = capitalComposingBuffer.isNotEmpty() ||
            normalComposingBuffer.isNotEmpty() ||
            gameLetterBuffer.isNotEmpty() ||
            unscrambleBuffer.isNotEmpty() ||
            flagSearchBuffer.isNotEmpty() ||
            emojiSearchBuffer.isNotEmpty() ||
            questionBuffer.isNotEmpty()
        if (hasActiveBuffer) {
            val atComposingEnd = candidatesStart >= 0 &&
                newSelStart == candidatesEnd &&
                newSelEnd == candidatesEnd
            if (!atComposingEnd) {
                detachComposingBuffersAtCursor()
            }
        }
        if (::contextBarContent.isInitialized) {
            scheduleTopBarUpdate(25L)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceController.cancel()
        stopDeleteRepeat()
        pendingTopBarRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingTopBarRunnable = null
        hideKeyPreview()
        commitPendingBuffersRaw()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
        onlineSearchRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingTopBarRunnable?.let { mainHandler.removeCallbacks(it) }
        hideKeyPreview()
        runCatching { searchExecutor.shutdownNow() }
        stopDeleteRepeat()
        voiceController.destroy()
    }

    private fun applyThemeChrome() {
        val p = palette()
        lastTopChromeSignature = ""
        rootContainer.setBackgroundColor(Color.parseColor(p.rootBg))
        contextScrollView.background = keyDrawable(p.topStripBg, cornerDp = 18, strokeHex = p.keyStroke)
    }

    private fun toggleKeyboardLanguage() {
        commitPendingBuffersRaw()
        if (currentPage == LayoutPage.ENGLISH) {
            prefs.keyboardLanguage = "AR"
            currentPage = LayoutPage.ARABIC
        } else {
            prefs.keyboardLanguage = "EN"
            currentPage = LayoutPage.ENGLISH
        }
        rebuildKeys()
        updateTopBarAndSuggestions()
    }

    private fun renderBodyVisibility() {
        if (::clipboardScrollContainer.isInitialized) {
            val targetH = dp((prefs.keyboardSize.rowHeightDp * 4) + 18)
            if (clipboardScrollContainer.layoutParams?.height != targetH) {
                clipboardScrollContainer.layoutParams?.height = targetH
                clipboardScrollContainer.requestLayout()
            }
        }
        when {
            isSettingsPanelOpen -> {
                rebuildSettingsPanel()
                keysContainer.visibility = View.GONE
                clipboardScrollContainer.visibility = View.GONE
                settingsPanelContainer.visibility = View.VISIBLE
            }
            isClipboardPanelOpen -> {
                rebuildClipboardPanel()
                keysContainer.visibility = View.GONE
                settingsPanelContainer.visibility = View.GONE
                clipboardScrollContainer.visibility = View.VISIBLE
            }
            else -> {
                settingsPanelContainer.visibility = View.GONE
                clipboardScrollContainer.visibility = View.GONE
                keysContainer.visibility = View.VISIBLE
            }
        }
    }

    private fun syncSystemClipboardToHistory() {
        val cm = clipboardManager ?: (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (clipText.isNotEmpty()) {
            cachedClipboardText = clipText
            prefs.addClipboardItem(clipText)
        } else if (cachedClipboardText.isEmpty()) {
            cachedClipboardText = prefs.getClipboardHistory().firstOrNull().orEmpty()
        }
    }

    private fun rebuildClipboardPanel() {
        clipboardPanelContainer.removeAllViews()
        syncSystemClipboardToHistory()
        val items = prefs.getClipboardHistory()
        val p = palette()

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(
            TextView(this).apply {
                text = "📋 الحافظة (${items.size})"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        headerRow.addView(
            panelChoiceButton(
                if (clipboardPasteAsSplit) "✂ لصق مفكك" else "📄 لصق عادي",
                clipboardPasteAsSplit,
                "#0F766E"
            ) {
                vibrateKey()
                clipboardPasteAsSplit = !clipboardPasteAsSplit
                rebuildClipboardPanel()
            }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }
        )
        if (items.isNotEmpty()) {
            headerRow.addView(
                panelChoiceButton("🗑 مسح", false, "#991B1B") {
                    vibrateKey()
                    prefs.clearClipboardHistory()
                    rebuildClipboardPanel()
                }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, dp(4), 0)
                }
            )
        }
        headerRow.addView(
            panelChoiceButton("✓ رجوع", true, "#2563EB") {
                vibrateKey()
                isClipboardPanelOpen = false
                renderBodyVisibility()
                updateTopBarAndSuggestions()
            }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        clipboardPanelContainer.addView(headerRow, panelRowParams())

        if (items.isEmpty()) {
            clipboardPanelContainer.addView(
                TextView(this).apply {
                    text = "الحافظة فارغة — انسخ أي نص من أي تطبيق وسيظهر هنا فوراً"
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#9AA0A6"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setPadding(dp(12), dp(28), dp(12), dp(28))
                },
                panelRowParams()
            )
            return
        }

        items.forEachIndexed { idx, clipItem ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = keyDrawable(p.keyBg, cornerDp = 10, strokeHex = p.keyStroke ?: "#383A3E")
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }

            val previewView = TextView(this).apply {
                text = clipItem
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener {
                    vibrateKey()
                    val ic = currentInputConnection
                    if (ic != null) {
                        detachComposingBuffersAtCursor()
                        val toInsert = if (clipboardPasteAsSplit) {
                            val processed = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectSentence(clipItem) else clipItem
                            TextSplitter.splitText(processed, prefs.wordSpacingMode, prefs.splitPatternMode, prefs.splitWordCount)
                        } else {
                            clipItem
                        }
                        withInternalEdit { ic.commitText(toInsert, 1) }
                        statusMessage = if (clipboardPasteAsSplit) "✅ تم لصق وتفكيك النص" else "✅ تم اللصق من الحافظة"
                    }
                    isClipboardPanelOpen = false
                    renderBodyVisibility()
                    updateTopBarAndSuggestions()
                }
            }
            row.addView(previewView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            if (prefs.mode == KeyboardMode.UNSCRAMBLE) {
                row.addView(
                    panelChoiceButton("🧩", true, "#059669") {
                        vibrateKey()
                        val sols = UnscramblerEngine.solve(
                            clipItem,
                            maxResults = 12,
                            wordCountFilter = prefs.unscrambleWordCountFilter
                        )
                        lastAutoSolvedClipboardText = clipItem
                        clipboardAutoSolutions = sols
                        isClipboardPanelOpen = false
                        renderBodyVisibility()
                        if (sols.isNotEmpty()) {
                            statusMessage = "🧩 اختر الحل من الشريط"
                        } else {
                            unscrambleBuffer.clear()
                            unscrambleBuffer.append(clipItem)
                            withInternalEdit { currentInputConnection?.setComposingText(clipItem, 1) }
                            statusMessage = "لم أجد حلاً لـ: $clipItem"
                        }
                        updateTopBarAndSuggestions()
                    }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(dp(4), 0, 0, 0)
                    }
                )
            }

            val flagRes = CountryRepository.formatFlagsSplitAndSolid(clipItem, prefs.wordSpacingMode)
            if (flagRes != null && CountryRepository.extractFlagEmojis(clipItem).size >= 2) {
                row.addView(
                    panelChoiceButton("🏳️", true, "#0F766E") {
                        vibrateKey()
                        detachComposingBuffersAtCursor()
                        withInternalEdit { currentInputConnection?.commitText(flagRes.formattedText, 1) }
                        lastFlagsUndo = flagRes.formattedText
                        statusMessage = "🏳️ ${flagRes.formattedText}"
                        isClipboardPanelOpen = false
                        renderBodyVisibility()
                        updateTopBarAndSuggestions()
                    }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(dp(4), 0, 0, 0)
                    }
                )
            } else {
                val emojiRes = EmojiRepository.formatEmojisSplitAndSolid(clipItem, prefs.wordSpacingMode)
                if (emojiRes != null && EmojiRepository.extractEmojis(clipItem).size >= 2) {
                    row.addView(
                        panelChoiceButton("😀", true, "#BE185D") {
                            vibrateKey()
                            detachComposingBuffersAtCursor()
                            withInternalEdit { currentInputConnection?.commitText(emojiRes.formattedText, 1) }
                            lastEmojisUndo = emojiRes.formattedText
                            statusMessage = "😀 ${emojiRes.formattedText}"
                            isClipboardPanelOpen = false
                            renderBodyVisibility()
                            updateTopBarAndSuggestions()
                        }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            setMargins(dp(4), 0, 0, 0)
                        }
                    )
                } else {
                    val qSol = QuestionRepository.solve(clipItem, maxResults = 1).firstOrNull()
                    if (qSol != null) {
                        val outAns = formatQuestionOut(qSol.entry.answer)
                        row.addView(
                            panelChoiceButton("❓", true, "#4F46E5") {
                                vibrateKey()
                                detachComposingBuffersAtCursor()
                                withInternalEdit { currentInputConnection?.commitText(outAns, 1) }
                                lastQuestionUndo = Pair(clipItem, outAns)
                                statusMessage = "❓ $outAns"
                                isClipboardPanelOpen = false
                                renderBodyVisibility()
                                updateTopBarAndSuggestions()
                            }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
                            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                                setMargins(dp(4), 0, 0, 0)
                            }
                        )
                    }
                }
            }

            row.addView(
                panelChoiceButton("✕", false, "#475569") {
                    vibrateKey()
                    prefs.removeClipboardItem(idx)
                    rebuildClipboardPanel()
                }.apply { setPadding(dp(8), dp(5), dp(8), dp(5)) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(dp(4), 0, 0, 0)
                }
            )

            clipboardPanelContainer.addView(row, panelRowParams())
        }
    }

    private fun switchMode(newMode: KeyboardMode) {
        vibrateKey()
        commitPendingBuffersRaw()
        isSentenceBufferOpen = false
        isGameCommandOpen = false
        isClipboardPanelOpen = false
        isFlagsTextSearchOpen = false
        isEmojisTextSearchOpen = false
        sentenceBuffer.clear()
        gameCommandBuffer.clear()
        flagSearchBuffer.clear()
        flagSelectedCountries.clear()
        emojiSearchBuffer.clear()
        emojiSelectedEntries.clear()
        questionBuffer.clear()
        numberRawBuffer.clear()
        lastFormattedNumber = ""
        lastCapitalUndo = null
        lastAutoCorrectUndo = null
        lastCalcUndo = null
        lastNumberUndo = null
        lastFlagsUndo = null
        lastEmojisUndo = null
        lastQuestionUndo = null
        clipboardQuestionMatches = emptyList()
        statusMessage = ""
        prefs.mode = newMode
        resetSplitPhraseState(baselineFromCursor = (newMode == KeyboardMode.SPLIT))
        if (newMode == KeyboardMode.CALCULATOR) {
            currentPage = LayoutPage.NUMBERS
            isSettingsPanelOpen = false
            rebuildKeys()
            renderBodyVisibility()
        } else if (newMode == KeyboardMode.FLAGS) {
            refreshFlagsFromClipboard()
            isSettingsPanelOpen = false
            rebuildKeys()
            renderBodyVisibility()
        } else if (newMode == KeyboardMode.EMOJIS) {
            refreshEmojisFromClipboard()
            isSettingsPanelOpen = false
            rebuildKeys()
            renderBodyVisibility()
        } else {
            if (newMode == KeyboardMode.UNSCRAMBLE) {
                refreshUnscrambleFromClipboard(force = false)
            } else if (newMode == KeyboardMode.QUESTIONS) {
                dismissedQuestionClip = null
                refreshQuestionFromClipboard(force = true)
            }
            rebuildKeys()
            rebuildSettingsPanel()
        }
        updateTopBarAndSuggestions()
    }

    private fun rebuildSettingsPanel() {
        settingsPanelContainer.removeAllViews()

        settingsPanelContainer.addView(TextView(this).apply {
            text = "⚙️ إعدادات الكيبورد والشكل والمود"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(2), dp(4), dp(6))
        })

        // 1. Mode Selection (3 compact rows x 3 buttons)
        settingsPanelContainer.addView(panelLabel("اختيار المود:"))
        val modeRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        modeRow1.addView(
            panelChoiceButton("🔤 تفكيك", prefs.mode == KeyboardMode.SPLIT, "#0D9488") {
                switchMode(KeyboardMode.SPLIT)
            },
            equalWeightParams()
        )
        modeRow1.addView(
            panelChoiceButton("🌍 عواصم", prefs.mode == KeyboardMode.CAPITALS, "#D97706") {
                switchMode(KeyboardMode.CAPITALS)
            },
            equalWeightParams()
        )
        modeRow1.addView(
            panelChoiceButton("⌨️ عادي", prefs.mode == KeyboardMode.NORMAL, "#2563EB") {
                switchMode(KeyboardMode.NORMAL)
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(modeRow1, panelRowParams())

        val modeRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        modeRow2.addView(
            panelChoiceButton("🎯 أوتوبيس", prefs.mode == KeyboardMode.WORD_GAME, "#7C3AED") {
                switchMode(KeyboardMode.WORD_GAME)
            },
            equalWeightParams()
        )
        modeRow2.addView(
            panelChoiceButton("🧩 مبعثرة", prefs.mode == KeyboardMode.UNSCRAMBLE, "#059669") {
                switchMode(KeyboardMode.UNSCRAMBLE)
            },
            equalWeightParams()
        )
        modeRow2.addView(
            panelChoiceButton("🧮 حاسبة", prefs.mode == KeyboardMode.CALCULATOR, "#0284C7") {
                switchMode(KeyboardMode.CALCULATOR)
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(modeRow2, panelRowParams())

        val modeRow3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        modeRow3.addView(
            panelChoiceButton("🏳️ أعلام", prefs.mode == KeyboardMode.FLAGS, "#0F766E") {
                switchMode(KeyboardMode.FLAGS)
            },
            equalWeightParams()
        )
        modeRow3.addView(
            panelChoiceButton("😀 إيموجي", prefs.mode == KeyboardMode.EMOJIS, "#BE185D") {
                switchMode(KeyboardMode.EMOJIS)
            },
            equalWeightParams()
        )
        modeRow3.addView(
            panelChoiceButton("❓ أسئلة", prefs.mode == KeyboardMode.QUESTIONS, "#4F46E5") {
                switchMode(KeyboardMode.QUESTIONS)
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(modeRow3, panelRowParams())

        // 2. Keyboard Visual Theme, Size, Touch Sensitivity & Gboard Settings
        settingsPanelContainer.addView(panelLabel("شكل الكيبورد وحجمه (Gboard):"))
        val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        themeRow.addView(
            panelChoiceButton(
                "🌑 Gboard داكن",
                prefs.theme == KeyboardTheme.GBOARD_DARK,
                "#334155"
            ) {
                vibrateKey()
                prefs.theme = KeyboardTheme.GBOARD_DARK
                applyThemeChrome()
                rebuildKeys()
                rebuildSettingsPanel()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        themeRow.addView(
            panelChoiceButton(
                "☀️ Gboard فاتح",
                prefs.theme == KeyboardTheme.GBOARD_LIGHT,
                "#1A73E8"
            ) {
                vibrateKey()
                prefs.theme = KeyboardTheme.GBOARD_LIGHT
                applyThemeChrome()
                rebuildKeys()
                rebuildSettingsPanel()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        themeRow.addView(
            panelChoiceButton(
                "🩵 نيون",
                prefs.theme == KeyboardTheme.NEON_CYAN,
                "#0891B2"
            ) {
                vibrateKey()
                prefs.theme = KeyboardTheme.NEON_CYAN
                applyThemeChrome()
                rebuildKeys()
                rebuildSettingsPanel()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(themeRow, panelRowParams())

        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (sz in KeyboardSize.values()) {
            sizeRow.addView(
                panelChoiceButton(
                    sz.labelAr,
                    prefs.keyboardSize == sz,
                    "#0F766E"
                ) {
                    vibrateKey()
                    prefs.keyboardSize = sz
                    rebuildKeys()
                    rebuildSettingsPanel()
                },
                equalWeightParams()
            )
        }
        settingsPanelContainer.addView(sizeRow, panelRowParams())

        settingsPanelContainer.addView(panelLabel("إعدادات Gboard والتفاعل:"))
        val gboardRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        gboardRow1.addView(
            panelChoiceButton(
                "🔢 صف الأرقام",
                prefs.showNumberRow,
                "#1A73E8"
            ) {
                vibrateKey()
                prefs.showNumberRow = !prefs.showNumberRow
                rebuildKeys()
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        gboardRow1.addView(
            panelChoiceButton(
                "💬 معاينة الحرف",
                prefs.popupOnKeypress,
                "#1A73E8"
            ) {
                vibrateKey()
                prefs.popupOnKeypress = !prefs.popupOnKeypress
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        gboardRow1.addView(
            panelChoiceButton(
                "▢ حدود المفاتيح",
                prefs.showKeyBorders,
                "#1A73E8"
            ) {
                vibrateKey()
                prefs.showKeyBorders = !prefs.showKeyBorders
                applyThemeChrome()
                rebuildKeys()
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(gboardRow1, panelRowParams())

        val gboardRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        gboardRow2.addView(
            panelChoiceButton(
                "🔊 صوت المفاتيح",
                prefs.soundOnKeypress,
                "#0D9488"
            ) {
                prefs.soundOnKeypress = !prefs.soundOnKeypress
                vibrateKey()
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        gboardRow2.addView(
            panelChoiceButton(
                "↔️ سحب المسطرة",
                prefs.spacebarCursorSwipe,
                "#0D9488"
            ) {
                vibrateKey()
                prefs.spacebarCursorSwipe = !prefs.spacebarCursorSwipe
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(gboardRow2, panelRowParams())

        val vibRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val vibLevels = listOf(
            0 to "اهتزاز: إيقاف",
            8 to "خفيف",
            15 to "متوسط",
            25 to "قوي"
        )
        for ((ms, lbl) in vibLevels) {
            val active = if (ms == 0) {
                !prefs.vibrationEnabled
            } else {
                prefs.vibrationEnabled && prefs.vibrationStrengthMs == ms
            }
            vibRow.addView(
                panelChoiceButton(
                    lbl,
                    active,
                    if (ms == 0) "#475569" else "#0284C7"
                ) {
                    prefs.vibrationStrengthMs = ms
                    vibrateKey()
                    rebuildSettingsPanel()
                },
                equalWeightParams()
            )
        }
        settingsPanelContainer.addView(vibRow, panelRowParams())

        settingsPanelContainer.addView(panelLabel("حساسية اللمس ومدة الضغط والتصحيح:"))
        val touchSpeedRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        touchSpeedRow.addView(
            panelChoiceButton(
                "⚡ لمس فوري (أسرع)",
                prefs.fastTouchOnDown,
                "#0284C7"
            ) {
                vibrateKey()
                prefs.fastTouchOnDown = true
                rebuildKeys()
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        touchSpeedRow.addView(
            panelChoiceButton(
                "👆 لمس قياسي",
                !prefs.fastTouchOnDown,
                "#334155"
            ) {
                vibrateKey()
                prefs.fastTouchOnDown = false
                rebuildKeys()
                rebuildSettingsPanel()
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(touchSpeedRow, panelRowParams())

        val delayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val delayOptions = listOf(
            150 to "150ms",
            220 to "220ms",
            320 to "320ms",
            450 to "450ms"
        )
        for ((ms, lbl) in delayOptions) {
            delayRow.addView(
                panelChoiceButton(
                    lbl,
                    prefs.longPressDelayMs == ms,
                    "#0284C7"
                ) {
                    vibrateKey()
                    prefs.longPressDelayMs = ms
                    rebuildSettingsPanel()
                },
                equalWeightParams()
            )
        }
        settingsPanelContainer.addView(delayRow, panelRowParams())

        val acRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        acRow.addView(
            panelChoiceButton(
                "✅ تصحيح بالمسطرة: مفعّل",
                prefs.autoCorrectEnabled,
                "#15803D"
            ) {
                vibrateKey()
                prefs.autoCorrectEnabled = true
                rebuildSettingsPanel()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        acRow.addView(
            panelChoiceButton(
                "❌ تصحيح بالمسطرة: متوقف",
                !prefs.autoCorrectEnabled,
                "#475569"
            ) {
                vibrateKey()
                prefs.autoCorrectEnabled = false
                rebuildSettingsPanel()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(acRow, panelRowParams())

        if (prefs.mode == KeyboardMode.SPLIT) {
            settingsPanelContainer.addView(panelLabel("نمط تفكيك العبارات:"))
            for (rowItems in SplitPatternMode.values().toList().chunked(2)) {
                val splitRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (sp in rowItems) {
                    val active = prefs.splitPatternMode == sp
                    splitRow.addView(
                        panelChoiceButton(
                            if (active) sp.displayLabel(prefs.splitWordCount) else sp.labelAr,
                            active,
                            "#0D9488"
                        ) {
                            vibrateKey()
                            prefs.splitPatternMode = sp
                            resetSplitPhraseState(baselineFromCursor = true)
                            rebuildSettingsPanel()
                            updateTopBarAndSuggestions()
                        },
                        equalWeightParams()
                    )
                }
                settingsPanelContainer.addView(splitRow, panelRowParams())
            }

            if (prefs.splitPatternMode.usesWordCount) {
                val countLabel = if (prefs.splitPatternMode == SplitPatternMode.FIRST_SPLIT_REST_SOLID) {
                    "عدد الكلمات المفككة (${prefs.splitWordCount}):"
                } else {
                    "عدد الكلمات الصريحة (${prefs.splitWordCount}):"
                }
                settingsPanelContainer.addView(panelLabel(countLabel))
                val countRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (cnt in listOf(1, 2, 3, 4)) {
                    countRow.addView(
                        panelChoiceButton("$cnt", prefs.splitWordCount == cnt, "#0F766E") {
                            vibrateKey()
                            prefs.splitWordCount = cnt
                            resetSplitPhraseState(baselineFromCursor = true)
                            rebuildSettingsPanel()
                            updateTopBarAndSuggestions()
                        },
                        equalWeightParams()
                    )
                }
                countRow.addView(
                    panelChoiceButton("−", false, "#334155") {
                        vibrateKey()
                        if (prefs.splitWordCount > 1) {
                            prefs.splitWordCount -= 1
                            resetSplitPhraseState(baselineFromCursor = true)
                            rebuildSettingsPanel()
                            updateTopBarAndSuggestions()
                        }
                    },
                    equalWeightParams()
                )
                countRow.addView(
                    panelChoiceButton("+", false, "#334155") {
                        vibrateKey()
                        if (prefs.splitWordCount < 10) {
                            prefs.splitWordCount += 1
                            resetSplitPhraseState(baselineFromCursor = true)
                            rebuildSettingsPanel()
                            updateTopBarAndSuggestions()
                        }
                    },
                    equalWeightParams()
                )
                settingsPanelContainer.addView(countRow, panelRowParams())
            }
        }

        if (prefs.mode == KeyboardMode.QUESTIONS) {
            settingsPanelContainer.addView(panelLabel("إخراج إجابة الأسئلة:"))
            val qRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            qRow.addView(
                panelChoiceButton("📄 صريح", !prefs.questionAnswerSplit, "#4F46E5") {
                    vibrateKey()
                    prefs.questionAnswerSplit = false
                    rebuildSettingsPanel()
                    rebuildKeys()
                    updateTopBarAndSuggestions()
                },
                equalWeightParams()
            )
            qRow.addView(
                panelChoiceButton("✂ مفكك", prefs.questionAnswerSplit, "#0D9488") {
                    vibrateKey()
                    prefs.questionAnswerSplit = true
                    rebuildSettingsPanel()
                    rebuildKeys()
                    updateTopBarAndSuggestions()
                },
                equalWeightParams()
            )
            settingsPanelContainer.addView(qRow, panelRowParams())
        }

        if (prefs.mode == KeyboardMode.UNSCRAMBLE) {
            settingsPanelContainer.addView(panelLabel("عدد الكلمات المطلوبة في المبعثر:"))
            val wcRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (f in UnscrambleWordCountFilter.values()) {
                wcRow.addView(
                    panelChoiceButton(
                        f.labelAr,
                        prefs.unscrambleWordCountFilter == f,
                        "#059669"
                    ) {
                        vibrateKey()
                        prefs.unscrambleWordCountFilter = f
                        refreshUnscrambleFromClipboard(force = true)
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    },
                    equalWeightParams()
                )
            }
            settingsPanelContainer.addView(wcRow, panelRowParams())
        }

        // 3. Word Game Category Counters (0/1/2) & Per-Category Split Toggle (عادي/مفكك)
        if (prefs.mode == KeyboardMode.WORD_GAME) {
            settingsPanelContainer.addView(panelLabel("أوتوبيس (اضغط الرقم 0/1/2 واضغط عادي/مفكك لكل فئة):"))
            val catPairs = listOf(
                GameCategory.BOY to GameCategory.GIRL,
                GameCategory.ANIMAL to GameCategory.PLANT,
                GameCategory.OBJECT to GameCategory.COUNTRY
            )
            for ((leftCat, rightCat) in catPairs) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (cat in listOf(leftCat, rightCat)) {
                    val count = prefs.getGameCategoryCount(cat)
                    val isSplit = prefs.getGameCategorySplit(cat)
                    val countBtn = panelChoiceButton("${cat.labelAr}: $count", count > 0, "#6D28D9") {
                        vibrateKey()
                        val next = (count + 1) % 3
                        prefs.setGameCategoryCount(cat, next)
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    }
                    val splitBtn = panelChoiceButton(
                        if (isSplit) "مفكك" else "عادي",
                        isSplit,
                        "#0D9488"
                    ) {
                        vibrateKey()
                        prefs.setGameCategorySplit(cat, !isSplit)
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    }
                    row.addView(countBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f).apply {
                        setMargins(dp(2), 0, dp(1), 0)
                    })
                    row.addView(splitBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f).apply {
                        setMargins(dp(1), 0, dp(3), 0)
                    })
                }
                settingsPanelContainer.addView(row, panelRowParams())
            }
            val sepRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val sepLabel = when (prefs.gameSeparator) {
                "  " -> "الفاصل: مسافتين"
                "\n" -> "الفاصل: سطر جديد"
                else -> "الفاصل: مسافة"
            }
            sepRow.addView(
                panelChoiceButton(sepLabel, true, "#334155") {
                    vibrateKey()
                    prefs.gameSeparator = when (prefs.gameSeparator) {
                        " " -> "  "
                        "  " -> "\n"
                        else -> " "
                    }
                    rebuildSettingsPanel()
                    updateTopBarAndSuggestions()
                },
                equalWeightParams()
            )
            settingsPanelContainer.addView(sepRow, panelRowParams())
        } else {
            val extraRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            extraRow.addView(
                panelChoiceButton(
                    if (prefs.autoReplaceCapital) "⚡ عواصم 3 حروف: تلقائي" else "👆 عواصم: بالضغط",
                    prefs.autoReplaceCapital,
                    "#B45309"
                ) {
                    vibrateKey()
                    prefs.autoReplaceCapital = !prefs.autoReplaceCapital
                    rebuildSettingsPanel()
                },
                equalWeightParams()
            )
            extraRow.addView(
                panelChoiceButton(
                    if (prefs.wordSpacingMode == WordSpacingMode.SINGLE_SPACE) "مسافة التفكيك: 1" else "مسافة التفكيك: 2",
                    true,
                    "#334155"
                ) {
                    vibrateKey()
                    prefs.wordSpacingMode = if (prefs.wordSpacingMode == WordSpacingMode.SINGLE_SPACE) {
                        WordSpacingMode.DOUBLE_SPACE
                    } else {
                        WordSpacingMode.SINGLE_SPACE
                    }
                    rebuildSettingsPanel()
                },
                equalWeightParams()
            )
            settingsPanelContainer.addView(extraRow, panelRowParams())
        }

        // 4. Bottom Action Row
        val toolsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        toolsRow.addView(
            panelChoiceButton("📝 تفكيك جملة", isSentenceBufferOpen, "#0F766E") {
                vibrateKey()
                prefs.mode = KeyboardMode.SPLIT
                isSentenceBufferOpen = true
                isGameCommandOpen = false
                isSettingsPanelOpen = false
                renderBodyVisibility()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        toolsRow.addView(
            panelChoiceButton("📋 فكك الحافظة", false, "#334155") {
                vibrateKey()
                pasteAndSplitClipboard()
                isSettingsPanelOpen = false
                renderBodyVisibility()
                updateTopBarAndSuggestions()
            },
            equalWeightParams()
        )
        toolsRow.addView(
            panelChoiceButton("🔧 التطبيق", false, "#334155") {
                vibrateKey()
                openAppSettings()
            },
            equalWeightParams()
        )
        settingsPanelContainer.addView(toolsRow, panelRowParams())

        val p = palette()
        val closeBtn = TextView(this).apply {
            text = "✓ رجوع للوحة المفاتيح"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.enterText))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = keyDrawable(p.enterBg, cornerDp = 18, strokeHex = p.enterStroke)
            setOnClickListener {
                vibrateKey()
                isSettingsPanelOpen = false
                renderBodyVisibility()
                updateTopBarAndSuggestions()
            }
        }
        settingsPanelContainer.addView(
            closeBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(3), dp(4), dp(3), dp(2))
            }
        )
    }

    private fun handleVoiceFinalResult(spoken: String) {
        val ic = currentInputConnection ?: return
        when (prefs.mode) {
            KeyboardMode.SPLIT -> {
                val processed = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectSentence(spoken) else spoken
                val split = TextSplitter.splitText(processed, prefs.wordSpacingMode, prefs.splitPatternMode, prefs.splitWordCount)
                if (split.isNotEmpty()) {
                    if (isSentenceBufferOpen) {
                        sentenceBuffer.clear()
                        isSentenceBufferOpen = false
                    }
                    val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                    val prefix = if (beforeChar != null && !beforeChar.isWhitespace()) " " else ""
                    ic.commitText(prefix + split, 1)
                    statusMessage = "✅ تم تفكيك: $processed"
                }
            }
            KeyboardMode.CAPITALS -> {
                val match = CountryRepository.findByVoiceQuery(spoken)
                if (match != null) {
                    capitalComposingBuffer.clear()
                    ic.finishComposingText()
                    val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                    val prefix = if (beforeChar != null && !beforeChar.isWhitespace()) " " else ""
                    ic.commitText(prefix + match.displayCapital, 1)
                    statusMessage = "${match.country.flag} ${match.displayCountry} ← ${match.displayCapital}"
                } else {
                    ic.commitText(spoken, 1)
                    statusMessage = "لم أجد دولة مطابقة لـ: $spoken"
                }
            }
            KeyboardMode.WORD_GAME -> {
                val sol = WordGameRepository.parseAndSolve(
                    spoken,
                    prefs.getAllGameCategoryConfigs(),
                    prefs.gameSeparator
                )
                if (sol != null) {
                    gameLetterBuffer.clear()
                    ic.finishComposingText()
                    ic.commitText(sol.formattedText, 1)
                    statusMessage = "🎯 ${sol.letter}: ${sol.formattedText}"
                } else {
                    statusMessage = "قل مثلاً: ولد مفكك وبنت بحرف م"
                }
            }
            KeyboardMode.UNSCRAMBLE -> {
                val solutions = UnscramblerEngine.solve(
                    spoken,
                    maxResults = 12,
                    wordCountFilter = prefs.unscrambleWordCountFilter
                )
                if (solutions.isNotEmpty()) {
                    unscrambleBuffer.clear()
                    ic.finishComposingText()
                    ic.commitText(solutions.first().text, 1)
                    statusMessage = "🧩 الحل: ${solutions.first().text}"
                } else {
                    unscrambleBuffer.clear()
                    unscrambleBuffer.append(spoken)
                    ic.setComposingText(spoken, 1)
                    statusMessage = "لم أجد حلاً لـ: $spoken"
                }
            }
            KeyboardMode.FLAGS -> {
                val res = CountryRepository.formatFlagsSplitAndSolid(spoken, prefs.wordSpacingMode)
                if (res != null) {
                    flagSelectedCountries.clear()
                    flagSearchBuffer.clear()
                    ic.finishComposingText()
                    ic.commitText(res.formattedText, 1)
                    lastFlagsUndo = res.formattedText
                    statusMessage = "🏳️ ${res.formattedText}"
                } else {
                    ic.commitText(spoken, 1)
                    statusMessage = "اذكر اسم دولتين مثل: مصر لبنان"
                }
            }
            KeyboardMode.EMOJIS -> {
                val res = EmojiRepository.formatEmojisSplitAndSolid(spoken, prefs.wordSpacingMode)
                if (res != null) {
                    emojiSelectedEntries.clear()
                    emojiSearchBuffer.clear()
                    ic.finishComposingText()
                    ic.commitText(res.formattedText, 1)
                    lastEmojisUndo = res.formattedText
                    statusMessage = "😀 ${res.formattedText}"
                } else {
                    ic.commitText(spoken, 1)
                    statusMessage = "اذكر اسم إيموجيين مثل: تفاحة سيارة"
                }
            }
            KeyboardMode.QUESTIONS -> {
                val spokenClean = spoken.trim()
                val topLocal = QuestionRepository.solve(spokenClean, maxResults = 1)
                    .firstOrNull()
                    ?.takeIf { it.score >= 1200 }
                if (topLocal != null) {
                    val outAns = formatQuestionOut(topLocal.entry.answer)
                    questionBuffer.clear()
                    ic.finishComposingText()
                    ic.commitText(outAns, 1)
                    lastQuestionUndo = Pair(spokenClean, outAns)
                    statusMessage = "❓ $outAns"
                } else if (spokenClean.length >= 4) {
                    questionBuffer.clear()
                    questionBuffer.append(spokenClean)
                    ic.finishComposingText()
                    onlineQuestionResults = emptyList()
                    preferOnlineForQuery = spokenClean
                    lastOnlineQuery = ""
                    statusMessage = "🌐 جاري البحث: $spokenClean"
                    triggerOnlineQuestionSearch(
                        spokenClean,
                        forTypedBuffer = true,
                        bypassCache = true,
                        autoCommitOnVoiceResult = true
                    )
                } else {
                    questionBuffer.clear()
                    questionBuffer.append(spokenClean)
                    statusMessage = "لم أجد إجابة مطابقة لـ: $spokenClean"
                }
            }
            KeyboardMode.CALCULATOR,
            KeyboardMode.NORMAL -> {
                val processed = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectSentence(spoken) else spoken
                val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                val prefix = if (beforeChar != null && !beforeChar.isWhitespace()) " " else ""
                ic.commitText(prefix + processed, 1)
                statusMessage = "✅ $processed"
            }
        }
        updateTopBarAndSuggestions()
    }

    private inline fun withInternalEdit(block: () -> Unit) {
        isInternalEdit = true
        try {
            block()
        } finally {
            isInternalEdit = false
        }
    }

    private fun detachComposingBuffersAtCursor() {
        withInternalEdit {
            currentInputConnection?.finishComposingText()
        }
        capitalComposingBuffer.clear()
        normalComposingBuffer.clear()
        gameLetterBuffer.clear()
        unscrambleBuffer.clear()
        flagSearchBuffer.clear()
        emojiSearchBuffer.clear()
        questionBuffer.clear()
        numberRawBuffer.clear()
        lastFormattedNumber = ""
        splitMirrorRawBuffer.clear()
        lastSplitMirrorFormatted = ""
    }

    private fun verifyNumberBufferAtCursor(ic: InputConnection): Boolean {
        if (numberRawBuffer.isEmpty() || lastFormattedNumber.isEmpty()) {
            numberRawBuffer.clear()
            lastFormattedNumber = ""
            return false
        }
        val before = ic.getTextBeforeCursor(lastFormattedNumber.length, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(1, 0)?.firstOrNull()
        val inside = after != null && NumberTransformer.isSupportedDigit(after)
        if (before != lastFormattedNumber || inside) {
            numberRawBuffer.clear()
            lastFormattedNumber = ""
            return false
        }
        return true
    }

    private fun handleLiveNumberDigit(ic: InputConnection, digitText: String): Boolean {
        val mode = prefs.numberTransformMode
        if (mode == NumberTransformMode.NONE) return false
        if (digitText.length != 1 || !NumberTransformer.isSupportedDigit(digitText[0])) return false

        verifyNumberBufferAtCursor(ic)
        lastNumberUndo = null
        numberRawBuffer.append(digitText[0])
        val nextFormatted = NumberTransformer.transformDigits(
            numberRawBuffer.toString(),
            mode,
            prefs.numberRepeatCount
        )
        withInternalEdit {
            ic.beginBatchEdit()
            try {
                if (lastFormattedNumber.isNotEmpty()) {
                    ic.deleteSurroundingText(lastFormattedNumber.length, 0)
                }
                ic.commitText(nextFormatted, 1)
            } finally {
                ic.endBatchEdit()
            }
        }
        lastFormattedNumber = nextFormatted
        statusMessage = ""
        updateTopBarAndSuggestions()
        return true
    }

    private fun handleLiveNumberBackspace(ic: InputConnection): Boolean {
        if (prefs.numberTransformMode == NumberTransformMode.NONE) return false
        if (!verifyNumberBufferAtCursor(ic)) return false

        numberRawBuffer.deleteCharAt(numberRawBuffer.length - 1)
        val prevLen = lastFormattedNumber.length
        val nextFormatted = if (numberRawBuffer.isEmpty()) {
            ""
        } else {
            NumberTransformer.transformDigits(
                numberRawBuffer.toString(),
                prefs.numberTransformMode,
                prefs.numberRepeatCount
            )
        }
        withInternalEdit {
            ic.beginBatchEdit()
            try {
                ic.deleteSurroundingText(prevLen, 0)
                if (nextFormatted.isNotEmpty()) {
                    ic.commitText(nextFormatted, 1)
                }
            } finally {
                ic.endBatchEdit()
            }
        }
        lastFormattedNumber = nextFormatted
        updateTopBarAndSuggestions()
        return true
    }

    private fun applyNumberTransformBeforeCursor(
        ic: InputConnection,
        sourceSpan: String,
        transformed: String
    ) {
        val before = ic.getTextBeforeCursor(sourceSpan.length, 0)?.toString().orEmpty()
        if (before == sourceSpan) {
            withInternalEdit {
                ic.deleteSurroundingText(sourceSpan.length, 0)
                ic.commitText(transformed, 1)
            }
            lastNumberUndo = Pair(sourceSpan, transformed)
            numberRawBuffer.clear()
            lastFormattedNumber = ""
            statusMessage = "🔢 $sourceSpan ← $transformed"
            updateTopBarAndSuggestions()
        }
    }

    private fun verifyComposingBufferAtCursor(ic: InputConnection, buffer: StringBuilder): Boolean {
        if (buffer.isEmpty()) return false
        val before = ic.getTextBeforeCursor(buffer.length, 0)?.toString().orEmpty()
        val afterChar = ic.getTextAfterCursor(1, 0)?.firstOrNull()
        val insideWord = afterChar != null && afterChar.isLetterOrDigit()
        if (before != buffer.toString() || insideWord) {
            detachComposingBuffersAtCursor()
            return false
        }
        return true
    }

    private fun previousWordBeforeCurrentBuffer(ic: InputConnection, currentBufferLen: Int): String? {
        val text = ic.getTextBeforeCursor(currentBufferLen + 48, 0)?.toString().orEmpty()
        if (text.length <= currentBufferLen) return null
        val beforeCurrent = text.dropLast(currentBufferLen).trimEnd()
        if (beforeCurrent.isEmpty()) return null
        return beforeCurrent.split(Regex("[\\s،,.;:!?؟()\\[\\]\"]+")).lastOrNull { it.isNotBlank() }
    }

    private fun currentLineBeforeCursor(ic: InputConnection): String {
        val before = ic.getTextBeforeCursor(400, 0)?.toString().orEmpty()
        return before.substringAfterLast('\n')
    }

    private fun resetSplitPhraseState(baselineFromCursor: Boolean) {
        splitSolidAnchor = null
        splitCompletedWordCount = 0
        splitMirrorRawBuffer.clear()
        lastSplitMirrorFormatted = ""
        val ic = currentInputConnection
        splitPhraseBaseline = if (baselineFromCursor && ic != null) {
            currentLineBeforeCursor(ic)
        } else {
            ""
        }
    }

    private fun verifySplitMirrorAtCursor(ic: InputConnection): Boolean {
        if (splitMirrorRawBuffer.isEmpty() || lastSplitMirrorFormatted.isEmpty()) {
            splitMirrorRawBuffer.clear()
            lastSplitMirrorFormatted = ""
            return false
        }
        val before = ic.getTextBeforeCursor(lastSplitMirrorFormatted.length, 0)?.toString().orEmpty()
        if (before != lastSplitMirrorFormatted) {
            splitMirrorRawBuffer.clear()
            lastSplitMirrorFormatted = ""
            return false
        }
        return true
    }

    private fun handleLiveSplitMirrorBackspace(ic: InputConnection): Boolean {
        if (prefs.mode != KeyboardMode.SPLIT || prefs.splitPatternMode != SplitPatternMode.SOLID_AND_SPLIT) {
            return false
        }
        if (!verifySplitMirrorAtCursor(ic)) return false

        splitMirrorRawBuffer.deleteCharAt(splitMirrorRawBuffer.length - 1)
        val prevLen = lastSplitMirrorFormatted.length
        val nextFormatted = if (splitMirrorRawBuffer.toString().trim().isEmpty()) {
            ""
        } else {
            TextSplitter.splitText(
                splitMirrorRawBuffer.toString(),
                prefs.wordSpacingMode,
                SplitPatternMode.SOLID_AND_SPLIT
            )
        }
        withInternalEdit {
            ic.beginBatchEdit()
            try {
                ic.deleteSurroundingText(prevLen, 0)
                if (nextFormatted.isNotEmpty()) {
                    ic.commitText(nextFormatted, 1)
                }
            } finally {
                ic.endBatchEdit()
            }
        }
        lastSplitMirrorFormatted = nextFormatted
        if (nextFormatted.isEmpty()) {
            splitMirrorRawBuffer.clear()
        }
        updateTopBarAndSuggestions()
        return true
    }

    private fun activeSplitPhraseLine(ic: InputConnection): String {
        val line = currentLineBeforeCursor(ic)
        if (splitPhraseBaseline.isNotEmpty() && !line.startsWith(splitPhraseBaseline)) {
            splitPhraseBaseline = ""
            splitSolidAnchor = null
            splitCompletedWordCount = 0
        }
        val anchor = splitSolidAnchor
        if (anchor != null && !line.startsWith(anchor)) {
            splitSolidAnchor = null
            splitCompletedWordCount = (prefs.splitWordCount - 1).coerceAtLeast(0)
        }
        return if (splitPhraseBaseline.isNotEmpty() && line.startsWith(splitPhraseBaseline)) {
            line.removePrefix(splitPhraseBaseline)
        } else {
            line
        }
    }

    private fun handleLiveSplitCharacter(ic: InputConnection, text: String) {
        val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
        val pattern = prefs.splitPatternMode
        val wordCount = prefs.splitWordCount
        if (pattern == SplitPatternMode.ALL_SPLIT) {
            val formatted = TextSplitter.formatKeyForLiveSplit(beforeChar, text)
            withInternalEdit { ic.commitText(formatted, 1) }
            return
        }

        val activePhrase = activeSplitPhraseLine(ic)
        when (pattern) {
            SplitPatternMode.SOLID_AND_SPLIT -> {
                verifySplitMirrorAtCursor(ic)
                splitMirrorRawBuffer.append(text)
                val nextFormatted = TextSplitter.splitText(
                    splitMirrorRawBuffer.toString(),
                    prefs.wordSpacingMode,
                    SplitPatternMode.SOLID_AND_SPLIT
                )
                withInternalEdit {
                    ic.beginBatchEdit()
                    try {
                        if (lastSplitMirrorFormatted.isNotEmpty()) {
                            ic.deleteSurroundingText(lastSplitMirrorFormatted.length, 0)
                        }
                        ic.commitText(nextFormatted, 1)
                    } finally {
                        ic.endBatchEdit()
                    }
                }
                lastSplitMirrorFormatted = nextFormatted
            }
            SplitPatternMode.FIRST_SOLID_REST_SPLIT -> {
                val pastSolidWords = TextSplitter.completedWordCount(activePhrase) >= wordCount
                val out = if (pastSolidWords) {
                    TextSplitter.formatKeyForLiveSplit(beforeChar, text)
                } else {
                    text
                }
                withInternalEdit { ic.commitText(out, 1) }
            }
            SplitPatternMode.FIRST_SPLIT_REST_SOLID -> {
                val out = if (splitSolidAnchor != null) {
                    text
                } else {
                    TextSplitter.formatKeyForLiveSplit(beforeChar, text)
                }
                withInternalEdit { ic.commitText(out, 1) }
            }
            SplitPatternMode.ALL_SPLIT_LAST_SOLID -> {
                val isWordStarter = text.any { it.isLetterOrDigit() }
                val nthMatch = if (isWordStarter) {
                    TextSplitter.findNthTrailingWordBeforeSpaces(activePhrase, wordCount)
                } else {
                    null
                }
                if (nthMatch != null) {
                    val splitPrev = TextSplitter.splitWord(nthMatch.word)
                    if (splitPrev != nthMatch.word) {
                        val wordSep = if (prefs.wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "
                        val rest = nthMatch.suffixAfterWord.trimStart()
                        ic.beginBatchEdit()
                        try {
                            withInternalEdit {
                                ic.deleteSurroundingText(nthMatch.replaceLength, 0)
                                ic.commitText("$splitPrev$wordSep$rest$text", 1)
                            }
                        } finally {
                            ic.endBatchEdit()
                        }
                        return
                    }
                }
                withInternalEdit { ic.commitText(text, 1) }
            }
            SplitPatternMode.ALL_SPLIT -> {
                val formatted = TextSplitter.formatKeyForLiveSplit(beforeChar, text)
                withInternalEdit { ic.commitText(formatted, 1) }
            }
        }
    }

    private fun handleCharacterKey(text: String) {
        vibrateKey()
        val ic = currentInputConnection ?: return

        if (prefs.mode == KeyboardMode.SPLIT && isSentenceBufferOpen) {
            sentenceBuffer.append(text)
            updateTopBarAndSuggestions()
            return
        }

        if (prefs.mode == KeyboardMode.WORD_GAME && isGameCommandOpen) {
            gameCommandBuffer.append(text)
            updateTopBarAndSuggestions()
            return
        }

        // Fast Calculator "=" interception when an arithmetic expression is immediately before cursor
        if (text == "=" && currentPage == LayoutPage.NUMBERS) {
            val eval = evaluateBeforeCursor()
            if (eval != null) {
                replaceExpressionWithResult(eval)
                return
            }
        }

        // Live number reversal / solid+reverse / 2-digit dots mode when typing digits
        if (prefs.numberTransformMode != NumberTransformMode.NONE &&
            (currentPage == LayoutPage.NUMBERS || prefs.mode == KeyboardMode.CALCULATOR || prefs.mode == KeyboardMode.NORMAL) &&
            handleLiveNumberDigit(ic, text)
        ) {
            return
        }
        if (text.none { NumberTransformer.isSupportedDigit(it) }) {
            numberRawBuffer.clear()
            lastFormattedNumber = ""
        }

        when (prefs.mode) {
            KeyboardMode.SPLIT -> {
                handleLiveSplitCharacter(ic, text)
                if (isSentenceBufferOpen) {
                    statusMessage = ""
                    scheduleTopBarUpdate(20L)
                } else if (statusMessage.isNotEmpty()) {
                    statusMessage = ""
                    scheduleTopBarUpdate(45L)
                }
            }
            KeyboardMode.CAPITALS -> {
                verifyComposingBufferAtCursor(ic, capitalComposingBuffer)
                val isLetter = text.all { it.isLetter() }
                if (isLetter) {
                    lastCapitalUndo = null
                    capitalComposingBuffer.append(text)
                    val query = capitalComposingBuffer.toString()
                    val matches = CountryRepository.search(query)

                    if (prefs.autoReplaceCapital && shouldAutoReplace(query, matches)) {
                        val top = matches.first()
                        val capital = top.displayCapital
                        withInternalEdit { ic.commitText(capital, 1) }
                        lastCapitalUndo = Pair(query, capital)
                        capitalComposingBuffer.clear()
                        statusMessage = "${top.country.flag} ${top.displayCountry} ← $capital"
                        scheduleTopBarUpdate(15L)
                    } else {
                        withInternalEdit { ic.setComposingText(query, 1) }
                        statusMessage = ""
                        scheduleTopBarUpdate(35L)
                    }
                } else {
                    commitPendingBuffersRaw()
                    withInternalEdit { ic.commitText(text, 1) }
                    scheduleTopBarUpdate(35L)
                }
            }
            KeyboardMode.WORD_GAME -> {
                verifyComposingBufferAtCursor(ic, gameLetterBuffer)
                val isSingleArabicLetter = text.length == 1 && WordGameRepository.normalizeLetter(text[0]) != null
                if (isSingleArabicLetter && gameLetterBuffer.isEmpty()) {
                    val sol = WordGameRepository.solve(
                        text[0],
                        prefs.getAllGameCategoryConfigs(),
                        prefs.gameSeparator
                    )
                    if (sol != null && prefs.wordGameAutoInsert) {
                        withInternalEdit { ic.commitText(sol.formattedText, 1) }
                        statusMessage = "🎯 ${sol.letter}: ${sol.formattedText}"
                    } else {
                        gameLetterBuffer.clear()
                        gameLetterBuffer.append(text)
                        withInternalEdit { ic.setComposingText(text, 1) }
                        statusMessage = ""
                    }
                } else {
                    gameLetterBuffer.append(text)
                    withInternalEdit { ic.setComposingText(gameLetterBuffer.toString(), 1) }
                    statusMessage = ""
                }
                scheduleTopBarUpdate(30L)
            }
            KeyboardMode.UNSCRAMBLE -> {
                verifyComposingBufferAtCursor(ic, unscrambleBuffer)
                unscrambleBuffer.append(text)
                withInternalEdit { ic.setComposingText(unscrambleBuffer.toString(), 1) }
                statusMessage = ""
                scheduleTopBarUpdate(45L)
            }
            KeyboardMode.FLAGS -> {
                flagSearchBuffer.clear()
                withInternalEdit { ic.commitText(text, 1) }
                if (statusMessage.isNotEmpty()) {
                    statusMessage = ""
                    scheduleTopBarUpdate(35L)
                }
            }
            KeyboardMode.EMOJIS -> {
                emojiSearchBuffer.clear()
                withInternalEdit { ic.commitText(text, 1) }
                if (statusMessage.isNotEmpty()) {
                    statusMessage = ""
                    scheduleTopBarUpdate(35L)
                }
            }
            KeyboardMode.QUESTIONS -> {
                verifyComposingBufferAtCursor(ic, questionBuffer)
                lastQuestionUndo = null
                questionBuffer.append(text)
                withInternalEdit { ic.setComposingText(questionBuffer.toString(), 1) }
                statusMessage = ""
                scheduleTopBarUpdate(45L)
            }
            KeyboardMode.CALCULATOR -> {
                lastCalcUndo = null
                withInternalEdit { ic.commitText(text, 1) }
                statusMessage = ""
                scheduleTopBarUpdate(35L)
            }
            KeyboardMode.NORMAL -> {
                verifyComposingBufferAtCursor(ic, normalComposingBuffer)
                val isWordChar = text.all { it.isLetter() || it == '\'' }
                if (isWordChar) {
                    lastAutoCorrectUndo = null
                    lastCalcUndo = null
                    val afterChar = ic.getTextAfterCursor(1, 0)?.firstOrNull()
                    if (afterChar != null && afterChar.isLetter() && normalComposingBuffer.isEmpty()) {
                        // Editing inside an existing word: insert directly at cursor without snatching composing span
                        withInternalEdit { ic.commitText(text, 1) }
                    } else {
                        normalComposingBuffer.append(text)
                        withInternalEdit { ic.setComposingText(normalComposingBuffer.toString(), 1) }
                    }
                    statusMessage = ""
                    scheduleTopBarUpdate(40L)
                } else {
                    commitNormalBufferWithAutoCorrect(trailingText = text)
                    scheduleTopBarUpdate(30L)
                }
            }
        }
    }

    private fun commitNormalBufferWithAutoCorrect(trailingText: String) {
        val ic = currentInputConnection ?: return
        verifyComposingBufferAtCursor(ic, normalComposingBuffer)

        if (normalComposingBuffer.isNotEmpty()) {
            val rawWord = normalComposingBuffer.toString()
            val prevWord = previousWordBeforeCurrentBuffer(ic, rawWord.length)
            normalComposingBuffer.clear()

            val corrected = if (prefs.autoCorrectEnabled) {
                AutoCorrector.autoCorrectWord(rawWord)
            } else {
                null
            }

            val finalWord = if (corrected != null && corrected != rawWord) {
                withInternalEdit { ic.commitText(corrected + trailingText, 1) }
                lastAutoCorrectUndo = Pair(rawWord, corrected + trailingText)
                statusMessage = "✓ $rawWord ← $corrected"
                corrected
            } else {
                withInternalEdit { ic.commitText(rawWord + trailingText, 1) }
                lastAutoCorrectUndo = null
                rawWord
            }
            AutoCorrector.recordBigram(prevWord, finalWord)
            return
        }

        // Also check word directly before cursor only if NOT inside the middle of a word
        val afterChar = ic.getTextAfterCursor(1, 0)?.firstOrNull()
        val insideWord = afterChar != null && afterChar.isLetter()
        if (!insideWord && trailingText == " ") {
            val before = ic.getTextBeforeCursor(48, 0)?.toString().orEmpty()
            val match = Regex("([\\p{L}']{2,})$").find(before)
            if (match != null) {
                val lastWord = match.groupValues[1]
                val prevBeforeLast = before.dropLast(lastWord.length).trimEnd()
                    .split(Regex("[\\s،,.;:!?؟()\\[\\]\"]+")).lastOrNull { it.isNotBlank() }
                val corrected = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectWord(lastWord) else null
                if (corrected != null && corrected != lastWord) {
                    withInternalEdit {
                        ic.deleteSurroundingText(lastWord.length, 0)
                        ic.commitText("$corrected ", 1)
                    }
                    lastAutoCorrectUndo = Pair(lastWord, "$corrected ")
                    statusMessage = "✓ $lastWord ← $corrected"
                    AutoCorrector.recordBigram(prevBeforeLast, corrected)
                    return
                }
                AutoCorrector.recordBigram(prevBeforeLast, lastWord)
            }
        }

        if (trailingText.isNotEmpty()) {
            withInternalEdit { ic.commitText(trailingText, 1) }
        }
    }

    private fun evaluateBeforeCursor(): MathEvalResult? {
        val before = currentInputConnection?.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        return MathEvaluator.evaluateTrailingExpression(before)
    }

    private fun replaceExpressionWithResult(eval: MathEvalResult) {
        val ic = currentInputConnection ?: return
        ic.deleteSurroundingText(eval.expression.length, 0)
        ic.commitText(eval.formattedResult, 1)
        lastCalcUndo = Pair(eval.expression, eval.formattedResult)
        statusMessage = "🧮 ${eval.expression} = ${eval.formattedResult}"
        updateTopBarAndSuggestions()
    }

    private fun shouldAutoReplace(query: String, matches: List<CountryMatch>): Boolean {
        if (query.length < 3 || matches.isEmpty()) return false
        if (matches.size == 1) return true
        return matches.count { it.score >= 1000 } == 1
    }

    private fun handleSpaceKey() {
        vibrateKey()
        val ic = currentInputConnection ?: return

        if (prefs.mode == KeyboardMode.SPLIT && isSentenceBufferOpen) {
            if (prefs.autoCorrectEnabled) {
                val buf = sentenceBuffer.toString()
                val lastSpace = buf.lastIndexOf(' ')
                val lastWord = if (lastSpace >= 0) buf.substring(lastSpace + 1) else buf
                val corrected = AutoCorrector.autoCorrectWord(lastWord)
                if (corrected != null && corrected != lastWord) {
                    sentenceBuffer.delete(lastSpace + 1, sentenceBuffer.length)
                    sentenceBuffer.append(corrected)
                }
            }
            sentenceBuffer.append(" ")
            updateTopBarAndSuggestions()
            return
        }

        if (prefs.mode == KeyboardMode.WORD_GAME && isGameCommandOpen) {
            gameCommandBuffer.append(" ")
            updateTopBarAndSuggestions()
            return
        }

        numberRawBuffer.clear()
        lastFormattedNumber = ""

        when (prefs.mode) {
            KeyboardMode.SPLIT -> {
                if (prefs.splitPatternMode == SplitPatternMode.SOLID_AND_SPLIT) {
                    if (verifySplitMirrorAtCursor(ic) && splitMirrorRawBuffer.isNotEmpty()) {
                        if (!splitMirrorRawBuffer.last().isWhitespace()) {
                            splitMirrorRawBuffer.append(" ")
                        } else {
                            splitMirrorRawBuffer.clear()
                            lastSplitMirrorFormatted = ""
                            withInternalEdit { ic.commitText(" ", 1) }
                        }
                    } else {
                        withInternalEdit { ic.commitText(" ", 1) }
                    }
                    updateTopBarAndSuggestions()
                    return
                }
                val activeBeforeSpace = activeSplitPhraseLine(ic)
                val spaceStr = if (prefs.wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "
                val before = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                if (before != null && before.isWhitespace()) {
                    if (prefs.wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) {
                        withInternalEdit { ic.commitText(" ", 1) }
                    }
                } else {
                    withInternalEdit { ic.commitText(spaceStr, 1) }
                }
                if (prefs.splitPatternMode == SplitPatternMode.FIRST_SPLIT_REST_SOLID &&
                    splitSolidAnchor == null &&
                    before != null && !before.isWhitespace() &&
                    activeBeforeSpace.trim().isNotEmpty()
                ) {
                    splitCompletedWordCount += 1
                    if (splitCompletedWordCount >= prefs.splitWordCount) {
                        splitSolidAnchor = currentLineBeforeCursor(ic)
                    }
                }
                updateTopBarAndSuggestions()
            }
            KeyboardMode.CAPITALS -> {
                if (capitalComposingBuffer.isNotEmpty()) {
                    val query = capitalComposingBuffer.toString()
                    val matches = CountryRepository.search(query)
                    if (matches.isNotEmpty() && query.length >= 2) {
                        val top = matches.first()
                        ic.commitText(top.displayCapital + " ", 1)
                        lastCapitalUndo = Pair(query, top.displayCapital)
                        statusMessage = "${top.country.flag} ${top.displayCountry} ← ${top.displayCapital}"
                        capitalComposingBuffer.clear()
                    } else {
                        commitPendingBuffersRaw()
                        ic.commitText(" ", 1)
                    }
                    updateTopBarAndSuggestions()
                } else {
                    ic.commitText(" ", 1)
                }
            }
            KeyboardMode.WORD_GAME -> {
                if (gameLetterBuffer.isNotEmpty()) {
                    val sol = WordGameRepository.parseAndSolve(
                        gameLetterBuffer.toString(),
                        prefs.getAllGameCategoryConfigs(),
                        prefs.gameSeparator
                    )
                    if (sol != null) {
                        ic.commitText(sol.formattedText, 1)
                        gameLetterBuffer.clear()
                        statusMessage = "🎯 حرف ${sol.letter}"
                    } else {
                        commitPendingBuffersRaw()
                        ic.commitText(" ", 1)
                    }
                    updateTopBarAndSuggestions()
                } else {
                    ic.commitText(" ", 1)
                }
            }
            KeyboardMode.UNSCRAMBLE -> {
                if (unscrambleBuffer.isNotEmpty()) {
                    unscrambleBuffer.append(" ")
                    ic.setComposingText(unscrambleBuffer.toString(), 1)
                    updateTopBarAndSuggestions()
                } else {
                    ic.commitText(" ", 1)
                }
            }
            KeyboardMode.FLAGS -> {
                ic.commitText(" ", 1)
                updateTopBarAndSuggestions()
            }
            KeyboardMode.EMOJIS -> {
                ic.commitText(" ", 1)
                updateTopBarAndSuggestions()
            }
            KeyboardMode.QUESTIONS -> {
                if (questionBuffer.isNotEmpty()) {
                    questionBuffer.append(" ")
                    withInternalEdit { ic.setComposingText(questionBuffer.toString(), 1) }
                    updateTopBarAndSuggestions()
                } else {
                    ic.commitText(" ", 1)
                }
            }
            KeyboardMode.CALCULATOR -> {
                val eval = evaluateBeforeCursor()
                if (eval != null) {
                    replaceExpressionWithResult(eval)
                } else {
                    ic.commitText(" ", 1)
                }
            }
            KeyboardMode.NORMAL -> {
                commitNormalBufferWithAutoCorrect(trailingText = " ")
                updateTopBarAndSuggestions()
            }
        }
    }

    private fun handleBackspace(vibrate: Boolean = true) {
        if (vibrate) vibrateKey()
        val ic = currentInputConnection ?: return

        if (prefs.mode == KeyboardMode.SPLIT && isSentenceBufferOpen) {
            if (sentenceBuffer.isNotEmpty()) {
                sentenceBuffer.deleteCharAt(sentenceBuffer.length - 1)
                scheduleTopBarUpdate(25L)
            }
            return
        }

        if (prefs.mode == KeyboardMode.WORD_GAME && isGameCommandOpen) {
            if (gameCommandBuffer.isNotEmpty()) {
                gameCommandBuffer.deleteCharAt(gameCommandBuffer.length - 1)
                scheduleTopBarUpdate(25L)
            }
            return
        }

        if (handleLiveNumberBackspace(ic)) {
            return
        }
        numberRawBuffer.clear()
        lastFormattedNumber = ""

        if (handleLiveSplitMirrorBackspace(ic)) {
            return
        }

        if (prefs.mode == KeyboardMode.QUESTIONS && verifyComposingBufferAtCursor(ic, questionBuffer)) {
            questionBuffer.deleteCharAt(questionBuffer.length - 1)
            withInternalEdit {
                if (questionBuffer.isEmpty()) ic.commitText("", 1) else ic.setComposingText(questionBuffer.toString(), 1)
            }
            scheduleTopBarUpdate(35L)
            return
        }

        if (prefs.mode == KeyboardMode.CAPITALS && verifyComposingBufferAtCursor(ic, capitalComposingBuffer)) {
            capitalComposingBuffer.deleteCharAt(capitalComposingBuffer.length - 1)
            withInternalEdit {
                if (capitalComposingBuffer.isEmpty()) ic.commitText("", 1) else ic.setComposingText(capitalComposingBuffer.toString(), 1)
            }
            scheduleTopBarUpdate(35L)
            return
        }

        if (prefs.mode == KeyboardMode.WORD_GAME && verifyComposingBufferAtCursor(ic, gameLetterBuffer)) {
            gameLetterBuffer.deleteCharAt(gameLetterBuffer.length - 1)
            withInternalEdit {
                if (gameLetterBuffer.isEmpty()) ic.commitText("", 1) else ic.setComposingText(gameLetterBuffer.toString(), 1)
            }
            scheduleTopBarUpdate(35L)
            return
        }

        if (prefs.mode == KeyboardMode.UNSCRAMBLE && verifyComposingBufferAtCursor(ic, unscrambleBuffer)) {
            unscrambleBuffer.deleteCharAt(unscrambleBuffer.length - 1)
            withInternalEdit {
                if (unscrambleBuffer.isEmpty()) ic.commitText("", 1) else ic.setComposingText(unscrambleBuffer.toString(), 1)
            }
            scheduleTopBarUpdate(35L)
            return
        }

        if (prefs.mode == KeyboardMode.NORMAL && verifyComposingBufferAtCursor(ic, normalComposingBuffer)) {
            normalComposingBuffer.deleteCharAt(normalComposingBuffer.length - 1)
            withInternalEdit {
                if (normalComposingBuffer.isEmpty()) ic.commitText("", 1) else ic.setComposingText(normalComposingBuffer.toString(), 1)
            }
            scheduleTopBarUpdate(35L)
            return
        }

        val selected = ic.getSelectedText(0)
        if (!TextUtils.isEmpty(selected)) {
            withInternalEdit { ic.commitText("", 1) }
        } else {
            val before2 = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            val delCount = if (before2.isNotEmpty()) {
                Character.charCount(Character.codePointBefore(before2, before2.length))
            } else {
                1
            }
            withInternalEdit { ic.deleteSurroundingText(delCount, 0) }
        }
        if (prefs.mode != KeyboardMode.SPLIT || isSentenceBufferOpen) {
            scheduleTopBarUpdate(35L)
        }
    }

    private fun deleteWordBeforeCursor(ic: InputConnection) {
        commitPendingBuffersRaw()
        numberRawBuffer.clear()
        lastFormattedNumber = ""
        val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) {
            idx--
        }
        while (idx > 0 && !before[idx - 1].isWhitespace()) {
            idx--
        }
        val deleteLen = (before.length - idx).coerceAtLeast(1)
        withInternalEdit { ic.deleteSurroundingText(deleteLen, 0) }
        scheduleTopBarUpdate(35L)
    }

    private fun handleEnterKey() {
        vibrateKey()
        val ic = currentInputConnection ?: return

        if (prefs.mode == KeyboardMode.SPLIT && isSentenceBufferOpen) {
            commitSentenceBufferSplit()
            return
        }
        if (prefs.mode == KeyboardMode.SPLIT) {
            resetSplitPhraseState(baselineFromCursor = false)
        }

        if (prefs.mode == KeyboardMode.WORD_GAME && isGameCommandOpen) {
            commitGameCommandBuffer()
            return
        }

        if (prefs.mode == KeyboardMode.WORD_GAME && gameLetterBuffer.isNotEmpty()) {
            val sol = WordGameRepository.parseAndSolve(
                gameLetterBuffer.toString(),
                prefs.getAllGameCategoryConfigs(),
                prefs.gameSeparator
            )
            if (sol != null) {
                ic.commitText(sol.formattedText, 1)
                gameLetterBuffer.clear()
                statusMessage = "🎯 حرف ${sol.letter}"
                updateTopBarAndSuggestions()
                return
            }
        }

        if (prefs.mode == KeyboardMode.UNSCRAMBLE && unscrambleBuffer.isNotEmpty()) {
            val top = UnscramblerEngine.solve(
                unscrambleBuffer.toString(),
                maxResults = 12,
                wordCountFilter = prefs.unscrambleWordCountFilter
            ).firstOrNull()
            if (top != null) {
                ic.commitText(top.text, 1)
                unscrambleBuffer.clear()
                statusMessage = "🧩 الحل: ${top.text}"
                updateTopBarAndSuggestions()
                return
            } else {
                commitPendingBuffersRaw()
            }
        }

        if (prefs.mode == KeyboardMode.CALCULATOR || currentPage == LayoutPage.NUMBERS) {
            val eval = evaluateBeforeCursor()
            if (eval != null && prefs.mode == KeyboardMode.CALCULATOR) {
                replaceExpressionWithResult(eval)
                return
            }
        }

        if (prefs.mode == KeyboardMode.CAPITALS && capitalComposingBuffer.isNotEmpty()) {
            val matches = CountryRepository.search(capitalComposingBuffer.toString())
            if (matches.isNotEmpty()) {
                val top = matches.first()
                ic.commitText(top.displayCapital, 1)
                capitalComposingBuffer.clear()
                statusMessage = "${top.country.flag} ${top.displayCountry} ← ${top.displayCapital}"
                updateTopBarAndSuggestions()
                return
            } else {
                commitPendingBuffersRaw()
            }
        }

        if (prefs.mode == KeyboardMode.QUESTIONS && questionBuffer.isNotEmpty()) {
            val qText = questionBuffer.toString()
            val trimmedQ = qText.trim()
            val localTop = QuestionRepository.solve(trimmedQ, maxResults = 1).firstOrNull()
            val onlineTop = onlineQuestionResults.firstOrNull()?.takeIf { lastOnlineQuery == trimmedQ }
            val top = if (preferOnlineForQuery == trimmedQ) {
                onlineTop ?: localTop
            } else {
                localTop ?: onlineTop
            }
            if (top != null) {
                val outAns = formatQuestionOut(top.entry.answer)
                withInternalEdit { ic.commitText(outAns, 1) }
                lastQuestionUndo = Pair(qText, outAns)
                questionBuffer.clear()
                onlineQuestionResults = emptyList()
                preferOnlineForQuery = ""
                statusMessage = "❓ $outAns"
                updateTopBarAndSuggestions()
                return
            } else if (trimmedQ.length >= 4 && (isOnlineQuestionSearching || lastOnlineQuery != trimmedQ)) {
                if (!isOnlineQuestionSearching) {
                    preferOnlineForQuery = trimmedQ
                    triggerOnlineQuestionSearch(trimmedQ, forTypedBuffer = true)
                }
                return
            } else {
                commitPendingBuffersRaw()
            }
        }

        if (prefs.mode == KeyboardMode.NORMAL && normalComposingBuffer.isNotEmpty()) {
            commitNormalBufferWithAutoCorrect(trailingText = "")
            updateTopBarAndSuggestions()
        }

        val info = currentInputEditorInfo
        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (actionId == EditorInfo.IME_ACTION_SEARCH ||
            actionId == EditorInfo.IME_ACTION_SEND ||
            actionId == EditorInfo.IME_ACTION_GO ||
            actionId == EditorInfo.IME_ACTION_DONE
        ) {
            ic.performEditorAction(actionId)
        } else {
            ic.commitText("\n", 1)
            resetSplitPhraseState(baselineFromCursor = false)
        }
    }

    private fun commitSentenceBufferSplit() {
        val ic = currentInputConnection ?: return
        val raw = sentenceBuffer.toString().trim()
        if (raw.isNotEmpty()) {
            val processed = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectSentence(raw) else raw
            val split = TextSplitter.splitText(processed, prefs.wordSpacingMode, prefs.splitPatternMode, prefs.splitWordCount)
            val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
            val prefix = if (beforeChar != null && !beforeChar.isWhitespace()) " " else ""
            ic.commitText(prefix + split, 1)
            statusMessage = "✅ تم تفكيك الجملة"
        }
        sentenceBuffer.clear()
        isSentenceBufferOpen = false
        updateTopBarAndSuggestions()
    }

    private fun commitGameCommandBuffer() {
        val ic = currentInputConnection ?: return
        val raw = gameCommandBuffer.toString().trim()
        if (raw.isNotEmpty()) {
            val sol = WordGameRepository.parseAndSolve(
                raw,
                prefs.getAllGameCategoryConfigs(),
                prefs.gameSeparator
            )
            if (sol != null) {
                ic.commitText(sol.formattedText, 1)
                statusMessage = "🎯 حرف ${sol.letter}"
                gameCommandBuffer.clear()
                isGameCommandOpen = false
            } else {
                statusMessage = "مثال: ولد مفكك وبنت و 2 جماد م"
            }
        } else {
            isGameCommandOpen = false
        }
        updateTopBarAndSuggestions()
    }

    private fun commitPendingBuffersRaw() {
        detachComposingBuffersAtCursor()
    }

    private fun refreshUnscrambleFromClipboard(force: Boolean) {
        val cm = clipboardManager ?: (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (clipText.isEmpty()) return
        if (!force && clipText == lastAutoSolvedClipboardText) return

        val solutions = UnscramblerEngine.solve(
            clipText,
            maxResults = 12,
            wordCountFilter = prefs.unscrambleWordCountFilter
        )
        lastAutoSolvedClipboardText = clipText
        clipboardAutoSolutions = solutions
        if (solutions.isNotEmpty()) {
            statusMessage = ""
        }
        if (::contextBarContent.isInitialized) {
            updateTopBarAndSuggestions()
        }
    }

    private fun solveUnscrambleClipboard() {
        val ic = currentInputConnection ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (clipText.isEmpty()) {
            statusMessage = "الحافظة فارغة"
            updateTopBarAndSuggestions()
            return
        }
        val solutions = UnscramblerEngine.solve(
            clipText,
            maxResults = 12,
            wordCountFilter = prefs.unscrambleWordCountFilter
        )
        lastAutoSolvedClipboardText = clipText
        clipboardAutoSolutions = solutions
        if (solutions.isNotEmpty()) {
            unscrambleBuffer.clear()
            ic.commitText(solutions.first().text, 1)
            statusMessage = "🧩 ${solutions.first().text}"
        } else {
            unscrambleBuffer.clear()
            unscrambleBuffer.append(clipText)
            ic.setComposingText(clipText, 1)
            statusMessage = "لم أجد حلاً في الحافظة"
        }
        updateTopBarAndSuggestions()
    }

    private fun pasteAndSplitClipboard() {
        val ic = currentInputConnection ?: return
        val clipText = getLatestClipboardText(forceRefresh = true)
        if (clipText.isEmpty()) {
            statusMessage = "الحافظة فارغة"
            updateTopBarAndSuggestions()
            return
        }
        val processed = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectSentence(clipText) else clipText
        val split = TextSplitter.splitText(processed, prefs.wordSpacingMode, prefs.splitPatternMode, prefs.splitWordCount)
        val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
        val prefix = if (beforeChar != null && !beforeChar.isWhitespace()) " " else ""
        ic.commitText(prefix + split, 1)
        statusMessage = "✅ تم لصق وتفكيك النص"
        updateTopBarAndSuggestions()
    }

    private fun refreshFlagsFromClipboard() {
        val clipText = getLatestClipboardText(forceRefresh = true)
        if (clipText.isEmpty()) return
        val flags = CountryRepository.extractFlagEmojis(clipText)
        clipboardFlagsSolution = if (flags.isNotEmpty()) {
            CountryRepository.formatFlagsSplitAndSolid(clipText, prefs.wordSpacingMode)
        } else {
            null
        }
        if (::contextBarContent.isInitialized && prefs.mode == KeyboardMode.FLAGS) {
            updateTopBarAndSuggestions()
        }
    }

    private fun solveFlagsFromClipboardNow() {
        val clipText = getLatestClipboardText(forceRefresh = true)
        val res = if (clipText.isNotEmpty()) {
            CountryRepository.formatFlagsSplitAndSolid(clipText, prefs.wordSpacingMode)
        } else {
            null
        }
        if (res != null && res.countries.isNotEmpty()) {
            withInternalEdit { currentInputConnection?.commitText(res.formattedText, 1) }
            lastFlagsUndo = res.formattedText
            clipboardFlagsSolution = null
            statusMessage = "🏳️ ${res.formattedText}"
        } else {
            clipboardFlagsSolution = null
        }
        updateTopBarAndSuggestions()
    }

    private fun selectFlagCountry(country: CountryEntry) {
        lastFlagsUndo = null
        flagSelectedCountries.add(country)
        if (flagSelectedCountries.size >= 2) {
            val c1 = flagSelectedCountries[0]
            val c2 = flagSelectedCountries[1]
            val formatted = "${TextSplitter.splitText(c1.nameAr, prefs.wordSpacingMode)} ${c2.nameAr}"
            withInternalEdit { currentInputConnection?.commitText(formatted, 1) }
            lastFlagsUndo = formatted
            flagSelectedCountries.clear()
            statusMessage = "🏳️ ${c1.flag}${c2.flag} ← $formatted"
        } else {
            statusMessage = ""
        }
        updateTopBarAndSuggestions()
    }

    private fun refreshEmojisFromClipboard() {
        val clipText = getLatestClipboardText(forceRefresh = true)
        if (clipText.isEmpty()) return
        val emojis = EmojiRepository.extractEmojis(clipText)
        clipboardEmojisSolution = if (emojis.isNotEmpty()) {
            EmojiRepository.formatEmojisSplitAndSolid(clipText, prefs.wordSpacingMode)
        } else {
            null
        }
        if (::contextBarContent.isInitialized && prefs.mode == KeyboardMode.EMOJIS) {
            updateTopBarAndSuggestions()
        }
    }

    private fun solveEmojisFromClipboardNow() {
        val clipText = getLatestClipboardText(forceRefresh = true)
        val res = if (clipText.isNotEmpty()) {
            EmojiRepository.formatEmojisSplitAndSolid(clipText, prefs.wordSpacingMode)
        } else {
            null
        }
        if (res != null && res.entries.isNotEmpty()) {
            withInternalEdit { currentInputConnection?.commitText(res.formattedText, 1) }
            lastEmojisUndo = res.formattedText
            clipboardEmojisSolution = null
            statusMessage = "😀 ${res.formattedText}"
        } else {
            clipboardEmojisSolution = null
        }
        updateTopBarAndSuggestions()
    }

    private fun selectEmojiEntry(entry: EmojiEntry) {
        lastEmojisUndo = null
        emojiSelectedEntries.add(entry)
        if (emojiSelectedEntries.size >= 2) {
            val e1 = emojiSelectedEntries[0]
            val e2 = emojiSelectedEntries[1]
            val sep = if (prefs.wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "
            val formatted = "${TextSplitter.splitText(e1.nameAr, prefs.wordSpacingMode)}$sep${e2.nameAr}"
            withInternalEdit { currentInputConnection?.commitText(formatted, 1) }
            lastEmojisUndo = formatted
            emojiSelectedEntries.clear()
            statusMessage = "😀 ${e1.emoji}${e2.emoji} ← $formatted"
        } else {
            statusMessage = ""
        }
        updateTopBarAndSuggestions()
    }

    private fun getLatestClipboardText(forceRefresh: Boolean = false): String {
        if (!forceRefresh && cachedClipboardText.isNotEmpty()) {
            return cachedClipboardText
        }
        val cm = clipboardManager ?: (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        val live = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (live.isNotEmpty()) {
            cachedClipboardText = live
            return live
        }
        val fallback = prefs.getClipboardHistory().firstOrNull().orEmpty()
        if (fallback.isNotEmpty()) {
            cachedClipboardText = fallback
        }
        return fallback
    }

    private fun addCopiedClipboardChipIfAny(accentHex: String = "#334155") {
        val clip = getLatestClipboardText()
        if (clip.isEmpty()) return
        val preview = if (clip.length > 26) clip.take(26) + "…" else clip
        contextBarContent.addView(createActionChip("📋 $preview", accentHex) {
            vibrateKey()
            val ic = currentInputConnection ?: return@createActionChip
            detachComposingBuffersAtCursor()
            when (prefs.mode) {
                KeyboardMode.SPLIT -> {
                    val processed = if (prefs.autoCorrectEnabled) AutoCorrector.autoCorrectSentence(clip) else clip
                    val split = TextSplitter.splitText(processed, prefs.wordSpacingMode, prefs.splitPatternMode, prefs.splitWordCount)
                    val beforeChar = ic.getTextBeforeCursor(1, 0)?.firstOrNull()
                    val prefix = if (beforeChar != null && !beforeChar.isWhitespace()) " " else ""
                    withInternalEdit { ic.commitText(prefix + split, 1) }
                }
                KeyboardMode.CAPITALS -> {
                    val cap = CountryRepository.search(clip).firstOrNull()?.displayCapital
                    withInternalEdit { ic.commitText(cap ?: clip, 1) }
                }
                KeyboardMode.WORD_GAME -> {
                    val sol = WordGameRepository.parseAndSolve(clip, prefs.getAllGameCategoryConfigs(), prefs.gameSeparator)
                    withInternalEdit { ic.commitText(sol?.formattedText ?: clip, 1) }
                }
                KeyboardMode.UNSCRAMBLE -> {
                    refreshUnscrambleFromClipboard(force = true)
                    if (clipboardAutoSolutions.isEmpty()) {
                        withInternalEdit { ic.commitText(clip, 1) }
                    }
                }
                KeyboardMode.FLAGS -> {
                    val res = CountryRepository.formatFlagsSplitAndSolid(clip, prefs.wordSpacingMode)
                    withInternalEdit { ic.commitText(res?.formattedText ?: clip, 1) }
                }
                KeyboardMode.EMOJIS -> {
                    val res = EmojiRepository.formatEmojisSplitAndSolid(clip, prefs.wordSpacingMode)
                    withInternalEdit { ic.commitText(res?.formattedText ?: clip, 1) }
                }
                KeyboardMode.QUESTIONS -> {
                    val qSol = QuestionRepository.solve(clip, maxResults = 1).firstOrNull()
                    val out = qSol?.let { formatQuestionOut(it.entry.answer) } ?: clip
                    withInternalEdit { ic.commitText(out, 1) }
                }
                KeyboardMode.CALCULATOR,
                KeyboardMode.NORMAL -> {
                    val math = MathEvaluator.evaluateTrailingExpression(clip)
                    withInternalEdit { ic.commitText(math?.formattedResult ?: clip, 1) }
                }
            }
            updateTopBarAndSuggestions()
        })
    }

    private fun formatQuestionOut(rawAnswer: String): String {
        return QuestionRepository.formatAnswer(rawAnswer, prefs.questionAnswerSplit, prefs.wordSpacingMode)
    }

    private fun triggerOnlineQuestionSearch(
        query: String,
        forTypedBuffer: Boolean,
        bypassCache: Boolean = false,
        autoCommitOnVoiceResult: Boolean = false
    ) {
        val clean = query.trim()
        if (clean.length < 4) return
        if (!bypassCache && lastOnlineQuery == clean && (onlineQuestionResults.isNotEmpty() || isOnlineQuestionSearching)) {
            return
        }
        val seq = ++onlineSearchSeq
        lastOnlineQuery = clean
        isOnlineQuestionSearching = true
        if (::contextBarContent.isInitialized && prefs.mode == KeyboardMode.QUESTIONS) {
            updateTopBarAndSuggestions()
        }
        searchExecutor.execute {
            val online = OnlineQuestionSearch.searchOnline(clean, maxResults = 3, bypassCache = bypassCache).mapIndexed { idx, oa ->
                QuestionMatch(
                    entry = QuestionEntry(
                        question = clean,
                        answer = oa.answer,
                        category = oa.source
                    ),
                    score = 700 - idx * 50
                )
            }
            mainHandler.post {
                if (seq != onlineSearchSeq) return@post
                isOnlineQuestionSearching = false
                if (autoCommitOnVoiceResult && forTypedBuffer &&
                    prefs.mode == KeyboardMode.QUESTIONS &&
                    questionBuffer.toString().trim() == clean
                ) {
                    if (online.isNotEmpty()) {
                        val outAns = formatQuestionOut(online.first().entry.answer)
                        withInternalEdit { currentInputConnection?.commitText(outAns, 1) }
                        lastQuestionUndo = Pair(clean, outAns)
                        questionBuffer.clear()
                        onlineQuestionResults = emptyList()
                        preferOnlineForQuery = ""
                        statusMessage = "❓ $outAns"
                    } else {
                        onlineQuestionResults = emptyList()
                        statusMessage = "لم أجد إجابة لـ: $clean"
                    }
                } else if (forTypedBuffer) {
                    onlineQuestionResults = online
                } else if (clean == lastCopiedQuestionClip && clean != dismissedQuestionClip) {
                    clipboardQuestionMatches = online
                } else {
                    onlineQuestionResults = online
                }
                if (::contextBarContent.isInitialized && prefs.mode == KeyboardMode.QUESTIONS) {
                    updateTopBarAndSuggestions()
                }
            }
        }
    }

    private fun refreshQuestionFromClipboard(force: Boolean) {
        val cm = clipboardManager ?: (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (clipText.isEmpty()) return

        if (clipText != lastCopiedQuestionClip) {
            lastCopiedQuestionClip = clipText
            if (clipText != dismissedQuestionClip) {
                dismissedQuestionClip = null
            }
        }
        if (!force && clipText == dismissedQuestionClip) {
            clipboardQuestionMatches = emptyList()
            return
        }

        val solved = QuestionRepository.solve(clipText, maxResults = 4)
        val isLikelyQuestion = clipText.contains('؟') ||
            clipText.contains('?') ||
            clipText.split(Regex("\\s+")).count { it.isNotBlank() } >= 2
        clipboardQuestionMatches = when {
            prefs.mode == KeyboardMode.QUESTIONS -> solved
            isLikelyQuestion && solved.isNotEmpty() && solved.first().score >= 600 -> solved
            else -> emptyList()
        }
        if (prefs.mode == KeyboardMode.QUESTIONS && solved.isEmpty() && isLikelyQuestion) {
            triggerOnlineQuestionSearch(clipText, forTypedBuffer = false)
            return
        }
        if (::contextBarContent.isInitialized && prefs.mode == KeyboardMode.QUESTIONS) {
            updateTopBarAndSuggestions()
        }
    }

    private fun scheduleTopBarUpdate(delayMs: Long = 35L) {
        pendingTopBarRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            pendingTopBarRunnable = null
            if (::contextBarContent.isInitialized) {
                updateTopBarAndSuggestions()
            }
        }
        pendingTopBarRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun updateTopBarAndSuggestions() {
        pendingTopBarRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingTopBarRunnable = null
        val p = palette()
        val mode = prefs.mode
        val chromeSig = "${prefs.theme}|${prefs.showKeyBorders}|$mode|$isSettingsPanelOpen|$currentPage|$isClipboardPanelOpen|${voiceController.isListening}"
        if (chromeSig != lastTopChromeSignature) {
            lastTopChromeSignature = chromeSig
            val modeShort = when (mode) {
                KeyboardMode.SPLIT -> "⚙️ تفكيك"
                KeyboardMode.CAPITALS -> "⚙️ عواصم"
                KeyboardMode.WORD_GAME -> "⚙️ أوتوبيس"
                KeyboardMode.UNSCRAMBLE -> "⚙️ مبعثرة"
                KeyboardMode.FLAGS -> "⚙️ أعلام"
                KeyboardMode.EMOJIS -> "⚙️ إيموجي"
                KeyboardMode.QUESTIONS -> "⚙️ أسئلة"
                KeyboardMode.CALCULATOR -> "⚙️ حاسبة"
                KeyboardMode.NORMAL -> "⚙️ عادي"
            }
            val modeColor = when {
                isSettingsPanelOpen -> "#334155"
                prefs.theme == KeyboardTheme.NEON_CYAN -> "#16181C"
                mode == KeyboardMode.SPLIT -> "#0D9488"
                mode == KeyboardMode.CAPITALS -> "#B45309"
                mode == KeyboardMode.WORD_GAME -> "#7C3AED"
                mode == KeyboardMode.UNSCRAMBLE -> "#059669"
                mode == KeyboardMode.FLAGS -> "#0F766E"
                mode == KeyboardMode.EMOJIS -> "#BE185D"
                mode == KeyboardMode.QUESTIONS -> "#4F46E5"
                mode == KeyboardMode.CALCULATOR -> "#0284C7"
                else -> "#2563EB"
            }
            val modeStroke = if (prefs.theme == KeyboardTheme.NEON_CYAN || isSettingsPanelOpen) "#22D3EE" else null
            settingsToggleBtn.text = modeShort
            settingsToggleBtn.setTextColor(if (prefs.theme == KeyboardTheme.NEON_CYAN) Color.parseColor("#22D3EE") else Color.WHITE)
            settingsToggleBtn.background = keyDrawable(modeColor, cornerDp = 18, strokeHex = modeStroke)

            quickLangTopBtn.text = if (currentPage == LayoutPage.ENGLISH) "ع" else "En"
            quickLangTopBtn.setTextColor(Color.parseColor(p.fnTextColor))
            quickLangTopBtn.background = keyDrawable(p.fnKeyBg, cornerDp = 18, strokeHex = p.keyStroke)

            clipboardTopBtn.setTextColor(Color.parseColor(p.fnTextColor))
            clipboardTopBtn.background = keyDrawable(
                if (isClipboardPanelOpen) "#0284C7" else p.fnKeyBg,
                cornerDp = 18,
                strokeHex = if (isClipboardPanelOpen) "#38BDF8" else p.keyStroke
            )

            if (voiceController.isListening) {
                voiceBtn.text = "⏹"
                voiceBtn.setTextColor(Color.WHITE)
                voiceBtn.background = keyDrawable("#DC2626", cornerDp = 18)
            } else {
                voiceBtn.text = "🎤"
                voiceBtn.setTextColor(Color.parseColor(p.fnTextColor))
                voiceBtn.background = keyDrawable(p.fnKeyBg, cornerDp = 18, strokeHex = p.keyStroke)
            }
        }

        contextBarContent.removeAllViews()

        if (voiceController.isListening) {
            contextBarContent.addView(createInfoLabel(statusMessage.ifEmpty { "🎙️ جاري الاستماع..." }, "#F87171"))
            return
        }

        // Always show live inline math evaluation whenever user is on Number Pad or Calculator mode!
        val liveMath = if (currentPage == LayoutPage.NUMBERS || mode == KeyboardMode.CALCULATOR) {
            evaluateBeforeCursor()
        } else {
            null
        }
        val useThreeSlotStrip = mode == KeyboardMode.NORMAL &&
            currentPage != LayoutPage.NUMBERS &&
            liveMath == null &&
            statusMessage != "اضغط هنا لتفعيل إذن الميكروفون"
        if (useThreeSlotStrip) {
            contextScrollView.background = null
            contextScrollView.setPadding(dp(2), 0, dp(2), 0)
            contextBarContent.layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(36)
            )
        } else {
            contextScrollView.background = keyDrawable(p.topStripBg, cornerDp = 18, strokeHex = p.keyStroke)
            contextScrollView.setPadding(dp(8), dp(2), dp(8), dp(2))
            contextBarContent.layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(36)
            )
        }

        // Number Pad & Calculator: direct mode selector ([عادي] [عكس] [عكس صريح] [خانتين .] [تدبيل ×2/×3/×4/×N]), no word suggestions
        if (currentPage == LayoutPage.NUMBERS || mode == KeyboardMode.CALCULATOR) {
            val numModes = listOf(
                NumberTransformMode.NONE,
                NumberTransformMode.REVERSE_ONLY,
                NumberTransformMode.SOLID_PLUS_REVERSE,
                NumberTransformMode.PAIR_DOTS,
                NumberTransformMode.REPEAT_2,
                NumberTransformMode.REPEAT_3,
                NumberTransformMode.REPEAT_4,
                NumberTransformMode.REPEAT_CUSTOM
            )
            for (nm in numModes) {
                val active = prefs.numberTransformMode == nm
                val bg = if (active) "#0F766E" else "#2A2C30"
                val label = if (nm == NumberTransformMode.REPEAT_CUSTOM) {
                    "تدبيل ×${prefs.numberRepeatCount}"
                } else {
                    nm.labelAr
                }
                contextBarContent.addView(createActionChip(label, bg) {
                    vibrateKey()
                    prefs.numberTransformMode = nm
                    numberRawBuffer.clear()
                    lastFormattedNumber = ""
                    statusMessage = ""
                    updateTopBarAndSuggestions()
                })
                if (nm == NumberTransformMode.REPEAT_CUSTOM && active) {
                    contextBarContent.addView(createActionChip("−", "#334155") {
                        vibrateKey()
                        if (prefs.numberRepeatCount > 2) {
                            prefs.numberRepeatCount -= 1
                        }
                        numberRawBuffer.clear()
                        lastFormattedNumber = ""
                        updateTopBarAndSuggestions()
                    })
                    contextBarContent.addView(createActionChip("+", "#334155") {
                        vibrateKey()
                        if (prefs.numberRepeatCount < 20) {
                            prefs.numberRepeatCount += 1
                        }
                        numberRawBuffer.clear()
                        lastFormattedNumber = ""
                        updateTopBarAndSuggestions()
                    })
                }
            }

            if (liveMath != null) {
                contextBarContent.addView(createActionChip("🧮 ${liveMath.formattedResult}", "#0284C7") {
                    vibrateKey()
                    replaceExpressionWithResult(liveMath)
                })
            }
            return
        }

        if (liveMath != null) {
            contextBarContent.addView(createActionChip("🧮 حوّل لـ ${liveMath.formattedResult}", "#0284C7") {
                vibrateKey()
                replaceExpressionWithResult(liveMath)
            })
            contextBarContent.addView(createActionChip("= ${liveMath.formattedResult}", "#334155") {
                vibrateKey()
                currentInputConnection?.commitText(" = ${liveMath.formattedResult}", 1)
                updateTopBarAndSuggestions()
            })
        }

        val calcUndo = lastCalcUndo
        if (calcUndo != null && liveMath == null) {
            contextBarContent.addView(createActionChip("↩ ${calcUndo.first}", "#475569") {
                vibrateKey()
                val ic = currentInputConnection
                if (ic != null) {
                    val before = ic.getTextBeforeCursor(calcUndo.second.length, 0)?.toString()
                    if (before == calcUndo.second) {
                        ic.deleteSurroundingText(calcUndo.second.length, 0)
                        ic.commitText(calcUndo.first, 1)
                    }
                }
                lastCalcUndo = null
                statusMessage = ""
                updateTopBarAndSuggestions()
            })
        }

        when (mode) {
            KeyboardMode.SPLIT -> {
                if (isSentenceBufferOpen) {
                    val bufStr = sentenceBuffer.toString()
                    contextBarContent.addView(createActionChip("✅ فكك (${prefs.splitPatternMode.displayLabel(prefs.splitWordCount)})", "#0D9488") {
                        vibrateKey()
                        commitSentenceBufferSplit()
                    })
                    contextBarContent.addView(createActionChip("🔀 نمط", "#334155") {
                        vibrateKey()
                        val vals = SplitPatternMode.values()
                        prefs.splitPatternMode = vals[(vals.indexOf(prefs.splitPatternMode) + 1) % vals.size]
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    })
                    if (prefs.splitPatternMode.usesWordCount) {
                        contextBarContent.addView(createActionChip("−", "#334155") {
                            vibrateKey()
                            if (prefs.splitWordCount > 1) {
                                prefs.splitWordCount -= 1
                                rebuildSettingsPanel()
                                updateTopBarAndSuggestions()
                            }
                        })
                        contextBarContent.addView(createActionChip("+", "#334155") {
                            vibrateKey()
                            if (prefs.splitWordCount < 10) {
                                prefs.splitWordCount += 1
                                rebuildSettingsPanel()
                                updateTopBarAndSuggestions()
                            }
                        })
                    }
                    contextBarContent.addView(createActionChip("✕", "#475569") {
                        vibrateKey()
                        isSentenceBufferOpen = false
                        sentenceBuffer.clear()
                        updateTopBarAndSuggestions()
                    })
                    if (bufStr.isNotEmpty() && bufStr.last().isWhitespace()) {
                        val nextWords = AutoCorrector.predictNextWords(bufStr, preferEnglish = (currentPage == LayoutPage.ENGLISH), maxSuggestions = 4)
                        for (nw in nextWords) {
                            contextBarContent.addView(createActionChip(nw, "#383A3E") {
                                vibrateKey()
                                val prevToken = bufStr.trimEnd().split(Regex("\\s+")).lastOrNull()
                                AutoCorrector.recordBigram(prevToken, nw)
                                sentenceBuffer.append("$nw ")
                                updateTopBarAndSuggestions()
                            })
                        }
                    } else if (bufStr.isNotEmpty()) {
                        val curToken = bufStr.split(Regex("\\s+")).lastOrNull().orEmpty()
                        if (curToken.isNotEmpty()) {
                            AutoCorrector.suggest(curToken).suggestions.take(3).forEach { sug ->
                                contextBarContent.addView(createActionChip(sug, "#383A3E") {
                                    vibrateKey()
                                    sentenceBuffer.delete(sentenceBuffer.length - curToken.length, sentenceBuffer.length)
                                    sentenceBuffer.append("$sug ")
                                    updateTopBarAndSuggestions()
                                })
                            }
                        }
                    }
                    if (bufStr.isNotEmpty()) {
                        contextBarContent.addView(createInfoLabel(bufStr, "#E2E8F0"))
                    } else {
                        addCopiedClipboardChipIfAny("#334155")
                    }
                } else if (liveMath == null) {
                    for (sp in SplitPatternMode.values()) {
                        val active = prefs.splitPatternMode == sp
                        val bg = if (active) "#0D9488" else "#2A2C30"
                        val label = if (active) sp.displayLabel(prefs.splitWordCount) else sp.labelAr
                        contextBarContent.addView(createActionChip(label, bg) {
                            vibrateKey()
                            prefs.splitPatternMode = sp
                            resetSplitPhraseState(baselineFromCursor = true)
                            rebuildSettingsPanel()
                            updateTopBarAndSuggestions()
                        })
                        if (active && sp.usesWordCount) {
                            contextBarContent.addView(createActionChip("−", "#334155") {
                                vibrateKey()
                                if (prefs.splitWordCount > 1) {
                                    prefs.splitWordCount -= 1
                                    resetSplitPhraseState(baselineFromCursor = true)
                                    rebuildSettingsPanel()
                                    updateTopBarAndSuggestions()
                                }
                            })
                            contextBarContent.addView(createActionChip("+", "#334155") {
                                vibrateKey()
                                if (prefs.splitWordCount < 10) {
                                    prefs.splitWordCount += 1
                                    resetSplitPhraseState(baselineFromCursor = true)
                                    rebuildSettingsPanel()
                                    updateTopBarAndSuggestions()
                                }
                            })
                        }
                    }
                    if (prefs.splitPatternMode != SplitPatternMode.ALL_SPLIT) {
                        contextBarContent.addView(createActionChip("🔄 عبارة", "#334155") {
                            vibrateKey()
                            resetSplitPhraseState(baselineFromCursor = true)
                            updateTopBarAndSuggestions()
                        })
                    }
                    contextBarContent.addView(createActionChip("📝 جملة", "#0F766E") {
                        vibrateKey()
                        isSentenceBufferOpen = true
                        isSettingsPanelOpen = false
                        renderBodyVisibility()
                        updateTopBarAndSuggestions()
                    })
                    addCopiedClipboardChipIfAny("#334155")
                }
            }
            KeyboardMode.CAPITALS -> {
                val query = capitalComposingBuffer.toString()
                if (query.isNotEmpty()) {
                    val matches = CountryRepository.search(query).take(8)
                    for (match in matches) {
                        val label = "${match.country.flag} ${match.displayCountry} ← ${match.displayCapital}"
                        contextBarContent.addView(createActionChip(label, "#92400E") {
                            vibrateKey()
                            currentInputConnection?.commitText(match.displayCapital, 1)
                            lastCapitalUndo = Pair(query, match.displayCapital)
                            capitalComposingBuffer.clear()
                            statusMessage = label
                            updateTopBarAndSuggestions()
                        })
                    }
                } else {
                    val undo = lastCapitalUndo
                    if (undo != null) {
                        contextBarContent.addView(createActionChip("↩ تراجع (${undo.first})", "#475569") {
                            vibrateKey()
                            val ic = currentInputConnection
                            if (ic != null) {
                                val before = ic.getTextBeforeCursor(undo.second.length, 0)?.toString()
                                if (before == undo.second) {
                                    ic.deleteSurroundingText(undo.second.length, 0)
                                    capitalComposingBuffer.clear()
                                    capitalComposingBuffer.append(undo.first)
                                    ic.setComposingText(undo.first, 1)
                                }
                            }
                            lastCapitalUndo = null
                            statusMessage = ""
                            updateTopBarAndSuggestions()
                        })
                    }
                    if (liveMath == null) {
                        addCopiedClipboardChipIfAny("#92400E")
                    }
                }
            }
            KeyboardMode.WORD_GAME -> {
                if (isGameCommandOpen) {
                    val typed = gameCommandBuffer.toString()
                    val previewSol = WordGameRepository.parseAndSolve(
                        typed,
                        prefs.getAllGameCategoryConfigs(),
                        prefs.gameSeparator
                    )
                    if (previewSol != null) {
                        contextBarContent.addView(createActionChip("✅ ${previewSol.formattedText}", "#6D28D9") {
                            vibrateKey()
                            commitGameCommandBuffer()
                        })
                    }
                    contextBarContent.addView(createActionChip("✕", "#475569") {
                        vibrateKey()
                        isGameCommandOpen = false
                        gameCommandBuffer.clear()
                        updateTopBarAndSuggestions()
                    })
                    if (typed.isNotEmpty()) {
                        contextBarContent.addView(createInfoLabel(typed, "#E2E8F0"))
                    } else {
                        addCopiedClipboardChipIfAny("#6D28D9")
                    }
                } else if (gameLetterBuffer.isNotEmpty()) {
                    val sol = WordGameRepository.parseAndSolve(
                        gameLetterBuffer.toString(),
                        prefs.getAllGameCategoryConfigs(),
                        prefs.gameSeparator
                    )
                    if (sol != null) {
                        contextBarContent.addView(createActionChip("✅ ${sol.formattedText}", "#6D28D9") {
                            vibrateKey()
                            currentInputConnection?.commitText(sol.formattedText, 1)
                            gameLetterBuffer.clear()
                            statusMessage = "🎯 حرف ${sol.letter}"
                            updateTopBarAndSuggestions()
                        })
                    }
                } else {
                    contextBarContent.addView(createActionChip("✍️ طلب حر", "#7C3AED") {
                        vibrateKey()
                        isGameCommandOpen = true
                        isSettingsPanelOpen = false
                        renderBodyVisibility()
                        updateTopBarAndSuggestions()
                    })
                    contextBarContent.addView(
                        createActionChip(
                            if (prefs.wordGameAutoInsert) "⚡ إدراج تلقائي" else "👆 بالضغط",
                            if (prefs.wordGameAutoInsert) "#0D9488" else "#334155"
                        ) {
                            vibrateKey()
                            prefs.wordGameAutoInsert = !prefs.wordGameAutoInsert
                            updateTopBarAndSuggestions()
                        }
                    )
                    addCopiedClipboardChipIfAny("#6D28D9")
                }
            }
            KeyboardMode.UNSCRAMBLE -> {
                val filter = prefs.unscrambleWordCountFilter
                val nextFilter = when (filter) {
                    UnscrambleWordCountFilter.ANY -> UnscrambleWordCountFilter.ONE
                    UnscrambleWordCountFilter.ONE -> UnscrambleWordCountFilter.TWO
                    UnscrambleWordCountFilter.TWO -> UnscrambleWordCountFilter.THREE
                    UnscrambleWordCountFilter.THREE -> UnscrambleWordCountFilter.ANY
                }
                contextBarContent.addView(createActionChip("🔢 ${filter.labelAr}", "#047857") {
                    vibrateKey()
                    prefs.unscrambleWordCountFilter = nextFilter
                    refreshUnscrambleFromClipboard(force = true)
                    updateTopBarAndSuggestions()
                })

                val query = unscrambleBuffer.toString()
                if (query.isNotEmpty()) {
                    val solutions = UnscramblerEngine.solve(
                        query,
                        maxResults = 12,
                        wordCountFilter = filter
                    )
                    for (sol in solutions) {
                        contextBarContent.addView(createActionChip("✅ ${sol.text}", "#059669") {
                            vibrateKey()
                            currentInputConnection?.commitText(sol.text, 1)
                            unscrambleBuffer.clear()
                            clipboardAutoSolutions = emptyList()
                            statusMessage = "🧩 ${sol.text}"
                            updateTopBarAndSuggestions()
                        })
                    }
                } else if (clipboardAutoSolutions.isNotEmpty()) {
                    for (sol in clipboardAutoSolutions) {
                        contextBarContent.addView(createActionChip("📋 ${sol.text}", "#059669") {
                            vibrateKey()
                            currentInputConnection?.commitText(sol.text, 1)
                            clipboardAutoSolutions = emptyList()
                            statusMessage = "🧩 ${sol.text}"
                            updateTopBarAndSuggestions()
                        })
                    }
                    contextBarContent.addView(createActionChip("✕", "#475569") {
                        vibrateKey()
                        clipboardAutoSolutions = emptyList()
                        updateTopBarAndSuggestions()
                    })
                } else {
                    addCopiedClipboardChipIfAny("#059669")
                }
            }
            KeyboardMode.FLAGS -> {
                val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                val trailingSpanLen = CountryRepository.trailingFlagsLength(before)
                val trailingText = if (trailingSpanLen > 0) before.takeLast(trailingSpanLen) else ""
                val inlineFlags = if (trailingText.isNotEmpty()) CountryRepository.extractFlagEmojis(trailingText) else emptyList()
                val inlineRes = if (inlineFlags.isNotEmpty()) CountryRepository.formatFlagsSplitAndSolid(trailingText, prefs.wordSpacingMode) else null
                if (inlineRes != null && inlineRes.countries.isNotEmpty()) {
                    val flagSeq = inlineFlags.joinToString("")
                    contextBarContent.addView(createActionChip("🏳️ حوّل لـ ${inlineRes.formattedText}", "#0F766E") {
                        vibrateKey()
                        val ic = currentInputConnection
                        if (ic != null && trailingSpanLen > 0 && before.endsWith(trailingText)) {
                            withInternalEdit {
                                ic.deleteSurroundingText(trailingSpanLen, 0)
                                ic.commitText(inlineRes.formattedText, 1)
                            }
                            lastFlagsUndo = inlineRes.formattedText
                            statusMessage = "🏳️ $flagSeq ← ${inlineRes.formattedText}"
                            updateTopBarAndSuggestions()
                        }
                    })
                }

                val clipRes = clipboardFlagsSolution
                val solveLabel = if (clipRes != null && clipRes.countries.isNotEmpty()) {
                    "📋 حل الحافظة ← ${clipRes.formattedText}"
                } else {
                    "📋 حل الحافظة"
                }
                contextBarContent.addView(createActionChip(solveLabel, "#059669") {
                    vibrateKey()
                    solveFlagsFromClipboardNow()
                })

                val undoTxt = lastFlagsUndo
                if (undoTxt != null) {
                    contextBarContent.addView(createActionChip("↩ تراجع", "#475569") {
                        vibrateKey()
                        val ic = currentInputConnection
                        if (ic != null) {
                            val tail = ic.getTextBeforeCursor(undoTxt.length, 0)?.toString()
                            if (tail == undoTxt) {
                                withInternalEdit { ic.deleteSurroundingText(undoTxt.length, 0) }
                            }
                        }
                        lastFlagsUndo = null
                        statusMessage = ""
                        updateTopBarAndSuggestions()
                    })
                }
            }
            KeyboardMode.EMOJIS -> {
                val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                val trailingSpanLen = EmojiRepository.trailingEmojisLength(before)
                val trailingText = if (trailingSpanLen > 0) before.takeLast(trailingSpanLen) else ""
                val inlineEmojis = if (trailingText.isNotEmpty()) EmojiRepository.extractEmojis(trailingText) else emptyList()
                val inlineRes = if (inlineEmojis.isNotEmpty()) EmojiRepository.formatEmojisSplitAndSolid(trailingText, prefs.wordSpacingMode) else null
                if (inlineRes != null && inlineRes.entries.isNotEmpty()) {
                    val iconSeq = inlineEmojis.joinToString("")
                    contextBarContent.addView(createActionChip("😀 حوّل لـ ${inlineRes.formattedText}", "#BE185D") {
                        vibrateKey()
                        val ic = currentInputConnection
                        if (ic != null && trailingSpanLen > 0 && before.endsWith(trailingText)) {
                            withInternalEdit {
                                ic.deleteSurroundingText(trailingSpanLen, 0)
                                ic.commitText(inlineRes.formattedText, 1)
                            }
                            lastEmojisUndo = inlineRes.formattedText
                            statusMessage = "😀 $iconSeq ← ${inlineRes.formattedText}"
                            updateTopBarAndSuggestions()
                        }
                    })
                }

                val clipRes = clipboardEmojisSolution
                val solveLabel = if (clipRes != null && clipRes.entries.isNotEmpty()) {
                    "📋 حل الحافظة ← ${clipRes.formattedText}"
                } else {
                    "📋 حل الحافظة"
                }
                contextBarContent.addView(createActionChip(solveLabel, "#059669") {
                    vibrateKey()
                    solveEmojisFromClipboardNow()
                })

                val undoTxt = lastEmojisUndo
                if (undoTxt != null) {
                    contextBarContent.addView(createActionChip("↩ تراجع", "#475569") {
                        vibrateKey()
                        val ic = currentInputConnection
                        if (ic != null) {
                            val tail = ic.getTextBeforeCursor(undoTxt.length, 0)?.toString()
                            if (tail == undoTxt) {
                                withInternalEdit { ic.deleteSurroundingText(undoTxt.length, 0) }
                            }
                        }
                        lastEmojisUndo = null
                        statusMessage = ""
                        updateTopBarAndSuggestions()
                    })
                }
            }
            KeyboardMode.QUESTIONS -> {
                val query = questionBuffer.toString()
                if (query.isNotEmpty()) {
                    val trimmedQ = query.trim()
                    val localMatches = QuestionRepository.solve(trimmedQ, maxResults = 5)
                    val activeOnline = if (lastOnlineQuery == trimmedQ) onlineQuestionResults else emptyList()
                    val matches = when {
                        preferOnlineForQuery == trimmedQ && activeOnline.isNotEmpty() ->
                            (activeOnline + localMatches).distinctBy { CountryRepository.normalizeArabic(it.entry.answer) }
                        localMatches.isNotEmpty() -> localMatches
                        else -> activeOnline
                    }

                    if (localMatches.isEmpty() && activeOnline.isEmpty() && trimmedQ.length >= 6 && lastOnlineQuery != trimmedQ) {
                        onlineSearchRunnable?.let { mainHandler.removeCallbacks(it) }
                        val run = Runnable { triggerOnlineQuestionSearch(trimmedQ, forTypedBuffer = true) }
                        onlineSearchRunnable = run
                        mainHandler.postDelayed(run, 420L)
                    }

                    for ((idx, m) in matches.withIndex()) {
                        val formatted = formatQuestionOut(m.entry.answer)
                        val bg = if (idx == 0) "#059669" else "#334155"
                        contextBarContent.addView(createActionChip("✅ $formatted", bg) {
                            vibrateKey()
                            withInternalEdit { currentInputConnection?.commitText(formatted, 1) }
                            lastQuestionUndo = Pair(query, formatted)
                            questionBuffer.clear()
                            onlineQuestionResults = emptyList()
                            preferOnlineForQuery = ""
                            statusMessage = "❓ $formatted"
                            updateTopBarAndSuggestions()
                        })
                    }
                    if (isOnlineQuestionSearching) {
                        contextBarContent.addView(createActionChip("🌐 ...", "#334155") {})
                    } else if (localMatches.isNotEmpty() || trimmedQ.length >= 4) {
                        contextBarContent.addView(createActionChip("🌐", "#334155") {
                            vibrateKey()
                            preferOnlineForQuery = trimmedQ
                            lastOnlineQuery = ""
                            triggerOnlineQuestionSearch(trimmedQ, forTypedBuffer = true, bypassCache = true)
                        })
                    }
                    contextBarContent.addView(createActionChip("صريح", if (!prefs.questionAnswerSplit) "#4F46E5" else "#2A2C30") {
                        vibrateKey()
                        prefs.questionAnswerSplit = false
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    })
                    contextBarContent.addView(createActionChip("مفكك", if (prefs.questionAnswerSplit) "#0D9488" else "#2A2C30") {
                        vibrateKey()
                        prefs.questionAnswerSplit = true
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    })
                    contextBarContent.addView(createActionChip("✕", "#475569") {
                        vibrateKey()
                        onlineSearchRunnable?.let { mainHandler.removeCallbacks(it) }
                        currentInputConnection?.commitText("", 1)
                        questionBuffer.clear()
                        onlineQuestionResults = emptyList()
                        preferOnlineForQuery = ""
                        updateTopBarAndSuggestions()
                    })
                } else {
                    val before = currentInputConnection?.getTextBeforeCursor(160, 0)?.toString()?.trim().orEmpty()
                    val inlineMatch = if (before.length >= 4) QuestionRepository.solve(before, maxResults = 1).firstOrNull() else null
                    val inlineOnline = if (before.length >= 4 && lastOnlineQuery == before) onlineQuestionResults else emptyList()

                    if (clipboardQuestionMatches.isNotEmpty()) {
                        for ((idx, m) in clipboardQuestionMatches.take(3).withIndex()) {
                            val ans = formatQuestionOut(m.entry.answer)
                            val bg = if (idx == 0) "#059669" else "#334155"
                            contextBarContent.addView(createActionChip("✅ $ans", bg) {
                                vibrateKey()
                                withInternalEdit { currentInputConnection?.commitText(ans, 1) }
                                lastQuestionUndo = Pair("", ans)
                                dismissedQuestionClip = lastCopiedQuestionClip
                                clipboardQuestionMatches = emptyList()
                                statusMessage = "❓ $ans"
                                updateTopBarAndSuggestions()
                            })
                        }
                    } else if (preferOnlineForQuery == before && inlineOnline.isNotEmpty()) {
                        for ((idx, m) in inlineOnline.take(3).withIndex()) {
                            val ans = formatQuestionOut(m.entry.answer)
                            val bg = if (idx == 0) "#059669" else "#334155"
                            contextBarContent.addView(createActionChip("✅ $ans", bg) {
                                vibrateKey()
                                withInternalEdit {
                                    currentInputConnection?.commitText(
                                        if (before.endsWith(" ")) ans else " $ans",
                                        1
                                    )
                                }
                                lastQuestionUndo = Pair("", ans)
                                onlineQuestionResults = emptyList()
                                preferOnlineForQuery = ""
                                statusMessage = "❓ $ans"
                                updateTopBarAndSuggestions()
                            })
                        }
                    } else if (inlineMatch != null) {
                        val ans = formatQuestionOut(inlineMatch.entry.answer)
                        contextBarContent.addView(createActionChip("✅ $ans", "#059669") {
                            vibrateKey()
                            withInternalEdit {
                                currentInputConnection?.commitText(
                                    if (before.endsWith(" ")) ans else " $ans",
                                    1
                                )
                            }
                            lastQuestionUndo = Pair("", ans)
                            statusMessage = "❓ $ans"
                            updateTopBarAndSuggestions()
                        })
                    } else if (inlineOnline.isNotEmpty()) {
                        for ((idx, m) in inlineOnline.take(3).withIndex()) {
                            val ans = formatQuestionOut(m.entry.answer)
                            val bg = if (idx == 0) "#059669" else "#334155"
                            contextBarContent.addView(createActionChip("✅ $ans", bg) {
                                vibrateKey()
                                withInternalEdit {
                                    currentInputConnection?.commitText(
                                        if (before.endsWith(" ")) ans else " $ans",
                                        1
                                    )
                                }
                                lastQuestionUndo = Pair("", ans)
                                onlineQuestionResults = emptyList()
                                statusMessage = "❓ $ans"
                                updateTopBarAndSuggestions()
                            })
                        }
                    } else if (isOnlineQuestionSearching) {
                        contextBarContent.addView(createActionChip("🌐 ...", "#334155") {})
                    }

                    contextBarContent.addView(createActionChip("صريح", if (!prefs.questionAnswerSplit) "#4F46E5" else "#2A2C30") {
                        vibrateKey()
                        prefs.questionAnswerSplit = false
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    })
                    contextBarContent.addView(createActionChip("مفكك", if (prefs.questionAnswerSplit) "#0D9488" else "#2A2C30") {
                        vibrateKey()
                        prefs.questionAnswerSplit = true
                        rebuildSettingsPanel()
                        updateTopBarAndSuggestions()
                    })

                    val clipForSearch = lastCopiedQuestionClip
                    val searchTarget = when {
                        !clipForSearch.isNullOrBlank() && clipForSearch != dismissedQuestionClip -> clipForSearch
                        before.length >= 4 -> before
                        else -> ""
                    }
                    val searchIsForClip = !clipForSearch.isNullOrBlank() && clipForSearch != dismissedQuestionClip
                    if (searchTarget.isNotEmpty() && !isOnlineQuestionSearching) {
                        contextBarContent.addView(createActionChip("🌐", "#334155") {
                            vibrateKey()
                            preferOnlineForQuery = searchTarget
                            lastOnlineQuery = ""
                            triggerOnlineQuestionSearch(
                                searchTarget,
                                forTypedBuffer = false,
                                bypassCache = true
                            )
                        })
                    }

                    if (clipboardQuestionMatches.isNotEmpty() && searchIsForClip) {
                        contextBarContent.addView(createActionChip("✕", "#475569") {
                            vibrateKey()
                            dismissedQuestionClip = lastCopiedQuestionClip
                            clipboardQuestionMatches = emptyList()
                            updateTopBarAndSuggestions()
                        })
                    }

                    val undo = lastQuestionUndo
                    if (undo != null) {
                        contextBarContent.addView(createActionChip("↩ تراجع", "#475569") {
                            vibrateKey()
                            val ic = currentInputConnection
                            if (ic != null) {
                                val tail = ic.getTextBeforeCursor(undo.second.length, 0)?.toString()
                                if (tail == undo.second) {
                                    withInternalEdit { ic.deleteSurroundingText(undo.second.length, 0) }
                                }
                            }
                            lastQuestionUndo = null
                            statusMessage = ""
                            updateTopBarAndSuggestions()
                        })
                    }
                }
            }
            KeyboardMode.CALCULATOR -> {
                if (liveMath == null) {
                    addCopiedClipboardChipIfAny("#0284C7")
                }
            }
            KeyboardMode.NORMAL -> {
                val typingWord = normalComposingBuffer.toString()
                if (typingWord.isNotEmpty()) {
                    val res = AutoCorrector.suggest(typingWord)
                    val strongest = res.suggestions.firstOrNull() ?: typingWord
                    val others = res.suggestions.filter { it != typingWord && it != strongest }

                    fun commitTypedSuggestion(chosen: String) {
                        vibrateKey()
                        val ic = currentInputConnection
                        val prevWord = ic?.let { previousWordBeforeCurrentBuffer(it, typingWord.length) }
                        withInternalEdit { ic?.commitText("$chosen ", 1) }
                        AutoCorrector.recordBigram(prevWord, chosen)
                        normalComposingBuffer.clear()
                        lastAutoCorrectUndo = if (chosen != typingWord) Pair(typingWord, "$chosen ") else null
                        statusMessage = ""
                        updateTopBarAndSuggestions()
                    }

                    val rightSlot: Pair<String, () -> Unit>?
                    val centerSlot: Pair<String, () -> Unit>
                    val leftSlot: Pair<String, () -> Unit>?

                    if (strongest != typingWord) {
                        rightSlot = typingWord to { commitTypedSuggestion(typingWord) }
                        centerSlot = strongest to { commitTypedSuggestion(strongest) }
                        leftSlot = others.firstOrNull()?.let { alt -> alt to { commitTypedSuggestion(alt) } }
                    } else {
                        centerSlot = typingWord to { commitTypedSuggestion(typingWord) }
                        rightSlot = others.getOrNull(1)?.let { alt -> alt to { commitTypedSuggestion(alt) } }
                        leftSlot = others.getOrNull(0)?.let { alt -> alt to { commitTypedSuggestion(alt) } }
                    }

                    if (liveMath == null && useThreeSlotStrip) {
                        renderThreeSlotSuggestionStrip(rightSlot, centerSlot, leftSlot)
                    } else {
                        contextBarContent.addView(createActionChip(centerSlot.first, "#15803D", centerSlot.second))
                        rightSlot?.let { contextBarContent.addView(createActionChip(it.first, "#383A3E", it.second)) }
                        leftSlot?.let { contextBarContent.addView(createActionChip(it.first, "#383A3E", it.second)) }
                    }
                } else {
                    val undo = lastAutoCorrectUndo
                    val beforeCursor = currentInputConnection?.getTextBeforeCursor(90, 0)?.toString().orEmpty()
                    val nextWords = AutoCorrector.predictNextWords(
                        beforeCursor,
                        preferEnglish = (currentPage == LayoutPage.ENGLISH),
                        maxSuggestions = 4
                    )
                    val needLeadingSpace = beforeCursor.isNotEmpty() && !beforeCursor.last().isWhitespace()
                    val prevToken = beforeCursor.trimEnd()
                        .split(Regex("[\\s،,.;:!?؟()\\[\\]\"]+"))
                        .lastOrNull { it.isNotBlank() }

                    fun commitNextWord(nextWord: String) {
                        vibrateKey()
                        val insertText = (if (needLeadingSpace) " " else "") + "$nextWord "
                        withInternalEdit { currentInputConnection?.commitText(insertText, 1) }
                        AutoCorrector.recordBigram(prevToken, nextWord)
                        lastAutoCorrectUndo = null
                        statusMessage = ""
                        updateTopBarAndSuggestions()
                    }

                    val undoSlot: Pair<String, () -> Unit>? = undo?.let { u ->
                        "↩ ${u.first}" to {
                            vibrateKey()
                            val ic = currentInputConnection
                            if (ic != null) {
                                val before = ic.getTextBeforeCursor(u.second.length, 0)?.toString()
                                if (before == u.second) {
                                    withInternalEdit {
                                        ic.deleteSurroundingText(u.second.length, 0)
                                        ic.commitText(u.first + " ", 1)
                                    }
                                }
                            }
                            lastAutoCorrectUndo = null
                            statusMessage = ""
                            updateTopBarAndSuggestions()
                        }
                    }

                    val centerWord = nextWords.getOrNull(0)
                    val rightSlot: Pair<String, () -> Unit>? = undoSlot
                        ?: nextWords.getOrNull(1)?.let { w -> w to { commitNextWord(w) } }
                    val centerSlot: Pair<String, () -> Unit>? = centerWord?.let { w -> w to { commitNextWord(w) } }
                    val leftSlot: Pair<String, () -> Unit>? = if (undoSlot != null) {
                        nextWords.getOrNull(1)?.let { w -> w to { commitNextWord(w) } }
                    } else {
                        nextWords.getOrNull(2)?.let { w -> w to { commitNextWord(w) } }
                    }

                    if (liveMath == null && useThreeSlotStrip) {
                        renderThreeSlotSuggestionStrip(rightSlot, centerSlot, leftSlot)
                    } else if (liveMath == null) {
                        centerSlot?.let { contextBarContent.addView(createActionChip(it.first, "#383A3E", it.second)) }
                        rightSlot?.let { contextBarContent.addView(createActionChip(it.first, "#383A3E", it.second)) }
                        leftSlot?.let { contextBarContent.addView(createActionChip(it.first, "#383A3E", it.second)) }
                    }
                }
            }
        }

        if (statusMessage == "اضغط هنا لتفعيل إذن الميكروفون") {
            contextBarContent.addView(createActionChip("🔓 منح الإذن", "#DC2626") {
                openAppForMicPermission()
            })
        }
    }

    private fun renderThreeSlotSuggestionStrip(
        rightSlot: Pair<String, () -> Unit>?,
        centerSlot: Pair<String, () -> Unit>?,
        leftSlot: Pair<String, () -> Unit>?
    ) {
        val p = palette()
        fun makeSlotView(slot: Pair<String, () -> Unit>?, isCenterStrong: Boolean): TextView {
            return TextView(this).apply {
                text = slot?.first.orEmpty()
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(
                    Color.parseColor(
                        if (isCenterStrong) p.suggestionStrongColor else p.suggestionTextColor
                    )
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isCenterStrong) 16.5f else 15f)
                typeface = if (isCenterStrong) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setPadding(dp(4), 0, dp(4), 0)
                if (slot != null) {
                    val rippleColor = ColorStateList.valueOf(Color.parseColor("#30FFFFFF"))
                    background = RippleDrawable(rippleColor, null, null)
                    setOnClickListener { slot.second() }
                }
            }
        }

        fun makeVerticalDivider(): View {
            return View(this).apply {
                setBackgroundColor(Color.parseColor(p.dividerColor))
            }
        }

        val slotParams = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f) }
        val divParams = {
            LinearLayout.LayoutParams(dp(1), dp(20)).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
        }

        contextBarContent.addView(makeSlotView(rightSlot, isCenterStrong = false), slotParams())
        contextBarContent.addView(makeVerticalDivider(), divParams())
        contextBarContent.addView(makeSlotView(centerSlot, isCenterStrong = true), slotParams())
        contextBarContent.addView(makeVerticalDivider(), divParams())
        contextBarContent.addView(makeSlotView(leftSlot, isCenterStrong = false), slotParams())
    }

    private fun openAppForMicPermission() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
        }
        startActivity(intent)
    }

    private fun openAppSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun rebuildKeys() {
        hideKeyPreview()
        keysContainer.removeAllViews()
        when (currentPage) {
            LayoutPage.ARABIC -> buildArabicKeyboard()
            LayoutPage.ENGLISH -> buildEnglishKeyboard()
            LayoutPage.NUMBERS -> buildNumberPadKeyboard()
            LayoutPage.SYMBOLS -> buildSymbolsKeyboard()
        }
        if (::settingsToggleBtn.isInitialized && ::contextBarContent.isInitialized) {
            updateTopBarAndSuggestions()
        }
    }

    private fun buildFlagsPickerGrid() {
        val p = palette()
        val totalHeight = dp((prefs.keyboardSize.rowHeightDp * 4) + 18)
        val gridHeight = totalHeight - dp(prefs.keyboardSize.rowHeightDp)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, gridHeight)
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }

        val countries = CountryRepository.allCountries
        val cols = 4
        var idx = 0
        while (idx < countries.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            for (c in 0 until cols) {
                val entry = countries.getOrNull(idx + c)
                if (entry != null) {
                    val isSelected = flagSelectedCountries.any { it.iso3 == entry.iso3 }
                    val tile = TextView(this).apply {
                        text = "${entry.flag}\n${entry.nameAr}"
                        gravity = Gravity.CENTER
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                        background = keyDrawable(
                            if (isSelected) "#0F766E" else p.keyBg,
                            cornerDp = 8,
                            strokeHex = if (isSelected) "#2DD4BF" else (p.keyStroke ?: "#383A3E")
                        )
                        setPadding(dp(3), dp(6), dp(3), dp(6))
                        setOnClickListener {
                            vibrateKey()
                            selectFlagCountry(entry)
                            rebuildKeys()
                        }
                    }
                    row.addView(
                        tile,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins(dp(2), dp(2), dp(2), dp(2))
                        }
                    )
                } else {
                    row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                }
            }
            list.addView(row)
            idx += cols
        }
        scroll.addView(list)
        keysContainer.addView(scroll)

        // Bottom control row inside FLAGS picker
        val bottomRow = createRowLayout(prefs.keyboardSize.rowHeightDp)
        bottomRow.addView(
            createSpecialKey("١٢٣", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 14f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                currentPage = LayoutPage.NUMBERS
                rebuildKeys()
                updateTopBarAndSuggestions()
            },
            weightedParams(1.1f)
        )
        bottomRow.addView(
            createSpecialKey("⌨️ بحث", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 13f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                isFlagsTextSearchOpen = true
                rebuildKeys()
                updateTopBarAndSuggestions()
            },
            weightedParams(1.5f)
        )
        bottomRow.addView(
            createSpecialKey("📋 حل الحافظة", "#0F766E", cornerDp = p.keyCornerDp, textSizeSp = 13f, textColorHex = "#FFFFFF") {
                vibrateKey()
                refreshFlagsFromClipboard()
                val res = clipboardFlagsSolution
                if (res != null && res.countries.isNotEmpty()) {
                    withInternalEdit { currentInputConnection?.commitText(res.formattedText, 1) }
                    lastFlagsUndo = res.formattedText
                    statusMessage = "🏳️ ${res.formattedText}"
                } else {
                    statusMessage = "انسخ علمين مثل 🇹🇲🇧🇲 أو 🇪🇬🇱🇧 أولاً"
                }
                updateTopBarAndSuggestions()
            },
            weightedParams(2.3f)
        )
        bottomRow.addView(
            createSpecialKey("مسح", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 13f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                flagSelectedCountries.clear()
                statusMessage = ""
                rebuildKeys()
                updateTopBarAndSuggestions()
            },
            weightedParams(1.1f)
        )
        bottomRow.addView(createBackspaceKey(p.fnKeyBg), weightedParams(1.2f))
        keysContainer.addView(bottomRow)
    }

    private fun buildEmojisPickerGrid() {
        val p = palette()
        val totalHeight = dp((prefs.keyboardSize.rowHeightDp * 4) + 18)
        val catBarHeight = dp(34)
        val gridHeight = totalHeight - dp(prefs.keyboardSize.rowHeightDp) - catBarHeight

        // Category tabs strip
        val catScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, catBarHeight)
        }
        val catRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        for (cat in EmojiCategory.values()) {
            val active = currentEmojiCategory == cat
            val bg = if (active) "#BE185D" else p.fnKeyBg
            catRow.addView(createActionChip("${cat.icon} ${cat.labelAr}", bg) {
                vibrateKey()
                currentEmojiCategory = cat
                rebuildKeys()
            })
        }
        catScroll.addView(catRow)
        keysContainer.addView(catScroll)

        // Scrollable 6-column grid of all emojis in the selected category
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, gridHeight)
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }

        val items = EmojiRepository.emojisForCategory(currentEmojiCategory)
        val cols = 6
        var idx = 0
        while (idx < items.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            for (c in 0 until cols) {
                val entry = items.getOrNull(idx + c)
                if (entry != null) {
                    val isSelected = emojiSelectedEntries.any { it.emoji == entry.emoji }
                    val tile = TextView(this).apply {
                        text = entry.emoji
                        gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                        background = keyDrawable(
                            if (isSelected) "#BE185D" else p.keyBg,
                            cornerDp = 8,
                            strokeHex = if (isSelected) "#F472B6" else (p.keyStroke ?: "#383A3E")
                        )
                        setPadding(dp(2), dp(6), dp(2), dp(6))
                        setOnClickListener {
                            vibrateKey()
                            selectEmojiEntry(entry)
                            rebuildKeys()
                        }
                    }
                    row.addView(
                        tile,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            setMargins(dp(2), dp(2), dp(2), dp(2))
                        }
                    )
                } else {
                    row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                }
            }
            list.addView(row)
            idx += cols
        }
        scroll.addView(list)
        keysContainer.addView(scroll)

        // Bottom control row inside EMOJIS picker
        val bottomRow = createRowLayout(prefs.keyboardSize.rowHeightDp)
        bottomRow.addView(
            createSpecialKey("١٢٣", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 14f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                currentPage = LayoutPage.NUMBERS
                rebuildKeys()
                updateTopBarAndSuggestions()
            },
            weightedParams(1.1f)
        )
        bottomRow.addView(
            createSpecialKey("⌨️ بحث", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 13f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                isEmojisTextSearchOpen = true
                rebuildKeys()
                updateTopBarAndSuggestions()
            },
            weightedParams(1.5f)
        )
        bottomRow.addView(
            createSpecialKey("📋 حل الحافظة", "#BE185D", cornerDp = p.keyCornerDp, textSizeSp = 13f, textColorHex = "#FFFFFF") {
                vibrateKey()
                refreshEmojisFromClipboard()
                val res = clipboardEmojisSolution
                if (res != null && res.entries.isNotEmpty()) {
                    withInternalEdit { currentInputConnection?.commitText(res.formattedText, 1) }
                    lastEmojisUndo = res.formattedText
                    statusMessage = "😀 ${res.formattedText}"
                } else {
                    statusMessage = "انسخ إيموجيين مثل ❤️🔥 أو 🍎🚗 أولاً"
                }
                updateTopBarAndSuggestions()
            },
            weightedParams(2.3f)
        )
        bottomRow.addView(
            createSpecialKey("مسح", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 13f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                emojiSelectedEntries.clear()
                statusMessage = ""
                rebuildKeys()
                updateTopBarAndSuggestions()
            },
            weightedParams(1.1f)
        )
        bottomRow.addView(createBackspaceKey(p.fnKeyBg), weightedParams(1.2f))
        keysContainer.addView(bottomRow)
    }

    private fun addNumberRow() {
        val p = palette()
        val row = createRowLayout(38)
        val numTextSp = (prefs.keyboardSize.keyTextSp - 3f).coerceAtLeast(15f)
        for (d in listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")) {
            val btn = TextView(this).apply {
                text = d
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor(p.keyTextColor))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, numTextSp)
                background = keyDrawable(p.keyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
                attachKeyTouch(this, previewLabel = d) { handleCharacterKey(d) }
            }
            row.addView(btn, weightedParams(1.0f))
        }
        keysContainer.addView(row)
    }

    private fun buildArabicKeyboard() {
        val isNeon = prefs.theme == KeyboardTheme.NEON_CYAN
        val rowH = prefs.keyboardSize.rowHeightDp
        if (prefs.showNumberRow) {
            addNumberRow()
        }
        val showDigitHints = !prefs.showNumberRow
        val row1 = listOf(
            "ض" to (if (showDigitHints) "١" else null),
            "ص" to (if (showDigitHints) "٢" else null),
            "ث" to (if (showDigitHints) "٣" else null),
            "ق" to (if (showDigitHints) "٤" else null),
            "ف" to (if (showDigitHints) "٥" else null),
            "غ" to (if (showDigitHints) "٦" else null),
            "ع" to (if (showDigitHints) "٧" else null),
            "ه" to (if (showDigitHints) "٨" else null),
            "خ" to (if (showDigitHints) "٩" else null),
            "ح" to (if (showDigitHints) "٠" else null),
            "ج" to (if (isNeon) "@" else null)
        )
        addArabicHintRow(row1, rowH)

        if (isNeon) {
            val row2 = listOf(
                "ش" to null, "س" to null, "ي" to null, "ب" to null,
                "ل" to "لا", "ا" to "أ", "ت" to null, "ن" to null,
                "م" to null, "ك" to "گ", "ط" to null
            )
            addArabicHintRow(row2, rowH)
        } else {
            addKeyRow(listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"), rowHeightDp = rowH)
        }

        addArabicThirdRow(isNeon, rowH)
        addArabicBottomRow(isNeon, rowH)
    }

    private fun addArabicHintRow(keys: List<Pair<String, String?>>, rowHeightDp: Int) {
        val row = createRowLayout(rowHeightDp)
        for ((letter, hint) in keys) {
            val variants = getArabicLongPressVariants(letter, hint)
            val keyView = createLetterWithHintKey(letter, hint, variants)
            row.addView(keyView, weightedParams(1.0f))
        }
        keysContainer.addView(row)
    }

    private fun addArabicThirdRow(isNeon: Boolean, rowHeightDp: Int) {
        val row = createRowLayout(rowHeightDp)
        val keys = listOf("ذ", "ء", "ؤ", "ر", "ى", "ة", "و", "ز", "ظ", "د")
        for (k in keys) {
            val hint = if (k == "ى") "ئ" else null
            val variants = getArabicLongPressVariants(k, hint)
            val view = if (hint != null) {
                createLetterWithHintKey(k, hint, variants)
            } else {
                createCharKey(k, variants)
            }
            row.addView(view, weightedParams(1.0f))
        }
        val p = palette()
        row.addView(
            createBackspaceKey(p.fnKeyBg, isNeonPill = isNeon),
            weightedParams(1.35f)
        )
        keysContainer.addView(row)
    }

    private fun addArabicBottomRow(isNeon: Boolean, rowHeightDp: Int) {
        val row = createRowLayout(rowHeightDp)
        val p = palette()

        if (isNeon) {
            val symBtn = createSpecialKey("@؟!", p.fnKeyBg, cornerDp = p.pillCornerDp, textSizeSp = 14f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                currentPage = LayoutPage.SYMBOLS
                rebuildKeys()
            }
            val numBtn = createSpecialKey("123", p.fnKeyBg, cornerDp = p.pillCornerDp, textSizeSp = 15f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                currentPage = LayoutPage.NUMBERS
                rebuildKeys()
            }
            val commaBtn = createLetterWithHintKey("،", "-", listOf("-", "؛", "؟", "!"), bgHex = p.fnKeyBg)
            val spaceBtn = createSpecialKey("🎤  ع", p.keyBg, cornerDp = p.pillCornerDp, textSizeSp = 15f, bold = false, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                handleSpaceKey()
            }.apply {
                attachSpacebarTouch(
                    this,
                    onLongPress = {
                        vibrateKey()
                        voiceController.toggleListening(prefs.voiceLanguage)
                    }
                )
            }
            val dotBtn = createLetterWithHintKey(".", "؟!", listOf("؟", "!", ":", "ً", "ٌ", "ّ"), bgHex = p.fnKeyBg)
            val enterBtn = createEnterPillKey()

            row.addView(symBtn, weightedParams(1.35f))
            row.addView(numBtn, weightedParams(1.25f))
            row.addView(commaBtn, weightedParams(0.95f))
            row.addView(spaceBtn, weightedParams(3.85f))
            row.addView(dotBtn, weightedParams(0.95f))
            row.addView(enterBtn, weightedParams(1.45f))
        } else {
            val numBtn = createSpecialKey("؟٣٢١", p.fnKeyBg, cornerDp = p.pillCornerDp, textSizeSp = 15f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                currentPage = LayoutPage.NUMBERS
                rebuildKeys()
            }
            val commaBtn = createCharKey("،", listOf("؛", "؟", "!"), bgHex = p.fnKeyBg)
            val langBtn = createSpecialKey("🌐", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 18f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
                vibrateKey()
                toggleKeyboardLanguage()
            }
            val spaceBtn = createSpecialKey("العربية", p.keyBg, cornerDp = p.keyCornerDp, textSizeSp = 15f, bold = false, textColorHex = p.keyTextColor, strokeHex = p.keyStroke) {
                handleSpaceKey()
            }.apply {
                attachSpacebarTouch(this)
            }
            val dotBtn = createCharKey(".", listOf("ً", "ٌ", "ٍ", "ّ", ":", "؟"), bgHex = p.fnKeyBg)
            val enterBtn = createEnterPillKey()

            row.addView(numBtn, weightedParams(1.45f))
            row.addView(commaBtn, weightedParams(0.95f))
            row.addView(langBtn, weightedParams(1.05f))
            row.addView(spaceBtn, weightedParams(4.3f))
            row.addView(dotBtn, weightedParams(0.95f))
            row.addView(enterBtn, weightedParams(1.5f))
        }
        keysContainer.addView(row)
    }

    private fun buildNumberPadKeyboard() {
        val p = palette()
        val sz = prefs.keyboardSize
        val topGrid = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(sz.numberGridHeightDp)
            )
        }

        // Left operator column (+, -, *, /)
        val leftOpsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = keyDrawable(p.fnKeyBg, cornerDp = 12, strokeHex = p.keyStroke)
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        for (op in listOf("+", "-", "*", "/")) {
            val opBtn = TextView(this).apply {
                text = op
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor(p.fnTextColor))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sz.keyTextSp)
                background = keyDrawable(p.fnKeyBg, cornerDp = 8, pressedHex = p.keyPressedBg)
                attachKeyTouch(this, previewLabel = op) { handleCharacterKey(op) }
            }
            leftOpsCol.addView(opBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }

        // Center 3x3 digits
        val centerGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val digitRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        for (dRow in digitRows) {
            val r = createRowLayout(0).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            }
            for (digit in dRow) {
                val btn = TextView(this).apply {
                    text = digit
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor(p.keyTextColor))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, sz.keyTextSp + 2f)
                    background = keyDrawable(p.keyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
                    attachKeyTouch(this, previewLabel = digit) { handleCharacterKey(digit) }
                }
                r.addView(
                    btn,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(3))
                    }
                )
            }
            centerGrid.addView(r)
        }

        // Right column: %, ␣, ⌫
        val rightCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val percentBtn = TextView(this).apply {
            text = "%"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.fnTextColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sz.keyTextSp)
            background = keyDrawable(p.fnKeyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
            attachKeyTouch(this, previewLabel = "%") { handleCharacterKey("%") }
        }
        val spaceIconBtn = TextView(this).apply {
            text = "␣"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.fnTextColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sz.keyTextSp)
            background = keyDrawable(p.fnKeyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
            attachKeyTouch(this) { handleSpaceKey() }
        }
        val backBtn = createBackspaceKey(p.fnKeyBg, isNeonPill = prefs.theme == KeyboardTheme.NEON_CYAN)

        rightCol.addView(
            percentBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(dp(2), dp(2), dp(2), dp(3))
            }
        )
        rightCol.addView(
            spaceIconBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(dp(2), dp(2), dp(2), dp(3))
            }
        )
        rightCol.addView(
            backBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(dp(2), dp(2), dp(2), dp(3))
            }
        )

        topGrid.addView(
            leftOpsCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.05f).apply {
                setMargins(dp(2), dp(2), dp(3), dp(3))
            }
        )
        topGrid.addView(
            centerGrid,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 4.2f)
        )
        topGrid.addView(
            rightCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.1f)
        )
        keysContainer.addView(topGrid)

        // Bottom row: أبج  ,  !?#  0  =  .  →
        val bottomRow = createRowLayout(sz.rowHeightDp)
        val backLettersLabel = if (prefs.keyboardLanguage == "EN") "ABC" else "أبج"
        val lettersBtn = createSpecialKey(backLettersLabel, p.fnKeyBg, cornerDp = p.pillCornerDp, textSizeSp = 15f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            currentPage = if (prefs.keyboardLanguage == "EN") LayoutPage.ENGLISH else LayoutPage.ARABIC
            rebuildKeys()
        }
        val commaBtn = createCharKey(",", null, bgHex = p.fnKeyBg)
        val symBtn = createSpecialKey("!?#", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 15f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            currentPage = LayoutPage.SYMBOLS
            rebuildKeys()
        }
        val zeroBtn = TextView(this).apply {
            text = "0"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.keyTextColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sz.keyTextSp + 2f)
            background = keyDrawable(p.keyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
            attachKeyTouch(this, previewLabel = "0") { handleCharacterKey("0") }
        }
        val eqBtn = createCharKey("=", null, bgHex = p.fnKeyBg)
        val dotBtn = createCharKey(".", null, bgHex = p.fnKeyBg)
        val enterBtn = createEnterPillKey()

        bottomRow.addView(lettersBtn, weightedParams(1.25f))
        bottomRow.addView(commaBtn, weightedParams(0.85f))
        bottomRow.addView(symBtn, weightedParams(1.1f))
        bottomRow.addView(zeroBtn, weightedParams(1.55f))
        bottomRow.addView(eqBtn, weightedParams(0.95f))
        bottomRow.addView(dotBtn, weightedParams(0.95f))
        bottomRow.addView(enterBtn, weightedParams(1.35f))
        keysContainer.addView(bottomRow)
    }

    private fun buildEnglishKeyboard() {
        val p = palette()
        val isNeon = prefs.theme == KeyboardTheme.NEON_CYAN
        val rowH = prefs.keyboardSize.rowHeightDp
        if (prefs.showNumberRow) {
            addNumberRow()
        }
        val r1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { if (isShiftOn) it.uppercase() else it }
        val r2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { if (isShiftOn) it.uppercase() else it }
        val r3 = listOf("z", "x", "c", "v", "b", "n", "m").map { if (isShiftOn) it.uppercase() else it }
        addKeyRow(r1, rowHeightDp = rowH)
        addKeyRow(r2, rowHeightDp = rowH, horizontalPaddingDp = 16)

        val row3 = createRowLayout(rowH)
        val shiftBtn = createSpecialKey(if (isShiftOn) "⬆" else "⇧", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 18f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            isShiftOn = !isShiftOn
            rebuildKeys()
        }
        row3.addView(shiftBtn, weightedParams(1.4f))
        for (k in r3) {
            row3.addView(createCharKey(k, null), weightedParams(1.0f))
        }
        row3.addView(createBackspaceKey(p.fnKeyBg, isNeonPill = isNeon), weightedParams(1.4f))
        keysContainer.addView(row3)

        val bottomRow = createRowLayout(rowH)
        val numBtn = createSpecialKey("?123", p.fnKeyBg, cornerDp = p.pillCornerDp, textSizeSp = 14f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            currentPage = LayoutPage.NUMBERS
            rebuildKeys()
        }
        val commaBtn = createCharKey(",", null, bgHex = p.fnKeyBg)
        val langBtn = createSpecialKey("🌐", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 18f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            toggleKeyboardLanguage()
        }
        val spaceBtn = createSpecialKey("English", p.keyBg, cornerDp = if (isNeon) p.pillCornerDp else p.keyCornerDp, textSizeSp = 15f, bold = false, textColorHex = p.keyTextColor, strokeHex = p.keyStroke) {
            handleSpaceKey()
        }.apply {
            attachSpacebarTouch(this)
        }
        val dotBtn = createCharKey(".", null, bgHex = p.fnKeyBg)
        val enterBtn = createEnterPillKey()

        bottomRow.addView(numBtn, weightedParams(1.45f))
        bottomRow.addView(commaBtn, weightedParams(0.95f))
        bottomRow.addView(langBtn, weightedParams(1.05f))
        bottomRow.addView(spaceBtn, weightedParams(4.3f))
        bottomRow.addView(dotBtn, weightedParams(0.95f))
        bottomRow.addView(enterBtn, weightedParams(1.5f))
        keysContainer.addView(bottomRow)
    }

    private fun buildSymbolsKeyboard() {
        val p = palette()
        val isNeon = prefs.theme == KeyboardTheme.NEON_CYAN
        val rowH = prefs.keyboardSize.rowHeightDp
        addKeyRow(listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"), rowHeightDp = rowH)
        addKeyRow(listOf("*", "\"", "'", ":", ";", "!", "?", "،", "؛", "\\"), rowHeightDp = rowH)

        val row3 = createRowLayout(rowH)
        for (k in listOf("~", "`", "|", "^", "=", "{", "}", "[", "]")) {
            row3.addView(createCharKey(k, null), weightedParams(1.0f))
        }
        row3.addView(createBackspaceKey(p.fnKeyBg, isNeonPill = isNeon), weightedParams(1.4f))
        keysContainer.addView(row3)

        val bottomRow = createRowLayout(rowH)
        val backLabel = if (prefs.keyboardLanguage == "EN") "ABC" else "أبج"
        val lettersBtn = createSpecialKey(backLabel, p.fnKeyBg, cornerDp = p.pillCornerDp, textSizeSp = 15f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            currentPage = if (prefs.keyboardLanguage == "EN") LayoutPage.ENGLISH else LayoutPage.ARABIC
            rebuildKeys()
        }
        val numPadBtn = createSpecialKey("123", p.fnKeyBg, cornerDp = p.keyCornerDp, textSizeSp = 14f, textColorHex = p.fnTextColor, strokeHex = p.keyStroke) {
            vibrateKey()
            currentPage = LayoutPage.NUMBERS
            rebuildKeys()
        }
        val spaceBtn = createSpecialKey("مسافة", p.keyBg, cornerDp = if (isNeon) p.pillCornerDp else p.keyCornerDp, textSizeSp = 15f, bold = false, textColorHex = p.keyTextColor, strokeHex = p.keyStroke) {
            handleSpaceKey()
        }.apply {
            attachSpacebarTouch(this)
        }
        val dotBtn = createCharKey(".", null, bgHex = p.fnKeyBg)
        val enterBtn = createEnterPillKey()

        bottomRow.addView(lettersBtn, weightedParams(1.4f))
        bottomRow.addView(numPadBtn, weightedParams(1.2f))
        bottomRow.addView(spaceBtn, weightedParams(4.4f))
        bottomRow.addView(dotBtn, weightedParams(1.0f))
        bottomRow.addView(enterBtn, weightedParams(1.5f))
        keysContainer.addView(bottomRow)
    }

    private fun addKeyRow(
        keys: List<String>,
        rowHeightDp: Int = 50,
        horizontalPaddingDp: Int = 0
    ) {
        val row = createRowLayout(rowHeightDp).apply {
            if (horizontalPaddingDp > 0) {
                setPadding(dp(horizontalPaddingDp), 0, dp(horizontalPaddingDp), 0)
            }
        }
        for (k in keys) {
            val variants = if (currentPage == LayoutPage.ARABIC) getArabicLongPressVariants(k, null) else null
            row.addView(createCharKey(k, variants), weightedParams(1.0f))
        }
        keysContainer.addView(row)
    }

    private fun createLetterWithHintKey(
        letter: String,
        hintText: String?,
        variants: List<String>?,
        bgHex: String? = null
    ): View {
        val p = palette()
        val container = FrameLayout(this).apply {
            background = keyDrawable(bgHex ?: p.keyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
            attachKeyTouch(this, variants, previewLabel = letter) { handleCharacterKey(letter) }
        }

        val mainLabel = TextView(this).apply {
            text = letter
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.keyTextColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.keyboardSize.keyTextSp)
        }
        container.addView(
            mainLabel,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        if (hintText != null) {
            val hintView = TextView(this).apply {
                text = hintText
                setTextColor(Color.parseColor(p.hintColor))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setPadding(0, dp(2), dp(4), 0)
            }
            container.addView(
                hintView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END
                )
            )
        }
        return container
    }

    private fun createRowLayout(heightDp: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            isMotionEventSplittingEnabled = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp))
        }
    }

    private fun createCharKey(
        text: String,
        variants: List<String>?,
        bgHex: String? = null
    ): TextView {
        val p = palette()
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.keyTextColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.keyboardSize.keyTextSp)
            background = keyDrawable(bgHex ?: p.keyBg, cornerDp = p.keyCornerDp, strokeHex = p.keyStroke, pressedHex = p.keyPressedBg)
            attachKeyTouch(this, variants, previewLabel = text) {
                handleCharacterKey(text)
                if (currentPage == LayoutPage.ENGLISH && isShiftOn) {
                    isShiftOn = false
                    rebuildKeys()
                }
            }
        }
    }

    private fun createSpecialKey(
        label: String,
        bgHex: String,
        cornerDp: Int = 8,
        textSizeSp: Float = 15f,
        bold: Boolean = true,
        textColorHex: String = "#FFFFFF",
        strokeHex: String? = null,
        onClick: () -> Unit
    ): TextView {
        val p = palette()
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(textColorHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable(bgHex, cornerDp = cornerDp, strokeHex = strokeHex, pressedHex = p.keyPressedBg)
            attachKeyTouch(this, null, onTap = onClick)
        }
    }

    private fun createEnterPillKey(): TextView {
        val p = palette()
        return TextView(this).apply {
            text = "→"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.enterText))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
            typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable(p.enterBg, cornerDp = p.pillCornerDp, strokeHex = p.enterStroke)
            attachKeyTouch(this, null) { handleEnterKey() }
        }
    }

    private fun showKeyPreview(anchor: View, label: String) {
        if (!prefs.popupOnKeypress || label.isEmpty() || anchor.windowToken == null || anchor.width <= 0) return
        val p = palette()
        val popupW = maxOf(anchor.width + dp(12), dp(44))
        val popupH = dp(52)
        val lbl = keyPreviewLabel ?: TextView(this).apply {
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            elevation = dp(6).toFloat()
        }.also { keyPreviewLabel = it }

        lbl.text = label
        lbl.setTextColor(Color.parseColor(p.popupTextColor))
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, (prefs.keyboardSize.keyTextSp + 4f).coerceAtLeast(24f))
        lbl.background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor(p.popupBg))
            p.keyStroke?.let { setStroke(dp(1), Color.parseColor(it)) }
        }

        val popup = keyPreviewPopup ?: PopupWindow(lbl, popupW, popupH, false).apply {
            isTouchable = false
            isClippingEnabled = false
        }.also { keyPreviewPopup = it }

        val xOff = (anchor.width - popupW) / 2
        val yOff = -anchor.height - popupH - dp(6)
        runCatching {
            if (popup.isShowing) {
                popup.update(anchor, xOff, yOff, popupW, popupH)
            } else {
                popup.width = popupW
                popup.height = popupH
                popup.showAsDropDown(anchor, xOff, yOff)
            }
        }
    }

    private fun hideKeyPreview() {
        runCatching {
            if (keyPreviewPopup?.isShowing == true) {
                keyPreviewPopup?.dismiss()
            }
        }
    }

    private fun attachKeyTouch(
        view: View,
        variants: List<String>? = null,
        previewLabel: String? = null,
        onLongPress: (() -> Unit)? = null,
        onTap: () -> Unit
    ) {
        var longPressFired = false
        var firedOnDown = false
        var longPressRunnable: Runnable? = null
        var activePopup: PopupWindow? = null
        var activeVariantButtons: List<Pair<TextView, String>> = emptyList()
        var lastHoveredIndex = -1
        val cancelSlop = dp(36)

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    longPressFired = false
                    firedOnDown = false
                    activePopup = null
                    activeVariantButtons = emptyList()
                    lastHoveredIndex = -1
                    if (previewLabel != null) {
                        showKeyPreview(v, previewLabel)
                    }
                    if (prefs.fastTouchOnDown && onLongPress == null) {
                        firedOnDown = true
                        onTap()
                    }
                    if (!variants.isNullOrEmpty() || onLongPress != null) {
                        val runnable = Runnable {
                            longPressFired = true
                            v.isPressed = false
                            hideKeyPreview()
                            if (onLongPress != null) {
                                onLongPress()
                            } else if (!variants.isNullOrEmpty()) {
                                vibrateKey()
                                val shown = showVariantsPopup(v, variants)
                                activePopup = shown.first
                                activeVariantButtons = shown.second
                            }
                        }
                        longPressRunnable = runnable
                        mainHandler.postDelayed(runnable, prefs.longPressDelayMs.toLong())
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (activePopup != null) {
                        val rx = event.rawX.toInt()
                        val ry = event.rawY.toInt()
                        var hoveredIndex = -1
                        for ((idx, pair) in activeVariantButtons.withIndex()) {
                            val btn = pair.first
                            val loc = IntArray(2)
                            btn.getLocationOnScreen(loc)
                            val hit = rx in loc[0]..(loc[0] + btn.width) &&
                                ry in (loc[1] - dp(24))..(loc[1] + btn.height + dp(24))
                            if (hit) {
                                hoveredIndex = idx
                                break
                            }
                        }
                        if (hoveredIndex != lastHoveredIndex) {
                            lastHoveredIndex = hoveredIndex
                            val p = palette()
                            for ((idx, pair) in activeVariantButtons.withIndex()) {
                                val selected = idx == hoveredIndex
                                pair.first.background = keyDrawable(if (selected) "#0D9488" else p.keyBg, cornerDp = 8)
                                pair.first.setTextColor(Color.parseColor(if (selected) "#FFFFFF" else p.keyTextColor))
                            }
                        }
                    } else if (event.x < -cancelSlop || event.x > v.width + cancelSlop || event.y < -cancelSlop || event.y > v.height + cancelSlop) {
                        v.isPressed = false
                        hideKeyPreview()
                        longPressRunnable?.let { mainHandler.removeCallbacks(it) }
                        longPressRunnable = null
                        longPressFired = true
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    hideKeyPreview()
                    longPressRunnable?.let { mainHandler.removeCallbacks(it) }
                    longPressRunnable = null
                    val popup = activePopup
                    if (popup != null && popup.isShowing && activeVariantButtons.isNotEmpty()) {
                        val rx = event.rawX.toInt()
                        val ry = event.rawY.toInt()
                        val matched = activeVariantButtons.firstOrNull { (btn, _) ->
                            val loc = IntArray(2)
                            btn.getLocationOnScreen(loc)
                            rx in loc[0]..(loc[0] + btn.width) &&
                                ry in (loc[1] - dp(24))..(loc[1] + btn.height + dp(24))
                        }
                        if (matched != null) {
                            if (firedOnDown) {
                                handleBackspace(vibrate = false)
                            }
                            handleCharacterKey(matched.second)
                            popup.dismiss()
                            activePopup = null
                            activeVariantButtons = emptyList()
                        }
                    } else if (!longPressFired && !firedOnDown) {
                        onTap()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    hideKeyPreview()
                    longPressRunnable?.let { mainHandler.removeCallbacks(it) }
                    longPressRunnable = null
                    activePopup?.dismiss()
                    activePopup = null
                    activeVariantButtons = emptyList()
                    true
                }
                else -> false
            }
        }
    }

    private fun attachSpacebarTouch(
        view: View,
        onLongPress: (() -> Unit)? = null
    ) {
        var downX = 0f
        var lastStepX = 0f
        var didSwipe = false
        var longPressFired = false
        var longPressRunnable: Runnable? = null
        val stepPx = dp(14).toFloat().coerceAtLeast(18f)

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    downX = event.rawX
                    lastStepX = event.rawX
                    didSwipe = false
                    longPressFired = false
                    if (onLongPress != null) {
                        val r = Runnable {
                            longPressFired = true
                            v.isPressed = false
                            onLongPress()
                        }
                        longPressRunnable = r
                        mainHandler.postDelayed(r, prefs.longPressDelayMs.toLong())
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (prefs.spacebarCursorSwipe && !longPressFired) {
                        val dxTotal = event.rawX - downX
                        if (!didSwipe && kotlin.math.abs(dxTotal) > stepPx) {
                            didSwipe = true
                            longPressRunnable?.let { mainHandler.removeCallbacks(it) }
                            longPressRunnable = null
                            commitPendingBuffersRaw()
                            lastStepX = event.rawX
                        }
                        if (didSwipe) {
                            while (event.rawX - lastStepX >= stepPx) {
                                lastStepX += stepPx
                                sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
                                vibrateKey(lightOnly = true)
                            }
                            while (lastStepX - event.rawX >= stepPx) {
                                lastStepX -= stepPx
                                sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
                                vibrateKey(lightOnly = true)
                            }
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    longPressRunnable?.let { mainHandler.removeCallbacks(it) }
                    longPressRunnable = null
                    if (!didSwipe && !longPressFired) {
                        handleSpaceKey()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    longPressRunnable?.let { mainHandler.removeCallbacks(it) }
                    longPressRunnable = null
                    true
                }
                else -> false
            }
        }
    }

    private fun createBackspaceKey(bgHex: String, isNeonPill: Boolean = false): TextView {
        val p = palette()
        var downX = 0f
        var lastWordStepX = 0f
        var didSwipeWord = false
        val startThreshold = dp(28).toFloat()
        val wordStepPx = dp(26).toFloat().coerceAtLeast(24f)

        return TextView(this).apply {
            text = "⌫"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(p.fnTextColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            background = keyDrawable(
                bgHex,
                cornerDp = if (isNeonPill) p.pillCornerDp else p.keyCornerDp,
                strokeHex = p.keyStroke,
                pressedHex = p.keyPressedBg
            )
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        downX = event.rawX
                        lastWordStepX = event.rawX
                        didSwipeWord = false
                        handleBackspace()
                        startDeleteRepeat()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!didSwipeWord && downX - event.rawX > startThreshold) {
                            didSwipeWord = true
                            stopDeleteRepeat()
                            lastWordStepX = event.rawX
                            currentInputConnection?.let {
                                deleteWordBeforeCursor(it)
                                vibrateKey(lightOnly = true)
                            }
                        } else if (didSwipeWord) {
                            while (lastWordStepX - event.rawX >= wordStepPx) {
                                lastWordStepX -= wordStepPx
                                currentInputConnection?.let {
                                    deleteWordBeforeCursor(it)
                                    vibrateKey(lightOnly = true)
                                }
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        stopDeleteRepeat()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun startDeleteRepeat() {
        stopDeleteRepeat()
        val runnable = object : Runnable {
            override fun run() {
                handleBackspace()
                mainHandler.postDelayed(this, prefs.deleteRepeatIntervalMs)
            }
        }
        deleteRepeatRunnable = runnable
        mainHandler.postDelayed(runnable, prefs.longPressDelayMs.toLong())
    }

    private fun stopDeleteRepeat() {
        deleteRepeatRunnable?.let { mainHandler.removeCallbacks(it) }
        deleteRepeatRunnable = null
    }

    private fun getArabicLongPressVariants(key: String, hintText: String?): List<String>? {
        val digitAscii = when (hintText) {
            "١" -> "1"
            "٢" -> "2"
            "٣" -> "3"
            "٤" -> "4"
            "٥" -> "5"
            "٦" -> "6"
            "٧" -> "7"
            "٨" -> "8"
            "٩" -> "9"
            "٠" -> "0"
            else -> null
        }
        val extraLetters = when (key) {
            "ا" -> listOf("أ", "إ", "آ")
            "ل" -> listOf("لا", "لأ", "لإ")
            "ك" -> listOf("گ")
            "ج" -> listOf("@", "چ")
            "ه" -> listOf("ة")
            "ي" -> listOf("ى", "ئ")
            "ى" -> listOf("ئ", "ي")
            "ء" -> listOf("ئ", "ؤ")
            "و" -> listOf("ؤ")
            "ت" -> listOf("ة")
            else -> emptyList()
        }
        val combined = buildList {
            if (digitAscii != null) add(digitAscii)
            if (hintText != null && hintText != "أ" && hintText != "لا" && hintText != "گ" && hintText != "ئ") {
                add(hintText)
            }
            addAll(extraLetters)
        }.distinct()
        return combined.ifEmpty { null }
    }

    private fun showVariantsPopup(anchor: View, variants: List<String>): Pair<PopupWindow, List<Pair<TextView, String>>> {
        val p = palette()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = keyDrawable(p.rootBg, cornerDp = 12, strokeHex = p.hintColor)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val popup = PopupWindow(
            container,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(46),
            false
        ).apply {
            isOutsideTouchable = true
        }
        val buttons = mutableListOf<Pair<TextView, String>>()
        for (variant in variants) {
            val btn = TextView(this).apply {
                text = variant
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor(p.keyTextColor))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setPadding(dp(12), dp(4), dp(12), dp(4))
                background = keyDrawable(p.keyBg, cornerDp = 8)
                setOnClickListener {
                    handleCharacterKey(variant)
                    popup.dismiss()
                }
            }
            buttons.add(btn to variant)
            container.addView(
                btn,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                    setMargins(dp(2), 0, dp(2), 0)
                }
            )
        }
        popup.showAsDropDown(anchor, 0, -anchor.height - dp(50))
        return popup to buttons
    }

    private fun panelLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#9AA0A6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(4), dp(2), dp(4), dp(3))
        }
    }

    private fun panelChoiceButton(
        label: String,
        selected: Boolean,
        activeBg: String,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(if (selected) Color.WHITE else Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(5), dp(8), dp(5), dp(8))
            background = keyDrawable(
                bgHex = if (selected) activeBg else "#242629",
                cornerDp = 10,
                strokeHex = if (selected) "#FFFFFF" else "#383A3E"
            )
            setOnClickListener { onClick() }
        }
    }

    private fun equalWeightParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(2), 0, dp(2), 0)
        }
    }

    private fun panelRowParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 0, 0, dp(5))
        }
    }

    private fun weightedParams(weight: Float): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(dp(2), dp(2), dp(2), dp(3))
        }
    }

    private fun createActionChip(label: String, bgHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(11), dp(4), dp(11), dp(4))
            background = keyDrawable(bgHex, cornerDp = 14)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createInfoLabel(label: String, colorHex: String): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.parseColor(colorHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(6), 0, dp(6), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    private fun keyDrawable(
        bgHex: String,
        cornerDp: Int = 8,
        strokeHex: String? = null,
        pressedHex: String? = null
    ): Drawable {
        val radius = dp(cornerDp).toFloat()
        val strokePx = dp(1)
        val normalShape = GradientDrawable().apply {
            cornerRadius = radius
            setColor(Color.parseColor(bgHex))
            if (strokeHex != null) {
                setStroke(strokePx, Color.parseColor(strokeHex))
            }
        }
        val pressedColor = if (pressedHex != null) {
            Color.parseColor(pressedHex)
        } else {
            val base = Color.parseColor(bgHex)
            Color.rgb(
                ((Color.red(base) * 3 + 255) / 4).coerceAtMost(255),
                ((Color.green(base) * 3 + 255) / 4).coerceAtMost(255),
                ((Color.blue(base) * 3 + 255) / 4).coerceAtMost(255)
            )
        }
        val pressedShape = GradientDrawable().apply {
            cornerRadius = radius
            setColor(pressedColor)
            if (strokeHex != null) {
                setStroke(strokePx, Color.parseColor(strokeHex))
            }
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressedShape)
            addState(IntArray(0), normalShape)
        }
    }

    private fun vibrateKey(lightOnly: Boolean = false) {
        if (!lightOnly && prefs.soundOnKeypress) {
            cachedAudioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, -1f)
        }
        if (!prefs.vibrationEnabled) return
        val ms = if (lightOnly) {
            (prefs.vibrationStrengthMs / 2).coerceAtLeast(4)
        } else {
            prefs.vibrationStrengthMs
        }
        if (ms <= 0) return
        val vib = cachedVibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(ms.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(ms.toLong())
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * cachedDensity + 0.5f).toInt()
    }
}
