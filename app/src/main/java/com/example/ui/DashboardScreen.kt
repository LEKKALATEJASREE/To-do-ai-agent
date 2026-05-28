package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Task
import com.example.ui.theme.*
import com.example.viewmodel.ChatMessage
import com.example.viewmodel.ToDoViewModel

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ToDoViewModel,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? com.example.MainActivity

    val tasks by viewModel.allTasks.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()
    val isListening by viewModel.sttListeningState.collectAsState()
    val sttError by viewModel.sttErrorState.collectAsState()

    var textInput by remember { mutableStateOf("") }
    var showManualAdd by remember { mutableStateOf(false) }

    // Manual Task Form variables
    var manualTitle by remember { mutableStateOf("") }
    var manualPriority by remember { mutableStateOf("Medium") }
    var manualDeadline by remember { mutableStateOf("") }

    val chatListState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Auto scroll chat list to bottom on reception of messages
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackground),
        topBar = {
            BentoHeader(
                onManualAddToggle = { showManualAdd = !showManualAdd },
                showManualAdd = showManualAdd,
                onClearAll = { viewModel.clearAllTasks() },
                showClearButton = tasks.isNotEmpty()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(BentoBackground)
        ) {
            // Bento Grid Statistics Block
            BentoGridStats(tasks = tasks)

            // Expandable Manual Add Panel
            AnimatedVisibility(
                visible = showManualAdd,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = BentoCardBg
                    ),
                    border = BorderStroke(1.dp, BentoBorder),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Add Task Manually",
                            fontWeight = FontWeight.Bold,
                            color = BentoTextPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        OutlinedTextField(
                            value = manualTitle,
                            onValueChange = { manualTitle = it },
                            placeholder = { Text("What needs to be done?") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_title_input"),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Priority: ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BentoTextPrimary)
                            listOf("Low", "Medium", "High").forEach { p ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .clickable { manualPriority = p }
                                ) {
                                    RadioButton(
                                        selected = manualPriority == p,
                                        onClick = { manualPriority = p },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = BentoPurple
                                        )
                                    )
                                    Text(p, fontSize = 12.sp, color = BentoTextPrimary, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = manualDeadline,
                            onValueChange = { manualDeadline = it },
                            placeholder = { Text("Deadline / Time (e.g. 6 PM)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (manualTitle.isNotBlank()) {
                                    viewModel.addTask(
                                        title = manualTitle,
                                        priority = manualPriority,
                                        deadline = manualDeadline.takeIf { it.isNotBlank() }
                                    )
                                    manualTitle = ""
                                    manualDeadline = ""
                                    manualPriority = "Medium"
                                    showManualAdd = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoPurple
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("add_task_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Task", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Split Dashboard Panel: Styled as two nested Bento panes
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Bento Task List Pane
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    if (tasks.isEmpty()) {
                        // Empty Tasks State Illustration
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(54.dp),
                                tint = BentoTextSecondary.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Your Task List is empty",
                                fontWeight = FontWeight.Bold,
                                color = BentoTextPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                "Tell the Assistant 'Add study SQL at 6 PM' or talk using the microphone!",
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 12.sp,
                                color = BentoTextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(tasks, key = { it.id }) { task ->
                                TaskItemCard(
                                    task = task,
                                    onToggleComplete = { viewModel.toggleTaskCompletion(task) },
                                    onDelete = { viewModel.deleteTask(task.id) }
                                )
                            }
                        }
                    }
                }

                // Bento Bot Conversation Terminal Block
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 6.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(BentoCardBg)
                        .border(1.dp, BentoBorder, RoundedCornerShape(32.dp))
                        .padding(top = 16.dp, bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Conversational Feed
                        LazyColumn(
                            state = chatListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(chatMessages, key = { it.id }) { message ->
                                ChatBubbleItem(message = message)
                            }
                            if (isAiThinking) {
                                item {
                                    ThinkingBubbleItem()
                                }
                            }
                        }

                        // Speech to Text Alert Warning if present
                        sttError?.let { errorMsg ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Error,
                                        contentDescription = "STT Error",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = errorMsg,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Active Listening Waves overlay animation
                        AnimatedVisibility(
                            visible = isListening,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            AnimatedListeningWave()
                        }

                        // Controller Input Console
                        InputRowConsole(
                            textValue = textInput,
                            onTextChanged = { textInput = it },
                            onSend = {
                                if (textInput.isNotBlank()) {
                                    viewModel.processUserQuery(textInput)
                                    textInput = ""
                                    keyboardController?.hide()
                                }
                            },
                            isListening = isListening,
                            onMicClick = {
                                if (isListening) {
                                    viewModel.stopListeningVoice()
                                } else {
                                    activity?.triggerVoiceWithPermission() ?: viewModel.startListeningVoice()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// --- Custom Bento Components ---

@Composable
fun BentoGridStats(
    tasks: List<Task>,
    modifier: Modifier = Modifier
) {
    val activeCount = tasks.count { !it.isCompleted }
    val formattedCount = String.format("%02d", activeCount)

    // Find upcoming task
    val upcomingTask = tasks.firstOrNull { !it.isCompleted && !it.deadline.isNullOrBlank() }
        ?: tasks.firstOrNull { !it.isCompleted }

    // Find high priority task
    val highPriorityTask = tasks.firstOrNull { !it.isCompleted && it.priority.equals("high", ignoreCase = true) }
        ?: tasks.firstOrNull { it.priority.equals("high", ignoreCase = true) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Column Block: Tasks Active (Square aspect, 1f weight)
        Card(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f),
            colors = CardDefaults.cardColors(
                containerColor = BentoLilac80
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Emoji Icon in circle background white/30%
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📅", fontSize = 14.sp)
                }

                Column {
                    Text(
                        text = formattedCount,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = BentoPurpleDark
                        )
                    )
                    Text(
                        text = "Tasks Active",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoPurpleDark.copy(alpha = 0.7f),
                        lineHeight = 13.sp
                    )
                }
            }
        }

        // Right Column Block: Stack of two flex rounded cards
        Column(
            modifier = Modifier
                .weight(1f)
                .height(intrinsicSize = IntrinsicSize.Min),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top: Upcoming item
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(
                    containerColor = BentoLavender
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "UPCOMING",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoTextPrimary.copy(alpha = 0.6f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = upcomingTask?.title ?: "All caught up",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BentoTextPrimary,
                        maxLines = 1,
                        lineHeight = 15.sp
                    )
                    if (upcomingTask?.deadline != null) {
                        Text(
                            text = upcomingTask.deadline,
                            fontSize = 10.sp,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            lineHeight = 12.sp
                        )
                    }
                }
            }

            // Bottom: Priority Highlight
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(
                    containerColor = BentoPink
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "PRIORITY",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoPinkDark.copy(alpha = 0.6f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = highPriorityTask?.title ?: "No High Alert",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BentoPinkDark,
                        maxLines = 1,
                        lineHeight = 15.sp
                    )
                    Text(
                        text = if (highPriorityTask != null) "Needs immediate focus" else "Peaceful day",
                        fontSize = 10.sp,
                        color = BentoPinkDark.copy(alpha = 0.7f),
                        maxLines = 1,
                        lineHeight = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun BentoHeader(
    onManualAddToggle: () -> Unit,
    showManualAdd: Boolean,
    onClearAll: () -> Unit,
    showClearButton: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Side Title Block
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BentoPurple),
                contentAlignment = Alignment.Center
            ) {
                Text("✨", fontSize = 18.sp)
            }

            Column {
                Text(
                    text = "TaskAI",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BentoTextPrimary,
                    lineHeight = 20.sp
                )
                Text(
                    text = "PERSONAL ASSISTANT",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = BentoTextSecondary,
                    letterSpacing = 0.5.sp,
                    lineHeight = 11.sp
                )
            }
        }

        // Action Buttons Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onManualAddToggle,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (showManualAdd) Icons.Default.Close else Icons.Default.AddTask,
                    contentDescription = "Toggle Manual Add Task",
                    tint = if (showManualAdd) MaterialTheme.colorScheme.error else BentoPurple
                )
            }
            if (showClearButton) {
                IconButton(
                    onClick = onClearAll,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Clear All Tasks",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Profile Avatar "JD" Tag
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(BentoLavender)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "JD",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = BentoPurpleDark
                )
            }
        }
    }
}

@Composable
fun TaskItemCard(
    task: Task,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (task.priority.lowercase()) {
        "high" -> MaterialTheme.colorScheme.error
        "medium" -> Color(0xFFE67E22) // Golden Amber
        else -> Color(0xFF27AE60) // Cool Green
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_card")
            .padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (task.isCompleted) Color.White.copy(alpha = 0.5f) else Color.White
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggleComplete() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_checkbox"),
                colors = CheckboxDefaults.colors(
                    checkedColor = BentoPurple
                )
            )

            Spacer(modifier = Modifier.width(4.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = if (task.isCompleted) BentoTextSecondary.copy(alpha = 0.5f) else BentoTextPrimary,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )

                    // Priority Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(priorityColor.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = task.priority,
                            color = priorityColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }

                if (!task.deadline.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Deadline",
                            modifier = Modifier.size(11.dp),
                            tint = BentoPurple.copy(alpha = 0.7f)
                        )
                        Text(
                            text = task.deadline,
                            fontSize = 10.5.sp,
                            color = BentoTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete task",
                    tint = BentoTextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubbleItem(message: ChatMessage) {
    val isUser = message.isUser
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val containerColor = if (isUser) BentoPurple else Color.White
    val contentColor = if (isUser) Color.White else BentoTextPrimary
    val roundedShape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(roundedShape)
                .background(containerColor)
                .then(
                    if (!isUser) Modifier.border(1.dp, BentoBorderDark.copy(alpha = 0.5f), roundedShape)
                    else Modifier
                )
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Column {
                if (isUser && message.isVoice) {
                    Row(
                        modifier = Modifier.padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            "Dictated voice query",
                            fontSize = 10.sp,
                            color = contentColor.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = message.text,
                    color = contentColor,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
fun ThinkingBubbleItem() {
    val transition = rememberInfiniteTransition(label = "ellipsis")
    val dotCount by transition.animateValue(
        initialValue = 1,
        targetValue = 4,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dots"
    )

    val dots = ".".repeat(dotCount)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 120.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 16.dp))
                .background(Color.White)
                .border(1.dp, BentoBorderDark.copy(alpha = 0.4f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 16.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Text(
                text = "Thinking$dots",
                color = BentoTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun AnimatedListeningWave() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scales = listOf(
        infiniteTransition.animateFloat(
            initialValue = 0.8f, targetValue = 1.3f,
            animationSpec = infiniteRepeatable(tween(400, delayMillis = 0, easing = LinearEasing), RepeatMode.Reverse), label = "s1"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.8f, targetValue = 1.3f,
            animationSpec = infiniteRepeatable(tween(450, delayMillis = 100, easing = LinearEasing), RepeatMode.Reverse), label = "s2"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.8f, targetValue = 1.3f,
            animationSpec = infiniteRepeatable(tween(350, delayMillis = 200, easing = LinearEasing), RepeatMode.Reverse), label = "s3"
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 240.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.8f))
                .border(1.dp, Color(0xFF938F99), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Listening for voice input...",
                    color = BentoTextSecondary,
                    fontStyle = FontStyle.Italic,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    scales.forEach { scale ->
                        Box(
                            modifier = Modifier
                                .size(height = 10.dp, width = 2.dp)
                                .scale(scale.value)
                                .clip(CircleShape)
                                .background(BentoPurple)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InputRowConsole(
    textValue: String,
    onTextChanged: (String) -> Unit,
    onSend: () -> Unit,
    isListening: Boolean,
    onMicClick: () -> Unit
) {
    val micPulseTransition = rememberInfiniteTransition(label = "pulse_mic")
    val scalePulse by micPulseTransition.animateFloat(
        initialValue = if (isListening) 1.0f else 1.0f,
        targetValue = if (isListening) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scaling"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Typing text input
        OutlinedTextField(
            value = textValue,
            onValueChange = onTextChanged,
            placeholder = { Text("AI Assistant: 'Add study SQL at 6 PM'") },
            modifier = Modifier
                .weight(1f)
                .testTag("chat_input"),
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = BentoBorderDark,
                unfocusedBorderColor = BentoBorderDark
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() })
        )

        // Conditional Send / Microphone Trigger Circles
        if (textValue.isNotBlank()) {
            FloatingActionButton(
                onClick = onSend,
                containerColor = BentoPurple,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("send_chat_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send text",
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            FloatingActionButton(
                onClick = onMicClick,
                containerColor = if (isListening) MaterialTheme.colorScheme.error else BentoPurple,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(56.dp)
                    .scale(scalePulse)
                    .testTag("microphone_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isListening) "Stop recording" else "Trigger microphone",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
