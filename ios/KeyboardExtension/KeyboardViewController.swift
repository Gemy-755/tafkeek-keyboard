import UIKit

final class KeyboardViewController: UIInputViewController {

    private enum LayoutPage {
        case arabic, english, numbers, symbols
    }

    private let prefs = SharedPrefs.shared
    private var currentPage: LayoutPage = .arabic
    private var isShiftOn = false
    private var isSettingsOpen = false
    private var isSentenceBufferOpen = false
    private var isGameCommandOpen = false

    private var sentenceBuffer = ""
    private var gameCommandBuffer = ""
    private var capitalComposingBuffer = ""
    private var normalComposingBuffer = ""
    private var gameLetterBuffer = ""
    private var unscrambleBuffer = ""

    private var clipboardAutoSolutions: [UnscrambleSolution] = []
    private var lastAutoSolvedClipboard: String?

    private var lastCapitalUndo: (String, String)?
    private var lastAutoCorrectUndo: (String, String)?
    private var lastCalcUndo: (String, String)?
    private var statusMessage = ""

    private var heightConstraint: NSLayoutConstraint?
    private let topBarScroll = UIScrollView()
    private let topBarStack = UIStackView()
    private let keysStack = UIStackView()
    private let settingsScroll = UIScrollView()
    private let settingsStack = UIStackView()
    private let systemBar = UIStackView()
    private let modeStatusButton = UIButton(type: .system)

    private var deleteStartTimer: Timer?
    private var deleteRepeatTimer: Timer?

    private let bgDark = UIColor(red: 0x1C / 255.0, green: 0x1C / 255.0, blue: 0x1E / 255.0, alpha: 1)
    private let keyLetterBg = UIColor(red: 0x4A / 255.0, green: 0x4A / 255.0, blue: 0x4C / 255.0, alpha: 1)
    private let keyFnBg = UIColor(red: 0x2C / 255.0, green: 0x2C / 255.0, blue: 0x2E / 255.0, alpha: 1)
    private let dividerColor = UIColor(red: 0x3A / 255.0, green: 0x3A / 255.0, blue: 0x3C / 255.0, alpha: 1)

    override func viewDidLoad() {
        super.viewDidLoad()
        currentPage = prefs.keyboardLanguage == "EN" ? .english : .arabic
        setupUI()
        DispatchQueue.global(qos: .userInitiated).async {
            UnscramblerEngine.shared.warmUp()
        }
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        updateHeightConstraint()
        if let voiceText = prefs.pendingVoiceText, !voiceText.isEmpty {
            prefs.pendingVoiceText = nil
            handleVoiceResult(voiceText)
        }
        if prefs.mode == .unscramble {
            refreshUnscrambleFromClipboard(force: false)
        }
        rebuildKeys()
        updateTopBar()
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        stopDeleteTimers()
        commitPendingBuffersRaw()
    }

    private func setupUI() {
        view.backgroundColor = bgDark
        view.semanticContentAttribute = .forceLeftToRight

        let root = UIStackView()
        root.axis = .vertical
        root.spacing = 4
        root.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(root)

        NSLayoutConstraint.activate([
            root.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 3),
            root.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -3),
            root.topAnchor.constraint(equalTo: view.topAnchor, constant: 4),
            root.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -2)
        ])

        // Top Predictive / Solutions Bar (36pt)
        topBarScroll.showsHorizontalScrollIndicator = false
        topBarScroll.heightAnchor.constraint(equalToConstant: 36).isActive = true
        topBarStack.axis = .horizontal
        topBarStack.alignment = .center
        topBarStack.spacing = 6
        topBarStack.translatesAutoresizingMaskIntoConstraints = false
        topBarScroll.addSubview(topBarStack)
        NSLayoutConstraint.activate([
            topBarStack.leadingAnchor.constraint(equalTo: topBarScroll.leadingAnchor, constant: 4),
            topBarStack.trailingAnchor.constraint(equalTo: topBarScroll.trailingAnchor, constant: -4),
            topBarStack.topAnchor.constraint(equalTo: topBarScroll.topAnchor),
            topBarStack.bottomAnchor.constraint(equalTo: topBarScroll.bottomAnchor),
            topBarStack.heightAnchor.constraint(equalTo: topBarScroll.heightAnchor)
        ])
        root.addArrangedSubview(topBarScroll)

        // Keys Area
        keysStack.axis = .vertical
        keysStack.spacing = 7
        root.addArrangedSubview(keysStack)

        // In-Keyboard Settings Panel
        settingsScroll.isHidden = true
        settingsScroll.showsVerticalScrollIndicator = true
        settingsStack.axis = .vertical
        settingsStack.spacing = 6
        settingsStack.translatesAutoresizingMaskIntoConstraints = false
        settingsScroll.addSubview(settingsStack)
        NSLayoutConstraint.activate([
            settingsStack.leadingAnchor.constraint(equalTo: settingsScroll.leadingAnchor, constant: 4),
            settingsStack.trailingAnchor.constraint(equalTo: settingsScroll.trailingAnchor, constant: -4),
            settingsStack.topAnchor.constraint(equalTo: settingsScroll.topAnchor, constant: 4),
            settingsStack.bottomAnchor.constraint(equalTo: settingsScroll.bottomAnchor, constant: -4),
            settingsStack.widthAnchor.constraint(equalTo: settingsScroll.widthAnchor, constant: -8)
        ])
        root.addArrangedSubview(settingsScroll)

        // Bottom iOS System Bar: [🌐] [Mode Pill] [🎙️]
        systemBar.axis = .horizontal
        systemBar.alignment = .center
        systemBar.distribution = .equalCentering
        systemBar.heightAnchor.constraint(equalToConstant: 36).isActive = true

        let globeBtn = UIButton(type: .system)
        globeBtn.setTitle("🌐", for: .normal)
        globeBtn.titleLabel?.font = .systemFont(ofSize: 22)
        globeBtn.tintColor = .white
        globeBtn.addTarget(self, action: #selector(onGlobeTapped), for: .touchUpInside)

        modeStatusButton.setTitleColor(.white, for: .normal)
        modeStatusButton.titleLabel?.font = .boldSystemFont(ofSize: 13)
        modeStatusButton.backgroundColor = keyFnBg
        modeStatusButton.layer.cornerRadius = 14
        modeStatusButton.contentEdgeInsets = UIEdgeInsets(top: 5, left: 12, bottom: 5, right: 12)
        modeStatusButton.addTarget(self, action: #selector(onSettingsToggleTapped), for: .touchUpInside)

        let micBtn = UIButton(type: .system)
        micBtn.setTitle("🎙️", for: .normal)
        micBtn.titleLabel?.font = .systemFont(ofSize: 21)
        micBtn.tintColor = .white
        micBtn.addTarget(self, action: #selector(onMicTapped), for: .touchUpInside)

        systemBar.addArrangedSubview(globeBtn)
        systemBar.addArrangedSubview(modeStatusButton)
        systemBar.addArrangedSubview(micBtn)
        root.addArrangedSubview(systemBar)

        updateHeightConstraint()
    }

    private func updateHeightConstraint() {
        let totalHeight = 40 + (prefs.keyboardSize.rowHeight * 4) + 21 + 40
        if let hc = heightConstraint {
            hc.constant = totalHeight
        } else {
            let hc = view.heightAnchor.constraint(equalToConstant: totalHeight)
            hc.priority = .defaultHigh
            hc.isActive = true
            heightConstraint = hc
        }
    }

    @objc private func onGlobeTapped() {
        advanceToNextInputMode()
    }

    @objc private func onSettingsToggleTapped() {
        isSettingsOpen.toggle()
        keysStack.isHidden = isSettingsOpen
        settingsScroll.isHidden = !isSettingsOpen
        if isSettingsOpen {
            rebuildSettingsPanel()
        }
        updateTopBar()
    }

    @objc private func onMicTapped() {
        if let url = URL(string: "tafkeek://voice") {
            openURLFromExtension(url)
        }
    }

    private func openURLFromExtension(_ url: URL) {
        var responder: UIResponder? = self
        let selector = Selector(("openURL:"))
        while let current = responder {
            if current.responds(to: selector) {
                current.perform(selector, with: url)
                break
            }
            responder = current.next
        }
    }

    // MARK: - Keyboards Matching Uploaded iOS Arabic Screenshot

    private func rebuildKeys() {
        keysStack.arrangedSubviews.forEach { $0.removeFromSuperview() }
        updateHeightConstraint()
        switch currentPage {
        case .arabic: buildArabicKeyboard()
        case .english: buildEnglishKeyboard()
        case .numbers: buildNumberPadKeyboard()
        case .symbols: buildSymbolsKeyboard()
        }
    }

    private func buildArabicKeyboard() {
        let rowH = prefs.keyboardSize.rowHeight
        // Exact iPhone Arabic layout from user's screenshot:
        // Row 1 (11): ض ص ث ق ف غ ع ه خ ح ج
        addKeyRow(["ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"], height: rowH)
        // Row 2 (11): ش س ي ب ل ا ت ن م ك ة
        addKeyRow(["ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ة"], height: rowH)

        // Row 3 (9 + Backspace): ء ظ ط ذ د ز ر و ى ⌫
        let row3 = createRowStack(height: rowH)
        for k in ["ء", "ظ", "ط", "ذ", "د", "ز", "ر", "و", "ى"] {
            let btn = makeCharKey(k)
            row3.addArrangedSubview(btn)
        }
        let bk = makeBackspaceKey()
        bk.widthAnchor.constraint(equalToConstant: 44).isActive = true
        row3.addArrangedSubview(bk)
        keysStack.addArrangedSubview(row3)

        // Row 4: ١٢٣ | ⚙️ | [ مسافة ع ] | ً | ↵
        let row4 = createRowStack(height: rowH)
        let numBtn = makeFnKey("١٢٣", width: 46) { [weak self] in
            self?.currentPage = .numbers
            self?.rebuildKeys()
        }
        let gearOrLangBtn = makeFnKey("⚙️", width: 42) { [weak self] in
            self?.onSettingsToggleTapped()
        }
        let spaceBtn = makeCharKey("ع", bg: keyLetterBg, fontSize: 15, customTitle: "ع") { [weak self] in
            self?.handleSpaceKey()
        }
        let tashkeelBtn = makeCharKey("ً", bg: keyFnBg, fontSize: 17)
        let enterBtn = makeFnKey("↵", width: 66) { [weak self] in
            self?.handleEnterKey()
        }

        row4.addArrangedSubview(numBtn)
        row4.addArrangedSubview(gearOrLangBtn)
        row4.addArrangedSubview(spaceBtn)
        row4.addArrangedSubview(tashkeelBtn)
        row4.addArrangedSubview(enterBtn)
        tashkeelBtn.widthAnchor.constraint(equalToConstant: 42).isActive = true
        keysStack.addArrangedSubview(row4)
    }

    private func buildEnglishKeyboard() {
        let rowH = prefs.keyboardSize.rowHeight
        let r1 = ["q", "w", "e", "r", "t", "y", "u", "i", "o", "p"].map { isShiftOn ? $0.uppercased() : $0 }
        let r2 = ["a", "s", "d", "f", "g", "h", "j", "k", "l"].map { isShiftOn ? $0.uppercased() : $0 }
        let r3 = ["z", "x", "c", "v", "b", "n", "m"].map { isShiftOn ? $0.uppercased() : $0 }

        addKeyRow(r1, height: rowH)
        addKeyRow(r2, height: rowH, inset: 14)

        let row3 = createRowStack(height: rowH)
        let shift = makeFnKey(isShiftOn ? "⬆" : "⇧", width: 42) { [weak self] in
            self?.isShiftOn.toggle()
            self?.rebuildKeys()
        }
        row3.addArrangedSubview(shift)
        r3.forEach { row3.addArrangedSubview(makeCharKey($0)) }
        let bk = makeBackspaceKey()
        bk.widthAnchor.constraint(equalToConstant: 42).isActive = true
        row3.addArrangedSubview(bk)
        keysStack.addArrangedSubview(row3)

        let row4 = createRowStack(height: rowH)
        let numBtn = makeFnKey("123", width: 46) { [weak self] in
            self?.currentPage = .numbers
            self?.rebuildKeys()
        }
        let langBtn = makeFnKey("ع", width: 42) { [weak self] in
            self?.prefs.keyboardLanguage = "AR"
            self?.currentPage = .arabic
            self?.rebuildKeys()
        }
        let spaceBtn = makeCharKey("space", bg: keyLetterBg, fontSize: 15, customTitle: "space") { [weak self] in
            self?.handleSpaceKey()
        }
        let dotBtn = makeCharKey(".", bg: keyFnBg)
        let enterBtn = makeFnKey("↵", width: 66) { [weak self] in
            self?.handleEnterKey()
        }
        dotBtn.widthAnchor.constraint(equalToConstant: 40).isActive = true
        row4.addArrangedSubview(numBtn)
        row4.addArrangedSubview(langBtn)
        row4.addArrangedSubview(spaceBtn)
        row4.addArrangedSubview(dotBtn)
        row4.addArrangedSubview(enterBtn)
        keysStack.addArrangedSubview(row4)
    }

    private func buildNumberPadKeyboard() {
        let rowH = prefs.keyboardSize.rowHeight
        addKeyRow(["1", "2", "3", "+", "-", "*"], height: rowH)
        addKeyRow(["4", "5", "6", "/", "%", "="], height: rowH)

        let row3 = createRowStack(height: rowH)
        for k in ["7", "8", "9", "(", ")", "."] {
            row3.addArrangedSubview(makeCharKey(k))
        }
        let bk = makeBackspaceKey()
        bk.widthAnchor.constraint(equalToConstant: 46).isActive = true
        row3.addArrangedSubview(bk)
        keysStack.addArrangedSubview(row3)

        let row4 = createRowStack(height: rowH)
        let backLetters = makeFnKey(prefs.keyboardLanguage == "EN" ? "ABC" : "أبج", width: 52) { [weak self] in
            guard let self else { return }
            self.currentPage = self.prefs.keyboardLanguage == "EN" ? .english : .arabic
            self.rebuildKeys()
        }
        let symBtn = makeFnKey("#+=", width: 46) { [weak self] in
            self?.currentPage = .symbols
            self?.rebuildKeys()
        }
        let zeroBtn = makeCharKey("0")
        let spaceBtn = makeCharKey("مسافة", bg: keyLetterBg, fontSize: 15, customTitle: "مسافة") { [weak self] in
            self?.handleSpaceKey()
        }
        let enterBtn = makeFnKey("↵", width: 66) { [weak self] in
            self?.handleEnterKey()
        }
        row4.addArrangedSubview(backLetters)
        row4.addArrangedSubview(symBtn)
        row4.addArrangedSubview(zeroBtn)
        row4.addArrangedSubview(spaceBtn)
        row4.addArrangedSubview(enterBtn)
        keysStack.addArrangedSubview(row4)
    }

    private func buildSymbolsKeyboard() {
        let rowH = prefs.keyboardSize.rowHeight
        addKeyRow(["@", "#", "$", "&", "-", "+", "(", ")", "/"], height: rowH)
        addKeyRow(["*", "\"", "'", ":", ";", "!", "؟", "،", "."], height: rowH)

        let row3 = createRowStack(height: rowH)
        for k in ["~", "|", "^", "=", "{", "}", "[", "]"] {
            row3.addArrangedSubview(makeCharKey(k))
        }
        let bk = makeBackspaceKey()
        bk.widthAnchor.constraint(equalToConstant: 44).isActive = true
        row3.addArrangedSubview(bk)
        keysStack.addArrangedSubview(row3)

        let row4 = createRowStack(height: rowH)
        let backLetters = makeFnKey(prefs.keyboardLanguage == "EN" ? "ABC" : "أبج", width: 54) { [weak self] in
            guard let self else { return }
            self.currentPage = self.prefs.keyboardLanguage == "EN" ? .english : .arabic
            self.rebuildKeys()
        }
        let numBtn = makeFnKey("123", width: 46) { [weak self] in
            self?.currentPage = .numbers
            self?.rebuildKeys()
        }
        let spaceBtn = makeCharKey("مسافة", bg: keyLetterBg, fontSize: 15, customTitle: "مسافة") { [weak self] in
            self?.handleSpaceKey()
        }
        let enterBtn = makeFnKey("↵", width: 66) { [weak self] in
            self?.handleEnterKey()
        }
        row4.addArrangedSubview(backLetters)
        row4.addArrangedSubview(numBtn)
        row4.addArrangedSubview(spaceBtn)
        row4.addArrangedSubview(enterBtn)
        keysStack.addArrangedSubview(row4)
    }

    private func addKeyRow(_ keys: [String], height: CGFloat, inset: CGFloat = 0) {
        let row = createRowStack(height: height)
        if inset > 0 {
            row.isLayoutMarginsRelativeArrangement = true
            row.layoutMargins = UIEdgeInsets(top: 0, left: inset, bottom: 0, right: inset)
        }
        for k in keys {
            row.addArrangedSubview(makeCharKey(k))
        }
        keysStack.addArrangedSubview(row)
    }

    private func createRowStack(height: CGFloat) -> UIStackView {
        let s = UIStackView()
        s.axis = .horizontal
        s.spacing = 4
        s.distribution = .fillEqually
        s.heightAnchor.constraint(equalToConstant: height).isActive = true
        return s
    }

    private func makeCharKey(
        _ text: String,
        bg: UIColor? = nil,
        fontSize: CGFloat? = nil,
        customTitle: String? = nil,
        action: (() -> Void)? = nil
    ) -> UIButton {
        let btn = TouchKeyButton(
            title: customTitle ?? text,
            bgColor: bg ?? keyLetterBg,
            fontSize: fontSize ?? prefs.keyboardSize.keyFontSize,
            fastTouchOnDown: prefs.fastTouchOnDown,
            longPressSeconds: TimeInterval(prefs.longPressDelayMs) / 1000.0
        ) { [weak self] in
            if let action {
                action()
            } else {
                self?.handleCharacterKey(text)
                if self?.currentPage == .english && self?.isShiftOn == true {
                    self?.isShiftOn = false
                    self?.rebuildKeys()
                }
            }
        }
        return btn
    }

    private func makeFnKey(_ title: String, width: CGFloat, action: @escaping () -> Void) -> UIButton {
        let btn = TouchKeyButton(
            title: title,
            bgColor: keyFnBg,
            fontSize: 16,
            fastTouchOnDown: prefs.fastTouchOnDown,
            longPressSeconds: TimeInterval(prefs.longPressDelayMs) / 1000.0,
            onTap: action
        )
        btn.widthAnchor.constraint(equalToConstant: width).isActive = true
        return btn
    }

    private func makeBackspaceKey() -> UIButton {
        let btn = UIButton(type: .system)
        btn.setTitle("⌫", for: .normal)
        btn.setTitleColor(.white, for: .normal)
        btn.titleLabel?.font = .systemFont(ofSize: 19)
        btn.backgroundColor = keyFnBg
        btn.layer.cornerRadius = 5
        btn.addTarget(self, action: #selector(onBackspaceDown), for: .touchDown)
        btn.addTarget(self, action: #selector(onBackspaceUp), for: [.touchUpInside, .touchUpOutside, .touchCancel])
        return btn
    }

    @objc private func onBackspaceDown() {
        handleBackspace()
        stopDeleteTimers()
        let delay = TimeInterval(prefs.longPressDelayMs) / 1000.0
        deleteStartTimer = Timer.scheduledTimer(withTimeInterval: delay, repeats: false) { [weak self] _ in
            guard let self else { return }
            self.deleteRepeatTimer = Timer.scheduledTimer(withTimeInterval: self.prefs.deleteRepeatIntervalSeconds, repeats: true) { [weak self] _ in
                self?.handleBackspace()
            }
        }
    }

    @objc private func onBackspaceUp() {
        stopDeleteTimers()
    }

    private func stopDeleteTimers() {
        deleteStartTimer?.invalidate()
        deleteStartTimer = nil
        deleteRepeatTimer?.invalidate()
        deleteRepeatTimer = nil
    }

    // MARK: - Core Input Handling

    private func handleCharacterKey(_ text: String) {
        if prefs.mode == .split && isSentenceBufferOpen {
            sentenceBuffer.append(text)
            updateTopBar()
            return
        }
        if prefs.mode == .wordGame && isGameCommandOpen {
            gameCommandBuffer.append(text)
            updateTopBar()
            return
        }
        if text == "=" && currentPage == .numbers {
            if let eval = evaluateBeforeCursor() {
                replaceExpressionWithResult(eval)
                return
            }
        }

        switch prefs.mode {
        case .split:
            let prev = textDocumentProxy.documentContextBeforeInput?.last
            textDocumentProxy.insertText(TextSplitter.formatKeyForLiveSplit(charBeforeCursor: prev, keyText: text))
            statusMessage = ""
        case .capitals:
            if text.allSatisfy({ $0.isLetter }) {
                lastCapitalUndo = nil
                capitalComposingBuffer.append(text)
                let matches = CountryRepository.search(capitalComposingBuffer)
                if prefs.autoReplaceCapital && shouldAutoReplace(capitalComposingBuffer, matches: matches) {
                    let top = matches[0]
                    deleteChars(capitalComposingBuffer.count - 1)
                    textDocumentProxy.insertText(top.displayCapital)
                    lastCapitalUndo = (capitalComposingBuffer, top.displayCapital)
                    capitalComposingBuffer = ""
                    statusMessage = "\(top.country.flag) \(top.displayCountry) ← \(top.displayCapital)"
                } else {
                    textDocumentProxy.insertText(text)
                    statusMessage = ""
                }
            } else {
                capitalComposingBuffer = ""
                textDocumentProxy.insertText(text)
            }
        case .wordGame:
            if text.count == 1, let ch = text.first, WordGameRepository.normalizeLetter(ch) != nil, gameLetterBuffer.isEmpty {
                if let sol = WordGameRepository.solve(letter: ch, configs: prefs.getAllGameCategoryConfigs(), separator: prefs.gameSeparator),
                   prefs.wordGameAutoInsert {
                    textDocumentProxy.insertText(sol.formattedText)
                    statusMessage = "🎯 \(sol.letter)"
                } else {
                    gameLetterBuffer = text
                    textDocumentProxy.insertText(text)
                }
            } else {
                gameLetterBuffer.append(text)
                textDocumentProxy.insertText(text)
            }
        case .unscramble:
            unscrambleBuffer.append(text)
            textDocumentProxy.insertText(text)
        case .calculator:
            lastCalcUndo = nil
            textDocumentProxy.insertText(text)
        case .normal:
            if text.allSatisfy({ $0.isLetter || $0 == "'" }) {
                lastAutoCorrectUndo = nil
                normalComposingBuffer.append(text)
                textDocumentProxy.insertText(text)
            } else {
                commitNormalWithAutoCorrect(trailingText: text)
            }
        }
        updateTopBar()
    }

    private func commitNormalWithAutoCorrect(trailingText: String) {
        var word = normalComposingBuffer
        normalComposingBuffer = ""
        if word.isEmpty, trailingText == " ", let before = textDocumentProxy.documentContextBeforeInput {
            let tail = before.reversed().prefix(while: { $0.isLetter || $0 == "'" })
            word = String(tail.reversed())
        }
        if prefs.autoCorrectEnabled, word.count >= 2, let corrected = AutoCorrector.autoCorrectWord(word), corrected != word {
            deleteChars(word.count)
            textDocumentProxy.insertText(corrected + trailingText)
            lastAutoCorrectUndo = (word, corrected + trailingText)
            statusMessage = "✓ \(word) ← \(corrected)"
        } else {
            textDocumentProxy.insertText(trailingText)
        }
    }

    private func handleSpaceKey() {
        if prefs.mode == .split && isSentenceBufferOpen {
            if prefs.autoCorrectEnabled {
                let parts = sentenceBuffer.split(separator: " ", omittingEmptySubsequences: false)
                if let last = parts.last, let corrected = AutoCorrector.autoCorrectWord(String(last)) {
                    sentenceBuffer.removeLast(last.count)
                    sentenceBuffer.append(corrected)
                }
            }
            sentenceBuffer.append(" ")
            updateTopBar()
            return
        }
        if prefs.mode == .wordGame && isGameCommandOpen {
            gameCommandBuffer.append(" ")
            updateTopBar()
            return
        }
        switch prefs.mode {
        case .split:
            let sp = prefs.wordSpacingMode == .doubleSpace ? "  " : " "
            if let last = textDocumentProxy.documentContextBeforeInput?.last, last.isWhitespace {
                if prefs.wordSpacingMode == .doubleSpace { textDocumentProxy.insertText(" ") }
            } else {
                textDocumentProxy.insertText(sp)
            }
        case .capitals:
            if !capitalComposingBuffer.isEmpty {
                let matches = CountryRepository.search(capitalComposingBuffer)
                if let top = matches.first, capitalComposingBuffer.count >= 2 {
                    deleteChars(capitalComposingBuffer.count)
                    textDocumentProxy.insertText(top.displayCapital + " ")
                    lastCapitalUndo = (capitalComposingBuffer, top.displayCapital)
                    statusMessage = "\(top.country.flag) \(top.displayCountry) ← \(top.displayCapital)"
                } else {
                    textDocumentProxy.insertText(" ")
                }
                capitalComposingBuffer = ""
            } else {
                textDocumentProxy.insertText(" ")
            }
        case .wordGame:
            if !gameLetterBuffer.isEmpty,
               let sol = WordGameRepository.parseAndSolve(gameLetterBuffer, fallbackConfigs: prefs.getAllGameCategoryConfigs(), separator: prefs.gameSeparator) {
                deleteChars(gameLetterBuffer.count)
                textDocumentProxy.insertText(sol.formattedText)
                gameLetterBuffer = ""
            } else {
                gameLetterBuffer = ""
                textDocumentProxy.insertText(" ")
            }
        case .unscramble:
            if !unscrambleBuffer.isEmpty {
                unscrambleBuffer.append(" ")
                textDocumentProxy.insertText(" ")
            } else {
                textDocumentProxy.insertText(" ")
            }
        case .calculator:
            if let eval = evaluateBeforeCursor() {
                replaceExpressionWithResult(eval)
            } else {
                textDocumentProxy.insertText(" ")
            }
        case .normal:
            commitNormalWithAutoCorrect(trailingText: " ")
        }
        updateTopBar()
    }

    private func handleBackspace() {
        if prefs.mode == .split && isSentenceBufferOpen {
            if !sentenceBuffer.isEmpty { sentenceBuffer.removeLast() }
            updateTopBar()
            return
        }
        if prefs.mode == .wordGame && isGameCommandOpen {
            if !gameCommandBuffer.isEmpty { gameCommandBuffer.removeLast() }
            updateTopBar()
            return
        }
        if !capitalComposingBuffer.isEmpty { capitalComposingBuffer.removeLast() }
        if !normalComposingBuffer.isEmpty { normalComposingBuffer.removeLast() }
        if !gameLetterBuffer.isEmpty { gameLetterBuffer.removeLast() }
        if !unscrambleBuffer.isEmpty { unscrambleBuffer.removeLast() }
        textDocumentProxy.deleteBackward()
        updateTopBar()
    }

    private func handleEnterKey() {
        if prefs.mode == .split && isSentenceBufferOpen {
            let processed = prefs.autoCorrectEnabled ? AutoCorrector.autoCorrectSentence(sentenceBuffer) : sentenceBuffer
            let split = TextSplitter.splitText(processed, wordSpacingMode: prefs.wordSpacingMode)
            if !split.isEmpty { textDocumentProxy.insertText(split) }
            sentenceBuffer = ""
            isSentenceBufferOpen = false
            updateTopBar()
            return
        }
        if prefs.mode == .wordGame && isGameCommandOpen {
            if let sol = WordGameRepository.parseAndSolve(gameCommandBuffer, fallbackConfigs: prefs.getAllGameCategoryConfigs(), separator: prefs.gameSeparator) {
                textDocumentProxy.insertText(sol.formattedText)
                gameCommandBuffer = ""
                isGameCommandOpen = false
            }
            updateTopBar()
            return
        }
        if prefs.mode == .unscramble && !unscrambleBuffer.isEmpty {
            if let top = UnscramblerEngine.shared.solve(unscrambleBuffer, maxResults: 12, wordCountFilter: prefs.unscrambleWordCountFilter).first {
                deleteChars(unscrambleBuffer.count)
                textDocumentProxy.insertText(top.text)
                unscrambleBuffer = ""
                updateTopBar()
                return
            }
        }
        if prefs.mode == .calculator, let eval = evaluateBeforeCursor() {
            replaceExpressionWithResult(eval)
            return
        }
        if prefs.mode == .normal && !normalComposingBuffer.isEmpty {
            commitNormalWithAutoCorrect(trailingText: "")
        }
        commitPendingBuffersRaw()
        textDocumentProxy.insertText("\n")
        updateTopBar()
    }

    private func handleVoiceResult(_ spoken: String) {
        switch prefs.mode {
        case .split:
            let processed = prefs.autoCorrectEnabled ? AutoCorrector.autoCorrectSentence(spoken) : spoken
            textDocumentProxy.insertText(TextSplitter.splitText(processed, wordSpacingMode: prefs.wordSpacingMode))
        case .capitals:
            if let match = CountryRepository.findByVoiceQuery(spoken) {
                textDocumentProxy.insertText(match.displayCapital)
            } else {
                textDocumentProxy.insertText(spoken)
            }
        case .wordGame:
            if let sol = WordGameRepository.parseAndSolve(spoken, fallbackConfigs: prefs.getAllGameCategoryConfigs(), separator: prefs.gameSeparator) {
                textDocumentProxy.insertText(sol.formattedText)
            }
        case .unscramble:
            if let top = UnscramblerEngine.shared.solve(spoken, maxResults: 12, wordCountFilter: prefs.unscrambleWordCountFilter).first {
                textDocumentProxy.insertText(top.text)
            }
        case .calculator, .normal:
            let processed = prefs.autoCorrectEnabled ? AutoCorrector.autoCorrectSentence(spoken) : spoken
            textDocumentProxy.insertText(processed)
        }
    }

    private func evaluateBeforeCursor() -> MathEvalResult? {
        MathEvaluator.evaluateTrailingExpression(textDocumentProxy.documentContextBeforeInput ?? "")
    }

    private func replaceExpressionWithResult(_ eval: MathEvalResult) {
        deleteChars(eval.expression.count)
        textDocumentProxy.insertText(eval.formattedResult)
        lastCalcUndo = (eval.expression, eval.formattedResult)
        statusMessage = "🧮 \(eval.expression) = \(eval.formattedResult)"
        updateTopBar()
    }

    private func shouldAutoReplace(_ query: String, matches: [CountryMatch]) -> Bool {
        guard query.count >= 3, !matches.isEmpty else { return false }
        if matches.count == 1 { return true }
        return matches.filter { $0.score >= 1000 }.count == 1
    }

    private func deleteChars(_ count: Int) {
        guard count > 0 else { return }
        for _ in 0..<count {
            textDocumentProxy.deleteBackward()
        }
    }

    private func commitPendingBuffersRaw() {
        capitalComposingBuffer = ""
        normalComposingBuffer = ""
        gameLetterBuffer = ""
        unscrambleBuffer = ""
    }

    private func refreshUnscrambleFromClipboard(force: Bool) {
        guard let clip = UIPasteboard.general.string?.trimmingCharacters(in: .whitespacesAndNewlines), !clip.isEmpty else { return }
        if !force && clip == lastAutoSolvedClipboard { return }
        lastAutoSolvedClipboard = clip
        clipboardAutoSolutions = UnscramblerEngine.shared.solve(clip, maxResults: 12, wordCountFilter: prefs.unscrambleWordCountFilter)
    }

    // MARK: - Top Bar & Settings Panel

    private func updateTopBar() {
        topBarStack.arrangedSubviews.forEach { $0.removeFromSuperview() }
        modeStatusButton.setTitle("⚙️ \(prefs.mode.labelAr)", for: .normal)

        if currentPage == .numbers || prefs.mode == .calculator, let eval = evaluateBeforeCursor() {
            addTopChip("🧮 \(eval.formattedResult)", bg: UIColor.systemBlue) { [weak self] in
                self?.replaceExpressionWithResult(eval)
            }
        }

        switch prefs.mode {
        case .split:
            if isSentenceBufferOpen {
                addTopChip("✅ فكك", bg: .systemTeal) { [weak self] in self?.handleEnterKey() }
                addTopChip("✕", bg: keyFnBg) { [weak self] in
                    self?.isSentenceBufferOpen = false
                    self?.sentenceBuffer = ""
                    self?.updateTopBar()
                }
                addTopLabel(sentenceBuffer.isEmpty ? "اكتب جملة عادية..." : sentenceBuffer)
            } else {
                addTopChip("📝 جملة", bg: .systemTeal) { [weak self] in
                    self?.isSentenceBufferOpen = true
                    self?.isSettingsOpen = false
                    self?.keysStack.isHidden = false
                    self?.settingsScroll.isHidden = true
                    self?.updateTopBar()
                }
                addTopChip("📋 الحافظة", bg: keyFnBg) { [weak self] in
                    guard let self, let clip = UIPasteboard.general.string else { return }
                    let proc = self.prefs.autoCorrectEnabled ? AutoCorrector.autoCorrectSentence(clip) : clip
                    self.textDocumentProxy.insertText(TextSplitter.splitText(proc, wordSpacingMode: self.prefs.wordSpacingMode))
                }
                addTopLabel(statusMessage.isEmpty ? "مود التفكيك: اكتب أو اضغط 🎙️" : statusMessage)
            }
        case .capitals:
            if !capitalComposingBuffer.isEmpty {
                let matches = CountryRepository.search(capitalComposingBuffer).prefix(8)
                for m in matches {
                    addTopChip("\(m.country.flag) \(m.displayCountry) ← \(m.displayCapital)", bg: .systemOrange) { [weak self] in
                        guard let self else { return }
                        self.deleteChars(self.capitalComposingBuffer.count)
                        self.textDocumentProxy.insertText(m.displayCapital)
                        self.capitalComposingBuffer = ""
                        self.updateTopBar()
                    }
                }
            } else {
                addTopLabel(statusMessage.isEmpty ? "اكتب أول 3 حروف من أي دولة" : statusMessage)
            }
        case .wordGame:
            if isGameCommandOpen {
                if let sol = WordGameRepository.parseAndSolve(gameCommandBuffer, fallbackConfigs: prefs.getAllGameCategoryConfigs(), separator: prefs.gameSeparator) {
                    addTopChip("✅ \(sol.formattedText)", bg: .systemPurple) { [weak self] in self?.handleEnterKey() }
                }
                addTopChip("✕", bg: keyFnBg) { [weak self] in
                    self?.isGameCommandOpen = false
                    self?.gameCommandBuffer = ""
                    self?.updateTopBar()
                }
                addTopLabel(gameCommandBuffer.isEmpty ? "اكتب مثلاً: 2 ولد مفكك وبنت م" : gameCommandBuffer)
            } else if !gameLetterBuffer.isEmpty,
                      let sol = WordGameRepository.parseAndSolve(gameLetterBuffer, fallbackConfigs: prefs.getAllGameCategoryConfigs(), separator: prefs.gameSeparator) {
                addTopChip("✅ \(sol.formattedText)", bg: .systemPurple) { [weak self] in
                    guard let self else { return }
                    self.deleteChars(self.gameLetterBuffer.count)
                    self.textDocumentProxy.insertText(sol.formattedText)
                    self.gameLetterBuffer = ""
                    self.updateTopBar()
                }
            } else {
                addTopChip("✍️ طلب حر", bg: .systemPurple) { [weak self] in
                    self?.isGameCommandOpen = true
                    self?.isSettingsOpen = false
                    self?.keysStack.isHidden = false
                    self?.settingsScroll.isHidden = true
                    self?.updateTopBar()
                }
                addTopLabel("اكتب حرفاً عربياً")
            }
        case .unscramble:
            let filter = prefs.unscrambleWordCountFilter
            addTopChip("🔢 \(filter.labelAr)", bg: .systemGreen) { [weak self] in
                guard let self else { return }
                let all = UnscrambleWordCountFilter.allCases
                let nextIdx = ((all.firstIndex(of: filter) ?? 0) + 1) % all.count
                self.prefs.unscrambleWordCountFilter = all[nextIdx]
                self.refreshUnscrambleFromClipboard(force: true)
                self.updateTopBar()
            }
            if !unscrambleBuffer.isEmpty {
                let sols = UnscramblerEngine.shared.solve(unscrambleBuffer, maxResults: 12, wordCountFilter: filter)
                for s in sols {
                    addTopChip("✅ \(s.text)", bg: .systemTeal) { [weak self] in
                        guard let self else { return }
                        self.deleteChars(self.unscrambleBuffer.count)
                        self.textDocumentProxy.insertText(s.text)
                        self.unscrambleBuffer = ""
                        self.clipboardAutoSolutions = []
                        self.updateTopBar()
                    }
                }
            } else if !clipboardAutoSolutions.isEmpty {
                for s in clipboardAutoSolutions {
                    addTopChip("📋 \(s.text)", bg: .systemTeal) { [weak self] in
                        self?.textDocumentProxy.insertText(s.text)
                        self?.clipboardAutoSolutions = []
                        self?.updateTopBar()
                    }
                }
                addTopChip("✕", bg: keyFnBg) { [weak self] in
                    self?.clipboardAutoSolutions = []
                    self?.updateTopBar()
                }
            } else {
                addTopChip("📋 الحافظة", bg: keyFnBg) { [weak self] in
                    self?.refreshUnscrambleFromClipboard(force: true)
                    self?.updateTopBar()
                }
                addTopLabel("انسخ الحروف أو اكتبها هنا")
            }
        case .calculator:
            addTopLabel(statusMessage.isEmpty ? "اكتب العملية مثل 25*4 ثم =" : statusMessage)
        case .normal:
            if !normalComposingBuffer.isEmpty {
                let res = AutoCorrector.suggest(normalComposingBuffer)
                for sug in res.suggestions {
                    addTopChip(sug, bg: keyFnBg) { [weak self] in
                        guard let self else { return }
                        self.deleteChars(self.normalComposingBuffer.count)
                        self.textDocumentProxy.insertText(sug + " ")
                        self.normalComposingBuffer = ""
                        self.updateTopBar()
                    }
                }
            } else {
                for word in ["يا", "أنا", "ما"] {
                    addTopChip(word, bg: .clear) { [weak self] in
                        self?.textDocumentProxy.insertText(word + " ")
                    }
                }
            }
        }
    }

    private func rebuildSettingsPanel() {
        settingsStack.arrangedSubviews.forEach { $0.removeFromSuperview() }

        let title = UILabel()
        title.text = "⚙️ إعدادات الكيبورد"
        title.textColor = .white
        title.font = .boldSystemFont(ofSize: 15)
        title.textAlignment = .right
        settingsStack.addArrangedSubview(title)

        // Modes
        let r1 = makeSettingsRow([
            ("تفكيك", prefs.mode == .split, { [weak self] in self?.selectMode(.split) }),
            ("عواصم", prefs.mode == .capitals, { [weak self] in self?.selectMode(.capitals) }),
            ("عادي", prefs.mode == .normal, { [weak self] in self?.selectMode(.normal) })
        ])
        let r2 = makeSettingsRow([
            ("أوتوبيس", prefs.mode == .wordGame, { [weak self] in self?.selectMode(.wordGame) }),
            ("مبعثرة", prefs.mode == .unscramble, { [weak self] in self?.selectMode(.unscramble) }),
            ("حاسبة", prefs.mode == .calculator, { [weak self] in self?.selectMode(.calculator) })
        ])
        settingsStack.addArrangedSubview(r1)
        settingsStack.addArrangedSubview(r2)

        // Size
        let szRow = makeSettingsRow(KeyboardSize.allCases.map { sz in
            ("حجم: \(sz.labelAr)", prefs.keyboardSize == sz, { [weak self] in
                self?.prefs.keyboardSize = sz
                self?.rebuildKeys()
                self?.rebuildSettingsPanel()
            })
        })
        settingsStack.addArrangedSubview(szRow)

        // Touch sensitivity & Auto-correct
        let touchRow = makeSettingsRow([
            ("⚡ لمس فوري", prefs.fastTouchOnDown, { [weak self] in
                self?.prefs.fastTouchOnDown = true
                self?.rebuildKeys()
                self?.rebuildSettingsPanel()
            }),
            ("👆 لمس قياسي", !prefs.fastTouchOnDown, { [weak self] in
                self?.prefs.fastTouchOnDown = false
                self?.rebuildKeys()
                self?.rebuildSettingsPanel()
            }),
            ("تصحيح بالمسطرة", prefs.autoCorrectEnabled, { [weak self] in
                self?.prefs.autoCorrectEnabled.toggle()
                self?.rebuildSettingsPanel()
            })
        ])
        settingsStack.addArrangedSubview(touchRow)

        let delayRow = makeSettingsRow([150, 220, 320, 450].map { ms in
            ("\(ms)ms", prefs.longPressDelayMs == ms, { [weak self] in
                self?.prefs.longPressDelayMs = ms
                self?.rebuildSettingsPanel()
            })
        })
        settingsStack.addArrangedSubview(delayRow)

        // Word game per-category controls when active
        if prefs.mode == .wordGame {
            for cat in GameCategory.allCases {
                let c = prefs.getGameCategoryCount(cat)
                let sp = prefs.getGameCategorySplit(cat)
                let catRow = makeSettingsRow([
                    ("\(cat.labelAr): \(c)", c > 0, { [weak self] in
                        self?.prefs.setGameCategoryCount(cat, count: (c + 1) % 3)
                        self?.rebuildSettingsPanel()
                    }),
                    (sp ? "مفكك" : "عادي", sp, { [weak self] in
                        self?.prefs.setGameCategorySplit(cat, split: !sp)
                        self?.rebuildSettingsPanel()
                    })
                ])
                settingsStack.addArrangedSubview(catRow)
            }
        }

        let closeBtn = UIButton(type: .system)
        closeBtn.setTitle("✓ رجوع للكيبورد", for: .normal)
        closeBtn.setTitleColor(.white, for: .normal)
        closeBtn.titleLabel?.font = .boldSystemFont(ofSize: 14)
        closeBtn.backgroundColor = .systemBlue
        closeBtn.layer.cornerRadius = 10
        closeBtn.heightAnchor.constraint(equalToConstant: 36).isActive = true
        closeBtn.addTarget(self, action: #selector(onSettingsToggleTapped), for: .touchUpInside)
        settingsStack.addArrangedSubview(closeBtn)
    }

    private func selectMode(_ mode: KeyboardMode) {
        commitPendingBuffersRaw()
        prefs.mode = mode
        if mode == .calculator {
            currentPage = .numbers
            isSettingsOpen = false
            keysStack.isHidden = false
            settingsScroll.isHidden = true
            rebuildKeys()
        } else {
            if mode == .unscramble { refreshUnscrambleFromClipboard(force: false) }
            rebuildSettingsPanel()
        }
        updateTopBar()
    }

    private func makeSettingsRow(_ items: [(String, Bool, () -> Void)]) -> UIStackView {
        let row = UIStackView()
        row.axis = .horizontal
        row.spacing = 6
        row.distribution = .fillEqually
        for (title, active, handler) in items {
            let btn = ActionButton(title: title, onTap: handler)
            btn.setTitleColor(.white, for: .normal)
            btn.titleLabel?.font = .boldSystemFont(ofSize: 12)
            btn.backgroundColor = active ? .systemTeal : keyFnBg
            btn.layer.cornerRadius = 8
            btn.heightAnchor.constraint(equalToConstant: 32).isActive = true
            row.addArrangedSubview(btn)
        }
        return row
    }

    private func addTopChip(_ title: String, bg: UIColor, handler: @escaping () -> Void) {
        let btn = ActionButton(title: title, onTap: handler)
        btn.setTitleColor(.white, for: .normal)
        btn.titleLabel?.font = .boldSystemFont(ofSize: 13)
        btn.backgroundColor = bg
        btn.layer.cornerRadius = 12
        btn.contentEdgeInsets = UIEdgeInsets(top: 4, left: 10, bottom: 4, right: 10)
        topBarStack.addArrangedSubview(btn)
    }

    private func addTopLabel(_ text: String) {
        let lbl = UILabel()
        lbl.text = text
        lbl.textColor = .lightGray
        lbl.font = .systemFont(ofSize: 13)
        topBarStack.addArrangedSubview(lbl)
    }
}

private final class ActionButton: UIButton {
    private let onTap: () -> Void
    init(title: String, onTap: @escaping () -> Void) {
        self.onTap = onTap
        super.init(frame: .zero)
        setTitle(title, for: .normal)
        addTarget(self, action: #selector(handleTap), for: .touchUpInside)
    }
    required init?(coder: NSCoder) { fatalError() }
    @objc private func handleTap() { onTap() }
}

private final class TouchKeyButton: UIButton {
    private let onTap: () -> Void
    private let fastTouchOnDown: Bool
    private let normalBg: UIColor

    init(
        title: String,
        bgColor: UIColor,
        fontSize: CGFloat,
        fastTouchOnDown: Bool,
        longPressSeconds: TimeInterval,
        onTap: @escaping () -> Void
    ) {
        self.onTap = onTap
        self.fastTouchOnDown = fastTouchOnDown
        self.normalBg = bgColor
        super.init(frame: .zero)
        setTitle(title, for: .normal)
        setTitleColor(.white, for: .normal)
        titleLabel?.font = .systemFont(ofSize: fontSize)
        backgroundColor = bgColor
        layer.cornerRadius = 5
        layer.shadowColor = UIColor.black.cgColor
        layer.shadowOffset = CGSize(width: 0, height: 1)
        layer.shadowOpacity = 0.4
        layer.shadowRadius = 0
        if fastTouchOnDown {
            addTarget(self, action: #selector(handleTap), for: .touchDown)
        } else {
            addTarget(self, action: #selector(handleTap), for: .touchUpInside)
        }
        addTarget(self, action: #selector(highlightDown), for: .touchDown)
        addTarget(self, action: #selector(highlightUp), for: [.touchUpInside, .touchUpOutside, .touchCancel])
    }

    required init?(coder: NSCoder) { fatalError() }

    @objc private func handleTap() { onTap() }
    @objc private func highlightDown() { alpha = 0.7 }
    @objc private func highlightUp() { alpha = 1.0 }
}
