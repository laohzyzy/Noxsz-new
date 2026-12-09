package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.NoxszSpeed
import com.example.ui.NoxszViewModel
import com.example.ui.components.ChatMessageItem
import com.example.ui.components.ComposerBar
import com.example.ui.components.ConnectorsDialog
import com.example.ui.components.FileViewerDialog
import com.example.ui.components.ImageViewerDialog
import com.example.ui.components.NoxszDrawerContent
import com.example.ui.components.SettingsDialog
import com.example.ui.components.WelcomeHero
import com.example.ui.theme.NoxszEmerald
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoxszScreen(
    viewModel: NoxszViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val connectors by viewModel.connectors.collectAsStateWithLifecycle()
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val personality by viewModel.personality.collectAsStateWithLifecycle()
    val customPersonalityText by viewModel.customPersonalityText.collectAsStateWithLifecycle()
    val isMemoryEnabled by viewModel.isMemoryEnabled.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileFromUri(uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachFileFromUri(uri)
        }
    }

    val createTextFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        viewModel.completeSaveGeneratedFile(uri)
    }

    val createImageFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        viewModel.completeSaveImage(uri)
    }

    LaunchedEffect(uiState.pendingSaveFile) {
        val file = uiState.pendingSaveFile
        if (file != null) {
            createTextFileLauncher.launch(file.fileName)
        }
    }

    LaunchedEffect(uiState.pendingSaveImagePath) {
        val path = uiState.pendingSaveImagePath
        if (path != null) {
            createImageFileLauncher.launch("noxsz_imagen_${System.currentTimeMillis()}.png")
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val banner = uiState.statusBanner
        if (!banner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(banner)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(messages.size, uiState.streamingMessage?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val hasLiveConnector = connectors.any { it.isEnabled && it.isConnected }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            NoxszDrawerContent(
                sessions = sessions,
                connectors = connectors,
                currentSessionId = uiState.currentSessionId,
                personality = personality,
                isMemoryEnabled = isMemoryEnabled,
                onNewChat = { mode ->
                    viewModel.startNewChat(mode)
                    scope.launch { drawerState.close() }
                },
                onOpenSession = { session ->
                    viewModel.openSession(session)
                    scope.launch { drawerState.close() }
                },
                onDeleteSession = { sessionId ->
                    viewModel.deleteSession(sessionId)
                },
                onOpenConnectors = {
                    scope.launch { drawerState.close() }
                    viewModel.openConnectorsSheet()
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    viewModel.openSettingsSheet()
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.open_menu),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_noxsz_icon_1796841203252),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "Noxsz",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                onClick = { viewModel.toggleSpeed() },
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("topbar_speed_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.speed == NoxszSpeed.FAST) {
                                            Icons.Rounded.Bolt
                                        } else {
                                            Icons.Rounded.Psychology
                                        },
                                        contentDescription = null,
                                        tint = if (uiState.speed == NoxszSpeed.FAST) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = uiState.speed.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.openConnectorsSheet() },
                            modifier = Modifier.testTag("topbar_connectors_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = "Conectores",
                                tint = if (hasLiveConnector) NoxszEmerald else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openSettingsSheet() },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Ajustes",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = { viewModel.startNewChat() },
                            modifier = Modifier.testTag("topbar_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddComment,
                                contentDescription = stringResource(R.string.new_chat),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    if (messages.isEmpty()) {
                        WelcomeHero(
                            onStarterPrompt = { prompt, mode ->
                                viewModel.sendQuickPrompt(prompt, mode)
                            },
                            onPickFile = {
                                openDocumentLauncher.launch(arrayOf("*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatMessageItem(
                                    message = msg,
                                    activeConnectors = connectors,
                                    onInspectUserAttachment = { viewModel.inspectMessageAttachment(it) },
                                    onInspectGeneratedFile = { viewModel.inspectGeneratedFile(it) },
                                    onSaveGeneratedFile = { viewModel.requestSaveGeneratedFile(it) },
                                    onShareGeneratedFile = { viewModel.shareGeneratedFile(it) },
                                    onPushFileToConnector = { conn, file ->
                                        viewModel.pushFileToConnector(conn, file)
                                    },
                                    onOpenFullscreenImage = { viewModel.openFullscreenImage(it) },
                                    onSaveImage = { viewModel.requestSaveImage(it) },
                                    onShareImage = { viewModel.shareImage(it) }
                                )
                            }
                        }
                    }

                    ComposerBar(
                        inputText = uiState.inputText,
                        mode = uiState.mode,
                        speed = uiState.speed,
                        aspectRatio = uiState.imageAspectRatio,
                        pendingAttachment = uiState.pendingAttachment,
                        isReadingAttachment = uiState.isReadingAttachment,
                        isBusy = uiState.isBusy,
                        onInputChange = { viewModel.updateInputText(it) },
                        onSelectMode = { viewModel.selectMode(it) },
                        onToggleSpeed = { viewModel.toggleSpeed() },
                        onSelectAspectRatio = { viewModel.selectAspectRatio(it) },
                        onPickAnyFile = { openDocumentLauncher.launch(arrayOf("*/*")) },
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onInspectPendingAttachment = { viewModel.inspectPendingAttachment() },
                        onClearPendingAttachment = { viewModel.clearPendingAttachment() },
                        onQuickFileAction = { prompt -> viewModel.sendQuickPrompt(prompt) },
                        onQuickRobloxPreset = { prompt -> viewModel.sendQuickPrompt(prompt) },
                        onSend = { viewModel.sendMessage() },
                        onStop = { viewModel.stopGeneration() }
                    )
                }
            }
        }
    }

    if (uiState.showSettingsSheet) {
        SettingsDialog(
            personality = personality,
            customPersonalityText = customPersonalityText,
            isMemoryEnabled = isMemoryEnabled,
            memories = memories,
            isDarkTheme = isDarkTheme,
            onDismiss = { viewModel.closeSettingsSheet() },
            onSelectPersonality = { viewModel.setPersonality(it) },
            onCustomPersonalityChange = { viewModel.setCustomPersonalityText(it) },
            onToggleMemory = { viewModel.setMemoryEnabled(it) },
            onAddMemory = { viewModel.addManualMemory(it) },
            onDeleteMemory = { viewModel.deleteMemory(it) },
            onClearMemories = { viewModel.clearAllMemories() },
            onToggleTheme = { viewModel.toggleTheme() }
        )
    }

    if (uiState.showConnectorsSheet) {
        ConnectorsDialog(
            connectors = connectors,
            testingConnectorId = uiState.testingConnectorId,
            onDismiss = { viewModel.closeConnectorsSheet() },
            onSaveConnector = { viewModel.saveConnector(it) },
            onDeleteConnector = { viewModel.deleteConnector(it) },
            onTestConnector = { viewModel.testConnector(it) },
            onViewRobloxPlugin = { viewModel.viewRobloxBridgePlugin() },
            onDownloadRobloxPlugin = { viewModel.exportRobloxBridgePlugin() }
        )
    }

    uiState.viewerContent?.let { content ->
        FileViewerDialog(
            content = content,
            onDismiss = { viewModel.closeFileViewer() },
            onSaveTextFile = { file -> viewModel.requestSaveGeneratedFile(file) }
        )
    }

    uiState.fullscreenImagePath?.let { path ->
        ImageViewerDialog(
            imagePath = path,
            onDismiss = { viewModel.closeFullscreenImage() },
            onSave = { viewModel.requestSaveImage(path) },
            onShare = { viewModel.shareImage(path) }
        )
    }
}
