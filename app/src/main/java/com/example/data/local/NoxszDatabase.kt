package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AppConnector
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ConnectorType
import com.example.data.model.GeneratedFileAttachment
import com.example.data.model.MemoryEntry
import com.example.data.model.NoxszMode
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val lastMode: String,
    val updatedAt: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val isUser: Boolean,
    val text: String,
    val mode: String,
    val attachedFileName: String?,
    val attachedFileMimeType: String?,
    val attachedFileText: String?,
    val attachedFileSizeBytes: Long,
    val attachedImagePath: String?,
    val generatedImagePath: String?,
    val generatedFilesJson: String,
    val connectorNotice: String? = null,
    val connectorSuccess: Boolean = false,
    val isError: Boolean,
    val timestamp: Long
)

@Entity(tableName = "app_connectors")
data class AppConnectorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val endpointUrl: String,
    val authToken: String,
    val isEnabled: Boolean,
    val isConnected: Boolean,
    val openCreationName: String?,
    val lastStatusMessage: String?,
    val lastCheckedAt: Long?
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val content: String,
    val createdAt: Long
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessagesSnapshot(sessionId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ChatSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)
}

@Dao
interface ConnectorDao {
    @Query("SELECT * FROM app_connectors ORDER BY type ASC, name ASC")
    fun observeConnectors(): Flow<List<AppConnectorEntity>>

    @Query("SELECT * FROM app_connectors")
    suspend fun getConnectorsSnapshot(): List<AppConnectorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnector(connector: AppConnectorEntity)

    @Query("DELETE FROM app_connectors WHERE id = :id")
    suspend fun deleteConnector(id: String)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY createdAt DESC LIMIT 30")
    suspend fun getMemoriesSnapshot(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: String)

    @Query("DELETE FROM memories")
    suspend fun clearAll()
}

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        AppConnectorEntity::class,
        MemoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NoxszDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun connectorDao(): ConnectorDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: NoxszDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN connectorNotice TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN connectorSuccess INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_connectors (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        endpointUrl TEXT NOT NULL,
                        authToken TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        isConnected INTEGER NOT NULL,
                        openCreationName TEXT,
                        lastStatusMessage TEXT,
                        lastCheckedAt INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS memories (
                        id TEXT NOT NULL PRIMARY KEY,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NoxszDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoxszDatabase::class.java,
                    "noxsz_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

fun ChatSessionEntity.toDomain(): ChatSession = ChatSession(
    id = id,
    title = title,
    lastMode = runCatching { NoxszMode.valueOf(lastMode) }.getOrDefault(NoxszMode.CHAT),
    updatedAt = updatedAt
)

fun ChatSession.toEntity(): ChatSessionEntity = ChatSessionEntity(
    id = id,
    title = title,
    lastMode = lastMode.name,
    updatedAt = updatedAt
)

fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    sessionId = sessionId,
    isUser = isUser,
    text = text,
    mode = runCatching { NoxszMode.valueOf(mode) }.getOrDefault(NoxszMode.CHAT),
    attachedFileName = attachedFileName,
    attachedFileMimeType = attachedFileMimeType,
    attachedFileText = attachedFileText,
    attachedFileSizeBytes = attachedFileSizeBytes,
    attachedImagePath = attachedImagePath,
    generatedImagePath = generatedImagePath,
    generatedFiles = decodeGeneratedFiles(generatedFilesJson),
    connectorNotice = connectorNotice,
    connectorSuccess = connectorSuccess,
    isStreaming = false,
    isGeneratingImage = false,
    isError = isError,
    timestamp = timestamp
)

fun ChatMessage.toEntity(): ChatMessageEntity = ChatMessageEntity(
    id = id,
    sessionId = sessionId,
    isUser = isUser,
    text = text,
    mode = mode.name,
    attachedFileName = attachedFileName,
    attachedFileMimeType = attachedFileMimeType,
    attachedFileText = attachedFileText,
    attachedFileSizeBytes = attachedFileSizeBytes,
    attachedImagePath = attachedImagePath,
    generatedImagePath = generatedImagePath,
    generatedFilesJson = encodeGeneratedFiles(generatedFiles),
    connectorNotice = connectorNotice,
    connectorSuccess = connectorSuccess,
    isError = isError,
    timestamp = timestamp
)

fun AppConnectorEntity.toDomain(): AppConnector = AppConnector(
    id = id,
    name = name,
    type = runCatching { ConnectorType.valueOf(type) }.getOrDefault(ConnectorType.CUSTOM_APP),
    endpointUrl = endpointUrl,
    authToken = authToken,
    isEnabled = isEnabled,
    isConnected = isConnected,
    openCreationName = openCreationName,
    lastStatusMessage = lastStatusMessage,
    lastCheckedAt = lastCheckedAt
)

fun AppConnector.toEntity(): AppConnectorEntity = AppConnectorEntity(
    id = id,
    name = name,
    type = type.name,
    endpointUrl = endpointUrl,
    authToken = authToken,
    isEnabled = isEnabled,
    isConnected = isConnected,
    openCreationName = openCreationName,
    lastStatusMessage = lastStatusMessage,
    lastCheckedAt = lastCheckedAt
)

fun MemoryEntity.toDomain(): MemoryEntry = MemoryEntry(
    id = id,
    content = content,
    createdAt = createdAt
)

fun MemoryEntry.toEntity(): MemoryEntity = MemoryEntity(
    id = id,
    content = content,
    createdAt = createdAt
)

private fun encodeGeneratedFiles(files: List<GeneratedFileAttachment>): String {
    if (files.isEmpty()) return "[]"
    val array = JSONArray()
    files.forEach { file ->
        array.put(
            JSONObject().apply {
                put("id", file.id)
                put("fileName", file.fileName)
                put("extension", file.extension)
                put("content", file.content)
            }
        )
    }
    return array.toString()
}

private fun decodeGeneratedFiles(json: String): List<GeneratedFileAttachment> {
    if (json.isBlank() || json == "[]") return emptyList()
    return runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    GeneratedFileAttachment(
                        id = obj.optString("id"),
                        fileName = obj.optString("fileName", "archivo.txt"),
                        extension = obj.optString("extension", "txt"),
                        content = obj.optString("content", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
