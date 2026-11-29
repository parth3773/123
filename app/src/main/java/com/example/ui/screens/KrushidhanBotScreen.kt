package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.ai.BotChatMessage
import com.example.data.ai.BotRole
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.LeafGreen
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FARMING_QUICK_PROMPTS = listOf(
    "આજના ગુજરાત APMC કપાસ અને મગફળી બજાર ભાવ જણાવો",
    "આજનું ગુજરાત હવામાન અને વરસાદની આગાહી જણાવો",
    "iKhedut અને PM-KISAN ખેડૂત યોજનાની તાજી માહિતી આપો",
    "કપાસમાં પાન વળવા અને સફેદ માખીનો ઉપાય જણાવો",
    "મગફળીમાં પાન પીળા પડે છે તો શું દવા કે ખાતર આપવું?"
)

private val HELP_QUICK_PROMPTS = listOf(
    "ખેતરની જમીન અને પાક સેટેલાઇટ મેપમાં કેવી રીતે ઉમેરવો?",
    "આધાર, પાન અને બેંક પાસબુક AI OCR થી કેવી રીતે સ્કેન કરવું?",
    "ખેડૂતનું PDF ID કાર્ડ અને Excel ફાઇલ કેવી રીતે નિકાસ કરવી?",
    "WhatsApp પર ખેડૂતોને મેસેજ કેવી રીતે મોકલવો?"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrushidhanBotScreen(
    viewModel: KrushidhanViewModel,
    initialRoleKey: String? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeBotRole.collectAsStateWithLifecycle()
    val farmingMsgs by viewModel.farmingMessages.collectAsStateWithLifecycle()
    val helpMsgs by viewModel.appHelpMessages.collectAsStateWithLifecycle()
    val isStreaming by viewModel.isBotStreaming.collectAsStateWithLifecycle()
    val streamingId by viewModel.streamingBotMessageId.collectAsStateWithLifecycle()
    val stagedPrefill by viewModel.stagedBotPrefillPrompt.collectAsStateWithLifecycle()

    LaunchedEffect(initialRoleKey) {
        if (!initialRoleKey.isNullOrBlank()) {
            viewModel.switchBotRole(BotRole.fromRouteKey(initialRoleKey))
        }
    }

    val messages = if (activeRole == BotRole.FARMING_CROP_DOCTOR) farmingMsgs else helpMsgs
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(stagedPrefill) {
        if (!stagedPrefill.isNullOrBlank()) {
            val consumed = viewModel.consumeStagedBotPrompt()
            if (!consumed.isNullOrBlank()) {
                inputText = consumed
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingImageUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val captured = tempCameraUri
        if (success && captured != null) {
            pendingImageUri = captured
        }
    }

    fun launchCameraCapture() {
        try {
            val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
            val file = File(dir, "crop_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            viewModel.showMessage("Camera unavailable (${e.localizedMessage}). Select photo from gallery instead.")
        }
    }

    val lastMsgLength = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastMsgLength, activeRole) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = activeRole.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeRole.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = HarvestGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bot_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.clearBotConversation(activeRole) },
                        enabled = !isStreaming,
                        modifier = Modifier.testTag("bot_clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear Chat",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ForestGreenDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Dual-Bot Role Switcher
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeRole == BotRole.FARMING_CROP_DOCTOR,
                        onClick = { viewModel.switchBotRole(BotRole.FARMING_CROP_DOCTOR) },
                        label = { Text(strings.aiFarmingBot, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(Icons.Default.Agriculture, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenDark,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = HarvestGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bot_role_farming")
                    )
                    FilterChip(
                        selected = activeRole == BotRole.APP_HELP_ASSISTANT,
                        onClick = { viewModel.switchBotRole(BotRole.APP_HELP_ASSISTANT) },
                        label = { Text(strings.appHelpBot, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenDark,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = HarvestGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bot_role_help")
                    )
                }
            }

            // Scrollable Conversation Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("bot_message_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        role = activeRole,
                        isCurrentlyStreaming = msg.id == streamingId && isStreaming,
                        onCopy = {
                            if (msg.text.isNotBlank()) {
                                clipboard.setText(AnnotatedString(msg.text))
                                viewModel.showMessage("Reply copied")
                            }
                        },
                        onOpenUrl = { url ->
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                viewModel.showMessage("Unable to open link (${e.localizedMessage})")
                            }
                        }
                    )
                }
            }

            // Suggested Prompts & Crop Photo Shortcut
            if (messages.size <= 2 && !isStreaming) {
                val prompts = if (activeRole == BotRole.FARMING_CROP_DOCTOR) {
                    FARMING_QUICK_PROMPTS
                } else {
                    HELP_QUICK_PROMPTS
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeRole == BotRole.FARMING_CROP_DOCTOR) {
                        item {
                            AssistChip(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                label = { Text("પાકનો ફોટો પસંદ કરો") },
                                leadingIcon = {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = ForestGreenDark)
                                }
                            )
                        }
                    }
                    items(prompts) { suggestion ->
                        AssistChip(
                            onClick = { viewModel.sendBotMessage(context, suggestion, pendingImageUri).also { pendingImageUri = null } },
                            label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            // Staged Crop Photo Preview Banner
            val stagedUri = pendingImageUri
            if (stagedUri != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = stagedUri,
                            contentDescription = "Selected crop photo",
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "પાક / ફસલનો ફોટો જોડાયો છે",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ForestGreenDark
                            )
                            Text(
                                text = "પ્રશ્ન લખો અથવા સીધો Send દબાવો (ગુજરાતી જવાબ માટે)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { pendingImageUri = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove photo")
                        }
                    }
                }
            }

            // Bottom Composer Input Bar
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isStreaming,
                        modifier = Modifier.testTag("bot_pick_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Attach crop photo from gallery",
                            tint = ForestGreenDark
                        )
                    }

                    IconButton(
                        onClick = { launchCameraCapture() },
                        enabled = !isStreaming,
                        modifier = Modifier.testTag("bot_take_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Take crop photo with camera",
                            tint = ForestGreenDark
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = strings.askCropOrAppHint,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bot_prompt_input")
                    )

                    FilledIconButton(
                        onClick = {
                            val textToSend = inputText
                            val uriToSend = pendingImageUri
                            inputText = ""
                            pendingImageUri = null
                            viewModel.sendBotMessage(context, textToSend, uriToSend)
                        },
                        enabled = !isStreaming && (inputText.isNotBlank() || pendingImageUri != null),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ForestGreenDark,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bot_send_button")
                    ) {
                        if (isStreaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: BotChatMessage,
    role: BotRole,
    isCurrentlyStreaming: Boolean,
    onCopy: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val timeLabel = remember(message.timestampMillis) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(message.timestampMillis))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isUser) {
            Surface(
                color = ForestGreenDark,
                shape = CircleShape,
                modifier = Modifier
                    .padding(top = 4.dp, end = 8.dp)
                    .size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (role == BotRole.FARMING_CROP_DOCTOR) Icons.Default.Agriculture else Icons.Default.SupportAgent,
                        contentDescription = null,
                        tint = HarvestGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(
                topStart = if (message.isUser) 18.dp else 4.dp,
                topEnd = if (message.isUser) 4.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    message.isUser -> ForestGreenDark
                    message.isError -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
                }
            ),
            border = if (!message.isUser && !message.isError) {
                BorderStroke(1.dp, LeafGreen.copy(alpha = 0.25f))
            } else null,
            elevation = CardDefaults.cardElevation(defaultElevation = if (message.isUser) 2.dp else 1.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bmp = message.imageBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Attached crop photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                if (isCurrentlyStreaming && message.text.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (role == BotRole.FARMING_CROP_DOCTOR) {
                                "પાકની તપાસ અને Google Search ચાલુ છે..."
                            } else {
                                "Searching & Thinking..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val contentColor = when {
                        message.isUser -> Color.White
                        message.isError -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    SelectionContainer {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor
                        )
                    }
                }

                if (!message.isUser && !message.isError &&
                    (message.groundingSources.isNotEmpty() || message.webSearchQueries.isNotEmpty())
                ) {
                    HorizontalDivider(
                        color = LeafGreen.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = "Google Search Grounded",
                                tint = ForestGreenDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Google Search • Live Sources",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ForestGreenDark
                            )
                        }
                        if (message.groundingSources.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                message.groundingSources.take(5).forEach { source ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(0.75.dp, LeafGreen.copy(alpha = 0.35f)),
                                        modifier = Modifier.clickable { onOpenUrl(source.uri) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = source.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ForestGreenDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 200.dp)
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open source",
                                                tint = ForestGreenDark,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (message.webSearchQueries.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                message.webSearchQueries.take(3).forEach { query ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.clickable {
                                            onOpenUrl("https://www.google.com/search?q=${Uri.encode(query)}")
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TravelExplore,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = query,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 210.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isUser) Color.White.copy(alpha = 0.72f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!message.isUser && message.text.isNotBlank() && !isCurrentlyStreaming) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy reply",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
