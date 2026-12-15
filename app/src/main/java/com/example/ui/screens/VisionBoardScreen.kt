package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.database.VisionBoardElementEntity
import com.example.core.model.VisionElementType
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.ApexCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ApexUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisionBoardStudioScreen(
    state: ApexUiState,
    onBack: () -> Unit,
    onCreateBoard: (String, String, String, String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onAddElement: (
        boardId: String,
        type: VisionElementType,
        text: String,
        imageUri: String?,
        drawableResName: String?,
        linkedGoalId: String?,
        bgHex: String,
        textHex: String
    ) -> Unit,
    onMoveElement: (VisionBoardElementEntity, Float, Float, Float?) -> Unit,
    onDeleteElement: (String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    val context = LocalContext.current

    var selectedBoardId by remember(state.visibleBoards) {
        mutableStateOf(state.visibleBoards.firstOrNull()?.id)
    }
    val activeBoard = state.visibleBoards.firstOrNull { it.id == selectedBoardId } ?: state.visibleBoards.firstOrNull()
    val elements = remember(state.visionBoardElements, activeBoard?.id) {
        state.visionBoardElements.filter { it.boardId == activeBoard?.id }
    }

    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var slideshowActive by remember { mutableStateOf(false) }
    var showCreateBoardDialog by remember { mutableStateOf(false) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showAddGoalCardDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val boardId = activeBoard?.id ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAddElement(boardId, VisionElementType.IMAGE, "Personal Vision Photo", uri.toString(), null, null, "#1E293B", "#F8FAFC")
        }
    }

    if (slideshowActive && elements.isNotEmpty()) {
        VisionSlideshowOverlay(
            boardTitle = activeBoard?.title ?: "Vision Slideshow",
            elements = elements,
            state = state,
            onClose = { slideshowActive = false },
            onSpeak = onSpeakText
        )
        return
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text("Vision Board Studio") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (elements.isNotEmpty()) {
                        IconButton(onClick = { slideshowActive = true }) {
                            Icon(Icons.Rounded.Slideshow, contentDescription = "Start vision slideshow", tint = apex.gold)
                        }
                    }
                    IconButton(onClick = { showCreateBoardDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New vision board")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Board selector strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.visibleBoards, key = { it.id }) { board ->
                        FilterChip(
                            selected = board.id == activeBoard?.id,
                            onClick = {
                                selectedBoardId = board.id
                                selectedElementId = null
                            },
                            label = { Text(board.title) }
                        )
                    }
                }
            }

            if (activeBoard != null) {
                // Interactive Drag-and-Drop Canvas
                item {
                    val boardBg = parseHexColor(activeBoard.backgroundHex, Color(0xFF0B1120))
                    val boardAccent = parseHexColor(activeBoard.accentHex, cs.primary)

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(boardBg)
                            .border(1.5.dp, boardAccent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    ) {
                        val density = LocalDensity.current
                        val canvasW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                        val canvasH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                        if (elements.isEmpty()) {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = apex.gold, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Add photos, affirmations, or linked goals below.", color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
                            }
                        }

                        elements.forEach { el ->
                            var dragOffsetX by remember(el.id, el.posX) { mutableFloatStateOf(el.posX * canvasW) }
                            var dragOffsetY by remember(el.id, el.posY) { mutableFloatStateOf(el.posY * canvasH) }
                            val isSelected = selectedElementId == el.id
                            val boxW = maxWidth * el.widthFraction
                            val boxH = maxHeight * el.heightFraction

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                                    .size(width = boxW, height = boxH)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(parseHexColor(el.bgHex, Color(0xFF1E293B)))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) apex.gold else Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedElementId = el.id }
                                    .pointerInput(el.id, canvasW, canvasH) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                onMoveElement(el, dragOffsetX / canvasW, dragOffsetY / canvasH, null)
                                            }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            selectedElementId = el.id
                                            dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(0f, canvasW * (1f - el.widthFraction))
                                            dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(0f, canvasH * (1f - el.heightFraction))
                                        }
                                    }
                            ) {
                                VisionCanvasElementContent(el = el, state = state)
                            }
                        }
                    }
                }

                // Selected element controls (accessible alternative to gesture-only resizing/deleting)
                val selectedEl = elements.firstOrNull { it.id == selectedElementId }
                if (selectedEl != null) {
                    item {
                        ApexCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Selected Card", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalIconButton(onClick = {
                                        onMoveElement(selectedEl, selectedEl.posX, selectedEl.posY, 0.88f)
                                    }) {
                                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Shrink card")
                                    }
                                    FilledTonalIconButton(onClick = {
                                        onMoveElement(selectedEl, selectedEl.posX, selectedEl.posY, 1.14f)
                                    }) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Enlarge card")
                                    }
                                    FilledTonalIconButton(onClick = {
                                        onDeleteElement(selectedEl.id)
                                        selectedElementId = null
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete card", tint = cs.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Canvas Tool Palette
                item {
                    ApexCard {
                        Text("ADD TO CANVAS (DRAG TO ARRANGE)", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Photo")
                            }
                            FilledTonalButton(
                                onClick = { showAddTextDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.FormatQuote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Quote")
                            }
                            FilledTonalButton(
                                onClick = { showAddGoalCardDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Goal")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Photos use the zero-permission Android Photo Picker and stay locally on your device.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCreateBoardDialog) {
        var title by remember { mutableStateOf("") }
        var bgHex by remember { mutableStateOf("#0B1120") }
        AlertDialog(
            onDismissRequest = { showCreateBoardDialog = false },
            title = { Text("Create Vision Board") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Board name (e.g., Financial Freedom)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#0B1120" to "Midnight", "#1A1228" to "Cosmic", "#0A1B16" to "Emerald", "#1C140D" to "Gold Dark").forEach { (hex, lbl) ->
                            FilterChip(selected = bgHex == hex, onClick = { bgHex = hex }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onCreateBoard(title, "Custom Canvas", bgHex, "#A78BFA")
                        showCreateBoardDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateBoardDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddTextDialog && activeBoard != null) {
        var text by remember { mutableStateOf("") }
        var textHex by remember { mutableStateOf("#F5C76B") }
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            title = { Text("Add Quote or Affirmation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Statement") }, minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#F5C76B" to "Gold", "#C4B5FD" to "Violet", "#F8FAFC" to "Ivory", "#34D399" to "Emerald").forEach { (hex, lbl) ->
                            FilterChip(selected = textHex == hex, onClick = { textHex = hex }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        onAddElement(activeBoard.id, VisionElementType.AFFIRMATION, text, null, null, null, "#1E293B", textHex)
                        showAddTextDialog = false
                    }
                }) { Text("Add Card") }
            },
            dismissButton = { TextButton(onClick = { showAddTextDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddGoalCardDialog && activeBoard != null) {
        AlertDialog(
            onDismissRequest = { showAddGoalCardDialog = false },
            title = { Text("Link Goal Progress Card") },
            text = {
                if (state.visibleGoals.isEmpty()) {
                    Text("Create a goal first to pin its live progress card onto your vision board.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.visibleGoals.take(6).forEach { g ->
                            OutlinedButton(
                                onClick = {
                                    onAddElement(activeBoard.id, VisionElementType.GOAL_CARD, g.title, null, null, g.id, "#111827", "#F8FAFC")
                                    showAddGoalCardDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddGoalCardDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun VisionCanvasElementContent(
    el: VisionBoardElementEntity,
    state: ApexUiState
) {
    when (el.elementType) {
        VisionElementType.IMAGE.name -> {
            if (!el.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = el.imageUri,
                    contentDescription = el.contentText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val res = when (el.drawableResName) {
                    "img_vision_horizon_1797288522318" -> R.drawable.img_vision_horizon_1797288522318
                    "img_manifest_sanctuary_1797288523220" -> R.drawable.img_manifest_sanctuary_1797288523220
                    else -> R.drawable.img_vision_inspiration_1797288523536
                }
                Image(
                    painter = painterResource(res),
                    contentDescription = el.contentText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        VisionElementType.GOAL_CARD.name -> {
            val goal = state.goals.firstOrNull { it.id == el.linkedGoalId }
            val pct = if (goal != null) state.progressForGoal(goal).displayPercent else 0f
            Row(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedProgressRing(percent = pct, size = 42.dp, strokeWidth = 4.dp, reducedMotion = state.prefs.reducedMotion)
                Column(modifier = Modifier.weight(1f)) {
                    Text("GOAL", style = MaterialTheme.typography.labelSmall, color = LocalApexColors.current.gold)
                    Text(
                        text = goal?.title ?: el.contentText,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        else -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = el.contentText,
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic,
                    color = parseHexColor(el.textHex, Color.White),
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VisionSlideshowOverlay(
    boardTitle: String,
    elements: List<VisionBoardElementEntity>,
    state: ApexUiState,
    onClose: () -> Unit,
    onSpeak: (String) -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }

    LaunchedEffect(playing, index, elements.size) {
        if (playing && elements.size > 1) {
            delay(5000L)
            index = (index + 1) % elements.size
        }
    }

    val current = elements[index.coerceIn(0, elements.lastIndex)]
    Scaffold(
        containerColor = Color(0xFF050810),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = "$boardTitle · ${index + 1}/${elements.size}", color = LocalApexColors.current.gold)
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close slideshow", tint = Color.White)
                }
            }

            AnimatedContent(targetState = current, label = "vision_slide") { el ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF111827))
                ) {
                    VisionCanvasElementContent(el = el, state = state)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { index = (index - 1 + elements.size) % elements.size }) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                }
                FilledTonalButton(onClick = { playing = !playing }) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (playing) "Pause" else "Play")
                }
                IconButton(onClick = { onSpeak(current.contentText) }) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Speak", tint = LocalApexColors.current.gold)
                }
                IconButton(onClick = { index = (index + 1) % elements.size }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                }
            }
        }
    }
}
