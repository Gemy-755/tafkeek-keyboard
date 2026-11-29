package com.tafkeek.keyboard.core

enum class GameCategory(val labelAr: String) {
    BOY("ولد"),
    GIRL("بنت"),
    ANIMAL("حيوان"),
    PLANT("نبات"),
    OBJECT("جماد"),
    COUNTRY("بلد")
}

data class GameCategoryConfig(
    val count: Int = 1,
    val split: Boolean = false
)

data class LetterWordBank(
    val boys: List<String>,
    val girls: List<String>,
    val animals: List<String>,
    val plants: List<String>,
    val objects: List<String>,
    val countries: List<String>
) {
    fun get(category: GameCategory): List<String> = when (category) {
        GameCategory.BOY -> boys
        GameCategory.GIRL -> girls
        GameCategory.ANIMAL -> animals
        GameCategory.PLANT -> plants
        GameCategory.OBJECT -> objects
        GameCategory.COUNTRY -> countries
    }
}

data class GameQuerySolution(
    val letter: Char,
    val formattedText: String,
    val itemsByCategory: Map<GameCategory, List<String>>
)

object WordGameRepository {

    val allArabicLetters: List<Char> = listOf(
        'ا', 'ب', 'ت', 'ث', 'ج', 'ح', 'خ', 'د', 'ذ', 'ر', 'ز', 'س', 'ش', 'ص',
        'ض', 'ط', 'ظ', 'ع', 'غ', 'ف', 'ق', 'ك', 'ل', 'م', 'ن', 'ه', 'و', 'ي'
    )

    private val letterNameToChar: Map<String, Char> = mapOf(
        "الف" to 'ا', "الالف" to 'ا', "ألف" to 'ا', "الألف" to 'ا',
        "باء" to 'ب', "الباء" to 'ب',
        "تاء" to 'ت', "التاء" to 'ت',
        "ثاء" to 'ث', "الثاء" to 'ث',
        "جيم" to 'ج', "الجيم" to 'ج',
        "حاء" to 'ح', "الحاء" to 'ح',
        "خاء" to 'خ', "الخاء" to 'خ',
        "دال" to 'د', "الدال" to 'د',
        "ذال" to 'ذ', "الذال" to 'ذ',
        "راء" to 'ر', "الراء" to 'ر',
        "زاي" to 'ز', "الزاي" to 'ز', "زين" to 'ز', "الزين" to 'ز',
        "سين" to 'س', "السين" to 'س',
        "شين" to 'ش', "الشين" to 'ش',
        "صاد" to 'ص', "الصاد" to 'ص',
        "ضاد" to 'ض', "الضاد" to 'ض',
        "طاء" to 'ط', "الطاء" to 'ط',
        "ظاء" to 'ظ', "الظاء" to 'ظ',
        "عين" to 'ع', "العين" to 'ع',
        "غين" to 'غ', "الغين" to 'غ',
        "فاء" to 'ف', "الفاء" to 'ف',
        "قاف" to 'ق', "القاف" to 'ق',
        "كاف" to 'ك', "الكاف" to 'ك',
        "لام" to 'ل', "اللام" to 'ل',
        "ميم" to 'م', "الميم" to 'م',
        "نون" to 'ن', "النون" to 'ن',
        "هاء" to 'ه', "الهاء" to 'ه',
        "واو" to 'و', "الواو" to 'و',
        "ياء" to 'ي', "الياء" to 'ي'
    )

    private val bank: Map<Char, LetterWordBank> = mapOf(
        'ا' to LetterWordBank(
            boys = listOf("أحمد", "إبراهيم", "أسامة", "أشرف", "أنس", "أيمن"),
            girls = listOf("أميرة", "أسماء", "آية", "إيمان", "أمل", "أروى"),
            animals = listOf("أسد", "أرنب", "أخطبوط", "أفعى", "إوزة", "إبل"),
            plants = listOf("أناناس", "أرز", "أفوكادو", "أقحوان", "أترج", "إجاص"),
            objects = listOf("إبريق", "إبرة", "أريكة", "أرجوحة", "ألبوم", "أسطوانة"),
            countries = listOf("ألمانيا", "أمريكا", "أستراليا", "إيطاليا", "إسبانيا", "الأردن")
        ),
        'ب' to LetterWordBank(
            boys = listOf("باسم", "بلال", "بدر", "بهاء", "بشار", "بكر"),
            girls = listOf("بسمة", "بثينة", "بدور", "بيان", "بتول", "بشرى"),
            animals = listOf("بطة", "بقرة", "بومة", "ببغاء", "بطريق", "بعوضة"),
            plants = listOf("برتقال", "بطيخ", "بصل", "باذنجان", "بقدونس", "بندق"),
            objects = listOf("باب", "بيت", "برميل", "بطانية", "برواز", "بالون"),
            countries = listOf("البرازيل", "البحرين", "بلجيكا", "بريطانيا", "برتغال", "بولندا")
        ),
        'ت' to LetterWordBank(
            boys = listOf("تامر", "تميم", "توفيق", "تيم", "تركي", "تحسين"),
            girls = listOf("تهاني", "تسنيم", "تغريد", "تالا", "تقوى", "تيماء"),
            animals = listOf("تمساح", "تيس", "تونة", "تنين", "ترسة", "تدمر"),
            plants = listOf("تفاح", "تمر", "توت", "تين", "ترمس", "تبغ"),
            objects = listOf("تلفاز", "تاج", "تمثال", "تلسكوب", "تذكرة", "تابوت"),
            countries = listOf("تونس", "تركيا", "تايلاند", "تنزانيا", "تشيلي", "تايوان")
        ),
        'ث' to LetterWordBank(
            boys = listOf("ثامر", "ثابت", "ثائر", "ثروت", "ثواب", "ثقيف"),
            girls = listOf("ثريا", "ثناء", "ثراء", "ثواب", "ثنية", "ثمال"),
            animals = listOf("ثعلب", "ثعبان", "ثور", "ثيتل", "ثديي", "ثعلب الماء"),
            plants = listOf("ثوم", "ثيل", "ثمام", "ثمر", "ثفاء", "ثندة"),
            objects = listOf("ثلاجة", "ثوب", "ثريا", "ثقل", "ثقب", "ثغرة"),
            countries = listOf("ثول", "ثمود", "ثادق", "ثقيف", "ثريبان", "ثاج")
        ),
        'ج' to LetterWordBank(
            boys = listOf("جمال", "جابر", "جاسم", "جلال", "جهاد", "جواد"),
            girls = listOf("جميلة", "جمانة", "جهاد", "جوري", "جنان", "جود"),
            animals = listOf("جمل", "جاموس", "جراد", "جرذ", "جرو", "جندب"),
            plants = listOf("جزر", "جوافة", "جرجير", "جوز", "جلجلان", "جميز"),
            objects = listOf("جرس", "جسر", "جدار", "جريدة", "جورب", "جوال"),
            countries = listOf("الجزائر", "جورجيا", "جيبوتي", "جامايكا", "جزر القمر", "جنوب أفريقيا")
        ),
        'ح' to LetterWordBank(
            boys = listOf("حسن", "حسين", "حسام", "حازم", "حمد", "حمزة"),
            girls = listOf("حنان", "حليمة", "حلا", "حنين", "حبيبة", "حور"),
            animals = listOf("حصان", "حمار", "حوت", "حمامة", "حلزون", "حرباء"),
            plants = listOf("حمص", "حلبة", "حنطة", "حناء", "حنظل", "حبق"),
            objects = listOf("حقيبة", "حذاء", "حبل", "حجر", "حائط", "حاسوب"),
            countries = listOf("حلب", "حيفا", "حمص", "حماة", "حضرموت", "حائل")
        ),
        'خ' to LetterWordBank(
            boys = listOf("خالد", "خليل", "خلف", "خليفة", "خطاب", "خير"),
            girls = listOf("خديجة", "خلود", "خولة", "خيرية", "خزامى", "خميسة"),
            animals = listOf("خروف", "خنزير", "خفاش", "خنفساء", "خيل", "خلد"),
            plants = listOf("خيار", "خس", "خوخ", "خردل", "خروب", "خزامى"),
            objects = listOf("خاتم", "خيمة", "خشب", "خزانة", "خريطة", "خنجر"),
            countries = listOf("الخرطوم", "خيبر", "خان يونس", "خورفكان", "خميس مشيط", "الخبر")
        ),
        'د' to LetterWordBank(
            boys = listOf("داود", "درويش", "داني", "دهام", "دليل", "دياب"),
            girls = listOf("داليا", "دينا", "دعاء", "دلال", "دانة", "درة"),
            animals = listOf("دب", "ديك", "دجاجة", "دلفين", "دودة", "دبور"),
            plants = listOf("دراق", "دفلى", "دوم", "دارسين", "دلب", "دخن"),
            objects = listOf("دفتر", "دولاب", "درج", "دلو", "دبوس", "دراجة"),
            countries = listOf("الدنمارك", "دمشق", "دبي", "الدوحة", "دبلن", "دومينيكا")
        ),
        'ذ' to LetterWordBank(
            boys = listOf("ذياب", "ذكي", "ذو الفقار", "ذاكر", "ذيب", "ذؤيب"),
            girls = listOf("ذكرى", "ذهبية", "ذكية", "ذات النطاقين", "ذؤابة", "ذمام"),
            animals = listOf("ذئب", "ذبابة", "ذر", "ذعرة", "ذيل الفرس", "ذيب"),
            plants = listOf("ذرة", "ذفر", "ذؤنون", "ذرق", "ذرو", "ذرة صفراء"),
            objects = listOf("ذهب", "ذراع", "ذخيرة", "ذيل", "ذقن", "ذرة غبار"),
            countries = listOf("ذمار", "ذهب", "ذوق مكايل", "ذو الكفل", "ذات عرق", "ذيبان")
        ),
        'ر' to LetterWordBank(
            boys = listOf("رامي", "رائد", "رشيد", "رمزي", "رضا", "ريان"),
            girls = listOf("رنا", "ريم", "رانيا", "رحاب", "رقية", "روان"),
            animals = listOf("راكون", "رنة", "رخ", "روبيان", "رمك", "رهدن"),
            plants = listOf("رمان", "ريحان", "رز", "رطب", "رشاد", "رجلة"),
            objects = listOf("رسالة", "رف", "رمح", "راديو", "رباط", "رأس"),
            countries = listOf("روسيا", "رومانيا", "الرياض", "الرباط", "روما", "رواندا")
        ),
        'ز' to LetterWordBank(
            boys = listOf("زياد", "زيد", "زكريا", "زاهر", "زهير", "زين"),
            girls = listOf("زينب", "زهرة", "زينة", "زمزم", "زهراء", "زكية"),
            animals = listOf("زرافة", "زرزور", "زنبور", "زاحف", "زريقاء", "زبدية"),
            plants = listOf("زيتون", "زنجبيل", "زعتر", "زعفران", "زبيب", "زنبق"),
            objects = listOf("زجاج", "زر", "زورق", "زلاجة", "زهرية", "زناد"),
            countries = listOf("زامبيا", "زمبابوي", "زغرتا", "زحلة", "زنجبار", "زوريخ")
        ),
        'س' to LetterWordBank(
            boys = listOf("سامي", "سعيد", "سالم", "سيف", "سلمان", "سمير"),
            girls = listOf("سارة", "سلمى", "سماح", "سعاد", "سوسن", "سندس"),
            animals = listOf("سمكة", "سلحفاة", "سنجاب", "سرطان", "سحلية", "سنونو"),
            plants = listOf("سبانخ", "سمسم", "سفرجل", "سدر", "سنديان", "سلق"),
            objects = listOf("ساعة", "سيارة", "سرير", "سكين", "سجادة", "سلم"),
            countries = listOf("السعودية", "سوريا", "السودان", "السويد", "سويسرا", "السنغال")
        ),
        'ش' to LetterWordBank(
            boys = listOf("شادي", "شريف", "شهاب", "شاكر", "شوقي", "شعيب"),
            girls = listOf("شيماء", "شروق", "شهد", "شذى", "شادية", "شمس"),
            animals = listOf("شبل", "شمبانزي", "شاهين", "شرغوف", "شحرور", "شبوط"),
            plants = listOf("شاي", "شمام", "شعير", "شوفان", "شبت", "شمندر"),
            objects = listOf("شباك", "شمعة", "شوكة", "شنطة", "شاشة", "شراع"),
            countries = listOf("الشارقة", "شيكاغو", "شنغهاي", "شبوة", "شرم الشيخ", "شقراء")
        ),
        'ص' to LetterWordBank(
            boys = listOf("صلاح", "صالح", "صابر", "صفوان", "صخر", "صادق"),
            girls = listOf("صابرين", "صفاء", "صباح", "صبا", "صديقة", "صالحة"),
            animals = listOf("صقر", "صرصور", "صدفة", "صل", "صرد", "صعوة"),
            plants = listOf("صبار", "صنوبر", "صفصاف", "صعتر", "صويا", "صمغ"),
            objects = listOf("صحن", "صندوق", "صاروخ", "صورة", "صابون", "صخرة"),
            countries = listOf("الصين", "الصومال", "صنعاء", "صيدا", "صور", "صفاقس")
        ),
        'ض' to LetterWordBank(
            boys = listOf("ضياء", "ضاري", "ضرار", "ضاحي", "ضيف", "ضرغام"),
            girls = listOf("ضحى", "ضي", "ضامنة", "ضوية", "ضافية", "ضياء"),
            animals = listOf("ضفدع", "ضبع", "ضب", "ضأن", "ضرغام", "ضربان"),
            plants = listOf("ضريع", "ضرم", "ضرو", "ضمران", "ضعف", "ضيمران"),
            objects = listOf("ضرس", "ضوء", "ضفيرة", "ضمادة", "ضريح", "ضغط"),
            countries = listOf("ضباء", "الضفة", "ضهور الشوير", "الضالع", "ضمد", "ضرما")
        ),
        'ط' to LetterWordBank(
            boys = listOf("طارق", "طلال", "طه", "طاهر", "طلعت", "طيب"),
            girls = listOf("طيف", "طيبة", "طاهرة", "طروب", "طفلة", "طالبة"),
            animals = listOf("طاووس", "طائر", "طنطور", "طيطوي", "طحلوب", "طوقان"),
            plants = listOf("طماطم", "طرفاء", "طلح", "طباق", "طرخشقون", "طحلب"),
            objects = listOf("طاولة", "طائرة", "طبل", "طبق", "طوب", "طابع"),
            countries = listOf("طرابلس", "طوكيو", "طهران", "طنجة", "طنطا", "طاجيكستان")
        ),
        'ظ' to LetterWordBank(
            boys = listOf("ظافر", "ظهير", "ظبيان", "ظلام", "ظفر", "ظليم"),
            girls = listOf("ظبية", "ظلال", "ظريفة", "ظافرة", "ظفيرة", "ظليلة"),
            animals = listOf("ظبي", "ظليم", "ظربان", "ظؤار", "ظلف", "ظبي الريم"),
            plants = listOf("ظفرة", "ظيان", "ظرب", "ظل", "ظفراء", "ظلامة"),
            objects = listOf("ظرف", "ظفر", "ظل", "ظلام", "ظهر", "ظمأ"),
            countries = listOf("ظفار", "الظهران", "الظاهرية", "ظهران الجنوب", "ظلم", "ظباء")
        ),
        'ع' to LetterWordBank(
            boys = listOf("علي", "عمر", "عماد", "عادل", "عبدالله", "عصام"),
            girls = listOf("عبير", "عائشة", "علا", "عفاف", "علياء", "عهود"),
            animals = listOf("عصفور", "عنكبوت", "عقرب", "عجل", "عنزة", "عقاب"),
            plants = listOf("عنب", "عدس", "عسلوج", "عرقسوس", "عود", "عباد الشمس"),
            objects = listOf("علبة", "علم", "عمود", "عجلة", "عقد", "عصا"),
            countries = listOf("العراق", "عمان", "عجمان", "عدن", "عكا", "عنابة")
        ),
        'غ' to LetterWordBank(
            boys = listOf("غسان", "غيث", "غالب", "غانم", "غريب", "غياث"),
            girls = listOf("غادة", "غدير", "غزل", "غفران", "غالية", "غيداء"),
            animals = listOf("غزال", "غراب", "غوريلا", "غرير", "غرنوق", "غواص"),
            plants = listOf("غار", "غاف", "غرقد", "غصن", "غبيراء", "غلثى"),
            objects = listOf("غرفة", "غطاء", "غسالة", "غراء", "غيمة", "غواصة"),
            countries = listOf("غانا", "غينيا", "غزة", "الغابون", "غواتيمالا", "غرناطة")
        ),
        'ف' to LetterWordBank(
            boys = listOf("فهد", "فيصل", "فؤاد", "فادي", "فارس", "فوزي"),
            girls = listOf("فاطمة", "فرح", "فدوى", "فيروز", "فريال", "فاتن"),
            animals = listOf("فيل", "فهد", "فأر", "فراشة", "فرس", "فقمة"),
            plants = listOf("فراولة", "فول", "فجل", "فلفل", "فستق", "فطر"),
            objects = listOf("فستان", "فنجان", "فرن", "فأس", "فانوس", "فرشاة"),
            countries = listOf("فرنسا", "فلسطين", "فنلندا", "الفلبين", "فنزويلا", "فيجي")
        ),
        'ق' to LetterWordBank(
            boys = listOf("قاسم", "قصي", "قيس", "قتيبة", "قدري", "قطز"),
            girls = listOf("قمر", "قطر الندى", "قسمة", "قوت", "قدسية", "قنوت"),
            animals = listOf("قط", "قرد", "قنفذ", "قرش", "قمل", "قندس"),
            plants = listOf("قمح", "قرع", "قصب", "قرنفل", "قرفة", "قرنبيط"),
            objects = listOf("قلم", "قفل", "قارب", "قصر", "قبعة", "قطار"),
            countries = listOf("قطر", "قبرص", "القاهرة", "القدس", "قرطاج", "قيرغيزستان")
        ),
        'ك' to LetterWordBank(
            boys = listOf("كريم", "كمال", "كاظم", "كنان", "كرم", "كايد"),
            girls = listOf("كوثر", "كريمة", "كارمن", "كنزي", "كلثوم", "كاملة"),
            animals = listOf("كلب", "كنغر", "كوالا", "كركدن", "كروان", "كتكوت"),
            plants = listOf("كرز", "كوسة", "كيوي", "كمون", "كرفس", "كاكاو"),
            objects = listOf("كتاب", "كرسي", "كوب", "كرة", "كاميرا", "كيس"),
            countries = listOf("الكويت", "كندا", "كوريا", "كينيا", "كولومبيا", "كوبا")
        ),
        'ل' to LetterWordBank(
            boys = listOf("لؤي", "ليث", "لطفي", "لبيب", "لقمان", "لامع"),
            girls = listOf("ليلى", "لمى", "لجين", "لينا", "لطيفة", "لبنى"),
            animals = listOf("لبؤة", "لاما", "لقلق", "ليمور", "لؤلؤة", "ليث"),
            plants = listOf("ليمون", "لوز", "لوبيا", "لفت", "لافندر", "لبلاب"),
            objects = listOf("لوح", "لعبة", "لمبة", "لسان", "لباس", "لجام"),
            countries = listOf("لبنان", "ليبيا", "لندن", "لوكسمبورغ", "لاتفيا", "ليتوانيا")
        ),
        'م' to LetterWordBank(
            boys = listOf("محمد", "مصطفى", "محمود", "ماجد", "مروان", "مازن"),
            girls = listOf("مريم", "منى", "مها", "مروة", "ملك", "مي"),
            animals = listOf("ماعز", "مها", "مهر", "ماموث", "مرجان", "محار"),
            plants = listOf("موز", "مانجو", "مشمش", "ملفوف", "ملوخية", "مرمية"),
            objects = listOf("مفتاح", "مكتب", "مرآة", "مقص", "ملعقة", "مصباح"),
            countries = listOf("مصر", "المغرب", "ماليزيا", "المكسيك", "موريتانيا", "مالي")
        ),
        'ن' to LetterWordBank(
            boys = listOf("ناصر", "نبيل", "نادر", "ناجي", "نواف", "نور"),
            girls = listOf("نور", "ندى", "نوال", "نسمة", "نجلاء", "نهى"),
            animals = listOf("نمر", "نحلة", "نعامة", "نسر", "نملة", "ناقة"),
            plants = listOf("نعناع", "نخيل", "نرجس", "نبق", "نيلوفر", "نفل"),
            objects = listOf("نافذة", "نجمة", "نعل", "نقود", "نرد", "نظارة"),
            countries = listOf("النرويج", "نيجيريا", "النمسا", "نيبال", "نيوزيلندا", "النيجر")
        ),
        'ه' to LetterWordBank(
            boys = listOf("هشام", "هاني", "هادي", "هيثم", "هلال", "همام"),
            girls = listOf("هند", "هدى", "هبة", "هالة", "هاجر", "هناء"),
            animals = listOf("هدهد", "هرة", "هامستر", "هزار", "هيدرا", "هر"),
            plants = listOf("هيل", "هندباء", "هليون", "هريس", "هالوك", "هشيم"),
            objects = listOf("هاتف", "هرم", "هدية", "هواء", "هيكل", "هلال"),
            countries = listOf("الهند", "هولندا", "هندوراس", "هايتي", "هنغاريا", "هونغ كونغ")
        ),
        'و' to LetterWordBank(
            boys = listOf("وليد", "وائل", "وسام", "وحيد", "واصف", "وضاح"),
            girls = listOf("وفاء", "وردة", "وداد", "ولاء", "وعد", "وسن"),
            animals = listOf("وحيد القرن", "وزة", "وطواط", "وعل", "ورل", "ولوال"),
            plants = listOf("ورد", "ورق عنب", "وسمة", "ويكا", "وشع", "ودع"),
            objects = listOf("ورقة", "وسادة", "وعاء", "وشاح", "وتر", "وقود"),
            countries = listOf("واشنطن", "ويلز", "وهران", "واد مدني", "وجدة", "وارسو")
        ),
        'ي' to LetterWordBank(
            boys = listOf("يوسف", "ياسر", "ياسين", "يحيى", "يزيد", "يونس"),
            girls = listOf("ياسمين", "يسرا", "يمامة", "يارا", "ياقوتة", "يمنى"),
            animals = listOf("يمامة", "يرقة", "يعسوب", "يعقوب", "يحمور", "يؤيؤ"),
            plants = listOf("يوسفي", "يقطين", "ياسمين", "يانسون", "يربوز", "يخضور"),
            objects = listOf("يد", "ياقوت", "يخت", "ينبوع", "ياقة", "يويو"),
            countries = listOf("اليمن", "اليابان", "اليونان", "يافا", "ينبع", "يوغوسلافيا")
        )
    )

    fun normalizeLetter(ch: Char): Char? {
        val normalized = when (ch) {
            'أ', 'إ', 'آ', 'ٱ' -> 'ا'
            'ة' -> 'ه'
            'ى', 'ئ' -> 'ي'
            'ؤ' -> 'و'
            else -> ch
        }
        return if (bank.containsKey(normalized)) normalized else null
    }

    /**
     * Generates clean values ONLY (no "ولد:" or category labels),
     * optionally splitting letters of each item in categories marked split=true.
     */
    fun solve(
        letter: Char,
        configs: Map<GameCategory, GameCategoryConfig>,
        separator: String = " "
    ): GameQuerySolution? {
        val norm = normalizeLetter(letter) ?: return null
        val entry = bank[norm] ?: return null
        val resultMap = linkedMapOf<GameCategory, List<String>>()
        val outputTokens = mutableListOf<String>()

        for (cat in GameCategory.values()) {
            val cfg = configs[cat] ?: continue
            val requested = cfg.count.coerceIn(0, 6)
            if (requested > 0) {
                val rawItems = entry.get(cat).take(requested)
                val formattedItems = rawItems.map { item ->
                    if (cfg.split) {
                        TextSplitter.splitText(item, WordSpacingMode.SINGLE_SPACE)
                    } else {
                        item
                    }
                }
                resultMap[cat] = formattedItems
                outputTokens.addAll(formattedItems)
            }
        }

        if (outputTokens.isEmpty()) return null
        return GameQuerySolution(
            letter = norm,
            formattedText = outputTokens.joinToString(separator),
            itemsByCategory = resultMap
        )
    }

    /**
     * Parses free-form Arabic requests with per-category counts (1/2/...) and split modifiers:
     * Examples:
     * - "ولد مفكك وبنت م" -> "م ح م د مريم"
     * - "2 ولد مفكك وبنت و 2 جماد مفكك م" -> "م ح م د م ص ط ف ى مريم م ف ت ا ح م ك ت ب"
     * - "ولد وبنت وجماد كلهم مفككين س"
     */
    fun parseAndSolve(
        rawRequest: String,
        fallbackConfigs: Map<GameCategory, GameCategoryConfig>,
        separator: String = " "
    ): GameQuerySolution? {
        val trimmed = rawRequest.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.length == 1) {
            return solve(trimmed[0], fallbackConfigs, separator)
        }

        val tokens = trimmed
            .replace(Regex("(\\d+)([\\p{L}])"), "$1 $2")
            .replace("،", " ")
            .replace(",", " ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

        var targetLetter: Char? = null
        val parsedConfigs = linkedMapOf<GameCategory, GameCategoryConfig>()
        var pendingNumber: Int? = null
        var lastCategory: GameCategory? = null
        var hasExplicitCategories = false
        var globalSplitAll = false

        var i = 0
        while (i < tokens.size) {
            val rawTok = tokens[i]
            val tok = cleanTokenPrefix(rawTok)

            // Check global "كلهم مفككين" / "كله مفكك"
            if ((tok == "كلهم" || tok == "كله" || tok == "الكل") &&
                i + 1 < tokens.size &&
                isSplitModifier(cleanTokenPrefix(tokens[i + 1]))
            ) {
                globalSplitAll = true
                i += 2
                continue
            }

            // Check split modifier right after a category (e.g. "ولد مفكك" or "بنت مفككه")
            if (isSplitModifier(tok) || isSplitModifier(rawTok)) {
                if (lastCategory != null) {
                    val prev = parsedConfigs[lastCategory]
                    if (prev != null) {
                        parsedConfigs[lastCategory] = prev.copy(split = true)
                    }
                } else {
                    globalSplitAll = true
                }
                i++
                continue
            }

            // Check normal modifier right after a category (e.g. "بنت عادي")
            if (isNormalModifier(tok) || isNormalModifier(rawTok)) {
                if (lastCategory != null) {
                    val prev = parsedConfigs[lastCategory]
                    if (prev != null) {
                        parsedConfigs[lastCategory] = prev.copy(split = false)
                    }
                }
                i++
                continue
            }

            // Check number token
            val num = parseArabicNumberToken(tok)
            if (num != null) {
                pendingNumber = num
                i++
                continue
            }

            // Check "كل" / "الكل" -> 1 of all categories
            if (tok == "كل" || tok == "الكل" || tok == "كلهم" || tok == "كله") {
                val n = pendingNumber ?: 1
                for (cat in GameCategory.values()) {
                    parsedConfigs[cat] = GameCategoryConfig(count = n, split = false)
                }
                pendingNumber = null
                lastCategory = null
                hasExplicitCategories = true
                i++
                continue
            }

            // Check category token
            val cat = parseCategoryToken(tok)
            if (cat != null) {
                val n = pendingNumber ?: 1
                val existing = parsedConfigs[cat]
                parsedConfigs[cat] = GameCategoryConfig(
                    count = (existing?.count ?: 0) + n,
                    split = existing?.split ?: false
                )
                pendingNumber = null
                lastCategory = cat
                hasExplicitCategories = true
                i++
                continue
            }

            // Check letter name ("ميم", "الف", "سين")
            val namedLetter = letterNameToChar[tok] ?: letterNameToChar[rawTok]
            if (namedLetter != null) {
                targetLetter = namedLetter
                i++
                continue
            }

            // Check single-char Arabic letter
            if (tok.length == 1) {
                val norm = normalizeLetter(tok[0])
                if (norm != null) {
                    targetLetter = norm
                }
            } else if ((tok == "حرف" || rawTok == "بحرف") && i + 1 < tokens.size) {
                val nextTok = tokens[i + 1]
                val nextNamed = letterNameToChar[nextTok]
                if (nextNamed != null) {
                    targetLetter = nextNamed
                    i += 2
                    continue
                } else if (nextTok.length == 1) {
                    val norm = normalizeLetter(nextTok[0])
                    if (norm != null) {
                        targetLetter = norm
                        i += 2
                        continue
                    }
                }
            }

            i++
        }

        val letter = targetLetter ?: return null
        val baseConfigs = if (hasExplicitCategories) parsedConfigs else fallbackConfigs
        val finalConfigs = if (globalSplitAll) {
            baseConfigs.mapValues { (_, cfg) -> cfg.copy(split = true) }
        } else {
            baseConfigs
        }
        return solve(letter, finalConfigs, separator)
    }

    private fun isSplitModifier(token: String): Boolean {
        val norm = CountryRepository.normalizeArabic(token)
        return norm in setOf(
            "مفكك", "مفككه", "مفككين", "تفكيك",
            "متفكك", "متفككه", "متفككين",
            "مفرق", "مفرقه", "مقطع", "مقطعه"
        )
    }

    private fun isNormalModifier(token: String): Boolean {
        val norm = CountryRepository.normalizeArabic(token)
        return norm in setOf("عادي", "عاديه", "عاديين", "سليم", "سليمه")
    }

    private fun cleanTokenPrefix(token: String): String {
        var t = token.trim()
        if (t.length > 2 && t.startsWith("و") && !t.startsWith("ولد")) {
            t = t.removePrefix("و")
        }
        if (t.length > 2 && t.startsWith("ب") && !t.startsWith("بنت") && !t.startsWith("بلد") && !t.startsWith("بنات") && !t.startsWith("بلاد")) {
            t = t.removePrefix("ب")
        }
        return t
    }

    private fun parseArabicNumberToken(token: String): Int? {
        token.toIntOrNull()?.let { return it }
        return when (token) {
            "واحد", "واحده", "واحدة" -> 1
            "اتنين", "اثنين", "اثنان", "تنين" -> 2
            "تلاته", "تلاتة", "ثلاثه", "ثلاثة", "ثلاث" -> 3
            "اربعه", "أربعة", "اربعة", "اربع" -> 4
            "خمسه", "خمسة", "خمس" -> 5
            "سته", "ستة", "ست" -> 6
            else -> null
        }
    }

    private fun parseCategoryToken(token: String): GameCategory? {
        return when (token) {
            "ولد", "اولاد", "أولاد", "ولاد", "اسم" -> GameCategory.BOY
            "بنت", "بنات" -> GameCategory.GIRL
            "حيوان", "حيوانات" -> GameCategory.ANIMAL
            "نبات", "نباتات", "فاكهه", "فاكهة", "خضار" -> GameCategory.PLANT
            "جماد", "جمادات", "شيء", "اشياء", "أشياء" -> GameCategory.OBJECT
            "بلد", "بلاد", "دوله", "دولة", "دول", "مدينه", "مدينة" -> GameCategory.COUNTRY
            else -> null
        }
    }
}
