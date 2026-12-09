package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppConnector
import com.example.data.model.ConnectorType
import com.example.ui.theme.NoxszAmber
import com.example.ui.theme.NoxszCoralError
import com.example.ui.theme.NoxszEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectorsDialog(
    connectors: List<AppConnector>,
    testingConnectorId: String?,
    onDismiss: () -> Unit,
    onSaveConnector: (AppConnector) -> Unit,
    onDeleteConnector: (String) -> Unit,
    onTestConnector: (AppConnector) -> Unit,
    onViewRobloxPlugin: () -> Unit,
    onDownloadRobloxPlugin: () -> Unit
) {
    var showAddCustomDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_connectors_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar conectores",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "Conectores",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Conecta apps externas y Roblox Studio en vivo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showAddCustomDialog = true },
                            modifier = Modifier.testTag("add_custom_connector_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Agregar conector de app",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Inserción automática en Roblox Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Cuando conectes el puente HTTP de Roblox Studio y tengas una creación abierta, Noxsz insertará los modelos 3D directamente en tu creación. Si no tienes ninguna creación abierta o el puente está desconectado, no podrá insertarlos automáticamente y te dará el archivo .rbxmx.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(connectors, key = { it.id }) { connector ->
                    ConnectorCard(
                        connector = connector,
                        isTesting = testingConnectorId == connector.id,
                        onSave = onSaveConnector,
                        onDelete = if (connector.type == ConnectorType.CUSTOM_APP) {
                            { onDeleteConnector(connector.id) }
                        } else {
                            null
                        },
                        onTest = { onTestConnector(it) },
                        onViewPlugin = onViewRobloxPlugin,
                        onDownloadPlugin = onDownloadRobloxPlugin
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showAddCustomDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_connector_footer_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Conectar otra app o webhook")
                    }
                }
            }
        }
    }

    if (showAddCustomDialog) {
        AddCustomConnectorDialog(
            onDismiss = { showAddCustomDialog = false },
            onAdd = { name, url, token ->
                val item = AppConnector(
                    name = name.trim(),
                    type = ConnectorType.CUSTOM_APP,
                    endpointUrl = url.trim(),
                    authToken = token.trim(),
                    isEnabled = true,
                    lastStatusMessage = "Listo para probar conexión"
                )
                onSaveConnector(item)
                showAddCustomDialog = false
                onTestConnector(item)
            }
        )
    }
}

@Composable
private fun ConnectorCard(
    connector: AppConnector,
    isTesting: Boolean,
    onSave: (AppConnector) -> Unit,
    onDelete: (() -> Unit)?,
    onTest: (AppConnector) -> Unit,
    onViewPlugin: () -> Unit,
    onDownloadPlugin: () -> Unit
) {
    var urlInput by remember(connector.id, connector.endpointUrl) { mutableStateOf(connector.endpointUrl) }
    var tokenInput by remember(connector.id, connector.authToken) { mutableStateOf(connector.authToken) }

    val statusDotColor = when {
        connector.type == ConnectorType.ROBLOX_STUDIO && connector.isConnected && !connector.openCreationName.isNullOrBlank() -> NoxszEmerald
        connector.isConnected -> NoxszAmber
        else -> NoxszCoralError
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = 1.dp,
                color = if (connector.isConnected) statusDotColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (connector.type == ConnectorType.ROBLOX_STUDIO) {
                                NoxszAmber.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (connector.type == ConnectorType.ROBLOX_STUDIO) Icons.Rounded.Extension else Icons.Rounded.Hub,
                        contentDescription = null,
                        tint = if (connector.type == ConnectorType.ROBLOX_STUDIO) NoxszAmber else MaterialTheme.colorScheme.primary
                    )
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = connector.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                    }
                    Text(
                        text = connector.type.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar conector",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = connector.isEnabled,
                    onCheckedChange = { checked ->
                        onSave(connector.copy(isEnabled = checked))
                    }
                )
            }
        }

        if (!connector.lastStatusMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = connector.lastStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusDotColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = {
                Text(
                    if (connector.type == ConnectorType.ROBLOX_STUDIO) {
                        "URL del puente (ej. http://192.168.1.50:28443)"
                    } else {
                        "URL del endpoint / webhook"
                    }
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("connector_url_${connector.id}")
        )

        OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            label = { Text("Token Bearer (opcional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val updated = connector.copy(
                        endpointUrl = urlInput.trim(),
                        authToken = tokenInput.trim()
                    )
                    onSave(updated)
                    onTest(updated)
                },
                enabled = !isTesting,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("test_connector_${connector.id}")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isTesting) "Probando…" else "Guardar y probar")
            }
        }

        if (connector.type == ConnectorType.ROBLOX_STUDIO) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewPlugin,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("view_roblox_plugin_button")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver Plugin")
                }
                OutlinedButton(
                    onClick = onDownloadPlugin,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("download_roblox_plugin_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Plugin .luau")
                }
            }
        }
    }
}

@Composable
private fun AddCustomConnectorDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo conector de app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL HTTP/HTTPS") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Token (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, url, token) },
                enabled = name.isNotBlank() && url.isNotBlank()
            ) {
                Text("Conectar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
