package com.tafkeek.keyboard.core

data class CountryEntry(
    val nameAr: String,
    val capitalAr: String,
    val nameEn: String,
    val capitalEn: String,
    val iso3: String,
    val flag: String,
    val aliasesAr: List<String> = emptyList(),
    val aliasesEn: List<String> = emptyList()
)

data class CountryMatch(
    val country: CountryEntry,
    val isEnglishQuery: Boolean,
    val score: Int
) {
    val displayCapital: String
        get() = if (isEnglishQuery) country.capitalEn else country.capitalAr

    val displayCountry: String
        get() = if (isEnglishQuery) country.nameEn else country.nameAr
}

data class FlagFormatResult(
    val countries: List<CountryEntry>,
    val formattedText: String
)

object CountryRepository {

    private val DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

    fun normalizeArabic(text: String): String {
        val noDiacritics = DIACRITICS_REGEX.replace(text.trim(), "")
        val sb = StringBuilder(noDiacritics.length)
        for (ch in noDiacritics) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun normalizeEnglish(text: String): String {
        return text.trim().lowercase().replace(Regex("\\s+"), " ")
    }

    fun isArabicText(text: String): Boolean {
        return text.any { it in '\u0600'..'\u06FF' }
    }

    private data class IndexedEntry(
        val country: CountryEntry,
        val primaryArKeys: List<String>,
        val aliasArKeys: List<String>,
        val primaryEnKeys: List<String>,
        val aliasEnKeys: List<String>
    )

    val allCountries: List<CountryEntry> = listOf(
        // --- الدول العربية ---
        CountryEntry("مصر", "القاهرة", "Egypt", "Cairo", "EGY", "🇪🇬", listOf("جمهورية مصر العربية")),
        CountryEntry("السعودية", "الرياض", "Saudi Arabia", "Riyadh", "SAU", "🇸🇦", listOf("المملكة العربية السعودية"), listOf("KSA")),
        CountryEntry("الإمارات", "أبو ظبي", "United Arab Emirates", "Abu Dhabi", "ARE", "🇦🇪", listOf("الإمارات العربية المتحدة"), listOf("UAE", "Emirates")),
        CountryEntry("الكويت", "الكويت", "Kuwait", "Kuwait City", "KWT", "🇰🇼"),
        CountryEntry("قطر", "الدوحة", "Qatar", "Doha", "QAT", "🇶🇦"),
        CountryEntry("البحرين", "المنامة", "Bahrain", "Manama", "BHR", "🇧🇭"),
        CountryEntry("عمان", "مسقط", "Oman", "Muscat", "OMN", "🇴🇲", listOf("سلطنة عمان")),
        CountryEntry("اليمن", "صنعاء", "Yemen", "Sanaa", "YEM", "🇾🇪"),
        CountryEntry("الأردن", "عمان", "Jordan", "Amman", "JOR", "🇯🇴", listOf("المملكة الأردنية الهاشمية")),
        CountryEntry("فلسطين", "القدس", "Palestine", "Jerusalem", "PSE", "🇵🇸"),
        CountryEntry("لبنان", "بيروت", "Lebanon", "Beirut", "LBN", "🇱🇧"),
        CountryEntry("سوريا", "دمشق", "Syria", "Damascus", "SYR", "🇸🇾", listOf("سورية")),
        CountryEntry("العراق", "بغداد", "Iraq", "Baghdad", "IRQ", "🇮🇶"),
        CountryEntry("المغرب", "الرباط", "Morocco", "Rabat", "MAR", "🇲🇦"),
        CountryEntry("الجزائر", "الجزائر", "Algeria", "Algiers", "DZA", "🇩🇿"),
        CountryEntry("تونس", "تونس", "Tunisia", "Tunis", "TUN", "🇹🇳"),
        CountryEntry("ليبيا", "طرابلس", "Libya", "Tripoli", "LBY", "🇱🇾"),
        CountryEntry("السودان", "الخرطوم", "Sudan", "Khartoum", "SDN", "🇸🇩"),
        CountryEntry("موريتانيا", "نواكشوط", "Mauritania", "Nouakchott", "MRT", "🇲🇷"),
        CountryEntry("الصومال", "مقديشو", "Somalia", "Mogadishu", "SOM", "🇸🇴"),
        CountryEntry("جيبوتي", "جيبوتي", "Djibouti", "Djibouti", "DJI", "🇩🇯"),
        CountryEntry("جزر القمر", "موروني", "Comoros", "Moroni", "COM", "🇰🇲", listOf("القمر")),

        // --- بقية قارة آسيا ---
        CountryEntry("اليابان", "طوكيو", "Japan", "Tokyo", "JPN", "🇯🇵"),
        CountryEntry("الصين", "بكين", "China", "Beijing", "CHN", "🇨🇳"),
        CountryEntry("الهند", "نيودلهي", "India", "New Delhi", "IND", "🇮🇳"),
        CountryEntry("باكستان", "إسلام آباد", "Pakistan", "Islamabad", "PAK", "🇵🇰"),
        CountryEntry("إندونيسيا", "جاكرتا", "Indonesia", "Jakarta", "IDN", "🇮🇩"),
        CountryEntry("ماليزيا", "كوالالمبور", "Malaysia", "Kuala Lumpur", "MYS", "🇲🇾"),
        CountryEntry("تايلاند", "بانكوك", "Thailand", "Bangkok", "THA", "🇹🇭"),
        CountryEntry("فيتنام", "هانوي", "Vietnam", "Hanoi", "VNM", "🇻🇳"),
        CountryEntry("الفلبين", "مانيلا", "Philippines", "Manila", "PHL", "🇵🇭"),
        CountryEntry("كوريا الجنوبية", "سول", "South Korea", "Seoul", "KOR", "🇰🇷", listOf("كوريا")),
        CountryEntry("كوريا الشمالية", "بيونغ يانغ", "North Korea", "Pyongyang", "PRK", "🇰🇵"),
        CountryEntry("تركيا", "أنقرة", "Turkey", "Ankara", "TUR", "🇹🇷", listOf("تركية"), listOf("Turkiye")),
        CountryEntry("إيران", "طهران", "Iran", "Tehran", "IRN", "🇮🇷"),
        CountryEntry("أفغانستان", "كابل", "Afghanistan", "Kabul", "AFG", "🇦🇫"),
        CountryEntry("بنغلاديش", "دكا", "Bangladesh", "Dhaka", "BGD", "🇧🇩", listOf("بنجلاديش")),
        CountryEntry("سريلانكا", "كولومبو", "Sri Lanka", "Sri Jayawardenepura Kotte", "LKA", "🇱🇰", listOf("سيريلانكا")),
        CountryEntry("نيبال", "كاتماندو", "Nepal", "Kathmandu", "NPL", "🇳🇵"),
        CountryEntry("بوتان", "تيمفو", "Bhutan", "Thimphu", "BTN", "🇧🇹"),
        CountryEntry("المالديف", "ماليه", "Maldives", "Male", "MDV", "🇲🇻", listOf("جزر المالديف")),
        CountryEntry("ميانمار", "نايبيداو", "Myanmar", "Naypyidaw", "MMR", "🇲🇲", listOf("بورما")),
        CountryEntry("كمبوديا", "بنوم بنه", "Cambodia", "Phnom Penh", "KHM", "🇰🇭"),
        CountryEntry("لاوس", "فيينتيان", "Laos", "Vientiane", "LAO", "🇱🇦"),
        CountryEntry("سنغافورة", "سنغافورة", "Singapore", "Singapore", "SGP", "🇸🇬"),
        CountryEntry("بروناي", "بندر سري بكاوان", "Brunei", "Bandar Seri Begawan", "BRN", "🇧🇳"),
        CountryEntry("منغوليا", "أولان باتور", "Mongolia", "Ulaanbaatar", "MNG", "🇲🇳"),
        CountryEntry("كازاخستان", "أستانا", "Kazakhstan", "Astana", "KAZ", "🇰🇿"),
        CountryEntry("أوزبكستان", "طشقند", "Uzbekistan", "Tashkent", "UZB", "🇺🇿"),
        CountryEntry("تركمانستان", "عشق آباد", "Turkmenistan", "Ashgabat", "TKM", "🇹🇲"),
        CountryEntry("طاجيكستان", "دوشنبه", "Tajikistan", "Dushanbe", "TJK", "🇹🇯"),
        CountryEntry("قيرغيزستان", "بشكيك", "Kyrgyzstan", "Bishkek", "KGZ", "🇰🇬", listOf("قرغيزستان")),
        CountryEntry("أذربيجان", "باكو", "Azerbaijan", "Baku", "AZE", "🇦🇿"),
        CountryEntry("أرمينيا", "يريفان", "Armenia", "Yerevan", "ARM", "🇦🇲"),
        CountryEntry("جورجيا", "تبليسي", "Georgia", "Tbilisi", "GEO", "🇬🇪"),
        CountryEntry("قبرص", "نيقوسيا", "Cyprus", "Nicosia", "CYP", "🇨🇾"),
        CountryEntry("تيمور الشرقية", "ديلي", "Timor-Leste", "Dili", "TLS", "🇹🇱", listOf("تيمور"), listOf("East Timor")),
        CountryEntry("تايوان", "تايبيه", "Taiwan", "Taipei", "TWN", "🇹🇼"),

        // --- قارة أوروبا ---
        CountryEntry("فرنسا", "باريس", "France", "Paris", "FRA", "🇫🇷"),
        CountryEntry("ألمانيا", "برلين", "Germany", "Berlin", "DEU", "🇩🇪"),
        CountryEntry("إيطاليا", "روما", "Italy", "Rome", "ITA", "🇮🇹"),
        CountryEntry("إسبانيا", "مدريد", "Spain", "Madrid", "ESP", "🇪🇸"),
        CountryEntry("بريطانيا", "لندن", "United Kingdom", "London", "GBR", "🇬🇧", listOf("المملكة المتحدة", "إنجلترا", "انجلترا"), listOf("UK", "Britain", "England")),
        CountryEntry("البرتغال", "لشبونة", "Portugal", "Lisbon", "PRT", "🇵🇹"),
        CountryEntry("هولندا", "أمستردام", "Netherlands", "Amsterdam", "NLD", "🇳🇱", listOf("الأراضي المنخفضة"), listOf("Holland")),
        CountryEntry("بلجيكا", "بروكسل", "Belgium", "Brussels", "BEL", "🇧🇪"),
        CountryEntry("سويسرا", "برن", "Switzerland", "Bern", "CHE", "🇨🇭"),
        CountryEntry("النمسا", "فيينا", "Austria", "Vienna", "AUT", "🇦🇹"),
        CountryEntry("السويد", "ستوكهولم", "Sweden", "Stockholm", "SWE", "🇸🇪"),
        CountryEntry("النرويج", "أوسلو", "Norway", "Oslo", "NOR", "🇳🇴"),
        CountryEntry("الدنمارك", "كوبنهاغن", "Denmark", "Copenhagen", "DNK", "🇩🇰"),
        CountryEntry("فنلندا", "هلسنكي", "Finland", "Helsinki", "FIN", "🇫🇮"),
        CountryEntry("آيسلندا", "ريكيافيك", "Iceland", "Reykjavik", "ISL", "🇮🇸", listOf("أيسلندا")),
        CountryEntry("أيرلندا", "دبلن", "Ireland", "Dublin", "IRL", "🇮🇪"),
        CountryEntry("بولندا", "وارسو", "Poland", "Warsaw", "POL", "🇵🇱"),
        CountryEntry("التشيك", "براغ", "Czechia", "Prague", "CZE", "🇨🇿", listOf("جمهورية التشيك"), listOf("Czech Republic")),
        CountryEntry("سلوفاكيا", "براتيسلافا", "Slovakia", "Bratislava", "SVK", "🇸🇰"),
        CountryEntry("المجر", "بودابست", "Hungary", "Budapest", "HUN", "🇭🇺", listOf("هنغاريا")),
        CountryEntry("رومانيا", "بوخارست", "Romania", "Bucharest", "ROU", "🇷🇴"),
        CountryEntry("بلغاريا", "صوفيا", "Bulgaria", "Sofia", "BGR", "🇧🇬"),
        CountryEntry("اليونان", "أثينا", "Greece", "Athens", "GRC", "🇬🇷"),
        CountryEntry("روسيا", "موسكو", "Russia", "Moscow", "RUS", "🇷🇺"),
        CountryEntry("أوكرانيا", "كييف", "Ukraine", "Kyiv", "UKR", "🇺🇦"),
        CountryEntry("بيلاروسيا", "مينسك", "Belarus", "Minsk", "BLR", "🇧🇾", listOf("بيلاروس", "روسيا البيضاء")),
        CountryEntry("مولدوفا", "كيشيناو", "Moldova", "Chisinau", "MDA", "🇲🇩"),
        CountryEntry("ليتوانيا", "فيلنيوس", "Lithuania", "Vilnius", "LTU", "🇱🇹"),
        CountryEntry("لاتفيا", "ريغا", "Latvia", "Riga", "LVA", "🇱🇻"),
        CountryEntry("إستونيا", "تالين", "Estonia", "Tallinn", "EST", "🇪🇪"),
        CountryEntry("كرواتيا", "زغرب", "Croatia", "Zagreb", "HRV", "🇭🇷"),
        CountryEntry("سلوفينيا", "ليوبليانا", "Slovenia", "Ljubljana", "SVN", "🇸🇮"),
        CountryEntry("صربيا", "بلغراد", "Serbia", "Belgrade", "SRB", "🇷🇸"),
        CountryEntry("البوسنة والهرسك", "سراييفو", "Bosnia and Herzegovina", "Sarajevo", "BIH", "🇧🇦", listOf("البوسنة")),
        CountryEntry("الجبل الأسود", "بودغوريتسا", "Montenegro", "Podgorica", "MNE", "🇲🇪", listOf("مونتينيغرو")),
        CountryEntry("ألبانيا", "تيرانا", "Albania", "Tirana", "ALB", "🇦🇱"),
        CountryEntry("مقدونيا الشمالية", "إسكوبية", "North Macedonia", "Skopje", "MKD", "🇲🇰", listOf("مقدونيا")),
        CountryEntry("كوسوفو", "بريشتينا", "Kosovo", "Pristina", "XKX", "🇽🇰"),
        CountryEntry("لوكسمبورغ", "لوكسمبورغ", "Luxembourg", "Luxembourg", "LUX", "🇱🇺"),
        CountryEntry("موناكو", "موناكو", "Monaco", "Monaco", "MCO", "🇲🇨"),
        CountryEntry("أندورا", "أندورا لا فيلا", "Andorra", "Andorra la Vella", "AND", "🇦🇩"),
        CountryEntry("ليختنشتاين", "فادوز", "Liechtenstein", "Vaduz", "LIE", "🇱🇮"),
        CountryEntry("سان مارينو", "سان مارينو", "San Marino", "San Marino", "SMR", "🇸🇲"),
        CountryEntry("مالطا", "فاليتا", "Malta", "Valletta", "MLT", "🇲🇹"),
        CountryEntry("الفاتيكان", "الفاتيكان", "Vatican City", "Vatican City", "VAT", "🇻🇦"),

        // --- قارة أفريقيا (غير العربية) ---
        CountryEntry("نيجيريا", "أبوجا", "Nigeria", "Abuja", "NGA", "🇳🇬"),
        CountryEntry("جنوب أفريقيا", "بريتوريا", "South Africa", "Pretoria", "ZAF", "🇿🇦", listOf("جنوب إفريقيا")),
        CountryEntry("إثيوبيا", "أديس أبابا", "Ethiopia", "Addis Ababa", "ETH", "🇪🇹", listOf("أثيوبيا", "الحبشة")),
        CountryEntry("كينيا", "نيروبي", "Kenya", "Nairobi", "KEN", "🇰🇪"),
        CountryEntry("تنزانيا", "دودوما", "Tanzania", "Dodoma", "TZA", "🇹🇿"),
        CountryEntry("أوغندا", "كمبالا", "Uganda", "Kampala", "UGA", "🇺🇬"),
        CountryEntry("غانا", "أكرا", "Ghana", "Accra", "GHA", "🇬🇭"),
        CountryEntry("السنغال", "داكار", "Senegal", "Dakar", "SEN", "🇸🇳"),
        CountryEntry("الكاميرون", "ياوندي", "Cameroon", "Yaounde", "CMR", "🇨🇲"),
        CountryEntry("ساحل العاج", "ياموسوكرو", "Ivory Coast", "Yamoussoukro", "CIV", "🇨🇮", listOf("كوت ديفوار"), listOf("Cote d'Ivoire")),
        CountryEntry("الكونغو الديمقراطية", "كينشاسا", "DR Congo", "Kinshasa", "COD", "🇨🇩", listOf("جمهورية الكونغو الديمقراطية", "زائير"), listOf("Democratic Republic of the Congo")),
        CountryEntry("جمهورية الكونغو", "برازافيل", "Republic of the Congo", "Brazzaville", "COG", "🇨🇬", listOf("الكونغو")),
        CountryEntry("أنغولا", "لواندا", "Angola", "Luanda", "AGO", "🇦🇴", listOf("أنجولا")),
        CountryEntry("موزمبيق", "مابوتو", "Mozambique", "Maputo", "MOZ", "🇲🇿"),
        CountryEntry("مدغشقر", "أنتاناناريفو", "Madagascar", "Antananarivo", "MDG", "🇲🇬"),
        CountryEntry("مالي", "باماكو", "Mali", "Bamako", "MLI", "🇲🇱"),
        CountryEntry("النيجر", "نيامي", "Niger", "Niamey", "NER", "🇳🇪"),
        CountryEntry("تشاد", "نجامينا", "Chad", "N'Djamena", "TCD", "🇹🇩"),
        CountryEntry("بوركينا فاسو", "واغادوغو", "Burkina Faso", "Ouagadougou", "BFA", "🇧🇫"),
        CountryEntry("زمبابوي", "هراري", "Zimbabwe", "Harare", "ZWE", "🇿🇼", listOf("زيمبابوي")),
        CountryEntry("زامبيا", "لوساكا", "Zambia", "Lusaka", "ZMB", "🇿🇲"),
        CountryEntry("ملاوي", "ليلونغوي", "Malawi", "Lilongwe", "MWI", "🇲🇼"),
        CountryEntry("رواندا", "كيغالي", "Rwanda", "Kigali", "RWA", "🇷🇼"),
        CountryEntry("بوروندي", "غيتيغا", "Burundi", "Gitega", "BDI", "🇧🇮"),
        CountryEntry("إريتريا", "أسمرة", "Eritrea", "Asmara", "ERI", "🇪🇷", listOf("أريتريا")),
        CountryEntry("جنوب السودان", "جوبا", "South Sudan", "Juba", "SSD", "🇸🇸"),
        CountryEntry("أفريقيا الوسطى", "بانغي", "Central African Republic", "Bangui", "CAF", "🇨🇫", listOf("جمهورية أفريقيا الوسطى")),
        CountryEntry("الغابون", "ليبرفيل", "Gabon", "Libreville", "GAB", "🇬🇦", listOf("الجابون")),
        CountryEntry("غينيا", "كوناكري", "Guinea", "Conakry", "GIN", "🇬🇳"),
        CountryEntry("غينيا بيساو", "بيساو", "Guinea-Bissau", "Bissau", "GNB", "🇬🇼"),
        CountryEntry("غينيا الاستوائية", "مالابو", "Equatorial Guinea", "Malabo", "GNQ", "🇬🇶"),
        CountryEntry("سيراليون", "فريتاون", "Sierra Leone", "Freetown", "SLE", "🇸🇱"),
        CountryEntry("ليبيريا", "مونروفيا", "Liberia", "Monrovia", "LBR", "🇱🇷"),
        CountryEntry("توغو", "لومي", "Togo", "Lome", "TGO", "🇹🇬", listOf("توجو")),
        CountryEntry("بنين", "بورتو نوفو", "Benin", "Porto-Novo", "BEN", "🇧🇯"),
        CountryEntry("غامبيا", "بانجول", "Gambia", "Banjul", "GMB", "🇬🇲"),
        CountryEntry("الرأس الأخضر", "برايا", "Cape Verde", "Praia", "CPV", "🇨🇻", listOf("كاب فيردي"), listOf("Cabo Verde")),
        CountryEntry("ناميبيا", "ويندهوك", "Namibia", "Windhoek", "NAM", "🇳🇦"),
        CountryEntry("بوتسوانا", "غابورون", "Botswana", "Gaborone", "BWA", "🇧🇼"),
        CountryEntry("ليسوتو", "ماسيرو", "Lesotho", "Maseru", "LSO", "🇱🇸"),
        CountryEntry("إسواتيني", "مبابان", "Eswatini", "Mbabane", "SWZ", "🇸🇿", listOf("سوازيلاند")),
        CountryEntry("موريشيوس", "بورت لويس", "Mauritius", "Port Louis", "MUS", "🇲🇺"),
        CountryEntry("سيشل", "فيكتوريا", "Seychelles", "Victoria", "SYC", "🇸🇨"),
        CountryEntry("ساو تومي وبرينسيبي", "ساو تومي", "Sao Tome and Principe", "Sao Tome", "STP", "🇸🇹"),

        // --- أمريكا الشمالية والوسطى والكاريبي ---
        CountryEntry("أمريكا", "واشنطن", "United States", "Washington, D.C.", "USA", "🇺🇸", listOf("الولايات المتحدة", "الولايات المتحدة الأمريكية"), listOf("America", "US")),
        CountryEntry("كندا", "أوتاوا", "Canada", "Ottawa", "CAN", "🇨🇦"),
        CountryEntry("المكسيك", "مكسيكو سيتي", "Mexico", "Mexico City", "MEX", "🇲🇽"),
        CountryEntry("كوبا", "هافانا", "Cuba", "Havana", "CUB", "🇨🇺"),
        CountryEntry("جامايكا", "كينغستون", "Jamaica", "Kingston", "JAM", "🇯🇲"),
        CountryEntry("هايتي", "بورت أو برنس", "Haiti", "Port-au-Prince", "HTI", "🇭🇹"),
        CountryEntry("جمهورية الدومينيكان", "سانتو دومينغو", "Dominican Republic", "Santo Domingo", "DOM", "🇩🇴", listOf("الدومينيكان")),
        CountryEntry("غواتيمالا", "غواتيمالا", "Guatemala", "Guatemala City", "GTM", "🇬🇹"),
        CountryEntry("هندوراس", "تيغوسيغالبا", "Honduras", "Tegucigalpa", "HND", "🇭🇳"),
        CountryEntry("السلفادور", "سان سلفادور", "El Salvador", "San Salvador", "SLV", "🇸🇻"),
        CountryEntry("نيكاراغوا", "ماناغوا", "Nicaragua", "Managua", "NIC", "🇳🇮"),
        CountryEntry("كوستاريكا", "سان خوسيه", "Costa Rica", "San Jose", "CRI", "🇨🇷"),
        CountryEntry("بنما", "بنما", "Panama", "Panama City", "PAN", "🇵🇦"),
        CountryEntry("بليز", "بلموبان", "Belize", "Belmopan", "BLZ", "🇧🇿"),
        CountryEntry("جزر البهاما", "ناساو", "Bahamas", "Nassau", "BHS", "🇧🇸", listOf("البهاما")),
        CountryEntry("باربادوس", "بريدجتاون", "Barbados", "Bridgetown", "BRB", "🇧🇧"),
        CountryEntry("ترينيداد وتوباغو", "بورت أوف سبين", "Trinidad and Tobago", "Port of Spain", "TTO", "🇹🇹"),
        CountryEntry("دومينيكا", "روسو", "Dominica", "Roseau", "DMA", "🇩🇲"),
        CountryEntry("غرينادا", "سانت جورجز", "Grenada", "St. George's", "GRD", "🇬🇩"),
        CountryEntry("سانت لوسيا", "كاستريس", "Saint Lucia", "Castries", "LCA", "🇱🇨"),
        CountryEntry("سانت كيتس ونيفيس", "باستير", "Saint Kitts and Nevis", "Basseterre", "KNA", "🇰🇳"),
        CountryEntry("سانت فنسنت والغرينادين", "كينغستاون", "Saint Vincent and the Grenadines", "Kingstown", "VCT", "🇻🇨"),
        CountryEntry("أنتيغوا وباربودا", "سانت جونز", "Antigua and Barbuda", "St. John's", "ATG", "🇦🇬"),

        // --- أمريكا الجنوبية ---
        CountryEntry("البرازيل", "برازيليا", "Brazil", "Brasilia", "BRA", "🇧🇷"),
        CountryEntry("الأرجنتين", "بوينس آيرس", "Argentina", "Buenos Aires", "ARG", "🇦🇷"),
        CountryEntry("كولومبيا", "بوغوتا", "Colombia", "Bogota", "COL", "🇨🇴"),
        CountryEntry("تشيلي", "سانتياغو", "Chile", "Santiago", "CHL", "🇨🇱"),
        CountryEntry("بيرو", "ليما", "Peru", "Lima", "PER", "🇵🇪"),
        CountryEntry("فنزويلا", "كاراكاس", "Venezuela", "Caracas", "VEN", "🇻🇪"),
        CountryEntry("الإكوادور", "كيتو", "Ecuador", "Quito", "ECU", "🇪🇨"),
        CountryEntry("بوليفيا", "سوكري", "Bolivia", "Sucre", "BOL", "🇧🇴"),
        CountryEntry("باراغواي", "أسونسيون", "Paraguay", "Asuncion", "PRY", "🇵🇾"),
        CountryEntry("أوروغواي", "مونتيفيديو", "Uruguay", "Montevideo", "URY", "🇺🇾"),
        CountryEntry("غيانا", "جورج تاون", "Guyana", "Georgetown", "GUY", "🇬🇾"),
        CountryEntry("سورينام", "باراماريبو", "Suriname", "Paramaribo", "SUR", "🇸🇷"),

        // --- أوقيانوسيا ---
        CountryEntry("أستراليا", "كانبرا", "Australia", "Canberra", "AUS", "🇦🇺"),
        CountryEntry("نيوزيلندا", "ويلينغتون", "New Zealand", "Wellington", "NZL", "🇳🇿"),
        CountryEntry("فيجي", "سوفا", "Fiji", "Suva", "FJI", "🇫🇯"),
        CountryEntry("بابوا غينيا الجديدة", "بورت مورسبي", "Papua New Guinea", "Port Moresby", "PNG", "🇵🇬"),
        CountryEntry("جزر سليمان", "هونيارا", "Solomon Islands", "Honiara", "SLB", "🇸🇧"),
        CountryEntry("فانواتو", "بورت فيلا", "Vanuatu", "Port Vila", "VUT", "🇻🇺"),
        CountryEntry("ساموا", "أبيا", "Samoa", "Apia", "WSM", "🇼🇸"),
        CountryEntry("تونغا", "نوكو ألوفا", "Tonga", "Nuku'alofa", "TON", "🇹🇴"),
        CountryEntry("كيريباتي", "تاراوا", "Kiribati", "Tarawa", "KIR", "🇰🇮"),
        CountryEntry("ميكرونيزيا", "باليكير", "Micronesia", "Palikir", "FSM", "🇫🇲"),
        CountryEntry("بالاو", "نغيرولمود", "Palau", "Ngerulmud", "PLW", "🇵🇼"),
        CountryEntry("ناورو", "يارين", "Nauru", "Yaren", "NRU", "🇳🇷"),
        CountryEntry("توفالو", "فونافوتي", "Tuvalu", "Funafuti", "TUV", "🇹🇻"),
        CountryEntry("جزر مارشال", "ماجورو", "Marshall Islands", "Majuro", "MHL", "🇲🇭")
    )

    private val indexed: List<IndexedEntry> by lazy {
        allCountries.map { entry ->
            val primaryAr = buildArabicVariants(entry.nameAr)
            val aliasAr = entry.aliasesAr.flatMap { buildArabicVariants(it) }.distinct()
            val primaryEn = listOf(normalizeEnglish(entry.nameEn))
            val aliasEn = (entry.aliasesEn.map { normalizeEnglish(it) } + entry.iso3.lowercase()).distinct()
            IndexedEntry(entry, primaryAr, aliasAr, primaryEn, aliasEn)
        }
    }

    private fun buildArabicVariants(name: String): List<String> {
        val norm = normalizeArabic(name)
        val result = mutableListOf(norm)
        if (norm.startsWith("ال") && norm.length > 3) {
            result.add(norm.removePrefix("ال"))
        }
        return result.distinct()
    }

    /**
     * Searches countries by prefix (especially 3-letter shortcuts like "فرن" -> فرنسا: باريس,
     * "سعو" or "الس" -> السعودية: الرياض, "egy" -> Egypt: Cairo) or full/partial name.
     */
    fun search(rawQuery: String): List<CountryMatch> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()

        val isEnglish = !isArabicText(trimmed)
        val normAr = normalizeArabic(trimmed)
        val normEn = normalizeEnglish(trimmed)

        val results = mutableListOf<CountryMatch>()

        for (item in indexed) {
            var bestScore = 0
            if (!isEnglish) {
                for (key in item.primaryArKeys) {
                    bestScore = maxOf(bestScore, scoreKey(normAr, key, isPrimary = true))
                }
                for (key in item.aliasArKeys) {
                    bestScore = maxOf(bestScore, scoreKey(normAr, key, isPrimary = false))
                }
            } else {
                for (key in item.primaryEnKeys) {
                    bestScore = maxOf(bestScore, scoreKey(normEn, key, isPrimary = true))
                }
                for (key in item.aliasEnKeys) {
                    bestScore = maxOf(bestScore, scoreKey(normEn, key, isPrimary = false))
                }
            }

            if (bestScore > 0) {
                results.add(CountryMatch(item.country, isEnglish, bestScore))
            }
        }

        return results.sortedWith(
            compareByDescending<CountryMatch> { it.score }
                .thenBy { if (it.isEnglishQuery) it.country.nameEn.length else it.country.nameAr.length }
        )
    }

    /**
     * Finds the best country match from spoken voice input such as "فرنسا" or "عاصمة فرنسا".
     */
    fun findByVoiceQuery(spokenText: String): CountryMatch? {
        val cleaned = spokenText
            .replace("عاصمة", "")
            .replace("عاصمه", "")
            .replace("دولة", "")
            .replace("دوله", "")
            .replace("capital of", "", ignoreCase = true)
            .trim()
        if (cleaned.isEmpty()) return null
        return search(cleaned).firstOrNull()
    }

    private fun scoreKey(query: String, key: String, isPrimary: Boolean): Int {
        if (query.isEmpty() || key.isEmpty()) return 0
        val primaryBonus = if (isPrimary) 50 else 0
        return when {
            key == query -> 1000 + primaryBonus
            key.startsWith(query) -> 600 + primaryBonus + minOf(query.length * 10, 100)
            query.length >= 3 && key.contains(query) -> 200 + primaryBonus
            else -> 0
        }
    }

    private val flagToCountry: Map<String, CountryEntry> by lazy {
        allCountries.associateBy { it.flag }
    }

    fun findByFlagEmoji(flag: String): CountryEntry? = flagToCountry[flag.trim()]

    /**
     * Extracts all Unicode Regional Indicator flag emojis (e.g. "🇪🇬🇱🇧" -> ["🇪🇬", "🇱🇧"]).
     */
    fun extractFlagEmojis(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val cps = mutableListOf<Int>()
        var offset = 0
        while (offset < text.length) {
            val cp = Character.codePointAt(text, offset)
            cps.add(cp)
            offset += Character.charCount(cp)
        }
        val flags = mutableListOf<String>()
        var i = 0
        while (i + 1 < cps.size) {
            val a = cps[i]
            val b = cps[i + 1]
            if (a in 0x1F1E6..0x1F1FF && b in 0x1F1E6..0x1F1FF) {
                flags.add(String(Character.toChars(a)) + String(Character.toChars(b)))
                i += 2
            } else {
                i++
            }
        }
        return flags
    }

    /**
     * Formats 2+ flag emojis (or country names) with the 1st country split (مفكك)
     * and the 2nd+ country solid (صريح): e.g. 🇪🇬🇱🇧 -> "م ص ر لبنان".
     */
    fun formatFlagsSplitAndSolid(
        input: String,
        wordSpacingMode: WordSpacingMode = WordSpacingMode.SINGLE_SPACE
    ): FlagFormatResult? {
        val flags = extractFlagEmojis(input)
        val matched = if (flags.isNotEmpty()) {
            flags.mapNotNull { findByFlagEmoji(it) }
        } else {
            input.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .mapNotNull { tok ->
                    val normTok = normalizeArabic(tok)
                    allCountries.firstOrNull { entry ->
                        normalizeArabic(entry.nameAr) == normTok ||
                            entry.aliasesAr.any { normalizeArabic(it) == normTok }
                    }
                }
        }
        if (matched.isEmpty()) return null
        val firstSplit = TextSplitter.splitText(matched.first().nameAr, wordSpacingMode)
        if (matched.size == 1) {
            return FlagFormatResult(matched, firstSplit)
        }
        val restSolid = matched.drop(1).joinToString(" ") { it.nameAr }
        val sep = if (wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "
        return FlagFormatResult(matched, "$firstSplit$sep$restSolid")
    }
}
