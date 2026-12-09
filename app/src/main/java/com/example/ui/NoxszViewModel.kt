package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.NoxszAiRepository
import com.example.data.connector.ConnectorBridgeClient
import com.example.data.file.FileHelper
import com.example.data.local.NoxszChatRepository
import com.example.data.local.NoxszDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.AppConnector
import com.example.data.model.AttachedFile
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ConnectorType
import com.example.data.model.GeneratedFileAttachment
import com.example.data.model.ImageAspectRatioOption
import com.example.data.model.MemoryEntry
import com.example.data.model.NoxszMode
import com.example.data.model.NoxszPersonality
import com.example.data.model.NoxszSpeed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "NoxszViewModel"

sealed interface FileViewerContent {
    data class TextFile(
        val fileName: String,
        val mimeType: String,
        val content: String,
        val isTruncated: Boolean = false
    ) : FileViewerContent

    data class ImageFile(
        val fileName: String,
        val bitmap: Bitmap
    ) : FileViewerContent

    data class PdfFile(
        val fileName: String,
        val sizeBytes: Long
    ) : FileViewerContent
}

data class NoxszUiState(
    val currentSessionId: String = UUID.randomUUID().toString(),
    val inputText: String = "",
    val mode: NoxszMode = NoxszMode.CHAT,
    val speed: NoxszSpeed = NoxszSpeed.FAST,
    val imageAspectRatio: ImageAspectRatioOption = ImageAspectRatioOption.SQUARE_1_1,
    val pendingAttachment: AttachedFile? = null,
    val isReadingAttachment: Boolean = false,
    val isBusy: Boolean = false,
    val streamingMessage: ChatMessage? = null,
    val statusBanner: String? = null,
    val viewerContent: FileViewerContent? = null,
    val fullscreenImagePath: String? = null,
    val pendingSaveFile: GeneratedFileAttachment? = null,
    val pendingSaveImagePath: String? = null,
    val showConnectorsSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val testingConnectorId: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoxszViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val aiRepository = NoxszAiRepository()
    private val db = NoxszDatabase.getInstance(appContext)
    private val chatRepository = NoxszChatRepository(db.chatDao(), db.connectorDao(), db.memoryDao())
    private val userPreferences = UserPreferences(appContext)

    private val _uiState = MutableStateFlow(NoxszUiState())
    val uiState: StateFlow<NoxszUiState> = _uiState.asStateFlow()

    val isDarkTheme: StateFlow<Boolean> = userPreferences.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val personality: StateFlow<NoxszPersonality> = userPreferences.personality
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NoxszPersonality.DEFAULT)

    val customPersonalityText: StateFlow<String> = userPreferences.customPersonalityText
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val isMemoryEnabled: StateFlow<Boolean> = userPreferences.isMemoryEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val memories: StateFlow<List<MemoryEntry>> = chatRepository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<ChatSession>> = chatRepository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectors: StateFlow<List<AppConnector>> = chatRepository.connectors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val activeSessionIdFlow = MutableStateFlow(_uiState.value.currentSessionId)

    val messages: StateFlow<List<ChatMessage>> = combine(
        activeSessionIdFlow.flatMapLatest { sessionId ->
            chatRepository.observeMessages(sessionId)
        },
        _uiState
    ) { persisted, state ->
        val streaming = state.streamingMessage
        if (streaming != null && streaming.sessionId == state.currentSessionId) {
            persisted.filterNot { it.id == streaming.id } + streaming
        } else {
            persisted
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            chatRepository.ensureDefaultRobloxConnector()
        }
        viewModelScope.launch {
            userPreferences.speedMode.collect { savedSpeed ->
                _uiState.update { it.copy(speed = savedSpeed) }
            }
        }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun selectMode(mode: NoxszMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun toggleSpeed() {
        val next = if (_uiState.value.speed == NoxszSpeed.FAST) NoxszSpeed.DEEP else NoxszSpeed.FAST
        _uiState.update { it.copy(speed = next) }
        viewModelScope.launch { userPreferences.setSpeedMode(next) }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            userPreferences.setDarkTheme(!isDarkTheme.value)
        }
    }

    fun openSettingsSheet() {
        _uiState.update { it.copy(showSettingsSheet = true) }
    }

    fun closeSettingsSheet() {
        _uiState.update { it.copy(showSettingsSheet = false) }
    }

    fun setPersonality(value: NoxszPersonality) {
        viewModelScope.launch {
            userPreferences.setPersonality(value)
        }
    }

    fun setCustomPersonalityText(text: String) {
        viewModelScope.launch {
            userPreferences.setCustomPersonalityText(text)
        }
    }

    fun setMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setMemoryEnabled(enabled)
        }
    }

    fun addManualMemory(content: String) {
        val trimmed = content.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            chatRepository.saveMemory(MemoryEntry(content = trimmed))
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            chatRepository.deleteMemory(id)
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            chatRepository.clearAllMemories()
            _uiState.update { it.copy(statusBanner = "Memoria borrada.") }
        }
    }

    fun selectAspectRatio(ratio: ImageAspectRatioOption) {
        _uiState.update { it.copy(imageAspectRatio = ratio) }
    }

    fun openConnectorsSheet() {
        _uiState.update { it.copy(showConnectorsSheet = true) }
    }

    fun closeConnectorsSheet() {
        _uiState.update { it.copy(showConnectorsSheet = false) }
    }

    fun saveConnector(connector: AppConnector) {
        viewModelScope.launch {
            chatRepository.saveConnector(connector)
        }
    }

    fun deleteConnector(connectorId: String) {
        viewModelScope.launch {
            chatRepository.deleteConnector(connectorId)
        }
    }

    fun testConnector(connector: AppConnector) {
        viewModelScope.launch {
            _uiState.update { it.copy(testingConnectorId = connector.id) }
            val result = ConnectorBridgeClient.checkConnection(connector)
            val updated = connector.copy(
                isConnected = result.isConnected,
                openCreationName = result.openCreationName,
                lastStatusMessage = result.statusMessage,
                lastCheckedAt = System.currentTimeMillis()
            )
            chatRepository.saveConnector(updated)
            _uiState.update {
                it.copy(
                    testingConnectorId = null,
                    statusBanner = result.statusMessage
                )
            }
        }
    }

    fun exportRobloxBridgePlugin() {
        val pluginFile = GeneratedFileAttachment(
            fileName = "NoxszStudioBridge.luau",
            extension = "luau",
            content = ConnectorBridgeClient.ROBLOX_BRIDGE_PLUGIN_LUAU
        )
        _uiState.update { it.copy(pendingSaveFile = pluginFile) }
    }

    fun viewRobloxBridgePlugin() {
        _uiState.update {
            it.copy(
                viewerContent = FileViewerContent.TextFile(
                    fileName = "NoxszStudioBridge.luau",
                    mimeType = "text/x-lua",
                    content = ConnectorBridgeClient.ROBLOX_BRIDGE_PLUGIN_LUAU
                )
            )
        }
    }

    fun pushFileToConnector(connector: AppConnector, file: GeneratedFileAttachment) {
        viewModelScope.launch {
            _uiState.update { it.copy(testingConnectorId = connector.id) }
            val result = if (connector.type == ConnectorType.ROBLOX_STUDIO) {
                ConnectorBridgeClient.insertRobloxModel(
                    connector = connector,
                    modelName = file.fileName.substringBeforeLast('.'),
                    rbxmxContent = file.content
                )
            } else {
                ConnectorBridgeClient.pushPayloadToCustomApp(
                    connector = connector,
                    title = file.fileName,
                    content = file.content
                )
            }
            _uiState.update {
                it.copy(
                    testingConnectorId = null,
                    statusBanner = result.message
                )
            }
        }
    }

    fun startNewChat(initialMode: NoxszMode = _uiState.value.mode) {
        activeJob?.cancel()
        val newId = UUID.randomUUID().toString()
        activeSessionIdFlow.value = newId
        _uiState.update {
            it.copy(
                currentSessionId = newId,
                mode = initialMode,
                isBusy = false,
                streamingMessage = null,
                pendingAttachment = null,
                statusBanner = null
            )
        }
    }

    fun openSession(session: ChatSession) {
        activeJob?.cancel()
        activeSessionIdFlow.value = session.id
        _uiState.update {
            it.copy(
                currentSessionId = session.id,
                mode = session.lastMode,
                isBusy = false,
                streamingMessage = null,
                pendingAttachment = null,
                statusBanner = null
            )
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            chatRepository.deleteSession(sessionId)
            if (_uiState.value.currentSessionId == sessionId) {
                startNewChat()
            }
        }
    }

    fun attachFileFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isReadingAttachment = true, statusBanner = null) }
            try {
                val attached = FileHelper.readPickedFile(appContext, uri)
                _uiState.update { state ->
                    val nextMode = if (attached.isText || attached.isPdf) {
                        if (state.mode == NoxszMode.CHAT) NoxszMode.FILES else state.mode
                    } else {
                        state.mode
                    }
                    state.copy(
                        pendingAttachment = attached,
                        isReadingAttachment = false,
                        mode = nextMode
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error reading attached file", e)
                _uiState.update {
                    it.copy(
                        isReadingAttachment = false,
                        statusBanner = e.localizedMessage ?: "No se pudo abrir el archivo."
                    )
                }
            }
        }
    }

    fun clearPendingAttachment() {
        _uiState.update { it.copy(pendingAttachment = null) }
    }

    fun inspectPendingAttachment() {
        val file = _uiState.value.pendingAttachment ?: return
        val viewer = when {
            file.bitmap != null -> FileViewerContent.ImageFile(file.name, file.bitmap)
            file.textContent != null -> FileViewerContent.TextFile(
                fileName = file.name,
                mimeType = file.mimeType,
                content = file.textContent,
                isTruncated = file.isTruncated
            )
            else -> FileViewerContent.PdfFile(file.name, file.sizeBytes)
        }
        _uiState.update { it.copy(viewerContent = viewer) }
    }

    fun inspectMessageAttachment(message: ChatMessage) {
        val text = message.attachedFileText
        val name = message.attachedFileName ?: "archivo"
        val mime = message.attachedFileMimeType ?: "text/plain"
        if (!text.isNullOrEmpty()) {
            _uiState.update {
                it.copy(
                    viewerContent = FileViewerContent.TextFile(
                        fileName = name,
                        mimeType = mime,
                        content = text
                    )
                )
            }
        } else if (message.attachedImagePath != null) {
            _uiState.update { it.copy(fullscreenImagePath = message.attachedImagePath) }
        } else {
            _uiState.update {
                it.copy(viewerContent = FileViewerContent.PdfFile(name, message.attachedFileSizeBytes))
            }
        }
    }

    fun inspectGeneratedFile(file: GeneratedFileAttachment) {
        _uiState.update {
            it.copy(
                viewerContent = FileViewerContent.TextFile(
                    fileName = file.fileName,
                    mimeType = "text/${file.extension}",
                    content = file.content
                )
            )
        }
    }

    fun closeFileViewer() {
        _uiState.update { it.copy(viewerContent = null) }
    }

    fun openFullscreenImage(path: String) {
        _uiState.update { it.copy(fullscreenImagePath = path) }
    }

    fun closeFullscreenImage() {
        _uiState.update { it.copy(fullscreenImagePath = null) }
    }

    fun requestSaveGeneratedFile(file: GeneratedFileAttachment) {
        _uiState.update { it.copy(pendingSaveFile = file) }
    }

    fun completeSaveGeneratedFile(uri: Uri?) {
        val file = _uiState.value.pendingSaveFile
        _uiState.update { it.copy(pendingSaveFile = null) }
        if (uri == null || file == null) return
        viewModelScope.launch {
            try {
                FileHelper.writeTextToUri(appContext, uri, file.content)
                _uiState.update { it.copy(statusBanner = "Archivo guardado: ${file.fileName}") }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving generated file", e)
                _uiState.update { it.copy(statusBanner = e.localizedMessage ?: "No se pudo guardar el archivo.") }
            }
        }
    }

    fun requestSaveImage(imagePath: String) {
        _uiState.update { it.copy(pendingSaveImagePath = imagePath) }
    }

    fun completeSaveImage(uri: Uri?) {
        val path = _uiState.value.pendingSaveImagePath
        _uiState.update { it.copy(pendingSaveImagePath = null) }
        if (uri == null || path == null) return
        viewModelScope.launch {
            try {
                FileHelper.writeImagePathToUri(appContext, uri, path)
                _uiState.update { it.copy(statusBanner = "Imagen guardada correctamente.") }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving image", e)
                _uiState.update { it.copy(statusBanner = e.localizedMessage ?: "No se pudo guardar la imagen.") }
            }
        }
    }

    fun shareGeneratedFile(file: GeneratedFileAttachment) {
        try {
            FileHelper.shareTextFile(appContext, file.fileName, file.content)
        } catch (e: Exception) {
            Log.e(TAG, "Error sharing file", e)
            _uiState.update { it.copy(statusBanner = "No se pudo compartir el archivo.") }
        }
    }

    fun shareImage(imagePath: String) {
        try {
            FileHelper.shareImageFile(appContext, imagePath)
        } catch (e: Exception) {
            Log.e(TAG, "Error sharing image", e)
            _uiState.update { it.copy(statusBanner = "No se pudo compartir la imagen.") }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun stopGeneration() {
        activeJob?.cancel()
        activeJob = null
        val streaming = _uiState.value.streamingMessage
        _uiState.update { it.copy(isBusy = false, streamingMessage = null) }
        if (streaming != null && streaming.text.isNotBlank()) {
            viewModelScope.launch {
                val (cleanText, files) = FileHelper.parseNoxszFiles(streaming.text, isStreaming = false)
                chatRepository.saveMessage(
                    streaming.copy(
                        text = cleanText,
                        generatedFiles = files,
                        isStreaming = false,
                        isGeneratingImage = false
                    )
                )
            }
        }
    }

    fun sendQuickPrompt(prompt: String, modeOverride: NoxszMode? = null) {
        if (modeOverride != null) {
            _uiState.update { it.copy(mode = modeOverride) }
        }
        sendMessage(overridePrompt = prompt)
    }

    fun sendMessage(overridePrompt: String? = null) {
        val state = _uiState.value
        if (state.isBusy) return

        val promptText = (overridePrompt ?: state.inputText).trim()
        val attachment = state.pendingAttachment
        if (promptText.isBlank() && attachment == null) return

        val sessionId = state.currentSessionId
        val activeMode = state.mode
        val activeSpeed = state.speed
        val activePersonality = personality.value
        val activeCustomPersonality = customPersonalityText.value
        val memoryActive = isMemoryEnabled.value
        val aspectRatio = state.imageAspectRatio
        val isImageFlow = aiRepository.shouldGenerateImage(activeMode, promptText, attachment)

        _uiState.update {
            it.copy(
                inputText = if (overridePrompt == null) "" else it.inputText,
                pendingAttachment = null,
                isBusy = true,
                statusBanner = null
            )
        }

        activeJob = viewModelScope.launch {
            val savedUserImagePath = attachment?.bitmap?.let { bmp ->
                runCatching { FileHelper.saveBitmapToAppStorage(appContext, bmp, "upload") }.getOrNull()
            }

            val userMsg = ChatMessage(
                sessionId = sessionId,
                isUser = true,
                text = promptText.ifBlank { "Revisa este archivo adjunto." },
                mode = activeMode,
                attachedFileName = attachment?.name,
                attachedFileMimeType = attachment?.mimeType,
                attachedFileText = attachment?.textContent,
                attachedFileSizeBytes = attachment?.sizeBytes ?: 0L,
                attachedImagePath = savedUserImagePath,
                timestamp = System.currentTimeMillis()
            )

            val historySnapshot = chatRepository.getMessagesSnapshot(sessionId)
            val sessionTitle = buildSessionTitle(historySnapshot, userMsg.text, attachment?.name)
            chatRepository.saveSession(
                ChatSession(
                    id = sessionId,
                    title = sessionTitle,
                    lastMode = activeMode,
                    updatedAt = System.currentTimeMillis()
                )
            )
            chatRepository.saveMessage(userMsg)

            val assistantId = UUID.randomUUID().toString()
            val initialAssistant = ChatMessage(
                id = assistantId,
                sessionId = sessionId,
                isUser = false,
                text = "",
                mode = if (isImageFlow) NoxszMode.IMAGE else activeMode,
                isStreaming = !isImageFlow,
                isGeneratingImage = isImageFlow,
                timestamp = System.currentTimeMillis() + 1
            )
            _uiState.update { it.copy(streamingMessage = initialAssistant) }

            try {
                if (isImageFlow) {
                    val bitmap = aiRepository.generateOrEditImage(
                        prompt = promptText.ifBlank { "Mejora visualmente esta imagen manteniendo su esencia." },
                        aspectRatio = aspectRatio,
                        referenceBitmap = attachment?.bitmap
                    )
                    val savedPath = FileHelper.saveBitmapToAppStorage(appContext, bitmap, "noxsz_img")
                    val finalMsg = initialAssistant.copy(
                        text = if (attachment?.bitmap != null) {
                            "Aquí tienes tu imagen editada:"
                        } else {
                            "Aquí tienes la imagen generada:"
                        },
                        generatedImagePath = savedPath,
                        isStreaming = false,
                        isGeneratingImage = false
                    )
                    chatRepository.saveMessage(finalMsg)
                    _uiState.update { it.copy(isBusy = false, streamingMessage = null) }
                } else {
                    val connectorsSnapshot = chatRepository.getConnectorsSnapshot()
                    val refreshedConnectors = connectorsSnapshot.map { c ->
                        if (c.type == ConnectorType.ROBLOX_STUDIO && c.isEnabled && c.endpointUrl.isNotBlank()) {
                            val check = ConnectorBridgeClient.checkConnection(c)
                            val updated = c.copy(
                                isConnected = check.isConnected,
                                openCreationName = check.openCreationName,
                                lastStatusMessage = check.statusMessage,
                                lastCheckedAt = System.currentTimeMillis()
                            )
                            chatRepository.saveConnector(updated)
                            updated
                        } else {
                            c
                        }
                    }

                    val memoriesSnapshot = if (memoryActive) {
                        chatRepository.getMemoriesSnapshot()
                    } else {
                        emptyList()
                    }

                    val rawFull = aiRepository.streamReply(
                        mode = activeMode,
                        speed = activeSpeed,
                        personality = activePersonality,
                        customPersonalityText = activeCustomPersonality,
                        isMemoryEnabled = memoryActive,
                        memories = memoriesSnapshot,
                        historyMessages = historySnapshot,
                        userPrompt = promptText,
                        attachedFile = attachment,
                        connectors = refreshedConnectors
                    ) { partial ->
                        val (cleanPartial, filesPartial) = FileHelper.parseNoxszFiles(partial, isStreaming = true)
                        _uiState.update { current ->
                            current.copy(
                                streamingMessage = initialAssistant.copy(
                                    text = cleanPartial,
                                    generatedFiles = filesPartial,
                                    isStreaming = true
                                )
                            )
                        }
                    }

                    if (rawFull.isBlank()) {
                        val errMsg = initialAssistant.copy(
                            text = "Noxsz no recibió texto del modelo. Intenta de nuevo.",
                            isStreaming = false,
                            isError = true
                        )
                        chatRepository.saveMessage(errMsg)
                    } else {
                        val (cleanFinal, filesFinal) = FileHelper.parseNoxszFiles(rawFull, isStreaming = false)

                        var notice: String? = null
                        var noticeSuccess = false
                        val rbxmxFile = filesFinal.firstOrNull {
                            it.extension.equals("rbxmx", ignoreCase = true) ||
                                it.extension.equals("rbxm", ignoreCase = true)
                        }
                        if (rbxmxFile != null) {
                            val robloxConnector = refreshedConnectors.firstOrNull {
                                it.type == ConnectorType.ROBLOX_STUDIO && it.isEnabled
                            }
                            if (robloxConnector != null && robloxConnector.endpointUrl.isNotBlank()) {
                                val insertResult = ConnectorBridgeClient.insertRobloxModel(
                                    connector = robloxConnector,
                                    modelName = rbxmxFile.fileName.substringBeforeLast('.'),
                                    rbxmxContent = rbxmxFile.content
                                )
                                notice = insertResult.message
                                noticeSuccess = insertResult.success
                            } else {
                                notice = "No hay ninguna creación abierta conectada en Roblox Studio; guarda o importa el archivo .rbxmx manualmente o configura el puente en Conectores."
                                noticeSuccess = false
                            }
                        }

                        val finalMsg = initialAssistant.copy(
                            text = cleanFinal.ifBlank {
                                if (filesFinal.isNotEmpty()) "Aquí tienes los archivos generados:" else rawFull
                            },
                            generatedFiles = filesFinal,
                            connectorNotice = notice,
                            connectorSuccess = noticeSuccess,
                            isStreaming = false
                        )
                        chatRepository.saveMessage(finalMsg)

                        if (memoryActive && attachment == null) {
                            launch {
                                val newMemories = aiRepository.extractMemoriesIfRelevant(
                                    userPrompt = promptText,
                                    assistantReply = cleanFinal,
                                    existingMemories = memoriesSnapshot
                                )
                                newMemories.forEach { mem ->
                                    chatRepository.saveMemory(MemoryEntry(content = mem))
                                }
                            }
                        }
                    }
                    _uiState.update { it.copy(isBusy = false, streamingMessage = null) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                val errMsg = initialAssistant.copy(
                    text = "La solicitud tardó demasiado y superó el tiempo de espera. Intenta de nuevo o usa el modo Rápido.",
                    isStreaming = false,
                    isGeneratingImage = false,
                    isError = true
                )
                chatRepository.saveMessage(errMsg)
                _uiState.update { it.copy(isBusy = false, streamingMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI request failed", e)
                val message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Ocurrió un error al conectar con el modelo de IA."
                val errMsg = initialAssistant.copy(
                    text = message,
                    isStreaming = false,
                    isGeneratingImage = false,
                    isError = true
                )
                chatRepository.saveMessage(errMsg)
                _uiState.update { it.copy(isBusy = false, streamingMessage = null) }
            }
        }
    }

    private fun buildSessionTitle(
        history: List<ChatMessage>,
        prompt: String,
        attachmentName: String?
    ): String {
        if (history.isNotEmpty()) {
            val firstUser = history.firstOrNull { it.isUser }?.text
            if (!firstUser.isNullOrBlank()) {
                return firstUser.take(42).let { if (firstUser.length > 42) "$it…" else it }
            }
        }
        val base = prompt.ifBlank { attachmentName ?: "Nuevo chat" }
        return base.take(42).let { if (base.length > 42) "$it…" else it }
    }
}
