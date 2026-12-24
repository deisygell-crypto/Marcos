package com.example.sm27.data

import com.example.sm27.model.LeagueDef
import com.example.sm27.model.LeagueRegion
import com.example.sm27.model.PlayerPosition

data class ClubSeed(
    val id: String,
    val nameAr: String,
    val shortCode: String,
    val leagueId: String,
    val countryCode: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val budgetM: Float,
    val rep: Int,
    val stadiumAr: String,
    val baseOvr: Int,
    val stars: List<StarSeed> = emptyList()
)

data class StarSeed(
    val name: String,
    val num: Int,
    val pos: PlayerPosition,
    val age: Int,
    val ovr: Int,
    val countryCode: String? = null
)

data class NationalSeed(
    val id: String,
    val nameAr: String,
    val shortCode: String,
    val countryCode: String,
    val regionLabelAr: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val rating: Int,
    val stars: List<StarSeed>
)

object WorldCatalog {

    val leagues: List<LeagueDef> = listOf(
        // Big 5 - Tier 1
        LeagueDef("epl", "الدوري الإنجليزي الممتاز", "إنجلترا", "ENG", 1, LeagueRegion.TOP5_T1, 0xFF38BDF8),
        LeagueDef("laliga", "الدوري الإسباني", "إسبانيا", "ESP", 1, LeagueRegion.TOP5_T1, 0xFFF5C542),
        LeagueDef("seriea", "الدوري الإيطالي", "إيطاليا", "ITA", 1, LeagueRegion.TOP5_T1, 0xFF10E88A),
        LeagueDef("bundesliga", "الدوري الألماني", "ألمانيا", "GER", 1, LeagueRegion.TOP5_T1, 0xFFEF4444),
        LeagueDef("ligue1", "الدوري الفرنسي", "فرنسا", "FRA", 1, LeagueRegion.TOP5_T1, 0xFF60A5FA),

        // Big 5 - Tier 2
        LeagueDef("eng2", "تشامبيونشيب الإنجليزي (د2)", "إنجلترا", "ENG", 2, LeagueRegion.TOP5_T2, 0xFF0EA5E9),
        LeagueDef("esp2", "سيغوندا الإسباني (د2)", "إسبانيا", "ESP", 2, LeagueRegion.TOP5_T2, 0xFFFBBF24),
        LeagueDef("ita2", "سيري بي الإيطالي (د2)", "إيطاليا", "ITA", 2, LeagueRegion.TOP5_T2, 0xFF34D399),
        LeagueDef("ger2", "بوندسليغا 2 الألماني (د2)", "ألمانيا", "GER", 2, LeagueRegion.TOP5_T2, 0xFFF87171),
        LeagueDef("fra2", "ليغ 2 الفرنسي (د2)", "فرنسا", "FRA", 2, LeagueRegion.TOP5_T2, 0xFF818CF8),

        // Arab & Turkish Leagues (Tier 1 & Tier 2)
        LeagueDef("iq", "دوري نجوم العراق", "العراق", "IRQ", 1, LeagueRegion.ARAB, 0xFF10B981),
        LeagueDef("iq2", "دوري الدرجة الأولى العراقي (د2)", "العراق", "IRQ", 2, LeagueRegion.ARAB, 0xFF059669),
        LeagueDef("eg", "الدوري المصري الممتاز", "مصر", "EGY", 1, LeagueRegion.ARAB, 0xFFE11D48),
        LeagueDef("eg2", "دوري المحترفين المصري (د2)", "مصر", "EGY", 2, LeagueRegion.ARAB, 0xFFBE123C),
        LeagueDef("sa", "دوري روشن السعودي", "السعودية", "KSA", 1, LeagueRegion.ARAB, 0xFF22C55E),
        LeagueDef("sa2", "دوري يلو السعودي (د2)", "السعودية", "KSA", 2, LeagueRegion.ARAB, 0xFF16A34A),
        LeagueDef("tr", "الدوري التركي الممتاز", "تركيا", "TUR", 1, LeagueRegion.ARAB, 0xFFF43F5E),
        LeagueDef("tr2", "الدوري التركي (د2)", "تركيا", "TUR", 2, LeagueRegion.ARAB, 0xFFE11D48),

        // Additional European UEFA Leagues (Tier 1 & Tier 2)
        LeagueDef("pt", "الدوري البرتغالي الممتاز", "البرتغال", "POR", 1, LeagueRegion.EUROPE_EXTRA, 0xFF14B8A6),
        LeagueDef("pt2", "الدوري البرتغالي (د2)", "البرتغال", "POR", 2, LeagueRegion.EUROPE_EXTRA, 0xFF0D9488),
        LeagueDef("nl", "الدوري الهولندي الممتاز", "هولندا", "NED", 1, LeagueRegion.EUROPE_EXTRA, 0xFFFB923C),
        LeagueDef("nl2", "الدوري الهولندي (د2)", "هولندا", "NED", 2, LeagueRegion.EUROPE_EXTRA, 0xFFF97316)
    )

    fun leagueById(id: String): LeagueDef = leagues.firstOrNull { it.id == id } ?: leagues.first()

    val countryNameAr = mapOf(
        "ENG" to "إنجلترا", "ESP" to "إسبانيا", "ITA" to "إيطاليا", "GER" to "ألمانيا",
        "FRA" to "فرنسا", "IRQ" to "العراق", "EGY" to "مصر", "KSA" to "السعودية",
        "TUR" to "تركيا", "POR" to "البرتغال", "NED" to "هولندا", "BRA" to "البرازيل",
        "ARG" to "الأرجنتين", "MAR" to "المغرب", "ALG" to "الجزائر", "JOR" to "الأردن",
        "TUN" to "تونس", "SYR" to "سوريا", "PLE" to "فلسطين", "NOR" to "النرويج",
        "SWE" to "السويد", "DEN" to "الدنمارك", "FIN" to "فنلندا", "ISL" to "آيسلندا",
        "POL" to "بولندا", "CZE" to "التشيك", "SVK" to "سلوفاكيا", "SVN" to "سلوفينيا",
        "HUN" to "المجر", "CRO" to "كرواتيا", "SRB" to "صربيا", "BIH" to "البوسنة",
        "UKR" to "أوكرانيا", "RUS" to "روسيا", "GEO" to "جورجيا", "ARM" to "أرمينيا",
        "GRE" to "اليونان", "KOS" to "كوسوفو", "BEL" to "بلجيكا", "SUI" to "سويسرا",
        "AUT" to "النمسا", "SCO" to "إسكتلندا", "WAL" to "ويلز", "NIR" to "إيرلندا الشمالية",
        "URU" to "أوروغواي", "COL" to "كولومبيا", "ECU" to "الإكوادور", "MEX" to "المكسيك",
        "USA" to "أمريكا", "CAN" to "كندا", "JAM" to "جامايكا", "NZL" to "نيوزيلندا",
        "JPN" to "اليابان", "KOR" to "كوريا الجنوبية", "NGA" to "نيجيريا", "SEN" to "السنغال",
        "CMR" to "الكاميرون", "CIV" to "ساحل العاج", "GHA" to "غانا", "MLI" to "مالي",
        "GUI" to "غينيا", "GAM" to "غامبيا", "BFA" to "بوركينا فاسو", "COD" to "الكونغو",
        "GAB" to "الغابون"
    )

    private fun s(name: String, num: Int, pos: PlayerPosition, age: Int, ovr: Int, cc: String? = null) =
        StarSeed(name, num, pos, age, ovr, cc)

    /**
     * Full 2026/27 Offline World Database:
     * 22 real leagues, 406 real clubs with authentic colors/stadiums, merged with
     * curated real-world player rosters (zero cross-club player duplication).
     */
    val clubs: List<ClubSeed> by lazy {
        val raw = big5Tier1Clubs + big5Tier2Clubs + arabTurkeyClubs + euroExtraClubs
        val curatedMap = realPlayersBig5T1 + realPlayersArabEuroAndT2
        val seenNames = HashSet<String>(1024)

        raw.distinctBy { it.id }.map { seed ->
            val preferred = curatedMap[seed.id]
            val merged = (if (!preferred.isNullOrEmpty()) preferred else seed.stars)
                .filter { star -> seenNames.add(star.name) }
            val uniqueNums = HashSet<Int>()
            val cleaned = merged.map { star ->
                var num = star.num
                while (!uniqueNums.add(num)) {
                    num = if (num >= 99) 2 else num + 1
                }
                if (num == star.num) star else star.copy(num = num)
            }
            seed.copy(stars = cleaned)
        }
    }

    val nationalSeeds: List<NationalSeed> = listOf(
        NationalSeed("nat_irq", "منتخب العراق", "IRQ", "IRQ", "آسيا / العرب", 0xFF009B4D, 0xFFFFFFFF, 79, listOf(
            s("أيمن حسين", 9, PlayerPosition.ST, 30, 81, "IRQ"),
            s("علي جاسم", 7, PlayerPosition.LW, 22, 82, "IRQ"),
            s("زيدان إقبال", 14, PlayerPosition.CM, 23, 79, "IRQ"),
            s("إبراهيم بايش", 8, PlayerPosition.CM, 26, 80, "IRQ"),
            s("جلال حسن", 12, PlayerPosition.GK, 35, 78, "IRQ"),
            s("أمير العماري", 16, PlayerPosition.CM, 29, 78, "IRQ"),
            s("مهند علي ميمي", 10, PlayerPosition.ST, 26, 79, "IRQ"),
            s("سعد ناطق", 2, PlayerPosition.CB, 32, 76, "IRQ")
        )),
        NationalSeed("nat_egy", "منتخب مصر", "EGY", "EGY", "أفريقيا / العرب", 0xFFCE1126, 0xFFF5C542, 83, listOf(
            s("محمد صلاح", 10, PlayerPosition.RW, 34, 89, "EGY"),
            s("عمر مرموش", 7, PlayerPosition.ST, 27, 86, "EGY"),
            s("إمام عاشور", 8, PlayerPosition.CM, 28, 82, "EGY"),
            s("أحمد سيد زيزو", 25, PlayerPosition.RW, 30, 83, "EGY"),
            s("محمد الشناوي", 1, PlayerPosition.GK, 37, 81, "EGY"),
            s("مصطفى محمد", 19, PlayerPosition.ST, 28, 79, "EGY"),
            s("أحمد فتوح", 13, PlayerPosition.LB, 28, 79, "EGY")
        )),
        NationalSeed("nat_ksa", "منتخب السعودية", "KSA", "KSA", "آسيا / العرب", 0xFF006C35, 0xFFFFFFFF, 79, listOf(
            s("سالم الدوسري", 10, PlayerPosition.LW, 34, 83, "KSA"),
            s("فراس البريكان", 9, PlayerPosition.ST, 26, 78, "KSA"),
            s("سعود عبد الحميد", 12, PlayerPosition.RB, 27, 79, "KSA"),
            s("محمد كنو", 28, PlayerPosition.CM, 31, 77, "KSA")
        )),
        NationalSeed("nat_mar", "منتخب المغرب", "MAR", "MAR", "أفريقيا / العرب", 0xFFC1272D, 0xFF006233, 85, listOf(
            s("أشرف حكيمي", 2, PlayerPosition.RB, 27, 89, "MAR"),
            s("ياسين بونو", 1, PlayerPosition.GK, 35, 86, "MAR"),
            s("براهيم دياز", 10, PlayerPosition.AM, 27, 84, "MAR"),
            s("يوسف النصيري", 19, PlayerPosition.ST, 29, 82, "MAR"),
            s("نصير مزراوي", 3, PlayerPosition.RB, 28, 82, "MAR"),
            s("إلياس بن صغير", 7, PlayerPosition.AM, 21, 80, "MAR")
        )),
        NationalSeed("nat_alg", "منتخب الجزائر", "ALG", "ALG", "أفريقيا / العرب", 0xFF006633, 0xFFFFFFFF, 81, listOf(
            s("رياض محرز", 7, PlayerPosition.RW, 35, 84, "ALG"),
            s("إسماعيل بن ناصر", 22, PlayerPosition.DM, 29, 82, "ALG"),
            s("حسام عوار", 8, PlayerPosition.CM, 28, 82, "ALG"),
            s("ريان آيت نوري", 3, PlayerPosition.LB, 25, 81, "ALG"),
            s("أمين غويري", 9, PlayerPosition.ST, 26, 80, "ALG")
        )),
        NationalSeed("nat_jor", "منتخب الأردن", "JOR", "JOR", "آسيا / العرب", 0xFFCE1126, 0xFF007A3D, 76, listOf(
            s("موسى التعمري", 10, PlayerPosition.RW, 29, 81, "JOR"),
            s("يزن النعيمات", 11, PlayerPosition.ST, 27, 78, "JOR"),
            s("يزن العرب", 5, PlayerPosition.CB, 30, 75, "JOR")
        )),
        NationalSeed("nat_fra", "منتخب فرنسا", "FRA", "FRA", "أوروبا", 0xFF002395, 0xFFED2939, 90, listOf(
            s("كيليان مبابي", 10, PlayerPosition.ST, 27, 93, "FRA"),
            s("عثمان ديمبيلي", 11, PlayerPosition.RW, 29, 89, "FRA"),
            s("ويليام ساليبا", 17, PlayerPosition.CB, 25, 88, "FRA"),
            s("مايك مانيان", 16, PlayerPosition.GK, 31, 87, "FRA"),
            s("أوريلين تشواميني", 8, PlayerPosition.DM, 26, 86, "FRA"),
            s("جول كوندي", 5, PlayerPosition.RB, 27, 86, "FRA")
        )),
        NationalSeed("nat_esp", "منتخب إسبانيا", "ESP", "ESP", "أوروبا", 0xFFAA151B, 0xFFF1BF00, 90, listOf(
            s("لامين يامال", 19, PlayerPosition.RW, 19, 90, "ESP"),
            s("بيدري", 20, PlayerPosition.CM, 23, 89, "ESP"),
            s("رودري", 16, PlayerPosition.DM, 30, 91, "ESP"),
            s("نيكو ويليامز", 17, PlayerPosition.LW, 24, 86, "ESP"),
            s("داني أولمو", 10, PlayerPosition.AM, 28, 86, "ESP"),
            s("دافيد رايا", 1, PlayerPosition.GK, 30, 86, "ESP")
        )),
        NationalSeed("nat_eng", "منتخب إنجلترا", "ENG", "ENG", "أوروبا", 0xFFFFFFFF, 0xFFCE1124, 89, listOf(
            s("جود بيلينغهام", 10, PlayerPosition.AM, 23, 91, "ENG"),
            s("بوكايو ساكا", 7, PlayerPosition.RW, 24, 90, "ENG"),
            s("هاري كين", 9, PlayerPosition.ST, 33, 90, "ENG"),
            s("ديكلان رايس", 4, PlayerPosition.DM, 27, 89, "ENG"),
            s("كول بالمر", 20, PlayerPosition.AM, 24, 89, "ENG"),
            s("فيل فودين", 11, PlayerPosition.AM, 26, 89, "ENG")
        )),
        NationalSeed("nat_arg", "منتخب الأرجنتين", "ARG", "ARG", "أمريكا الجنوبية", 0xFF74ACDF, 0xFFFFFFFF, 90, listOf(
            s("لاوتارو مارتينيز", 22, PlayerPosition.ST, 28, 89, "ARG"),
            s("خوليان ألفاريز", 9, PlayerPosition.ST, 26, 88, "ARG"),
            s("أليكسيس ماك أليستر", 20, PlayerPosition.CM, 27, 87, "ARG"),
            s("إنزو فرنانديز", 24, PlayerPosition.CM, 25, 86, "ARG"),
            s("إيميليانو مارتينيز", 23, PlayerPosition.GK, 33, 86, "ARG")
        )),
        NationalSeed("nat_bra", "منتخب البرازيل", "BRA", "BRA", "أمريكا الجنوبية", 0xFFFFDF00, 0xFF009C3B, 88, listOf(
            s("فينيسيوس جونيور", 7, PlayerPosition.LW, 26, 91, "BRA"),
            s("رافينيا", 11, PlayerPosition.RW, 29, 88, "BRA"),
            s("أليسون بيكر", 1, PlayerPosition.GK, 33, 88, "BRA"),
            s("غابرييل ماغالهايس", 4, PlayerPosition.CB, 28, 87, "BRA"),
            s("برونو غيماريش", 5, PlayerPosition.DM, 28, 87, "BRA")
        )),
        NationalSeed("nat_ger", "منتخب ألمانيا", "GER", "GER", "أوروبا", 0xFFFFFFFF, 0xFF000000, 88, listOf(
            s("جمال موسيالا", 10, PlayerPosition.AM, 23, 91, "GER"),
            s("فلوريان فيرتز", 17, PlayerPosition.AM, 23, 90, "GER"),
            s("جوشوا كيميش", 6, PlayerPosition.DM, 31, 88, "GER"),
            s("أنطونيو روديغر", 2, PlayerPosition.CB, 33, 86, "GER")
        )),
        NationalSeed("nat_por", "منتخب البرتغال", "POR", "POR", "أوروبا", 0xFFDA291C, 0xFF006600, 88, listOf(
            s("كريستيانو رونالدو", 7, PlayerPosition.ST, 41, 87, "POR"),
            s("برناردو سيلفا", 10, PlayerPosition.CM, 31, 87, "POR"),
            s("برونو فرنانديز", 8, PlayerPosition.AM, 31, 87, "POR"),
            s("روبن دياز", 4, PlayerPosition.CB, 29, 88, "POR"),
            s("فيتينيا", 23, PlayerPosition.CM, 26, 88, "POR"),
            s("رافائيل لياو", 17, PlayerPosition.LW, 27, 87, "POR")
        )),
        NationalSeed("nat_ita", "منتخب إيطاليا", "ITA", "ITA", "أوروبا", 0xFF0066CC, 0xFFFFFFFF, 85, listOf(
            s("نيكولو باريلا", 18, PlayerPosition.CM, 29, 88, "ITA"),
            s("جانلويجي دوناروما", 1, PlayerPosition.GK, 27, 88, "ITA"),
            s("أليساندرو باستوني", 23, PlayerPosition.CB, 27, 88, "ITA"),
            s("فيديريكو ديماركو", 3, PlayerPosition.LB, 28, 86, "ITA")
        )),
        NationalSeed("nat_tur", "منتخب تركيا", "TUR", "TUR", "أوروبا", 0xFFE30A17, 0xFFFFFFFF, 83, listOf(
            s("هاكان تشالهان أوغلو", 10, PlayerPosition.DM, 32, 87, "TUR"),
            s("كينان ييلدز", 19, PlayerPosition.AM, 21, 84, "TUR"),
            s("أردا غولر", 8, PlayerPosition.AM, 21, 83, "TUR")
        )),
        NationalSeed("nat_ned", "منتخب هولندا", "NED", "NED", "أوروبا", 0xFFFF6600, 0xFFFFFFFF, 86, listOf(
            s("فيرجيل فان دايك", 4, PlayerPosition.CB, 35, 88, "NED"),
            s("تشافي سيمونز", 7, PlayerPosition.AM, 23, 86, "NED"),
            s("فرينكي دي يونغ", 21, PlayerPosition.CM, 29, 86, "NED"),
            s("تيجاني رايندرز", 14, PlayerPosition.CM, 27, 86, "NED")
        ))
    )

    val firstNamesByCode = mapOf(
        "IRQ" to listOf("حسين", "علي", "مصطفى", "أحمد", "محمد", "أمير", "كرار", "سجاد", "حسن", "ياسر", "منتظر", "زيد", "بشار", "عمار", "سامر", "رسول"),
        "EGY" to listOf("محمد", "أحمد", "كريم", "عمر", "يوسف", "مصطفى", "طارق", "محمود", "خالد", "زياد", "إسلام", "رامي", "أكرم", "مروان", "ناصر", "حسام"),
        "KSA" to listOf("سالم", "فهد", "محمد", "سلطان", "سعود", "فيصل", "عبدالله", "ناصر", "خالد", "تركي", "نواف", "ماجد", "ياسر", "متعب", "أيمن", "سلمان"),
        "MAR" to listOf("أشرف", "يوسف", "بلال", "سفيان", "عزالدين", "نائل", "إلياس", "أمين", "وليد", "رشيد", "زكريا", "حمزة"),
        "ALG" to listOf("رياض", "أمين", "رامي", "نبيل", "ياسين", "آدم", "سفيان", "إسلام", "هشام", "بغداد", "فارس", "محمد"),
        "JOR" to listOf("موسى", "يزن", "علي", "محمد", "طارق", "إحسان", "نور", "أنس", "بهاء", "محمود", "سليم", "رجائي"),
        "TUR" to listOf("كرم", "أردا", "يوسف", "باريش", "إسماعيل", "هاكان", "أورهان", "ميرت", "تشاغلا", "سميح", "أوكان", "عمر"),
        "ENG" to listOf("جود", "هاري", "جاك", "أولي", "بن", "لوك", "ماسون", "رييس", "توم", "كالوم", "أليكس", "إيثان", "ليام", "سام", "أوين", "جيمس"),
        "ESP" to listOf("داني", "بابلو", "خافي", "ألفارو", "مارك", "فيرمين", "ميغيل", "روبن", "كارلوس", "باو", "أليكس", "إيغور", "سيرجيو", "أندريس"),
        "ITA" to listOf("لورينزو", "فيديريكو", "ماتيو", "ماركو", "دافيدي", "ساندرو", "راؤول", "سيموني", "فرانشيسكو", "لوكا", "نيكولو", "أليساندرو"),
        "GER" to listOf("ليون", "تيم", "كاي", "لوكا", "نيكو", "يوليان", "فلوريان", "يوناس", "ماكسيميليان", "سيرج", "توماس", "فابيان"),
        "FRA" to listOf("أوليفييه", "لوكاس", "ثيو", "وارن", "إنزو", "يوسف", "إبراهيم", "أدريان", "جول", "راندال", "بنجامين", "أنتوني"),
        "POR" to listOf("جواو", "دييغو", "بيدرو", "غونسالو", "تياغو", "رافائيل", "نونو", "روبن", "فابيو", "فرانشيسكو", "برونو", "أندريه"),
        "NED" to listOf("كودي", "فرينكي", "ماتياس", "ستيفن", "تيم", "دونيل", "ريان", "كوينتن", "بريان", "مارك", "جوريل", "كينيث"),
        "BRA" to listOf("غابرييل", "لوكاس", "برونو", "ماثيوس", "رافائيل", "رودريغو", "إندريك", "فابيو", "فينيسيوس", "كايو", "أرتور"),
        "ARG" to listOf("إنزو", "جوليان", "لياندرو", "ناهويل", "نيكولاس", "فالنتين", "ماتيو", "كريستيان", "توماس", "تياغو", "فرانكو")
    )

    val lastNamesByCode = mapOf(
        "IRQ" to listOf("الكعبي", "العزاوي", "الجبوري", "الساعدي", "الدليمي", "التميمي", "الشمري", "الحمداني", "العاني", "الخفاجي", "الموسوي", "الزبيدي", "العبيدي", "السعدون"),
        "EGY" to listOf("السعيد", "الشافعي", "منصور", "السيد", "عبدالعال", "فتحي", "حمدي", "عاشور", "صلاح", "رمضان", "مرسي", "جابر", "توفيق", "الشناوي"),
        "KSA" to listOf("القحطاني", "العتيبي", "الشمري", "الزهراني", "الحربي", "الغامدي", "المطيري", "الشهري", "الدوسري", "البريكان", "السالمي", "العنزي", "الشهراني", "الفهيد"),
        "MAR" to listOf("الزروالي", "العلمي", "الإدريسي", "الناصري", "المرابط", "أكرد", "أوناحي", "الخنوس", "صايباري", "بوقرة", "العبادي"),
        "ALG" to listOf("بلايلي", "عمورة", "غويري", "آيت نوري", "ماندي", "عطال", "بن رحمة", "زروقي", "قديورة", "بوداوي", "حجام"),
        "JOR" to listOf("حداد", "العرب", "الروابدة", "السميري", "المرضي", "الرشيد", "أبو ليلى", "علوان", "الحسين", "التعمري"),
        "TUR" to listOf("أكتورك أوغلو", "أيدين", "يلماز", "شاهين", "ديمير", "أوزتورك", "تشاليك", "قوجا", "كايا", "كيلتش", "تورغوت", "أرسلان"),
        "ENG" to listOf("سميث", "براون", "تيرنر", "فوستر", "جوردون", "وايت", "ووكر", "ستونز", "شو", "واتكينز", "بوون", "هيوز", "تايلور", "إيفانز"),
        "ESP" to listOf("لوبيز", "غارسيا", "توريس", "رودريغيز", "مارتينيز", "بيريز", "أولمو", "كوكورييا", "بالدي", "غونزاليس", "رويز", "نافاس"),
        "ITA" to listOf("روسّي", "بيانكي", "فراتيسي", "تونالي", "تشييزا", "سكاماكا", "كالافيوري", "ديماركو", "أتشيربي", "بيلوتّي", "كولومبو"),
        "GER" to listOf("مولر", "شلوتربيك", "فاغنر", "باور", "هافرتز", "غوريتسكا", "بافلوفيتش", "تاه", "براندت", "شنايدر", "كرامر"),
        "FRA" to listOf("كامافينغا", "تشواميني", "كوناتي", "بايار", "أوباميكانو", "كوندي", "ثورام", "هيرنانديز", "دوبوا", "لوران", "غوميز"),
        "POR" to listOf("سيلفا", "فيريرا", "مينديز", "كوستا", "فيليكس", "كانسيلو", "نيفيس", "دالوت", "مارتينز", "سانتوس", "أوليفيرا"),
        "NED" to listOf("دي ليخت", "غاكبو", "دي يونغ", "دومفريس", "آكي", "رايندرز", "غرافنبيرخ", "بروبي", "كووبماينرز", "فيرمان", "فان ديك"),
        "BRA" to listOf("سيلفا", "سانتوس", "أوليفيرا", "كوستا", "غيماريش", "باكيتا", "ماركينيوس", "ماغالهايس", "فريرا", "بيريرا"),
        "ARG" to listOf("فرنانديز", "غونزاليس", "روسي", "روميرو", "أوتاميندي", "مولينا", "دي باول", "بالاسيوس", "أكونيا", "سيميوني")
    )
}
