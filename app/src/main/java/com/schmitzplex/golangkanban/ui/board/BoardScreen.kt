package com.schmitzplex.golangkanban.ui.board

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.schmitzplex.golangkanban.data.model.Card
import com.schmitzplex.golangkanban.data.model.Status
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardScreen(
    viewModel: BoardViewModel = hiltViewModel(),
    onLogout: () -> Unit
) {
    val categories   by viewModel.categories.collectAsState()
    val statuses     by viewModel.statuses.collectAsState()
    val cards        by viewModel.cards.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val isLoading    by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val needsRelogin by viewModel.needsRelogin.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(needsRelogin) {
        if (needsRelogin) onLogout()
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    var categoryMenuExpanded by remember { mutableStateOf(false) }

    // Edit-card dialog state
    var editingCard       by remember { mutableStateOf<DisplayCard?>(null) }
    var creatingCard      by remember { mutableStateOf(false) }
    var deleteConfirmCard by remember { mutableStateOf<DisplayCard?>(null) }
    var clearConfirmSlug  by remember { mutableStateOf<String?>(null) }

    // Drag-and-drop state
    var draggingCard  by remember { mutableStateOf<DisplayCard?>(null) }
    var dragCurrentY  by remember { mutableStateOf(0f) }
    val statusTopY    = remember { mutableStateMapOf<String, Float>() }

    // Status whose header Y is the largest value still <= dragCurrentY
    val targetStatusSlug by remember {
        derivedStateOf {
            if (draggingCard == null) null
            else statusTopY.entries
                .filter { it.value <= dragCurrentY }
                .maxByOrNull { it.value }
                ?.key
        }
    }

    val displayCards by remember {
        derivedStateOf { buildDisplayCards(statuses, cards, selectedCategory?.slug) }
    }

    LaunchedEffect(categories) {
        if (categories.isNotEmpty() && selectedCategory == null) {
            viewModel.selectCategory(categories[0])
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Box {
                            Row(
                                modifier = Modifier.clickable { categoryMenuExpanded = true },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedCategory?.name ?: "Select Category",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = if (categoryMenuExpanded) Icons.Default.ArrowDropUp
                                                  else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            DropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false }
                            ) {
                                categories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category.name) },
                                        onClick = {
                                            categoryMenuExpanded = false
                                            viewModel.selectCategory(category)
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    actions = {
                        IconButton(onClick = {
                            viewModel.clearError()
                            creatingCard = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add card",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                )
            }
        ) { paddingValues ->
            when {
                isLoading -> Box(
                    Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                errorMessage != null -> Box(
                    Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = errorMessage ?: "Error",
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { viewModel.clearError(); viewModel.loadAllData() }) {
                            Text("Retry")
                        }
                    }
                }

                else -> if (selectedCategory?.slug == "__helpdesk__") {
                    HelpdeskWebView(
                        url = "https://kanbantool.schmitzplex.com",
                        hideSlugs = categories.filter { it.slug != "__helpdesk__" }.map { it.slug },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        displayCards.forEach { (statusSlug, statusCards) ->
                            item(key = statusSlug) {
                                val statusName = statuses.find { it.slug == statusSlug }?.name ?: statusSlug
                                StatusSection(
                                    statusName = statusName,
                                    statusSlug = statusSlug,
                                    cards = statusCards,
                                    draggingCardId = draggingCard?.id,
                                    isDragTarget = targetStatusSlug == statusSlug && draggingCard != null,
                                    onSectionPositioned = { y -> statusTopY[statusSlug] = y },
                                    onCardTap = { card -> editingCard = card },
                                    onCardSwipeDelete = { card -> viewModel.deleteCard(card.id) },
                                    onCardSwipeDone = { card ->
                                        viewModel.moveCard(card.id, "done", card.category)
                                    },
                                    onClearStatus = if (statusSlug == "done" && statusCards.isNotEmpty()) {
                                        { clearConfirmSlug = statusSlug }
                                    } else null,
                                    onCardDragStart = { card, globalY ->
                                        draggingCard = card
                                        dragCurrentY = globalY
                                    },
                                    onCardDrag = { dy -> dragCurrentY += dy },
                                    onCardDragEnd = {
                                        val tgt = targetStatusSlug
                                        val card = draggingCard
                                        draggingCard = null
                                        if (tgt != null && card != null && tgt != card.status) {
                                            viewModel.moveCard(card.id, tgt, card.category)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating drag-card overlay
        draggingCard?.let { card ->
            Card(
                modifier = Modifier
                    .absoluteOffset {
                        IntOffset(
                            x = 10.dp.toPx().roundToInt(),
                            y = (dragCurrentY - 60.dp.toPx()).roundToInt()
                        )
                    }
                    .fillMaxWidth()
                    .padding(end = 10.dp)
                    .alpha(0.88f)
                    .shadow(12.dp, RoundedCornerShape(8.dp)),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                )
            ) {
                CardContent(card = card)
            }
        }

        editingCard?.let { card ->
            CardFormDialog(
                titleText = "Edit Card",
                initialTitle = card.title,
                initialDescription = card.description.orEmpty(),
                initialSubtasks = card.subtasks.orEmpty(),
                onDismiss = { editingCard = null },
                onSave = { title, description, subtasks ->
                    viewModel.updateCard(card.id, title, description, subtasks)
                    editingCard = null
                },
                onDeleteClick = { deleteConfirmCard = card }
            )
        }

        if (creatingCard) {
            CardFormDialog(
                titleText = "New Card",
                initialTitle = "",
                initialDescription = "",
                initialSubtasks = "",
                onDismiss = { creatingCard = false },
                onSave = { title, description, subtasks ->
                    viewModel.createCard(title, description, subtasks)
                    creatingCard = false
                },
                onDeleteClick = null
            )
        }

        deleteConfirmCard?.let { card ->
            AlertDialog(
                onDismissRequest = { deleteConfirmCard = null },
                title = { Text("Delete card?") },
                text = { Text("\"${card.title}\" will be permanently deleted.") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteCard(card.id)
                        deleteConfirmCard = null
                        editingCard = null
                    }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { deleteConfirmCard = null }) { Text("Cancel") }
                }
            )
        }

        clearConfirmSlug?.let { slug ->
            val count = displayCards[slug]?.size ?: 0
            val statusName = statuses.find { it.slug == slug }?.name ?: slug
            AlertDialog(
                onDismissRequest = { clearConfirmSlug = null },
                title = { Text("Clear $statusName?") },
                text = { Text("Permanently delete $count card(s) in $statusName for ${selectedCategory?.name ?: "this category"}.") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.clearStatus(slug)
                        clearConfirmSlug = null
                    }) { Text("Clear") }
                },
                dismissButton = {
                    TextButton(onClick = { clearConfirmSlug = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun StatusSection(
    statusName: String,
    statusSlug: String,
    cards: List<DisplayCard>,
    draggingCardId: Int?,
    isDragTarget: Boolean,
    onSectionPositioned: (Float) -> Unit,
    onCardTap: (DisplayCard) -> Unit,
    onCardSwipeDelete: (DisplayCard) -> Unit,
    onCardSwipeDone: (DisplayCard) -> Unit,
    onClearStatus: (() -> Unit)?,
    onCardDragStart: (DisplayCard, Float) -> Unit,
    onCardDrag: (Float) -> Unit,
    onCardDragEnd: () -> Unit
) {
    val highlightColor = if (isDragTarget)
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    else Color.Transparent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(highlightColor, RoundedCornerShape(8.dp))
    ) {
        // Header — its Y position defines where this status "starts" for drop targeting
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 6.dp)
                .onGloballyPositioned { coords ->
                    onSectionPositioned(coords.positionInRoot().y)
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Divider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = statusName.uppercase(),
                modifier = Modifier.padding(horizontal = 10.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Divider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            if (onClearStatus != null) {
                IconButton(
                    onClick = onClearStatus,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear $statusName",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (cards.isEmpty()) {
            // Always show a drop-target placeholder for empty sections
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        if (isDragTarget) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isDragTarget) "Drop here" else "No cards",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
            Spacer(Modifier.height(6.dp))
        } else {
            cards.forEach { card ->
                DraggableCard(
                    card = card,
                    isDragging = card.id == draggingCardId,
                    onTap = { onCardTap(card) },
                    onSwipeDelete = { onCardSwipeDelete(card) },
                    onSwipeDone = { onCardSwipeDone(card) },
                    onDragStart = onCardDragStart,
                    onDrag = onCardDrag,
                    onDragEnd = onCardDragEnd
                )
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
fun DraggableCard(
    card: DisplayCard,
    isDragging: Boolean,
    onTap: () -> Unit,
    onSwipeDelete: () -> Unit,
    onSwipeDone: () -> Unit,
    onDragStart: (DisplayCard, Float) -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    var cardGlobalY by remember { mutableStateOf(0f) }
    val showDoneAction = card.status != "done"

    val density = LocalDensity.current
    val revealWidth = 96.dp
    val revealPx = with(density) { revealWidth.toPx() }
    val offsetX = remember(card.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxWidth()) {
        // Done button background — revealed when card slides RIGHT
        if (showDoneAction) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(revealWidth)
                    .matchParentSize()
                    .background(Color(0xFF1976D2), RoundedCornerShape(8.dp))
                    .clickable(enabled = offsetX.value > revealPx / 4) {
                        onSwipeDone()
                        scope.launch { offsetX.animateTo(0f, tween(150)) }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "Done",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 24.dp)
                )
            }
        }

        // Delete button background — revealed when card slides LEFT
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(revealWidth)
                .matchParentSize()
                .background(Color(0xFFD32F2F), RoundedCornerShape(8.dp))
                .clickable(enabled = offsetX.value < -revealPx / 4) {
                    onSwipeDelete()
                },
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = "Delete",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 24.dp)
            )
        }

        // Foreground card — draggable horizontally for swipe-reveal,
        // long-press-vertical for column drag, tap for edit
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .alpha(if (isDragging) 0.25f else 1f)
                .onGloballyPositioned { coords ->
                    cardGlobalY = coords.positionInRoot().y
                }
                .pointerInput(card.id) {
                    detectTapGestures(onTap = {
                        if (offsetX.value != 0f) {
                            scope.launch { offsetX.animateTo(0f, tween(150)) }
                        } else {
                            onTap()
                        }
                    })
                }
                .pointerInput(card.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { localOffset ->
                            onDragStart(card, cardGlobalY + localOffset.y)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.y)
                        },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd
                    )
                }
                .pointerInput(card.id, showDoneAction) {
                    coroutineScope {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val target = when {
                                    offsetX.value > revealPx / 2 && showDoneAction -> revealPx
                                    offsetX.value < -revealPx / 2 -> -revealPx
                                    else -> 0f
                                }
                                launch { offsetX.animateTo(target, tween(180)) }
                            },
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                launch {
                                    val raw = offsetX.value + dx
                                    val min = -revealPx
                                    val max = if (showDoneAction) revealPx else 0f
                                    offsetX.snapTo(raw.coerceIn(min, max))
                                }
                            }
                        )
                    }
                }
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                CardContent(card = card)
            }
        }
    }
}

@Composable
fun CardContent(card: DisplayCard) {
    val dateFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = card.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        card.description?.takeIf { it.isNotBlank() }?.let { desc ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = desc,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        card.subtasks?.takeIf { it.isNotBlank() }?.let { subtasks ->
            Spacer(Modifier.height(4.dp))
            subtasks.lines().filter { it.isNotBlank() }.take(4).forEach { line ->
                Text(
                    text = "• $line",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = card.category,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = card.createdAt?.let { dateFormat.format(it) } ?: "",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun HelpdeskWebView(url: String, hideSlugs: List<String>, modifier: Modifier = Modifier) {
    val hideJs = remember(hideSlugs) {
        hideSlugs.joinToString(",") { "\"$it\"" }
    }
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = false
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val urlStr = request.url.toString()
                        if (urlStr.contains("freshservice.com")) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlStr)).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            try {
                                context.startActivity(intent)
                            } catch (e: ActivityNotFoundException) {
                                // FreshService app not installed — open in browser
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlStr)).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                })
                            }
                            return true
                        }
                        return false
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        super.onPageFinished(view, url)
                        view.evaluateJavascript("""
                            (function() {
                                document.documentElement.classList.add('dark');
                                [$hideJs].forEach(function(slug) {
                                    var row = document.getElementById('row-' + slug);
                                    if (row && row.closest) {
                                        var sec = row.closest('section');
                                        if (sec) sec.style.display = 'none';
                                    }
                                });
                                var hdr = document.querySelector('.relative.flex.justify-center');
                                if (hdr) hdr.style.display = 'none';
                            })();
                        """.trimIndent(), null)
                    }
                }
                loadUrl(url)
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardFormDialog(
    titleText: String,
    initialTitle: String,
    initialDescription: String,
    initialSubtasks: String,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, subtasks: String) -> Unit,
    onDeleteClick: (() -> Unit)?
) {
    var title       by remember(initialTitle) { mutableStateOf(initialTitle) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var subtasks    by remember(initialSubtasks) { mutableStateOf(initialSubtasks) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subtasks,
                    onValueChange = { subtasks = it },
                    label = { Text("Subtasks (one per line)") },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), description.trim(), subtasks.trim()) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDeleteClick != null) {
                    TextButton(onClick = onDeleteClick) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

private fun buildDisplayCards(
    allStatuses: List<Status>,
    allCards: List<Card>,
    categorySlug: String?
): LinkedHashMap<String, List<DisplayCard>> {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    val result = LinkedHashMap<String, List<DisplayCard>>()

    allStatuses.sortedBy { it.colOrder }.forEach { status ->
        val filtered = allCards
            .filter { it.status == status.slug }
            .let { if (categorySlug != null) it.filter { c -> c.category == categorySlug } else it }
            .sortedBy { it.cardOrder }
            .map { card ->
                DisplayCard(
                    id = card.id,
                    title = card.title,
                    description = card.description,
                    subtasks = card.subtasks,
                    status = card.status,
                    category = card.category,
                    cardOrder = card.cardOrder,
                    createdAt = runCatching { fmt.parse(card.createdAt) }.getOrNull(),
                    updatedAt = card.updatedAt,
                    allSubtasksComplete = true
                )
            }
        result[status.slug] = filtered   // always add, even if empty
    }
    return result
}
