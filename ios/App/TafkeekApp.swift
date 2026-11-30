import AVFoundation
import Speech
import SwiftUI
import UIKit

@main
struct TafkeekApp: App {
    @StateObject private var vm = AppViewModel()

    var body: some Scene {
        WindowGroup {
            ContentView(vm: vm)
                .environment(\.layoutDirection, .rightToLeft)
                .onOpenURL { url in
                    if url.host == "voice" {
                        vm.startVoiceCapture()
                    }
                }
        }
    }
}

final class AppViewModel: ObservableObject {
    private let prefs = SharedPrefs.shared
    private let audioEngine = AVAudioEngine()
    private var recognitionRequest: SFSpeechAudioBufferRecognitionRequest?
    private var recognitionTask: SFSpeechRecognitionTask?

    @Published var mode: KeyboardMode = SharedPrefs.shared.mode
    @Published var size: KeyboardSize = SharedPrefs.shared.keyboardSize
    @Published var fastTouch: Bool = SharedPrefs.shared.fastTouchOnDown
    @Published var delayMs: Int = SharedPrefs.shared.longPressDelayMs
    @Published var autoCorrect: Bool = SharedPrefs.shared.autoCorrectEnabled
    @Published var unscrambleFilter: UnscrambleWordCountFilter = SharedPrefs.shared.unscrambleWordCountFilter

    @Published var testInput = ""
    @Published var splitPreview = ""
    @Published var unscrambleQuery = ""
    @Published var unscrambleResults: [String] = []
    @Published var gameQuery = ""
    @Published var gameResult = ""
    @Published var countrySearch = ""

    @Published var isListening = false
    @Published var voiceStatus = ""

    func savePrefs() {
        prefs.mode = mode
        prefs.keyboardSize = size
        prefs.fastTouchOnDown = fastTouch
        prefs.longPressDelayMs = delayMs
        prefs.autoCorrectEnabled = autoCorrect
        prefs.unscrambleWordCountFilter = unscrambleFilter
    }

    func updateUnscramble() {
        let q = unscrambleQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        if q.isEmpty {
            unscrambleResults = []
            return
        }
        unscrambleResults = UnscramblerEngine.shared
            .solve(q, maxResults: 12, wordCountFilter: unscrambleFilter)
            .map { $0.text }
    }

    func updateGame() {
        let q = gameQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        if q.isEmpty {
            gameResult = ""
            return
        }
        gameResult = WordGameRepository.parseAndSolve(
            q,
            fallbackConfigs: prefs.getAllGameCategoryConfigs(),
            separator: prefs.gameSeparator
        )?.formattedText ?? "اكتب حرفاً أو طلباً مثل: 2 ولد مفكك وبنت م"
    }

    func startVoiceCapture() {
        if isListening {
            stopVoiceCapture()
            return
        }
        SFSpeechRecognizer.requestAuthorization { [weak self] auth in
            DispatchQueue.main.async {
                guard auth == .authorized else {
                    self?.voiceStatus = "يرجى تفعيل إذن التعرف على الصوت من الإعدادات"
                    return
                }
                self?.beginRecording()
            }
        }
    }

    private func beginRecording() {
        stopVoiceCapture()
        guard let recognizer = SFSpeechRecognizer(locale: Locale(identifier: prefs.voiceLanguage)),
              recognizer.isAvailable else {
            voiceStatus = "خدمة الصوت غير متوفرة حالياً"
            return
        }

        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.record, mode: .measurement, options: .duckOthers)
            try session.setActive(true, options: .notifyOthersOnDeactivation)
        } catch {
            voiceStatus = "تعذّر فتح الميكروفون"
            return
        }

        let request = SFSpeechAudioBufferRecognitionRequest()
        request.shouldReportPartialResults = true
        recognitionRequest = request

        let inputNode = audioEngine.inputNode
        let format = inputNode.outputFormat(forBus: 0)
        inputNode.removeTap(onBus: 0)
        inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
            request.append(buffer)
        }

        audioEngine.prepare()
        try? audioEngine.start()
        isListening = true
        voiceStatus = "🎙️ تكلّم الآن..."

        recognitionTask = recognizer.recognitionTask(with: request) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self else { return }
                if let result {
                    let spoken = result.bestTranscription.formattedString
                    self.testInput = spoken
                    self.splitPreview = TextSplitter.splitText(spoken, wordSpacingMode: self.prefs.wordSpacingMode, patternMode: self.prefs.splitPatternMode)
                    if result.isFinal {
                        self.prefs.pendingVoiceText = spoken
                        UIPasteboard.general.string = self.splitPreview
                        self.stopVoiceCapture()
                        self.voiceStatus = "✅ تم الحفظ والنسخ — ارجع للتطبيق الآخر"
                    }
                }
                if error != nil {
                    self.stopVoiceCapture()
                }
            }
        }
    }

    func filteredCountries() -> [String] {
        if countrySearch.isEmpty {
            return CountryRepository.allCountries.prefix(20).map { "\($0.flag) \($0.nameAr) ← \($0.capitalAr)" }
        }
        return CountryRepository.search(countrySearch).prefix(25).map { "\($0.country.flag) \($0.displayCountry) ← \($0.displayCapital)" }
    }

    func stopVoiceCapture() {
        if audioEngine.isRunning {
            audioEngine.stop()
            audioEngine.inputNode.removeTap(onBus: 0)
        }
        recognitionRequest?.endAudio()
        recognitionRequest = nil
        recognitionTask?.cancel()
        recognitionTask = nil
        isListening = false
    }
}

struct ContentView: View {
    @ObservedObject var vm: AppViewModel

    var body: some View {
        NavigationView {
            Form {
                Section("1. تفعيل الكيبورد على الآيفون") {
                    Text("اذهب إلى: الإعدادات ← عام ← لوحة المفاتيح ← لوحات المفاتيح ← أضف لوحة مفاتيح جديدة ← اختر (كيبورد التفكيك والعواصم) وفعّل السماح بالوصول الكامل.")
                        .font(.footnote)
                    Button("فتح إعدادات الآيفون") {
                        if let url = URL(string: UIApplication.openSettingsURLString) {
                            UIApplication.shared.open(url)
                        }
                    }
                }

                Section("2. الإملاء الصوتي السريع") {
                    Button(vm.isListening ? "⏹ إيقاف التسجيل" : "🎤 تحدّث الآن") {
                        vm.startVoiceCapture()
                    }
                    if !vm.voiceStatus.isEmpty {
                        Text(vm.voiceStatus).foregroundColor(.teal)
                    }
                    if !vm.splitPreview.isEmpty {
                        Text(vm.splitPreview).foregroundColor(.green)
                    }
                }

                Section("3. التجربة والإعدادات") {
                    TextField("جرّب الكيبورد هنا...", text: $vm.testInput)
                    Picker("المود", selection: $vm.mode) {
                        ForEach(KeyboardMode.allCases, id: \.self) { m in
                            Text(m.labelAr).tag(m)
                        }
                    }
                    Picker("حجم الكيبورد", selection: $vm.size) {
                        ForEach(KeyboardSize.allCases, id: \.self) { s in
                            Text(s.labelAr).tag(s)
                        }
                    }
                    Toggle("لمس فوري عند الضغط", isOn: $vm.fastTouch)
                    Toggle("تصحيح تلقائي بالمسطرة", isOn: $vm.autoCorrect)
                    Picker("مدة الضغط", selection: $vm.delayMs) {
                        ForEach([150, 220, 320, 450], id: \.self) { ms in
                            Text("\(ms)ms").tag(ms)
                        }
                    }
                }
                .onChange(of: vm.mode) { _ in vm.savePrefs() }
                .onChange(of: vm.size) { _ in vm.savePrefs() }
                .onChange(of: vm.fastTouch) { _ in vm.savePrefs() }
                .onChange(of: vm.autoCorrect) { _ in vm.savePrefs() }
                .onChange(of: vm.delayMs) { _ in vm.savePrefs() }

                Section("4. حل الكلمات المبعثرة") {
                    Picker("عدد الكلمات", selection: $vm.unscrambleFilter) {
                        ForEach(UnscrambleWordCountFilter.allCases, id: \.self) { f in
                            Text(f.labelAr).tag(f)
                        }
                    }
                    .pickerStyle(.segmented)
                    .onChange(of: vm.unscrambleFilter) { _ in
                        vm.savePrefs()
                        vm.updateUnscramble()
                    }
                    TextField("اكتب أو الصق الحروف المبعثرة...", text: $vm.unscrambleQuery)
                        .onChange(of: vm.unscrambleQuery) { _ in vm.updateUnscramble() }
                    ForEach(vm.unscrambleResults, id: \.self) { sol in
                        Text(sol).foregroundColor(.mint)
                    }
                }

                Section("5. أوتوبيس كومبليت") {
                    TextField("اكتب حرفاً أو طلباً مثل: 2 ولد مفكك وبنت م", text: $vm.gameQuery)
                        .onChange(of: vm.gameQuery) { _ in vm.updateGame() }
                    if !vm.gameResult.isEmpty {
                        Text(vm.gameResult).foregroundColor(.purple)
                    }
                }

                Section("6. دليل الدول والعواصم (\(CountryRepository.allCountries.count))") {
                    TextField("ابحث بأول 3 حروف...", text: $vm.countrySearch)
                    ForEach(vm.filteredCountries(), id: \.self) { item in
                        Text(item)
                    }
                }
            }
            .navigationTitle("كيبورد التفكيك")
        }
        .navigationViewStyle(.stack)
    }
}
