package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.file.FileHelper
import com.example.data.model.AppConnector
import com.example.data.model.ChatMessage
import com.example.data.model.GeneratedFileAttachment
import com.example.data.model.NoxszMode
import com.example.ui.theme.NoxszAmber
import com.example.ui.theme.NoxszCyan
import com.example.ui.theme.NoxszEmerald
import com.example.ui.theme.NoxszViolet
import kotlinx.coroutines.delay

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    activeConnectors: List<AppConnector>,
    onInspectUserAttachment: (ChatMessage) -> Unit,
    onInspectGeneratedFile: (GeneratedFileAttachment) -> Unit,
    onSaveGeneratedFile: (GeneratedFileAttachment) -> Unit,
    onShareGeneratedFile: (GeneratedFileAttachment) -> Unit,
    onPushFileToConnector: (AppConnector, GeneratedFileAttachment) -> Unit,
    onOpenFullscreenImage: (String) -> Unit,
    onSaveImage: (String) -> Unit,
    onShareImage: (String) -> Unit
) {
    if (message.isUser) {
        UserMessageBubble(
            message = message,
            onInspectAttachment = { onInspectUserAttachment(message) },
            onOpenImage = onOpenFullscreenImage
        )
    } else {
        AssistantMessageBlock(
            message = message,
            activeConnectors = activeConnectors,
            onInspectGeneratedFile = onInspectGeneratedFile,
            onSaveGeneratedFile = onSaveGeneratedFile,
            onShareGeneratedFile = onShareGeneratedFile,
            onPushFileToConnector = onPushFileToConnector,
            onOpenFullscreenImage = onOpenFullscreenImage,
            onSaveImage = onSaveImage,
            onShareImage = onShareImage
        )
    }
}

@Composable
private fun UserMessageBubble(
    message: ChatMessage,
    onInspectAttachment: () -> Unit,
    onOpenImage: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (message.attachedImagePath != null) {
                val bitmap by produceState<Bitmap?>(initialValue = null, message.attachedImagePath) {
                    value = FileHelper.loadBitmapFromPath(message.attachedImagePath)
                }
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Imagen adjunta del usuario",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenImage(message.attachedImagePath) }
                    )
                }
            } else if (!message.attachedFileName.isNullOrBlank()) {
                Surface(
                    onClick = onInspectAttachment,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("user_attachment_chip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = "Ver archivo adjunto",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = message.attachedFileName,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Toca para ver (${FileHelper.formatFileSize(message.attachedFileSizeBytes)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Abrir archivo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AssistantMessageBlock(
    message: ChatMessage,
    activeConnectors: List<AppConnector>,
    onInspectGeneratedFile: (GeneratedFileAttachment) -> Unit,
    onSaveGeneratedFile: (GeneratedFileAttachment) -> Unit,
    onShareGeneratedFile: (GeneratedFileAttachment) -> Unit,
    onPushFileToConnector: (AppConnector, GeneratedFileAttachment) -> Unit,
    onOpenFullscreenImage: (String) -> Unit,
    onSaveImage: (String) -> Unit,
    onShareImage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copiedResponse by remember { mutableStateOf(false) }
    LaunchedEffect(copiedResponse) {
        if (copiedResponse) {
            delay(1800)
            copiedResponse = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_noxsz_icon_1796841203252),
                contentDescription = "Noxsz",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
            )
            Text(
                text = "Noxsz",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (message.mode != NoxszMode.CHAT) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = message.mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.mode == NoxszMode.ROBLOX || message.mode == NoxszMode.ROBLOX_MODEL) {
                            NoxszAmber
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (message.isStreaming) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (message.isError) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            return
        }

        if (message.isGeneratingImage) {
            ImageGeneratingShimmerCard()
            return
        }

        if (message.isStreaming && message.text.isBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Generando respuesta…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (message.text.isNotBlank()) {
            MarkdownMessageContent(
                text = message.text,
                onSaveCodeAsFile = onSaveGeneratedFile
            )
        }

        if (!message.connectorNotice.isNullOrBlank()) {
            val badgeColor = if (message.connectorSuccess) NoxszEmerald else NoxszAmber
            Surface(
                color = badgeColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = message.connectorNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (message.generatedImagePath != null) {
            val bitmap by produceState<Bitmap?>(initialValue = null, message.generatedImagePath) {
                value = FileHelper.loadBitmapFromPath(message.generatedImagePath)
            }
            bitmap?.let { bmp ->
                val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                    .coerceIn(0.55f, 1.85f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Imagen creada por Noxsz",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect)
                            .clickable { onOpenFullscreenImage(message.generatedImagePath) }
                            .testTag("generated_image_preview")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionPill(
                            icon = Icons.Rounded.Download,
                            label = "Guardar",
                            onClick = { onSaveImage(message.generatedImagePath) },
                            modifier = Modifier.testTag("save_generated_image_button")
                        )
                        ActionPill(
                            icon = Icons.Rounded.Share,
                            label = "Compartir",
                            onClick = { onShareImage(message.generatedImagePath) },
                            modifier = Modifier.testTag("share_generated_image_button")
                        )
                    }
                }
            }
        }

        message.generatedFiles.forEach { file ->
            GeneratedFileCard(
                file = file,
                activeConnectors = activeConnectors,
                onView = { onInspectGeneratedFile(file) },
                onSave = { onSaveGeneratedFile(file) },
                onShare = { onShareGeneratedFile(file) },
                onPushConnector = { conn -> onPushFileToConnector(conn, file) }
            )
        }

        if (!message.isStreaming && message.text.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    onClick = {
                        clipboard.setText(AnnotatedString(message.text))
                        copiedResponse = true
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("copy_response_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (copiedResponse) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copiar respuesta",
                            tint = if (copiedResponse) NoxszEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (copiedResponse) "Copiado" else "Copiar respuesta",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copiedResponse) NoxszEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratedFileCard(
    file: GeneratedFileAttachment,
    activeConnectors: List<AppConnector>,
    onView: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPushConnector: (AppConnector) -> Unit
) {
    val isRobloxModel = file.extension.equals("rbxmx", ignoreCase = true) ||
        file.extension.equals("rbxm", ignoreCase = true)
    val partCount = remember(file.content) {
        if (isRobloxModel) {
            Regex("""<Item\s+class="(?:Part|WedgePart|CornerWedgePart|MeshPart|TrussPart)"""").findAll(file.content).count()
        } else 0
    }
    val cardAccent = if (isRobloxModel) NoxszAmber else NoxszEmerald

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, cardAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cardAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRobloxModel) Icons.Rounded.ViewInAr else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = cardAccent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (isRobloxModel && partCount > 0) {
                    "Modelo 3D Roblox • $partCount piezas • ${file.lineCount} líneas"
                } else {
                    "${file.extension.uppercase()} • ${file.lineCount} líneas • Listo para ver o guardar"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionPill(
                icon = Icons.Rounded.Visibility,
                label = "Ver",
                onClick = onView,
                modifier = Modifier.testTag("view_generated_file_button")
            )
            ActionPill(
                icon = Icons.Rounded.Download,
                label = "Guardar",
                onClick = onSave,
                highlighted = true,
                modifier = Modifier.testTag("save_generated_file_button")
            )
            ActionPill(
                icon = Icons.Rounded.Share,
                label = "Enviar",
                onClick = onShare,
                modifier = Modifier.testTag("share_generated_file_button")
            )
            activeConnectors.filter { it.isEnabled && it.endpointUrl.isNotBlank() }.forEach { connector ->
                ActionPill(
                    icon = Icons.Rounded.Extension,
                    label = "A ${connector.name.take(14)}",
                    onClick = { onPushConnector(connector) },
                    modifier = Modifier.testTag("push_file_connector_${connector.id}")
                )
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ImageGeneratingShimmerCard() {
    val transition = rememberInfiniteTransition(label = "img_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )

    val brush = Brush.linearGradient(
        colors = listOf(
            NoxszCyan.copy(alpha = 0.12f),
            NoxszViolet.copy(alpha = 0.24f),
            NoxszCyan.copy(alpha = 0.12f)
        ),
        start = Offset(shift - 400f, 0f),
        end = Offset(shift, 400f)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp
            )
            Text(
                text = "Noxsz está creando tu imagen…",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Generando en alta resolución (puede tardar 30–60 s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
