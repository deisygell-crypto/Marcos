package com.example.guardbot.telegram

data class ParsedChannel(
    val apiChatId: String,
    val buttonUrl: String,
    val displayLabel: String
)

object ChannelParser {
    /**
     * Parses @channel, -100123456, https://t.me/channel, or t.me/channel
     * into a normalized API chat_id and clickable button URL.
     */
    fun parse(rawInput: String, fallbackInviteUrl: String = ""): ParsedChannel {
        val raw = rawInput.trim()
        val invite = fallbackInviteUrl.trim()

        if (raw.isEmpty()) {
            return ParsedChannel("", invite, "")
        }

        // Numeric channel ID (-100...)
        if (raw.toLongOrNull() != null) {
            return ParsedChannel(
                apiChatId = raw,
                buttonUrl = invite.ifBlank { "" },
                displayLabel = raw
            )
        }

        // URL form: https://t.me/username or t.me/username
        val stripped = raw
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("t.me/")
            .removePrefix("telegram.me/")
            .trim('/')

        // Private invite link (+xxx or joinchat/xxx) cannot be used as chat_id for getChatMember
        if (stripped.startsWith("+") || stripped.startsWith("joinchat/")) {
            val url = if (raw.startsWith("http")) raw else "https://t.me/$stripped"
            return ParsedChannel(
                apiChatId = "",
                buttonUrl = url,
                displayLabel = "قناة خاصة"
            )
        }

        val cleanUser = stripped.substringBefore("?").substringBefore("/").removePrefix("@")
        val handle = "@$cleanUser"
        val url = invite.ifBlank { "https://t.me/$cleanUser" }
        return ParsedChannel(
            apiChatId = handle,
            buttonUrl = url,
            displayLabel = handle
        )
    }
}
