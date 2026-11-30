import XCTest
@testable import TafkeekKeyboardiOS

final class TafkeekCoreTests: XCTestCase {

    func testTextSplitter() {
        XCTAssertEqual(
            TextSplitter.splitText("السلام عليكم ورحمه", wordSpacingMode: .singleSpace),
            "ا ل س ل ا م ع ل ي ك م و ر ح م ه"
        )
        XCTAssertEqual(
            TextSplitter.splitText("السلام عليكم", wordSpacingMode: .doubleSpace),
            "ا ل س ل ا م  ع ل ي ك م"
        )
        XCTAssertEqual(
            TextSplitter.splitText("السلام عليكم ورحمه", wordSpacingMode: .singleSpace, patternMode: .firstSolidRestSplit),
            "السلام ع ل ي ك م و ر ح م ه"
        )
        XCTAssertEqual(
            TextSplitter.splitText("السلام عليكم ورحمه", wordSpacingMode: .singleSpace, patternMode: .allSplitLastSolid),
            "ا ل س ل ا م ع ل ي ك م ورحمه"
        )
        XCTAssertEqual(
            TextSplitter.splitText("السلام عليكم ورحمه", wordSpacingMode: .singleSpace, patternMode: .firstSplitRestSolid),
            "ا ل س ل ا م عليكم ورحمه"
        )
    }

    func testCountryThreeLetterLookup() {
        XCTAssertGreaterThanOrEqual(CountryRepository.allCountries.count, 195)
        XCTAssertEqual(CountryRepository.search("فرن").first?.displayCapital, "باريس")
        XCTAssertEqual(CountryRepository.search("سعو").first?.displayCapital, "الرياض")
        XCTAssertEqual(CountryRepository.search("egy").first?.displayCapital, "Cairo")
    }

    func testAutoCorrectorAndMath() {
        XCTAssertEqual(AutoCorrector.autoCorrectWord("هاذا"), "هذا")
        XCTAssertEqual(AutoCorrector.autoCorrectWord("teh"), "the")
        XCTAssertTrue(AutoCorrector.suggest("السل").suggestions.contains("السلام"))
        XCTAssertEqual(MathEvaluator.evaluateTrailingExpression("25*4")?.formattedResult, "100")
        XCTAssertEqual(MathEvaluator.evaluateTrailingExpression("٢٥×٤")?.formattedResult, "100")
    }

    func testWordGameWithoutLabelsAndPerCategorySplit() {
        let cfg: [GameCategory: GameCategoryConfig] = [
            .boy: GameCategoryConfig(count: 2, split: true),
            .girl: GameCategoryConfig(count: 1, split: false)
        ]
        let sol = WordGameRepository.solve(letter: "م", configs: cfg)
        XCTAssertEqual(sol?.formattedText, "م ح م د م ص ط ف ى مريم")

        let parsed = WordGameRepository.parseAndSolve("2 ولد مفكك وبنت و جماد مفكك م", fallbackConfigs: cfg)
        XCTAssertEqual(parsed?.formattedText, "م ح م د م ص ط ف ى مريم م ف ت ا ح")
    }

    func testUnscramblerSingleMultiAndFilter() {
        let one = UnscramblerEngine.shared.solve("ط س غ ه ي ا م ك و ة ن ر ي", wordCountFilter: .one)
        XCTAssertTrue(one.contains(where: { $0.text == "كهرومغناطيسية" && $0.wordCount == 1 }))

        let two = UnscramblerEngine.shared.solve("( ا ا م د ش ل ر م )", wordCountFilter: .two)
        XCTAssertTrue(two.contains(where: { $0.text == "دمار شامل" && $0.wordCount == 2 }))

        let three = UnscramblerEngine.shared.solve("ق ب ت ل ي م ا ب ت ك", wordCountFilter: .three)
        XCTAssertTrue(!three.isEmpty && three.allSatisfy { $0.wordCount == 3 })

        let ottoman = UnscramblerEngine.shared.solve("ط ع ا ر ث ة م ل ي ا ب و ن إ ا م ر ل ة ا", wordCountFilter: .two)
        XCTAssertTrue(ottoman.contains(where: { $0.text == "الإمبراطورة العثمانية" && $0.wordCount == 2 }))
    }

    func testNextWordPredictionAndClipboardHistory() {
        XCTAssertTrue(AutoCorrector.predictNextWords("السلام ").contains("عليكم"))
        XCTAssertTrue(AutoCorrector.predictNextWords("السلام عليكم ").contains("ورحمة"))
        XCTAssertTrue(AutoCorrector.predictNextWords("how ", preferEnglish: true).contains("are"))

        AutoCorrector.recordBigram(previousWord: "تطبيق", nextWord: "رائع")
        XCTAssertEqual(AutoCorrector.predictNextWords("تطبيق ").first, "رائع")
    }

    func testNumberTransformerAndFlagsSplitSolid() {
        XCTAssertEqual(NumberTransformer.transformDigits("56", mode: .reverseOnly), "65")
        XCTAssertEqual(NumberTransformer.transformDigits("456", mode: .reverseOnly), "654")
        XCTAssertEqual(NumberTransformer.transformDigits("45", mode: .solidPlusReverse), "4554")
        XCTAssertEqual(NumberTransformer.transformDigits("456", mode: .solidPlusReverse), "456654")
        XCTAssertEqual(NumberTransformer.transformDigits("124656", mode: .pairDots), "12.46.56")

        let flagRes = CountryRepository.formatFlagsSplitAndSolid("🇪🇬🇱🇧")
        XCTAssertEqual(flagRes?.formattedText, "م ص ر لبنان")
    }
}
