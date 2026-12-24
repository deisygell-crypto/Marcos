package com.example.sm27.data

import com.example.sm27.model.PlayerPosition

private fun stE(name: String, num: Int, pos: PlayerPosition, age: Int, ovr: Int, cc: String? = null) =
    StarSeed(name, num, pos, age, ovr, cc)

/**
 * Complete 2026/27 Portugal & Netherlands — BOTH Tier 1 & Tier 2 (68 clubs total across 4 leagues).
 */
internal val euroExtraClubs: List<ClubSeed> = listOf(
    // ================= 19. LIGA PORTUGAL (18 clubs) =================
    ClubSeed("ben", "بنفيكا", "SLB", "pt", "POR", 0xFFE83030, 0xFFFFFFFF, 98f, 85, "النور لشبونة", 81, listOf(
        stE("أنخيل دي ماريا", 11, PlayerPosition.RW, 38, 82, "ARG"),
        stE("أوركون كوكتشو", 10, PlayerPosition.CM, 25, 82, "TUR")
    )),
    ClubSeed("scp", "سبورتينغ لشبونة", "SCP", "pt", "POR", 0xFF008057, 0xFFFFFFFF, 90f, 84, "خوسيه ألفالادي", 80, listOf(
        stE("بيدرو غونسالفيس", 8, PlayerPosition.AM, 28, 83, "POR"),
        stE("مورتن هيولماند", 42, PlayerPosition.DM, 27, 82, "POR")
    )),
    ClubSeed("por", "بورتو", "FCP", "pt", "POR", 0xFF00428C, 0xFFFFFFFF, 88f, 84, "دراغاو", 80, listOf(
        stE("ديوغو كوستا", 99, PlayerPosition.GK, 27, 86, "POR"),
        stE("سامو أوموروديون", 9, PlayerPosition.ST, 22, 82, "ESP")
    )),
    ClubSeed("bra", "سبورتينغ براغا", "SCB", "pt", "POR", 0xFFC8102E, 0xFFFFFFFF, 44f, 79, "البلدي براغا", 76),
    ClubSeed("vit", "فيتوريا غيماريش", "VSC", "pt", "POR", 0xFFFFFFFF, 0xFF000000, 28f, 75, "أفونسو هنريكيس", 73),
    ClubSeed("fam", "فاماليكاو", "FAM", "pt", "POR", 0xFF1D4ED8, 0xFFFFFFFF, 18f, 72, "فاماليكاو", 71),
    ClubSeed("rio", "ريو آفي", "RIO", "pt", "POR", 0xFF00843D, 0xFFFFFFFF, 18f, 72, "دوس أركوس", 71),
    ClubSeed("mor", "موريرينسي", "MOR", "pt", "POR", 0xFF00843D, 0xFFFFFFFF, 16f, 71, "باركي دي ألميدا", 71),
    ClubSeed("cas", "كاسا بيا", "CPAC", "pt", "POR", 0xFF000000, 0xFFFFFFFF, 16f, 71, "ريو مايور", 70),
    ClubSeed("scl", "سانتا كلارا", "SCL", "pt", "POR", 0xFFDC2626, 0xFFFFFFFF, 16f, 71, "ساو ميغيل", 71),
    ClubSeed("est_pt", "إشتوريل برايا", "EST", "pt", "POR", 0xFFFFD100, 0xFF0033A0, 16f, 71, "أنتونيو كويمبرا", 70),
    ClubSeed("gil", "جيل فيسنتي", "GIL", "pt", "POR", 0xFFDC2626, 0xFF0033A0, 15f, 70, "سيدادي بارسيلوس", 70),
    ClubSeed("aro", "أروكا", "ARO", "pt", "POR", 0xFFFFD100, 0xFF0033A0, 14f, 70, "البلدي أروكا", 70),
    ClubSeed("nac", "ناسيونال ماديرا", "NAC", "pt", "POR", 0xFF000000, 0xFFFFFFFF, 14f, 70, "ماديرا", 69),
    ClubSeed("ea_pt", "إستريلا أمادورا", "CFE", "pt", "POR", 0xFFDC2626, 0xFF00843D, 14f, 70, "خوسيه غوميش", 69),
    ClubSeed("boa", "بوافيستا", "BFC", "pt", "POR", 0xFF000000, 0xFFFFFFFF, 16f, 71, "بيسا", 70),
    ClubSeed("mar_pt", "ماريتيمو", "CSM", "pt", "POR", 0xFF00843D, 0xFFDC2626, 18f, 72, "دوس باريروس", 71),
    ClubSeed("acv", "أكاديميكو فيزيو", "ACV", "pt", "POR", 0xFF000000, 0xFFFFFFFF, 16f, 71, "فونتيلو", 70),

    // ================= 20. LIGA PORTUGAL 2 (16 clubs) =================
    ClubSeed("ton", "تونديلا", "CDT", "pt2", "POR", 0xFFFFD100, 0xFF00843D, 13f, 69, "جواو كاردوسو", 68),
    ClubSeed("avs", "إيه في إس", "AVS", "pt2", "POR", 0xFFDC2626, 0xFFFFFFFF, 13f, 68, "فيلا داس آفيس", 68),
    ClubSeed("far_pt", "فارينسي", "SCF", "pt2", "POR", 0xFF000000, 0xFFFFFFFF, 14f, 69, "ساو لويس", 68),
    ClubSeed("cha", "تشافيس", "GDC", "pt2", "POR", 0xFF7F1D1D, 0xFF0033A0, 12f, 68, "مانويل برانكو", 67),
    ClubSeed("prt", "بورتيمونينسي", "PSC", "pt2", "POR", 0xFF000000, 0xFFFFFFFF, 12f, 68, "بورتيماو", 67),
    ClubSeed("viz", "فيزيلا", "FCV", "pt2", "POR", 0xFF0055A4, 0xFFFFFFFF, 12f, 68, "فيزيلا", 67),
    ClubSeed("pac", "باسوش دي فيريرا", "FCP", "pt2", "POR", 0xFFFFD100, 0xFF00843D, 11f, 67, "كابيتال دو موفيل", 67),
    ClubSeed("lei_pt", "أونياو دي ليريا", "UDL", "pt2", "POR", 0xFFDC2626, 0xFFFFFFFF, 11f, 67, "ماغالهايس بيسوا", 67),
    ClubSeed("lei_x", "ليكسويش", "LSC", "pt2", "POR", 0xFFDC2626, 0xFFFFFFFF, 10f, 66, "دو مار", 66),
    ClubSeed("tor_pt", "تورينسي", "SCU", "pt2", "POR", 0xFF0033A0, 0xFFDC2626, 10f, 66, "مانويل ماركيس", 66),
    ClubSeed("pen_pt", "بينافيل", "FCP", "pt2", "POR", 0xFFDC2626, 0xFF000000, 9f, 65, "25 أبريل", 65),
    ClubSeed("fei", "فاييرينسي", "CDF", "pt2", "POR", 0xFF0055A4, 0xFFFFFFFF, 9f, 65, "ماركولينو كاسترو", 65),
    ClubSeed("maf", "مافرا", "CDM", "pt2", "POR", 0xFFFFD100, 0xFF00843D, 9f, 65, "مافرا", 65),
    ClubSeed("oli", "أوليفيرينسي", "UDO", "pt2", "POR", 0xFFDC2626, 0xFF0033A0, 8f, 64, "كارلوس أوسوريو", 64),
    ClubSeed("fel", "فيلغيراس", "FCF", "pt2", "POR", 0xFF0033A0, 0xFFDC2626, 8f, 64, "دكتور ماتشادو", 64),
    ClubSeed("alv", "ألفيركا", "FCA", "pt2", "POR", 0xFFDC2626, 0xFF0033A0, 10f, 66, "ألفيركا", 66),

    // ================= 21. EREDIVISIE (Netherlands Tier 1 — 18 clubs) =================
    ClubSeed("psv", "آيندهوفن", "PSV", "nl", "NED", 0xFFED1C24, 0xFFFFFFFF, 80f, 83, "فيليبس ستاديوم", 79),
    ClubSeed("ajx", "أياكس أمستردام", "AJX", "nl", "NED", 0xFFD2122E, 0xFFFFFFFF, 90f, 84, "يوهان كرويف أرينا", 80),
    ClubSeed("fey", "فينورد", "FEY", "nl", "NED", 0xFFE30613, 0xFFFFFFFF, 72f, 81, "دي كويب", 78),
    ClubSeed("az", "إيه زد ألكمار", "AZ", "nl", "NED", 0xFFDA291C, 0xFFFFFFFF, 44f, 77, "آفاس ستاديوم", 75),
    ClubSeed("twe", "تفينتي", "TWE", "nl", "NED", 0xFFE01E26, 0xFFFFFFFF, 34f, 76, "دي غرولش فيسته", 74),
    ClubSeed("utr", "أوتريخت", "UTR", "nl", "NED", 0xFFDC2626, 0xFFFFFFFF, 26f, 74, "غالغنفارد", 73),
    ClubSeed("gae", "غو أهيد إيغلز", "GAE", "nl", "NED", 0xFFDC2626, 0xFFFFD100, 20f, 72, "دي أديلارسهورست", 71),
    ClubSeed("nec", "نيميخن", "NEC", "nl", "NED", 0xFFDC2626, 0xFF00843D, 20f, 72, "دي غوفيرت", 71),
    ClubSeed("hee", "هيرنفين", "HEE", "nl", "NED", 0xFF0055A4, 0xFFFFFFFF, 22f, 73, "آبي لينسترا", 71),
    ClubSeed("spa", "سبارتا روتردام", "SPA", "nl", "NED", 0xFFDC2626, 0xFFFFFFFF, 18f, 71, "هيت كاستيل", 71),
    ClubSeed("pec", "زفوله", "PEC", "nl", "NED", 0xFF0055A4, 0xFFFFFFFF, 16f, 70, "ماك بارك", 70),
    ClubSeed("gro", "غرونينغن", "GRO", "nl", "NED", 0xFF00843D, 0xFFFFFFFF, 18f, 71, "يوروبورغ", 71),
    ClubSeed("for_nl", "فورتونا سيتارد", "FOR", "nl", "NED", 0xFFFFD100, 0xFF00843D, 16f, 70, "فورتونا سيتارد", 70),
    ClubSeed("alm_nl", "ألمير سيتي", "ALM", "nl", "NED", 0xFFDC2626, 0xFF000000, 15f, 69, "يانمار ستاديوم", 69),
    ClubSeed("rkc", "آر كي سي فالفيك", "RKC", "nl", "NED", 0xFFFFD100, 0xFF0055A4, 14f, 69, "مانديميكرز", 69),
    ClubSeed("ado", "أدو دين هاغ", "ADO", "nl", "NED", 0xFF00843D, 0xFFFFD100, 20f, 72, "بينغو إينرجي", 71),
    ClubSeed("cam", "كامبور", "CAM", "nl", "NED", 0xFFFFD100, 0xFF0055A4, 16f, 70, "كوي ستاديوم", 70),
    ClubSeed("wil", "فيليم 2", "WIL", "nl", "NED", 0xFFDC2626, 0xFF0055A4, 18f, 71, "كونينغ فيليم", 70),

    // ================= 22. EERSTE DIVISIE (Netherlands Tier 2 — 16 clubs) =================
    ClubSeed("vol", "فولندام", "VOL", "nl2", "NED", 0xFFEA580C, 0xFF000000, 13f, 69, "كراس ستاديوم", 68),
    ClubSeed("nac_nl", "ناك بريدا", "NAC", "nl2", "NED", 0xFFFFD100, 0xFF000000, 14f, 70, "رات فيرليخ", 68),
    ClubSeed("her_nl", "هيراكليس ألميلو", "HER", "nl2", "NED", 0xFF000000, 0xFFFFFFFF, 14f, 70, "أسيتو ستاديوم", 68),
    ClubSeed("exc", "إكسلسيور", "EXC", "nl2", "NED", 0xFFDC2626, 0xFF000000, 12f, 68, "فان دونج أند دي رو", 67),
    ClubSeed("vit_nl", "فيتيسه أرنهيم", "VIT", "nl2", "NED", 0xFFFFD100, 0xFF000000, 13f, 70, "غيلريدوم", 67),
    ClubSeed("gra_nl", "دي غرافشاب", "DGR", "nl2", "NED", 0xFF0055A4, 0xFFFFFFFF, 11f, 67, "دي فايفربيرغ", 67),
    ClubSeed("dor", "دوردريخت", "DOR", "nl2", "NED", 0xFF00843D, 0xFFFFFFFF, 10f, 66, "إم سكورز", 66),
    ClubSeed("rod_nl", "رودا جي سي", "RJC", "nl2", "NED", 0xFFFFD100, 0xFF000000, 11f, 67, "باركستاد ليمبورغ", 66),
    ClubSeed("emm", "إممن", "EMM", "nl2", "NED", 0xFFDC2626, 0xFFFFFFFF, 11f, 67, "دي أودي ميرديك", 66),
    ClubSeed("dbo", "دين بوش", "FDB", "nl2", "NED", 0xFF0055A4, 0xFFFFFFFF, 9f, 65, "دي فليرت", 65),
    ClubSeed("hel", "هيلموند سبورت", "HEL", "nl2", "NED", 0xFFDC2626, 0xFF000000, 9f, 65, "جي إس ستاديون", 65),
    ClubSeed("tel", "تيلستار", "TEL", "nl2", "NED", 0xFFFFFFFF, 0xFF0055A4, 9f, 65, "711 ستاديون", 65),
    ClubSeed("vvv", "فينلو", "VVV", "nl2", "NED", 0xFFFFD100, 0xFF000000, 10f, 66, "دي كويل", 66),
    ClubSeed("mvv", "ماستريخت", "MVV", "nl2", "NED", 0xFFDC2626, 0xFFFFFFFF, 9f, 65, "دي غوسيلت", 65),
    ClubSeed("ein", "إف سي آيندهوفن", "FCE", "nl2", "NED", 0xFF0055A4, 0xFFFFFFFF, 9f, 65, "يان لاورز", 65),
    ClubSeed("top", "توب أوس", "TOP", "nl2", "NED", 0xFFDC2626, 0xFFFFFFFF, 8f, 64, "فرانس هيسن", 64)
)
