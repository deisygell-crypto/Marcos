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

        // Arab & Turkish Leagues
        LeagueDef("iq", "دوري نجوم العراق", "العراق", "IRQ", 1, LeagueRegion.ARAB, 0xFF10B981),
        LeagueDef("eg", "الدوري المصري الممتاز", "مصر", "EGY", 1, LeagueRegion.ARAB, 0xFFE11D48),
        LeagueDef("sa", "دوري روشن السعودي", "السعودية", "KSA", 1, LeagueRegion.ARAB, 0xFF22C55E),
        LeagueDef("tr", "الدوري التركي الممتاز", "تركيا", "TUR", 1, LeagueRegion.ARAB, 0xFFF43F5E),

        // Additional European UEFA Leagues
        LeagueDef("pt", "الدوري البرتغالي الممتاز", "البرتغال", "POR", 1, LeagueRegion.EUROPE_EXTRA, 0xFF14B8A6),
        LeagueDef("nl", "الدوري الهولندي الممتاز", "هولندا", "NED", 1, LeagueRegion.EUROPE_EXTRA, 0xFFFB923C)
    )

    fun leagueById(id: String): LeagueDef = leagues.firstOrNull { it.id == id } ?: leagues.first()

    val countryNameAr = mapOf(
        "ENG" to "إنجلترا", "ESP" to "إسبانيا", "ITA" to "إيطاليا", "GER" to "ألمانيا",
        "FRA" to "فرنسا", "IRQ" to "العراق", "EGY" to "مصر", "KSA" to "السعودية",
        "TUR" to "تركيا", "POR" to "البرتغال", "NED" to "هولندا", "BRA" to "البرازيل",
        "ARG" to "الأرجنتين", "MAR" to "المغرب", "ALG" to "الجزائر", "JOR" to "الأردن",
        "NOR" to "النرويج", "POL" to "بولندا", "NGA" to "نيجيريا", "BEL" to "بلجيكا"
    )

    private fun s(name: String, num: Int, pos: PlayerPosition, age: Int, ovr: Int, cc: String? = null) =
        StarSeed(name, num, pos, age, ovr, cc)

    val clubs: List<ClubSeed> = listOf(
        // ---------------- EPL (England Tier 1) ----------------
        ClubSeed("mci", "مانشستر سيتي", "MCI", "epl", "ENG", 0xFF6CABDD, 0xFFFFFFFF, 190f, 94, "ملعب الاتحاد", 86, listOf(
            s("إيرلينغ هالاند", 9, PlayerPosition.ST, 26, 92, "NOR"),
            s("رودري", 16, PlayerPosition.DM, 30, 91, "ESP"),
            s("فيل فودين", 47, PlayerPosition.AM, 26, 89, "ENG"),
            s("روبن دياز", 3, PlayerPosition.CB, 29, 88, "POR"),
            s("برناردو سيلفا", 20, PlayerPosition.CM, 32, 87, "POR"),
            s("جوسكو غفارديول", 24, PlayerPosition.LB, 24, 86, "GER")
        )),
        ClubSeed("ars", "أرسنال", "ARS", "epl", "ENG", 0xFFEF0107, 0xFFFFFFFF, 155f, 91, "ملعب الإمارات", 84, listOf(
            s("بوكايو ساكا", 7, PlayerPosition.RW, 25, 89, "ENG"),
            s("مارتن أوديغارد", 8, PlayerPosition.AM, 28, 89, "NOR"),
            s("ديكلان رايس", 41, PlayerPosition.DM, 27, 88, "ENG"),
            s("ويليام ساليبا", 2, PlayerPosition.CB, 25, 88, "FRA"),
            s("دافيد رايا", 22, PlayerPosition.GK, 31, 85, "ESP")
        )),
        ClubSeed("liv", "ليفربول", "LIV", "epl", "ENG", 0xFFC8102E, 0xFFF5C542, 160f, 92, "أنفيلد", 85, listOf(
            s("محمد صلاح", 11, PlayerPosition.RW, 34, 89, "EGY"),
            s("فيرجيل فان دايك", 4, PlayerPosition.CB, 35, 88, "NED"),
            s("أليسون بيكر", 1, PlayerPosition.GK, 34, 88, "BRA"),
            s("أليكسيس ماك أليستر", 10, PlayerPosition.CM, 27, 86, "ARG"),
            s("لويس دياز", 7, PlayerPosition.LW, 29, 85, "BRA")
        )),
        ClubSeed("che", "تشيلسي", "CHE", "epl", "ENG", 0xFF034694, 0xFFFFFFFF, 170f, 87, "ستامفورد بريدج", 82, listOf(
            s("كول بالمر", 20, PlayerPosition.AM, 24, 88, "ENG"),
            s("مويسيس كايسيدو", 25, PlayerPosition.DM, 25, 85, "BRA"),
            s("إنزو فرنانديز", 8, PlayerPosition.CM, 25, 84, "ARG")
        )),
        ClubSeed("mun", "مانشستر يونايتد", "MUN", "epl", "ENG", 0xFFDA291C, 0xFFFBE122, 145f, 88, "أولد ترافورد", 81, listOf(
            s("برونو فرنانديز", 8, PlayerPosition.AM, 32, 87, "POR"),
            s("كوبي ماينو", 37, PlayerPosition.CM, 21, 81, "ENG"),
            s("ليساندرو مارتينيز", 6, PlayerPosition.CB, 28, 84, "ARG")
        )),
        ClubSeed("tot", "توتنهام", "TOT", "epl", "ENG", 0xFFF8FAFC, 0xFF132257, 130f, 85, "توتنهام هوتسبير", 81, listOf(
            s("سون هيونغ مين", 7, PlayerPosition.LW, 34, 85, "ENG"),
            s("جيمس ماديسون", 10, PlayerPosition.AM, 30, 84, "ENG"),
            s("كريستيان روميرو", 17, PlayerPosition.CB, 28, 85, "ARG")
        )),

        // ---------------- La Liga (Spain Tier 1) ----------------
        ClubSeed("rma", "ريال مدريد", "RMA", "laliga", "ESP", 0xFFF8FAFC, 0xFFF5C542, 220f, 97, "سانتياغو برنابيو", 87, listOf(
            s("كيليان مبابي", 9, PlayerPosition.ST, 27, 93, "FRA"),
            s("جود بيلينغهام", 5, PlayerPosition.AM, 23, 91, "ENG"),
            s("فينيسيوس جونيور", 7, PlayerPosition.LW, 26, 91, "BRA"),
            s("فيديريكو فالفيردي", 8, PlayerPosition.CM, 28, 89, "ESP"),
            s("تيبو كورتوا", 1, PlayerPosition.GK, 34, 89, "BEL"),
            s("إيدر ميليتاو", 3, PlayerPosition.CB, 28, 86, "BRA")
        )),
        ClubSeed("bar", "برشلونة", "BAR", "laliga", "ESP", 0xFFA50044, 0xFF004D98, 135f, 94, "سبوتيفاي كامب نو", 85, listOf(
            s("لامين يامال", 19, PlayerPosition.RW, 19, 89, "ESP"),
            s("بيدري", 8, PlayerPosition.CM, 23, 88, "ESP"),
            s("غافي", 6, PlayerPosition.CM, 22, 85, "ESP"),
            s("روبرت ليفاندوفسكي", 9, PlayerPosition.ST, 38, 86, "POL"),
            s("رافينيا", 11, PlayerPosition.LW, 29, 87, "BRA"),
            s("باو كوبارسي", 2, PlayerPosition.CB, 19, 83, "ESP")
        )),
        ClubSeed("atm", "أتلتيكو مدريد", "ATM", "laliga", "ESP", 0xFFCB3524, 0xFFFFFFFF, 120f, 89, "ميتروبوليتانو", 83, listOf(
            s("خوليان ألفاريز", 19, PlayerPosition.ST, 26, 87, "ARG"),
            s("أنطوان غريزمان", 7, PlayerPosition.AM, 35, 85, "FRA"),
            s("يان أوبلاك", 13, PlayerPosition.GK, 33, 87, "ESP")
        )),
        ClubSeed("ath", "أتلتيك بيلباو", "ATH", "laliga", "ESP", 0xFFEE2523, 0xFFFFFFFF, 75f, 82, "سان ماميس", 80, listOf(
            s("نيكو ويليامز", 10, PlayerPosition.LW, 24, 86, "ESP"),
            s("أوناي سيمون", 1, PlayerPosition.GK, 29, 84, "ESP")
        )),
        ClubSeed("rso", "ريال سوسيداد", "RSO", "laliga", "ESP", 0xFF0067B1, 0xFFFFFFFF, 70f, 80, "ريالي أرينا", 79, listOf(
            s("مارتين زوبيمندي", 4, PlayerPosition.DM, 27, 84, "ESP"),
            s("ميكيل أويارزابال", 10, PlayerPosition.ST, 29, 82, "ESP")
        )),
        ClubSeed("sev", "إشبيلية", "SEV", "laliga", "ESP", 0xFFFFFFFF, 0xFFD0102A, 62f, 81, "رامون سانشيز بيزخوان", 78),

        // ---------------- Serie A (Italy Tier 1) ----------------
        ClubSeed("int", "إنتر ميلان", "INT", "seriea", "ITA", 0xFF010E80, 0xFF000000, 125f, 91, "جوزيبي مياتزا", 84, listOf(
            s("لاوتارو مارتينيز", 10, PlayerPosition.ST, 29, 89, "ARG"),
            s("نيكولو باريلا", 23, PlayerPosition.CM, 29, 88, "ITA"),
            s("أليساندرو باستوني", 95, PlayerPosition.CB, 27, 87, "ITA"),
            s("هاكان تشالهان أوغلو", 20, PlayerPosition.DM, 32, 86, "TUR")
        )),
        ClubSeed("acm", "إيه سي ميلان", "ACM", "seriea", "ITA", 0xFFFB090B, 0xFF000000, 115f, 89, "سان سيرو", 83, listOf(
            s("رافائيل لياو", 10, PlayerPosition.LW, 27, 87, "POR"),
            s("ثيو هيرنانديز", 19, PlayerPosition.LB, 29, 86, "FRA"),
            s("مايك مانيان", 16, PlayerPosition.GK, 31, 87, "FRA")
        )),
        ClubSeed("juv", "يوفنتوس", "JUV", "seriea", "ITA", 0xFFFFFFFF, 0xFF111827, 130f, 89, "أليانز تورينو", 82, listOf(
            s("دوشان فلاهوفيتش", 9, PlayerPosition.ST, 26, 85, "ITA"),
            s("كينان ييلدز", 10, PlayerPosition.AM, 21, 82, "TUR"),
            s("بريمر", 3, PlayerPosition.CB, 29, 86, "BRA")
        )),
        ClubSeed("nap", "نابولي", "NAP", "seriea", "ITA", 0xFF12A0D7, 0xFFFFFFFF, 105f, 86, "دييغو مارادونا", 81, listOf(
            s("خفيتشا كفاراتسخيليا", 77, PlayerPosition.LW, 25, 86, "ITA")
        )),
        ClubSeed("rom", "روما", "ROM", "seriea", "ITA", 0xFF8E1F2F, 0xFFF0BC42, 88f, 84, "الأولمبيكو", 80, listOf(
            s("باولو ديبالا", 21, PlayerPosition.AM, 33, 85, "ARG")
        )),
        ClubSeed("ata", "أتالانتا", "ATA", "seriea", "ITA", 0xFF1E71B8, 0xFF000000, 82f, 83, "جيويس بيرغامو", 80),

        // ---------------- Bundesliga (Germany Tier 1) ----------------
        ClubSeed("fcb", "بايرن ميونخ", "FCB", "bundesliga", "GER", 0xFFDC052D, 0xFFFFFFFF, 175f, 94, "أليانز أرينا", 86, listOf(
            s("جمال موسيالا", 42, PlayerPosition.AM, 23, 90, "GER"),
            s("هاري كين", 9, PlayerPosition.ST, 33, 90, "ENG"),
            s("جوشوا كيميش", 6, PlayerPosition.DM, 31, 88, "GER"),
            s("ألفونسو ديفيز", 19, PlayerPosition.LB, 26, 85, "GER")
        )),
        ClubSeed("lev", "باير ليفركوزن", "B04", "bundesliga", "GER", 0xFFE32221, 0xFF000000, 115f, 88, "باي أرينا", 83, listOf(
            s("فلوريان فيرتز", 10, PlayerPosition.AM, 23, 89, "GER"),
            s("غرانيت تشاكا", 34, PlayerPosition.DM, 34, 85, "GER")
        )),
        ClubSeed("bvb", "بوروسيا دورتموند", "BVB", "bundesliga", "GER", 0xFFFDE100, 0xFF000000, 105f, 87, "سيغنال إيدونا بارك", 82, listOf(
            s("غريغور كوبيل", 1, PlayerPosition.GK, 29, 86, "GER"),
            s("سيرهو غيراسي", 9, PlayerPosition.ST, 30, 84, "FRA")
        )),
        ClubSeed("rbl", "لايبزيغ", "RBL", "bundesliga", "GER", 0xFFDD0741, 0xFFFFFFFF, 98f, 84, "ريد بول أرينا", 81, listOf(
            s("تشافي سيمونز", 10, PlayerPosition.AM, 23, 86, "NED")
        )),
        ClubSeed("vfb", "شتوتغارت", "VFB", "bundesliga", "GER", 0xFFFFFFFF, 0xFFE32219, 72f, 80, "إم إتش بي أرينا", 79),
        ClubSeed("sge", "آينتراخت فرانكفورت", "SGE", "bundesliga", "GER", 0xFFE1000F, 0xFF000000, 76f, 80, "دويتشه بنك بارك", 79, listOf(
            s("عمر مرموش", 7, PlayerPosition.ST, 27, 86, "EGY")
        )),

        // ---------------- Ligue 1 (France Tier 1) ----------------
        ClubSeed("psg", "باريس سان جيرمان", "PSG", "ligue1", "FRA", 0xFF004170, 0xFFDA291C, 210f, 93, "حديقة الأمراء", 85, listOf(
            s("أشرف حكيمي", 2, PlayerPosition.RB, 28, 88, "MAR"),
            s("عثمان ديمبيلي", 10, PlayerPosition.RW, 29, 87, "FRA"),
            s("فيتينيا", 17, PlayerPosition.CM, 26, 87, "POR"),
            s("دوناروما", 99, PlayerPosition.GK, 27, 88, "ITA"),
            s("برادلي باركولا", 29, PlayerPosition.LW, 24, 85, "FRA")
        )),
        ClubSeed("asm", "موناكو", "ASM", "ligue1", "FRA", 0xFFE51B22, 0xFFFFFFFF, 88f, 83, "لويس الثاني", 80),
        ClubSeed("om", "أولمبيك مارسيليا", "OM", "ligue1", "FRA", 0xFF2FAEE0, 0xFFFFFFFF, 80f, 83, "فيلودروم", 80),
        ClubSeed("ol", "أولمبيك ليون", "OL", "ligue1", "FRA", 0xFF0E4194, 0xFFDA291C, 72f, 81, "غروباما ستاديوم", 79),
        ClubSeed("lil", "ليل", "LIL", "ligue1", "FRA", 0xFFE01E13, 0xFF243778, 65f, 80, "بيير موروا", 78),
        ClubSeed("nic", "نيس", "OGC", "ligue1", "FRA", 0xFF000000, 0xFFE30613, 60f, 79, "أليانز ريفييرا", 78),

        // ---------------- BIG 5 TIER 2 ----------------
        ClubSeed("lee", "ليدز يونايتد", "LEE", "eng2", "ENG", 0xFFFFFFFF, 0xFF1D428A, 48f, 76, "إيلاند رود", 74),
        ClubSeed("bur", "بيرنلي", "BUR", "eng2", "ENG", 0xFF6C1D45, 0xFF99D6EA, 44f, 75, "تيرف مور", 73),
        ClubSeed("shu", "شيفيلد يونايتد", "SHU", "eng2", "ENG", 0xFFEE2737, 0xFF000000, 38f, 74, "برامول لين", 73),
        ClubSeed("sun", "سندرلاند", "SUN", "eng2", "ENG", 0xFFEB172B, 0xFFFFFFFF, 36f, 74, "ملعب النور", 72),
        ClubSeed("mid", "ميدلزبره", "MID", "eng2", "ENG", 0xFFE03A3E, 0xFFFFFFFF, 32f, 72, "ريفرسايد", 72),
        ClubSeed("nor", "نوريتش سيتي", "NOR", "eng2", "ENG", 0xFFFFF200, 0xFF00A650, 34f, 72, "كارو رود", 72),

        ClubSeed("cad", "قادش", "CAD", "esp2", "ESP", 0xFFFFD100, 0xFF0033A0, 28f, 72, "نويفو ميرانديا", 72),
        ClubSeed("gra", "غرناطة", "GRA", "esp2", "ESP", 0xFFD51317, 0xFFFFFFFF, 30f, 73, "لوس كارمينيس", 72),
        ClubSeed("alm", "ألميريا", "ALM", "esp2", "ESP", 0xFFEE1119, 0xFFFFFFFF, 36f, 74, "باور هورس", 73),
        ClubSeed("zar", "ريال سرقسطة", "ZAR", "esp2", "ESP", 0xFFFFFFFF, 0xFF0055A4, 24f, 72, "لا روماريدا", 71),
        ClubSeed("dep", "ديبورتيفو لاكورونيا", "DEP", "esp2", "ESP", 0xFF0055A4, 0xFFFFFFFF, 26f, 73, "ريازور", 72),
        ClubSeed("spo", "سبورتينغ خيخون", "SPG", "esp2", "ESP", 0xFFD2122E, 0xFFFFFFFF, 22f, 71, "إل مولينون", 71),

        ClubSeed("sas", "ساسولو", "SAS", "ita2", "ITA", 0xFF00A752, 0xFF000000, 34f, 74, "مابي ستاديوم", 73),
        ClubSeed("sam", "سامبدوريا", "SAM", "ita2", "ITA", 0xFF005CA9, 0xFFFFFFFF, 26f, 73, "لويجي فيراريس", 72),
        ClubSeed("pal", "باليرمو", "PAL", "ita2", "ITA", 0xFFF49AC1, 0xFF000000, 32f, 73, "رينزو باربيرا", 72),
        ClubSeed("sal", "ساليرنيتانا", "SAL", "ita2", "ITA", 0xFF8A1E35, 0xFFFFFFFF, 24f, 72, "أريكي", 71),
        ClubSeed("bre", "بريشيا", "BRE", "ita2", "ITA", 0xFF0052A5, 0xFFFFFFFF, 22f, 71, "ماريو ريجامونتي", 71),
        ClubSeed("cre", "كريمونيزي", "CRE", "ita2", "ITA", 0xFFC8102E, 0xFF9CA3AF, 24f, 71, "جيوفاني زيني", 71),

        ClubSeed("hsv", "هامبورغ", "HSV", "ger2", "GER", 0xFF005CA9, 0xFFFFFFFF, 36f, 75, "فولكسبارك", 73),
        ClubSeed("s04", "شالكه 04", "S04", "ger2", "GER", 0xFF004D9D, 0xFFFFFFFF, 34f, 75, "فيلتينس أرينا", 73),
        ClubSeed("kol", "كولن", "KOE", "ger2", "GER", 0xFFED1C24, 0xFFFFFFFF, 32f, 74, "راين إينرجي", 73),
        ClubSeed("bsc", "هرتا برلين", "BSC", "ger2", "GER", 0xFF005CA9, 0xFFFFFFFF, 30f, 74, "الأولمبي برلين", 72),
        ClubSeed("f95", "فورتونا دوسلدورف", "F95", "ger2", "GER", 0xFFDC052D, 0xFFFFFFFF, 26f, 72, "مركور شبيل", 72),
        ClubSeed("h96", "هانوفر 96", "H96", "ger2", "GER", 0xFF1E8D35, 0xFF000000, 24f, 71, "هاينز فون هايدن", 71),

        ClubSeed("fcm", "ميتز", "MET", "fra2", "FRA", 0xFF6B1E2E, 0xFFFFFFFF, 26f, 72, "سانت سيمفوريان", 71),
        ClubSeed("lor", "لوريان", "LOR", "fra2", "FRA", 0xFFF36F21, 0xFF000000, 25f, 72, "دو موستوار", 71),
        ClubSeed("pfc", "باريس إف سي", "PFC", "fra2", "FRA", 0xFF1E3A8A, 0xFF38BDF8, 35f, 73, "شارليتي", 72),
        ClubSeed("cae", "كان", "SMC", "fra2", "FRA", 0xFF004A99, 0xFFE30613, 24f, 71, "ميشيل دورنانو", 71),
        ClubSeed("bas", "باستيا", "SCB", "fra2", "FRA", 0xFF005CA9, 0xFFFFFFFF, 18f, 70, "أرماند سيزاري", 70),
        ClubSeed("gua", "غانغون", "EAG", "fra2", "FRA", 0xFFE30613, 0xFF000000, 20f, 70, "رودورو", 70),

        // ---------------- Iraqi Stars League (دوري نجوم العراق) ----------------
        ClubSeed("shor", "الشرطة العراقي", "SHO", "iq", "IRQ", 0xFF009B4D, 0xFFFFFFFF, 24f, 79, "ملعب الشعب الدولي", 76, listOf(
            s("أيمن حسين", 9, PlayerPosition.ST, 30, 81, "IRQ"),
            s("مهند علي ميمي", 10, PlayerPosition.ST, 26, 79, "IRQ"),
            s("أحمد باسل", 1, PlayerPosition.GK, 30, 77, "IRQ"),
            s("أمير العماري", 16, PlayerPosition.CM, 29, 78, "IRQ")
        )),
        ClubSeed("quwa", "القوة الجوية", "QUW", "iq", "IRQ", 0xFF0057A8, 0xFFF5C542, 22f, 78, "ملعب المدينة الدولي", 75, listOf(
            s("إبراهيم بايش", 8, PlayerPosition.CM, 26, 80, "IRQ"),
            s("علي جاسم", 7, PlayerPosition.LW, 22, 81, "IRQ"),
            s("سعد ناطق", 2, PlayerPosition.CB, 32, 76, "IRQ")
        )),
        ClubSeed("zawr", "الزوراء", "ZAW", "iq", "IRQ", 0xFFFFFFFF, 0xFF111827, 20f, 77, "ملعب الزوراء", 74, listOf(
            s("جلال حسن", 12, PlayerPosition.GK, 35, 77, "IRQ"),
            s("حسن عبد الكريم", 11, PlayerPosition.RW, 27, 77, "IRQ")
        )),
        ClubSeed("tala", "الطلبة", "TAL", "iq", "IRQ", 0xFF1D4ED8, 0xFFFFFFFF, 16f, 74, "ملعب الشعب", 72),
        ClubSeed("erbl", "أربيل", "ERB", "iq", "IRQ", 0xFFF5C542, 0xFF111827, 15f, 72, "ملعب فرانسو حريري", 71),
        ClubSeed("mina", "الميناء البصري", "MIN", "iq", "IRQ", 0xFF0284C7, 0xFFFFFFFF, 14f, 71, "ملعب الميناء الأولمبي", 70),

        // ---------------- Egyptian Premier League (الدوري المصري الممتاز) ----------------
        ClubSeed("ahly", "الأهلي المصري", "AHL", "eg", "EGY", 0xFFE30613, 0xFFF5C542, 58f, 85, "استاد القاهرة الدولي", 79, listOf(
            s("محمد الشناوي", 1, PlayerPosition.GK, 37, 81, "EGY"),
            s("إمام عاشور", 22, PlayerPosition.CM, 28, 82, "EGY"),
            s("حسين الشحات", 14, PlayerPosition.RW, 34, 79, "EGY"),
            s("وسام أبو علي", 9, PlayerPosition.ST, 27, 80, "EGY"),
            s("ياسر إبراهيم", 6, PlayerPosition.CB, 33, 78, "EGY")
        )),
        ClubSeed("zama", "الزمالك", "ZAM", "eg", "EGY", 0xFFFFFFFF, 0xFFE30613, 38f, 82, "استاد القاهرة الدولي", 77, listOf(
            s("أحمد سيد زيزو", 25, PlayerPosition.RW, 30, 83, "EGY"),
            s("مصطفى فتحي", 11, PlayerPosition.AM, 32, 78, "EGY"),
            s("أحمد فتوح", 13, PlayerPosition.LB, 28, 79, "EGY")
        )),
        ClubSeed("pyra", "بيراميدز", "PYR", "eg", "EGY", 0xFF1E3A8A, 0xFF38BDF8, 45f, 80, "ملعب الدفاع الجوي", 76, listOf(
            s("رمضان صبحي", 10, PlayerPosition.LW, 29, 79, "EGY"),
            s("إبراهيم عادل", 30, PlayerPosition.LW, 25, 80, "EGY")
        )),
        ClubSeed("masr", "المصري البورسعيدي", "MAS", "eg", "EGY", 0xFF00843D, 0xFFFFFFFF, 18f, 74, "استاد بورسعيد", 72),
        ClubSeed("smou", "سموحة", "SMO", "eg", "EGY", 0xFF0284C7, 0xFFFFFFFF, 14f, 72, "برج العرب", 71),
        ClubSeed("enpp", "إنبي", "ENP", "eg", "EGY", 0xFF0F172A, 0xFF38BDF8, 12f, 71, "بتروسبورت", 70),

        // ---------------- Saudi Pro League (دوري روشن السعودي) ----------------
        ClubSeed("hil", "الهلال السعودي", "HIL", "sa", "KSA", 0xFF0033A0, 0xFFFFFFFF, 165f, 88, "المملكة أرينا", 83, listOf(
            s("سالم الدوسري", 29, PlayerPosition.LW, 35, 83, "KSA"),
            s("ألكسندر ميتروفيتش", 9, PlayerPosition.ST, 32, 85, "KSA"),
            s("روبن نيفيز", 8, PlayerPosition.DM, 29, 86, "POR"),
            s("سيرغي ميلينكوفيتش", 22, PlayerPosition.CM, 31, 86, "ITA"),
            s("ياسين بونو", 37, PlayerPosition.GK, 35, 86, "MAR")
        )),
        ClubSeed("nas", "النصر السعودي", "NAS", "sa", "KSA", 0xFFFFD100, 0xFF0033A0, 155f, 86, "الأول بارك", 82, listOf(
            s("كريستيانو رونالدو", 7, PlayerPosition.ST, 41, 87, "POR"),
            s("ساديو ماني", 10, PlayerPosition.LW, 34, 84, "NGA"),
            s("أوتافيو", 25, PlayerPosition.AM, 31, 83, "POR"),
            s("مارسيلو بروزوفيتش", 77, PlayerPosition.DM, 34, 83, "ITA")
        )),
        ClubSeed("itt", "الاتحاد السعودي", "ITT", "sa", "KSA", 0xFFF5C542, 0xFF000000, 130f, 84, "الجوهرة المشعة", 81, listOf(
            s("كريم بنزيما", 9, PlayerPosition.ST, 39, 85, "FRA"),
            s("نغولو كانتي", 7, PlayerPosition.DM, 35, 84, "FRA"),
            s("حسام عوار", 8, PlayerPosition.CM, 28, 82, "ALG")
        )),
        ClubSeed("ahl_sa", "الأهلي السعودي", "AHL", "sa", "KSA", 0xFF00843D, 0xFFFFFFFF, 125f, 84, "مدينة الملك عبدالله", 81, listOf(
            s("رياض محرز", 7, PlayerPosition.RW, 35, 84, "ALG"),
            s("روبرتو فيرمينو", 10, PlayerPosition.ST, 35, 82, "BRA")
        )),
        ClubSeed("shab", "الشباب", "SHB", "sa", "KSA", 0xFFFFFFFF, 0xFF111827, 68f, 78, "ملعب الشباب", 76),
        ClubSeed("qad", "القادسية", "QAD", "sa", "KSA", 0xFFDC2626, 0xFFFACC15, 78f, 79, "الأمير محمد بن فهد", 77),

        // ---------------- Turkish Süper Lig (الدوري التركي الممتاز) ----------------
        ClubSeed("gal", "غلطة سراي", "GAL", "tr", "TUR", 0xFFA90432, 0xFFFDB912, 85f, 85, "رامس بارك", 81, listOf(
            s("فيكتور أوسيمين", 45, PlayerPosition.ST, 27, 88, "NGA"),
            s("ماورو إيكاردي", 9, PlayerPosition.ST, 33, 84, "ARG"),
            s("لوكاس توريرا", 34, PlayerPosition.DM, 30, 82, "ARG")
        )),
        ClubSeed("fen", "فنربخشة", "FEN", "tr", "TUR", 0xFF00205B, 0xFFFED100, 78f, 84, "شوكرو ساراج أوغلو", 80, listOf(
            s("يوسف النصيري", 19, PlayerPosition.ST, 29, 82, "MAR"),
            s("فريد", 35, PlayerPosition.CM, 33, 82, "BRA")
        )),
        ClubSeed("bes", "بشكتاش", "BJK", "tr", "TUR", 0xFF000000, 0xFFFFFFFF, 56f, 81, "توبراس ستاديوم", 78, listOf(
            s("رافا سيلفا", 27, PlayerPosition.AM, 33, 81, "POR")
        )),
        ClubSeed("tra", "طرابزون سبور", "TS", "tr", "TUR", 0xFF800020, 0xFF38BDF8, 42f, 78, "بابارا بارك", 76),
        ClubSeed("bas_tr", "إسطنبول باشاك شهير", "IBB", "tr", "TUR", 0xFFEA580C, 0xFF1E3A8A, 34f, 76, "فاتح تريم", 74),
        ClubSeed("sam_tr", "سامسون سبور", "SAM", "tr", "TUR", 0xFFDC2626, 0xFFFFFFFF, 24f, 73, "سامسون 19 مايو", 72),

        // ---------------- Liga Portugal ----------------
        ClubSeed("scp", "سبورتينغ لشبونة", "SCP", "pt", "POR", 0xFF008057, 0xFFFFFFFF, 88f, 84, "خوسيه ألفالادي", 81, listOf(
            s("فيكتور غيوكيريس", 9, PlayerPosition.ST, 28, 87, "POR")
        )),
        ClubSeed("ben", "بنفيكا", "SLB", "pt", "POR", 0xFFE83030, 0xFFFFFFFF, 95f, 85, "النور لشبونة", 81, listOf(
            s("أنخيل دي ماريا", 11, PlayerPosition.RW, 38, 83, "ARG")
        )),
        ClubSeed("por", "بورتو", "FCP", "pt", "POR", 0xFF00428C, 0xFFFFFFFF, 85f, 84, "دراغاو", 80, listOf(
            s("ديوغو كوستا", 99, PlayerPosition.GK, 27, 85, "POR")
        )),
        ClubSeed("bra", "سبورتينغ براغا", "SCB", "pt", "POR", 0xFFC8102E, 0xFFFFFFFF, 44f, 79, "البلدي براغا", 76),
        ClubSeed("vit", "فيتوريا غيماريش", "VSC", "pt", "POR", 0xFFFFFFFF, 0xFF000000, 26f, 75, "أفونسو هنريكيس", 73),
        ClubSeed("fam", "فاماليكاو", "FAM", "pt", "POR", 0xFF1D4ED8, 0xFFFFFFFF, 18f, 72, "فاماليكاو", 71),

        // ---------------- Eredivisie (Netherlands) ----------------
        ClubSeed("psv", "آيندهوفن", "PSV", "nl", "NED", 0xFFED1C24, 0xFFFFFFFF, 76f, 82, "فيليبس ستاديوم", 79),
        ClubSeed("ajx", "أياكس أمستردام", "AJX", "nl", "NED", 0xFFD2122E, 0xFFFFFFFF, 88f, 84, "يوهان كرويف أرينا", 79),
        ClubSeed("fey", "فينورد", "FEY", "nl", "NED", 0xFFE30613, 0xFFFFFFFF, 68f, 81, "دي كويب", 78),
        ClubSeed("az", "إيه زد ألكمار", "AZ", "nl", "NED", 0xFFDA291C, 0xFFFFFFFF, 42f, 77, "آفاس ستاديوم", 75),
        ClubSeed("twe", "تفينتي", "TWE", "nl", "NED", 0xFFE01E26, 0xFFFFFFFF, 32f, 76, "دي غرولش فيسته", 74),
        ClubSeed("utr", "أوتريخت", "UTR", "nl", "NED", 0xFFDC2626, 0xFFFFFFFF, 24f, 73, "غالغنفارد", 72)
    )

    val nationalSeeds: List<NationalSeed> = listOf(
        NationalSeed("nat_irq", "منتخب العراق", "IRQ", "IRQ", "آسيا / العرب", 0xFF009B4D, 0xFFFFFFFF, 79, listOf(
            s("أيمن حسين", 9, PlayerPosition.ST, 30, 81, "IRQ"),
            s("علي جاسم", 7, PlayerPosition.LW, 22, 81, "IRQ"),
            s("زيدان إقبال", 14, PlayerPosition.CM, 23, 79, "IRQ"),
            s("إبراهيم بايش", 8, PlayerPosition.CM, 26, 80, "IRQ"),
            s("جلال حسن", 12, PlayerPosition.GK, 35, 78, "IRQ")
        )),
        NationalSeed("nat_egy", "منتخب مصر", "EGY", "EGY", "أفريقيا / العرب", 0xFFCE1126, 0xFFF5C542, 83, listOf(
            s("محمد صلاح", 10, PlayerPosition.RW, 34, 89, "EGY"),
            s("عمر مرموش", 7, PlayerPosition.ST, 27, 86, "EGY"),
            s("إمام عاشور", 8, PlayerPosition.CM, 28, 82, "EGY"),
            s("أحمد سيد زيزو", 25, PlayerPosition.RW, 30, 83, "EGY"),
            s("محمد الشناوي", 1, PlayerPosition.GK, 37, 81, "EGY")
        )),
        NationalSeed("nat_ksa", "منتخب السعودية", "KSA", "KSA", "آسيا / العرب", 0xFF006C35, 0xFFFFFFFF, 79, listOf(
            s("سالم الدوسري", 10, PlayerPosition.LW, 35, 83, "KSA"),
            s("فراس البريكان", 9, PlayerPosition.ST, 26, 78, "KSA"),
            s("سعود عبد الحميد", 12, PlayerPosition.RB, 27, 79, "KSA")
        )),
        NationalSeed("nat_mar", "منتخب المغرب", "MAR", "MAR", "أفريقيا / العرب", 0xFFC1272D, 0xFF006233, 85, listOf(
            s("أشرف حكيمي", 2, PlayerPosition.RB, 28, 88, "MAR"),
            s("ياسين بونو", 1, PlayerPosition.GK, 35, 86, "MAR"),
            s("براهيم دياز", 10, PlayerPosition.AM, 27, 84, "MAR"),
            s("يوسف النصيري", 19, PlayerPosition.ST, 29, 82, "MAR")
        )),
        NationalSeed("nat_alg", "منتخب الجزائر", "ALG", "ALG", "أفريقيا / العرب", 0xFF006633, 0xFFFFFFFF, 81, listOf(
            s("رياض محرز", 7, PlayerPosition.RW, 35, 84, "ALG"),
            s("إسماعيل بن ناصر", 22, PlayerPosition.DM, 29, 83, "ALG"),
            s("حسام عوار", 8, PlayerPosition.CM, 28, 82, "ALG")
        )),
        NationalSeed("nat_jor", "منتخب الأردن", "JOR", "JOR", "آسيا / العرب", 0xFFCE1126, 0xFF007A3D, 76, listOf(
            s("موسى التعمري", 10, PlayerPosition.RW, 29, 81, "JOR"),
            s("يزن النعيمات", 11, PlayerPosition.ST, 27, 78, "JOR")
        )),
        NationalSeed("nat_fra", "منتخب فرنسا", "FRA", "FRA", "أوروبا", 0xFF002395, 0xFFED2939, 90, listOf(
            s("كيليان مبابي", 10, PlayerPosition.ST, 27, 93, "FRA"),
            s("عثمان ديمبيلي", 11, PlayerPosition.RW, 29, 87, "FRA"),
            s("ويليام ساليبا", 17, PlayerPosition.CB, 25, 88, "FRA"),
            s("مايك مانيان", 16, PlayerPosition.GK, 31, 87, "FRA")
        )),
        NationalSeed("nat_esp", "منتخب إسبانيا", "ESP", "ESP", "أوروبا", 0xFFAA151B, 0xFFF1BF00, 90, listOf(
            s("لامين يامال", 19, PlayerPosition.RW, 19, 89, "ESP"),
            s("بيدري", 20, PlayerPosition.CM, 23, 88, "ESP"),
            s("رودري", 16, PlayerPosition.DM, 30, 91, "ESP"),
            s("نيكو ويليامز", 17, PlayerPosition.LW, 24, 86, "ESP")
        )),
        NationalSeed("nat_eng", "منتخب إنجلترا", "ENG", "ENG", "أوروبا", 0xFFFFFFFF, 0xFFCE1124, 89, listOf(
            s("جود بيلينغهام", 10, PlayerPosition.AM, 23, 91, "ENG"),
            s("بوكايو ساكا", 7, PlayerPosition.RW, 25, 89, "ENG"),
            s("هاري كين", 9, PlayerPosition.ST, 33, 90, "ENG"),
            s("ديكلان رايس", 4, PlayerPosition.DM, 27, 88, "ENG")
        )),
        NationalSeed("nat_arg", "منتخب الأرجنتين", "ARG", "ARG", "أمريكا الجنوبية", 0xFF74ACDF, 0xFFFFFFFF, 90, listOf(
            s("لاوتارو مارتينيز", 22, PlayerPosition.ST, 29, 89, "ARG"),
            s("خوليان ألفاريز", 9, PlayerPosition.ST, 26, 87, "ARG"),
            s("أليكسيس ماك أليستر", 20, PlayerPosition.CM, 27, 86, "ARG")
        )),
        NationalSeed("nat_bra", "منتخب البرازيل", "BRA", "BRA", "أمريكا الجنوبية", 0xFFFFDF00, 0xFF009C3B, 88, listOf(
            s("فينيسيوس جونيور", 7, PlayerPosition.LW, 26, 91, "BRA"),
            s("رافينيا", 11, PlayerPosition.RW, 29, 87, "BRA"),
            s("أليسون بيكر", 1, PlayerPosition.GK, 34, 88, "BRA")
        )),
        NationalSeed("nat_ger", "منتخب ألمانيا", "GER", "GER", "أوروبا", 0xFFFFFFFF, 0xFF000000, 88, listOf(
            s("جمال موسيالا", 10, PlayerPosition.AM, 23, 90, "GER"),
            s("فلوريان فيرتز", 17, PlayerPosition.AM, 23, 89, "GER"),
            s("جوشوا كيميش", 6, PlayerPosition.DM, 31, 88, "GER")
        )),
        NationalSeed("nat_por", "منتخب البرتغال", "POR", "POR", "أوروبا", 0xFFDA291C, 0xFF006600, 88, listOf(
            s("كريستيانو رونالدو", 7, PlayerPosition.ST, 41, 87, "POR"),
            s("برناردو سيلفا", 10, PlayerPosition.CM, 32, 87, "POR"),
            s("برونو فرنانديز", 8, PlayerPosition.AM, 32, 87, "POR"),
            s("روبن دياز", 4, PlayerPosition.CB, 29, 88, "POR")
        )),
        NationalSeed("nat_ita", "منتخب إيطاليا", "ITA", "ITA", "أوروبا", 0xFF0066CC, 0xFFFFFFFF, 85, listOf(
            s("نيكولو باريلا", 18, PlayerPosition.CM, 29, 88, "ITA"),
            s("دوناروما", 1, PlayerPosition.GK, 27, 88, "ITA"),
            s("أليساندرو باستوني", 23, PlayerPosition.CB, 27, 87, "ITA")
        )),
        NationalSeed("nat_tur", "منتخب تركيا", "TUR", "TUR", "أوروبا", 0xFFE30A17, 0xFFFFFFFF, 83, listOf(
            s("هاكان تشالهان أوغلو", 10, PlayerPosition.DM, 32, 86, "TUR"),
            s("كينان ييلدز", 19, PlayerPosition.AM, 21, 82, "TUR")
        )),
        NationalSeed("nat_ned", "منتخب هولندا", "NED", "NED", "أوروبا", 0xFFFF6600, 0xFFFFFFFF, 86, listOf(
            s("فيرجيل فان دايك", 4, PlayerPosition.CB, 35, 88, "NED"),
            s("تشافي سيمونز", 7, PlayerPosition.AM, 23, 86, "NED")
        ))
    )

    val firstNamesByCode = mapOf(
        "IRQ" to listOf("حسين", "علي", "مصطفى", "أحمد", "محمد", "أمير", "كرار", "سجاد", "حسن", "ياسر", "منتظر", "زيد"),
        "EGY" to listOf("محمد", "أحمد", "كريم", "عمر", "يوسف", "مصطفى", "طارق", "محمود", "خالد", "زياد", "إسلام", "رامي"),
        "KSA" to listOf("سالم", "فهد", "محمد", "سلطان", "سعود", "فيصل", "عبدالله", "ناصر", "خالد", "تركي", "نواف", "ماجد"),
        "MAR" to listOf("أشرف", "يوسف", "بلال", "سفيان", "عزالدين", "نائل", "إلياس", "أمين", "وليد", "رشيد"),
        "ALG" to listOf("رياض", "أمين", "رامي", "نبيل", "ياسين", "آدم", "سفيان", "إسلام", "هشام", "بغداد"),
        "JOR" to listOf("موسى", "يزن", "علي", "محمد", "طارق", "إحسان", "نور", "أنس", "بهاء", "محمود"),
        "TUR" to listOf("كرم", "أردا", "يوسف", "باريش", "إسماعيل", "هاكان", "أورهان", "ميرت", "تشاغلا", "سميح"),
        "ENG" to listOf("جود", "هاري", "جاك", "أولي", "بن", "لوك", "ماسون", "رييس", "توم", "كالوم", "أليكس", "إيثان"),
        "ESP" to listOf("داني", "بابلو", "خافي", "ألفارو", "مارك", "فيرمين", "ميغيل", "روبن", "كارلوس", "باو", "أليكس"),
        "ITA" to listOf("لورينزو", "فيديريكو", "ماتيو", "ماركو", "دافيدي", "ساندرو", "راؤول", "سيموني", "فرانشيسكو", "لوكا"),
        "GER" to listOf("ليون", "تيم", "كاي", "لوكا", "نيكو", "يوليان", "فلوريان", "يوناس", "ماكسيميليان", "سيرج"),
        "FRA" to listOf("أوليفييه", "لوكاس", "ثيو", "وارن", "إنزو", "يوسف", "إبراهيم", "أدريان", "جول", "تيو", "راندال"),
        "POR" to listOf("جواو", "دييغو", "بيدرو", "غونسالو", "تيغو", "رافائيل", "نونو", "روبن", "فابيو", "فرانشيسكو"),
        "NED" to listOf("كودي", "فرينكي", "ماتياس", "ستيفن", "تيمبر", "دونيل", "ريان", "كوينتن", "بريان", "مارك"),
        "BRA" to listOf("غابرييل", "لوكاس", "برونو", "ماثيوس", "رافائيل", "رودريغو", "كاسيميرو", "إندريك", "فابيو"),
        "ARG" to listOf("إنزو", "جوليان", "لياندرو", "ناهويل", "نيكولاس", "فالنتين", "ماتيو", "كريستيان", "توماس")
    )

    val lastNamesByCode = mapOf(
        "IRQ" to listOf("الكعبي", "العزاوي", "الجبوري", "الساعدي", "الدليمي", "التميمي", "الشمري", "الحمداني", "العاني", "الخفاجي", "الموسوي", "الزبيدي"),
        "EGY" to listOf("السعيد", "الشافعي", "منصور", "السيد", "عبدالعال", "فتحي", "حمدي", "عاشور", "صلاح", "رمضان", "مرسي", "جابر"),
        "KSA" to listOf("القحطاني", "العتيبي", "الشمري", "الزهراني", "الحربي", "الغامدي", "المطيري", "الشهري", "الدوسري", "البريكان", "السالمي", "العنزي"),
        "MAR" to listOf("الزروالي", "العلمي", "الإدريسي", "الناصري", "المرابط", "أكرد", "أوناحي", "الخنوس", "صايباري"),
        "ALG" to listOf("بلايلي", "عمورة", "غويري", "آيت نوري", "ماندي", "عطال", "بن رحمة", "زروقي", "قديورة"),
        "JOR" to listOf("حداد", "العرب", "الروابدة", "السميري", "المرضي", "الرشيد", "أبو ليلى", "علوان"),
        "TUR" to listOf("أكتورك أوغلو", "أيدين", "يلماز", "شاهين", "ديمير", "أوزتورك", "تشاليك", "قوجا", "كايا"),
        "ENG" to listOf("سميث", "براون", "تيرنر", "فوستر", "جوردون", "وايت", "ووكر", "ستونز", "شو", "واتكينز", "بوون"),
        "ESP" to listOf("لوبيز", "غارسيا", "توريس", "رودريغيز", "مارتينيز", "بيريز", "أولمو", "كوكورييا", "بالدي", "غونزاليس"),
        "ITA" to listOf("روسّي", "بيانكي", "فراتيسي", "تونالي", "تشييزا", "سكاماكا", "كالافيوري", "ديماركو", "أتشيربي"),
        "GER" to listOf("مولر", "شلوتربيك", "فاغنر", "باور", "هافرتز", "غوريتسكا", "بافلوفيتش", "تاه", "براندت"),
        "FRA" to listOf("كامافينغا", "تشواميني", "كوناتي", "بايار", "زائير إيمري", "أوباميكانو", "كوندي", "ثورام", "هيرنانديز"),
        "POR" to listOf("سيلفا", "فيريرا", "مينديز", "كوستا", "فيلكس", "كانسيلو", "نفيس", "دالوت", "مارتينز"),
        "NED" to listOf("دي ليخت", "غاكبو", "دي يونغ", "دومفريس", "آكي", "رايندرز", "غرافنبيرخ", "بروبي", "كووبماينرز"),
        "BRA" to listOf("سيلفا", "سانتوس", "أوليفيريا", "كوستا", "غيمارايش", "باكيتا", "ماركينيوس", "ماغالهايس"),
        "ARG" to listOf("فرنانديز", "غونزاليس", "روسي", "روميرو", "أوتاميندي", "مولينا", "دي باول", "بالاسيوس")
    )
}
