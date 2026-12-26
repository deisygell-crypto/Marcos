package com.example.guardbot.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "group_configs")
data class GroupConfigEntity(
    @PrimaryKey val chatId: Long,
    val title: String,
    val username: String = "",
    val chatType: String = "supergroup",
    val isActivated: Boolean = true,
    val memberCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
    val lastActivityAt: Long = System.currentTimeMillis(),
    val rulesText: String = "1. احترام جميع الأعضاء وعدم الإساءة.\n2. يمنع نشر الروابط أو الإعلانات دون إذن.\n3. الالتزام بتخصص المجموعة.\n4. يمنع التكرار والفلود.",

    // 24+ Granular Protection Locks (100% isolated per chatId)
    val lockLinks: Boolean = true,
    val lockUsernames: Boolean = true,
    val lockForward: Boolean = true,
    val lockPhotos: Boolean = false,
    val lockVideos: Boolean = false,
    val lockStickers: Boolean = false,
    val lockAnimations: Boolean = false,
    val lockVoice: Boolean = false,
    val lockAudio: Boolean = false,
    val lockDocuments: Boolean = false,
    val lockContacts: Boolean = true,
    val lockLocation: Boolean = true,
    val lockPolls: Boolean = false,
    val lockGames: Boolean = true,
    val lockInlineBots: Boolean = true,
    val lockHashtags: Boolean = false,
    val lockEdits: Boolean = false,
    val lockBots: Boolean = true,
    val lockLongMessages: Boolean = true,
    val maxMessageLength: Int = 800,
    val lockAllChat: Boolean = false,
    val lockJoinService: Boolean = true,
    val lockLeaveService: Boolean = true,
    val lockEnglish: Boolean = false,
    val lockNumbers: Boolean = false,
    val lockSpoiler: Boolean = false,

    // Anti-Flood / Spam
    val antiFloodEnabled: Boolean = true,
    val floodMaxMessages: Int = 5,
    val floodWindowSeconds: Int = 5,
    val floodAction: String = "mute", // delete | warn | mute | kick | ban
    val floodMuteMinutes: Int = 10,
    val antiDuplicateEnabled: Boolean = true,
    val duplicateMaxRepeat: Int = 3,

    // Warnings
    val maxWarnings: Int = 3,
    val warnAction: String = "mute", // mute | kick | ban
    val warnMuteMinutes: Int = 60,

    // Welcome & Farewell
    val welcomeEnabled: Boolean = true,
    val welcomeWithPhoto: Boolean = true,
    val welcomePhotoUri: String? = null,
    val welcomeText: String = "أهلاً بك يا {mention} في {group}!\n\nنتمنى لك وقتاً ممتعاً ومفيداً معنا.\nالعضو رقم: {count}\nيرجى الالتزام بالقوانين باستخدام زر القوانين بالأسفل.",
    val welcomeButtonLabel: String = "قوانين المجموعة",
    val welcomeButtonUrl: String = "",
    val farewellEnabled: Boolean = false,
    val farewellText: String = "مع السلامة {name}، غادر {group}.",

    // Captcha Verification
    val captchaEnabled: Boolean = false,
    val captchaTimeoutSeconds: Int = 60,

    // Force Channel Subscription
    val forceSubEnabled: Boolean = false,
    val forceSubChannel: String = "",
    val forceSubInviteUrl: String = "",

    // Features
    val adminOnlyCommands: Boolean = true,
    val activatedByUserId: Long = 0L,
    val autoRepliesEnabled: Boolean = true,
    val bannedWordsEnabled: Boolean = true,
    val deleteCommandMessages: Boolean = false,
    val silentMode: Boolean = false,

    // Counters (per group)
    val totalBlockedActions: Int = 0,
    val totalMessagesProcessed: Int = 0,
    val totalJoinsHandled: Int = 0
)

@Entity(
    tableName = "banned_words",
    indices = [Index(value = ["chatId", "word"], unique = true)]
)
data class BannedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val word: String,
    val action: String = "delete", // delete | warn | mute | ban
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_replies",
    indices = [Index(value = ["chatId", "trigger"], unique = true)]
)
data class CustomReplyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val trigger: String,
    val response: String,
    val matchExact: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

enum class BotRole(val labelAr: String, val level: Int) {
    PRIMARY_OWNER("المالك الأساسي", 100),
    GLOBAL_DEV("مطور عام", 90),
    OWNER("مالك المجموعة", 80),
    ADMIN("أدمن", 60),
    VIP("مميز", 40),
    MEMBER("عضو", 10),
    MUTED("مكتوم", 0),
    BANNED("محظور", -10)
}

@Entity(tableName = "member_roles")
data class GroupMemberRoleEntity(
    @PrimaryKey val key: String, // "$chatId:$userId"
    val chatId: Long,
    val userId: Long,
    val displayName: String = "",
    val username: String = "",
    val role: String = BotRole.MEMBER.name,
    val expiresAt: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val parsedRole: BotRole
        get() = runCatching { BotRole.valueOf(role) }.getOrDefault(BotRole.MEMBER)
}

@Entity(tableName = "user_warnings")
data class UserWarningEntity(
    @PrimaryKey val key: String, // "$chatId:$userId"
    val chatId: Long,
    val userId: Long,
    val userName: String = "",
    val count: Int = 0,
    val lastReason: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mod_logs",
    indices = [Index(value = ["chatId"]), Index(value = ["timestamp"])]
)
data class ModerationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val chatTitle: String,
    val userId: Long = 0L,
    val userName: String = "",
    val actionType: String, // DELETE, WARN, MUTE, KICK, BAN, UNBAN, UNMUTE, WELCOME, CAPTCHA, COMMAND, JOIN, LEAVE, ERROR, SYSTEM, LOCK
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "global_devs")
data class GlobalDevEntity(
    @PrimaryKey val userId: Long,
    val name: String = "",
    val addedAt: Long = System.currentTimeMillis()
)
