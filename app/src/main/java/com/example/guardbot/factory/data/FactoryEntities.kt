package com.example.guardbot.factory.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BotType(
    val code: String,
    val emoji: String,
    val titleAr: String,
    val shortTitleAr: String,
    val descriptionAr: String
) {
    GUARD(
        code = "GUARD",
        emoji = "🛡",
        titleAr = "بوت حماية الجروبات والقنوات",
        shortTitleAr = "حماية",
        descriptionAr = "أقفال روابط ومعرفات وتوجيه ووسائط، منع تكرار وفلود، ترحيب بالصورة، كلمات ممنوعة، وردود مخصصة."
    ),
    FEEDBACK(
        code = "FEEDBACK",
        emoji = "📩",
        titleAr = "بوت التواصل والدعم",
        shortTitleAr = "تواصل",
        descriptionAr = "يستقبل رسائل المستخدمين ويوصلها لصاحب البوت مع أزرار الرد المباشر والحظر وفك الحظر والإحصائيات."
    ),
    MENU_BUILDER(
        code = "MENU_BUILDER",
        emoji = "🔘",
        titleAr = "بوت القوائم والأزرار والردود",
        shortTitleAr = "أزرار",
        descriptionAr = "إنشاء أزرار وقوائم روابط ومعلومات تفاعلية وردود مخصصة عبر تلجرام أو التطبيق بدون برمجة."
    ),
    CHANNEL_MANAGER(
        code = "CHANNEL_MANAGER",
        emoji = "📢",
        titleAr = "بوت إدارة القنوات والنشر",
        shortTitleAr = "قنوات",
        descriptionAr = "توقيع تلقائي للمنشورات، حذف الكلمات الممنوعة، نشر فوري بالأزرار، وقبول طلبات الانضمام تلقائياً."
    ),
    FORCE_BROADCAST(
        code = "FORCE_BROADCAST",
        emoji = "📡",
        titleAr = "بوت الاشتراك الإجباري والإذاعة",
        shortTitleAr = "إذاعة",
        descriptionAr = "جمع مشتركين حقيقيين ببوابة اشتراك إجباري في قناة وإذاعة شاملة للنصوص والصور بإحصائيات دقيقة."
    ),
    REFERRAL(
        code = "REFERRAL",
        emoji = "🤝",
        titleAr = "بوت الدعوة والإحالات والنقاط",
        shortTitleAr = "تمويل",
        descriptionAr = "روابط دعوة خاصة لكل عضو، احتساب النقاط الحقيقية تلقائياً، وقائمة المتصدرين وإدارة المكافآت."
    ),
    CONTEST(
        code = "CONTEST",
        emoji = "📊",
        titleAr = "بوت المسابقات والسحوبات",
        shortTitleAr = "مسابقات",
        descriptionAr = "إنشاء سحوبات ومسابقات حقيقية بزر مشاركة واشتراك إجباري واختيار فائزين عشوائياً بشفافية."
    ),
    STORE(
        code = "STORE",
        emoji = "🛍",
        titleAr = "بوت المتجر والطلبات الرقمية",
        shortTitleAr = "متجر",
        descriptionAr = "عرض منتجات بالاسم والسعر والوصف واستقبال طلبات الشراء مباشرةً مع أزرار القبول والرفض والتواصل."
    ),
    GAMES(
        code = "GAMES",
        emoji = "🎭",
        titleAr = "بوت التفاعل والألعاب",
        shortTitleAr = "ألعاب",
        descriptionAr = "لعبة إكس أو (X-O) بأزرار تلجرام، حجرة ورقة مقص، وأسئلة ثقافية مع نظام نقاط وترتيب المتصدرين."
    ),
    SAVER(
        code = "SAVER",
        emoji = "📝",
        titleAr = "بوت الملاحظات وحفظ الملفات",
        shortTitleAr = "حفظ",
        descriptionAr = "حفظ نصوص وروابط وملفات ووسائط بروابط مشاركة خاصة (Deep Links) مع عداد مشاهدات وتحميلات."
    );

    companion object {
        fun fromCode(code: String): BotType = entries.firstOrNull { it.code == code } ?: GUARD
    }
}

@Entity(
    tableName = "factory_bots",
    indices = [Index("ownerUserId"), Index("botType")]
)
data class FactoryBotEntity(
    @PrimaryKey val botId: Long,
    val ownerUserId: Long,
    val ownerName: String = "",
    val token: String,
    val username: String,
    val firstName: String,
    val botType: String,
    val isEnabled: Boolean = true,
    val forceSubEnabled: Boolean = false,
    val forceSubChannel: String = "",
    val forceSubUrl: String = "",
    val welcomeText: String = "أهلاً بك يا {mention}! اختر من الأزرار بالأسفل:",
    val channelSignature: String = "",
    val totalUsers: Int = 0,
    val totalMessages: Long = 0L,
    val totalActions: Long = 0L,
    val lastOffset: Long = 0L,
    val lastError: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val parsedType: BotType get() = BotType.fromCode(botType)
}

@Entity(
    tableName = "factory_subscribers",
    indices = [Index("botId"), Index("userId")]
)
data class FactorySubscriberEntity(
    @PrimaryKey val key: String, // "$botId:$userId"
    val botId: Long,
    val userId: Long,
    val firstName: String = "",
    val username: String = "",
    val isBlocked: Boolean = false,
    val points: Int = 0,
    val referredByUserId: Long = 0L,
    val joinedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "factory_items",
    indices = [Index("botId"), Index("kind")]
)
data class FactoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val botId: Long,
    val kind: String, // BUTTON, REPLY, PRODUCT, NOTE, BANNED
    val keyText: String,
    val title: String = "",
    val body: String = "",
    val extra: String = "", // URL for button, or type metadata
    val price: String = "",
    val fileId: String = "",
    val fileType: String = "", // photo, document, video, audio, voice
    val counter: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "factory_contests",
    indices = [Index("botId")]
)
data class FactoryContestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val botId: Long,
    val title: String,
    val prize: String,
    val winnerCount: Int = 1,
    val isActive: Boolean = true,
    val participantIdsCsv: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun participantIds(): List<Long> =
        participantIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.distinct()
}

@Entity(
    tableName = "factory_groups",
    indices = [Index("botId")]
)
data class FactoryGroupEntity(
    @PrimaryKey val key: String, // "$botId:$chatId"
    val botId: Long,
    val chatId: Long,
    val title: String,
    val isActivated: Boolean = true,
    val lockLinks: Boolean = true,
    val lockUsernames: Boolean = false,
    val lockForward: Boolean = false,
    val lockMedia: Boolean = false,
    val lockStickers: Boolean = false,
    val antiFlood: Boolean = true,
    val antiDuplicate: Boolean = true,
    val welcomeEnabled: Boolean = true,
    val welcomeText: String = "أهلاً بك يا {mention} في {group}!",
    val totalBlocked: Int = 0
)

@Entity(
    tableName = "factory_logs",
    indices = [Index("botId"), Index("timestampMs")]
)
data class FactoryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val botId: Long,
    val botName: String,
    val level: String, // INFO, WARN, ERROR, ACTION
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "factory_banned_users")
data class FactoryBannedUserEntity(
    @PrimaryKey val userId: Long,
    val reason: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)
