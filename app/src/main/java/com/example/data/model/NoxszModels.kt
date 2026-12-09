package com.example.data.model

import android.graphics.Bitmap
import java.util.UUID

enum class NoxszMode(val label: String) {
    CHAT("Chat"),
    IMAGE("Imagen"),
    ROBLOX("Roblox Scripts"),
    ROBLOX_MODEL("Modelos 3D"),
    FILES("Archivo")
}

enum class NoxszSpeed(val label: String) {
    FAST("Rápido"),
    DEEP("Profundo")
}

enum class ImageAspectRatioOption(val label: String) {
    SQUARE_1_1("1:1"),
    LANDSCAPE_16_9("16:9"),
    PORTRAIT_9_16("9:16")
}

enum class NoxszPersonality(val label: String, val description: String) {
    DEFAULT("Por defecto", "Equilibrada, clara, rápida y útil"),
    NORMAL("Normal", "Cercana, natural y conversacional"),
    DRY("Seco", "Directa, breve, sin rodeos ni adornos"),
    CREATIVE("Creativa", "Imaginativa, expresiva y llena de ideas"),
    PROFESSIONAL("Profesional", "Técnica, formal y muy estructurada"),
    CUSTOM("Personalizada", "Tú defines exactamente cómo habla Noxsz")
}

data class MemoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class ConnectorType(val label: String) {
    ROBLOX_STUDIO("Roblox Studio"),
    CUSTOM_APP("App externa / Webhook")
}

data class AppConnector(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: ConnectorType,
    val endpointUrl: String,
    val authToken: String = "",
    val isEnabled: Boolean = true,
    val isConnected: Boolean = false,
    val openCreationName: String? = null,
    val lastStatusMessage: String? = null,
    val lastCheckedAt: Long? = null
)

data class AttachedFile(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val textContent: String? = null,
    val pdfBytes: ByteArray? = null,
    val bitmap: Bitmap? = null,
    val isTruncated: Boolean = false,
    val lineCount: Int = 0
) {
    val isImage: Boolean get() = bitmap != null
    val isPdf: Boolean get() = pdfBytes != null
    val isText: Boolean get() = textContent != null
}

data class GeneratedFileAttachment(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val extension: String,
    val content: String
) {
    val lineCount: Int get() = if (content.isEmpty()) 0 else content.lines().size
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sessionId: String,
    val isUser: Boolean,
    val text: String = "",
    val mode: NoxszMode = NoxszMode.CHAT,
    val attachedFileName: String? = null,
    val attachedFileMimeType: String? = null,
    val attachedFileText: String? = null,
    val attachedFileSizeBytes: Long = 0L,
    val attachedImagePath: String? = null,
    val generatedImagePath: String? = null,
    val generatedFiles: List<GeneratedFileAttachment> = emptyList(),
    val connectorNotice: String? = null,
    val connectorSuccess: Boolean = false,
    val isStreaming: Boolean = false,
    val isGeneratingImage: Boolean = false,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val lastMode: NoxszMode = NoxszMode.CHAT,
    val updatedAt: Long = System.currentTimeMillis()
)
