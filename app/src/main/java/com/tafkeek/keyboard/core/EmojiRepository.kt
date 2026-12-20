package com.tafkeek.keyboard.core

enum class EmojiCategory(val labelAr: String, val icon: String) {
    ALL("الكل", "🌐"),
    SMILEYS("وجوه", "😀"),
    PEOPLE("أشخاص", "👋"),
    ANIMALS("حيوانات", "🦁"),
    FOOD("أكل", "🍎"),
    SPORTS("رياضة", "⚽"),
    TRAVEL("سفر", "🚗"),
    OBJECTS("أشياء", "💡"),
    SYMBOLS("رموز", "❤️")
}

data class EmojiEntry(
    val emoji: String,
    val nameAr: String,
    val nameEn: String,
    val category: EmojiCategory,
    val aliasesAr: List<String> = emptyList()
)

data class EmojiMatch(
    val entry: EmojiEntry,
    val score: Int
)

enum class EmojiFormatMode(val labelAr: String) {
    SPLIT_AND_SOLID("1 مفكك و2 صريح"),
    BOTH_SPLIT("الاتنين مفكك"),
    BOTH_SOLID("الاتنين صريح")
}

data class EmojiFormatResult(
    val entries: List<EmojiEntry>,
    val formattedText: String
)

object EmojiRepository {

    private fun e(
        emoji: String,
        nameAr: String,
        nameEn: String,
        cat: EmojiCategory,
        vararg aliases: String
    ): EmojiEntry = EmojiEntry(emoji, nameAr, nameEn, cat, aliases.toList())

    val allEmojis: List<EmojiEntry> = listOf(
        // ==================== وجوه ومشاعر (SMILEYS) ====================
        e("😀", "مبتسم", "grinning face", EmojiCategory.SMILEYS, "سعيد", "فرحان", "ابتسامة"),
        e("😃", "مبتهج", "smiley", EmojiCategory.SMILEYS, "سعيد", "يضحك"),
        e("😄", "ضاحك", "smile", EmojiCategory.SMILEYS, "فرح"),
        e("😁", "بشوش", "grin", EmojiCategory.SMILEYS),
        e("😆", "يضحك", "laughing", EmojiCategory.SMILEYS, "ضحك"),
        e("😅", "ضحكة متوترة", "sweat smile", EmojiCategory.SMILEYS, "عرق"),
        e("🤣", "يضحك بشدة", "rofl", EmojiCategory.SMILEYS, "ضحك هستيري"),
        e("😂", "دموع الفرح", "joy", EmojiCategory.SMILEYS, "يضحك ويبكي", "ضحك"),
        e("🙂", "ابتسامة خفيفة", "slightly smiling", EmojiCategory.SMILEYS, "مبتسم"),
        e("🙃", "وجه مقلوب", "upside down", EmojiCategory.SMILEYS, "مقلوب"),
        e("🫠", "يذوب", "melting face", EmojiCategory.SMILEYS, "ذوبان"),
        e("😉", "غمزة", "wink", EmojiCategory.SMILEYS, "يغمز"),
        e("😊", "خجول", "blush", EmojiCategory.SMILEYS, "مبتسم خجول"),
        e("😇", "ملاك", "innocent", EmojiCategory.SMILEYS, "بريء"),
        e("🥰", "محب", "smiling hearts", EmojiCategory.SMILEYS, "حب", "قلوب"),
        e("😍", "عاشق", "heart eyes", EmojiCategory.SMILEYS, "معجب", "حب"),
        e("🤩", "منبهر", "star struck", EmojiCategory.SMILEYS, "نجوم", "معجب"),
        e("😘", "قبلة", "kissing heart", EmojiCategory.SMILEYS, "بوسة"),
        e("😗", "يقبل", "kissing", EmojiCategory.SMILEYS),
        e("☺️", "مرتاح", "relaxed", EmojiCategory.SMILEYS),
        e("😚", "قبلة خجولة", "kissing closed eyes", EmojiCategory.SMILEYS),
        e("😙", "قبلة مبتسمة", "kissing smiling eyes", EmojiCategory.SMILEYS),
        e("🥲", "ابتسامة بدمعة", "smiling tear", EmojiCategory.SMILEYS),
        e("😋", "لذيذ", "yum", EmojiCategory.SMILEYS, "شهي"),
        e("😛", "يخرج لسانه", "stuck out tongue", EmojiCategory.SMILEYS, "لسان"),
        e("😜", "يمزح", "wink tongue", EmojiCategory.SMILEYS, "غمزة بلسان"),
        e("🤪", "مجنون", "zany face", EmojiCategory.SMILEYS, "مهووس"),
        e("😝", "مقرفص ضاحك", "squinting tongue", EmojiCategory.SMILEYS),
        e("🤑", "طماع", "money mouth", EmojiCategory.SMILEYS, "مال", "فلوس"),
        e("🤗", "عناق", "hugging", EmojiCategory.SMILEYS, "حضن"),
        e("🤭", "يضحك بخجل", "hand over mouth", EmojiCategory.SMILEYS),
        e("🫢", "مصدوم بخجل", "open eyes hand over mouth", EmojiCategory.SMILEYS),
        e("🫣", "يختلس النظر", "peeking eye", EmojiCategory.SMILEYS),
        e("🤫", "صمت", "shushing", EmojiCategory.SMILEYS, "هدوء", "اسكت"),
        e("🤔", "يفكر", "thinking", EmojiCategory.SMILEYS, "تفكير"),
        e("🫡", "تحية", "saluting", EmojiCategory.SMILEYS, "تحية عسكرية"),
        e("🤐", "فم مغلق", "zipper mouth", EmojiCategory.SMILEYS, "كتوم"),
        e("🤨", "متشكك", "raised eyebrow", EmojiCategory.SMILEYS, "مستغرب"),
        e("😐", "محايد", "neutral face", EmojiCategory.SMILEYS),
        e("😑", "بلا تعبير", "expressionless", EmojiCategory.SMILEYS, "ممل"),
        e("😶", "بلا فم", "no mouth", EmojiCategory.SMILEYS, "صامت"),
        e("🫥", "مخفي", "dotted line face", EmojiCategory.SMILEYS),
        e("😶‍🌫️", "وسط الضباب", "face in clouds", EmojiCategory.SMILEYS, "غيم"),
        e("😏", "ساخر", "smirk", EmojiCategory.SMILEYS, "مغرور"),
        e("😒", "مستاء", "unamused", EmojiCategory.SMILEYS, "زهقان"),
        e("🙄", "ملل", "rolling eyes", EmojiCategory.SMILEYS, "يدير عينيه"),
        e("😬", "متوتر", "grimacing", EmojiCategory.SMILEYS, "محرج"),
        e("😮‍💨", "يتنهد", "exhaling", EmojiCategory.SMILEYS, "زفير"),
        e("🤥", "كاذب", "lying face", EmojiCategory.SMILEYS, "كذب", "بينوكيو"),
        e("🫨", "مهتز", "shaking face", EmojiCategory.SMILEYS, "اهتزاز"),
        e("😌", "هادئ", "relieved", EmojiCategory.SMILEYS, "مرتاح"),
        e("😔", "حزين", "pensive", EmojiCategory.SMILEYS, "متأمل"),
        e("😪", "نعسان", "sleepy", EmojiCategory.SMILEYS, "نوم"),
        e("🤤", "يسيل لعابه", "drooling", EmojiCategory.SMILEYS, "جائع"),
        e("😴", "نائم", "sleeping", EmojiCategory.SMILEYS, "نوم"),
        e("😷", "كمامة", "mask", EmojiCategory.SMILEYS, "مريض", "طبي"),
        e("🤒", "مريض", "thermometer", EmojiCategory.SMILEYS, "حمى", "حرارة"),
        e("🤕", "مصاب", "head bandage", EmojiCategory.SMILEYS, "جريح"),
        e("🤢", "غثيان", "nauseated", EmojiCategory.SMILEYS, "مقرف"),
        e("🤮", "يتقيأ", "vomiting", EmojiCategory.SMILEYS),
        e("🤧", "يعطس", "sneezing", EmojiCategory.SMILEYS, "زكام", "عطس"),
        e("🥵", "حر شديد", "hot face", EmojiCategory.SMILEYS, "حران"),
        e("🥶", "برد شديد", "cold face", EmojiCategory.SMILEYS, "بردان", "متجمد"),
        e("🥴", "دايخ", "woozy face", EmojiCategory.SMILEYS, "دوار"),
        e("😵", "دوخة", "dizzy face", EmojiCategory.SMILEYS),
        e("😵‍💫", "مندهش دوار", "spiral eyes", EmojiCategory.SMILEYS),
        e("🤯", "رأس منفجر", "exploding head", EmojiCategory.SMILEYS, "صدمة"),
        e("🤠", "راعي بقر", "cowboy", EmojiCategory.SMILEYS, "قبعة"),
        e("🥳", "احتفال", "partying", EmojiCategory.SMILEYS, "حفلة", "عيد"),
        e("🥸", "متنكر", "disguised", EmojiCategory.SMILEYS, "نظارة شارب"),
        e("😎", "نظارة شمسية", "sunglasses", EmojiCategory.SMILEYS, "رائع", "كول"),
        e("🤓", "ذكي", "nerd", EmojiCategory.SMILEYS, "نظارة", "عبقري"),
        e("🧐", "مدقق", "monocle", EmojiCategory.SMILEYS, "محقق"),
        e("😕", "محتار", "confused", EmojiCategory.SMILEYS),
        e("🫤", "متردد", "diagonal mouth", EmojiCategory.SMILEYS),
        e("😟", "قلق", "worried", EmojiCategory.SMILEYS),
        e("🙁", "عابس", "slightly frowning", EmojiCategory.SMILEYS),
        e("☹️", "عبوس", "frowning", EmojiCategory.SMILEYS, "حزين"),
        e("😮", "مندهش", "open mouth", EmojiCategory.SMILEYS, "مفاجأة"),
        e("😯", "متفاجئ", "hushed", EmojiCategory.SMILEYS),
        e("😲", "مذهول", "astonished", EmojiCategory.SMILEYS),
        e("😳", "محرج", "flushed", EmojiCategory.SMILEYS, "مصدوم"),
        e("🥺", "متوسل", "pleading", EmojiCategory.SMILEYS, "مظلوم"),
        e("🥹", "دموع التأثر", "holding back tears", EmojiCategory.SMILEYS),
        e("😦", "مرتعب", "frowning open mouth", EmojiCategory.SMILEYS),
        e("😧", "متألم", "anguished", EmojiCategory.SMILEYS),
        e("😨", "خائف", "fearful", EmojiCategory.SMILEYS, "خوف"),
        e("😰", "مرعوب", "cold sweat", EmojiCategory.SMILEYS),
        e("😥", "متضايق", "disappointed relieved", EmojiCategory.SMILEYS),
        e("😢", "يبكي", "cry", EmojiCategory.SMILEYS, "دمعة"),
        e("😭", "بكاء شديد", "sob", EmojiCategory.SMILEYS, "يبكي"),
        e("😱", "يصرخ", "scream", EmojiCategory.SMILEYS, "رعب"),
        e("😖", "منزعج", "confounded", EmojiCategory.SMILEYS),
        e("😣", "متوتر متألم", "persevere", EmojiCategory.SMILEYS),
        e("😞", "خائب", "disappointed", EmojiCategory.SMILEYS),
        e("😓", "عرق", "downcast sweat", EmojiCategory.SMILEYS),
        e("😩", "مرهق", "weary", EmojiCategory.SMILEYS),
        e("😫", "متعب", "tired", EmojiCategory.SMILEYS),
        e("🥱", "يتثاءب", "yawning", EmojiCategory.SMILEYS, "نعس"),
        e("😤", "غاضب يزفر", "triumph", EmojiCategory.SMILEYS, "غضب"),
        e("😡", "غضبان", "rage", EmojiCategory.SMILEYS, "غضب شديد"),
        e("😠", "غاضب", "angry", EmojiCategory.SMILEYS),
        e("🤬", "شتيمة", "cursing", EmojiCategory.SMILEYS, "سب"),
        e("😈", "شيطان مبتسم", "smiling imp", EmojiCategory.SMILEYS),
        e("👿", "شيطان غاضب", "imp", EmojiCategory.SMILEYS, "شرير"),
        e("💀", "جمجمة", "skull", EmojiCategory.SMILEYS, "موت", "هيكل"),
        e("☠️", "خطر", "skull crossbones", EmojiCategory.SMILEYS, "سم", "موت"),
        e("💩", "فضلات", "poop", EmojiCategory.SMILEYS, "براز"),
        e("🤡", "مهرج", "clown", EmojiCategory.SMILEYS, "سيرك"),
        e("👹", "وحش", "ogre", EmojiCategory.SMILEYS, "غول"),
        e("👺", "عفريت", "goblin", EmojiCategory.SMILEYS),
        e("👻", "شبح", "ghost", EmojiCategory.SMILEYS, "روح"),
        e("👽", "فضائي", "alien", EmojiCategory.SMILEYS, "كائن فضائي"),
        e("👾", "وحش فضائي", "space invader", EmojiCategory.SMILEYS, "لعبة"),
        e("🤖", "روبوت", "robot", EmojiCategory.SMILEYS, "آلي"),
        e("😺", "قط مبتسم", "smiley cat", EmojiCategory.SMILEYS),
        e("😸", "قط ضاحك", "smile cat", EmojiCategory.SMILEYS),
        e("😹", "قط يضحك", "joy cat", EmojiCategory.SMILEYS),
        e("😻", "قط عاشق", "heart eyes cat", EmojiCategory.SMILEYS),
        e("😼", "قط ساخر", "smirk cat", EmojiCategory.SMILEYS),
        e("😽", "قط يقبل", "kissing cat", EmojiCategory.SMILEYS),
        e("🙀", "قط مصدوم", "scream cat", EmojiCategory.SMILEYS),
        e("😿", "قط باكي", "crying cat", EmojiCategory.SMILEYS),
        e("😾", "قط غاضب", "pouting cat", EmojiCategory.SMILEYS),
        e("🙈", "لا أرى", "see no evil", EmojiCategory.SMILEYS, "قرد"),
        e("🙉", "لا أسمع", "hear no evil", EmojiCategory.SMILEYS, "قرد"),
        e("🙊", "لا أتكلم", "speak no evil", EmojiCategory.SMILEYS, "قرد"),

        // ==================== أشخاص وحركات (PEOPLE) ====================
        e("👋", "تلويح", "wave", EmojiCategory.PEOPLE, "مرحبا", "وداعا"),
        e("🤚", "كف", "raised back of hand", EmojiCategory.PEOPLE),
        e("🖐️", "يد مفتوحة", "hand fingers splayed", EmojiCategory.PEOPLE, "خمسة"),
        e("✋", "يد", "raised hand", EmojiCategory.PEOPLE, "توقف", "كف"),
        e("🖖", "تحية فولكان", "vulcan salute", EmojiCategory.PEOPLE),
        e("🫱", "يد يمين", "rightwards hand", EmojiCategory.PEOPLE),
        e("🫲", "يد يسار", "leftwards hand", EmojiCategory.PEOPLE),
        e("🫳", "يد للأسفل", "palm down", EmojiCategory.PEOPLE),
        e("🫴", "يد للأعلى", "palm up", EmojiCategory.PEOPLE),
        e("🫷", "دفع يسار", "leftwards pushing", EmojiCategory.PEOPLE),
        e("🫸", "دفع يمين", "rightwards pushing", EmojiCategory.PEOPLE),
        e("👌", "ممتاز", "ok hand", EmojiCategory.PEOPLE, "تمام"),
        e("🤌", "إشارة أصابع", "pinched fingers", EmojiCategory.PEOPLE),
        e("🤏", "قليل", "pinching hand", EmojiCategory.PEOPLE, "صغير"),
        e("✌️", "نصر", "victory", EmojiCategory.PEOPLE, "سلام", "اثنان"),
        e("🤞", "أصابع متقاطعة", "crossed fingers", EmojiCategory.PEOPLE, "حظ"),
        e("🫰", "نقود", "hand index thumb crossed", EmojiCategory.PEOPLE, "قلب صغير"),
        e("🤟", "أحبك", "love you gesture", EmojiCategory.PEOPLE),
        e("🤘", "موسيقى روك", "sign of horns", EmojiCategory.PEOPLE),
        e("🤙", "اتصل بي", "call me", EmojiCategory.PEOPLE, "هاتف"),
        e("👈", "يسار", "point left", EmojiCategory.PEOPLE),
        e("👉", "يمين", "point right", EmojiCategory.PEOPLE),
        e("👆", "أعلى", "point up 2", EmojiCategory.PEOPLE),
        e("🖕", "إصبع أوسط", "middle finger", EmojiCategory.PEOPLE),
        e("👇", "أسفل", "point down", EmojiCategory.PEOPLE),
        e("☝️", "إشارة فوق", "point up", EmojiCategory.PEOPLE, "واحد"),
        e("🫵", "أنت", "index pointing at viewer", EmojiCategory.PEOPLE),
        e("👍", "إعجاب", "thumbs up", EmojiCategory.PEOPLE, "موافق", "لايك"),
        e("👎", "عدم إعجاب", "thumbs down", EmojiCategory.PEOPLE, "رفض", "ديسلايك"),
        e("✊", "قبضة مرفوعة", "fist", EmojiCategory.PEOPLE, "قوة"),
        e("👊", "لكمة", "punch", EmojiCategory.PEOPLE, "ضربة"),
        e("🤛", "لكمة يسار", "left facing fist", EmojiCategory.PEOPLE),
        e("🤜", "لكمة يمين", "right facing fist", EmojiCategory.PEOPLE),
        e("👏", "تصفيق", "clap", EmojiCategory.PEOPLE, "تشجيع"),
        e("🙌", "احتفال يدين", "raised hands", EmojiCategory.PEOPLE, "تهنئة"),
        e("🫶", "يد قلب", "heart hands", EmojiCategory.PEOPLE, "حب"),
        e("👐", "يدان مفتوحتان", "open hands", EmojiCategory.PEOPLE),
        e("🤲", "دعاء", "palms up together", EmojiCategory.PEOPLE, "رجاء"),
        e("🤝", "مصافحة", "handshake", EmojiCategory.PEOPLE, "اتفاق", "سلام"),
        e("🙏", "شكر", "pray", EmojiCategory.PEOPLE, "دعاء", "رجاء"),
        e("✍️", "كتابة", "writing hand", EmojiCategory.PEOPLE, "يكتب", "قلم"),
        e("💅", "طلاء أظافر", "nail polish", EmojiCategory.PEOPLE, "مناكير"),
        e("🤳", "سيلفي", "selfie", EmojiCategory.PEOPLE, "صورة"),
        e("💪", "عضلة", "muscle", EmojiCategory.PEOPLE, "قوة", "ذراع"),
        e("🦾", "ذراع آلي", "mechanical arm", EmojiCategory.PEOPLE),
        e("🦿", "ساق آلي", "mechanical leg", EmojiCategory.PEOPLE),
        e("🦵", "ساق", "leg", EmojiCategory.PEOPLE, "رجل"),
        e("🦶", "قدم", "foot", EmojiCategory.PEOPLE),
        e("👂", "أذن", "ear", EmojiCategory.PEOPLE, "سمع"),
        e("🦻", "أذن بسماعة", "ear with hearing aid", EmojiCategory.PEOPLE),
        e("👃", "أنف", "nose", EmojiCategory.PEOPLE, "شم"),
        e("🧠", "دماغ", "brain", EmojiCategory.PEOPLE, "عقل", "مخ"),
        e("🫀", "قلب حقيقي", "anatomical heart", EmojiCategory.PEOPLE),
        e("🫁", "رئتين", "lungs", EmojiCategory.PEOPLE, "تنفس"),
        e("🦷", "سن", "tooth", EmojiCategory.PEOPLE, "أسنان"),
        e("🦴", "عظمة", "bone", EmojiCategory.PEOPLE, "عظم"),
        e("👀", "عيون", "eyes", EmojiCategory.PEOPLE, "نظر"),
        e("👁️", "عين", "eye", EmojiCategory.PEOPLE, "رؤية"),
        e("👅", "لسان", "tongue", EmojiCategory.PEOPLE, "تذوق"),
        e("👄", "فم", "lips", EmojiCategory.PEOPLE, "شفاه"),
        e("🫦", "عض شفة", "biting lip", EmojiCategory.PEOPLE),
        e("👶", "رضيع", "baby", EmojiCategory.PEOPLE, "طفل"),
        e("🧒", "طفل", "child", EmojiCategory.PEOPLE),
        e("👦", "ولد", "boy", EmojiCategory.PEOPLE, "صبي"),
        e("👧", "بنت", "girl", EmojiCategory.PEOPLE, "فتاة"),
        e("🧑", "شخص", "person", EmojiCategory.PEOPLE),
        e("👨", "رجل", "man", EmojiCategory.PEOPLE),
        e("👩", "امرأة", "woman", EmojiCategory.PEOPLE, "سيدة"),
        e("🧔", "رجل بلحية", "bearded person", EmojiCategory.PEOPLE, "لحية"),
        e("👴", "رجل مسن", "older man", EmojiCategory.PEOPLE, "جد", "عجوز"),
        e("👵", "امرأة مسنة", "older woman", EmojiCategory.PEOPLE, "جدة", "عجوز"),
        e("👮", "شرطي", "police officer", EmojiCategory.PEOPLE, "شرطة", "ضابط"),
        e("🕵️", "محقق", "detective", EmojiCategory.PEOPLE, "جاسوس"),
        e("💂", "حارس", "guard", EmojiCategory.PEOPLE, "جندي"),
        e("🥷", "نينجا", "ninja", EmojiCategory.PEOPLE),
        e("👷", "عامل بناء", "construction worker", EmojiCategory.PEOPLE, "مهندس"),
        e("🫅", "ملك", "person with crown", EmojiCategory.PEOPLE, "حاكم"),
        e("🤴", "أمير", "prince", EmojiCategory.PEOPLE),
        e("👸", "أميرة", "princess", EmojiCategory.PEOPLE, "ملكة"),
        e("👳", "عمامة", "person wearing turban", EmojiCategory.PEOPLE),
        e("👲", "قبعة صينية", "person with skullcap", EmojiCategory.PEOPLE),
        e("🧕", "محجبة", "woman with headscarf", EmojiCategory.PEOPLE, "حجاب"),
        e("🤵", "عريس", "person in tuxedo", EmojiCategory.PEOPLE, "بدلة"),
        e("👰", "عروس", "person with veil", EmojiCategory.PEOPLE, "زفاف"),
        e("🤰", "حامل", "pregnant woman", EmojiCategory.PEOPLE),
        e("🤱", "رضاعة", "breast feeding", EmojiCategory.PEOPLE, "أم"),
        e("👼", "ملاك صغير", "baby angel", EmojiCategory.PEOPLE),
        e("🎅", "بابا نويل", "santa", EmojiCategory.PEOPLE, "سانتا"),
        e("🤶", "ماما نويل", "mrs claus", EmojiCategory.PEOPLE),
        e("🦸", "بطل خارق", "superhero", EmojiCategory.PEOPLE, "سوبرمان"),
        e("🦹", "شرير خارق", "supervillain", EmojiCategory.PEOPLE),
        e("🧙", "ساحر", "mage", EmojiCategory.PEOPLE, "سحر"),
        e("🧚", "جنية", "fairy", EmojiCategory.PEOPLE),
        e("🧛", "مصاص دماء", "vampire", EmojiCategory.PEOPLE, "دراكولا"),
        e("🧜", "حورية بحر", "merperson", EmojiCategory.PEOPLE),
        e("🧝", "قزم خيالي", "elf", EmojiCategory.PEOPLE),
        e("🧞", "مارد", "genie", EmojiCategory.PEOPLE, "جني"),
        e("🧟", "زومبي", "zombie", EmojiCategory.PEOPLE),
        e("🧌", "غول", "troll", EmojiCategory.PEOPLE),
        e("💆", "تدليك", "massage", EmojiCategory.PEOPLE),
        e("💇", "حلاقة", "haircut", EmojiCategory.PEOPLE, "قص شعر"),
        e("🚶", "يمشي", "walking", EmojiCategory.PEOPLE, "مشي"),
        e("🧍", "واقف", "standing", EmojiCategory.PEOPLE),
        e("🧎", "راكع", "kneeling", EmojiCategory.PEOPLE),
        e("🏃", "يركض", "running", EmojiCategory.PEOPLE, "جري", "يجري"),
        e("💃", "راقصة", "dancer", EmojiCategory.PEOPLE, "رقص"),
        e("🕺", "راقص", "man dancing", EmojiCategory.PEOPLE),
        e("👯", "راقصتان", "dancing people", EmojiCategory.PEOPLE),
        e("🧖", "ساونا", "steamy room", EmojiCategory.PEOPLE),
        e("🧗", "متسلق", "climbing", EmojiCategory.PEOPLE, "تسلق"),
        e("🤺", "مبارزة", "fencing", EmojiCategory.PEOPLE, "سيف"),
        e("🏇", "فروسية", "horse racing", EmojiCategory.PEOPLE, "سباق خيل"),
        e("⛷️", "متزلج ثلج", "skier", EmojiCategory.PEOPLE),
        e("🏂", "تزلج لوح", "snowboarder", EmojiCategory.PEOPLE),
        e("🏌️", "غولف", "golfer", EmojiCategory.PEOPLE),
        e("🏄", "ركوب أمواج", "surfer", EmojiCategory.PEOPLE),
        e("🚣", "تجديف", "rowboat", EmojiCategory.PEOPLE),
        e("🏊", "سباح", "swimmer", EmojiCategory.PEOPLE, "سباحة"),
        e("⛹️", "لاعب سلة", "bouncing ball", EmojiCategory.PEOPLE),
        e("🏋️", "رفع أثقال", "weight lifter", EmojiCategory.PEOPLE, "حديد"),
        e("🚴", "دراج", "bicyclist", EmojiCategory.PEOPLE),
        e("🚵", "دراج جبلي", "mountain bicyclist", EmojiCategory.PEOPLE),
        e("🤸", "جمباز", "cartwheeling", EmojiCategory.PEOPLE),
        e("🤼", "مصارعة", "wrestling", EmojiCategory.PEOPLE),
        e("🤽", "كرة ماء", "water polo", EmojiCategory.PEOPLE),
        e("🤾", "كرة يد", "handball", EmojiCategory.PEOPLE),
        e("🤹", "بهلوان", "juggling", EmojiCategory.PEOPLE),
        e("🧘", "يوغا", "lotus position", EmojiCategory.PEOPLE, "تأمل"),
        e("🛀", "استحمام", "bath", EmojiCategory.PEOPLE, "حمام"),
        e("🛌", "نائم في سرير", "sleeping bed", EmojiCategory.PEOPLE),
        e("👭", "صديقتان", "two women holding hands", EmojiCategory.PEOPLE),
        e("👫", "زوجان", "woman and man holding hands", EmojiCategory.PEOPLE),
        e("👬", "صديقان", "two men holding hands", EmojiCategory.PEOPLE),
        e("💏", "قبلة زوجين", "kiss", EmojiCategory.PEOPLE),
        e("💑", "حب زوجين", "couple with heart", EmojiCategory.PEOPLE),
        e("👪", "عائلة", "family", EmojiCategory.PEOPLE, "أسرة"),
        e("🗣️", "متحدث", "speaking head", EmojiCategory.PEOPLE, "كلام", "صوت"),
        e("👤", "شخصية", "bust silhouette", EmojiCategory.PEOPLE, "حساب"),
        e("👥", "أشخاص", "busts silhouette", EmojiCategory.PEOPLE, "مجموعة"),
        e("🫂", "حضن", "people hugging", EmojiCategory.PEOPLE, "عناق"),
        e("👣", "آثار أقدام", "footprints", EmojiCategory.PEOPLE, "خطوات"),
        e("👨‍⚕️", "طبيب", "doctor", EmojiCategory.PEOPLE, "دكتور"),
        e("👩‍⚕️", "طبيبة", "female doctor", EmojiCategory.PEOPLE, "دكتورة"),
        e("👨‍🎓", "طالب", "student", EmojiCategory.PEOPLE, "تخرج"),
        e("👨‍🏫", "معلم", "teacher", EmojiCategory.PEOPLE, "أستاذ", "مدرس"),
        e("👨‍⚖️", "قاضي", "judge", EmojiCategory.PEOPLE, "عدل"),
        e("👨‍🌾", "مزارع", "farmer", EmojiCategory.PEOPLE, "فلاح"),
        e("👨‍🍳", "طباخ", "cook", EmojiCategory.PEOPLE, "شيف"),
        e("👨‍🔧", "ميكانيكي", "mechanic", EmojiCategory.PEOPLE),
        e("👨‍💼", "موظف", "office worker", EmojiCategory.PEOPLE),
        e("👨‍🔬", "عالم", "scientist", EmojiCategory.PEOPLE),
        e("👨‍💻", "مبرمج", "technologist", EmojiCategory.PEOPLE, "كمبيوتر"),
        e("👨‍🎤", "مغني", "singer", EmojiCategory.PEOPLE),
        e("👨‍🎨", "رسام", "artist", EmojiCategory.PEOPLE),
        e("👨‍✈️", "طيار", "pilot", EmojiCategory.PEOPLE),
        e("👨‍🚀", "رائد فضاء", "astronaut", EmojiCategory.PEOPLE, "فضاء"),
        e("👨‍🚒", "إطفائي", "firefighter", EmojiCategory.PEOPLE, "مطافئ"),

        // ==================== حيوانات وطبيعة (ANIMALS) ====================
        e("🐶", "كلب", "dog", EmojiCategory.ANIMALS, "جرو"),
        e("🐱", "قطة", "cat", EmojiCategory.ANIMALS, "قط"),
        e("🐭", "فأر", "mouse", EmojiCategory.ANIMALS),
        e("🐹", "هامستر", "hamster", EmojiCategory.ANIMALS),
        e("🐰", "أرنب", "rabbit", EmojiCategory.ANIMALS),
        e("🦊", "ثعلب", "fox", EmojiCategory.ANIMALS),
        e("🐻", "دب", "bear", EmojiCategory.ANIMALS),
        e("🐼", "باندا", "panda", EmojiCategory.ANIMALS),
        e("🐻‍❄️", "دب قطبي", "polar bear", EmojiCategory.ANIMALS),
        e("🐨", "كوالا", "koala", EmojiCategory.ANIMALS),
        e("🐯", "نمر", "tiger", EmojiCategory.ANIMALS),
        e("🦁", "أسد", "lion", EmojiCategory.ANIMALS),
        e("🐮", "بقرة", "cow", EmojiCategory.ANIMALS),
        e("🐷", "خنزير", "pig", EmojiCategory.ANIMALS),
        e("🐽", "أنف خنزير", "pig nose", EmojiCategory.ANIMALS),
        e("🐸", "ضفدع", "frog", EmojiCategory.ANIMALS),
        e("🐵", "قرد", "monkey face", EmojiCategory.ANIMALS),
        e("🐒", "قرد كامل", "monkey", EmojiCategory.ANIMALS),
        e("🦍", "غوريلا", "gorilla", EmojiCategory.ANIMALS),
        e("🦧", "إنسان الغاب", "orangutan", EmojiCategory.ANIMALS),
        e("🐔", "دجاجة", "chicken", EmojiCategory.ANIMALS, "فرخة"),
        e("🐧", "بطريق", "penguin", EmojiCategory.ANIMALS),
        e("🐦", "طائر", "bird", EmojiCategory.ANIMALS, "عصفور"),
        e("🐤", "كتكوت", "baby chick", EmojiCategory.ANIMALS, "صوص"),
        e("🐣", "كتكوت يفقس", "hatching chick", EmojiCategory.ANIMALS),
        e("🐥", "فرخ", "front chick", EmojiCategory.ANIMALS),
        e("🦆", "بطة", "duck", EmojiCategory.ANIMALS),
        e("🦅", "نسر", "eagle", EmojiCategory.ANIMALS, "صقر"),
        e("🦉", "بومة", "owl", EmojiCategory.ANIMALS),
        e("🦇", "خفاش", "bat", EmojiCategory.ANIMALS, "وطواط"),
        e("🐺", "ذئب", "wolf", EmojiCategory.ANIMALS),
        e("🐗", "خنزير بري", "boar", EmojiCategory.ANIMALS),
        e("🐴", "حصان", "horse face", EmojiCategory.ANIMALS, "فرس"),
        e("🦄", "يونيكورن", "unicorn", EmojiCategory.ANIMALS, "وحيد القرن الخرافي"),
        e("🐝", "نحلة", "bee", EmojiCategory.ANIMALS),
        e("🪱", "دودة", "worm", EmojiCategory.ANIMALS),
        e("🐛", "يرقة", "bug", EmojiCategory.ANIMALS, "دودة"),
        e("🦋", "فراشة", "butterfly", EmojiCategory.ANIMALS),
        e("🐌", "حلزون", "snail", EmojiCategory.ANIMALS),
        e("🐞", "دعسوقة", "ladybug", EmojiCategory.ANIMALS, "خنفساء"),
        e("🐜", "نملة", "ant", EmojiCategory.ANIMALS),
        e("🪰", "ذبابة", "fly", EmojiCategory.ANIMALS),
        e("🪲", "خنفساء", "beetle", EmojiCategory.ANIMALS),
        e("🪳", "صرصور", "cockroach", EmojiCategory.ANIMALS),
        e("🦟", "بعوضة", "mosquito", EmojiCategory.ANIMALS, "ناموسة"),
        e("🦗", "جرادة", "cricket", EmojiCategory.ANIMALS, "صرصور الليل"),
        e("🕷️", "عنكبوت", "spider", EmojiCategory.ANIMALS),
        e("🕸️", "شبكة عنكبوت", "spider web", EmojiCategory.ANIMALS),
        e("🦂", "عقرب", "scorpion", EmojiCategory.ANIMALS),
        e("🐢", "سلحفاة", "turtle", EmojiCategory.ANIMALS),
        e("🐍", "ثعبان", "snake", EmojiCategory.ANIMALS, "حية", "أفعى"),
        e("🦎", "سحلية", "lizard", EmojiCategory.ANIMALS),
        e("🦖", "ديناصور", "t-rex", EmojiCategory.ANIMALS),
        e("🦕", "ديناصور طويل", "sauropod", EmojiCategory.ANIMALS),
        e("🐙", "أخطبوط", "octopus", EmojiCategory.ANIMALS),
        e("🦑", "حبار", "squid", EmojiCategory.ANIMALS),
        e("🦐", "جمبري", "shrimp", EmojiCategory.ANIMALS, "روبيان"),
        e("🦞", "كركند", "lobster", EmojiCategory.ANIMALS, "استاكوزا"),
        e("🦀", "سلطعون", "crab", EmojiCategory.ANIMALS, "كابوريا"),
        e("🐡", "سمكة منتفخة", "blowfish", EmojiCategory.ANIMALS),
        e("🐠", "سمكة ملونة", "tropical fish", EmojiCategory.ANIMALS),
        e("🐟", "سمكة", "fish", EmojiCategory.ANIMALS, "سمك"),
        e("🐬", "دولفين", "dolphin", EmojiCategory.ANIMALS),
        e("🐳", "حوت يبخ ماء", "spouting whale", EmojiCategory.ANIMALS),
        e("🐋", "حوت", "whale", EmojiCategory.ANIMALS),
        e("🦈", "قرش", "shark", EmojiCategory.ANIMALS, "سمك القرش"),
        e("🦭", "فقمة", "seal", EmojiCategory.ANIMALS),
        e("🐊", "تمساح", "crocodile", EmojiCategory.ANIMALS),
        e("🐅", "ببر", "tiger2", EmojiCategory.ANIMALS, "نمر"),
        e("🐆", "فهد", "leopard", EmojiCategory.ANIMALS),
        e("🦓", "حمار وحشي", "zebra", EmojiCategory.ANIMALS),
        e("🫏", "حمار", "donkey", EmojiCategory.ANIMALS),
        e("🐎", "جواد", "racehorse", EmojiCategory.ANIMALS, "حصان"),
        e("🦬", "ثور أمريكي", "bison", EmojiCategory.ANIMALS),
        e("🐃", "جاموس", "water buffalo", EmojiCategory.ANIMALS),
        e("🐂", "ثور", "ox", EmojiCategory.ANIMALS),
        e("🐄", "بقرة كاملة", "cow2", EmojiCategory.ANIMALS),
        e("🦌", "غزال", "deer", EmojiCategory.ANIMALS, "أيل"),
        e("🫎", "موس", "moose", EmojiCategory.ANIMALS),
        e("🐪", "جمل", "dromedary camel", EmojiCategory.ANIMALS, "ناقة"),
        e("🐫", "جمل بسنامين", "camel", EmojiCategory.ANIMALS),
        e("🦙", "لاما", "llama", EmojiCategory.ANIMALS),
        e("🦒", "زرافة", "giraffe", EmojiCategory.ANIMALS),
        e("🐘", "فيل", "elephant", EmojiCategory.ANIMALS),
        e("🦣", "ماموث", "mammoth", EmojiCategory.ANIMALS),
        e("🦏", "وحيد القرن", "rhino", EmojiCategory.ANIMALS, "خرتيت"),
        e("🦛", "فرس النهر", "hippo", EmojiCategory.ANIMALS),
        e("🐁", "فأر أبيض", "mouse2", EmojiCategory.ANIMALS),
        e("🐀", "جرذ", "rat", EmojiCategory.ANIMALS),
        e("🦔", "قنفذ", "hedgehog", EmojiCategory.ANIMALS),
        e("🐇", "أرنب كامل", "rabbit2", EmojiCategory.ANIMALS),
        e("🐿️", "سنجاب", "chipmunk", EmojiCategory.ANIMALS),
        e("🦫", "قندس", "beaver", EmojiCategory.ANIMALS),
        e("🦘", "كنغر", "kangaroo", EmojiCategory.ANIMALS),
        e("🦡", "غرير", "badger", EmojiCategory.ANIMALS),
        e("🦝", "راكون", "raccoon", EmojiCategory.ANIMALS),
        e("🦨", "ظربان", "skunk", EmojiCategory.ANIMALS),
        e("🦥", "كسلان", "sloth", EmojiCategory.ANIMALS),
        e("🦦", "قضاعة", "otter", EmojiCategory.ANIMALS, "ثعلب الماء"),
        e("🐾", "مخلب", "paw prints", EmojiCategory.ANIMALS, "آثار حيوان"),
        e("🐕", "كلب كامل", "dog2", EmojiCategory.ANIMALS),
        e("🐩", "كلب زينة", "poodle", EmojiCategory.ANIMALS),
        e("🐈", "قط كامل", "cat2", EmojiCategory.ANIMALS),
        e("🐈‍⬛", "قط أسود", "black cat", EmojiCategory.ANIMALS),
        e("🐓", "ديك", "rooster", EmojiCategory.ANIMALS),
        e("🦃", "ديك رومي", "turkey", EmojiCategory.ANIMALS),
        e("🦤", "طائر دودو", "dodo", EmojiCategory.ANIMALS),
        e("🦚", "طاووس", "peacock", EmojiCategory.ANIMALS),
        e("🦜", "ببغاء", "parrot", EmojiCategory.ANIMALS),
        e("🦢", "بجعة", "swan", EmojiCategory.ANIMALS, "إوزة"),
        e("🦩", "فلامنغو", "flamingo", EmojiCategory.ANIMALS, "نحام"),
        e("🕊️", "حمامة", "dove", EmojiCategory.ANIMALS, "سلام"),
        e("🪿", "إوزة", "goose", EmojiCategory.ANIMALS),
        e("🪶", "ريشة", "feather", EmojiCategory.ANIMALS),
        e("🐉", "تنين", "dragon", EmojiCategory.ANIMALS),
        e("🐲", "وجه تنين", "dragon face", EmojiCategory.ANIMALS),
        e("🌵", "صبار", "cactus", EmojiCategory.ANIMALS),
        e("🎄", "شجرة عيد", "christmas tree", EmojiCategory.ANIMALS),
        e("🌲", "صنوبر", "evergreen tree", EmojiCategory.ANIMALS, "شجرة"),
        e("🌳", "شجرة", "deciduous tree", EmojiCategory.ANIMALS),
        e("🌴", "نخلة", "palm tree", EmojiCategory.ANIMALS, "نخيل"),
        e("🪵", "خشب", "wood", EmojiCategory.ANIMALS, "جذع"),
        e("🌱", "نبتة", "seedling", EmojiCategory.ANIMALS, "شتلة"),
        e("🌿", "عشب", "herb", EmojiCategory.ANIMALS, "نبات"),
        e("☘️", "برسيم", "shamrock", EmojiCategory.ANIMALS),
        e("🍀", "ورقة حظ", "four leaf clover", EmojiCategory.ANIMALS),
        e("🎍", "خيزران", "bamboo", EmojiCategory.ANIMALS),
        e("🪴", "أصيص نبات", "potted plant", EmojiCategory.ANIMALS),
        e("🎋", "شجرة تاناباتا", "tanabata tree", EmojiCategory.ANIMALS),
        e("🍃", "أوراق", "leaves", EmojiCategory.ANIMALS),
        e("🍂", "ورقة خريف", "fallen leaf", EmojiCategory.ANIMALS),
        e("🍁", "ورقة قيقب", "maple leaf", EmojiCategory.ANIMALS, "كندا"),
        e("🌾", "قمح", "ear of rice", EmojiCategory.ANIMALS, "سنبلة"),
        e("💐", "باقة ورد", "bouquet", EmojiCategory.ANIMALS, "زهور"),
        e("🌷", "توليب", "tulip", EmojiCategory.ANIMALS, "زهرة"),
        e("🪷", "لوتس", "lotus", EmojiCategory.ANIMALS),
        e("🌹", "وردة", "rose", EmojiCategory.ANIMALS, "جوري"),
        e("🥀", "وردة ذابلة", "wilted flower", EmojiCategory.ANIMALS),
        e("🌺", "زهرة حمراء", "hibiscus", EmojiCategory.ANIMALS),
        e("🌸", "زهرة كرز", "cherry blossom", EmojiCategory.ANIMALS),
        e("🪻", "خزامى", "hyacinth", EmojiCategory.ANIMALS),
        e("🌼", "زهرة صفراء", "blossom", EmojiCategory.ANIMALS),
        e("🌻", "عباد الشمس", "sunflower", EmojiCategory.ANIMALS, "دوار الشمس"),
        e("🌞", "شمس مبتسمة", "sun with face", EmojiCategory.ANIMALS),
        e("🌝", "قمر مبتسم", "full moon with face", EmojiCategory.ANIMALS),
        e("🌛", "هلال", "first quarter moon", EmojiCategory.ANIMALS),
        e("🌜", "قمر", "last quarter moon", EmojiCategory.ANIMALS),
        e("🌑", "محاق", "new moon", EmojiCategory.ANIMALS),
        e("🌕", "بدر", "full moon", EmojiCategory.ANIMALS, "قمر مكتمل"),
        e("🌙", "هلال", "crescent moon", EmojiCategory.ANIMALS, "قمر", "ليل"),
        e("🌍", "أرض", "earth africa", EmojiCategory.ANIMALS, "كوكب", "عالم"),
        e("🌎", "كرة أرضية", "earth americas", EmojiCategory.ANIMALS),
        e("🌏", "كوكب الأرض", "earth asia", EmojiCategory.ANIMALS),
        e("🪐", "زحل", "ringed planet", EmojiCategory.ANIMALS, "كوكب"),
        e("💫", "دوار نجوم", "dizzy", EmojiCategory.ANIMALS),
        e("⭐", "نجمة", "star", EmojiCategory.ANIMALS),
        e("🌟", "نجمة لامعة", "star2", EmojiCategory.ANIMALS),
        e("✨", "بريق", "sparkles", EmojiCategory.ANIMALS, "لمعان"),
        e("⚡", "برق", "zap", EmojiCategory.ANIMALS, "صاعقة", "كهرباء"),
        e("☄️", "مذنب", "comet", EmojiCategory.ANIMALS, "نيزك"),
        e("🔥", "نار", "fire", EmojiCategory.ANIMALS, "حريق", "لهب"),
        e("🌈", "قوس قزح", "rainbow", EmojiCategory.ANIMALS),
        e("☀️", "شمس", "sunny", EmojiCategory.ANIMALS),
        e("🌤️", "مشمس جزئيا", "sun small cloud", EmojiCategory.ANIMALS),
        e("⛅", "غائم جزئيا", "partly sunny", EmojiCategory.ANIMALS),
        e("☁️", "سحابة", "cloud", EmojiCategory.ANIMALS, "غيمة"),
        e("🌧️", "مطر", "cloud rain", EmojiCategory.ANIMALS),
        e("⛈️", "عاصفة رعدية", "thunder cloud rain", EmojiCategory.ANIMALS),
        e("🌩️", "برق وسحاب", "cloud lightning", EmojiCategory.ANIMALS),
        e("❄️", "ثلج", "snowflake", EmojiCategory.ANIMALS, "ندفة ثلج"),
        e("☃️", "رجل ثلج", "snowman", EmojiCategory.ANIMALS),
        e("🌬️", "رياح", "wind face", EmojiCategory.ANIMALS),
        e("🌪️", "إعصار", "tornado", EmojiCategory.ANIMALS),
        e("🌫️", "ضباب", "fog", EmojiCategory.ANIMALS),
        e("🌊", "موجة", "ocean", EmojiCategory.ANIMALS, "بحر"),
        e("💧", "قطرة", "droplet", EmojiCategory.ANIMALS, "ماء"),
        e("☂️", "مظلة", "umbrella", EmojiCategory.ANIMALS, "شمسية"),
        e("☔", "مظلة ومطر", "umbrella rain", EmojiCategory.ANIMALS),

        // ==================== أكل ومشروبات (FOOD) ====================
        e("🍏", "تفاحة خضراء", "green apple", EmojiCategory.FOOD),
        e("🍎", "تفاحة", "apple", EmojiCategory.FOOD, "تفاح"),
        e("🍐", "كمثرى", "pear", EmojiCategory.FOOD, "إجاص"),
        e("🍊", "برتقالة", "tangerine", EmojiCategory.FOOD, "برتقال", "يوسفي"),
        e("🍋", "ليمونة", "lemon", EmojiCategory.FOOD, "ليمون"),
        e("🍌", "موزة", "banana", EmojiCategory.FOOD, "موز"),
        e("🍉", "بطيخ", "watermelon", EmojiCategory.FOOD, "حبحب", "رقي"),
        e("🍇", "عنب", "grapes", EmojiCategory.FOOD),
        e("🍓", "فراولة", "strawberry", EmojiCategory.FOOD, "فريز"),
        e("🫐", "توت أزرق", "blueberries", EmojiCategory.FOOD, "توت"),
        e("🍈", "شمام", "melon", EmojiCategory.FOOD, "كنتالوب"),
        e("🍒", "كرز", "cherries", EmojiCategory.FOOD),
        e("🍑", "خوخ", "peach", EmojiCategory.FOOD),
        e("🥭", "مانجو", "mango", EmojiCategory.FOOD),
        e("🍍", "أناناس", "pineapple", EmojiCategory.FOOD),
        e("🥥", "جوز الهند", "coconut", EmojiCategory.FOOD),
        e("🥝", "كيوي", "kiwi", EmojiCategory.FOOD),
        e("🍅", "طماطم", "tomato", EmojiCategory.FOOD, "بندورة"),
        e("🫒", "زيتون", "olive", EmojiCategory.FOOD),
        e("🥑", "أفوكادو", "avocado", EmojiCategory.FOOD),
        e("🍆", "باذنجان", "eggplant", EmojiCategory.FOOD),
        e("🥔", "بطاطس", "potato", EmojiCategory.FOOD, "بطاطا"),
        e("🥕", "جزر", "carrot", EmojiCategory.FOOD),
        e("🌽", "ذرة", "corn", EmojiCategory.FOOD),
        e("🌶️", "فلفل حار", "hot pepper", EmojiCategory.FOOD, "شطة"),
        e("🫑", "فلفل رومي", "bell pepper", EmojiCategory.FOOD),
        e("🥒", "خيار", "cucumber", EmojiCategory.FOOD),
        e("🥬", "خس", "leafy green", EmojiCategory.FOOD, "ملفوف"),
        e("🥦", "بروكلي", "broccoli", EmojiCategory.FOOD),
        e("🧄", "ثوم", "garlic", EmojiCategory.FOOD),
        e("🧅", "بصل", "onion", EmojiCategory.FOOD),
        e("🥜", "فول سوداني", "peanuts", EmojiCategory.FOOD),
        e("🫘", "فاصوليا", "beans", EmojiCategory.FOOD),
        e("🌰", "كستناء", "chestnut", EmojiCategory.FOOD, "أبو فروة"),
        e("🫚", "زنجبيل", "ginger", EmojiCategory.FOOD),
        e("🫛", "بازلاء", "pea pod", EmojiCategory.FOOD),
        e("🍄", "فطر", "mushroom", EmojiCategory.FOOD, "مشروم"),
        e("🍞", "خبز", "bread", EmojiCategory.FOOD, "عيش", "توست"),
        e("🥐", "كرواسون", "croissant", EmojiCategory.FOOD),
        e("🥖", "خبز فرنسي", "baguette", EmojiCategory.FOOD),
        e("🫓", "رغيف", "flatbread", EmojiCategory.FOOD, "خبز عربي"),
        e("🥨", "بريتزل", "pretzel", EmojiCategory.FOOD),
        e("🥯", "بيغل", "bagel", EmojiCategory.FOOD),
        e("🥞", "بان كيك", "pancakes", EmojiCategory.FOOD),
        e("🧇", "وافل", "waffle", EmojiCategory.FOOD),
        e("🧀", "جبنة", "cheese", EmojiCategory.FOOD, "جبن"),
        e("🍖", "لحم بعظم", "meat on bone", EmojiCategory.FOOD, "لحمة"),
        e("🍗", "فخذ دجاج", "poultry leg", EmojiCategory.FOOD, "دجاج"),
        e("🥩", "ستيك", "cut of meat", EmojiCategory.FOOD, "شريحة لحم"),
        e("🥓", "لحم مقدد", "bacon", EmojiCategory.FOOD),
        e("🍔", "برجر", "hamburger", EmojiCategory.FOOD, "همبرجر"),
        e("🍟", "بطاطس مقلية", "fries", EmojiCategory.FOOD),
        e("🍕", "بيتزا", "pizza", EmojiCategory.FOOD),
        e("🌭", "هوت دوغ", "hotdog", EmojiCategory.FOOD, "سجق"),
        e("🥪", "ساندويتش", "sandwich", EmojiCategory.FOOD),
        e("🌮", "تاكو", "taco", EmojiCategory.FOOD),
        e("🌯", "بوريتو", "burrito", EmojiCategory.FOOD, "شاورما"),
        e("🫔", "تامالي", "tamale", EmojiCategory.FOOD),
        e("🥙", "فلافل", "stuffed flatbread", EmojiCategory.FOOD, "شاورما"),
        e("🧆", "طعمية", "falafel", EmojiCategory.FOOD, "فلافل"),
        e("🥚", "بيضة", "egg", EmojiCategory.FOOD, "بيض"),
        e("🍳", "بيض مقلي", "fried egg", EmojiCategory.FOOD, "مقلاة"),
        e("🥘", "طاجن", "shallow pan of food", EmojiCategory.FOOD, "باييلا"),
        e("🍲", "حساء", "stew", EmojiCategory.FOOD, "شوربة", "مرق"),
        e("🫕", "فوندو", "fondue", EmojiCategory.FOOD),
        e("🥣", "وعاء", "bowl with spoon", EmojiCategory.FOOD, "طبق"),
        e("🥗", "سلطة", "green salad", EmojiCategory.FOOD),
        e("🍿", "فشار", "popcorn", EmojiCategory.FOOD),
        e("🧈", "زبدة", "butter", EmojiCategory.FOOD),
        e("🧂", "ملح", "salt", EmojiCategory.FOOD),
        e("🥫", "معلبات", "canned food", EmojiCategory.FOOD),
        e("🍱", "بنتو", "bento", EmojiCategory.FOOD),
        e("🍘", "بسكويت أرز", "rice cracker", EmojiCategory.FOOD),
        e("🍙", "كرة أرز", "rice ball", EmojiCategory.FOOD),
        e("🍚", "أرز", "cooked rice", EmojiCategory.FOOD, "رز"),
        e("🍛", "كاري", "curry", EmojiCategory.FOOD),
        e("🍜", "نودلز", "ramen", EmojiCategory.FOOD, "معكرونة", "رامن"),
        e("🍝", "سباغيتي", "spaghetti", EmojiCategory.FOOD, "مكرونة"),
        e("🍠", "بطاطا حلوة", "sweet potato", EmojiCategory.FOOD),
        e("🍢", "أودين", "oden", EmojiCategory.FOOD),
        e("🍣", "سوشي", "sushi", EmojiCategory.FOOD),
        e("🍤", "جمبري مقلي", "fried shrimp", EmojiCategory.FOOD),
        e("🍥", "كعكة سمك", "fish cake", EmojiCategory.FOOD),
        e("🥮", "كعكة قمر", "moon cake", EmojiCategory.FOOD),
        e("🍡", "دانغو", "dango", EmojiCategory.FOOD),
        e("🥟", "زلابية", "dumpling", EmojiCategory.FOOD),
        e("🥠", "بسكويت حظ", "fortune cookie", EmojiCategory.FOOD),
        e("🥡", "علبة طعام", "takeout box", EmojiCategory.FOOD),
        e("🦪", "محار", "oyster", EmojiCategory.FOOD),
        e("🍦", "آيس كريم", "icecream", EmojiCategory.FOOD, "بوظة"),
        e("🍧", "ثلج مجروش", "shaved ice", EmojiCategory.FOOD),
        e("🍨", "مثلجات", "ice cream", EmojiCategory.FOOD),
        e("🍩", "دونات", "doughnut", EmojiCategory.FOOD),
        e("🍪", "كوكيز", "cookie", EmojiCategory.FOOD, "بسكويت"),
        e("🎂", "تورتة", "birthday cake", EmojiCategory.FOOD, "كيكة", "عيد ميلاد"),
        e("🍰", "قطعة كيك", "cake", EmojiCategory.FOOD),
        e("🧁", "كب كيك", "cupcake", EmojiCategory.FOOD),
        e("🥧", "فطيرة", "pie", EmojiCategory.FOOD),
        e("🍫", "شوكولاتة", "chocolate bar", EmojiCategory.FOOD),
        e("🍬", "حلوى", "candy", EmojiCategory.FOOD, "بونبون"),
        e("🍭", "مصاصة", "lollipop", EmojiCategory.FOOD),
        e("🍮", "كريم كراميل", "custard", EmojiCategory.FOOD),
        e("🍯", "عسل", "honey pot", EmojiCategory.FOOD),
        e("🍼", "رضاعة", "baby bottle", EmojiCategory.FOOD, "حليب"),
        e("🥛", "كوب حليب", "glass of milk", EmojiCategory.FOOD, "لبن"),
        e("☕", "قهوة", "coffee", EmojiCategory.FOOD, "شاي ساخن"),
        e("🫖", "إبريق شاي", "teapot", EmojiCategory.FOOD, "براد"),
        e("🍵", "شاي أخضر", "tea", EmojiCategory.FOOD, "شاي"),
        e("🍶", "ساكي", "sake", EmojiCategory.FOOD),
        e("🍾", "زجاجة", "champagne", EmojiCategory.FOOD),
        e("🍷", "كأس", "wine glass", EmojiCategory.FOOD),
        e("🍸", "كوكتيل", "cocktail", EmojiCategory.FOOD),
        e("🍹", "عصير استوائي", "tropical drink", EmojiCategory.FOOD, "عصير"),
        e("🍺", "مشروب", "beer", EmojiCategory.FOOD),
        e("🍻", "نخب", "beers", EmojiCategory.FOOD),
        e("🥂", "كؤوس", "clinking glasses", EmojiCategory.FOOD),
        e("🥃", "كوب زجاج", "tumbler glass", EmojiCategory.FOOD),
        e("🫗", "سكب", "pouring liquid", EmojiCategory.FOOD),
        e("🥤", "عصير", "cup with straw", EmojiCategory.FOOD, "مشروب غازي"),
        e("🧋", "شاي بوبا", "bubble tea", EmojiCategory.FOOD),
        e("🧃", "علبة عصير", "beverage box", EmojiCategory.FOOD),
        e("🧉", "متة", "mate", EmojiCategory.FOOD),
        e("🧊", "مكعب ثلج", "ice", EmojiCategory.FOOD, "ثلج"),
        e("🥢", "عيدان أكل", "chopsticks", EmojiCategory.FOOD),
        e("🍽️", "صحن وشوكة", "plate cutlery", EmojiCategory.FOOD),
        e("🍴", "شوكة وسكين", "fork and knife", EmojiCategory.FOOD),
        e("🥄", "ملعقة", "spoon", EmojiCategory.FOOD, "معلقة"),
        e("🔪", "سكين", "knife", EmojiCategory.FOOD),
        e("🫙", "مرطبان", "jar", EmojiCategory.FOOD),
        e("🏺", "جرة", "amphora", EmojiCategory.FOOD),

        // ==================== رياضة وألعاب (SPORTS) ====================
        e("⚽", "كرة قدم", "soccer", EmojiCategory.SPORTS, "كرة", "كورة"),
        e("🏀", "كرة سلة", "basketball", EmojiCategory.SPORTS),
        e("🏈", "كرة أمريكية", "football", EmojiCategory.SPORTS),
        e("⚾", "بيسبول", "baseball", EmojiCategory.SPORTS),
        e("🥎", "سوفتبول", "softball", EmojiCategory.SPORTS),
        e("🎾", "تنس", "tennis", EmojiCategory.SPORTS),
        e("🏐", "كرة طائرة", "volleyball", EmojiCategory.SPORTS),
        e("🏉", "رغبي", "rugby", EmojiCategory.SPORTS),
        e("🥏", "قرص طائر", "flying disc", EmojiCategory.SPORTS),
        e("🎱", "بلياردو", "8ball", EmojiCategory.SPORTS),
        e("🪀", "يويو", "yo-yo", EmojiCategory.SPORTS),
        e("🏓", "تنس طاولة", "ping pong", EmojiCategory.SPORTS, "بينغ بونغ"),
        e("🏸", "ريشة طائرة", "badminton", EmojiCategory.SPORTS),
        e("🏒", "هوكي جليد", "ice hockey", EmojiCategory.SPORTS),
        e("🏑", "هوكي عشب", "field hockey", EmojiCategory.SPORTS),
        e("🥍", "لاكروس", "lacrosse", EmojiCategory.SPORTS),
        e("🏏", "كريكت", "cricket game", EmojiCategory.SPORTS),
        e("🪃", "بوميرانغ", "boomerang", EmojiCategory.SPORTS),
        e("🥅", "مرمى", "goal net", EmojiCategory.SPORTS, "هدف"),
        e("⛳", "علم غولف", "golf", EmojiCategory.SPORTS),
        e("🪁", "طائرة ورقية", "kite", EmojiCategory.SPORTS),
        e("🏹", "قوس وسهم", "bow and arrow", EmojiCategory.SPORTS, "رماية"),
        e("🎣", "صنارة صيد", "fishing pole", EmojiCategory.SPORTS, "صيد سمك"),
        e("🤿", "قناع غوص", "diving mask", EmojiCategory.SPORTS, "غوص"),
        e("🥊", "قفاز ملاكمة", "boxing glove", EmojiCategory.SPORTS, "ملاكمة"),
        e("🥋", "بدلة كاراتيه", "martial arts uniform", EmojiCategory.SPORTS, "كاراتيه", "جودو"),
        e("🎽", "قميص جري", "running shirt", EmojiCategory.SPORTS),
        e("🛹", "لوح تزلج", "skateboard", EmojiCategory.SPORTS),
        e("🛼", "حذاء تزلج", "roller skate", EmojiCategory.SPORTS),
        e("🛷", "زلاجة", "sled", EmojiCategory.SPORTS),
        e("⛸️", "تزلج جليد", "ice skate", EmojiCategory.SPORTS),
        e("🥌", "حجر كيرلنغ", "curling stone", EmojiCategory.SPORTS),
        e("🎿", "تزلج", "ski", EmojiCategory.SPORTS),
        e("🪂", "مظلة هبوط", "parachute", EmojiCategory.SPORTS, "باراشوت"),
        e("🏆", "كأس", "trophy", EmojiCategory.SPORTS, "بطولة", "فوز"),
        e("🥇", "ميدالية ذهبية", "first place", EmojiCategory.SPORTS, "ذهب", "أول"),
        e("🥈", "ميدالية فضية", "second place", EmojiCategory.SPORTS, "فضة"),
        e("🥉", "ميدالية برونزية", "third place", EmojiCategory.SPORTS, "برونز"),
        e("🏅", "ميدالية", "medal", EmojiCategory.SPORTS),
        e("🎖️", "وسام", "military medal", EmojiCategory.SPORTS),
        e("🎗️", "شريط تذكاري", "reminder ribbon", EmojiCategory.SPORTS),
        e("🎟️", "تذاكر", "admission tickets", EmojiCategory.SPORTS),
        e("🎫", "تذكرة", "ticket", EmojiCategory.SPORTS),
        e("🎪", "سيرك", "circus tent", EmojiCategory.SPORTS),
        e("🤹", "خفة يد", "juggler", EmojiCategory.SPORTS),
        e("🎭", "مسرح", "performing arts", EmojiCategory.SPORTS, "تمثيل", "أقنعة"),
        e("🩰", "باليه", "ballet shoes", EmojiCategory.SPORTS),
        e("🎨", "لوحة ألوان", "art", EmojiCategory.SPORTS, "رسم"),
        e("🎬", "سينما", "clapper", EmojiCategory.SPORTS, "فيلم", "تصوير"),
        e("🎤", "ميكروفون", "microphone", EmojiCategory.SPORTS, "غناء", "مايك"),
        e("🎧", "سماعات", "headphones", EmojiCategory.SPORTS, "موسيقى"),
        e("🎼", "نوتة موسيقية", "musical score", EmojiCategory.SPORTS),
        e("🎹", "بيانو", "musical keyboard", EmojiCategory.SPORTS, "أورغ"),
        e("🥁", "طبل", "drum", EmojiCategory.SPORTS, "طبلة"),
        e("🪘", "طبل طويل", "long drum", EmojiCategory.SPORTS),
        e("🎷", "ساكسفون", "saxophone", EmojiCategory.SPORTS),
        e("🎺", "بوق", "trumpet", EmojiCategory.SPORTS),
        e("🪗", "أكورديون", "accordion", EmojiCategory.SPORTS),
        e("🎸", "غيتار", "guitar", EmojiCategory.SPORTS, "جيتار"),
        e("🪕", "بانجو", "banjo", EmojiCategory.SPORTS, "عود"),
        e("🎻", "كمان", "violin", EmojiCategory.SPORTS),
        e("🪈", "ناي", "flute", EmojiCategory.SPORTS, "مزمار"),
        e("🪇", "ماراكاس", "maracas", EmojiCategory.SPORTS),
        e("🎲", "نرد", "game die", EmojiCategory.SPORTS, "زهر"),
        e("♟️", "شطرنج", "chess pawn", EmojiCategory.SPORTS),
        e("🎯", "هدف", "dart", EmojiCategory.SPORTS, "سهم", "إصابة"),
        e("🎳", "بولينج", "bowling", EmojiCategory.SPORTS),
        e("🎮", "ألعاب فيديو", "video game", EmojiCategory.SPORTS, "بلايستيشن", "جيم"),
        e("🕹️", "عصا تحكم", "joystick", EmojiCategory.SPORTS),
        e("🎰", "آلة حظ", "slot machine", EmojiCategory.SPORTS),
        e("🧩", "أحجية", "jigsaw", EmojiCategory.SPORTS, "بازل"),

        // ==================== سفر وأماكن ومركبات (TRAVEL) ====================
        e("🚗", "سيارة", "car", EmojiCategory.TRAVEL, "عربية"),
        e("🚕", "تاكسي", "taxi", EmojiCategory.TRAVEL, "أجرة"),
        e("🚙", "دفع رباعي", "suv", EmojiCategory.TRAVEL, "جيب"),
        e("🚌", "حافلة", "bus", EmojiCategory.TRAVEL, "أتوبيس", "باص"),
        e("🚎", "ترولي باص", "trolleybus", EmojiCategory.TRAVEL),
        e("🏎️", "سيارة سباق", "racing car", EmojiCategory.TRAVEL, "فورمولا"),
        e("🚓", "سيارة شرطة", "police car", EmojiCategory.TRAVEL, "دورية"),
        e("🚑", "إسعاف", "ambulance", EmojiCategory.TRAVEL, "سيارة إسعاف"),
        e("🚒", "إطفاء", "fire engine", EmojiCategory.TRAVEL, "مطافئ"),
        e("🚐", "ميكروباص", "minibus", EmojiCategory.TRAVEL, "فان"),
        e("🛻", "بيك أب", "pickup truck", EmojiCategory.TRAVEL),
        e("🚚", "شاحنة", "truck", EmojiCategory.TRAVEL, "نقل"),
        e("🚛", "شاحنة كبيرة", "articulated lorry", EmojiCategory.TRAVEL),
        e("🚜", "جرار", "tractor", EmojiCategory.TRAVEL),
        e("🏍️", "دراجة نارية", "motorcycle", EmojiCategory.TRAVEL, "موتوسيكل"),
        e("🛵", "سكوتر", "motor scooter", EmojiCategory.TRAVEL),
        e("🚲", "دراجة", "bike", EmojiCategory.TRAVEL, "عجلة", "بسكليت"),
        e("🛴", "سكوتر قدم", "kick scooter", EmojiCategory.TRAVEL),
        e("🚨", "سارينة", "rotating light", EmojiCategory.TRAVEL, "إنذار", "شرطة"),
        e("🚔", "شرطة قادمة", "oncoming police car", EmojiCategory.TRAVEL),
        e("🚍", "باص قادم", "oncoming bus", EmojiCategory.TRAVEL),
        e("🚘", "سيارة قادمة", "oncoming automobile", EmojiCategory.TRAVEL),
        e("🚖", "تاكسي قادم", "oncoming taxi", EmojiCategory.TRAVEL),
        e("🚡", "تلفريك", "aerial tramway", EmojiCategory.TRAVEL),
        e("🚠", "عربة جبلية", "mountain cableway", EmojiCategory.TRAVEL),
        e("🚟", "قطار معلق", "suspension railway", EmojiCategory.TRAVEL),
        e("🚃", "عربة قطار", "railway car", EmojiCategory.TRAVEL),
        e("🚋", "ترام", "tram", EmojiCategory.TRAVEL),
        e("🚞", "قطار جبلي", "mountain railway", EmojiCategory.TRAVEL),
        e("🚝", "مونوريل", "monorail", EmojiCategory.TRAVEL),
        e("🚄", "قطار سريع", "bullet train", EmojiCategory.TRAVEL),
        e("🚅", "قطار حديث", "bullet train 2", EmojiCategory.TRAVEL),
        e("🚈", "مترو خفيف", "light rail", EmojiCategory.TRAVEL),
        e("🚂", "قطار بخاري", "steam locomotive", EmojiCategory.TRAVEL, "قطار"),
        e("🚆", "قطار", "train", EmojiCategory.TRAVEL),
        e("🚇", "مترو", "metro", EmojiCategory.TRAVEL, "نفق"),
        e("🚊", "ترامواي", "tram2", EmojiCategory.TRAVEL),
        e("🚉", "محطة قطار", "station", EmojiCategory.TRAVEL),
        e("✈️", "طائرة", "airplane", EmojiCategory.TRAVEL, "طيارة", "سفر"),
        e("🛫", "إقلاع", "airplane departure", EmojiCategory.TRAVEL),
        e("🛬", "هبوط", "airplane arrival", EmojiCategory.TRAVEL),
        e("🛩️", "طائرة صغيرة", "small airplane", EmojiCategory.TRAVEL),
        e("💺", "مقعد", "seat", EmojiCategory.TRAVEL, "كرسي"),
        e("🛰️", "قمر صناعي", "satellite", EmojiCategory.TRAVEL),
        e("🚀", "صاروخ", "rocket", EmojiCategory.TRAVEL, "فضاء"),
        e("🛸", "طبق طائر", "flying saucer", EmojiCategory.TRAVEL, "صحن فضائي"),
        e("🚁", "هليكوبتر", "helicopter", EmojiCategory.TRAVEL, "مروحية"),
        e("🛶", "قارب تجديف", "canoe", EmojiCategory.TRAVEL, "زورق"),
        e("⛵", "قارب شراعي", "sailboat", EmojiCategory.TRAVEL, "مركب"),
        e("🚤", "زورق سريع", "speedboat", EmojiCategory.TRAVEL),
        e("🛥️", "يخت", "motor boat", EmojiCategory.TRAVEL),
        e("🛳️", "باخرة", "passenger ship", EmojiCategory.TRAVEL),
        e("⛴️", "عبارة", "ferry", EmojiCategory.TRAVEL),
        e("🚢", "سفينة", "ship", EmojiCategory.TRAVEL),
        e("⚓", "مرساة", "anchor", EmojiCategory.TRAVEL, "بحر"),
        e("⛽", "وقود", "fuelpump", EmojiCategory.TRAVEL, "بنزين"),
        e("🚧", "أعمال طرق", "construction", EmojiCategory.TRAVEL, "حاجز"),
        e("🚦", "إشارة مرور", "vertical traffic light", EmojiCategory.TRAVEL),
        e("🚥", "إشارة ضوئية", "traffic light", EmojiCategory.TRAVEL),
        e("🚏", "موقف باص", "busstop", EmojiCategory.TRAVEL),
        e("🗺️", "خريطة", "world map", EmojiCategory.TRAVEL),
        e("🗿", "تمثال مواي", "moyai", EmojiCategory.TRAVEL, "صخرة"),
        e("🗽", "تمثال الحرية", "statue of liberty", EmojiCategory.TRAVEL, "نيويورك"),
        e("🗼", "برج طوكيو", "tokyo tower", EmojiCategory.TRAVEL, "برج"),
        e("🏰", "قلعة", "european castle", EmojiCategory.TRAVEL, "قصر"),
        e("🏯", "قلعة يابانية", "japanese castle", EmojiCategory.TRAVEL),
        e("🏟️", "ملعب", "stadium", EmojiCategory.TRAVEL, "استاد"),
        e("🎡", "عجلة ملاهي", "ferris wheel", EmojiCategory.TRAVEL, "ملاهي"),
        e("🎢", "قطار ملاهي", "roller coaster", EmojiCategory.TRAVEL),
        e("🎠", "دوامة خيل", "carousel horse", EmojiCategory.TRAVEL),
        e("⛲", "نافورة", "fountain", EmojiCategory.TRAVEL),
        e("⛱️", "شمسية شاطئ", "beach umbrella", EmojiCategory.TRAVEL),
        e("🏖️", "شاطئ", "beach", EmojiCategory.TRAVEL, "بحر"),
        e("🏝️", "جزيرة", "desert island", EmojiCategory.TRAVEL),
        e("🏜️", "صحراء", "desert", EmojiCategory.TRAVEL),
        e("🌋", "بركان", "volcano", EmojiCategory.TRAVEL),
        e("⛰️", "جبل", "mountain", EmojiCategory.TRAVEL),
        e("🏔️", "جبل ثلجي", "snow mountain", EmojiCategory.TRAVEL),
        e("🗻", "جبل فوجي", "mount fuji", EmojiCategory.TRAVEL),
        e("🏕️", "تخييم", "camping", EmojiCategory.TRAVEL, "مخيم"),
        e("⛺", "خيمة", "tent", EmojiCategory.TRAVEL),
        e("🏠", "منزل", "house", EmojiCategory.TRAVEL, "بيت"),
        e("🏡", "بيت بحديقة", "house with garden", EmojiCategory.TRAVEL),
        e("🏘️", "منازل", "houses", EmojiCategory.TRAVEL),
        e("🏚️", "بيت مهجور", "derelict house", EmojiCategory.TRAVEL),
        e("🏗️", "بناء", "building construction", EmojiCategory.TRAVEL),
        e("🏭", "مصنع", "factory", EmojiCategory.TRAVEL),
        e("🏢", "مبنى", "office", EmojiCategory.TRAVEL, "برج", "شركة"),
        e("🏬", "متجر كبير", "department store", EmojiCategory.TRAVEL, "مول"),
        e("🏣", "بريد ياباني", "post office jp", EmojiCategory.TRAVEL),
        e("🏤", "مكتب بريد", "post office", EmojiCategory.TRAVEL),
        e("🏥", "مستشفى", "hospital", EmojiCategory.TRAVEL),
        e("🏦", "بنك", "bank", EmojiCategory.TRAVEL, "مصرف"),
        e("🏨", "فندق", "hotel", EmojiCategory.TRAVEL),
        e("🏪", "بقالة", "convenience store", EmojiCategory.TRAVEL, "سوبرماركت"),
        e("🏫", "مدرسة", "school", EmojiCategory.TRAVEL),
        e("🏩", "فندق قلب", "love hotel", EmojiCategory.TRAVEL),
        e("💒", "زفاف", "wedding", EmojiCategory.TRAVEL),
        e("🏛️", "مبنى أثري", "classical building", EmojiCategory.TRAVEL, "متحف", "محكمة"),
        e("⛪", "كنيسة", "church", EmojiCategory.TRAVEL),
        e("🕌", "مسجد", "mosque", EmojiCategory.TRAVEL, "جامع"),
        e("🕍", "كنيس", "synagogue", EmojiCategory.TRAVEL),
        e("🛕", "معبد", "hindu temple", EmojiCategory.TRAVEL),
        e("🕋", "الكعبة", "kaaba", EmojiCategory.TRAVEL, "مكة"),
        e("⛩️", "بوابة توري", "shinto shrine", EmojiCategory.TRAVEL),
        e("🛤️", "سكة حديد", "railway track", EmojiCategory.TRAVEL),
        e("🛣️", "طريق سريع", "motorway", EmojiCategory.TRAVEL, "شارع"),
        e("🗾", "خريطة اليابان", "japan", EmojiCategory.TRAVEL),
        e("🎑", "احتفال قمر", "rice scene", EmojiCategory.TRAVEL),
        e("🏞️", "منتزه", "national park", EmojiCategory.TRAVEL, "طبيعة"),
        e("🌅", "شروق", "sunrise", EmojiCategory.TRAVEL),
        e("🌄", "شروق جبل", "sunrise mountains", EmojiCategory.TRAVEL),
        e("🌠", "شهاب", "shooting star", EmojiCategory.TRAVEL, "نجم ساقط"),
        e("🎇", "شرارة", "sparkler", EmojiCategory.TRAVEL),
        e("🎆", "ألعاب نارية", "fireworks", EmojiCategory.TRAVEL),
        e("🌇", "غروب", "sunset", EmojiCategory.TRAVEL),
        e("🌆", "مساء مدينة", "city sunset", EmojiCategory.TRAVEL),
        e("🏙️", "مدينة", "cityscape", EmojiCategory.TRAVEL),
        e("🌃", "ليلة مدينة", "night with stars", EmojiCategory.TRAVEL, "ليل"),
        e("🌌", "مجرة", "milky way", EmojiCategory.TRAVEL, "فضاء"),
        e("🌉", "جسر ليلي", "bridge at night", EmojiCategory.TRAVEL, "جسر"),
        e("🌁", "ضباب جسر", "foggy", EmojiCategory.TRAVEL),
        e("🧭", "بوصلة", "compass", EmojiCategory.TRAVEL, "اتجاهات"),
        e("🛞", "إطار", "wheel", EmojiCategory.TRAVEL, "عجلة", "كفر"),
        e("🛟", "طوق نجاة", "ring buoy", EmojiCategory.TRAVEL),

        // ==================== أشياء وأدوات (OBJECTS) ====================
        e("⌚", "ساعة يد", "watch", EmojiCategory.OBJECTS, "ساعة"),
        e("📱", "هاتف", "iphone", EmojiCategory.OBJECTS, "جوال", "موبايل"),
        e("📲", "اتصال وارد", "calling", EmojiCategory.OBJECTS),
        e("💻", "لابتوب", "laptop", EmojiCategory.OBJECTS, "حاسوب", "كمبيوتر"),
        e("⌨️", "لوحة مفاتيح", "keyboard", EmojiCategory.OBJECTS, "كيبورد"),
        e("🖥️", "كمبيوتر", "desktop computer", EmojiCategory.OBJECTS, "شاشة"),
        e("🖨️", "طابعة", "printer", EmojiCategory.OBJECTS),
        e("🖱️", "فأرة", "computer mouse", EmojiCategory.OBJECTS, "ماوس"),
        e("🖲️", "كرة تتبع", "trackball", EmojiCategory.OBJECTS),
        e("💾", "قرص مرن", "floppy disk", EmojiCategory.OBJECTS, "حفظ"),
        e("💿", "قرص مدمج", "cd", EmojiCategory.OBJECTS, "سي دي"),
        e("📀", "دي في دي", "dvd", EmojiCategory.OBJECTS),
        e("📷", "كاميرا", "camera", EmojiCategory.OBJECTS, "تصوير"),
        e("📸", "كاميرا بفلاش", "camera flash", EmojiCategory.OBJECTS),
        e("📹", "كاميرا فيديو", "video camera", EmojiCategory.OBJECTS),
        e("🎥", "كاميرا سينما", "movie camera", EmojiCategory.OBJECTS),
        e("📽️", "بروجكتر", "film projector", EmojiCategory.OBJECTS),
        e("🎞️", "شريط فيلم", "film frames", EmojiCategory.OBJECTS),
        e("📞", "سماعة هاتف", "telephone receiver", EmojiCategory.OBJECTS),
        e("☎️", "تلفون", "telephone", EmojiCategory.OBJECTS, "هاتف أرضي"),
        e("📟", "بيجر", "pager", EmojiCategory.OBJECTS),
        e("📠", "فاكس", "fax", EmojiCategory.OBJECTS),
        e("📺", "تلفاز", "tv", EmojiCategory.OBJECTS, "تلفزيون"),
        e("📻", "راديو", "radio", EmojiCategory.OBJECTS, "مذياع"),
        e("🎙️", "مايك استوديو", "studio microphone", EmojiCategory.OBJECTS),
        e("🎚️", "منظم صوت", "level slider", EmojiCategory.OBJECTS),
        e("🎛️", "أزرار تحكم", "control knobs", EmojiCategory.OBJECTS),
        e("⏱️", "ساعة توقيت", "stopwatch", EmojiCategory.OBJECTS),
        e("⏲️", "مؤقت", "timer", EmojiCategory.OBJECTS),
        e("⏰", "منبه", "alarm clock", EmojiCategory.OBJECTS, "ساعة"),
        e("🕰️", "ساعة قديمة", "mantelpiece clock", EmojiCategory.OBJECTS),
        e("⌛", "ساعة رملية", "hourglass", EmojiCategory.OBJECTS, "وقت"),
        e("⏳", "ساعة رملية جارية", "hourglass flowing", EmojiCategory.OBJECTS),
        e("📡", "طبق فضائي", "satellite antenna", EmojiCategory.OBJECTS, "دش", "إشارة"),
        e("🔋", "بطارية", "battery", EmojiCategory.OBJECTS, "شحن"),
        e("🪫", "بطارية منخفضة", "low battery", EmojiCategory.OBJECTS),
        e("🔌", "قابس كهرباء", "electric plug", EmojiCategory.OBJECTS, "فيشة"),
        e("💡", "مصباح", "bulb", EmojiCategory.OBJECTS, "لمبة", "فكرة"),
        e("🔦", "كشاف", "flashlight", EmojiCategory.OBJECTS, "مصباح يدوي"),
        e("🕯️", "شمعة", "candle", EmojiCategory.OBJECTS),
        e("🧯", "طفاية حريق", "fire extinguisher", EmojiCategory.OBJECTS),
        e("🛢️", "برميل نفط", "oil drum", EmojiCategory.OBJECTS, "بترول"),
        e("💸", "أموال تطير", "money with wings", EmojiCategory.OBJECTS),
        e("💵", "دولار", "dollar", EmojiCategory.OBJECTS, "فلوس", "نقود"),
        e("💴", "ين", "yen", EmojiCategory.OBJECTS),
        e("💶", "يورو", "euro", EmojiCategory.OBJECTS),
        e("💷", "جنيه", "pound", EmojiCategory.OBJECTS),
        e("🪙", "عملة معدنية", "coin", EmojiCategory.OBJECTS, "قرش"),
        e("💰", "كيس مال", "moneybag", EmojiCategory.OBJECTS, "ثروة", "مال"),
        e("💳", "بطاقة ائتمان", "credit card", EmojiCategory.OBJECTS, "فيزا"),
        e("💎", "ألماس", "gem", EmojiCategory.OBJECTS, "جوهرة", "ماس"),
        e("⚖️", "ميزان", "scales", EmojiCategory.OBJECTS, "عدل", "قانون"),
        e("🪜", "سلم", "ladder", EmojiCategory.OBJECTS),
        e("🧰", "صندوق عدة", "toolbox", EmojiCategory.OBJECTS),
        e("🪛", "مفك", "screwdriver", EmojiCategory.OBJECTS),
        e("🔧", "مفتاح ربط", "wrench", EmojiCategory.OBJECTS, "صيانة"),
        e("🔨", "مطرقة", "hammer", EmojiCategory.OBJECTS, "شاكوش"),
        e("⚒️", "مطرقة ومعول", "hammer and pick", EmojiCategory.OBJECTS),
        e("🛠️", "أدوات صيانة", "hammer and wrench", EmojiCategory.OBJECTS, "إعدادات"),
        e("⛏️", "معول", "pick", EmojiCategory.OBJECTS, "فأس"),
        e("🪚", "منشار", "carpentry saw", EmojiCategory.OBJECTS),
        e("🔩", "برغي", "nut and bolt", EmojiCategory.OBJECTS, "مسمار"),
        e("⚙️", "ترس", "gear", EmojiCategory.OBJECTS, "إعدادات"),
        e("🪤", "مصيدة", "mouse trap", EmojiCategory.OBJECTS),
        e("🧱", "طوب", "brick", EmojiCategory.OBJECTS, "جدار"),
        e("⛓️", "سلسلة", "chains", EmojiCategory.OBJECTS),
        e("🧲", "مغناطيس", "magnet", EmojiCategory.OBJECTS),
        e("🔫", "مسدس مائي", "gun", EmojiCategory.OBJECTS, "سلاح"),
        e("💣", "قنبلة", "bomb", EmojiCategory.OBJECTS),
        e("🧨", "ديناميت", "firecracker", EmojiCategory.OBJECTS, "مفرقعات"),
        e("🪓", "فأس", "axe", EmojiCategory.OBJECTS, "بلطة"),
        e("🗡️", "خنجر", "dagger", EmojiCategory.OBJECTS, "سيف"),
        e("⚔️", "سيفان", "crossed swords", EmojiCategory.OBJECTS, "قتال", "حرب"),
        e("🛡️", "درع", "shield", EmojiCategory.OBJECTS, "حماية"),
        e("🚬", "سيجارة", "smoking", EmojiCategory.OBJECTS, "تدخين"),
        e("⚰️", "تابوت", "coffin", EmojiCategory.OBJECTS),
        e("🪦", "قبر", "headstone", EmojiCategory.OBJECTS, "شاهد قبر"),
        e("⚱️", "جرة رماد", "funeral urn", EmojiCategory.OBJECTS),
        e("🔮", "كرة بلورية", "crystal ball", EmojiCategory.OBJECTS, "سحر"),
        e("📿", "مسبحة", "prayer beads", EmojiCategory.OBJECTS, "سبحة"),
        e("🧿", "خرزة زرقاء", "nazar amulet", EmojiCategory.OBJECTS),
        e("💈", "صالون حلاقة", "barber", EmojiCategory.OBJECTS),
        e("⚗️", "قارورة كيمياء", "alembic", EmojiCategory.OBJECTS),
        e("🔭", "تلسكوب", "telescope", EmojiCategory.OBJECTS, "منظار فلكي"),
        e("🔬", "مجهر", "microscope", EmojiCategory.OBJECTS, "ميكروسكوب"),
        e("🩹", "لاصق جروح", "adhesive bandage", EmojiCategory.OBJECTS),
        e("🩺", "سماعة طبيب", "stethoscope", EmojiCategory.OBJECTS, "طب"),
        e("🩻", "أشعة سينية", "x-ray", EmojiCategory.OBJECTS),
        e("💊", "دواء", "pill", EmojiCategory.OBJECTS, "حبة دواء", "علاج"),
        e("💉", "إبرة", "syringe", EmojiCategory.OBJECTS, "حقنة", "لقاح"),
        e("🩸", "قطرة دم", "drop of blood", EmojiCategory.OBJECTS, "دم"),
        e("🧬", "حمض نووي", "dna", EmojiCategory.OBJECTS, "جينات"),
        e("🦠", "فيروس", "microbe", EmojiCategory.OBJECTS, "ميكروب", "بكتيريا"),
        e("🧫", "طبق مختبر", "petri dish", EmojiCategory.OBJECTS),
        e("🧪", "أنبوب اختبار", "test tube", EmojiCategory.OBJECTS, "تجربة"),
        e("🌡️", "ميزان حرارة", "thermometer", EmojiCategory.OBJECTS),
        e("🧹", "مكنسة", "broom", EmojiCategory.OBJECTS),
        e("🪠", "مكبس", "plunger", EmojiCategory.OBJECTS),
        e("🧺", "سلة", "basket", EmojiCategory.OBJECTS),
        e("🧻", "مناديل", "roll of paper", EmojiCategory.OBJECTS),
        e("🪣", "دلو", "bucket", EmojiCategory.OBJECTS, "جردل"),
        e("🧼", "صابون", "soap", EmojiCategory.OBJECTS),
        e("🪥", "فرشاة أسنان", "toothbrush", EmojiCategory.OBJECTS),
        e("🧽", "إسفنجة", "sponge", EmojiCategory.OBJECTS),
        e("🪒", "شفرة حلاقة", "razor", EmojiCategory.OBJECTS),
        e("🧴", "زجاجة لوشن", "lotion bottle", EmojiCategory.OBJECTS, "كريم"),
        e("🛎️", "جرس استقبال", "bellhop bell", EmojiCategory.OBJECTS),
        e("🔑", "مفتاح", "key", EmojiCategory.OBJECTS),
        e("🗝️", "مفتاح قديم", "old key", EmojiCategory.OBJECTS),
        e("🚪", "باب", "door", EmojiCategory.OBJECTS),
        e("🪑", "كرسي", "chair", EmojiCategory.OBJECTS),
        e("🛋️", "أريكة", "couch and lamp", EmojiCategory.OBJECTS, "كنبة"),
        e("🛏️", "سرير", "bed", EmojiCategory.OBJECTS),
        e("🧸", "دبدوب", "teddy bear", EmojiCategory.OBJECTS, "دمية"),
        e("🪆", "دمية روسية", "nesting dolls", EmojiCategory.OBJECTS),
        e("🖼️", "لوحة فنية", "framed picture", EmojiCategory.OBJECTS, "صورة"),
        e("🪞", "مرآة", "mirror", EmojiCategory.OBJECTS, "مراية"),
        e("🪟", "نافذة", "window", EmojiCategory.OBJECTS, "شباك"),
        e("🛍️", "أكياس تسوق", "shopping bags", EmojiCategory.OBJECTS, "تسوق"),
        e("🛒", "عربة تسوق", "shopping cart", EmojiCategory.OBJECTS),
        e("🎁", "هدية", "gift", EmojiCategory.OBJECTS, "صندوق هدايا"),
        e("🎈", "بالون", "balloon", EmojiCategory.OBJECTS, "بالونة"),
        e("🎏", "علم سمكة", "flags", EmojiCategory.OBJECTS),
        e("🎀", "فيونكة", "ribbon", EmojiCategory.OBJECTS, "شريطة"),
        e("🪄", "عصا سحرية", "magic wand", EmojiCategory.OBJECTS),
        e("🪅", "بينياتا", "pinata", EmojiCategory.OBJECTS),
        e("🎊", "قصاصات احتفال", "confetti ball", EmojiCategory.OBJECTS),
        e("🎉", "احتفال", "tada", EmojiCategory.OBJECTS, "تهنئة"),
        e("🪩", "كرة ديسكو", "mirror ball", EmojiCategory.OBJECTS),
        e("🎎", "دمى يابانية", "dolls", EmojiCategory.OBJECTS),
        e("🏮", "فانوس", "lantern", EmojiCategory.OBJECTS, "مصباح"),
        e("🎐", "جرس رياح", "wind chime", EmojiCategory.OBJECTS),
        e("🧧", "ظرف أحمر", "red envelope", EmojiCategory.OBJECTS),
        e("✉️", "رسالة", "envelope", EmojiCategory.OBJECTS, "بريد", "ظرف"),
        e("📩", "رسالة واردة", "envelope arrow", EmojiCategory.OBJECTS),
        e("📨", "بريد سريع", "incoming envelope", EmojiCategory.OBJECTS),
        e("📧", "بريد إلكتروني", "e-mail", EmojiCategory.OBJECTS, "إيميل"),
        e("💌", "رسالة حب", "love letter", EmojiCategory.OBJECTS),
        e("📥", "صندوق وارد", "inbox tray", EmojiCategory.OBJECTS),
        e("📤", "صندوق صادر", "outbox tray", EmojiCategory.OBJECTS),
        e("📦", "طرد", "package", EmojiCategory.OBJECTS, "صندوق", "كرتونة"),
        e("🏷️", "بطاقة سعر", "label", EmojiCategory.OBJECTS),
        e("🪧", "لافتة", "placard", EmojiCategory.OBJECTS),
        e("📫", "صندوق بريد", "mailbox", EmojiCategory.OBJECTS),
        e("📯", "بوق بريد", "postal horn", EmojiCategory.OBJECTS),
        e("📜", "مخطوطة", "scroll", EmojiCategory.OBJECTS, "وثيقة"),
        e("📃", "ورقة", "page with curl", EmojiCategory.OBJECTS),
        e("📄", "مستند", "page facing up", EmojiCategory.OBJECTS, "ملف"),
        e("📑", "علامات صفحات", "bookmark tabs", EmojiCategory.OBJECTS),
        e("🧾", "فاتورة", "receipt", EmojiCategory.OBJECTS, "إيصال"),
        e("📊", "رسم بياني", "bar chart", EmojiCategory.OBJECTS, "إحصائيات"),
        e("📈", "نمو", "chart increasing", EmojiCategory.OBJECTS, "صعود"),
        e("📉", "انخفاض", "chart decreasing", EmojiCategory.OBJECTS, "هبوط"),
        e("🗒️", "مفكرة", "spiral notepad", EmojiCategory.OBJECTS),
        e("🗓️", "تقويم حلزوني", "spiral calendar", EmojiCategory.OBJECTS),
        e("📅", "تقويم", "calendar", EmojiCategory.OBJECTS, "تاريخ"),
        e("🗑️", "سلة مهملات", "wastebasket", EmojiCategory.OBJECTS, "زبالة", "حذف"),
        e("📇", "بطاقات", "card index", EmojiCategory.OBJECTS),
        e("🗃️", "صندوق ملفات", "card file box", EmojiCategory.OBJECTS),
        e("🗳️", "صندوق اقتراع", "ballot box", EmojiCategory.OBJECTS, "تصويت"),
        e("🗄️", "خزانة ملفات", "file cabinet", EmojiCategory.OBJECTS),
        e("📋", "حافظة", "clipboard", EmojiCategory.OBJECTS),
        e("📁", "مجلد", "file folder", EmojiCategory.OBJECTS),
        e("📂", "مجلد مفتوح", "open file folder", EmojiCategory.OBJECTS),
        e("🗞️", "صحيفة ملفوفة", "rolled newspaper", EmojiCategory.OBJECTS),
        e("📰", "جريدة", "newspaper", EmojiCategory.OBJECTS, "أخبار"),
        e("📓", "دفتر", "notebook", EmojiCategory.OBJECTS, "كراسة"),
        e("📔", "دفتر مزخرف", "notebook cover", EmojiCategory.OBJECTS),
        e("📒", "دفتر حسابات", "ledger", EmojiCategory.OBJECTS),
        e("📕", "كتاب أحمر", "closed book", EmojiCategory.OBJECTS, "كتاب"),
        e("📗", "كتاب أخضر", "green book", EmojiCategory.OBJECTS),
        e("📘", "كتاب أزرق", "blue book", EmojiCategory.OBJECTS),
        e("📙", "كتاب برتقالي", "orange book", EmojiCategory.OBJECTS),
        e("📚", "كتب", "books", EmojiCategory.OBJECTS, "مكتبة"),
        e("📖", "كتاب مفتوح", "open book", EmojiCategory.OBJECTS, "قراءة"),
        e("🔖", "علامة كتاب", "bookmark", EmojiCategory.OBJECTS),
        e("🧷", "دبوس", "safety pin", EmojiCategory.OBJECTS),
        e("🔗", "رابط", "link", EmojiCategory.OBJECTS, "سلسلة"),
        e("📎", "مشبك ورق", "paperclip", EmojiCategory.OBJECTS, "دبوس"),
        e("🖇️", "مشبكان", "linked paperclips", EmojiCategory.OBJECTS),
        e("📐", "مثلث هندسي", "triangular ruler", EmojiCategory.OBJECTS, "هندسة"),
        e("📏", "مسطرة", "straight ruler", EmojiCategory.OBJECTS, "قياس"),
        e("🧮", "معداد", "abacus", EmojiCategory.OBJECTS, "حساب"),
        e("📌", "دبوس تثبيت", "pushpin", EmojiCategory.OBJECTS),
        e("📍", "موقع", "round pushpin", EmojiCategory.OBJECTS, "خريطة"),
        e("✂️", "مقص", "scissors", EmojiCategory.OBJECTS, "قص"),
        e("🖊️", "قلم جاف", "pen", EmojiCategory.OBJECTS, "قلم"),
        e("🖋️", "قلم حبر", "fountain pen", EmojiCategory.OBJECTS),
        e("✒️", "ريشة قلم", "black nib", EmojiCategory.OBJECTS),
        e("🖌️", "فرشاة رسم", "paintbrush", EmojiCategory.OBJECTS),
        e("🖍️", "قلم تلوين", "crayon", EmojiCategory.OBJECTS),
        e("📝", "ملاحظة", "memo", EmojiCategory.OBJECTS, "كتابة"),
        e("✏️", "قلم رصاص", "pencil2", EmojiCategory.OBJECTS),
        e("🔍", "عدسة مكبرة", "mag", EmojiCategory.OBJECTS, "بحث"),
        e("🔎", "مكبر", "mag right", EmojiCategory.OBJECTS),
        e("🔏", "قفل وقلم", "lock with ink pen", EmojiCategory.OBJECTS),
        e("🔐", "قفل ومفتاح", "closed lock with key", EmojiCategory.OBJECTS),
        e("🔒", "قفل مغلق", "lock", EmojiCategory.OBJECTS, "أمان"),
        e("🔓", "قفل مفتوح", "unlock", EmojiCategory.OBJECTS),
        e("👑", "تاج", "crown", EmojiCategory.OBJECTS, "ملك"),
        e("👒", "قبعة نسائية", "womans hat", EmojiCategory.OBJECTS),
        e("🎩", "قبعة سهرة", "tophat", EmojiCategory.OBJECTS, "قبعة"),
        e("🎓", "قبعة تخرج", "mortar board", EmojiCategory.OBJECTS, "تخرج"),
        e("🧢", "كاب", "billed cap", EmojiCategory.OBJECTS, "طاقية"),
        e("🪖", "خوذة", "military helmet", EmojiCategory.OBJECTS),
        e("⛑️", "خوذة إنقاذ", "rescue helmet", EmojiCategory.OBJECTS),
        e("👓", "نظارة", "eyeglasses", EmojiCategory.OBJECTS),
        e("🕶️", "نظارة شمس", "dark sunglasses", EmojiCategory.OBJECTS),
        e("🥽", "نظارة سباحة", "goggles", EmojiCategory.OBJECTS),
        e("🥼", "معطف مختبر", "lab coat", EmojiCategory.OBJECTS),
        e("🦺", "سترة نجاة", "safety vest", EmojiCategory.OBJECTS),
        e("👔", "ربطة عنق", "necktie", EmojiCategory.OBJECTS, "كرافتة"),
        e("👕", "تيشيرت", "shirt", EmojiCategory.OBJECTS, "قميص"),
        e("👖", "بنطلون", "jeans", EmojiCategory.OBJECTS, "جينز"),
        e("🧣", "وشاح", "scarf", EmojiCategory.OBJECTS, "كوفية"),
        e("🧤", "قفازات", "gloves", EmojiCategory.OBJECTS, "جوانتي"),
        e("🧥", "معطف", "coat", EmojiCategory.OBJECTS, "جاكيت"),
        e("🧦", "جوارب", "socks", EmojiCategory.OBJECTS, "شراب"),
        e("👗", "فستان", "dress", EmojiCategory.OBJECTS),
        e("👘", "كيمونو", "kimono", EmojiCategory.OBJECTS),
        e("🥻", "ساري", "sari", EmojiCategory.OBJECTS),
        e("🩱", "ملابس سباحة", "swimsuit", EmojiCategory.OBJECTS),
        e("🩳", "شورت", "shorts", EmojiCategory.OBJECTS),
        e("👙", "ملابس بحر", "bikini", EmojiCategory.OBJECTS),
        e("👚", "بلوزة", "womans clothes", EmojiCategory.OBJECTS),
        e("👛", "محفظة نقود", "purse", EmojiCategory.OBJECTS),
        e("👜", "حقيبة يد", "handbag", EmojiCategory.OBJECTS, "شنطة"),
        e("👝", "حقيبة صغيرة", "pouch", EmojiCategory.OBJECTS),
        e("🎒", "حقيبة ظهر", "backpack", EmojiCategory.OBJECTS, "شنطة مدرسة"),
        e("🩴", "شبشب", "thong sandal", EmojiCategory.OBJECTS),
        e("👞", "حذاء رجالي", "mans shoe", EmojiCategory.OBJECTS, "جزمة"),
        e("👟", "حذاء رياضي", "athletic shoe", EmojiCategory.OBJECTS, "كوتشي"),
        e("🥾", "حذاء جبل", "hiking boot", EmojiCategory.OBJECTS),
        e("🥿", "حذاء مسطح", "flat shoe", EmojiCategory.OBJECTS),
        e("👠", "كعب عالي", "high heel", EmojiCategory.OBJECTS),
        e("👡", "صندل", "sandal", EmojiCategory.OBJECTS),
        e("👢", "بوت", "boot", EmojiCategory.OBJECTS),
        e("💍", "خاتم", "ring", EmojiCategory.OBJECTS, "دبلة", "خطوبة"),
        e("💄", "أحمر شفاه", "lipstick", EmojiCategory.OBJECTS, "روج"),

        // ==================== رموز وقلوب (SYMBOLS) ====================
        e("❤️", "قلب أحمر", "red heart", EmojiCategory.SYMBOLS, "قلب", "حب"),
        e("🩷", "قلب وردي", "pink heart", EmojiCategory.SYMBOLS, "حب"),
        e("🧡", "قلب برتقالي", "orange heart", EmojiCategory.SYMBOLS),
        e("💛", "قلب أصفر", "yellow heart", EmojiCategory.SYMBOLS),
        e("💚", "قلب أخضر", "green heart", EmojiCategory.SYMBOLS),
        e("💙", "قلب أزرق", "blue heart", EmojiCategory.SYMBOLS),
        e("🩵", "قلب سماوي", "light blue heart", EmojiCategory.SYMBOLS),
        e("💜", "قلب بنفسجي", "purple heart", EmojiCategory.SYMBOLS),
        e("🤎", "قلب بني", "brown heart", EmojiCategory.SYMBOLS),
        e("🖤", "قلب أسود", "black heart", EmojiCategory.SYMBOLS),
        e("🩶", "قلب رمادي", "grey heart", EmojiCategory.SYMBOLS),
        e("🤍", "قلب أبيض", "white heart", EmojiCategory.SYMBOLS),
        e("💔", "قلب مكسور", "broken heart", EmojiCategory.SYMBOLS, "جرح", "فراق"),
        e("❤️‍🔥", "قلب مشتعل", "heart on fire", EmojiCategory.SYMBOLS, "شغف"),
        e("❤️‍🩹", "قلب يتعافى", "mending heart", EmojiCategory.SYMBOLS),
        e("❣️", "قلب تعجب", "heavy heart exclamation", EmojiCategory.SYMBOLS),
        e("💕", "قلبان", "two hearts", EmojiCategory.SYMBOLS),
        e("💞", "قلوب دوارة", "revolving hearts", EmojiCategory.SYMBOLS),
        e("💓", "قلب ينبض", "heartbeat", EmojiCategory.SYMBOLS, "نبض"),
        e("💗", "قلب نابض", "heartpulse", EmojiCategory.SYMBOLS),
        e("💖", "قلب لامع", "sparkling heart", EmojiCategory.SYMBOLS),
        e("💘", "قلب بسهم", "cupid", EmojiCategory.SYMBOLS, "سهم الحب"),
        e("💝", "قلب بهدية", "gift heart", EmojiCategory.SYMBOLS),
        e("💟", "زخرفة قلب", "heart decoration", EmojiCategory.SYMBOLS),
        e("☮️", "رمز السلام", "peace symbol", EmojiCategory.SYMBOLS, "سلام"),
        e("✝️", "صليب", "latin cross", EmojiCategory.SYMBOLS),
        e("☪️", "هلال ونجمة", "star and crescent", EmojiCategory.SYMBOLS, "إسلام"),
        e("🕉️", "أوم", "om", EmojiCategory.SYMBOLS),
        e("☸️", "عجلة دارما", "wheel of dharma", EmojiCategory.SYMBOLS),
        e("✡️", "نجمة داود", "star of david", EmojiCategory.SYMBOLS),
        e("🔯", "نجمة سداسية", "six pointed star", EmojiCategory.SYMBOLS),
        e("🕎", "شمعدان", "menorah", EmojiCategory.SYMBOLS),
        e("☯️", "ين ويانغ", "yin yang", EmojiCategory.SYMBOLS, "توازن"),
        e("☦️", "صليب شرقي", "orthodox cross", EmojiCategory.SYMBOLS),
        e("🛐", "مكان عبادة", "place of worship", EmojiCategory.SYMBOLS),
        e("⛎", "برج الحواء", "ophiuchus", EmojiCategory.SYMBOLS),
        e("♈", "برج الحمل", "aries", EmojiCategory.SYMBOLS),
        e("♉", "برج الثور", "taurus", EmojiCategory.SYMBOLS),
        e("♊", "برج الجوزاء", "gemini", EmojiCategory.SYMBOLS),
        e("♋", "برج السرطان", "cancer", EmojiCategory.SYMBOLS),
        e("♌", "برج الأسد", "leo", EmojiCategory.SYMBOLS),
        e("♍", "برج العذراء", "virgo", EmojiCategory.SYMBOLS),
        e("♎", "برج الميزان", "libra", EmojiCategory.SYMBOLS),
        e("♏", "برج العقرب", "scorpius", EmojiCategory.SYMBOLS),
        e("♐", "برج القوس", "sagittarius", EmojiCategory.SYMBOLS),
        e("♑", "برج الجدي", "capricorn", EmojiCategory.SYMBOLS),
        e("♒", "برج الدلو", "aquarius", EmojiCategory.SYMBOLS),
        e("♓", "برج الحوت", "pisces", EmojiCategory.SYMBOLS),
        e("🆔", "هوية", "id", EmojiCategory.SYMBOLS),
        e("⚛️", "ذرة", "atom symbol", EmojiCategory.SYMBOLS, "علم", "فيزياء"),
        e("☢️", "إشعاع", "radioactive", EmojiCategory.SYMBOLS, "نووي"),
        e("☣️", "خطر بيولوجي", "biohazard", EmojiCategory.SYMBOLS),
        e("📴", "إغلاق الهاتف", "mobile phone off", EmojiCategory.SYMBOLS),
        e("📳", "اهتزاز", "vibration mode", EmojiCategory.SYMBOLS),
        e("🆚", "ضد", "vs", EmojiCategory.SYMBOLS),
        e("🆘", "استغاثة", "sos", EmojiCategory.SYMBOLS, "طوارئ", "نجدة"),
        e("💯", "مئة بالمئة", "100", EmojiCategory.SYMBOLS, "كامل"),
        e("💢", "غضب", "anger", EmojiCategory.SYMBOLS),
        e("💥", "انفجار", "boom", EmojiCategory.SYMBOLS, "صدام"),
        e("💦", "قطرات ماء", "sweat drops", EmojiCategory.SYMBOLS),
        e("💨", "سرعة", "dash", EmojiCategory.SYMBOLS, "ريح"),
        e("🕳️", "حفرة", "hole", EmojiCategory.SYMBOLS),
        e("💬", "محادثة", "speech balloon", EmojiCategory.SYMBOLS, "رسالة"),
        e("👁️‍🗨️", "شاهد", "eye speech bubble", EmojiCategory.SYMBOLS),
        e("🗨️", "فقاعة كلام", "left speech bubble", EmojiCategory.SYMBOLS),
        e("🗯️", "غضب كلام", "right anger bubble", EmojiCategory.SYMBOLS),
        e("💭", "فكرة", "thought balloon", EmojiCategory.SYMBOLS, "تفكير"),
        e("💤", "نوم", "zzz", EmojiCategory.SYMBOLS),
        e("🫧", "فقاعات", "bubbles", EmojiCategory.SYMBOLS),
        e("🔔", "جرس", "bell", EmojiCategory.SYMBOLS, "إشعار", "تنبيه"),
        e("🔕", "كتم جرس", "no bell", EmojiCategory.SYMBOLS),
        e("🔕", "جرس صامت", "silent bell", EmojiCategory.SYMBOLS),
        e("🎵", "نغمة", "musical note", EmojiCategory.SYMBOLS, "موسيقى"),
        e("🎶", "نغمات", "notes", EmojiCategory.SYMBOLS, "أغنية"),
        e("🔊", "صوت عال", "loud sound", EmojiCategory.SYMBOLS, "مكبر صوت"),
        e("🔉", "صوت متوسط", "sound", EmojiCategory.SYMBOLS),
        e("🔈", "صوت", "speaker", EmojiCategory.SYMBOLS),
        e("🔇", "صامت", "mute", EmojiCategory.SYMBOLS, "كتم"),
        e("📢", "مكبر صوت", "loudspeaker", EmojiCategory.SYMBOLS, "إعلان"),
        e("📣", "بوق هتاف", "mega", EmojiCategory.SYMBOLS),
        e("⚠️", "تحذير", "warning", EmojiCategory.SYMBOLS, "انتباه", "خطر"),
        e("🚸", "عبور أطفال", "children crossing", EmojiCategory.SYMBOLS),
        e("⛔", "ممنوع الدخول", "no entry", EmojiCategory.SYMBOLS),
        e("🚫", "ممنوع", "no entry sign", EmojiCategory.SYMBOLS, "حظر"),
        e("🚳", "ممنوع الدراجات", "no bicycles", EmojiCategory.SYMBOLS),
        e("🚭", "ممنوع التدخين", "no smoking", EmojiCategory.SYMBOLS),
        e("🚯", "لا ترم القمامة", "do not litter", EmojiCategory.SYMBOLS),
        e("🚱", "ماء غير صالح", "non potable water", EmojiCategory.SYMBOLS),
        e("🚷", "ممنوع المشاة", "no pedestrians", EmojiCategory.SYMBOLS),
        e("📵", "ممنوع الهواتف", "no mobile phones", EmojiCategory.SYMBOLS),
        e("🔞", "للكبار فقط", "underage", EmojiCategory.SYMBOLS),
        e("⬆️", "سهم أعلى", "arrow up", EmojiCategory.SYMBOLS),
        e("↗️", "سهم أعلى يمين", "arrow upper right", EmojiCategory.SYMBOLS),
        e("➡️", "سهم يمين", "arrow right", EmojiCategory.SYMBOLS),
        e("↘️", "سهم أسفل يمين", "arrow lower right", EmojiCategory.SYMBOLS),
        e("⬇️", "سهم أسفل", "arrow down", EmojiCategory.SYMBOLS),
        e("↙️", "سهم أسفل يسار", "arrow lower left", EmojiCategory.SYMBOLS),
        e("⬅️", "سهم يسار", "arrow left", EmojiCategory.SYMBOLS),
        e("↖️", "سهم أعلى يسار", "arrow upper left", EmojiCategory.SYMBOLS),
        e("↕️", "سهم عمودي", "arrow up down", EmojiCategory.SYMBOLS),
        e("↔️", "سهم أفقي", "left right arrow", EmojiCategory.SYMBOLS),
        e("🔄", "تحديث", "arrows counterclockwise", EmojiCategory.SYMBOLS, "إعادة"),
        e("🔁", "تكرار", "repeat", EmojiCategory.SYMBOLS),
        e("🔀", "عشوائي", "twisted rightwards arrows", EmojiCategory.SYMBOLS),
        e("▶️", "تشغيل", "arrow forward", EmojiCategory.SYMBOLS),
        e("⏸️", "إيقاف مؤقت", "pause button", EmojiCategory.SYMBOLS),
        e("⏹️", "إيقاف", "stop button", EmojiCategory.SYMBOLS),
        e("⏺️", "تسجيل", "record button", EmojiCategory.SYMBOLS),
        e("⏭️", "التالي", "next track", EmojiCategory.SYMBOLS),
        e("⏮️", "السابق", "previous track", EmojiCategory.SYMBOLS),
        e("⏩", "تقديم سريع", "fast forward", EmojiCategory.SYMBOLS),
        e("⏪", "ترجيع", "rewind", EmojiCategory.SYMBOLS),
        e("➕", "زائد", "heavy plus sign", EmojiCategory.SYMBOLS, "جمع"),
        e("➖", "ناقص", "heavy minus sign", EmojiCategory.SYMBOLS, "طرح"),
        e("✖️", "ضرب", "heavy multiplication x", EmojiCategory.SYMBOLS),
        e("➗", "قسمة", "heavy division sign", EmojiCategory.SYMBOLS),
        e("♾️", "لا نهاية", "infinity", EmojiCategory.SYMBOLS),
        e("‼️", "تعجب مزدوج", "bangbang", EmojiCategory.SYMBOLS),
        e("⁉️", "تعجب واستفهام", "interrobang", EmojiCategory.SYMBOLS),
        e("❓", "استفهام", "question", EmojiCategory.SYMBOLS, "سؤال"),
        e("❔", "استفهام أبيض", "grey question", EmojiCategory.SYMBOLS),
        e("❗", "تعجب", "exclamation", EmojiCategory.SYMBOLS),
        e("❕", "تعجب أبيض", "grey exclamation", EmojiCategory.SYMBOLS),
        e("♻️", "إعادة تدوير", "recycle", EmojiCategory.SYMBOLS),
        e("⚜️", "زهرة زنبق", "fleur de lis", EmojiCategory.SYMBOLS),
        e("🔱", "رمح ثلاثي", "trident", EmojiCategory.SYMBOLS),
        e("📛", "شارة اسم", "name badge", EmojiCategory.SYMBOLS),
        e("🔰", "شعار مبتدئ", "beginner", EmojiCategory.SYMBOLS),
        e("⭕", "دائرة حمراء", "o", EmojiCategory.SYMBOLS),
        e("✅", "صح", "white check mark", EmojiCategory.SYMBOLS, "تم", "موافق"),
        e("☑️", "اختيار", "ballot box check", EmojiCategory.SYMBOLS),
        e("✔️", "علامة صح", "heavy check mark", EmojiCategory.SYMBOLS),
        e("❌", "خطأ", "x", EmojiCategory.SYMBOLS, "إلغاء", "لا"),
        e("❎", "علامة خطأ", "negative squared cross mark", EmojiCategory.SYMBOLS),
        e("➰", "حلقة", "curly loop", EmojiCategory.SYMBOLS),
        e("✳️", "نجمة ثمانية", "eight spoked asterisk", EmojiCategory.SYMBOLS),
        e("✴️", "نجمة ثمانية برتقالية", "eight pointed star", EmojiCategory.SYMBOLS),
        e("❇️", "شرارة خضراء", "sparkle", EmojiCategory.SYMBOLS),
        e("©️", "حقوق النشر", "copyright", EmojiCategory.SYMBOLS),
        e("®️", "علامة مسجلة", "registered", EmojiCategory.SYMBOLS),
        e("™️", "علامة تجارية", "tm", EmojiCategory.SYMBOLS),
        e("#️⃣", "مربع", "hash", EmojiCategory.SYMBOLS, "هاشتاغ"),
        e("*️⃣", "نجمة لوحة", "asterisk keycap", EmojiCategory.SYMBOLS),
        e("0️⃣", "صفر", "zero", EmojiCategory.SYMBOLS),
        e("1️⃣", "واحد", "one", EmojiCategory.SYMBOLS),
        e("2️⃣", "اثنان", "two", EmojiCategory.SYMBOLS),
        e("3️⃣", "ثلاثة", "three", EmojiCategory.SYMBOLS),
        e("4️⃣", "أربعة", "four", EmojiCategory.SYMBOLS),
        e("5️⃣", "خمسة", "five", EmojiCategory.SYMBOLS),
        e("6️⃣", "ستة", "six", EmojiCategory.SYMBOLS),
        e("7️⃣", "سبعة", "seven", EmojiCategory.SYMBOLS),
        e("8️⃣", "ثمانية", "eight", EmojiCategory.SYMBOLS),
        e("9️⃣", "تسعة", "nine", EmojiCategory.SYMBOLS),
        e("🔟", "عشرة", "keycap ten", EmojiCategory.SYMBOLS),
        e("🔴", "دائرة حمراء", "red circle", EmojiCategory.SYMBOLS, "أحمر"),
        e("🟠", "دائرة برتقالية", "orange circle", EmojiCategory.SYMBOLS, "برتقالي"),
        e("🟡", "دائرة صفراء", "yellow circle", EmojiCategory.SYMBOLS, "أصفر"),
        e("🟢", "دائرة خضراء", "green circle", EmojiCategory.SYMBOLS, "أخضر"),
        e("🔵", "دائرة زرقاء", "blue circle", EmojiCategory.SYMBOLS, "أزرق"),
        e("🟣", "دائرة بنفسجية", "purple circle", EmojiCategory.SYMBOLS, "بنفسجي"),
        e("🟤", "دائرة بنية", "brown circle", EmojiCategory.SYMBOLS, "بني"),
        e("⚫", "دائرة سوداء", "black circle", EmojiCategory.SYMBOLS, "أسود"),
        e("⚪", "دائرة بيضاء", "white circle", EmojiCategory.SYMBOLS, "أبيض"),
        e("🟥", "مربع أحمر", "red square", EmojiCategory.SYMBOLS),
        e("🟧", "مربع برتقالي", "orange square", EmojiCategory.SYMBOLS),
        e("🟨", "مربع أصفر", "yellow square", EmojiCategory.SYMBOLS),
        e("🟩", "مربع أخضر", "green square", EmojiCategory.SYMBOLS),
        e("🟦", "مربع أزرق", "blue square", EmojiCategory.SYMBOLS),
        e("🟪", "مربع بنفسجي", "purple square", EmojiCategory.SYMBOLS),
        e("🟫", "مربع بني", "brown square", EmojiCategory.SYMBOLS),
        e("⬛", "مربع أسود", "black square", EmojiCategory.SYMBOLS),
        e("⬜", "مربع أبيض", "white square", EmojiCategory.SYMBOLS),
        e("🔶", "معين برتقالي", "large orange diamond", EmojiCategory.SYMBOLS),
        e("🔷", "معين أزرق", "large blue diamond", EmojiCategory.SYMBOLS),
        e("🔺", "مثلث أحمر", "small red triangle", EmojiCategory.SYMBOLS),
        e("🔻", "مثلث مقلوب", "small red triangle down", EmojiCategory.SYMBOLS),
        e("💠", "معين منقط", "diamond shape with dot", EmojiCategory.SYMBOLS),
        e("🔘", "زر دائري", "radio button", EmojiCategory.SYMBOLS),
        e("🏁", "علم سباق", "checkered flag", EmojiCategory.SYMBOLS, "سباق"),
        e("🚩", "علم مثلث", "triangular flag", EmojiCategory.SYMBOLS, "علم أحمر"),
        e("🎌", "أعلام متقاطعة", "crossed flags", EmojiCategory.SYMBOLS),
        e("🏴", "علم أسود", "black flag", EmojiCategory.SYMBOLS),
        e("🏳️", "علم أبيض", "white flag", EmojiCategory.SYMBOLS, "استسلام"),
        e("🏳️‍🌈", "علم قوس قزح", "rainbow flag", EmojiCategory.SYMBOLS),
        e("🏴‍☠️", "علم القراصنة", "pirate flag", EmojiCategory.SYMBOLS, "قرصان"),
        e("🕛", "الساعة 12", "clock12", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕐", "الساعة 1", "clock1", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕑", "الساعة 2", "clock2", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕒", "الساعة 3", "clock3", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕓", "الساعة 4", "clock4", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕔", "الساعة 5", "clock5", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕕", "الساعة 6", "clock6", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕖", "الساعة 7", "clock7", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕗", "الساعة 8", "clock8", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕘", "الساعة 9", "clock9", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕙", "الساعة 10", "clock10", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕚", "الساعة 11", "clock11", EmojiCategory.SYMBOLS, "ساعة"),
        e("🕧", "الساعة 12 ونصف", "clock1230", EmojiCategory.SYMBOLS),
        e("🕜", "الساعة 1 ونصف", "clock130", EmojiCategory.SYMBOLS),
        e("🕝", "الساعة 2 ونصف", "clock230", EmojiCategory.SYMBOLS),
        e("🕞", "الساعة 3 ونصف", "clock330", EmojiCategory.SYMBOLS),
        e("🕟", "الساعة 4 ونصف", "clock430", EmojiCategory.SYMBOLS),
        e("🕠", "الساعة 5 ونصف", "clock530", EmojiCategory.SYMBOLS),
        e("🕡", "الساعة 6 ونصف", "clock630", EmojiCategory.SYMBOLS),
        e("🕢", "الساعة 7 ونصف", "clock730", EmojiCategory.SYMBOLS),
        e("🕣", "الساعة 8 ونصف", "clock830", EmojiCategory.SYMBOLS),
        e("🕤", "الساعة 9 ونصف", "clock930", EmojiCategory.SYMBOLS),
        e("🕥", "الساعة 10 ونصف", "clock1030", EmojiCategory.SYMBOLS),
        e("🕦", "الساعة 11 ونصف", "clock1130", EmojiCategory.SYMBOLS)
    ).distinctBy { it.emoji }

    fun emojisForCategory(category: EmojiCategory): List<EmojiEntry> {
        return if (category == EmojiCategory.ALL) allEmojis else allEmojis.filter { it.category == category }
    }

    /**
     * Strips skin-tone modifiers, variation selectors, and invisible directional marks
     * so variants like 👍🏽 or ❤ match 👍 / ❤️ reliably.
     */
    fun normalizeEmojiKey(emoji: String): String {
        val sb = StringBuilder(emoji.length)
        var offset = 0
        while (offset < emoji.length) {
            val cp = Character.codePointAt(emoji, offset)
            val isIgnorable = cp == 0xFE0F ||
                cp == 0xFE0E ||
                cp == 0x200E ||
                cp == 0x200F ||
                cp in 0x1F3FB..0x1F3FF
            if (!isIgnorable) {
                sb.appendCodePoint(cp)
            }
            offset += Character.charCount(cp)
        }
        return sb.toString().trim()
    }

    private val emojiMap: Map<String, EmojiEntry> by lazy {
        val map = LinkedHashMap<String, EmojiEntry>(allEmojis.size * 2)
        for (entry in allEmojis) {
            map.putIfAbsent(entry.emoji, entry)
            map.putIfAbsent(normalizeEmojiKey(entry.emoji), entry)
        }
        map
    }

    fun findByEmoji(rawEmoji: String): EmojiEntry? {
        val trimmed = rawEmoji.trim()
        if (trimmed.isEmpty()) return null

        emojiMap[trimmed]?.let { return it }

        val norm = normalizeEmojiKey(trimmed)
        emojiMap[norm]?.let { return it }

        // If ZWJ sequence with gender symbol (e.g. 🏃‍♂️, 🏃‍♀️), fall back to base emoji before ZWJ
        val zwjIdx = norm.indexOf('\u200D')
        if (zwjIdx > 0) {
            val base = norm.substring(0, zwjIdx)
            emojiMap[base]?.let { return it }
        }

        // Fallback for country / territory / subdivision flag emojis
        CountryRepository.findByFlagEmoji(trimmed)?.let { country ->
            return EmojiEntry(
                emoji = country.flag,
                nameAr = country.nameAr,
                nameEn = country.nameEn,
                category = EmojiCategory.SYMBOLS
            )
        }

        // Last-resort Unicode character name fallback
        val firstCp = Character.codePointAt(norm, 0)
        val unicodeName = Character.getName(firstCp)?.lowercase()?.trim()
        if (!unicodeName.isNullOrEmpty() && isEmojiGrapheme(trimmed)) {
            return EmojiEntry(
                emoji = trimmed,
                nameAr = unicodeName,
                nameEn = unicodeName,
                category = EmojiCategory.SYMBOLS
            )
        }
        return null
    }

    private fun isEmojiCodePoint(cp: Int): Boolean {
        return cp in 0x1F300..0x1FAFF ||
            cp in 0x2600..0x27BF ||
            cp in 0x1F1E6..0x1F1FF ||
            cp == 0x203C || cp == 0x2049 ||
            cp == 0x2122 || cp == 0x2139 ||
            cp in 0x2194..0x21AA ||
            cp in 0x231A..0x23FA ||
            cp == 0x24C2 ||
            cp in 0x25AA..0x25FE ||
            cp in 0x2934..0x2935 ||
            cp in 0x2B05..0x2B55 ||
            cp == 0x3030 || cp == 0x303D ||
            cp == 0x3297 || cp == 0x3299
    }

    fun isEmojiGrapheme(grapheme: String): Boolean {
        if (grapheme.isEmpty()) return false
        if (grapheme.contains('\u20E3')) return true // keycaps like 1️⃣ #️⃣
        var offset = 0
        while (offset < grapheme.length) {
            val cp = Character.codePointAt(grapheme, offset)
            if (isEmojiCodePoint(cp)) return true
            offset += Character.charCount(cp)
        }
        return false
    }

    /**
     * Extracts character index ranges (start inclusive, end exclusive) for all emoji
     * sequences (ZWJ, skin-toned, variation selectors, keycaps, tag flags, and RI flags).
     */
    private fun extractEmojiSpans(text: String): List<IntRange> {
        if (text.isEmpty()) return emptyList()
        val spans = mutableListOf<IntRange>()
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            val cpLen = Character.charCount(cp)

            // 1. Keycap sequence: [0-9#*] + optional FE0F + 20E3
            if (cp == '#'.code || cp == '*'.code || cp in '0'.code..'9'.code) {
                var j = i + cpLen
                if (j < text.length && Character.codePointAt(text, j) == 0xFE0F) {
                    j += 1
                }
                if (j < text.length && Character.codePointAt(text, j) == 0x20E3) {
                    spans.add(i until (j + 1))
                    i = j + 1
                    continue
                }
            }

            // 2. Subdivision tag flag sequence: 🏴 + tag chars + cancel tag (E007F)
            if (cp == 0x1F3F4) {
                var j = i + cpLen
                if (j < text.length && Character.codePointAt(text, j) in 0xE0020..0xE007E) {
                    while (j < text.length) {
                        val t = Character.codePointAt(text, j)
                        val tLen = Character.charCount(t)
                        j += tLen
                        if (t == 0xE007F) break
                        if (t !in 0xE0020..0xE007E) break
                    }
                    spans.add(i until j)
                    i = j
                    continue
                }
            }

            // 3. Regional Indicator flag pair
            if (cp in 0x1F1E6..0x1F1FF && i + cpLen < text.length) {
                val nextCp = Character.codePointAt(text, i + cpLen)
                if (nextCp in 0x1F1E6..0x1F1FF) {
                    val end = i + cpLen + Character.charCount(nextCp)
                    spans.add(i until end)
                    i = end
                    continue
                }
            }

            // 4. General emoji + modifiers / variation selectors / ZWJ sequences
            if (isEmojiCodePoint(cp)) {
                var j = i + cpLen
                while (j < text.length) {
                    val next = Character.codePointAt(text, j)
                    val nextLen = Character.charCount(next)
                    if (next == 0xFE0F || next == 0xFE0E || next in 0x1F3FB..0x1F3FF) {
                        j += nextLen
                    } else if (next == 0x200D && j + nextLen < text.length) {
                        val afterZwj = Character.codePointAt(text, j + nextLen)
                        if (isEmojiCodePoint(afterZwj) || afterZwj == 0x2640 || afterZwj == 0x2642 || afterZwj == 0x2695 || afterZwj == 0x2696 || afterZwj == 0x2708 || afterZwj == 0x1F5E8) {
                            j += nextLen + Character.charCount(afterZwj)
                        } else {
                            break
                        }
                    } else {
                        break
                    }
                }
                spans.add(i until j)
                i = j
                continue
            }

            i += cpLen
        }
        return spans
    }

    /**
     * Extracts all emoji grapheme clusters from [text] (including ZWJ sequences,
     * skin-toned emojis, keycaps, and regional-indicator flags).
     */
    fun extractEmojis(text: String): List<String> {
        return extractEmojiSpans(text).map { span -> text.substring(span.first, span.last + 1) }
    }

    /**
     * Returns character length of the trailing emoji sequence at the end of [text]
     * (including spaces or invisible marks between trailing emojis).
     */
    fun trailingEmojisLength(text: String): Int {
        if (text.isEmpty()) return 0
        val spans = extractEmojiSpans(text)
        if (spans.isEmpty()) return 0

        fun isGap(from: Int, to: Int): Boolean {
            for (k in from until to) {
                val ch = text[k]
                if (!(ch.isWhitespace() && ch != '\n') && ch != '\u200E' && ch != '\u200F' && ch != '\uFE0F') {
                    return false
                }
            }
            return true
        }

        val lastSpan = spans.last()
        if (!isGap(lastSpan.last + 1, text.length)) return 0

        var startIdx = lastSpan.first
        for (idx in spans.lastIndex - 1 downTo 0) {
            val prev = spans[idx]
            val curStart = spans[idx + 1].first
            if (isGap(prev.last + 1, curStart)) {
                startIdx = prev.first
            } else {
                break
            }
        }
        return text.length - startIdx
    }

    fun search(rawQuery: String): List<EmojiMatch> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()
        val isArabic = CountryRepository.isArabicText(trimmed)
        val normAr = CountryRepository.normalizeArabic(trimmed)
        val normEn = CountryRepository.normalizeEnglish(trimmed)

        val results = mutableListOf<EmojiMatch>()
        for (entry in allEmojis) {
            var score = 0
            if (isArabic) {
                val primary = CountryRepository.normalizeArabic(entry.nameAr)
                score = maxOf(score, scoreText(normAr, primary, bonus = 50))
                for (alias in entry.aliasesAr) {
                    score = maxOf(score, scoreText(normAr, CountryRepository.normalizeArabic(alias), bonus = 0))
                }
            } else {
                score = maxOf(score, scoreText(normEn, CountryRepository.normalizeEnglish(entry.nameEn), bonus = 50))
            }
            if (score > 0) {
                results.add(EmojiMatch(entry, score))
            }
        }
        return results.sortedWith(
            compareByDescending<EmojiMatch> { it.score }
                .thenBy { it.entry.nameAr.length }
        )
    }

    private fun scoreText(query: String, target: String, bonus: Int): Int {
        if (query.isEmpty() || target.isEmpty()) return 0
        return when {
            target == query -> 1000 + bonus
            target.startsWith(query) -> 600 + bonus
            query.length >= 2 && target.contains(query) -> 200 + bonus
            else -> 0
        }
    }

    /**
     * Formats emojis (or country flags / Arabic names) according to [formatMode]:
     * - [EmojiFormatMode.SPLIT_AND_SOLID]: 1st split (مفكك), 2nd+ solid (صريح)
     * - [EmojiFormatMode.BOTH_SPLIT]: all split (مفكك)
     * - [EmojiFormatMode.BOTH_SOLID]: all solid (صريح)
     */
    fun formatEmojisSplitAndSolid(
        input: String,
        wordSpacingMode: WordSpacingMode = WordSpacingMode.SINGLE_SPACE,
        formatMode: EmojiFormatMode = EmojiFormatMode.SPLIT_AND_SOLID
    ): EmojiFormatResult? {
        val emojis = extractEmojis(input)
        val matched = if (emojis.isNotEmpty()) {
            emojis.mapNotNull { findByEmoji(it) }
        } else {
            input.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .mapNotNull { tok ->
                    val normTok = CountryRepository.normalizeArabic(tok)
                    allEmojis.firstOrNull { entry ->
                        CountryRepository.normalizeArabic(entry.nameAr) == normTok ||
                            entry.aliasesAr.any { CountryRepository.normalizeArabic(it) == normTok }
                    } ?: CountryRepository.allCountries.firstOrNull { country ->
                        CountryRepository.normalizeArabic(country.nameAr) == normTok ||
                            country.aliasesAr.any { CountryRepository.normalizeArabic(it) == normTok }
                    }?.let { country ->
                        EmojiEntry(
                            emoji = country.flag,
                            nameAr = country.nameAr,
                            nameEn = country.nameEn,
                            category = EmojiCategory.SYMBOLS
                        )
                    }
                }
        }
        if (matched.isEmpty()) return null
        val sep = if (wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "
        val formatted = when (formatMode) {
            EmojiFormatMode.BOTH_SPLIT ->
                matched.joinToString(sep) { TextSplitter.splitText(it.nameAr, wordSpacingMode) }
            EmojiFormatMode.BOTH_SOLID ->
                matched.joinToString(sep) { it.nameAr }
            EmojiFormatMode.SPLIT_AND_SOLID -> {
                val firstSplit = TextSplitter.splitText(matched.first().nameAr, wordSpacingMode)
                if (matched.size == 1) {
                    firstSplit
                } else {
                    val restSolid = matched.drop(1).joinToString(sep) { it.nameAr }
                    "$firstSplit$sep$restSolid"
                }
            }
        }
        return EmojiFormatResult(matched, formatted)
    }
}
