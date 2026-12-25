package com.example.guardbot.telegram

import com.example.guardbot.data.GroupConfigEntity

object TelegramKeyboardBuilder {

    fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    fun privateStartKeyboard(botUsername: String, channelUrl: String = ""): List<List<InlineButton>> {
        val rows = mutableListOf<List<InlineButton>>()
        if (botUsername.isNotBlank()) {
            rows += listOf(
                InlineButton(
                    text = "أضفني إلى مجموعتك",
                    url = "https://t.me/$botUsername?startgroup=true"
                )
            )
            rows += listOf(
                InlineButton(
                    text = "أضفني إلى قناتك",
                    url = "https://t.me/$botUsername?startchannel=true"
                )
            )
        }
        rows += listOf(
            InlineButton("الأوامر والشرح", callbackData = "pm:help:main"),
            InlineButton("حالة البوت", callbackData = "pm:status")
        )
        rows += listOf(
            InlineButton("مميزات الحماية", callbackData = "pm:features")
        )
        if (channelUrl.startsWith("http") || channelUrl.startsWith("https")) {
            rows += listOf(InlineButton("قناة التحديثات", url = channelUrl))
        }
        return rows
    }

    fun mainPanelText(group: GroupConfigEntity): String {
        val statusIcon = if (group.isActivated) "مفعّلة" else "معطّلة"
        return buildString {
            appendLine("<b>لوحة تحكم الحماية</b>")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("المجموعة: <b>${escapeHtml(group.title)}</b>")
            appendLine("الآيدي: <code>${group.chatId}</code>")
            appendLine("الحالة: <b>$statusIcon</b>")
            appendLine("الأوامر: <b>${if (group.adminOnlyCommands) "للمدير والمشرفين فقط" else "للجميع"}</b>")
            appendLine("الأعضاء: <b>${group.memberCount}</b> | المخالفات الممنوعة: <b>${group.totalBlockedActions}</b>")
            appendLine("━━━━━━━━━━━━━━━━")
            append("اختر القسم للتحكم الكامل عبر الأزرار (إعدادات معزولة لهذه المجموعة فقط):")
        }
    }

    fun mainPanelKeyboard(group: GroupConfigEntity): List<List<InlineButton>> {
        val c = group.chatId
        val activeBtn = if (group.isActivated) "الحماية: مفعلة (تعطيل)" else "الحماية: معطلة (تفعيل)"
        return listOf(
            listOf(InlineButton(activeBtn, callbackData = "p:$c:toggle_active")),
            listOf(
                InlineButton("الأقفال (1)", callbackData = "p:$c:locks1"),
                InlineButton("الأقفال (2)", callbackData = "p:$c:locks2")
            ),
            listOf(
                InlineButton("الفلود والتكرار", callbackData = "p:$c:flood"),
                InlineButton("نظام الإنذارات", callbackData = "p:$c:warns")
            ),
            listOf(
                InlineButton("الترحيب والكابتشا", callbackData = "p:$c:welcome"),
                InlineButton("الاشتراك الإجباري", callbackData = "p:$c:forcesub")
            ),
            listOf(
                InlineButton("الكلمات والردود", callbackData = "p:$c:filters"),
                InlineButton("الأوامر والرتب", callbackData = "p:$c:help")
            ),
            listOf(
                InlineButton("قفل الكل", callbackData = "p:$c:lock_all"),
                InlineButton("فتح الكل", callbackData = "p:$c:unlock_all")
            ),
            listOf(
                InlineButton("تحديث", callbackData = "p:$c:main"),
                InlineButton("إغلاق", callbackData = "p:$c:close")
            )
        )
    }

    private fun lockBtn(chatId: Long, label: String, locked: Boolean, field: String, page: String): InlineButton {
        val state = if (locked) "مقفول" else "مفتوح"
        return InlineButton("$label: $state", callbackData = "l:$chatId:$field:$page")
    }

    fun locksPage1Text(group: GroupConfigEntity): String =
        "<b>أقفال الحماية — الصفحة 1</b>\nالمجموعة: <b>${escapeHtml(group.title)}</b>\nاضغط على أي زر للتبديل الفوري بين القفل والفتح:"

    fun locksPage1Keyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                lockBtn(c, "الروابط", g.lockLinks, "links", "locks1"),
                lockBtn(c, "المعرفات", g.lockUsernames, "usernames", "locks1")
            ),
            listOf(
                lockBtn(c, "التوجيه", g.lockForward, "forward", "locks1"),
                lockBtn(c, "الصور", g.lockPhotos, "photos", "locks1")
            ),
            listOf(
                lockBtn(c, "الفيديو", g.lockVideos, "videos", "locks1"),
                lockBtn(c, "الملصقات", g.lockStickers, "stickers", "locks1")
            ),
            listOf(
                lockBtn(c, "المتحركات", g.lockAnimations, "animations", "locks1"),
                lockBtn(c, "البصمات", g.lockVoice, "voice", "locks1")
            ),
            listOf(
                lockBtn(c, "الصوتيات", g.lockAudio, "audio", "locks1"),
                lockBtn(c, "الملفات", g.lockDocuments, "documents", "locks1")
            ),
            listOf(
                lockBtn(c, "جهات الاتصال", g.lockContacts, "contacts", "locks1"),
                lockBtn(c, "الموقع", g.lockLocation, "location", "locks1")
            ),
            listOf(
                InlineButton("الصفحة 2", callbackData = "p:$c:locks2"),
                InlineButton("رجوع", callbackData = "p:$c:main")
            )
        )
    }

    fun locksPage2Text(group: GroupConfigEntity): String =
        "<b>أقفال الحماية — الصفحة 2</b>\nالمجموعة: <b>${escapeHtml(group.title)}</b>\nإعدادات متقدمة للدردشة والرسائل:"

    fun locksPage2Keyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                lockBtn(c, "الدردشة", g.lockAllChat, "allchat", "locks2"),
                lockBtn(c, "البوتات", g.lockBots, "bots", "locks2")
            ),
            listOf(
                lockBtn(c, "التعديل", g.lockEdits, "edits", "locks2"),
                lockBtn(c, "الهاشتاق", g.lockHashtags, "hashtags", "locks2")
            ),
            listOf(
                lockBtn(c, "الاستفتاء", g.lockPolls, "polls", "locks2"),
                lockBtn(c, "الألعاب", g.lockGames, "games", "locks2")
            ),
            listOf(
                lockBtn(c, "الكلايش", g.lockLongMessages, "long", "locks2"),
                lockBtn(c, "الإنلاين", g.lockInlineBots, "inline", "locks2")
            ),
            listOf(
                lockBtn(c, "الإنجليزية", g.lockEnglish, "english", "locks2"),
                lockBtn(c, "الأرقام", g.lockNumbers, "numbers", "locks2")
            ),
            listOf(
                lockBtn(c, "حذف الدخول", g.lockJoinService, "join", "locks2"),
                lockBtn(c, "حذف المغادرة", g.lockLeaveService, "leave", "locks2")
            ),
            listOf(
                lockBtn(c, "النص المخفي", g.lockSpoiler, "spoiler", "locks2")
            ),
            listOf(
                InlineButton("الصفحة 1", callbackData = "p:$c:locks1"),
                InlineButton("رجوع", callbackData = "p:$c:main")
            )
        )
    }

    fun floodText(g: GroupConfigEntity): String = buildString {
        appendLine("<b>مكافحة التكرار والفلود</b>")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("الحالة: <b>${if (g.antiFloodEnabled) "مفعّل" else "معطّل"}</b>")
        appendLine("الحد الأقصى: <b>${g.floodMaxMessages} رسائل</b> خلال <b>${g.floodWindowSeconds} ثوانٍ</b>")
        appendLine("العقوبة: <b>${actionAr(g.floodAction)}</b>")
        appendLine("مدة الكتم: <b>${g.floodMuteMinutes} دقيقة</b>")
    }

    fun floodKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton(
                    if (g.antiFloodEnabled) "إيقاف مانع الفلود" else "تفعيل مانع الفلود",
                    callbackData = "f:$c:toggle"
                )
            ),
            listOf(
                InlineButton("3 رسائل", callbackData = "f:$c:max:3"),
                InlineButton("5 رسائل", callbackData = "f:$c:max:5"),
                InlineButton("8 رسائل", callbackData = "f:$c:max:8")
            ),
            listOf(
                InlineButton("حذف", callbackData = "f:$c:act:delete"),
                InlineButton("تحذير", callbackData = "f:$c:act:warn"),
                InlineButton("كتم", callbackData = "f:$c:act:mute"),
                InlineButton("حظر", callbackData = "f:$c:act:ban")
            ),
            listOf(InlineButton("رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun warnsText(g: GroupConfigEntity): String = buildString {
        appendLine("<b>نظام التحذيرات والإنذارات</b>")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("الحد الأقصى قبل العقوبة: <b>${g.maxWarnings} إنذارات</b>")
        appendLine("العقوبة التلقائية: <b>${actionAr(g.warnAction)}</b>")
        appendLine("مدة الكتم عند الوصول للحد: <b>${g.warnMuteMinutes} دقيقة</b>")
    }

    fun warnsKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton("2 إنذار", callbackData = "w:$c:max:2"),
                InlineButton("3 إنذارات", callbackData = "w:$c:max:3"),
                InlineButton("5 إنذارات", callbackData = "w:$c:max:5")
            ),
            listOf(
                InlineButton("كتم", callbackData = "w:$c:act:mute"),
                InlineButton("طرد", callbackData = "w:$c:act:kick"),
                InlineButton("حظر", callbackData = "w:$c:act:ban")
            ),
            listOf(InlineButton("رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun welcomeText(g: GroupConfigEntity): String = buildString {
        appendLine("<b>إعدادات الترحيب والكابتشا</b>")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("الترحيب: <b>${if (g.welcomeEnabled) "مفعّل" else "معطّل"}</b>")
        appendLine("الترحيب بصورة: <b>${if (g.welcomeWithPhoto) "مفعّل" else "معطّل"}</b>")
        appendLine("رسالة الوداع: <b>${if (g.farewellEnabled) "مفعّل" else "معطّل"}</b>")
        appendLine("التحقق بالكابتشا: <b>${if (g.captchaEnabled) "مفعّل (${g.captchaTimeoutSeconds}ث)" else "معطّل"}</b>")
        appendLine("\nنص الترحيب الحالي:\n<i>${escapeHtml(g.welcomeText.take(260))}</i>")
    }

    fun welcomeKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton("الترحيب: ${if (g.welcomeEnabled) "مفعل" else "معطل"}", callbackData = "wc:$c:toggle_welcome"),
                InlineButton("الصورة: ${if (g.welcomeWithPhoto) "مفعلة" else "معطلة"}", callbackData = "wc:$c:toggle_photo")
            ),
            listOf(
                InlineButton("الوداع: ${if (g.farewellEnabled) "مفعل" else "معطل"}", callbackData = "wc:$c:toggle_farewell"),
                InlineButton("الكابتشا: ${if (g.captchaEnabled) "مفعلة" else "معطلة"}", callbackData = "wc:$c:toggle_captcha")
            ),
            listOf(
                InlineButton("معاينة الترحيب الآن", callbackData = "wc:$c:preview")
            ),
            listOf(InlineButton("رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun forceSubText(g: GroupConfigEntity): String = buildString {
        appendLine("<b>الاشتراك الإجباري في القناة</b>")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("الحالة: <b>${if (g.forceSubEnabled) "مفعّل" else "معطّل"}</b>")
        appendLine("القناة: <b>${g.forceSubChannel.ifBlank { "غير محددة" }}</b>")
        appendLine("\nلتحديد القناة داخل المجموعة أرسل:\n<code>اشتراك @username</code>")
    }

    fun forceSubKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton(
                    if (g.forceSubEnabled) "تعطيل الاشتراك الإجباري" else "تفعيل الاشتراك الإجباري",
                    callbackData = "fs:$c:toggle"
                )
            ),
            listOf(InlineButton("رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun filtersText(g: GroupConfigEntity, bannedCount: Int, repliesCount: Int): String = buildString {
        appendLine("<b>الكلمات الممنوعة والردود التلقائية</b>")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("فلتر الكلمات: <b>${if (g.bannedWordsEnabled) "مفعّل" else "معطّل"}</b> (العدد: <b>$bannedCount</b>)")
        appendLine("الردود المخصصة: <b>${if (g.autoRepliesEnabled) "مفعّلة" else "معطّلة"}</b> (العدد: <b>$repliesCount</b>)")
        appendLine("حذف أوامر الإدارة: <b>${if (g.deleteCommandMessages) "مفعّل" else "معطّل"}</b>")
        appendLine("الوضع الصامت: <b>${if (g.silentMode) "مفعّل" else "معطّل"}</b>")
        appendLine("أوامر الأعضاء: <b>${if (g.adminOnlyCommands) "مقفولة (للمدير والمشرفين فقط)" else "مفتوحة للجميع"}</b>")
        appendLine("\n<b>الأوامر السريعة:</b>")
        appendLine("• <code>منع كلمة</code> / <code>الغاء منع كلمة</code>")
        appendLine("• <code>اضف رد مرحبا =&gt; أهلاً بك</code>")
        appendLine("• <code>حذف رد مرحبا</code>")
    }

    fun filtersKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton("فلتر الكلمات: ${if (g.bannedWordsEnabled) "مفعل" else "معطل"}", callbackData = "fl:$c:toggle_words"),
                InlineButton("الردود: ${if (g.autoRepliesEnabled) "مفعلة" else "معطلة"}", callbackData = "fl:$c:toggle_replies")
            ),
            listOf(
                InlineButton("حذف الأوامر: ${if (g.deleteCommandMessages) "مفعل" else "معطل"}", callbackData = "fl:$c:toggle_delcmd"),
                InlineButton("الوضع الصامت: ${if (g.silentMode) "مفعل" else "معطل"}", callbackData = "fl:$c:toggle_silent")
            ),
            listOf(
                InlineButton(
                    if (g.adminOnlyCommands) "الأوامر: للمدير والمشرفين فقط" else "الأوامر: مفتوحة للأعضاء",
                    callbackData = "fl:$c:toggle_adminonly"
                )
            ),
            listOf(InlineButton("رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun helpMenuKeyboard(chatId: Long? = null): List<List<InlineButton>> {
        val prefix = if (chatId != null) "h:$chatId" else "pm:help"
        return listOf(
            listOf(
                InlineButton("أوامر الإدارة", callbackData = "$prefix:admin"),
                InlineButton("أوامر الأقفال", callbackData = "$prefix:locks")
            ),
            listOf(
                InlineButton("أوامر الرتب", callbackData = "$prefix:ranks"),
                InlineButton("الترحيب والردود", callbackData = "$prefix:extra")
            ),
            listOf(
                InlineButton("الأوامر العامة", callbackData = "$prefix:public"),
                InlineButton("أوامر المالك", callbackData = "$prefix:owner")
            ),
            if (chatId != null) {
                listOf(InlineButton("رجوع للوحة", callbackData = "p:$chatId:main"))
            } else {
                listOf(InlineButton("القائمة الرئيسية", callbackData = "pm:home"))
            }
        )
    }

    fun helpSectionText(section: String): String = when (section) {
        "admin" -> """
            <b>أوامر الإدارة والحماية</b>
            ━━━━━━━━━━━━━━━━
            • <code>تفعيل</code> — تفعيل البوت في المجموعة
            • <code>تعطيل</code> — تعطيل البوت مؤقتاً
            • <code>لوحة</code> أو <code>اعدادات</code> أو <code>/panel</code> — فتح لوحة الأزرار
            • <code>حظر</code> (بالرد أو الآيدي) — حظر عضو نهائياً
            • <code>الغاء حظر</code> — رفع الحظر عن عضو
            • <code>طرد</code> — طرد عضو مع إمكانية عودته
            • <code>كتم</code> / <code>كتم 30</code> — كتم دائم أو بالدقائق
            • <code>الغاء كتم</code> — فك الكتم
            • <code>تحذير</code> / <code>انذار</code> — إضافة تحذير
            • <code>مسح التحذيرات</code> — تصفير تحذيرات عضو
            • <code>تثبيت</code> / <code>الغاء تثبيت</code> — تثبيت الرسالة بالرد
            • <code>حذف</code> — حذف الرسالة بالرد
        """.trimIndent()

        "locks" -> """
            <b>أوامر القفل والفتح</b>
            ━━━━━━━━━━━━━━━━
            اكتب <code>قفل &lt;النوع&gt;</code> أو <code>فتح &lt;النوع&gt;</code>:
            • الروابط • المعرفات • التوجيه • الصور • الفيديو
            • الملصقات • المتحركات • البصمات • الصوتيات • الملفات
            • جهات الاتصال • الموقع • الاستفتاء • الألعاب
            • الإنلاين • الهاشتاق • التعديل • البوتات • الكلايش
            • الدردشة • الدخول • المغادرة • الإنجليزية • الأرقام • المخفي
            • <code>قفل الكل</code> / <code>فتح الكل</code>
        """.trimIndent()

        "ranks" -> """
            <b>أوامر الرتب والصلاحيات</b>
            ━━━━━━━━━━━━━━━━
            • <code>رفع مميز</code> / <code>تنزيل مميز</code> (مستثنى من الأقفال)
            • <code>رفع ادمن</code> / <code>تنزيل ادمن</code> (يرفع صلاحيات فعلياً)
            • <code>رفع مالك</code> / <code>تنزيل مالك</code> (للمالك الأساسي فقط)
            • <code>رتبتي</code> / <code>الرتبة</code> — عرض الرتبة في هذه المجموعة
            • <code>المشرفين</code> — عرض قائمة المشرفين
            <i>ملاحظة: الرتب معزولة تماماً لكل مجموعة ولا تتداخل.</i>
        """.trimIndent()

        "extra" -> """
            <b>الترحيب والكلمات والردود</b>
            ━━━━━━━━━━━━━━━━
            • <code>منع &lt;كلمة&gt;</code> / <code>الغاء منع &lt;كلمة&gt;</code>
            • <code>الكلمات الممنوعة</code> — عرض القائمة
            • <code>اضف رد الكلمة =&gt; الرد</code>
            • <code>حذف رد الكلمة</code>
            • <code>الردود</code> — عرض الردود المخصصة
            • <code>تغيير الترحيب &lt;نص&gt;</code>
              متغيرات: <code>{mention}</code> <code>{name}</code> <code>{group}</code> <code>{count}</code> <code>{id}</code>
            • <code>تغيير القوانين &lt;نص&gt;</code>
            • <code>اشتراك @channel</code> — تحديد قناة الاشتراك الإجباري
        """.trimIndent()

        "public" -> """
            <b>الأوامر العامة للأعضاء</b>
            ━━━━━━━━━━━━━━━━
            • <code>ايدي</code> / <code>/id</code> — عرض معلوماتك وآيديك
            • <code>كشف</code> (بالرد) — كشف معلومات عضو
            • <code>القوانين</code> / <code>/rules</code> — عرض قوانين المجموعة
            • <code>الاحصائيات</code> — إحصائيات حماية هذه المجموعة
            • <code>الأوامر</code> / <code>/help</code> — قائمة الأوامر بالأزرار
        """.trimIndent()

        "owner" -> """
            <b>أوامر المالك الأساسي والمطورين</b>
            ━━━━━━━━━━━━━━━━
            • <code>المجموعات</code> — عرض جميع المجموعات المفعّلة وآيدياتها
            • <code>اذاعة &lt;رسالة&gt;</code> — إرسال إعلان لجميع المجموعات
            • <code>رفع مطور</code> / <code>تنزيل مطور</code> (بالرد أو الآيدي)
            • <code>المطورين</code> — عرض قائمة المطورين العامين
            • <code>مغادرة &lt;chat_id&gt;</code> — خروج البوت من مجموعة محددة
            • <code>تحديث</code> — تحديث قائمة المشرفين وعدد الأعضاء
        """.trimIndent()

        else -> "<b>قائمة الأوامر الشاملة</b>\nاختر قسماً من الأزرار بالأسفل لعرض جميع الأوامر والتفاصيل:"
    }

    fun actionAr(action: String): String = when (action) {
        "delete" -> "حذف الرسالة"
        "warn" -> "تحذير"
        "mute" -> "كتم"
        "kick" -> "طرد"
        "ban" -> "حظر"
        else -> action
    }
}
