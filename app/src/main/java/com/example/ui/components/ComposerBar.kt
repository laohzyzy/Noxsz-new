package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.file.FileHelper
import com.example.data.model.AttachedFile
import com.example.data.model.ImageAspectRatioOption
import com.example.data.model.NoxszMode
import com.example.data.model.NoxszSpeed
import com.example.ui.theme.NoxszAmber
import com.example.ui.theme.NoxszEmerald

@Composable
fun ComposerBar(
    inputText: String,
    mode: NoxszMode,
    speed: NoxszSpeed,
    aspectRatio: ImageAspectRatioOption,
    pendingAttachment: AttachedFile?,
    isReadingAttachment: Boolean,
    isBusy: Boolean,
    onInputChange: (String) -> Unit,
    onSelectMode: (NoxszMode) -> Unit,
    onToggleSpeed: () -> Unit,
    onSelectAspectRatio: (ImageAspectRatioOption) -> Unit,
    onPickAnyFile: () -> Unit,
    onPickImage: () -> Unit,
    onInspectPendingAttachment: () -> Unit,
    onClearPendingAttachment: () -> Unit,
    onQuickFileAction: (String) -> Unit,
    onQuickRobloxPreset: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAttachMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (pendingAttachment != null) {
            PendingAttachmentBanner(
                file = pendingAttachment,
                onInspect = onInspectPendingAttachment,
                onClear = onClearPendingAttachment,
                onQuickAction = onQuickFileAction
            )
        } else if (isReadingAttachment) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Leyendo archivo…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoxszMode.entries.forEach { item ->
                val selected = mode == item
                val accent = when (item) {
                    NoxszMode.ROBLOX, NoxszMode.ROBLOX_MODEL -> NoxszAmber
                    NoxszMode.FILES -> NoxszEmerald
                    else -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    onClick = { onSelectMode(item) },
                    color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .testTag("mode_chip_${item.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = when (item) {
                                NoxszMode.CHAT -> Icons.Rounded.Bolt
                                NoxszMode.IMAGE -> Icons.Rounded.Image
                                NoxszMode.ROBLOX -> Icons.Rounded.Code
                                NoxszMode.ROBLOX_MODEL -> Icons.Rounded.ViewInAr
                                NoxszMode.FILES -> Icons.Rounded.Description
                            },
                            contentDescription = item.label,
                            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (mode == NoxszMode.IMAGE) {
                ImageAspectRatioOption.entries.forEach { ratio ->
                    val selected = aspectRatio == ratio
                    Surface(
                        onClick = { onSelectAspectRatio(ratio) },
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("aspect_ratio_${ratio.label}")
                    ) {
                        Text(
                            text = ratio.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onToggleSpeed,
                    color = if (speed == NoxszSpeed.FAST) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("speed_toggle_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (speed == NoxszSpeed.FAST) Icons.Rounded.Bolt else Icons.Rounded.Psychology,
                            contentDescription = "Velocidad de respuesta",
                            tint = if (speed == NoxszSpeed.FAST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = speed.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (speed == NoxszSpeed.FAST) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }
        }

        if (mode == NoxszMode.ROBLOX && pendingAttachment == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Modelo + Script puerta" to "Crea una puerta sci-fi completa para Roblox Studio: entrega un archivo .rbxmx con el modelo 3D bonito y detallado Y un archivo .luau con el script automático para abrirla con llave.",
                    "Obby checkpoints" to "Haz un script Luau para Roblox Studio de checkpoints en un Obby usando Leaderstats y SpawnLocation.",
                    "Espada combo + modelo" to "Crea una espada legendaria para Roblox Studio con su modelo 3D bonito (.rbxmx) Y su script Luau (.luau) de 3 golpes combo y cooldown.",
                    "NPC enemigo" to "Crea un script de NPC enemigo para Roblox Studio usando PathfindingService que persiga al jugador cercano."
                ).forEach { (label, prompt) ->
                    Surface(
                        onClick = { onQuickRobloxPreset(prompt) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = NoxszAmber,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else if (mode == NoxszMode.ROBLOX_MODEL && pendingAttachment == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Casa moderna" to "Crea un modelo 3D bonito y muy detallado para Roblox Studio (.rbxmx) de una casa moderna de dos pisos con ventanales de cristal, techo inclinado, terraza, piscina iluminada con neón cian y puerta principal.",
                    "Portal futurista" to "Crea un modelo 3D bonito y detallado para Roblox Studio (.rbxmx) de un portal de teletransporte sci-fi con columnas biseladas, arco circular de piezas, núcleo neón brillante y escalinata.",
                    "Fuente medieval" to "Crea un modelo 3D bonito y detallado para Roblox Studio (.rbxmx) de una fuente de plaza medieval de mármol y piedra con varios niveles, faroles cálidos y agua translúcida.",
                    "Trono dorado" to "Crea un modelo 3D bonito y detallado para Roblox Studio (.rbxmx) de un trono real épico con plataforma de escalones, pilares con gemas brillantes y respaldo ornamentado."
                ).forEach { (label, prompt) ->
                    Surface(
                        onClick = { onQuickRobloxPreset(prompt) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = NoxszAmber,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box {
                IconButton(
                    onClick = { showAttachMenu = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("attach_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.attach_file),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                DropdownMenu(
                    expanded = showAttachMenu,
                    onDismissRequest = { showAttachMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Subir cualquier archivo") },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                        onClick = {
                            showAttachMenu = false
                            onPickAnyFile()
                        },
                        modifier = Modifier.testTag("menu_pick_any_file")
                    )
                    DropdownMenuItem(
                        text = { Text("Subir imagen / foto") },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        onClick = {
                            showAttachMenu = false
                            onPickImage()
                        },
                        modifier = Modifier.testTag("menu_pick_image")
                    )
                }
            }

            val placeholderText = when (mode) {
                NoxszMode.CHAT -> stringResource(R.string.composer_hint)
                NoxszMode.IMAGE -> stringResource(R.string.composer_hint_image)
                NoxszMode.ROBLOX -> stringResource(R.string.composer_hint_roblox)
                NoxszMode.ROBLOX_MODEL -> "Describe el modelo 3D bonito para Roblox Studio…"
                NoxszMode.FILES -> stringResource(R.string.composer_hint_files)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = placeholderText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_input_field")
                )
            }

            val canSend = inputText.isNotBlank() || pendingAttachment != null
            Surface(
                onClick = {
                    if (isBusy) onStop() else if (canSend) onSend()
                },
                enabled = isBusy || canSend,
                color = when {
                    isBusy -> MaterialTheme.colorScheme.errorContainer
                    canSend -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = CircleShape,
                modifier = Modifier
                    .size(44.dp)
                    .testTag(if (isBusy) "stop_button" else "send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isBusy) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(if (isBusy) R.string.stop_generation else R.string.send_message),
                        tint = when {
                            isBusy -> MaterialTheme.colorScheme.error
                            canSend -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingAttachmentBanner(
    file: AttachedFile,
    onInspect: () -> Unit,
    onClear: () -> Unit,
    onQuickAction: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, NoxszEmerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (file.bitmap != null) {
                Image(
                    bitmap = file.bitmap.asImageBitmap(),
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NoxszEmerald.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = NoxszEmerald
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val info = buildString {
                    append(FileHelper.formatFileSize(file.sizeBytes))
                    if (file.lineCount > 0) append(" • ${file.lineCount} líneas")
                    if (file.isPdf) append(" • PDF")
                }
                Text(
                    text = info,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                onClick = onInspect,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("inspect_pending_file_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "Ver archivo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Ver",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("clear_pending_file_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Quitar archivo",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!file.isImage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickFileChip(
                    icon = Icons.Rounded.Search,
                    label = "Revisar todo",
                    onClick = {
                        onQuickAction("Revisa por completo todo lo que contiene el archivo ${file.name}, resume su estructura y dime si tiene errores o puntos a mejorar.")
                    }
                )
                QuickFileChip(
                    icon = Icons.Rounded.Spellcheck,
                    label = "Corregir faltas",
                    onClick = {
                        onQuickAction("Revisa el archivo ${file.name} para que esté bien, corrige todas las faltas de ortografía, gramática, puntuación o sintaxis, y devuélveme el archivo corregido completo.")
                    }
                )
                QuickFileChip(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = "Mejorar y devolver",
                    onClick = {
                        onQuickAction("Mejora por completo el archivo ${file.name} manteniendo su propósito original, corrige cualquier error y mándame el archivo mejorado listo para descargar.")
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickFileChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NoxszEmerald,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
