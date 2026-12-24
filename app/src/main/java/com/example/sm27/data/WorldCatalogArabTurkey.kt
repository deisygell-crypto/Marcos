package com.example.sm27.data

import com.example.sm27.model.PlayerPosition

private fun stA(name: String, num: Int, pos: PlayerPosition, age: Int, ovr: Int, cc: String? = null) =
    StarSeed(name, num, pos, age, ovr, cc)

/**
 * Complete 2026/27 Arab & Turkish Leagues — BOTH Tier 1 & Tier 2 (140 clubs total across 8 leagues):
 * Iraq (20+14), Egypt (20+16), Saudi Arabia (18+18), Turkey (18+16).
 */
internal val arabTurkeyClubs: List<ClubSeed> = listOf(
    // ================= 11. IRAQI STARS LEAGUE (دوري نجوم العراق — 20 clubs) =================
    ClubSeed("shor", "الشرطة العراقي", "SHO", "iq", "IRQ", 0xFF009B4D, 0xFFFFFFFF, 26f, 80, "ملعب الشعب الدولي", 76, listOf(
        stA("أيمن حسين", 9, PlayerPosition.ST, 30, 81, "IRQ"),
        stA("مهند علي ميمي", 10, PlayerPosition.ST, 26, 79, "IRQ"),
        stA("أحمد باسل", 1, PlayerPosition.GK, 30, 77, "IRQ"),
        stA("أمير العماري", 16, PlayerPosition.CM, 29, 78, "IRQ")
    )),
    ClubSeed("quwa", "القوة الجوية", "QUW", "iq", "IRQ", 0xFF0057A8, 0xFFF5C542, 24f, 79, "ملعب المدينة الدولي", 75, listOf(
        stA("إبراهيم بايش", 8, PlayerPosition.CM, 26, 80, "IRQ"),
        stA("علي جاسم", 7, PlayerPosition.LW, 22, 82, "IRQ"),
        stA("سعد ناطق", 2, PlayerPosition.CB, 32, 76, "IRQ")
    )),
    ClubSeed("zawr", "الزوراء", "ZAW", "iq", "IRQ", 0xFFFFFFFF, 0xFF111827, 22f, 78, "ملعب الزوراء", 74, listOf(
        stA("جلال حسن", 12, PlayerPosition.GK, 35, 77, "IRQ"),
        stA("حسن عبد الكريم", 11, PlayerPosition.RW, 27, 77, "IRQ")
    )),
    ClubSeed("tala", "الطلبة", "TAL", "iq", "IRQ", 0xFF1D4ED8, 0xFFFFFFFF, 18f, 75, "ملعب الشعب", 72),
    ClubSeed("zakh", "زاخو", "ZAK", "iq", "IRQ", 0xFFD91E18, 0xFFFFFFFF, 17f, 74, "ملعب زاخو الدولي", 72),
    ClubSeed("duho", "دهوك", "DUH", "iq", "IRQ", 0xFFFFD100, 0xFF0033A0, 17f, 74, "ملعب دهوك الدولي", 72),
    ClubSeed("erbl", "أربيل", "ERB", "iq", "IRQ", 0xFFF5C542, 0xFF111827, 16f, 73, "ملعب فرانسو حريري", 71),
    ClubSeed("mina", "الميناء البصري", "MIN", "iq", "IRQ", 0xFF0284C7, 0xFFFFFFFF, 15f, 72, "ملعب الميناء الأولمبي", 71),
    ClubSeed("naft", "النفط", "NAF", "iq", "IRQ", 0xFF00843D, 0xFFFFFFFF, 14f, 71, "ملعب الساحر أحمد راضي", 70),
    ClubSeed("kahr", "الكهرباء", "KAH", "iq", "IRQ", 0xFFFFD100, 0xFF000000, 13f, 71, "ملعب الزوراء", 70),
    ClubSeed("karm", "الكرمة", "KRM", "iq", "IRQ", 0xFFEA580C, 0xFF111827, 14f, 71, "ملعب الرمادي", 70),
    ClubSeed("newr", "نوروز", "NEW", "iq", "IRQ", 0xFFD91E18, 0xFFFFD100, 13f, 70, "ملعب نوروز", 69),
    ClubSeed("kark", "الكرخ", "KRK", "iq", "IRQ", 0xFFFFD100, 0xFF111827, 12f, 70, "ملعب الساحر أحمد راضي", 69),
    ClubSeed("nmay", "نفط ميسان", "NMY", "iq", "IRQ", 0xFFD91E18, 0xFFFFFFFF, 12f, 70, "ملعب ميسان الأولمبي", 69),
    ClubSeed("karb", "كربلاء", "KRB", "iq", "IRQ", 0xFF0055A4, 0xFFFFFFFF, 11f, 69, "ملعب كربلاء الدولي", 69),
    ClubSeed("diya", "ديالى", "DIY", "iq", "IRQ", 0xFFEA580C, 0xFF000000, 10f, 68, "ملعب ديالى", 68),
    ClubSeed("ghar", "الغراف", "GHR", "iq", "IRQ", 0xFF00843D, 0xFFFFFFFF, 9f, 68, "ملعب الناصرية الدولي", 68),
    ClubSeed("jola", "الجولان", "JOL", "iq", "IRQ", 0xFF1D4ED8, 0xFFFFFFFF, 9f, 67, "ملعب الفلوجة", 67),
    ClubSeed("ghaz", "غاز الشمال", "GHS", "iq", "IRQ", 0xFF0055A4, 0xFFFFD100, 9f, 67, "ملعب كركوك الأولمبي", 67),
    ClubSeed("mosu", "الموصل", "MOS", "iq", "IRQ", 0xFF009B4D, 0xFFFFFFFF, 10f, 68, "ملعب الموصل", 68),

    // ================= 12. IRAQ FIRST DIVISION (دوري الدرجة الأولى العراقي د2 — 14 clubs) =================
    ClubSeed("naja", "النجف", "NJF", "iq2", "IRQ", 0xFF0055A4, 0xFFFFFFFF, 11f, 70, "ملعب النجف الدولي", 68),
    ClubSeed("nwas", "نفط الوسط", "NWS", "iq2", "IRQ", 0xFFD91E18, 0xFF000000, 10f, 69, "ملعب النجف الدولي", 67),
    ClubSeed("nbas", "نفط البصرة", "NBS", "iq2", "IRQ", 0xFFD91E18, 0xFFFFFFFF, 10f, 69, "ملعب الفيحاء", 67),
    ClubSeed("qasm", "القاسم", "QAS", "iq2", "IRQ", 0xFF0055A4, 0xFFFFFFFF, 8f, 67, "ملعب الكفل", 66),
    ClubSeed("hudo", "الحدود", "HUD", "iq2", "IRQ", 0xFF00843D, 0xFFFFFFFF, 8f, 67, "ملعب التاجي", 66),
    ClubSeed("sina", "الصناعة", "SIN", "iq2", "IRQ", 0xFF0055A4, 0xFFFFD100, 7f, 66, "ملعب الصناعة", 65),
    ClubSeed("aman", "أمانة بغداد", "AMA", "iq2", "IRQ", 0xFF00843D, 0xFFFFFFFF, 9f, 68, "ملعب أمانة بغداد", 66),
    ClubSeed("masf", "مصافي الوسط", "MSF", "iq2", "IRQ", 0xFFD91E18, 0xFFFFFFFF, 7f, 65, "ملعب المصافي", 65),
    ClubSeed("pesh", "البيشمركة", "PSH", "iq2", "IRQ", 0xFF00843D, 0xFFFFD100, 7f, 65, "ملعب السليمانية", 65),
    ClubSeed("sula", "السليمانية", "SUL", "iq2", "IRQ", 0xFFD91E18, 0xFFFFFFFF, 7f, 65, "ملعب السليمانية", 64),
    ClubSeed("rama", "الرمادي", "RAM", "iq2", "IRQ", 0xFF1E3A8A, 0xFFFFFFFF, 7f, 65, "ملعب الرمادي", 64),
    ClubSeed("sama", "السماوة", "SMW", "iq2", "IRQ", 0xFF0055A4, 0xFFFFFFFF, 6f, 64, "ملعب السماوة", 64),
    ClubSeed("nasi", "الناصرية", "NAS", "iq2", "IRQ", 0xFF00843D, 0xFFFFFFFF, 6f, 64, "ملعب الناصرية", 64),
    ClubSeed("diwa", "الديوانية", "DIW", "iq2", "IRQ", 0xFFD91E18, 0xFFFFFFFF, 6f, 64, "ملعب الديوانية", 64),

    // ================= 13. EGYPTIAN PREMIER LEAGUE (الدوري المصري الممتاز — 20 clubs) =================
    ClubSeed("ahly", "الأهلي المصري", "AHL", "eg", "EGY", 0xFFE30613, 0xFFF5C542, 62f, 85, "استاد القاهرة الدولي", 79, listOf(
        stA("محمد الشناوي", 1, PlayerPosition.GK, 37, 81, "EGY"),
        stA("إمام عاشور", 22, PlayerPosition.CM, 28, 82, "EGY"),
        stA("حسين الشحات", 14, PlayerPosition.RW, 34, 79, "EGY"),
        stA("وسام أبو علي", 9, PlayerPosition.ST, 27, 81, "EGY"),
        stA("ياسر إبراهيم", 6, PlayerPosition.CB, 33, 78, "EGY")
    )),
    ClubSeed("zama", "الزمالك", "ZAM", "eg", "EGY", 0xFFFFFFFF, 0xFFE30613, 40f, 82, "استاد القاهرة الدولي", 77, listOf(
        stA("أحمد سيد زيزو", 25, PlayerPosition.RW, 30, 83, "EGY"),
        stA("مصطفى فتحي", 11, PlayerPosition.AM, 32, 78, "EGY"),
        stA("أحمد فتوح", 13, PlayerPosition.LB, 28, 79, "EGY")
    )),
    ClubSeed("pyra", "بيراميدز", "PYR", "eg", "EGY", 0xFF1E3A8A, 0xFF38BDF8, 48f, 81, "ملعب الدفاع الجوي", 77, listOf(
        stA("رمضان صبحي", 10, PlayerPosition.LW, 29, 79, "EGY"),
        stA("إبراهيم عادل", 30, PlayerPosition.LW, 25, 81, "EGY")
    )),
    ClubSeed("masr", "المصري البورسعيدي", "MAS", "eg", "EGY", 0xFF00843D, 0xFFFFFFFF, 20f, 75, "استاد بورسعيد", 73),
    ClubSeed("smou", "سموحة", "SMO", "eg", "EGY", 0xFF0284C7, 0xFFFFFFFF, 15f, 72, "برج العرب", 71),
    ClubSeed("enpp", "إنبي", "ENP", "eg", "EGY", 0xFF0F172A, 0xFF38BDF8, 13f, 71, "بتروسبورت", 71),
    ClubSeed("cera", "سيراميكا كليوباترا", "CER", "eg", "EGY", 0xFF991B1B, 0xFFFFD100, 18f, 73, "استاد المقاولون", 72),
    ClubSeed("mods", "مودرن سبورت", "MOD", "eg", "EGY", 0xFFDC2626, 0xFF000000, 16f, 72, "استاد السلام", 72),
    ClubSeed("nbek", "البنك الأهلي", "NBE", "eg", "EGY", 0xFF00843D, 0xFFFFD100, 15f, 71, "استاد القاهرة", 71),
    ClubSeed("itta", "الاتحاد السكندري", "ITH", "eg", "EGY", 0xFF00843D, 0xFFFFFFFF, 15f, 73, "استاد الإسكندرية", 71),
    ClubSeed("zed", "زد إف سي", "ZED", "eg", "EGY", 0xFF00843D, 0xFF111827, 20f, 72, "استاد القاهرة", 72),
    ClubSeed("tgae", "طلائع الجيش", "TGS", "eg", "EGY", 0xFFDC2626, 0xFF000000, 12f, 70, "جهاز الرياضة", 70),
    ClubSeed("moka", "المقاولون العرب", "MOK", "eg", "EGY", 0xFFFFD100, 0xFF000000, 12f, 71, "استاد المقاولون", 70),
    ClubSeed("ghaz_eg", "غزل المحلة", "GHM", "eg", "EGY", 0xFF38BDF8, 0xFFFFFFFF, 11f, 70, "استاد المحلة", 70),
    ClubSeed("goun", "الجونة", "GOU", "eg", "EGY", 0xFFFFFFFF, 0xFF000000, 11f, 69, "استاد خالد بشارة", 69),
    ClubSeed("wdeg", "وادي دجلة", "WDG", "eg", "EGY", 0xFFFFD100, 0xFF000000, 12f, 70, "استاد السلام", 69),
    ClubSeed("petr", "بتروجت", "PET", "eg", "EGY", 0xFF0055A4, 0xFFD91E18, 12f, 70, "بتروسبورت", 69),
    ClubSeed("qana", "القناة", "QAN", "eg", "EGY", 0xFF0055A4, 0xFFFFFFFF, 10f, 68, "استاد القناة", 68),
    ClubSeed("abuq", "أبو قير للأسمدة", "ABQ", "eg", "EGY", 0xFF00843D, 0xFFFFFFFF, 9f, 67, "استاد أبو قير", 68),
    ClubSeed("asyp", "بترول أسيوط", "ASY", "eg", "EGY", 0xFFDC2626, 0xFF0033A0, 9f, 67, "استاد أسيوط", 67),

    // ================= 14. EGYPTIAN SECOND DIVISION (دوري المحترفين المصري د2 — 16 clubs) =================
    ClubSeed("isma", "الإسماعيلي", "ISM", "eg2", "EGY", 0xFFFFD100, 0xFF0033A0, 14f, 75, "استاد الإسماعيلية", 71),
    ClubSeed("phrc", "فاركو", "PHA", "eg2", "EGY", 0xFFEA580C, 0xFF000000, 12f, 69, "حرس الحدود", 69),
    ClubSeed("hara", "حرس الحدود", "HAR", "eg2", "EGY", 0xFFDC2626, 0xFFFFFFFF, 10f, 69, "المكس", 68),
    ClubSeed("bala", "بلدية المحلة", "BAL", "eg2", "EGY", 0xFFDC2626, 0xFFFFFFFF, 9f, 68, "استاد المحلة", 67),
    ClubSeed("dakh", "الداخلية", "DAK", "eg2", "EGY", 0xFF0055A4, 0xFFFFFFFF, 9f, 67, "استاد الشرطة", 67),
    ClubSeed("ters", "الترسانة", "TER", "eg2", "EGY", 0xFF0055A4, 0xFFFFFFFF, 9f, 69, "ميت عقبة", 67),
    ClubSeed("mans", "المنصورة", "MNS", "eg2", "EGY", 0xFFEA580C, 0xFF000000, 8f, 68, "استاد المنصورة", 66),
    ClubSeed("tant", "طنطا", "TAN", "eg2", "EGY", 0xFFFFD100, 0xFF0033A0, 8f, 67, "استاد طنطا", 66),
    ClubSeed("sekk", "السكة الحديد", "SEK", "eg2", "EGY", 0xFFDC2626, 0xFFFFFFFF, 8f, 66, "السكة الحديد", 66),
    ClubSeed("suez", "منتخب السويس", "SUZ", "eg2", "EGY", 0xFF0055A4, 0xFFFFFFFF, 8f, 66, "استاد السويس", 66),
    ClubSeed("lavi", "لافيينا", "LAV", "eg2", "EGY", 0xFF0055A4, 0xFFFFD100, 8f, 66, "بني سويف", 66),
    ClubSeed("prox", "بروكسي", "PRX", "eg2", "EGY", 0xFF1E3A8A, 0xFFFFFFFF, 7f, 65, "استاد الإسكندرية", 65),
    ClubSeed("raya", "راية", "RAY", "eg2", "EGY", 0xFF00843D, 0xFFFFFFFF, 7f, 65, "حرس الحدود", 65),
    ClubSeed("kahi", "كهرباء الإسماعيلية", "KIS", "eg2", "EGY", 0xFF0055A4, 0xFFFFD100, 7f, 65, "الإسماعيلية", 65),
    ClubSeed("deke", "دكرنس", "DEK", "eg2", "EGY", 0xFFDC2626, 0xFFFFFFFF, 6f, 64, "استاد دكرنس", 64),
    ClubSeed("spor", "سبورتنج", "SPT", "eg2", "EGY", 0xFF00843D, 0xFFFFFFFF, 7f, 65, "استاد سبورتنج", 64),

    // ================= 15. SAUDI PRO LEAGUE (دوري روشن السعودي — 18 clubs) =================
    ClubSeed("hil", "الهلال السعودي", "HIL", "sa", "KSA", 0xFF0033A0, 0xFFFFFFFF, 180f, 89, "المملكة أرينا", 84, listOf(
        stA("سالم الدوسري", 29, PlayerPosition.LW, 35, 83, "KSA"),
        stA("ألكسندر ميتروفيتش", 9, PlayerPosition.ST, 32, 85, "KSA"),
        stA("غابرييل مارتينيلي", 11, PlayerPosition.LW, 25, 85, "BRA"),
        stA("روبن نيفيز", 8, PlayerPosition.DM, 29, 86, "POR"),
        stA("سيرغي ميلينكوفيتش", 22, PlayerPosition.CM, 31, 86, "ITA"),
        stA("ياسين بونو", 37, PlayerPosition.GK, 35, 86, "MAR")
    )),
    ClubSeed("nas", "النصر السعودي", "NAS", "sa", "KSA", 0xFFFFD100, 0xFF0033A0, 160f, 86, "الأول بارك", 82, listOf(
        stA("كريستيانو رونالدو", 7, PlayerPosition.ST, 41, 87, "POR"),
        stA("ساديو ماني", 10, PlayerPosition.LW, 34, 84, "NGA"),
        stA("أوتافيو", 25, PlayerPosition.AM, 31, 83, "POR"),
        stA("مارسيلو بروزوفيتش", 77, PlayerPosition.DM, 34, 83, "ITA")
    )),
    ClubSeed("itt", "الاتحاد السعودي", "ITT", "sa", "KSA", 0xFFF5C542, 0xFF000000, 135f, 84, "الجوهرة المشعة", 81, listOf(
        stA("كريم بنزيما", 9, PlayerPosition.ST, 39, 85, "FRA"),
        stA("نغولو كانتي", 7, PlayerPosition.DM, 35, 84, "FRA"),
        stA("حسام عوار", 8, PlayerPosition.CM, 28, 82, "ALG")
    )),
    ClubSeed("ahl_sa", "الأهلي السعودي", "AHL", "sa", "KSA", 0xFF00843D, 0xFFFFFFFF, 130f, 84, "مدينة الملك عبدالله", 81, listOf(
        stA("رياض محرز", 7, PlayerPosition.RW, 35, 84, "ALG"),
        stA("إيفان توني", 17, PlayerPosition.ST, 30, 82, "ENG")
    )),
    ClubSeed("qad", "القادسية", "QAD", "sa", "KSA", 0xFFDC2626, 0xFFFACC15, 85f, 80, "الأمير محمد بن فهد", 78),
    ClubSeed("shab", "الشباب", "SHB", "sa", "KSA", 0xFFFFFFFF, 0xFF111827, 70f, 79, "ملعب الشباب", 77),
    ClubSeed("etti", "الاتفاق", "ETT", "sa", "KSA", 0xFF00843D, 0xFFDC2626, 56f, 77, "إيغو ستاديوم", 75),
    ClubSeed("taaw", "التعاون", "TAA", "sa", "KSA", 0xFFFFD100, 0xFF0033A0, 46f, 76, "مدينة الملك عبدالله بريدة", 74),
    ClubSeed("neom", "نيوم", "NEO", "sa", "KSA", 0xFF0EA5E9, 0xFF0F172A, 95f, 78, "ملعب نيوم", 76),
    ClubSeed("fath", "الفتح", "FAT", "sa", "KSA", 0xFF0055A4, 0xFFFFFFFF, 34f, 74, "ملعب الفتح", 73),
    ClubSeed("fayh", "الفيحاء", "FAY", "sa", "KSA", 0xFFEA580C, 0xFF0055A4, 28f, 72, "مدينة المجمعة", 72),
    ClubSeed("khal", "الخليج", "KHL", "sa", "KSA", 0xFF00843D, 0xFFFFD100, 26f, 72, "الأمير محمد بن فهد", 71),
    ClubSeed("riya", "الرياض", "RIY", "sa", "KSA", 0xFFDC2626, 0xFF000000, 24f, 71, "الأمير فيصل بن فهد", 71),
    ClubSeed("khol", "الخلود", "KHO", "sa", "KSA", 0xFF00843D, 0xFFD91E18, 24f, 71, "ملعب الحزم", 71),
    ClubSeed("haze", "الحزم", "HAZ", "sa", "KSA", 0xFF0033A0, 0xFFFFD100, 22f, 70, "ملعب الحزم", 70),
    ClubSeed("abha", "أبها", "ABH", "sa", "KSA", 0xFF0055A4, 0xFFFFFFFF, 22f, 70, "الأمير سلطان بن عبدالعزيز", 70),
    ClubSeed("fais", "الفيصلي", "FAI", "sa", "KSA", 0xFF7F1D1D, 0xFFFFFFFF, 22f, 70, "مدينة المجمعة", 70),
    ClubSeed("diri", "الدرعية", "DIR", "sa", "KSA", 0xFF006C35, 0xFFF5C542, 32f, 72, "ملعب الدرعية", 72),

    // ================= 16. SAUDI FIRST DIVISION / YELO (دوري يلو السعودي د2 — 18 clubs) =================
    ClubSeed("damc", "ضمك", "DAM", "sa2", "KSA", 0xFFFFD100, 0xFFDC2626, 20f, 71, "ملعب ضمك", 70),
    ClubSeed("wehd", "الوحدة", "WEH", "sa2", "KSA", 0xFFDC2626, 0xFFFFFFFF, 22f, 72, "الشرائع", 70),
    ClubSeed("okhd", "الأخدود", "OKH", "sa2", "KSA", 0xFF0055A4, 0xFFFFFFFF, 16f, 69, "الأمير هذلول", 69),
    ClubSeed("orob", "العروبة", "ORO", "sa2", "KSA", 0xFFFFD100, 0xFF0033A0, 15f, 68, "ملعب العروبة", 68),
    ClubSeed("raed", "الرائد", "RAE", "sa2", "KSA", 0xFFDC2626, 0xFF000000, 18f, 70, "مدينة الملك عبدالله بريدة", 69),
    ClubSeed("jaba", "الجبلين", "JAB", "sa2", "KSA", 0xFF7F1D1D, 0xFFFFFFFF, 14f, 68, "الأمير عبدالعزيز بن مساعد", 68),
    ClubSeed("bati", "الباطن", "BAT", "sa2", "KSA", 0xFF38BDF8, 0xFF000000, 14f, 68, "ملعب الباطن", 67),
    ClubSeed("adal", "العدالة", "ADA", "sa2", "KSA", 0xFF0055A4, 0xFFDC2626, 13f, 67, "الأمير عبدالله بن جلوي", 67),
    ClubSeed("arab", "العربي السعودي", "ARB", "sa2", "KSA", 0xFFDC2626, 0xFFFFFFFF, 13f, 67, "عنيزة", 67),
    ClubSeed("buki", "البكيرية", "BUK", "sa2", "KSA", 0xFF7E22CE, 0xFFFFFFFF, 11f, 66, "ملعب البكيرية", 66),
    ClubSeed("jedd", "جدة", "JED", "sa2", "KSA", 0xFF0055A4, 0xFFDC2626, 12f, 67, "الملك عبدالله", 66),
    ClubSeed("jand", "الجندل", "JAN", "sa2", "KSA", 0xFF0055A4, 0xFFFFFFFF, 10f, 65, "العروبة", 65),
    ClubSeed("zulf", "الزلفي", "ZUL", "sa2", "KSA", 0xFFEA580C, 0xFF000000, 10f, 65, "ملعب الزلفي", 65),
    ClubSeed("najm", "النجمة", "NAJ", "sa2", "KSA", 0xFF00843D, 0xFFFFFFFF, 10f, 65, "عنيزة", 65),
    ClubSeed("safa", "الصفا", "SAF", "sa2", "KSA", 0xFF0055A4, 0xFFFFD100, 10f, 65, "صفوى", 65),
    ClubSeed("ain", "العين السعودي", "AIN", "sa2", "KSA", 0xFF00843D, 0xFFFFD100, 10f, 65, "الباحة", 65),
    ClubSeed("ohod", "أحد", "OHO", "sa2", "KSA", 0xFFFFD100, 0xFF000000, 11f, 66, "الأمير محمد بن عبدالعزيز", 65),
    ClubSeed("haje", "هجر", "HAJ", "sa2", "KSA", 0xFF0055A4, 0xFFFFFFFF, 11f, 66, "الأمير عبدالله بن جلوي", 65),

    // ================= 17. TURKISH SÜPER LIG (الدوري التركي الممتاز — 18 clubs) =================
    ClubSeed("gal", "غلطة سراي", "GAL", "tr", "TUR", 0xFFA90432, 0xFFFDB912, 88f, 85, "رامس بارك", 81, listOf(
        stA("فيكتور أوسيمين", 45, PlayerPosition.ST, 27, 88, "NGA"),
        stA("ماورو إيكاردي", 9, PlayerPosition.ST, 33, 84, "ARG"),
        stA("لوكاس توريرا", 34, PlayerPosition.DM, 30, 82, "ARG")
    )),
    ClubSeed("fen", "فنربخشة", "FEN", "tr", "TUR", 0xFF00205B, 0xFFFED100, 80f, 84, "شوكرو ساراج أوغلو", 80, listOf(
        stA("يوسف النصيري", 19, PlayerPosition.ST, 29, 82, "MAR"),
        stA("فريد", 35, PlayerPosition.CM, 33, 82, "BRA")
    )),
    ClubSeed("bes", "بشكتاش", "BJK", "tr", "TUR", 0xFF000000, 0xFFFFFFFF, 58f, 81, "توبراس ستاديوم", 78, listOf(
        stA("رافا سيلفا", 27, PlayerPosition.AM, 33, 81, "POR")
    )),
    ClubSeed("tra", "طرابزون سبور", "TS", "tr", "TUR", 0xFF800020, 0xFF38BDF8, 44f, 78, "بابارا بارك", 76),
    ClubSeed("bas_tr", "إسطنبول باشاك شهير", "IBB", "tr", "TUR", 0xFFEA580C, 0xFF1E3A8A, 34f, 76, "فاتح تريم", 74),
    ClubSeed("sam_tr", "سامسون سبور", "SAM", "tr", "TUR", 0xFFDC2626, 0xFFFFFFFF, 26f, 74, "سامسون 19 مايو", 73),
    ClubSeed("eyup", "أيوب سبور", "EYU", "tr", "TUR", 0xFF7E22CE, 0xFFFFD100, 26f, 73, "أيوب ستاديوم", 72),
    ClubSeed("gozt", "غوزتيبي", "GOZ", "tr", "TUR", 0xFFFFD100, 0xFFDC2626, 26f, 73, "غورسل أكسل", 72),
    ClubSeed("kon", "قونيا سبور", "KON", "tr", "TUR", 0xFF00843D, 0xFFFFFFFF, 24f, 73, "قونيا بيوك شهير", 72),
    ClubSeed("kas", "قاسم باشا", "KAS", "tr", "TUR", 0xFF0033A0, 0xFFFFFFFF, 22f, 72, "رجب طيب أردوغان", 71),
    ClubSeed("riz", "ريزا سبور", "RIZ", "tr", "TUR", 0xFF00843D, 0xFF0033A0, 22f, 72, "ديدي ستاديوم", 71),
    ClubSeed("gaz", "غازي عنتاب", "GFK", "tr", "TUR", 0xFFDC2626, 0xFF000000, 20f, 71, "كاليون ستاديوم", 71),
    ClubSeed("siv", "سيفاس سبور", "SIV", "tr", "TUR", 0xFFDC2626, 0xFFFFFFFF, 20f, 71, "نيو 4 سبتمبر", 71),
    ClubSeed("ala_tr", "ألانيا سبور", "ALA", "tr", "TUR", 0xFFEA580C, 0xFF00843D, 22f, 72, "غين أوبجي", 71),
    ClubSeed("hat", "هاتاي سبور", "HAT", "tr", "TUR", 0xFF7F1D1D, 0xFFFFFFFF, 18f, 70, "مرسين ستاديوم", 70),
    ClubSeed("erzu", "إيرزوروم سبور", "ERZ", "tr", "TUR", 0xFF0055A4, 0xFFFFFFFF, 20f, 71, "كازيم كارابكير", 71),
    ClubSeed("amed", "آمد سبور", "AMD", "tr", "TUR", 0xFF00843D, 0xFFDC2626, 20f, 71, "ديار بكر", 71),
    ClubSeed("cor_tr", "تشوروم", "COR", "tr", "TUR", 0xFFDC2626, 0xFF000000, 18f, 70, "تشوروم سيتي", 70),

    // ================= 18. TFF 1. LIG (الدوري التركي د2 — 16 clubs) =================
    ClubSeed("ant", "أنطاليا سبور", "ANT", "tr2", "TUR", 0xFFDC2626, 0xFFFFFFFF, 20f, 72, "كوريندون أيرلاينز", 71),
    ClubSeed("kay", "قيصري سبور", "KAY", "tr2", "TUR", 0xFFFFD100, 0xFFDC2626, 18f, 71, "قادر هاس", 70),
    ClubSeed("kar", "فاتح كاراغومروك", "FKG", "tr2", "TUR", 0xFFDC2626, 0xFF000000, 18f, 71, "أولمبي أتاتورك", 70),
    ClubSeed("ank", "أنقرة غوجو", "ANK", "tr2", "TUR", 0xFFFFD100, 0xFF00205B, 16f, 71, "إيريمان", 69),
    ClubSeed("koc", "كوجالي سبور", "KOC", "tr2", "TUR", 0xFF00843D, 0xFF000000, 16f, 70, "كوجالي ستاديوم", 69),
    ClubSeed("sak", "سكاريا سبور", "SAK", "tr2", "TUR", 0xFF00843D, 0xFF000000, 15f, 69, "نيو سكاريا", 69),
    ClubSeed("gen_tr", "غنتشلربيرليغي", "GEN", "tr2", "TUR", 0xFFDC2626, 0xFF000000, 14f, 69, "إيريمان", 68),
    ClubSeed("ada", "أضنة ديمير سبور", "ADS", "tr2", "TUR", 0xFF0033A0, 0xFF38BDF8, 16f, 70, "نيو أضنة", 69),
    ClubSeed("bod", "بودروم سبور", "BOD", "tr2", "TUR", 0xFF00843D, 0xFFFFFFFF, 14f, 68, "بودروم إيلتشي", 68),
    ClubSeed("pen", "بنديك سبور", "PEN", "tr2", "TUR", 0xFFDC2626, 0xFFFFFFFF, 14f, 68, "بنديك ستاديوم", 68),
    ClubSeed("ist", "إسطنبول سبور", "IST", "tr2", "TUR", 0xFFFFD100, 0xFF000000, 12f, 67, "إسنيورت", 67),
    ClubSeed("umr", "عمرانية سبور", "UMR", "tr2", "TUR", 0xFFDC2626, 0xFFFFFFFF, 12f, 67, "عمرانية", 67),
    ClubSeed("bol_tr", "بولو سبور", "BOL", "tr2", "TUR", 0xFFDC2626, 0xFFFFFFFF, 11f, 66, "بولو أتاتورك", 66),
    ClubSeed("man_tr", "مانيسا", "MAN", "tr2", "TUR", 0xFF000000, 0xFFFFFFFF, 11f, 66, "مانيسا 19 مايو", 66),
    ClubSeed("ban_tr", "بانديرما سبور", "BAN", "tr2", "TUR", 0xFF7F1D1D, 0xFFFFFFFF, 12f, 67, "بانديرما 17 سبتمبر", 67),
    ClubSeed("igd", "إغدير إف كيه", "IGD", "tr2", "TUR", 0xFF00843D, 0xFFFFFFFF, 13f, 67, "إغدير سيتي", 67)
)
