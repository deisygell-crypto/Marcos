package com.example.data.local

import kotlinx.coroutines.flow.Flow

class OfuqLocalRepository(private val dao: OfuqDao) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val codeSnippets: Flow<List<CodeSnippetEntity>> = dao.observeCodeSnippets()
    val generatedImages: Flow<List<GeneratedImageEntity>> = dao.observeGeneratedImages()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        dao.getMessagesOnce(conversationId)

    suspend fun createConversation(title: String): Long =
        dao.insertConversation(ConversationEntity(title = title.take(60)))

    suspend fun updateConversationTitle(id: Long, title: String) =
        dao.updateConversation(id, title.take(60), System.currentTimeMillis())

    suspend fun touchConversation(id: Long) =
        dao.touchConversation(id, System.currentTimeMillis())

    suspend fun deleteConversation(id: Long) =
        dao.deleteConversation(id)

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        text: String,
        imagePath: String? = null,
        isError: Boolean = false
    ): Long {
        val id = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                text = text,
                imagePath = imagePath,
                isError = isError
            )
        )
        dao.touchConversation(conversationId, System.currentTimeMillis())
        return id
    }

    suspend fun saveCodeSnippet(
        title: String,
        language: String,
        action: String,
        prompt: String,
        output: String
    ): Long = dao.insertCodeSnippet(
        CodeSnippetEntity(
            title = title.take(80),
            language = language,
            action = action,
            prompt = prompt,
            output = output
        )
    )

    suspend fun deleteCodeSnippet(id: Long) = dao.deleteCodeSnippet(id)

    suspend fun saveGeneratedImage(
        prompt: String,
        imagePath: String,
        isEdited: Boolean,
        aspectRatio: String
    ): Long = dao.insertGeneratedImage(
        GeneratedImageEntity(
            prompt = prompt,
            imagePath = imagePath,
            isEdited = isEdited,
            aspectRatio = aspectRatio
        )
    )

    suspend fun deleteGeneratedImage(id: Long) = dao.deleteGeneratedImage(id)

    suspend fun clearAllLocalData() {
        dao.clearConversations()
        dao.clearCodeSnippets()
        dao.clearGeneratedImages()
    }
}
