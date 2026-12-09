package com.example.data.connector

import com.example.data.model.AppConnector
import com.example.data.model.ConnectorType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ConnectorCheckResult(
    val isConnected: Boolean,
    val openCreationName: String?,
    val statusMessage: String
)

data class ConnectorActionResult(
    val success: Boolean,
    val message: String
)

object ConnectorBridgeClient {

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 8_000

    suspend fun checkConnection(connector: AppConnector): ConnectorCheckResult = withContext(Dispatchers.IO) {
        val baseUrl = connector.endpointUrl.trim().trimEnd('/')
        if (baseUrl.isBlank() || (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://"))) {
            return@withContext ConnectorCheckResult(
                isConnected = false,
                openCreationName = null,
                statusMessage = "URL inválida. Usa http:// o https:// (ej. http://192.168.1.50:28443)."
            )
        }

        val targetUrl = if (connector.type == ConnectorType.ROBLOX_STUDIO) {
            "$baseUrl/status"
        } else {
            baseUrl
        }

        try {
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                if (connector.authToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${connector.authToken.trim()}")
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { BufferedReader(InputStreamReader(it)).readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                return@withContext ConnectorCheckResult(
                    isConnected = false,
                    openCreationName = null,
                    statusMessage = "El conector respondió con HTTP $code."
                )
            }

            if (connector.type == ConnectorType.ROBLOX_STUDIO) {
                val json = runCatching { JSONObject(body) }.getOrNull()
                val creationOpen = json?.optBoolean("creationOpen", false) ?: false
                val creationName = json?.optString("creationName", "")?.trim().orEmpty()
                return@withContext if (creationOpen && creationName.isNotEmpty()) {
                    ConnectorCheckResult(
                        isConnected = true,
                        openCreationName = creationName,
                        statusMessage = "Conectado • Creación abierta: $creationName"
                    )
                } else {
                    ConnectorCheckResult(
                        isConnected = true,
                        openCreationName = null,
                        statusMessage = "Conectado al puente, pero no hay ninguna creación abierta en Roblox Studio."
                    )
                }
            }

            ConnectorCheckResult(
                isConnected = true,
                openCreationName = null,
                statusMessage = "App conectada correctamente (HTTP $code)."
            )
        } catch (e: Exception) {
            ConnectorCheckResult(
                isConnected = false,
                openCreationName = null,
                statusMessage = "Sin conexión: ${e.localizedMessage ?: "no se pudo alcanzar el servidor"}"
            )
        }
    }

    suspend fun insertRobloxModel(
        connector: AppConnector,
        modelName: String,
        rbxmxContent: String
    ): ConnectorActionResult = withContext(Dispatchers.IO) {
        val baseUrl = connector.endpointUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            return@withContext ConnectorActionResult(
                success = false,
                message = "No hay una URL configurada en el conector de Roblox Studio."
            )
        }

        // Verify live status first so we NEVER insert if no creation is open
        val liveStatus = checkConnection(connector)
        if (!liveStatus.isConnected) {
            return@withContext ConnectorActionResult(
                success = false,
                message = "Conector de Roblox Studio desconectado (${liveStatus.statusMessage})."
            )
        }
        val openCreation = liveStatus.openCreationName
        if (openCreation.isNullOrBlank()) {
            return@withContext ConnectorActionResult(
                success = false,
                message = "No hay ninguna creación abierta en Roblox Studio, por lo que no se puede insertar el modelo automáticamente."
            )
        }

        try {
            val payload = JSONObject().apply {
                put("action", "insert_model")
                put("modelName", modelName)
                put("creationName", openCreation)
                put("format", "rbxmx")
                put("content", rbxmxContent)
            }.toString()

            val conn = (URL("$baseUrl/insert-model").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (connector.authToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${connector.authToken.trim()}")
                }
                outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { BufferedReader(InputStreamReader(it)).readText() }.orEmpty()
            conn.disconnect()

            if (code in 200..299) {
                val json = runCatching { JSONObject(body) }.getOrNull()
                val inserted = json?.optBoolean("inserted", true) ?: true
                if (inserted) {
                    ConnectorActionResult(
                        success = true,
                        message = "Modelo \"$modelName\" insertado automáticamente en la creación abierta: $openCreation."
                    )
                } else {
                    ConnectorActionResult(
                        success = false,
                        message = json?.optString("message").orEmpty().ifBlank {
                            "El puente no pudo insertar el modelo en $openCreation."
                        }
                    )
                }
            } else {
                ConnectorActionResult(
                    success = false,
                    message = "El puente de Roblox Studio devolvió HTTP $code."
                )
            }
        } catch (e: Exception) {
            ConnectorActionResult(
                success = false,
                message = "Error al enviar el modelo al conector: ${e.localizedMessage ?: "error de red"}"
            )
        }
    }

    suspend fun pushPayloadToCustomApp(
        connector: AppConnector,
        title: String,
        content: String
    ): ConnectorActionResult = withContext(Dispatchers.IO) {
        val baseUrl = connector.endpointUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            return@withContext ConnectorActionResult(false, "URL vacía.")
        }
        try {
            val payload = JSONObject().apply {
                put("source", "Noxsz")
                put("title", title)
                put("content", content)
                put("timestamp", System.currentTimeMillis())
            }.toString()

            val conn = (URL(baseUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (connector.authToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${connector.authToken.trim()}")
                }
                outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                ConnectorActionResult(true, "Enviado correctamente a ${connector.name} (HTTP $code).")
            } else {
                ConnectorActionResult(false, "${connector.name} devolvió HTTP $code.")
            }
        } catch (e: Exception) {
            ConnectorActionResult(false, "Error al enviar a ${connector.name}: ${e.localizedMessage ?: "sin respuesta"}")
        }
    }

    val ROBLOX_BRIDGE_PLUGIN_LUAU = """
--!strict
-- Plugin Puente Noxsz -> Roblox Studio
-- Coloca este Script dentro de la carpeta Plugins de Roblox Studio (Guardar como Plugin Local).
-- Activa HttpService.HttpEnabled = true en Game Settings -> Security.
-- Requiere un servidor puente local en tu PC (por ejemplo en http://127.0.0.1:28443 o tu IP LAN)
-- que reenvíe /status e /insert-model entre Noxsz y este plugin.

local HttpService = game:GetService("HttpService")
local ChangeHistoryService = game:GetService("ChangeHistoryService")

local BRIDGE_URL = "http://127.0.0.1:28443" -- Cambia al puerto de tu puente local
local POLL_INTERVAL = 2.0

local toolbar = plugin:CreateToolbar("Noxsz Conector")
local toggleBtn = toolbar:CreateButton(
	"Conectar Noxsz",
	"Activa o pausa el puente automático con Noxsz",
	"rbxassetid://6031075938"
)

local isActive = false

local function reportOpenCreation()
	local isOpen = game.PlaceId ~= 0 or #workspace:GetChildren() > 0 or game.Name ~= ""
	local payload = HttpService:JSONEncode({
		app = "Roblox Studio",
		creationOpen = isOpen,
		creationName = game.Name ~= "" and game.Name or "Creación sin título",
		placeId = game.PlaceId,
	})
	pcall(function()
		HttpService:RequestAsync({
			Url = BRIDGE_URL .. "/studio-heartbeat",
			Method = "POST",
			Headers = { ["Content-Type"] = "application/json" },
			Body = payload,
		})
	end)
end

local function pollPendingModels()
	local ok, res = pcall(function()
		return HttpService:RequestAsync({
			Url = BRIDGE_URL .. "/pending-models",
			Method = "GET",
		})
	end)
	if not ok or not res.Success then
		return
	end
	local decodedOk, data = pcall(function()
		return HttpService:JSONDecode(res.Body)
	end)
	if not decodedOk or type(data) ~= "table" or type(data.models) ~= "table" then
		return
	end
	for _, item in ipairs(data.models) do
		if type(item.parts) == "table" then
			ChangeHistoryService:SetWaypoint("Noxsz Insertar Modelo")
			local model = Instance.new("Model")
			model.Name = tostring(item.modelName or "ModeloNoxsz")
			for _, p in ipairs(item.parts) do
				local part = Instance.new("Part")
				part.Name = tostring(p.name or "Parte")
				part.Anchored = true
				part.Size = Vector3.new(p.sx or 4, p.sy or 1, p.sz or 4)
				part.CFrame = CFrame.new(p.px or 0, p.py or 0, p.pz or 0)
				if p.color then
					part.Color = Color3.fromRGB(p.color[1] or 200, p.color[2] or 200, p.color[3] or 200)
				end
				part.Parent = model
			end
			model.Parent = workspace
			ChangeHistoryService:SetWaypoint("Noxsz Modelo Insertado")
		end
	end
end

toggleBtn.Click:Connect(function()
	isActive = not isActive
	toggleBtn:SetActive(isActive)
	if isActive then
		warn("[Noxsz Conector] Puente activo para la creación: " .. game.Name)
		task.spawn(function()
			while isActive do
				reportOpenCreation()
				pollPendingModels()
				task.wait(POLL_INTERVAL)
			end
		end)
	else
		warn("[Noxsz Conector] Puente pausado.")
	end
end)
""".trimIndent()
}
