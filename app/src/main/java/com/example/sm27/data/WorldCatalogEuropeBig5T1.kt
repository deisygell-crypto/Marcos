package com.example.sm27.data

import com.example.sm27.model.PlayerPosition

private fun st(name: String, num: Int, pos: PlayerPosition, age: Int, ovr: Int, cc: String? = null) =
    StarSeed(name, num, pos, age, ovr, cc)

/**
 * Complete 2026/27 European Big 5 — Tier 1 Leagues (96 clubs total).
 * Includes verified 2026/27 promotions/relegations and marquee summer 2026/27 transfers.
 */
internal val big5Tier1Clubs: List<ClubSeed> = listOf(
    // ================= 1. ENGLISH PREMIER LEAGUE (20 clubs) =================
    ClubSeed("mci", "مانشستر سيتي", "MCI", "epl", "ENG", 0xFF6CABDD, 0xFFFFFFFF, 200f, 94, "ملعب الاتحاد", 86, listOf(
        st("إيرلينغ هالاند", 9, PlayerPosition.ST, 26, 92, "NOR"),
        st("رودري", 16, PlayerPosition.DM, 30, 91, "ESP"),
        st("فيل فودين", 47, PlayerPosition.AM, 26, 89, "ENG"),
        st("إنزو فرنانديز", 8, PlayerPosition.CM, 25, 87, "ARG"),
        st("عمر مرموش", 7, PlayerPosition.ST, 27, 86, "EGY"),
        st("روبن دياز", 3, PlayerPosition.CB, 29, 88, "POR"),
        st("جوسكو غفارديول", 24, PlayerPosition.LB, 24, 86, "GER"),
        st("إيليوت أندرسون", 15, PlayerPosition.CM, 24, 82, "ENG"),
        st("أيوب بوعدي", 32, PlayerPosition.CM, 19, 80, "FRA")
    )),
    ClubSeed("ars", "أرسنال", "ARS", "epl", "ENG", 0xFFEF0107, 0xFFFFFFFF, 165f, 92, "ملعب الإمارات", 85, listOf(
        st("بوكايو ساكا", 7, PlayerPosition.RW, 25, 90, "ENG"),
        st("فيكتور غيوكيريس", 9, PlayerPosition.ST, 28, 88, "POR"),
        st("مارتن أوديغارد", 8, PlayerPosition.AM, 28, 89, "NOR"),
        st("ديكلان رايس", 41, PlayerPosition.DM, 27, 89, "ENG"),
        st("برونو غيماريش", 39, PlayerPosition.CM, 29, 87, "BRA"),
        st("ويليام ساليبا", 2, PlayerPosition.CB, 25, 88, "FRA"),
        st("إزري كونسا", 4, PlayerPosition.CB, 29, 84, "ENG"),
        st("بييرو هينكابي", 5, PlayerPosition.LB, 24, 83, "ARG"),
        st("دافيد رايا", 22, PlayerPosition.GK, 31, 86, "ESP")
    )),
    ClubSeed("liv", "ليفربول", "LIV", "epl", "ENG", 0xFFC8102E, 0xFFF5C542, 175f, 93, "أنفيلد", 86, listOf(
        st("محمد صلاح", 11, PlayerPosition.RW, 34, 89, "EGY"),
        st("فلوريان فيرتز", 10, PlayerPosition.AM, 23, 90, "GER"),
        st("برادلي باركولا", 29, PlayerPosition.LW, 24, 86, "FRA"),
        st("فيرجيل فان دايك", 4, PlayerPosition.CB, 35, 88, "NED"),
        st("أليسون بيكر", 1, PlayerPosition.GK, 34, 88, "BRA"),
        st("أليكسيس ماك أليستر", 10, PlayerPosition.CM, 27, 86, "ARG"),
        st("لويس دياز", 7, PlayerPosition.LW, 29, 85, "BRA"),
        st("جيريمي جاكيه", 21, PlayerPosition.CB, 21, 80, "FRA")
    )),
    ClubSeed("che", "تشيلسي", "CHE", "epl", "ENG", 0xFF034694, 0xFFFFFFFF, 170f, 88, "ستامفورد بريدج", 83, listOf(
        st("كول بالمر", 20, PlayerPosition.AM, 24, 89, "ENG"),
        st("مويسيس كايسيدو", 25, PlayerPosition.DM, 25, 86, "BRA"),
        st("بيدرو نيتو", 7, PlayerPosition.RW, 26, 83, "POR"),
        st("نيكولاس جاكسون", 15, PlayerPosition.ST, 25, 82, "NGA")
    )),
    ClubSeed("mun", "مانشستر يونايتد", "MUN", "epl", "ENG", 0xFFDA291C, 0xFFFBE122, 145f, 88, "أولد ترافورد", 81, listOf(
        st("برونو فرنانديز", 8, PlayerPosition.AM, 32, 87, "POR"),
        st("كوبي ماينو", 37, PlayerPosition.CM, 21, 82, "ENG"),
        st("ليساندرو مارتينيز", 6, PlayerPosition.CB, 28, 84, "ARG"),
        st("أماد ديالو", 16, PlayerPosition.RW, 24, 82, "NGA")
    )),
    ClubSeed("tot", "توتنهام هوتسبير", "TOT", "epl", "ENG", 0xFFF8FAFC, 0xFF132257, 130f, 85, "توتنهام هوتسبير", 81, listOf(
        st("سون هيونغ مين", 7, PlayerPosition.LW, 34, 85, "ENG"),
        st("سافيو", 26, PlayerPosition.RW, 22, 83, "BRA"),
        st("جيمس ماديسون", 10, PlayerPosition.AM, 30, 84, "ENG"),
        st("كريستيان روميرو", 17, PlayerPosition.CB, 28, 85, "ARG")
    )),
    ClubSeed("new", "نيوكاسل يونايتد", "NEW", "epl", "ENG", 0xFF111827, 0xFFFFFFFF, 125f, 84, "سانت جيمس بارك", 80, listOf(
        st("ألكسندر إيزاك", 14, PlayerPosition.ST, 27, 87, "ENG"),
        st("ساندرو تونالي", 8, PlayerPosition.CM, 26, 84, "ITA"),
        st("جويلينتون", 7, PlayerPosition.CM, 30, 82, "BRA")
    )),
    ClubSeed("avl", "أستون فيلا", "AVL", "epl", "ENG", 0xFF670E36, 0xFF95BFE5, 110f, 84, "فيلا بارك", 81, listOf(
        st("إيميليانو مارتينيز", 23, PlayerPosition.GK, 34, 86, "ARG"),
        st("أولي واتكينز", 11, PlayerPosition.ST, 30, 84, "ENG"),
        st("مورغان روجرز", 27, PlayerPosition.AM, 24, 82, "ENG")
    )),
    ClubSeed("bha", "برايتون", "BHA", "epl", "ENG", 0xFF0057B8, 0xFFFFFFFF, 88f, 80, "أميكس ستاديوم", 78, listOf(
        st("كاورو ميتوما", 22, PlayerPosition.LW, 29, 82, "ENG")
    )),
    ClubSeed("nfo", "نوتنغهام فورست", "NFO", "epl", "ENG", 0xFFDD0000, 0xFFFFFFFF, 82f, 80, "سيتي غراوند", 78, listOf(
        st("مورغان غيبس وايت", 10, PlayerPosition.AM, 26, 82, "ENG")
    )),
    ClubSeed("ful", "فولهام", "FUL", "epl", "ENG", 0xFFFFFFFF, 0xFF111827, 68f, 78, "كرافن كوتيج", 77),
    ClubSeed("bou", "بورنموث", "BOU", "epl", "ENG", 0xFFDA291C, 0xFF000000, 64f, 77, "فيتاليتي", 76),
    ClubSeed("bre_epl", "برينتفورد", "BRE", "epl", "ENG", 0xFFE30613, 0xFFFFFFFF, 66f, 77, "جي تك كوميونيتي", 76),
    ClubSeed("cry", "كريستال بالاس", "CRY", "epl", "ENG", 0xFF1B458F, 0xFFC4122E, 68f, 78, "سيلهرست بارك", 77, listOf(
        st("إيبيريشي إيزي", 10, PlayerPosition.AM, 28, 82, "ENG")
    )),
    ClubSeed("eve", "إيفرتون", "EVE", "epl", "ENG", 0xFF003399, 0xFFFFFFFF, 65f, 79, "براملي مور دوك", 77),
    ClubSeed("lee", "ليدز يونايتد", "LEE", "epl", "ENG", 0xFFFFFFFF, 0xFF1D428A, 62f, 78, "إيلاند رود", 76),
    ClubSeed("sun", "سندرلاند", "SUN", "epl", "ENG", 0xFFEB172B, 0xFFFFFFFF, 56f, 76, "ملعب النور", 75),
    ClubSeed("cov", "كوفنتري سيتي", "COV", "epl", "ENG", 0xFF00AEEF, 0xFFFFFFFF, 46f, 74, "سي بي إس أرينا", 74),
    ClubSeed("ips", "إيبسويتش تاون", "IPS", "epl", "ENG", 0xFF3A64A3, 0xFFFFFFFF, 48f, 75, "بورتمان رود", 74),
    ClubSeed("hul", "هال سيتي", "HUL", "epl", "ENG", 0xFFF5A12D, 0xFF000000, 42f, 73, "إم كيه إم ستاديوم", 73),

    // ================= 2. SPANISH LA LIGA (20 clubs) =================
    ClubSeed("rma", "ريال مدريد", "RMA", "laliga", "ESP", 0xFFF8FAFC, 0xFFF5C542, 230f, 97, "سانتياغو برنابيو", 88, listOf(
        st("كيليان مبابي", 9, PlayerPosition.ST, 27, 93, "FRA"),
        st("جود بيلينغهام", 5, PlayerPosition.AM, 23, 91, "ENG"),
        st("فينيسيوس جونيور", 7, PlayerPosition.LW, 26, 91, "BRA"),
        st("فيديريكو فالفيردي", 8, PlayerPosition.CM, 28, 89, "ESP"),
        st("ترينت ألكسندر أرنولد", 12, PlayerPosition.RB, 28, 88, "ENG"),
        st("برناردو سيلفا", 20, PlayerPosition.CM, 32, 87, "POR"),
        st("إبراهيما كوناتي", 4, PlayerPosition.CB, 27, 86, "FRA"),
        st("يان ديوماندي", 18, PlayerPosition.CB, 20, 84, "FRA"),
        st("مارك كوكورييا", 15, PlayerPosition.LB, 28, 84, "ESP"),
        st("دينزل دومفريس", 2, PlayerPosition.RB, 30, 84, "NED"),
        st("تيبو كورتوا", 1, PlayerPosition.GK, 34, 89, "BEL"),
        st("إيدر ميليتاو", 3, PlayerPosition.CB, 28, 86, "BRA")
    )),
    ClubSeed("bar", "برشلونة", "BAR", "laliga", "ESP", 0xFFA50044, 0xFF004D98, 140f, 95, "سبوتيفاي كامب نو", 86, listOf(
        st("لامين يامال", 19, PlayerPosition.RW, 19, 90, "ESP"),
        st("بيدري", 8, PlayerPosition.CM, 23, 89, "ESP"),
        st("غافي", 6, PlayerPosition.CM, 22, 85, "ESP"),
        st("رافينيا", 11, PlayerPosition.LW, 29, 88, "BRA"),
        st("أنتوني غوردون", 10, PlayerPosition.LW, 25, 85, "ENG"),
        st("غابرييل جيسوس", 9, PlayerPosition.ST, 29, 83, "BRA"),
        st("روبرت ليفاندوفسكي", 19, PlayerPosition.ST, 38, 85, "POL"),
        st("باو كوبارسي", 2, PlayerPosition.CB, 19, 84, "ESP")
    )),
    ClubSeed("atm", "أتلتيكو مدريد", "ATM", "laliga", "ESP", 0xFFCB3524, 0xFFFFFFFF, 125f, 89, "ميتروبوليتانو", 83, listOf(
        st("خوليان ألفاريز", 19, PlayerPosition.ST, 26, 88, "ARG"),
        st("أنطوان غريزمان", 7, PlayerPosition.AM, 35, 85, "FRA"),
        st("يان أوبلاك", 13, PlayerPosition.GK, 33, 87, "ESP")
    )),
    ClubSeed("ath", "أتلتيك بيلباو", "ATH", "laliga", "ESP", 0xFFEE2523, 0xFFFFFFFF, 80f, 83, "سان ماميس", 80, listOf(
        st("نيكو ويليامز", 10, PlayerPosition.LW, 24, 86, "ESP"),
        st("أوناي سيمون", 1, PlayerPosition.GK, 29, 84, "ESP")
    )),
    ClubSeed("rso", "ريال سوسيداد", "RSO", "laliga", "ESP", 0xFF0067B1, 0xFFFFFFFF, 72f, 80, "ريالي أرينا", 79, listOf(
        st("مارتين زوبيمندي", 4, PlayerPosition.DM, 27, 84, "ESP"),
        st("ميكيل أويارزابال", 10, PlayerPosition.ST, 29, 82, "ESP")
    )),
    ClubSeed("vil", "فياريال", "VIL", "laliga", "ESP", 0xFFFFE600, 0xFF005187, 74f, 81, "لا سيراميكا", 79),
    ClubSeed("bet", "ريال بيتيس", "BET", "laliga", "ESP", 0xFF00954C, 0xFFFFFFFF, 68f, 80, "بينيتو فيامارين", 78, listOf(
        st("إيسكو", 22, PlayerPosition.AM, 34, 82, "ESP")
    )),
    ClubSeed("sev", "إشبيلية", "SEV", "laliga", "ESP", 0xFFFFFFFF, 0xFFD0102A, 62f, 80, "سانشيز بيزخوان", 78),
    ClubSeed("val", "فالنسيا", "VAL", "laliga", "ESP", 0xFFFFFFFF, 0xFF000000, 56f, 79, "ميستايا", 77),
    ClubSeed("cel", "سيلتا فيغو", "CEL", "laliga", "ESP", 0xFF8AC3EE, 0xFFFFFFFF, 46f, 76, "بالايدوس", 76),
    ClubSeed("osa", "أوساسونا", "OSA", "laliga", "ESP", 0xFF0A346F, 0xFFD91A21, 44f, 76, "إل سادار", 76),
    ClubSeed("ray", "رايو فاليكانو", "RAY", "laliga", "ESP", 0xFFFFFFFF, 0xFFE53027, 38f, 74, "فاييكاس", 75),
    ClubSeed("get", "خيتافي", "GET", "laliga", "ESP", 0xFF005999, 0xFFFFFFFF, 38f, 74, "كوليسيوم", 75),
    ClubSeed("esp", "إسبانيول", "ESP", "laliga", "ESP", 0xFF007FC8, 0xFFFFFFFF, 40f, 75, "آر سي دي إي", 75),
    ClubSeed("ala", "ديبورتيفو ألافيس", "ALA", "laliga", "ESP", 0xFF00529F, 0xFFFFFFFF, 34f, 73, "مينديزوروزا", 74),
    ClubSeed("leg", "ليغانيس", "LEG", "laliga", "ESP", 0xFF0055A4, 0xFFFFFFFF, 32f, 72, "بوتاركي", 73),
    ClubSeed("lev_es", "ليفانتي", "LEV", "laliga", "ESP", 0xFF004C99, 0xFFBB0A30, 34f, 73, "سيوتات دي فالنسيا", 74),
    ClubSeed("rsa", "راسينغ سانتاندير", "RAC", "laliga", "ESP", 0xFF009B4D, 0xFFFFFFFF, 34f, 74, "إل ساردينيرو", 74),
    ClubSeed("dep", "ديبورتيفو لاكورونيا", "DEP", "laliga", "ESP", 0xFF0055A4, 0xFFFFFFFF, 38f, 75, "ريازور", 74),
    ClubSeed("alm", "ألميريا", "ALM", "laliga", "ESP", 0xFFEE1119, 0xFFFFFFFF, 40f, 74, "باور هورس", 74),

    // ================= 3. ITALIAN SERIE A (20 clubs) =================
    ClubSeed("int", "إنتر ميلان", "INT", "seriea", "ITA", 0xFF010E80, 0xFF000000, 125f, 91, "جوزيبي مياتزا", 85, listOf(
        st("لاوتارو مارتينيز", 10, PlayerPosition.ST, 29, 89, "ARG"),
        st("نيكولو باريلا", 23, PlayerPosition.CM, 29, 88, "ITA"),
        st("أليساندرو باستوني", 95, PlayerPosition.CB, 27, 87, "ITA"),
        st("هاكان تشالهان أوغلو", 20, PlayerPosition.DM, 32, 86, "TUR")
    )),
    ClubSeed("acm", "إيه سي ميلان", "ACM", "seriea", "ITA", 0xFFFB090B, 0xFF000000, 120f, 89, "سان سيرو", 83, listOf(
        st("رافائيل لياو", 10, PlayerPosition.LW, 27, 87, "POR"),
        st("غونسالو راموس", 9, PlayerPosition.ST, 25, 84, "POR"),
        st("ثيو هيرنانديز", 19, PlayerPosition.LB, 29, 86, "FRA"),
        st("مايك مانيان", 16, PlayerPosition.GK, 31, 87, "FRA")
    )),
    ClubSeed("juv", "يوفنتوس", "JUV", "seriea", "ITA", 0xFFFFFFFF, 0xFF111827, 130f, 89, "أليانز تورينو", 83, listOf(
        st("دوشان فلاهوفيتش", 9, PlayerPosition.ST, 26, 85, "ITA"),
        st("كينان ييلدز", 10, PlayerPosition.AM, 21, 84, "TUR"),
        st("بريمر", 3, PlayerPosition.CB, 29, 86, "BRA")
    )),
    ClubSeed("nap", "نابولي", "NAP", "seriea", "ITA", 0xFF12A0D7, 0xFFFFFFFF, 110f, 86, "دييغو مارادونا", 82, listOf(
        st("سكوت مكتومناي", 8, PlayerPosition.CM, 29, 83, "ENG"),
        st("روميلو لوكاكو", 11, PlayerPosition.ST, 33, 83, "BEL")
    )),
    ClubSeed("ata", "أتالانتا", "ATA", "seriea", "ITA", 0xFF1E71B8, 0xFF000000, 88f, 84, "جيويس بيرغامو", 81, listOf(
        st("أديمولا لوكمان", 11, PlayerPosition.LW, 29, 84, "NGA")
    )),
    ClubSeed("rom", "روما", "ROM", "seriea", "ITA", 0xFF8E1F2F, 0xFFF0BC42, 88f, 84, "الأولمبيكو", 80, listOf(
        st("باولو ديبالا", 21, PlayerPosition.AM, 33, 85, "ARG")
    )),
    ClubSeed("laz", "لاتسيو", "LAZ", "seriea", "ITA", 0xFF87D8F7, 0xFFFFFFFF, 76f, 82, "الأولمبيكو", 79),
    ClubSeed("fio", "فيورنتينا", "FIO", "seriea", "ITA", 0xFF482E92, 0xFFFFFFFF, 72f, 81, "أرتيميو فرانكي", 79),
    ClubSeed("bol", "بولونيا", "BOL", "seriea", "ITA", 0xFF1A2F48, 0xFFA21C26, 66f, 80, "ريناتو دال آرا", 78),
    ClubSeed("tor", "تورينو", "TOR", "seriea", "ITA", 0xFF8A1E03, 0xFFFFFFFF, 50f, 77, "أولمبيكو تورينو", 76),
    ClubSeed("udi", "أودينيزي", "UDI", "seriea", "ITA", 0xFF000000, 0xFFFFFFFF, 44f, 76, "بلو إينرجي", 75),
    ClubSeed("gen", "جنوى", "GEN", "seriea", "ITA", 0xFFAE1919, 0xFF003A70, 44f, 76, "لويجي فيراريس", 75),
    ClubSeed("como", "كومو", "COM", "seriea", "ITA", 0xFF0055A4, 0xFFFFFFFF, 75f, 77, "جوزيبي سينياغا", 76),
    ClubSeed("par", "بارما", "PAR", "seriea", "ITA", 0xFFFFD100, 0xFF003A70, 42f, 75, "إنيو تارديني", 75),
    ClubSeed("cag", "كالياري", "CAG", "seriea", "ITA", 0xFFA51E2E, 0xFF00205B, 36f, 74, "أونيبول دوموس", 74),
    ClubSeed("lec", "ليتشي", "LEC", "seriea", "ITA", 0xFFFFDF00, 0xFFE30613, 34f, 73, "فيا ديل ماري", 74),
    ClubSeed("emp", "إمبولي", "EMP", "seriea", "ITA", 0xFF00579C, 0xFFFFFFFF, 32f, 73, "كارلو كاستيلاني", 73),
    ClubSeed("ven", "فينيزيا", "VEN", "seriea", "ITA", 0xFF000000, 0xFFEA580C, 34f, 73, "بير لويجي بينزو", 73),
    ClubSeed("fro", "فروزينوني", "FRO", "seriea", "ITA", 0xFFFFD100, 0xFF0033A0, 32f, 72, "بينيتو ستيربي", 73),
    ClubSeed("mon", "مونزا", "MON", "seriea", "ITA", 0xFFE30613, 0xFFFFFFFF, 36f, 73, "يو باور ستاديوم", 73),

    // ================= 4. GERMAN BUNDESLIGA (18 clubs) =================
    ClubSeed("fcb", "بايرن ميونخ", "FCB", "bundesliga", "GER", 0xFFDC052D, 0xFFFFFFFF, 180f, 94, "أليانز أرينا", 86, listOf(
        st("جمال موسيالا", 42, PlayerPosition.AM, 23, 91, "GER"),
        st("هاري كين", 9, PlayerPosition.ST, 33, 90, "ENG"),
        st("جوشوا كيميش", 6, PlayerPosition.DM, 31, 88, "GER"),
        st("ألفونسو ديفيز", 19, PlayerPosition.LB, 26, 86, "GER"),
        st("مايكل أوليسيه", 17, PlayerPosition.RW, 24, 85, "FRA")
    )),
    ClubSeed("lev", "باير ليفركوزن", "B04", "bundesliga", "GER", 0xFFE32221, 0xFF000000, 115f, 87, "باي أرينا", 82, listOf(
        st("غرانيت تشاكا", 34, PlayerPosition.DM, 34, 85, "GER"),
        st("أليخاندرو غريمالدو", 20, PlayerPosition.LB, 31, 85, "ESP")
    )),
    ClubSeed("bvb", "بوروسيا دورتموند", "BVB", "bundesliga", "GER", 0xFFFDE100, 0xFF000000, 108f, 87, "سيغنال إيدونا بارك", 82, listOf(
        st("غريغور كوبيل", 1, PlayerPosition.GK, 29, 86, "GER"),
        st("سيرهو غيراسي", 9, PlayerPosition.ST, 30, 84, "FRA"),
        st("كريم أديمي", 27, PlayerPosition.RW, 24, 82, "GER")
    )),
    ClubSeed("rbl", "لايبزيغ", "RBL", "bundesliga", "GER", 0xFFDD0741, 0xFFFFFFFF, 105f, 84, "ريد بول أرينا", 81, listOf(
        st("تشافي سيمونز", 10, PlayerPosition.AM, 23, 86, "NED"),
        st("لويس أوبيندا", 11, PlayerPosition.ST, 26, 84, "BEL")
    )),
    ClubSeed("vfb", "شتوتغارت", "VFB", "bundesliga", "GER", 0xFFFFFFFF, 0xFFE32219, 74f, 81, "إم إتش بي أرينا", 79),
    ClubSeed("sge", "آينتراخت فرانكفورت", "SGE", "bundesliga", "GER", 0xFFE1000F, 0xFF000000, 78f, 80, "دويتشه بنك بارك", 78),
    ClubSeed("scf", "فرايبورغ", "SCF", "bundesliga", "GER", 0xFF000000, 0xFFEF0107, 56f, 78, "أوروبا بارك", 77),
    ClubSeed("tsg", "هوفنهايم", "TSG", "bundesliga", "GER", 0xFF1961B5, 0xFFFFFFFF, 50f, 77, "بريزيرو أرينا", 76),
    ClubSeed("svw", "فيردر بريمن", "SVW", "bundesliga", "GER", 0xFF1D9053, 0xFFFFFFFF, 44f, 77, "فيزر شتاديون", 76),
    ClubSeed("bmg", "بوروسيا مونشنغلادباخ", "BMG", "bundesliga", "GER", 0xFFFFFFFF, 0xFF000000, 48f, 77, "بوروسيا بارك", 76),
    ClubSeed("m05", "ماينز 05", "M05", "bundesliga", "GER", 0xFFC3141E, 0xFFFFFFFF, 42f, 76, "ميوا أرينا", 75),
    ClubSeed("fca", "أوغسبورغ", "FCA", "bundesliga", "GER", 0xFFBA3733, 0xFF006F3C, 38f, 75, "دبليو دبليو كيه أرينا", 74),
    ClubSeed("fcu", "يونيون برلين", "FCU", "bundesliga", "GER", 0xFFEB1923, 0xFFFFFFFF, 42f, 76, "آن دير ألتن فورستراي", 75),
    ClubSeed("boc", "بوخوم", "BOC", "bundesliga", "GER", 0xFF005CA9, 0xFFFFFFFF, 30f, 73, "فونوفيا رور", 73),
    ClubSeed("kie", "هولشتاين كيل", "KSV", "bundesliga", "GER", 0xFF005CA9, 0xFFE30613, 28f, 72, "هولشتاين شتاديون", 72),
    ClubSeed("s04", "شالكه 04", "S04", "bundesliga", "GER", 0xFF004D9D, 0xFFFFFFFF, 48f, 77, "فيلتينس أرينا", 75),
    ClubSeed("elv", "إلفيرسبيرغ", "ELV", "bundesliga", "GER", 0xFFFFFFFF, 0xFF000000, 26f, 71, "فالشتاديون", 72),
    ClubSeed("scp_de", "بادربورن 07", "SCP", "bundesliga", "GER", 0xFF0055A4, 0xFF000000, 28f, 72, "هوم ديلوكس أرينا", 73),

    // ================= 5. FRENCH LIGUE 1 (18 clubs) =================
    ClubSeed("psg", "باريس سان جيرمان", "PSG", "ligue1", "FRA", 0xFF004170, 0xFFDA291C, 215f, 94, "حديقة الأمراء", 86, listOf(
        st("أشرف حكيمي", 2, PlayerPosition.RB, 28, 88, "MAR"),
        st("عثمان ديمبيلي", 10, PlayerPosition.RW, 29, 88, "FRA"),
        st("خفيتشا كفاراتسخيليا", 7, PlayerPosition.LW, 25, 87, "ITA"),
        st("فيتينيا", 17, PlayerPosition.CM, 26, 87, "POR"),
        st("دوناروما", 99, PlayerPosition.GK, 27, 88, "ITA"),
        st("وارن زائير إيمري", 33, PlayerPosition.CM, 20, 83, "FRA")
    )),
    ClubSeed("asm", "موناكو", "ASM", "ligue1", "FRA", 0xFFE51B22, 0xFFFFFFFF, 90f, 83, "لويس الثاني", 80),
    ClubSeed("om", "أولمبيك مارسيليا", "OM", "ligue1", "FRA", 0xFF2FAEE0, 0xFFFFFFFF, 84f, 83, "فيلودروم", 80, listOf(
        st("ماسون غرينوود", 10, PlayerPosition.RW, 25, 82, "ENG")
    )),
    ClubSeed("ol", "أولمبيك ليون", "OL", "ligue1", "FRA", 0xFF0E4194, 0xFFDA291C, 72f, 81, "غروباما ستاديوم", 79),
    ClubSeed("lil", "ليل", "LIL", "ligue1", "FRA", 0xFFE01E13, 0xFF243778, 70f, 80, "بيير موروا", 78),
    ClubSeed("nic", "نيس", "OGC", "ligue1", "FRA", 0xFF000000, 0xFFE30613, 62f, 79, "أليانز ريفييرا", 78),
    ClubSeed("rcl", "لانس", "RCL", "ligue1", "FRA", 0xFFEC1C24, 0xFFFFF200, 58f, 79, "بولارت ديليليس", 77),
    ClubSeed("ren", "ستاد رين", "SRFC", "ligue1", "FRA", 0xFFE41E26, 0xFF000000, 62f, 79, "روازون بارك", 77),
    ClubSeed("sb29", "ستاد بريست", "SB29", "ligue1", "FRA", 0xFFE30613, 0xFFFFFFFF, 44f, 76, "فرانسيس لو بليه", 76),
    ClubSeed("str", "ستراسبورغ", "RCSA", "ligue1", "FRA", 0xFF009FE3, 0xFFFFFFFF, 50f, 76, "دي لا مينو", 75),
    ClubSeed("tfc", "تولوز", "TFC", "ligue1", "FRA", 0xFF512D6D, 0xFFFFFFFF, 40f, 75, "مونيسيبال تولوز", 75),
    ClubSeed("sdr", "ستاد ريمس", "SDR", "ligue1", "FRA", 0xFFE30613, 0xFFFFFFFF, 38f, 75, "أوغست ديلاون", 74),
    ClubSeed("mhsc", "مونبلييه", "MHSC", "ligue1", "FRA", 0xFF00205B, 0xFFFF6600, 34f, 74, "لا موسون", 74),
    ClubSeed("aja", "أوكسير", "AJA", "ligue1", "FRA", 0xFF0055A4, 0xFFFFFFFF, 32f, 74, "آبي ديشان", 74),
    ClubSeed("sco", "أنجيه", "SCO", "ligue1", "FRA", 0xFF000000, 0xFFFFFFFF, 28f, 72, "رايموند كوبا", 73),
    ClubSeed("hac", "لوهافر", "HAC", "ligue1", "FRA", 0xFF00205B, 0xFF60A5FA, 28f, 72, "أوسيان ستاديوم", 73),
    ClubSeed("est", "تروا", "EST", "ligue1", "FRA", 0xFF0055A4, 0xFFFFFFFF, 34f, 73, "ستاد دو لوب", 73),
    ClubSeed("lmf", "لو مان", "LMF", "ligue1", "FRA", 0xFFD91E18, 0xFFFFD100, 26f, 71, "إم إم أرينا", 72)
)
