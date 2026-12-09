package com.example.data.local

import com.example.data.model.AppConnector
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ConnectorType
import com.example.data.model.MemoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoxszChatRepository(
    private val chatDao: ChatDao,
    private val connectorDao: ConnectorDao,
    private val memoryDao: MemoryDao
) {

    val sessions: Flow<List<ChatSession>> = chatDao.observeSessions().map { list ->
        list.map { it.toDomain() }
    }

    val connectors: Flow<List<AppConnector>> = connectorDao.observeConnectors().map { list ->
        list.map { it.toDomain() }
    }

    val memories: Flow<List<MemoryEntry>> = memoryDao.observeMemories().map { list ->
        list.map { it.toDomain() }
    }

    fun observeMessages(sessionId: String): Flow<List<ChatMessage>> =
        chatDao.observeMessages(sessionId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getMessagesSnapshot(sessionId: String): List<ChatMessage> =
        chatDao.getMessagesSnapshot(sessionId).map { it.toDomain() }

    suspend fun saveSession(session: ChatSession) {
        chatDao.upsertSession(session.toEntity())
    }

    suspend fun saveMessage(message: ChatMessage) {
        chatDao.upsertMessage(message.toEntity())
    }

    suspend fun deleteSession(sessionId: String) {
        chatDao.deleteMessagesForSession(sessionId)
        chatDao.deleteSession(sessionId)
    }

    suspend fun ensureDefaultRobloxConnector() {
        val existing = connectorDao.getConnectorsSnapshot()
        if (existing.none { it.type == ConnectorType.ROBLOX_STUDIO.name }) {
            connectorDao.upsertConnector(
                AppConnector(
                    id = "default_roblox_studio_bridge",
                    name = "Roblox Studio Bridge",
                    type = ConnectorType.ROBLOX_STUDIO,
                    endpointUrl = "",
                    authToken = "",
                    isEnabled = true,
                    isConnected = false,
                    openCreationName = null,
                    lastStatusMessage = "Configura la URL de tu puente de Roblox Studio para insertar modelos en tu creación abierta."
                ).toEntity()
            )
        }
    }

    suspend fun getConnectorsSnapshot(): List<AppConnector> =
        connectorDao.getConnectorsSnapshot().map { it.toDomain() }

    suspend fun saveConnector(connector: AppConnector) {
        connectorDao.upsertConnector(connector.toEntity())
    }

    suspend fun deleteConnector(id: String) {
        connectorDao.deleteConnector(id)
    }

    suspend fun getMemoriesSnapshot(): List<MemoryEntry> =
        memoryDao.getMemoriesSnapshot().map { it.toDomain() }

    suspend fun saveMemory(memory: MemoryEntry) {
        memoryDao.upsertMemory(memory.toEntity())
    }

    suspend fun deleteMemory(id: String) {
        memoryDao.deleteMemory(id)
    }

    suspend fun clearAllMemories() {
        memoryDao.clearAll()
    }
}
