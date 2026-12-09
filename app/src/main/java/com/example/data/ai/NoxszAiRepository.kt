package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AppConnector
import com.example.data.model.AttachedFile
import com.example.data.model.ChatMessage
import com.example.data.model.ConnectorType
import com.example.data.model.ImageAspectRatioOption
import com.example.data.model.MemoryEntry
import com.example.data.model.NoxszMode
import com.example.data.model.NoxszPersonality
import com.example.data.model.NoxszSpeed
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NoxszAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MEMORY_TIMEOUT_MS = 12_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val IMAGE_INTENT_REGEX = Regex(
    """(?i)^(por favor\s+)?(genera|crea|haz|dibuja|ilustra|diseña|pinta|imagina|renderiza)\s+(una\s+|un\s+)?(imagen|foto|fotografía|ilustración|dibujo|arte|fondo|wallpaper|logo|personaje|retrato|paisaje)\b"""
)

class NoxszAiRepository {

    private fun buildPersonalityInstruction(
        personality: NoxszPersonality,
        customPersonalityText: String
    ): String {
        return when (personality) {
            NoxszPersonality.DEFAULT ->
                "Personalidad: equilibrada, rápida, clara, amable y muy útil."
            NoxszPersonality.NORMAL ->
                "Personalidad: normal y cercana, como hablar con un compañero natural, fluido y relajado."
            NoxszPersonality.DRY ->
                "Personalidad: SECA Y DIRECTA. Responde al grano, sin saludos largos, sin adornos, sin emojis innecesarios y con frases cortas y precisas."
            NoxszPersonality.CREATIVE ->
                "Personalidad: CREATIVA Y EXPRESIVA. Aporta ideas originales, analogías ingeniosas y soluciones con mucho estilo."
            NoxszPersonality.PROFESSIONAL ->
                "Personalidad: PROFESIONAL Y TÉCNICA. Usa un tono formal, estructurado, preciso y orientado a ingeniería."
            NoxszPersonality.CUSTOM -> {
                val custom = customPersonalityText.trim()
                if (custom.isNotEmpty()) {
                    "Personalidad personalizada definida por el usuario (síguela estrictamente): $custom"
                } else {
                    "Personalidad: equilibrada, rápida, clara y muy útil."
                }
            }
        }
    }

    private fun buildSystemInstruction(
        mode: NoxszMode,
        personality: NoxszPersonality,
        customPersonalityText: String
    ): Content = content {
        text(
            buildString {
                append(
                    "Eres Noxsz, una inteligencia artificial rápida, precisa, creativa y servicial. " +
                        "Responde siempre en el mismo idioma que el usuario (por defecto español claro y natural). " +
                        "Usa formato Markdown limpio cuando ayude a leer mejor (títulos breves, listas, negritas y bloques de código). "
                )
                append(buildPersonalityInstruction(personality, customPersonalityText))
                append("\n")
                append(
                    "IMPORTANTE SOBRE ARCHIVOS ENTREGABLES: Siempre que el usuario te pida devolver un archivo corregido, " +
                        "un archivo mejorado, crear archivos para descargar, o generar scripts y/o modelos 3D completos, " +
                        "además de tu explicación en el chat, puedes incluir UNO O VARIOS archivos completos usando etiquetas separadas:\n" +
                        "[NOXSZ_FILE:nombre_archivo.ext]\n" +
                        "...contenido completo aquí...\n" +
                        "[/NOXSZ_FILE]\n" +
                        "Puedes entregar un modelo (.rbxmx) Y uno o varios scripts (.luau) juntos en la misma respuesta cuando el proyecto lo requiera. " +
                        "Nunca resumas ni omitas partes dentro de [NOXSZ_FILE].\n"
                )
                when (mode) {
                    NoxszMode.ROBLOX -> append(
                        "MODO ROBLOX STUDIO (SCRIPTS Y MODELOS): Eres experto en Luau y arquitectura de Roblox Studio. " +
                            "Puedes crear scripts Luau completos (en bloques de código y/o en [NOXSZ_FILE:Nombre.luau]...[/NOXSZ_FILE]) Y TAMBIÉN modelos 3D detallados (.rbxmx) en la misma respuesta si el usuario pide un sistema con objeto/escenario + script. " +
                            "Indica siempre en qué ubicación de Roblox Studio va cada elemento (ServerScriptService, ReplicatedStorage, StarterPlayerScripts, StarterGui o Workspace) y usa buenas prácticas modernas de Luau (task.wait, task.spawn, validación segura en servidor)."
                    )
                    NoxszMode.ROBLOX_MODEL -> append(
                        "MODO MODELOS 3D BONITOS + SCRIPTS PARA ROBLOX STUDIO ACTIVO: Diseñas modelos 3D estilizados, proporcionados y con alto nivel de detalle en formato XML .rbxmx válido para Roblox Studio (<roblox version=\"4\">...</roblox>), y si hace falta funcionalidad también incluyes su script .luau.\n" +
                            "REGLAS DE CALIDAD ESTÉTICA (PROHIBIDO HACER CUBOS FEOS O SIMPLES):\n" +
                            "1. Construye modelos ricos de al menos 18 a 40 piezas bien organizadas dentro de un <Item class=\"Model\"> principal con sub-modelos lógicos (Estructura, Detalles, Iluminación, Decoración).\n" +
                            "2. Combina formas variadas: Part (Block, Cylinder, Ball via <token name=\"shape\">), WedgePart para techos inclinados/rampas/biseles y CornerWedgePart para esquinas.\n" +
                            "3. Usa paletas de colores armónicas (<Color3 name=\"Color\"><R>...</R><G>...</G><B>...</B></Color3>) y materiales reales de Roblox (<token name=\"Material\">): " +
                            "272 SmoothPlastic, 288 Neon, 528 WoodPlanks, 816 Slate, 1040 Metal, 1376 Marble, 1408 Cobblestone, 1568 Glass.\n" +
                            "4. Añade profundidad arquitectónica o escultórica: zócalos, marcos, columnas, molduras, escalones, ventanas translúcidas y <Item class=\"PointLight\">.\n" +
                            "5. Calcula cuidadosamente las coordenadas CFrame y Size para que todas las partes encajen alineadas sin huecos feos ni piezas flotando, con <bool name=\"Anchored\">true</bool>.\n" +
                            "6. Envuelve el XML .rbxmx completo dentro de [NOXSZ_FILE:NombreDelModelo.rbxmx]...[/NOXSZ_FILE], y si el usuario pidió que el modelo haga algo (puerta, espada, portal, tienda), agrega también [NOXSZ_FILE:ScriptDelModelo.luau]...[/NOXSZ_FILE] en la misma respuesta."
                    )
                    NoxszMode.FILES -> append(
                        "MODO REVISIÓN Y MEJORA DE ARCHIVOS ACTIVO: Inspecciona todo el contenido del archivo adjunto con máximo cuidado. " +
                            "Detecta errores de ortografía, acentuación, puntuación, redacción, formato, estructura o código. " +
                            "Explica claramente los hallazgos y, cuando el usuario pida corrección o mejora, entrega el archivo completo ya corregido dentro de [NOXSZ_FILE:nombre_mejorado.ext]...[/NOXSZ_FILE]."
                    )
                    else -> Unit
                }
            }
        )
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        mode: NoxszMode,
        personality: NoxszPersonality,
        customPersonalityText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(mode, personality, customPersonalityText)
    )

    private val memorySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "memories" to Schema.array(
                    items = Schema.string(),
                    description = "Hechos breves y útiles para recordar en futuros chats (nombre, gustos, proyectos, reglas)."
                )
            )
        )
    }

    private val memoryExtractorModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memorySchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val imageModelSquare: GenerativeModel by lazy { createImageModel(AspectRatio.SQUARE_1x1) }
    private val imageModelLandscape: GenerativeModel by lazy { createImageModel(AspectRatio.LANDSCAPE_16x9) }
    private val imageModelPortrait: GenerativeModel by lazy { createImageModel(AspectRatio.PORTRAIT_9x16) }

    private fun createImageModel(aspectRatio: AspectRatio): GenerativeModel {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    fun shouldGenerateImage(mode: NoxszMode, prompt: String, attachedFile: AttachedFile?): Boolean {
        if (mode == NoxszMode.IMAGE) return true
        if (mode == NoxszMode.CHAT && attachedFile?.isText != true && attachedFile?.isPdf != true) {
            return IMAGE_INTENT_REGEX.containsMatchIn(prompt.trim())
        }
        return false
    }

    suspend fun streamReply(
        mode: NoxszMode,
        speed: NoxszSpeed,
        personality: NoxszPersonality,
        customPersonalityText: String,
        isMemoryEnabled: Boolean,
        memories: List<MemoryEntry>,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedFile: AttachedFile?,
        connectors: List<AppConnector>,
        onChunk: (String) -> Unit
    ): String {
        val historyContent = buildHistory(historyMessages)
        val userContent = buildUserContent(
            prompt = userPrompt,
            attachedFile = attachedFile,
            connectors = connectors,
            mode = mode,
            isMemoryEnabled = isMemoryEnabled,
            memories = memories
        )

        return if (speed == NoxszSpeed.FAST) {
            val fastModel = createTextModel(
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
                mode = mode,
                personality = personality,
                customPersonalityText = customPersonalityText
            )
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(fastModel, historyContent, userContent, onChunk)
            }
        } else {
            val primary = createTextModel(
                modelName = "gemini-4-hydrogen",
                level = ThinkingLevel.LOW,
                mode = mode,
                personality = personality,
                customPersonalityText = customPersonalityText
            )
            val fallback = createTextModel(
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
                mode = mode,
                personality = personality,
                customPersonalityText = customPersonalityText
            )
            runWithFallback(primary, fallback) { model ->
                streamWithModel(model, historyContent, userContent, onChunk)
            }
        }
    }

    suspend fun extractMemoriesIfRelevant(
        userPrompt: String,
        assistantReply: String,
        existingMemories: List<MemoryEntry>
    ): List<String> {
        if (userPrompt.isBlank()) return emptyList()
        return try {
            val existingText = if (existingMemories.isEmpty()) {
                "(ninguna todavía)"
            } else {
                existingMemories.joinToString("\n") { "- ${it.content}" }
            }
            val extractionPrompt = """
Analiza el último mensaje del usuario y determina si compartió información duradera que convenga recordar en futuros chats (por ejemplo: su nombre, gustos, proyectos en los que trabaja, juego de Roblox, estilo preferido, o si pidió explícitamente "recuerda que...").
Si no hay nada importante o ya está incluido en las memorias existentes, devuelve una lista vacía [].
Máximo 2 recuerdos breves en español.

Memorias ya guardadas:
$existingText

Mensaje del usuario:
$userPrompt

Respuesta resumida de la IA:
${assistantReply.take(400)}
""".trimIndent()

            val jsonStr = withTimeout(MEMORY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                memoryExtractorModel.generateContentStream(extractionPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) return emptyList()
            val obj = JSONObject(jsonStr)
            val arr = obj.optJSONArray("memories") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotBlank() && existingMemories.none { it.content.equals(item, ignoreCase = true) }) {
                        add(item)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Background memory extraction skipped", e)
            emptyList()
        }
    }

    private suspend fun streamWithModel(
        model: GenerativeModel,
        history: List<Content>,
        userContent: Content,
        onChunk: (String) -> Unit
    ): String {
        val chat = model.startChat(history = history)
        val accumulated = StringBuilder()
        chat.sendMessageStream(userContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onChunk(accumulated.toString())
            }
        }
        return accumulated.toString()
    }

    suspend fun generateOrEditImage(
        prompt: String,
        aspectRatio: ImageAspectRatioOption,
        referenceBitmap: Bitmap? = null
    ): Bitmap {
        val model = when (aspectRatio) {
            ImageAspectRatioOption.SQUARE_1_1 -> imageModelSquare
            ImageAspectRatioOption.LANDSCAPE_16_9 -> imageModelLandscape
            ImageAspectRatioOption.PORTRAIT_9_16 -> imageModelPortrait
        }

        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            if (referenceBitmap != null) {
                model.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                model.generateContent(prompt)
            }
        }

        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException("El modelo no devolvió ninguna imagen. Intenta detallar un poco más tu descripción.")
    }

    private fun buildHistory(messages: List<ChatMessage>): List<Content> {
        return messages
            .filter { !it.isError && !it.isStreaming && !it.isGeneratingImage }
            .takeLast(16)
            .mapNotNull { msg ->
                val body = buildString {
                    if (!msg.attachedFileName.isNullOrBlank()) {
                        append("[Archivo adjunto: ${msg.attachedFileName}]\n")
                        if (!msg.attachedFileText.isNullOrBlank()) {
                            append(msg.attachedFileText.take(8_000))
                            append("\n\n")
                        }
                    }
                    if (msg.text.isNotBlank()) {
                        append(msg.text)
                    } else if (msg.generatedImagePath != null) {
                        append("[Imagen generada]")
                    }
                }.trim()

                if (body.isBlank()) null
                else content(if (msg.isUser) "user" else "model") { text(body) }
            }
    }

    private fun buildUserContent(
        prompt: String,
        attachedFile: AttachedFile?,
        connectors: List<AppConnector>,
        mode: NoxszMode,
        isMemoryEnabled: Boolean,
        memories: List<MemoryEntry>
    ): Content = content {
        if (isMemoryEnabled && memories.isNotEmpty()) {
            val memoryBlock = buildString {
                append("[MEMORIA RECORDADA DE CHATS ANTERIORES]\n")
                memories.take(20).forEach { mem ->
                    append("- ${mem.content}\n")
                }
            }
            text(memoryBlock)
        }

        if (mode == NoxszMode.ROBLOX || mode == NoxszMode.ROBLOX_MODEL || connectors.any { it.isEnabled }) {
            val robloxConnector = connectors.firstOrNull { it.type == ConnectorType.ROBLOX_STUDIO && it.isEnabled }
            val statusSummary = buildString {
                append("[ESTADO DE CONECTORES EN TIEMPO REAL]\n")
                if (robloxConnector == null) {
                    append("- Conector Roblox Studio: desactivado o sin configurar.\n")
                } else if (!robloxConnector.isConnected) {
                    append("- Conector Roblox Studio: DESCONECTADO (no hay creación abierta alcanzable).\n")
                } else if (robloxConnector.openCreationName.isNullOrBlank()) {
                    append("- Conector Roblox Studio: conectado al puente, pero NO hay ninguna creación abierta actualmente.\n")
                } else {
                    append("- Conector Roblox Studio: CONECTADO con creación abierta llamada \"${robloxConnector.openCreationName}\". Si generas un archivo .rbxmx, la app lo insertará automáticamente en esta creación.\n")
                }
                val otherActive = connectors.filter { it.type == ConnectorType.CUSTOM_APP && it.isEnabled && it.isConnected }
                if (otherActive.isNotEmpty()) {
                    append("- Apps conectadas activas: ${otherActive.joinToString { it.name }}\n")
                }
            }
            text(statusSummary)
        }

        if (attachedFile != null) {
            when {
                attachedFile.bitmap != null -> {
                    image(attachedFile.bitmap)
                }
                attachedFile.pdfBytes != null -> {
                    inlineData(attachedFile.pdfBytes, "application/pdf")
                }
                attachedFile.textContent != null -> {
                    text(
                        buildString {
                            append("--- INICIO DEL ARCHIVO: ${attachedFile.name} ")
                            append("(${attachedFile.lineCount} líneas, tipo ${attachedFile.mimeType}) ---\n")
                            append(attachedFile.textContent)
                            if (attachedFile.isTruncated) {
                                append("\n[Nota: el archivo era muy extenso y se envió la porción principal]")
                            }
                            append("\n--- FIN DEL ARCHIVO ---")
                        }
                    )
                }
            }
        }
        val finalPrompt = prompt.ifBlank {
            if (attachedFile != null) {
                "Revisa por completo este archivo (${attachedFile.name}), resume qué contiene y señala errores o mejoras."
            } else {
                "Hola"
            }
        }
        text(finalPrompt)
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }
}
