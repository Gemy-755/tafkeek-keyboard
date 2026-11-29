import Foundation

public enum GameCategory: String, CaseIterable {
    case boy = "BOY"
    case girl = "GIRL"
    case animal = "ANIMAL"
    case plant = "PLANT"
    case object = "OBJECT"
    case country = "COUNTRY"

    public var labelAr: String {
        switch self {
        case .boy: return "ولد"
        case .girl: return "بنت"
        case .animal: return "حيوان"
        case .plant: return "نبات"
        case .object: return "جماد"
        case .country: return "بلد"
        }
    }
}

public struct GameCategoryConfig {
    public var count: Int
    public var split: Bool

    public init(count: Int = 1, split: Bool = false) {
        self.count = count
        self.split = split
    }
}

public struct LetterWordBank {
    public let boys: [String]
    public let girls: [String]
    public let animals: [String]
    public let plants: [String]
    public let objects: [String]
    public let countries: [String]

    public func get(_ category: GameCategory) -> [String] {
        switch category {
        case .boy: return boys
        case .girl: return girls
        case .animal: return animals
        case .plant: return plants
        case .object: return objects
        case .country: return countries
        }
    }
}

public struct GameQuerySolution {
    public let letter: Character
    public let formattedText: String
    public let itemsByCategory: [GameCategory: [String]]
}

public enum WordGameRepository {
    public static let allArabicLetters: [Character] = [
        "ا", "ب", "ت", "ث", "ج", "ح", "خ", "د", "ذ", "ر", "ز", "س", "ش", "ص",
        "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ك", "ل", "م", "ن", "ه", "و", "ي"
    ]

    private static let letterNameToChar: [String: Character] = [
        "الف": "ا", "الالف": "ا", "ألف": "ا", "الألف": "ا",
        "باء": "ب", "الباء": "ب", "تاء": "ت", "التاء": "ت",
        "ثاء": "ث", "الثاء": "ث", "جيم": "ج", "الجيم": "ج",
        "حاء": "ح", "الحاء": "ح", "خاء": "خ", "الخاء": "خ",
        "دال": "د", "الدال": "د", "ذال": "ذ", "الذال": "ذ",
        "راء": "ر", "الراء": "ر", "زاي": "ز", "الزاي": "ز", "زين": "ز", "الزين": "ز",
        "سين": "س", "السين": "س", "شين": "ش", "الشين": "ش",
        "صاد": "ص", "الصاد": "ص", "ضاد": "ض", "الضاد": "ض",
        "طاء": "ط", "الطاء": "ط", "ظاء": "ظ", "الظاء": "ظ",
        "عين": "ع", "العين": "ع", "غين": "غ", "الغين": "غ",
        "فاء": "ف", "الفاء": "ف", "قاف": "ق", "القاف": "ق",
        "كاف": "ك", "الكاف": "ك", "لام": "ل", "اللام": "ل",
        "ميم": "م", "الميم": "م", "نون": "ن", "النون": "ن",
        "هاء": "ه", "الهاء": "ه", "واو": "و", "الواو": "و",
        "ياء": "ي", "الياء": "ي"
    ]

    private static let bank: [Character: LetterWordBank] = [
        "ا": LetterWordBank(boys: ["أحمد", "إبراهيم", "أسامة", "أشرف", "أنس", "أيمن"], girls: ["أميرة", "أسماء", "آية", "إيمان", "أمل", "أروى"], animals: ["أسد", "أرنب", "أخطبوط", "أفعى", "إوزة", "إبل"], plants: ["أناناس", "أرز", "أفوكادو", "أقحوان", "أترج", "إجاص"], objects: ["إبريق", "إبرة", "أريكة", "أرجوحة", "ألبوم", "أسطوانة"], countries: ["ألمانيا", "أمريكا", "أستراليا", "إيطاليا", "إسبانيا", "الأردن"]),
        "ب": LetterWordBank(boys: ["باسم", "بلال", "بدر", "بهاء", "بشار", "بكر"], girls: ["بسمة", "بثينة", "بدور", "بيان", "بتول", "بشرى"], animals: ["بطة", "بقرة", "بومة", "ببغاء", "بطريق", "بعوضة"], plants: ["برتقال", "بطيخ", "بصل", "باذنجان", "بقدونس", "بندق"], objects: ["باب", "بيت", "برميل", "بطانية", "برواز", "بالون"], countries: ["البرازيل", "البحرين", "بلجيكا", "بريطانيا", "برتغال", "بولندا"]),
        "ت": LetterWordBank(boys: ["تامر", "تميم", "توفيق", "تيم", "تركي", "تحسين"], girls: ["تهاني", "تسنيم", "تغريد", "تالا", "تقوى", "تيماء"], animals: ["تمساح", "تيس", "تونة", "تنين", "ترسة", "تدمر"], plants: ["تفاح", "تمر", "توت", "تين", "ترمس", "تبغ"], objects: ["تلفاز", "تاج", "تمثال", "تلسكوب", "تذكرة", "تابوت"], countries: ["تونس", "تركيا", "تايلاند", "تنزانيا", "تشيلي", "تايوان"]),
        "ث": LetterWordBank(boys: ["ثامر", "ثابت", "ثائر", "ثروت", "ثواب", "ثقيف"], girls: ["ثريا", "ثناء", "ثراء", "ثواب", "ثنية", "ثمال"], animals: ["ثعلب", "ثعبان", "ثور", "ثيتل", "ثديي", "ثعلب الماء"], plants: ["ثوم", "ثيل", "ثمام", "ثمر", "ثفاء", "ثندة"], objects: ["ثلاجة", "ثوب", "ثريا", "ثقل", "ثقب", "ثغرة"], countries: ["ثول", "ثمود", "ثادق", "ثقيف", "ثريبان", "ثاج"]),
        "ج": LetterWordBank(boys: ["جمال", "جابر", "جاسم", "جلال", "جهاد", "جواد"], girls: ["جميلة", "جمانة", "جهاد", "جوري", "جنان", "جود"], animals: ["جمل", "جاموس", "جراد", "جرذ", "جرو", "جندب"], plants: ["جزر", "جوافة", "جرجير", "جوز", "جلجلان", "جميز"], objects: ["جرس", "جسر", "جدار", "جريدة", "جورب", "جوال"], countries: ["الجزائر", "جورجيا", "جيبوتي", "جامايكا", "جزر القمر", "جنوب أفريقيا"]),
        "ح": LetterWordBank(boys: ["حسن", "حسين", "حسام", "حازم", "حمد", "حمزة"], girls: ["حنان", "حليمة", "حلا", "حنين", "حبيبة", "حور"], animals: ["حصان", "حمار", "حوت", "حمامة", "حلزون", "حرباء"], plants: ["حمص", "حلبة", "حنطة", "حناء", "حنظل", "حبق"], objects: ["حقيبة", "حذاء", "حبل", "حجر", "حائط", "حاسوب"], countries: ["حلب", "حيفا", "حمص", "حماة", "حضرموت", "حائل"]),
        "خ": LetterWordBank(boys: ["خالد", "خليل", "خلف", "خليفة", "خطاب", "خير"], girls: ["خديجة", "خلود", "خولة", "خيرية", "خزامى", "خميسة"], animals: ["خروف", "خنزير", "خفاش", "خنفساء", "خيل", "خلد"], plants: ["خيار", "خس", "خوخ", "خردل", "خروب", "خزامى"], objects: ["خاتم", "خيمة", "خشب", "خزانة", "خريطة", "خنجر"], countries: ["الخرطوم", "خيبر", "خان يونس", "خورفكان", "خميس مشيط", "الخبر"]),
        "د": LetterWordBank(boys: ["داود", "درويش", "داني", "دهام", "دليل", "دياب"], girls: ["داليا", "دينا", "دعاء", "دلال", "دانة", "درة"], animals: ["دب", "ديك", "دجاجة", "دلفين", "دودة", "دبور"], plants: ["دراق", "دفلى", "دوم", "دارسين", "دلب", "دخن"], objects: ["دفتر", "دولاب", "درج", "دلو", "دبوس", "دراجة"], countries: ["الدنمارك", "دمشق", "دبي", "الدوحة", "دبلن", "دومينيكا"]),
        "ذ": LetterWordBank(boys: ["ذياب", "ذكي", "ذو الفقار", "ذاكر", "ذيب", "ذؤيب"], girls: ["ذكرى", "ذهبية", "ذكية", "ذات النطاقين", "ذؤابة", "ذمام"], animals: ["ذئب", "ذبابة", "ذر", "ذعرة", "ذيل الفرس", "ذيب"], plants: ["ذرة", "ذفر", "ذؤنون", "ذرق", "ذرو", "ذرة صفراء"], objects: ["ذهب", "ذراع", "ذخيرة", "ذيل", "ذقن", "ذرة غبار"], countries: ["ذمار", "ذهب", "ذوق مكايل", "ذو الكفل", "ذات عرق", "ذيبان"]),
        "ر": LetterWordBank(boys: ["رامي", "رائد", "رشيد", "رمزي", "رضا", "ريان"], girls: ["رنا", "ريم", "رانيا", "رحاب", "رقية", "روان"], animals: ["راكون", "رنة", "رخ", "روبيان", "رمك", "رهدن"], plants: ["رمان", "ريحان", "رز", "رطب", "رشاد", "رجلة"], objects: ["رسالة", "رف", "رمح", "راديو", "رباط", "رأس"], countries: ["روسيا", "رومانيا", "الرياض", "الرباط", "روما", "رواندا"]),
        "ز": LetterWordBank(boys: ["زياد", "زيد", "زكريا", "زاهر", "زهير", "زين"], girls: ["زينب", "زهرة", "زينة", "زمزم", "زهراء", "زكية"], animals: ["زرافة", "زرزور", "زنبور", "زاحف", "زريقاء", "زبدية"], plants: ["زيتون", "زنجبيل", "زعتر", "زعفران", "زبيب", "زنبق"], objects: ["زجاج", "زر", "زورق", "زلاجة", "زهرية", "زناد"], countries: ["زامبيا", "زمبابوي", "زغرتا", "زحلة", "زنجبار", "زوريخ"]),
        "س": LetterWordBank(boys: ["سامي", "سعيد", "سالم", "سيف", "سلمان", "سمير"], girls: ["سارة", "سلمى", "سماح", "سعاد", "سوسن", "سندس"], animals: ["سمكة", "سلحفاة", "سنجاب", "سرطان", "سحلية", "سنونو"], plants: ["سبانخ", "سمسم", "سفرجل", "سدر", "سنديان", "سلق"], objects: ["ساعة", "سيارة", "سرير", "سكين", "سجادة", "سلم"], countries: ["السعودية", "سوريا", "السودان", "السويد", "سويسرا", "السنغال"]),
        "ش": LetterWordBank(boys: ["شادي", "شريف", "شهاب", "شاكر", "شوقي", "شعيب"], girls: ["شيماء", "شروق", "شهد", "شذى", "شادية", "شمس"], animals: ["شبل", "شمبانزي", "شاهين", "شرغوف", "شحرور", "شبوط"], plants: ["شاي", "شمام", "شعير", "شوفان", "شبت", "شمندر"], objects: ["شباك", "شمعة", "شوكة", "شنطة", "شاشة", "شراع"], countries: ["الشارقة", "شيكاغو", "شنغهاي", "شبوة", "شرم الشيخ", "شقراء"]),
        "ص": LetterWordBank(boys: ["صلاح", "صالح", "صابر", "صفوان", "صخر", "صادق"], girls: ["صابرين", "صفاء", "صباح", "صبا", "صديقة", "صالحة"], animals: ["صقر", "صرصور", "صدفة", "صل", "صرد", "صعوة"], plants: ["صبار", "صنوبر", "صفصاف", "صعتر", "صويا", "صمغ"], objects: ["صحن", "صندوق", "صاروخ", "صورة", "صابون", "صخرة"], countries: ["الصين", "الصومال", "صنعاء", "صيدا", "صور", "صفاقس"]),
        "ض": LetterWordBank(boys: ["ضياء", "ضاري", "ضرار", "ضاحي", "ضيف", "ضرغام"], girls: ["ضحى", "ضي", "ضامنة", "ضوية", "ضافية", "ضياء"], animals: ["ضفدع", "ضبع", "ضب", "ضأن", "ضرغام", "ضربان"], plants: ["ضريع", "ضرم", "ضرو", "ضمران", "ضعف", "ضيمران"], objects: ["ضرس", "ضوء", "ضفيرة", "ضمادة", "ضريح", "ضغط"], countries: ["ضباء", "الضفة", "ضهور الشوير", "الضالع", "ضمد", "ضرما"]),
        "ط": LetterWordBank(boys: ["طارق", "طلال", "طه", "طاهر", "طلعت", "طيب"], girls: ["طيف", "طيبة", "طاهرة", "طروب", "طفلة", "طالبة"], animals: ["طاووس", "طائر", "طنطور", "طيطوي", "طحلوب", "طوقان"], plants: ["طماطم", "طرفاء", "طلح", "طباق", "طرخشقون", "طحلب"], objects: ["طاولة", "طائرة", "طبل", "طبق", "طوب", "طابع"], countries: ["طرابلس", "طوكيو", "طهران", "طنجة", "طنطا", "طاجيكستان"]),
        "ظ": LetterWordBank(boys: ["ظافر", "ظهير", "ظبيان", "ظلام", "ظفر", "ظليم"], girls: ["ظبية", "ظلال", "ظريفة", "ظافرة", "ظفيرة", "ظليلة"], animals: ["ظبي", "ظليم", "ظربان", "ظؤار", "ظلف", "ظبي الريم"], plants: ["ظفرة", "ظيان", "ظرب", "ظل", "ظفراء", "ظلامة"], objects: ["ظرف", "ظفر", "ظل", "ظلام", "ظهر", "ظمأ"], countries: ["ظفار", "الظهران", "الظاهرية", "ظهران الجنوب", "ظلم", "ظباء"]),
        "ع": LetterWordBank(boys: ["علي", "عمر", "عماد", "عادل", "عبدالله", "عصام"], girls: ["عبير", "عائشة", "علا", "عفاف", "علياء", "عهود"], animals: ["عصفور", "عنكبوت", "عقرب", "عجل", "عنزة", "عقاب"], plants: ["عنب", "عدس", "عسلوج", "عرقسوس", "عود", "عباد الشمس"], objects: ["علبة", "علم", "عمود", "عجلة", "عقد", "عصا"], countries: ["العراق", "عمان", "عجمان", "عدن", "عكا", "عنابة"]),
        "غ": LetterWordBank(boys: ["غسان", "غيث", "غالب", "غانم", "غريب", "غياث"], girls: ["غادة", "غدير", "غزل", "غفران", "غالية", "غيداء"], animals: ["غزال", "غراب", "غوريلا", "غرير", "غرنوق", "غواص"], plants: ["غار", "غاف", "غرقد", "غصن", "غبيراء", "غلثى"], objects: ["غرفة", "غطاء", "غسالة", "غراء", "غيمة", "غواصة"], countries: ["غانا", "غينيا", "غزة", "الغابون", "غواتيمالا", "غرناطة"]),
        "ف": LetterWordBank(boys: ["فهد", "فيصل", "فؤاد", "فادي", "فارس", "فوزي"], girls: ["فاطمة", "فرح", "فدوى", "فيروز", "فريال", "فاتن"], animals: ["فيل", "فهد", "فأر", "فراشة", "فرس", "فقمة"], plants: ["فراولة", "فول", "فجل", "فلفل", "فستق", "فطر"], objects: ["فستان", "فنجان", "فرن", "فأس", "فانوس", "فرشاة"], countries: ["فرنسا", "فلسطين", "فنلندا", "الفلبين", "فنزويلا", "فيجي"]),
        "ق": LetterWordBank(boys: ["قاسم", "قصي", "قيس", "قتيبة", "قدري", "قطز"], girls: ["قمر", "قطر الندى", "قسمة", "قوت", "قدسية", "قنوت"], animals: ["قط", "قرد", "قنفذ", "قرش", "قمل", "قندس"], plants: ["قمح", "قرع", "قصب", "قرنفل", "قرفة", "قرنبيط"], objects: ["قلم", "قفل", "قارب", "قصر", "قبعة", "قطار"], countries: ["قطر", "قبرص", "القاهرة", "القدس", "قرطاج", "قيرغيزستان"]),
        "ك": LetterWordBank(boys: ["كريم", "كمال", "كاظم", "كنان", "كرم", "كايد"], girls: ["كوثر", "كريمة", "كارمن", "كنزي", "كلثوم", "كاملة"], animals: ["كلب", "كنغر", "كوالا", "كركدن", "كروان", "كتكوت"], plants: ["كرز", "كوسة", "كيوي", "كمون", "كرفس", "كاكاو"], objects: ["كتاب", "كرسي", "كوب", "كرة", "كاميرا", "كيس"], countries: ["الكويت", "كندا", "كوريا", "كينيا", "كولومبيا", "كوبا"]),
        "ل": LetterWordBank(boys: ["لؤي", "ليث", "لطفي", "لبيب", "لقمان", "لامع"], girls: ["ليلى", "لمى", "لجين", "لينا", "لطيفة", "لبنى"], animals: ["لبؤة", "لاما", "لقلق", "ليمور", "لؤلؤة", "ليث"], plants: ["ليمون", "لوز", "لوبيا", "لفت", "لافندر", "لبلاب"], objects: ["لوح", "لعبة", "لمبة", "لسان", "لباس", "لجام"], countries: ["لبنان", "ليبيا", "لندن", "لوكسمبورغ", "لاتفيا", "ليتوانيا"]),
        "م": LetterWordBank(boys: ["محمد", "مصطفى", "محمود", "ماجد", "مروان", "مازن"], girls: ["مريم", "منى", "مها", "مروة", "ملك", "مي"], animals: ["ماعز", "مها", "مهر", "ماموث", "مرجان", "محار"], plants: ["موز", "مانجو", "مشمش", "ملفوف", "ملوخية", "مرمية"], objects: ["مفتاح", "مكتب", "مرآة", "مقص", "ملعقة", "مصباح"], countries: ["مصر", "المغرب", "ماليزيا", "المكسيك", "موريتانيا", "مالي"]),
        "ن": LetterWordBank(boys: ["ناصر", "نبيل", "نادر", "ناجي", "نواف", "نور"], girls: ["نور", "ندى", "نوال", "نسمة", "نجلاء", "نهى"], animals: ["نمر", "نحلة", "نعامة", "نسر", "نملة", "ناقة"], plants: ["نعناع", "نخيل", "نرجس", "نبق", "نيلوفر", "نفل"], objects: ["نافذة", "نجمة", "نعل", "نقود", "نرد", "نظارة"], countries: ["النرويج", "نيجيريا", "النمسا", "نيبال", "نيوزيلندا", "النيجر"]),
        "ه": LetterWordBank(boys: ["هشام", "هاني", "هادي", "هيثم", "هلال", "همام"], girls: ["هند", "هدى", "هبة", "هالة", "هاجر", "هناء"], animals: ["هدهد", "هرة", "هامستر", "هزار", "هيدرا", "هر"], plants: ["هيل", "هندباء", "هليون", "هريس", "هالوك", "هشيم"], objects: ["هاتف", "هرم", "هدية", "هواء", "هيكل", "هلال"], countries: ["الهند", "هولندا", "هندوراس", "هايتي", "هنغاريا", "هونغ كونغ"]),
        "و": LetterWordBank(boys: ["وليد", "وائل", "وسام", "وحيد", "واصف", "وضاح"], girls: ["وفاء", "وردة", "وداد", "ولاء", "وعد", "وسن"], animals: ["وحيد القرن", "وزة", "وطواط", "وعل", "ورل", "ولوال"], plants: ["ورد", "ورق عنب", "وسمة", "ويكا", "وشع", "ودع"], objects: ["ورقة", "وسادة", "وعاء", "وشاح", "وتر", "وقود"], countries: ["واشنطن", "ويلز", "وهران", "واد مدني", "وجدة", "وارسو"]),
        "ي": LetterWordBank(boys: ["يوسف", "ياسر", "ياسين", "يحيى", "يزيد", "يونس"], girls: ["ياسمين", "يسرا", "يمامة", "يارا", "ياقوتة", "يمنى"], animals: ["يمامة", "يرقة", "يعسوب", "يعقوب", "يحمور", "يؤيؤ"], plants: ["يوسفي", "يقطين", "ياسمين", "يانسون", "يربوز", "يخضور"], objects: ["يد", "ياقوت", "يخت", "ينبوع", "ياقة", "يويو"], countries: ["اليمن", "اليابان", "اليونان", "يافا", "ينبع", "يوغوسلافيا"])
    ]

    public static func normalizeLetter(_ ch: Character) -> Character? {
        let mapped: Character
        switch ch {
        case "أ", "إ", "آ", "ٱ": mapped = "ا"
        case "ة": mapped = "ه"
        case "ى", "ئ": mapped = "ي"
        case "ؤ": mapped = "و"
        default: mapped = ch
        }
        return bank[mapped] != nil ? mapped : nil
    }

    public static func solve(
        letter: Character,
        configs: [GameCategory: GameCategoryConfig],
        separator: String = " "
    ) -> GameQuerySolution? {
        guard let norm = normalizeLetter(letter), let entry = bank[norm] else { return nil }
        var resultMap: [GameCategory: [String]] = [:]
        var outputTokens: [String] = []

        for cat in GameCategory.allCases {
            guard let cfg = configs[cat] else { continue }
            let requested = min(max(cfg.count, 0), 6)
            if requested > 0 {
                let rawItems = Array(entry.get(cat).prefix(requested))
                let formattedItems = rawItems.map { item in
                    cfg.split ? TextSplitter.splitText(item, wordSpacingMode: .singleSpace) : item
                }
                resultMap[cat] = formattedItems
                outputTokens.append(contentsOf: formattedItems)
            }
        }

        if outputTokens.isEmpty { return nil }
        return GameQuerySolution(
            letter: norm,
            formattedText: outputTokens.joined(separator: separator),
            itemsByCategory: resultMap
        )
    }

    public static func parseAndSolve(
        _ rawRequest: String,
        fallbackConfigs: [GameCategory: GameCategoryConfig],
        separator: String = " "
    ) -> GameQuerySolution? {
        let trimmed = rawRequest.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        if trimmed.count == 1, let first = trimmed.first {
            return solve(letter: first, configs: fallbackConfigs, separator: separator)
        }

        let spacedDigits = trimmed.replacingOccurrences(of: "(\\d+)([\\p{L}])", with: "$1 $2", options: .regularExpression)
        let tokens = spacedDigits
            .replacingOccurrences(of: "،", with: " ")
            .replacingOccurrences(of: ",", with: " ")
            .split(whereSeparator: { $0.isWhitespace })
            .map { String($0) }

        var targetLetter: Character? = nil
        var parsedConfigs: [GameCategory: GameCategoryConfig] = [:]
        var pendingNumber: Int? = nil
        var lastCategory: GameCategory? = nil
        var hasExplicitCategories = false
        var globalSplitAll = false

        var i = 0
        while i < tokens.count {
            let rawTok = tokens[i]
            let tok = cleanTokenPrefix(rawTok)

            if (tok == "كلهم" || tok == "كله" || tok == "الكل") &&
                i + 1 < tokens.count && isSplitModifier(cleanTokenPrefix(tokens[i + 1])) {
                globalSplitAll = true
                i += 2
                continue
            }

            if isSplitModifier(tok) || isSplitModifier(rawTok) {
                if let last = lastCategory, var prev = parsedConfigs[last] {
                    prev.split = true
                    parsedConfigs[last] = prev
                } else {
                    globalSplitAll = true
                }
                i += 1
                continue
            }

            if isNormalModifier(tok) || isNormalModifier(rawTok) {
                if let last = lastCategory, var prev = parsedConfigs[last] {
                    prev.split = false
                    parsedConfigs[last] = prev
                }
                i += 1
                continue
            }

            if let num = parseArabicNumberToken(tok) {
                pendingNumber = num
                i += 1
                continue
            }

            if tok == "كل" || tok == "الكل" || tok == "كلهم" || tok == "كله" {
                let n = pendingNumber ?? 1
                for cat in GameCategory.allCases {
                    parsedConfigs[cat] = GameCategoryConfig(count: n, split: false)
                }
                pendingNumber = nil
                lastCategory = nil
                hasExplicitCategories = true
                i += 1
                continue
            }

            if let cat = parseCategoryToken(tok) {
                let n = pendingNumber ?? 1
                let existing = parsedConfigs[cat]
                parsedConfigs[cat] = GameCategoryConfig(
                    count: (existing?.count ?? 0) + n,
                    split: existing?.split ?? false
                )
                pendingNumber = nil
                lastCategory = cat
                hasExplicitCategories = true
                i += 1
                continue
            }

            if let named = letterNameToChar[tok] ?? letterNameToChar[rawTok] {
                targetLetter = named
                i += 1
                continue
            }

            if tok.count == 1, let ch = tok.first, let norm = normalizeLetter(ch) {
                targetLetter = norm
            } else if (tok == "حرف" || rawTok == "بحرف") && i + 1 < tokens.count {
                let nextTok = tokens[i + 1]
                if let nextNamed = letterNameToChar[nextTok] {
                    targetLetter = nextNamed
                    i += 2
                    continue
                } else if nextTok.count == 1, let ch = nextTok.first, let norm = normalizeLetter(ch) {
                    targetLetter = norm
                    i += 2
                    continue
                }
            }
            i += 1
        }

        guard let letter = targetLetter else { return nil }
        var finalConfigs = hasExplicitCategories ? parsedConfigs : fallbackConfigs
        if globalSplitAll {
            for (k, v) in finalConfigs {
                finalConfigs[k] = GameCategoryConfig(count: v.count, split: true)
            }
        }
        return solve(letter: letter, configs: finalConfigs, separator: separator)
    }

    private static func isSplitModifier(_ token: String) -> Bool {
        let norm = CountryRepository.normalizeArabic(token)
        return ["مفكك", "مفككه", "مفككين", "تفكيك", "متفكك", "متفككه", "متفككين", "مفرق", "مفرقه", "مقطع", "مقطعه"].contains(norm)
    }

    private static func isNormalModifier(_ token: String) -> Bool {
        let norm = CountryRepository.normalizeArabic(token)
        return ["عادي", "عاديه", "عاديين", "سليم", "سليمه"].contains(norm)
    }

    private static func cleanTokenPrefix(_ token: String) -> String {
        var t = token.trimmingCharacters(in: .whitespaces)
        if t.count > 2 && t.hasPrefix("و") && !t.hasPrefix("ولد") {
            t = String(t.dropFirst())
        }
        if t.count > 2 && t.hasPrefix("ب") && !t.hasPrefix("بنت") && !t.hasPrefix("بلد") && !t.hasPrefix("بنات") && !t.hasPrefix("بلاد") {
            t = String(t.dropFirst())
        }
        return t
    }

    private static func parseArabicNumberToken(_ token: String) -> Int? {
        if let n = Int(token) { return n }
        switch token {
        case "واحد", "واحده", "واحدة": return 1
        case "اتنين", "اثنين", "اثنان", "تنين": return 2
        case "تلاته", "تلاتة", "ثلاثه", "ثلاثة", "ثلاث": return 3
        case "اربعه", "أربعة", "اربعة", "اربع": return 4
        case "خمسه", "خمسة", "خمس": return 5
        case "سته", "ستة", "ست": return 6
        default: return nil
        }
    }

    private static func parseCategoryToken(_ token: String) -> GameCategory? {
        switch token {
        case "ولد", "اولاد", "أولاد", "ولاد", "اسم": return .boy
        case "بنت", "بنات": return .girl
        case "حيوان", "حيوانات": return .animal
        case "نبات", "نباتات", "فاكهه", "فاكهة", "خضار": return .plant
        case "جماد", "جمادات", "شيء", "اشياء", "أشياء": return .object
        case "بلد", "بلاد", "دوله", "دولة", "دول", "مدينه", "مدينة": return .country
        default: return nil
        }
    }
}
