import Foundation

public struct CountryEntry {
    public let nameAr: String
    public let capitalAr: String
    public let nameEn: String
    public let capitalEn: String
    public let iso3: String
    public let flag: String
    public let aliasesAr: [String]
    public let aliasesEn: [String]

    public init(
        _ nameAr: String,
        _ capitalAr: String,
        _ nameEn: String,
        _ capitalEn: String,
        _ iso3: String,
        _ flag: String,
        _ aliasesAr: [String] = [],
        _ aliasesEn: [String] = []
    ) {
        self.nameAr = nameAr
        self.capitalAr = capitalAr
        self.nameEn = nameEn
        self.capitalEn = capitalEn
        self.iso3 = iso3
        self.flag = flag
        self.aliasesAr = aliasesAr
        self.aliasesEn = aliasesEn
    }
}

public struct CountryMatch {
    public let country: CountryEntry
    public let isEnglishQuery: Bool
    public let score: Int

    public var displayCapital: String {
        isEnglishQuery ? country.capitalEn : country.capitalAr
    }

    public var displayCountry: String {
        isEnglishQuery ? country.nameEn : country.nameAr
    }
}

public struct FlagFormatResult {
    public let countries: [CountryEntry]
    public let formattedText: String
}

public enum CountryRepository {
    private static let diacriticsScalars: ClosedRange<UInt32> = 0x064B...0x065F

    public static func normalizeArabic(_ text: String) -> String {
        var sb = ""
        sb.reserveCapacity(text.count)
        for scalar in text.trimmingCharacters(in: .whitespacesAndNewlines).unicodeScalars {
            if diacriticsScalars.contains(scalar.value) || scalar.value == 0x0670 || scalar.value == 0x0640 {
                continue
            }
            switch scalar {
            case "أ", "إ", "آ", "ٱ": sb.append("ا")
            case "ة": sb.append("ه")
            case "ى": sb.append("ي")
            case "ؤ": sb.append("و")
            case "ئ": sb.append("ي")
            default: sb.append(Character(scalar).lowercased())
            }
        }
        return sb.split(whereSeparator: { $0.isWhitespace }).map(String.init).joined(separator: " ")
    }

    public static func normalizeEnglish(_ text: String) -> String {
        text.trimmingCharacters(in: .whitespacesAndNewlines)
            .lowercased()
            .split(whereSeparator: { $0.isWhitespace })
            .map(String.init)
            .joined(separator: " ")
    }

    public static func isArabicText(_ text: String) -> Bool {
        text.unicodeScalars.contains { $0.value >= 0x0600 && $0.value <= 0x06FF }
    }

    public static let allCountries: [CountryEntry] = [
        CountryEntry("مصر", "القاهرة", "Egypt", "Cairo", "EGY", "🇪🇬", ["جمهورية مصر العربية"]),
        CountryEntry("السعودية", "الرياض", "Saudi Arabia", "Riyadh", "SAU", "🇸🇦", ["المملكة العربية السعودية"], ["KSA"]),
        CountryEntry("الإمارات", "أبو ظبي", "United Arab Emirates", "Abu Dhabi", "ARE", "🇦🇪", ["الإمارات العربية المتحدة"], ["UAE", "Emirates"]),
        CountryEntry("الكويت", "الكويت", "Kuwait", "Kuwait City", "KWT", "🇰🇼"),
        CountryEntry("قطر", "الدوحة", "Qatar", "Doha", "QAT", "🇶🇦"),
        CountryEntry("البحرين", "المنامة", "Bahrain", "Manama", "BHR", "🇧🇭"),
        CountryEntry("عمان", "مسقط", "Oman", "Muscat", "OMN", "🇴🇲", ["سلطنة عمان"]),
        CountryEntry("اليمن", "صنعاء", "Yemen", "Sanaa", "YEM", "🇾🇪"),
        CountryEntry("الأردن", "عمان", "Jordan", "Amman", "JOR", "🇯🇴", ["المملكة الأردنية الهاشمية"]),
        CountryEntry("فلسطين", "القدس", "Palestine", "Jerusalem", "PSE", "🇵🇸"),
        CountryEntry("لبنان", "بيروت", "Lebanon", "Beirut", "LBN", "🇱🇧"),
        CountryEntry("سوريا", "دمشق", "Syria", "Damascus", "SYR", "🇸🇾", ["سورية"]),
        CountryEntry("العراق", "بغداد", "Iraq", "Baghdad", "IRQ", "🇮🇶"),
        CountryEntry("المغرب", "الرباط", "Morocco", "Rabat", "MAR", "🇲🇦"),
        CountryEntry("الجزائر", "الجزائر", "Algeria", "Algiers", "DZA", "🇩🇿"),
        CountryEntry("تونس", "تونس", "Tunisia", "Tunis", "TUN", "🇹🇳"),
        CountryEntry("ليبيا", "طرابلس", "Libya", "Tripoli", "LBY", "🇱🇾"),
        CountryEntry("السودان", "الخرطوم", "Sudan", "Khartoum", "SDN", "🇸🇩"),
        CountryEntry("موريتانيا", "نواكشوط", "Mauritania", "Nouakchott", "MRT", "🇲🇷"),
        CountryEntry("الصومال", "مقديشو", "Somalia", "Mogadishu", "SOM", "🇸🇴"),
        CountryEntry("جيبوتي", "جيبوتي", "Djibouti", "Djibouti", "DJI", "🇩🇯"),
        CountryEntry("جزر القمر", "موروني", "Comoros", "Moroni", "COM", "🇰🇲", ["القمر"]),
        CountryEntry("اليابان", "طوكيو", "Japan", "Tokyo", "JPN", "🇯🇵"),
        CountryEntry("الصين", "بكين", "China", "Beijing", "CHN", "🇨🇳"),
        CountryEntry("الهند", "نيودلهي", "India", "New Delhi", "IND", "🇮🇳"),
        CountryEntry("باكستان", "إسلام آباد", "Pakistan", "Islamabad", "PAK", "🇵🇰"),
        CountryEntry("إندونيسيا", "جاكرتا", "Indonesia", "Jakarta", "IDN", "🇮🇩"),
        CountryEntry("ماليزيا", "كوالالمبور", "Malaysia", "Kuala Lumpur", "MYS", "🇲🇾"),
        CountryEntry("تايلاند", "بانكوك", "Thailand", "Bangkok", "THA", "🇹🇭"),
        CountryEntry("فيتنام", "هانوي", "Vietnam", "Hanoi", "VNM", "🇻🇳"),
        CountryEntry("الفلبين", "مانيلا", "Philippines", "Manila", "PHL", "🇵🇭"),
        CountryEntry("كوريا الجنوبية", "سول", "South Korea", "Seoul", "KOR", "🇰🇷", ["كوريا"]),
        CountryEntry("كوريا الشمالية", "بيونغ يانغ", "North Korea", "Pyongyang", "PRK", "🇰🇵"),
        CountryEntry("تركيا", "أنقرة", "Turkey", "Ankara", "TUR", "🇹🇷", ["تركية"], ["Turkiye"]),
        CountryEntry("إيران", "طهران", "Iran", "Tehran", "IRN", "🇮🇷"),
        CountryEntry("أفغانستان", "كابل", "Afghanistan", "Kabul", "AFG", "🇦🇫"),
        CountryEntry("بنغلاديش", "دكا", "Bangladesh", "Dhaka", "BGD", "🇧🇩", ["بنجلاديش"]),
        CountryEntry("سريلانكا", "كولومبو", "Sri Lanka", "Sri Jayawardenepura Kotte", "LKA", "🇱🇰", ["سيريلانكا"]),
        CountryEntry("نيبال", "كاتماندو", "Nepal", "Kathmandu", "NPL", "🇳🇵"),
        CountryEntry("بوتان", "تيمفو", "Bhutan", "Thimphu", "BTN", "🇧🇹"),
        CountryEntry("المالديف", "ماليه", "Maldives", "Male", "MDV", "🇲🇻", ["جزر المالديف"]),
        CountryEntry("ميانمار", "نايبيداو", "Myanmar", "Naypyidaw", "MMR", "🇲🇲", ["بورما"]),
        CountryEntry("كمبوديا", "بنوم بنه", "Cambodia", "Phnom Penh", "KHM", "🇰🇭"),
        CountryEntry("لاوس", "فيينتيان", "Laos", "Vientiane", "LAO", "🇱🇦"),
        CountryEntry("سنغافورة", "سنغافورة", "Singapore", "Singapore", "SGP", "🇸🇬"),
        CountryEntry("بروناي", "بندر سري بكاوان", "Brunei", "Bandar Seri Begawan", "BRN", "🇧🇳"),
        CountryEntry("منغوليا", "أولان باتور", "Mongolia", "Ulaanbaatar", "MNG", "🇲🇳"),
        CountryEntry("كازاخستان", "أستانا", "Kazakhstan", "Astana", "KAZ", "🇰🇿"),
        CountryEntry("أوزبكستان", "طشقند", "Uzbekistan", "Tashkent", "UZB", "🇺🇿"),
        CountryEntry("تركمانستان", "عشق آباد", "Turkmenistan", "Ashgabat", "TKM", "🇹🇲"),
        CountryEntry("طاجيكستان", "دوشنبه", "Tajikistan", "Dushanbe", "TJK", "🇹🇯"),
        CountryEntry("قيرغيزستان", "بشكيك", "Kyrgyzstan", "Bishkek", "KGZ", "🇰🇬", ["قرغيزستان"]),
        CountryEntry("أذربيجان", "باكو", "Azerbaijan", "Baku", "AZE", "🇦🇿"),
        CountryEntry("أرمينيا", "يريفان", "Armenia", "Yerevan", "ARM", "🇦🇲"),
        CountryEntry("جورجيا", "تبليسي", "Georgia", "Tbilisi", "GEO", "🇬🇪"),
        CountryEntry("قبرص", "نيقوسيا", "Cyprus", "Nicosia", "CYP", "🇨🇾"),
        CountryEntry("تيمور الشرقية", "ديلي", "Timor-Leste", "Dili", "TLS", "🇹🇱", ["تيمور"], ["East Timor"]),
        CountryEntry("تايوان", "تايبيه", "Taiwan", "Taipei", "TWN", "🇹🇼"),
        CountryEntry("فرنسا", "باريس", "France", "Paris", "FRA", "🇫🇷"),
        CountryEntry("ألمانيا", "برلين", "Germany", "Berlin", "DEU", "🇩🇪"),
        CountryEntry("إيطاليا", "روما", "Italy", "Rome", "ITA", "🇮🇹"),
        CountryEntry("إسبانيا", "مدريد", "Spain", "Madrid", "ESP", "🇪🇸"),
        CountryEntry("بريطانيا", "لندن", "United Kingdom", "London", "GBR", "🇬🇧", ["المملكة المتحدة", "إنجلترا", "انجلترا"], ["UK", "Britain", "England"]),
        CountryEntry("البرتغال", "لشبونة", "Portugal", "Lisbon", "PRT", "🇵🇹"),
        CountryEntry("هولندا", "أمستردام", "Netherlands", "Amsterdam", "NLD", "🇳🇱", ["الأراضي المنخفضة"], ["Holland"]),
        CountryEntry("بلجيكا", "بروكسل", "Belgium", "Brussels", "BEL", "🇧🇪"),
        CountryEntry("سويسرا", "برن", "Switzerland", "Bern", "CHE", "🇨🇭"),
        CountryEntry("النمسا", "فيينا", "Austria", "Vienna", "AUT", "🇦🇹"),
        CountryEntry("السويد", "ستوكهولم", "Sweden", "Stockholm", "SWE", "🇸🇪"),
        CountryEntry("النرويج", "أوسلو", "Norway", "Oslo", "NOR", "🇳🇴"),
        CountryEntry("الدنمارك", "كوبنهاغن", "Denmark", "Copenhagen", "DNK", "🇩🇰"),
        CountryEntry("فنلندا", "هلسنكي", "Finland", "Helsinki", "FIN", "🇫🇮"),
        CountryEntry("آيسلندا", "ريكيافيك", "Iceland", "Reykjavik", "ISL", "🇮🇸", ["أيسلندا"]),
        CountryEntry("أيرلندا", "دبلن", "Ireland", "Dublin", "IRL", "🇮🇪"),
        CountryEntry("بولندا", "وارسو", "Poland", "Warsaw", "POL", "🇵🇱"),
        CountryEntry("التشيك", "براغ", "Czechia", "Prague", "CZE", "🇨🇿", ["جمهورية التشيك"], ["Czech Republic"]),
        CountryEntry("سلوفاكيا", "براتيسلافا", "Slovakia", "Bratislava", "SVK", "🇸🇰"),
        CountryEntry("المجر", "بودابست", "Hungary", "Budapest", "HUN", "🇭🇺", ["هنغاريا"]),
        CountryEntry("رومانيا", "بوخارست", "Romania", "Bucharest", "ROU", "🇷🇴"),
        CountryEntry("بلغاريا", "صوفيا", "Bulgaria", "Sofia", "BGR", "🇧🇬"),
        CountryEntry("اليونان", "أثينا", "Greece", "Athens", "GRC", "🇬🇷"),
        CountryEntry("روسيا", "موسكو", "Russia", "Moscow", "RUS", "🇷🇺"),
        CountryEntry("أوكرانيا", "كييف", "Ukraine", "Kyiv", "UKR", "🇺🇦"),
        CountryEntry("بيلاروسيا", "مينسك", "Belarus", "Minsk", "BLR", "🇧🇾", ["بيلاروس", "روسيا البيضاء"]),
        CountryEntry("مولدوفا", "كيشيناو", "Moldova", "Chisinau", "MDA", "🇲🇩"),
        CountryEntry("ليتوانيا", "فيلنيوس", "Lithuania", "Vilnius", "LTU", "🇱🇹"),
        CountryEntry("لاتفيا", "ريغا", "Latvia", "Riga", "LVA", "🇱🇻"),
        CountryEntry("إستونيا", "تالين", "Estonia", "Tallinn", "EST", "🇪🇪"),
        CountryEntry("كرواتيا", "زغرب", "Croatia", "Zagreb", "HRV", "🇭🇷"),
        CountryEntry("سلوفينيا", "ليوبليانا", "Slovenia", "Ljubljana", "SVN", "🇸🇮"),
        CountryEntry("صربيا", "بلغراد", "Serbia", "Belgrade", "SRB", "🇷🇸"),
        CountryEntry("البوسنة والهرسك", "سراييفو", "Bosnia and Herzegovina", "Sarajevo", "BIH", "🇧🇦", ["البوسنة"]),
        CountryEntry("الجبل الأسود", "بودغوريتسا", "Montenegro", "Podgorica", "MNE", "🇲🇪", ["مونتينيغرو"]),
        CountryEntry("ألبانيا", "تيرانا", "Albania", "Tirana", "ALB", "🇦🇱"),
        CountryEntry("مقدونيا الشمالية", "إسكوبية", "North Macedonia", "Skopje", "MKD", "🇲🇰", ["مقدونيا"]),
        CountryEntry("كوسوفو", "بريشتينا", "Kosovo", "Pristina", "XKX", "🇽🇰"),
        CountryEntry("لوكسمبورغ", "لوكسمبورغ", "Luxembourg", "Luxembourg", "LUX", "🇱🇺"),
        CountryEntry("موناكو", "موناكو", "Monaco", "Monaco", "MCO", "🇲🇨"),
        CountryEntry("أندورا", "أندورا لا فيلا", "Andorra", "Andorra la Vella", "AND", "🇦🇩"),
        CountryEntry("ليختنشتاين", "فادوز", "Liechtenstein", "Vaduz", "LIE", "🇱🇮"),
        CountryEntry("سان مارينو", "سان مارينو", "San Marino", "San Marino", "SMR", "🇸🇲"),
        CountryEntry("مالطا", "فاليتا", "Malta", "Valletta", "MLT", "🇲🇹"),
        CountryEntry("الفاتيكان", "الفاتيكان", "Vatican City", "Vatican City", "VAT", "🇻🇦"),
        CountryEntry("نيجيريا", "أبوجا", "Nigeria", "Abuja", "NGA", "🇳🇬"),
        CountryEntry("جنوب أفريقيا", "بريتوريا", "South Africa", "Pretoria", "ZAF", "🇿🇦", ["جنوب إفريقيا"]),
        CountryEntry("إثيوبيا", "أديس أبابا", "Ethiopia", "Addis Ababa", "ETH", "🇪🇹", ["أثيوبيا", "الحبشة"]),
        CountryEntry("كينيا", "نيروبي", "Kenya", "Nairobi", "KEN", "🇰🇪"),
        CountryEntry("تنزانيا", "دودوما", "Tanzania", "Dodoma", "TZA", "🇹🇿"),
        CountryEntry("أوغندا", "كمبالا", "Uganda", "Kampala", "UGA", "🇺🇬"),
        CountryEntry("غانا", "أكرا", "Ghana", "Accra", "GHA", "🇬🇭"),
        CountryEntry("السنغال", "داكار", "Senegal", "Dakar", "SEN", "🇸🇳"),
        CountryEntry("الكاميرون", "ياوندي", "Cameroon", "Yaounde", "CMR", "🇨🇲"),
        CountryEntry("ساحل العاج", "ياموسوكرو", "Ivory Coast", "Yamoussoukro", "CIV", "🇨🇮", ["كوت ديفوار"], ["Cote d'Ivoire"]),
        CountryEntry("الكونغو الديمقراطية", "كينشاسا", "DR Congo", "Kinshasa", "COD", "🇨🇩", ["جمهورية الكونغو الديمقراطية", "زائير"]),
        CountryEntry("جمهورية الكونغو", "برازافيل", "Republic of the Congo", "Brazzaville", "COG", "🇨🇬", ["الكونغو"]),
        CountryEntry("أنغولا", "لواندا", "Angola", "Luanda", "AGO", "🇦🇴", ["أنجولا"]),
        CountryEntry("موزمبيق", "مابوتو", "Mozambique", "Maputo", "MOZ", "🇲🇿"),
        CountryEntry("مدغشقر", "أنتاناناريفو", "Madagascar", "Antananarivo", "MDG", "🇲🇬"),
        CountryEntry("مالي", "باماكو", "Mali", "Bamako", "MLI", "🇲🇱"),
        CountryEntry("النيجر", "نيامي", "Niger", "Niamey", "NER", "🇳🇪"),
        CountryEntry("تشاد", "نجامينا", "Chad", "N'Djamena", "TCD", "🇹🇩"),
        CountryEntry("بوركينا فاسو", "واغادوغو", "Burkina Faso", "Ouagadougou", "BFA", "🇧🇫"),
        CountryEntry("زمبابوي", "هراري", "Zimbabwe", "Harare", "ZWE", "🇿🇼", ["زيمبابوي"]),
        CountryEntry("زامبيا", "لوساكا", "Zambia", "Lusaka", "ZMB", "🇿🇲"),
        CountryEntry("ملاوي", "ليلونغوي", "Malawi", "Lilongwe", "MWI", "🇲🇼"),
        CountryEntry("رواندا", "كيغالي", "Rwanda", "Kigali", "RWA", "🇷🇼"),
        CountryEntry("بوروندي", "غيتيغا", "Burundi", "Gitega", "BDI", "🇧🇮"),
        CountryEntry("إريتريا", "أسمرة", "Eritrea", "Asmara", "ERI", "🇪🇷", ["أريتريا"]),
        CountryEntry("جنوب السودان", "جوبا", "South Sudan", "Juba", "SSD", "🇸🇸"),
        CountryEntry("أفريقيا الوسطى", "بانغي", "Central African Republic", "Bangui", "CAF", "🇨🇫", ["جمهورية أفريقيا الوسطى"]),
        CountryEntry("الغابون", "ليبرفيل", "Gabon", "Libreville", "GAB", "🇬🇦", ["الجابون"]),
        CountryEntry("غينيا", "كوناكري", "Guinea", "Conakry", "GIN", "🇬🇳"),
        CountryEntry("غينيا بيساو", "بيساو", "Guinea-Bissau", "Bissau", "GNB", "🇬🇼"),
        CountryEntry("غينيا الاستوائية", "مالابو", "Equatorial Guinea", "Malabo", "GNQ", "🇬🇶"),
        CountryEntry("سيراليون", "فريتاون", "Sierra Leone", "Freetown", "SLE", "🇸🇱"),
        CountryEntry("ليبيريا", "مونروفيا", "Liberia", "Monrovia", "LBR", "🇱🇷"),
        CountryEntry("توغو", "لومي", "Togo", "Lome", "TGO", "🇹🇬", ["توجو"]),
        CountryEntry("بنين", "بورتو نوفو", "Benin", "Porto-Novo", "BEN", "🇧🇯"),
        CountryEntry("غامبيا", "بانجول", "Gambia", "Banjul", "GMB", "🇬🇲"),
        CountryEntry("الرأس الأخضر", "برايا", "Cape Verde", "Praia", "CPV", "🇨🇻", ["كاب فيردي"], ["Cabo Verde"]),
        CountryEntry("ناميبيا", "ويندهوك", "Namibia", "Windhoek", "NAM", "🇳🇦"),
        CountryEntry("بوتسوانا", "غابورون", "Botswana", "Gaborone", "BWA", "🇧🇼"),
        CountryEntry("ليسوتو", "ماسيرو", "Lesotho", "Maseru", "LSO", "🇱🇸"),
        CountryEntry("إسواتيني", "مبابان", "Eswatini", "Mbabane", "SWZ", "🇸🇿", ["سوازيلاند"]),
        CountryEntry("موريشيوس", "بورت لويس", "Mauritius", "Port Louis", "MUS", "🇲🇺"),
        CountryEntry("سيشل", "فيكتوريا", "Seychelles", "Victoria", "SYC", "🇸🇨"),
        CountryEntry("ساو تومي وبرينسيبي", "ساو تومي", "Sao Tome and Principe", "Sao Tome", "STP", "🇸🇹"),
        CountryEntry("أمريكا", "واشنطن", "United States", "Washington, D.C.", "USA", "🇺🇸", ["الولايات المتحدة", "الولايات المتحدة الأمريكية"], ["America", "US"]),
        CountryEntry("كندا", "أوتاوا", "Canada", "Ottawa", "CAN", "🇨🇦"),
        CountryEntry("المكسيك", "مكسيكو سيتي", "Mexico", "Mexico City", "MEX", "🇲🇽"),
        CountryEntry("كوبا", "هافانا", "Cuba", "Havana", "CUB", "🇨🇺"),
        CountryEntry("جامايكا", "كينغستون", "Jamaica", "Kingston", "JAM", "🇯🇲"),
        CountryEntry("هايتي", "بورت أو برنس", "Haiti", "Port-au-Prince", "HTI", "🇭🇹"),
        CountryEntry("جمهورية الدومينيكان", "سانتو دومينغو", "Dominican Republic", "Santo Domingo", "DOM", "🇩🇴", ["الدومينيكان"]),
        CountryEntry("غواتيمالا", "غواتيمالا", "Guatemala", "Guatemala City", "GTM", "🇬🇹"),
        CountryEntry("هندوراس", "تيغوسيغالبا", "Honduras", "Tegucigalpa", "HND", "🇭🇳"),
        CountryEntry("السلفادور", "سان سلفادور", "El Salvador", "San Salvador", "SLV", "🇸🇻"),
        CountryEntry("نيكاراغوا", "ماناغوا", "Nicaragua", "Managua", "NIC", "🇳🇮"),
        CountryEntry("كوستاريكا", "سان خوسيه", "Costa Rica", "San Jose", "CRI", "🇨🇷"),
        CountryEntry("بنما", "بنما", "Panama", "Panama City", "PAN", "🇵🇦"),
        CountryEntry("بليز", "بلموبان", "Belize", "Belmopan", "BLZ", "🇧🇿"),
        CountryEntry("جزر البهاما", "ناساو", "Bahamas", "Nassau", "BHS", "🇧🇸", ["البهاما"]),
        CountryEntry("باربادوس", "بريدجتاون", "Barbados", "Bridgetown", "BRB", "🇧🇧"),
        CountryEntry("ترينيداد وتوباغو", "بورت أوف سبين", "Trinidad and Tobago", "Port of Spain", "TTO", "🇹🇹"),
        CountryEntry("دومينيكا", "روسو", "Dominica", "Roseau", "DMA", "🇩🇲"),
        CountryEntry("غرينادا", "سانت جورجز", "Grenada", "St. George's", "GRD", "🇬🇩"),
        CountryEntry("سانت لوسيا", "كاستريس", "Saint Lucia", "Castries", "LCA", "🇱🇨"),
        CountryEntry("سانت كيتس ونيفيس", "باستير", "Saint Kitts and Nevis", "Basseterre", "KNA", "🇰🇳"),
        CountryEntry("سانت فنسنت والغرينادين", "كينغستاون", "Saint Vincent and the Grenadines", "Kingstown", "VCT", "🇻🇨"),
        CountryEntry("أنتيغوا وباربودا", "سانت جونز", "Antigua and Barbuda", "St. John's", "ATG", "🇦🇬"),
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
    ]

    private struct IndexedEntry {
        let country: CountryEntry
        let primaryArKeys: [String]
        let aliasArKeys: [String]
        let primaryEnKeys: [String]
        let aliasEnKeys: [String]
    }

    private static let indexed: [IndexedEntry] = {
        allCountries.map { entry in
            let pAr = buildArabicVariants(entry.nameAr)
            let aAr = Array(Set(entry.aliasesAr.flatMap { buildArabicVariants($0) }))
            let pEn = [normalizeEnglish(entry.nameEn)]
            let aEn = Array(Set(entry.aliasesEn.map { normalizeEnglish($0) } + [entry.iso3.lowercased()]))
            return IndexedEntry(country: entry, primaryArKeys: pAr, aliasArKeys: aAr, primaryEnKeys: pEn, aliasEnKeys: aEn)
        }
    }()

    private static func buildArabicVariants(_ name: String) -> [String] {
        let norm = normalizeArabic(name)
        var result = [norm]
        if norm.hasPrefix("ال") && norm.count > 3 {
            result.append(String(norm.dropFirst(2)))
        }
        return Array(Set(result))
    }

    public static func search(_ rawQuery: String) -> [CountryMatch] {
        let trimmed = rawQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return [] }

        let isEnglish = !isArabicText(trimmed)
        let normAr = normalizeArabic(trimmed)
        let normEn = normalizeEnglish(trimmed)

        var results: [CountryMatch] = []
        for item in indexed {
            var bestScore = 0
            if !isEnglish {
                for key in item.primaryArKeys {
                    bestScore = max(bestScore, scoreKey(normAr, key: key, isPrimary: true))
                }
                for key in item.aliasArKeys {
                    bestScore = max(bestScore, scoreKey(normAr, key: key, isPrimary: false))
                }
            } else {
                for key in item.primaryEnKeys {
                    bestScore = max(bestScore, scoreKey(normEn, key: key, isPrimary: true))
                }
                for key in item.aliasEnKeys {
                    bestScore = max(bestScore, scoreKey(normEn, key: key, isPrimary: false))
                }
            }
            if bestScore > 0 {
                results.append(CountryMatch(country: item.country, isEnglishQuery: isEnglish, score: bestScore))
            }
        }

        return results.sorted { lhs, rhs in
            if lhs.score != rhs.score { return lhs.score > rhs.score }
            let lLen = lhs.isEnglishQuery ? lhs.country.nameEn.count : lhs.country.nameAr.count
            let rLen = rhs.isEnglishQuery ? rhs.country.nameEn.count : rhs.country.nameAr.count
            return lLen < rLen
        }
    }

    public static func findByVoiceQuery(_ spokenText: String) -> CountryMatch? {
        let cleaned = spokenText
            .replacingOccurrences(of: "عاصمة", with: "")
            .replacingOccurrences(of: "عاصمه", with: "")
            .replacingOccurrences(of: "دولة", with: "")
            .replacingOccurrences(of: "دوله", with: "")
            .replacingOccurrences(of: "capital of", with: "", options: .caseInsensitive)
            .trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleaned.isEmpty else { return nil }
        return search(cleaned).first
    }

    private static func scoreKey(_ query: String, key: String, isPrimary: Bool) -> Int {
        guard !query.isEmpty && !key.isEmpty else { return 0 }
        let bonus = isPrimary ? 50 : 0
        if key == query { return 1000 + bonus }
        if key.hasPrefix(query) { return 600 + bonus + min(query.count * 10, 100) }
        if query.count >= 3 && key.contains(query) { return 200 + bonus }
        return 0
    }

    private static let flagToCountry: [String: CountryEntry] = {
        var map: [String: CountryEntry] = [:]
        for c in allCountries { map[c.flag] = c }
        return map
    }()

    public static func findByFlagEmoji(_ flag: String) -> CountryEntry? {
        flagToCountry[flag.trimmingCharacters(in: .whitespacesAndNewlines)]
    }

    public static func extractFlagEmojis(_ text: String) -> [String] {
        let scalars = Array(text.unicodeScalars)
        var flags: [String] = []
        var i = 0
        while i + 1 < scalars.count {
            let a = scalars[i].value
            let b = scalars[i + 1].value
            if (0x1F1E6...0x1F1FF).contains(a) && (0x1F1E6...0x1F1FF).contains(b) {
                flags.append(String(scalars[i]) + String(scalars[i + 1]))
                i += 2
            } else {
                i += 1
            }
        }
        return flags
    }

    public static func formatFlagsSplitAndSolid(
        _ input: String,
        wordSpacingMode: WordSpacingMode = .singleSpace
    ) -> FlagFormatResult? {
        let flags = extractFlagEmojis(input)
        let matched: [CountryEntry]
        if !flags.isEmpty {
            matched = flags.compactMap { findByFlagEmoji($0) }
        } else {
            matched = input.split(whereSeparator: { $0.isWhitespace }).compactMap { tok in
                let normTok = normalizeArabic(String(tok))
                return allCountries.first { entry in
                    normalizeArabic(entry.nameAr) == normTok ||
                        entry.aliasesAr.contains { normalizeArabic($0) == normTok }
                }
            }
        }
        guard !matched.isEmpty else { return nil }
        let firstSplit = TextSplitter.splitText(matched[0].nameAr, wordSpacingMode: wordSpacingMode)
        if matched.count == 1 {
            return FlagFormatResult(countries: matched, formattedText: firstSplit)
        }
        let restSolid = matched.dropFirst().map { $0.nameAr }.joined(separator: " ")
        let sep = wordSpacingMode == .doubleSpace ? "  " : " "
        return FlagFormatResult(countries: matched, formattedText: "\(firstSplit)\(sep)\(restSolid)")
    }
}
