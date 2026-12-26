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
                    text = "➕ أضفني إلى مجموعتك",
                    url = "https://t.me/$botUsername?startgroup=true"
                )
            )
            rows += listOf(
                InlineButton(
                    text = "📢 أضفني إلى قناتك",
                    url = "https://t.me/$botUsername?startchannel=true"
                )
            )
        }
        rows += listOf(
            InlineButton("📚 الأوامر والشرح", callbackData = "pm:help:main"),
            InlineButton("⚡ حالة البوت", callbackData = "pm:status")
        )
        rows += listOf(
            InlineButton("🛡 مميزات الحماية", callbackData = "pm:features")
        )
        if (channelUrl.startsWith("http") || channelUrl.startsWith("https")) {
            rows += listOf(InlineButton("📡 قناة التحديثات الرسمية", url = channelUrl))
        }
        return rows
    }

    fun mainPanelText(group: GroupConfigEntity): String {
        val statusIcon = if (group.isActivated) "🟢 مفعّلة" else "🔴 معطّلة"
        val floodIcon = if (group.antiFloodEnabled) "🟢 مفعل" else "🔴 معطل"
        val dupIcon = if (group.antiDuplicateEnabled) "🟢 مفعل" else "🔴 معطل"
        return buildString {
            appendLine("🛡 <b>لوحة تحكم الحماية الاحترافية</b>")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("👥 <b>المجموعة:</b> ${escapeHtml(group.title)}")
            appendLine("🆔 <b>الآيدي:</b> <code>${group.chatId}</code>")
            appendLine("⚡ <b>حالة البوت:</b> <b>$statusIcon</b>")
            appendLine("👑 <b>الأوامر:</b> <b>${if (group.adminOnlyCommands) "للمدير والمشرفين فقط" else "مفتوحة للجميع"}</b>")
            appendLine("🛡 <b>مانع الفلود:</b> $floodIcon | <b>منع التكرار:</b> $dupIcon")
            appendLine("🚫 <b>المخالفات المصدودة:</b> <b>${group.totalBlockedActions}</b> | <b>الأعضاء:</b> <b>${group.memberCount}</b>")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            append("اختر القسم للتحكم السريع (إعدادات معزولة 100% لهذه المجموعة):")
        }
    }

    fun mainPanelKeyboard(group: GroupConfigEntity): List<List<InlineButton>> {
        val c = group.chatId
        return listOf(
            listOf(
                InlineButton(
                    if (group.isActivated) "🟢 مفعّل" else "⚪ تفعيل البوت",
                    callbackData = "p:$c:enable_active"
                ),
                InlineButton(
                    if (!group.isActivated) "🔴 معطّل" else "⛔ تعطيل البوت",
                    callbackData = "p:$c:disable_active"
                )
            ),
            listOf(
                InlineButton("🔒 الأقفال (1)", callbackData = "p:$c:locks1"),
                InlineButton("⚙️ الأقفال (2)", callbackData = "p:$c:locks2")
            ),
            listOf(
                InlineButton("⚡ منع التكرار والفلود", callbackData = "p:$c:flood"),
                InlineButton("⚠️ نظام الإنذارات", callbackData = "p:$c:warns")
            ),
            listOf(
                InlineButton("👋 الترحيب والكابتشا", callbackData = "p:$c:welcome"),
                InlineButton("📢 الاشتراك الإجباري", callbackData = "p:$c:forcesub")
            ),
            listOf(
                InlineButton("🚫 الكلمات والردود", callbackData = "p:$c:filters"),
                InlineButton("📚 الأوامر والرتب", callbackData = "p:$c:help")
            ),
            listOf(
                InlineButton("🔐 قفل الدردشة", callbackData = "p:$c:lock_all"),
                InlineButton("🔓 فتح الدردشة", callbackData = "p:$c:unlock_all")
            ),
            listOf(
                InlineButton("🔄 تحديث", callbackData = "p:$c:main"),
                InlineButton("✖️ إغلاق", callbackData = "p:$c:close")
            )
        )
    }

    private fun lockBtn(chatId: Long, label: String, locked: Boolean, field: String, page: String): InlineButton {
        val icon = if (locked) "🔒" else "🔓"
        return InlineButton("$icon $label", callbackData = "l:$chatId:$field:$page")
    }

    fun locksPage1Text(group: GroupConfigEntity): String =
        "🔒 <b>أقفال الحماية — الصفحة 1</b>\n━━━━━━━━━━━━━━━━━━━━\n👥 <b>${escapeHtml(group.title)}</b>\n🔒 = مقفول | 🔓 = مفتوح\nاضغط على أي زر للتبديل الفوري:"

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
                InlineButton("التالي ◀️", callbackData = "p:$c:locks2"),
                InlineButton("🏠 اللوحة", callbackData = "p:$c:main")
            )
        )
    }

    fun locksPage2Text(group: GroupConfigEntity): String =
        "⚙️ <b>أقفال الحماية — الصفحة 2</b>\n━━━━━━━━━━━━━━━━━━━━\n👥 <b>${escapeHtml(group.title)}</b>\nأقفال متقدمة للدردشة والرسائل:"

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
                InlineButton("▶️ السابق", callbackData = "p:$c:locks1"),
                InlineButton("🏠 اللوحة", callbackData = "p:$c:main")
            )
        )
    }

    fun floodText(g: GroupConfigEntity): String = buildString {
        appendLine("⚡ <b>منع التكرار والفلود المتقدم</b>")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("🛡 <b>الفلود السريع:</b> <b>${if (g.antiFloodEnabled) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("• الحد: <b>${g.floodMaxMessages} رسائل</b> خلال <b>${g.floodWindowSeconds} ثوانٍ</b>")
        appendLine("🔁 <b>منع تكرار النص:</b> <b>${if (g.antiDuplicateEnabled) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("• الحد: <b>${g.duplicateMaxRepeat} مرات متتالية</b>")
        appendLine("⚖️ <b>العقوبة:</b> <b>${actionAr(g.floodAction)}</b> (${g.floodMuteMinutes} دقيقة للكتم)")
    }

    fun floodKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton(
                    if (g.antiFloodEnabled) "🟢 الفلود: مفعل" else "⚪ تفعيل الفلود",
                    callbackData = "f:$c:flood_on"
                ),
                InlineButton(
                    if (!g.antiFloodEnabled) "🔴 الفلود: معطل" else "⛔ تعطيل الفلود",
                    callbackData = "f:$c:flood_off"
                )
            ),
            listOf(
                InlineButton(
                    if (g.antiDuplicateEnabled) "🟢 التكرار: مفعل" else "⚪ تفعيل التكرار",
                    callbackData = "f:$c:dup_on"
                ),
                InlineButton(
                    if (!g.antiDuplicateEnabled) "🔴 التكرار: معطل" else "⛔ تعطيل التكرار",
                    callbackData = "f:$c:dup_off"
                )
            ),
            listOf(
                InlineButton("3 رسائل", callbackData = "f:$c:max:3"),
                InlineButton("5 رسائل", callbackData = "f:$c:max:5"),
                InlineButton("8 رسائل", callbackData = "f:$c:max:8")
            ),
            listOf(
                InlineButton("🗑 حذف", callbackData = "f:$c:act:delete"),
                InlineButton("⚠️ تحذير", callbackData = "f:$c:act:warn"),
                InlineButton("🔇 كتم", callbackData = "f:$c:act:mute"),
                InlineButton("⛔ حظر", callbackData = "f:$c:act:ban")
            ),
            listOf(InlineButton("🏠 رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun warnsText(g: GroupConfigEntity): String = buildString {
        appendLine("⚠️ <b>نظام التحذيرات والإنذارات</b>")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("الحد الأقصى قبل العقوبة: <b>${g.maxWarnings} إنذارات</b>")
        appendLine("العقوبة التلقائية: <b>${actionAr(g.warnAction)}</b>")
        appendLine("مدة الكتم: <b>${g.warnMuteMinutes} دقيقة</b>")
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
                InlineButton("🔇 كتم", callbackData = "w:$c:act:mute"),
                InlineButton("👢 طرد", callbackData = "w:$c:act:kick"),
                InlineButton("⛔ حظر", callbackData = "w:$c:act:ban")
            ),
            listOf(InlineButton("🏠 رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun welcomeText(g: GroupConfigEntity): String = buildString {
        appendLine("👋 <b>إعدادات الترحيب والكابتشا</b>")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("الترحيب: <b>${if (g.welcomeEnabled) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("الصورة: <b>${if (g.welcomeWithPhoto) "🟢 مفعّلة" else "🔴 معطّلة"}</b>")
        appendLine("الوداع: <b>${if (g.farewellEnabled) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("الكابتشا: <b>${if (g.captchaEnabled) "🟢 مفعّلة (${g.captchaTimeoutSeconds}ث)" else "🔴 معطّلة"}</b>")
        appendLine("\n📝 <b>النص الحالي:</b>\n<i>${escapeHtml(g.welcomeText.take(260))}</i>")
    }

    fun welcomeKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton(if (g.welcomeEnabled) "🟢 الترحيب: مفعل" else "⚪ تفعيل الترحيب", callbackData = "wc:$c:welcome_on"),
                InlineButton(if (!g.welcomeEnabled) "🔴 الترحيب: معطل" else "⛔ تعطيل الترحيب", callbackData = "wc:$c:welcome_off")
            ),
            listOf(
                InlineButton(if (g.welcomeWithPhoto) "🖼 الصورة: مفعلة" else "🖼 الصورة: معطلة", callbackData = "wc:$c:toggle_photo"),
                InlineButton(if (g.captchaEnabled) "🤖 الكابتشا: مفعلة" else "🤖 الكابتشا: معطلة", callbackData = "wc:$c:toggle_captcha")
            ),
            listOf(
                InlineButton(if (g.farewellEnabled) "👋 الوداع: مفعل" else "👋 الوداع: معطل", callbackData = "wc:$c:toggle_farewell"),
                InlineButton("✨ معاينة الترحيب", callbackData = "wc:$c:preview")
            ),
            listOf(InlineButton("🏠 رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun forceSubText(g: GroupConfigEntity): String = buildString {
        appendLine("📢 <b>الاشتراك الإجباري لهذه المجموعة</b>")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("الحالة: <b>${if (g.forceSubEnabled) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("القناة: <b>${g.forceSubChannel.ifBlank { "غير محددة" }}</b>")
        appendLine("\nلتحديد القناة أرسل:\n<code>اشتراك @username</code>")
    }

    fun forceSubKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton(if (g.forceSubEnabled) "🟢 مفعل" else "⚪ تفعيل", callbackData = "fs:$c:on"),
                InlineButton(if (!g.forceSubEnabled) "🔴 معطل" else "⛔ تعطيل", callbackData = "fs:$c:off")
            ),
            listOf(InlineButton("🏠 رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun filtersText(g: GroupConfigEntity, bannedCount: Int, repliesCount: Int): String = buildString {
        appendLine("🚫 <b>الفلاتر والردود وصلاحية الأوامر</b>")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("فلتر الكلمات: <b>${if (g.bannedWordsEnabled) "🟢 مفعّل" else "🔴 معطّل"}</b> ($bannedCount)")
        appendLine("الردود المخصصة: <b>${if (g.autoRepliesEnabled) "🟢 مفعّلة" else "🔴 معطّلة"}</b> ($repliesCount)")
        appendLine("حذف أوامر الإدارة: <b>${if (g.deleteCommandMessages) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("الوضع الصامت: <b>${if (g.silentMode) "🟢 مفعّل" else "🔴 معطّل"}</b>")
        appendLine("أوامر الأعضاء: <b>${if (g.adminOnlyCommands) "🔒 للمدير والمشرفين فقط" else "🔓 مفتوحة للجميع"}</b>")
        appendLine("\n<b>الأوامر السريعة:</b>")
        appendLine("• <code>منع كلمة</code> / <code>الغاء منع كلمة</code>")
        appendLine("• <code>اضف رد مرحبا =&gt; أهلاً بك</code>")
    }

    fun filtersKeyboard(g: GroupConfigEntity): List<List<InlineButton>> {
        val c = g.chatId
        return listOf(
            listOf(
                InlineButton("🚫 الكلمات: ${if (g.bannedWordsEnabled) "مفعل" else "معطل"}", callbackData = "fl:$c:toggle_words"),
                InlineButton("💬 الردود: ${if (g.autoRepliesEnabled) "مفعلة" else "معطلة"}", callbackData = "fl:$c:toggle_replies")
            ),
            listOf(
                InlineButton("🗑 حذف الأوامر: ${if (g.deleteCommandMessages) "نعم" else "لا"}", callbackData = "fl:$c:toggle_delcmd"),
                InlineButton("🤫 صامت: ${if (g.silentMode) "نعم" else "لا"}", callbackData = "fl:$c:toggle_silent")
            ),
            listOf(
                InlineButton(
                    if (g.adminOnlyCommands) "👑 الأوامر: للمدير والمشرفين فقط" else "👥 الأوامر: مفتوحة للأعضاء",
                    callbackData = "fl:$c:toggle_adminonly"
                )
            ),
            listOf(InlineButton("🏠 رجوع للوحة", callbackData = "p:$c:main"))
        )
    }

    fun helpMenuKeyboard(chatId: Long? = null): List<List<InlineButton>> {
        val prefix = if (chatId != null) "h:$chatId" else "pm:help"
        return listOf(
            listOf(
                InlineButton("🛡 أوامر الإدارة", callbackData = "$prefix:admin"),
                InlineButton("🔒 أوامر الأقفال", callbackData = "$prefix:locks")
            ),
            listOf(
                InlineButton("👑 أوامر الرتب", callbackData = "$prefix:ranks"),
                InlineButton("👋 الترحيب والردود", callbackData = "$prefix:extra")
            ),
            listOf(
                InlineButton("📋 الأوامر العامة", callbackData = "$prefix:public"),
                InlineButton("⚡️ أوامر المالك", callbackData = "$prefix:owner")
            ),
            if (chatId != null) {
                listOf(InlineButton("🏠 رجوع للوحة", callbackData = "p:$chatId:main"))
            } else {
                listOf(InlineButton("🏠 القائمة الرئيسية", callbackData = "pm:home"))
            }
        )
    }

    fun helpSectionText(section: String): String = when (section) {
        "admin" -> """
            🛡 <b>أوامر الإدارة والحماية</b>
            ━━━━━━━━━━━━━━━━━━━━
            • <code>تفعيل</code> — تفعيل البوت في المجموعة
            • <code>تعطيل</code> — تعطيل البوت مؤقتاً
            • <code>لوحة</code> أو <code>/panel</code> — فتح لوحة الأزرار
            • <code>حظر</code> / <code>الغاء حظر</code> — بالرد أو الآيدي
            • <code>طرد</code> — طرد عضو مع إمكانية العودة
            • <code>كتم</code> / <code>كتم 30</code> / <code>الغاء كتم</code>
            • <code>تحذير</code> / <code>مسح التحذيرات</code>
            • <code>تثبيت</code> / <code>الغاء تثبيت</code> / <code>حذف</code>
        """.trimIndent()

        "locks" -> """
            🔒 <b>أوامر القفل والفتح</b>
            ━━━━━━━━━━━━━━━━━━━━
            اكتب <code>قفل &lt;النوع&gt;</code> أو <code>فتح &lt;النوع&gt;</code>:
            • الروابط • المعرفات • التوجيه • الصور • الفيديو
            • الملصقات • المتحركات • البصمات • الصوتيات • الملفات
            • جهات الاتصال • الموقع • الاستفتاء • الألعاب
            • الإنلاين • الهاشتاق • التعديل • البوتات • الكلايش
            • الدردشة • الدخول • المغادرة • الإنجليزية • الأرقام • المخفي
            • <code>قفل الكل</code> / <code>فتح الكل</code>
        """.trimIndent()

        "ranks" -> """
            👑 <b>أوامر الرتب والصلاحيات</b>
            ━━━━━━━━━━━━━━━━━━━━
            • <code>رفع مميز</code> / <code>تنزيل مميز</code>
            • <code>رفع ادمن</code> / <code>تنزيل ادمن</code>
            • <code>رفع مالك</code> / <code>تنزيل مالك</code>
            • <code>رتبتي</code> / <code>المشرفين</code>
            <i>جميع الرتب معزولة تماماً لكل مجموعة.</i>
        """.trimIndent()

        "extra" -> """
            👋 <b>الترحيب والكلمات والردود</b>
            ━━━━━━━━━━━━━━━━━━━━
            • <code>منع &lt;كلمة&gt;</code> / <code>الغاء منع &lt;كلمة&gt;</code>
            • <code>اضف رد الكلمة =&gt; الرد</code>
            • <code>حذف رد الكلمة</code> / <code>الردود</code>
            • <code>تغيير الترحيب &lt;نص&gt;</code>
            • <code>تغيير القوانين &lt;نص&gt;</code>
            • <code>اشتراك @channel</code>
        """.trimIndent()

        "public" -> """
            📋 <b>الأوامر العامة</b>
            ━━━━━━━━━━━━━━━━━━━━
            • <code>ايدي</code> / <code>/id</code> — معلوماتك وآيديك
            • <code>كشف</code> — كشف معلومات عضو بالرد
            • <code>القوانين</code> / <code>/rules</code>
            • <code>الاحصائيات</code> — إحصائيات هذه المجموعة
            • <code>الأوامر</code> / <code>/help</code>
        """.trimIndent()

        "owner" -> """
            ⚡️ <b>أوامر المالك الأساسي (في الخاص)</b>
            ━━━━━━━━━━━━━━━━━━━━
            • <code>المجموعات</code> — عرض المجموعات وآيدياتها
            • <code>اذاعة &lt;رسالة&gt;</code> — إرسال إعلان لجميع المجموعات
        """.trimIndent()

        else -> "📚 <b>قائمة الأوامر الشاملة</b>\n━━━━━━━━━━━━━━━━━━━━\nاختر قسماً من الأزرار بالأسفل:"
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
