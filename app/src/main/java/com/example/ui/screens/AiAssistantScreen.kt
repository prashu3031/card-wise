package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AiChatMessage
import com.example.ui.components.DemoModeBanner
import com.example.viewmodel.CardWiseUiState

private val QUICK_PROMPTS = listOf(
    "What is my total balance across all currencies?",
    "Which payments are due soon?",
    "Which card has 0% FX fee for travel abroad?",
    "Which points are expiring soon?",
    "Should I downgrade any annual-fee card?",
    "Am I close to completing my welcome bonus?",
    "Which card has the highest utilization?"
)

@Composable
fun AiAssistantScreen(
    uiState: CardWiseUiState,
    onSendQuestion: (String) -> Unit,
    onClearChat: () -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    onStopResponse: () -> Unit = {}
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(uiState.aiMessages.size, uiState.aiMessages.lastOrNull()?.text?.length, isImeVisible) {
        if (uiState.aiMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.aiMessages.lastIndex)
        }
    }

    fun submitInput() {
        val trimmed = inputText.trim()
        if (trimmed.isNotEmpty() && !uiState.isAiResponding) {
            onSendQuestion(trimmed)
            inputText = ""
        }
    }

    // NOTE: MainActivity's Scaffold already applies WindowInsets.safeDrawing (which includes IME).
    // Adding imePadding() here would double-inset the composer into the status bar.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_assistant_screen")
    ) {
        if (!isImeVisible) {
            // Compact context header strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Assistant",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "CardWise AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (uiState.isDemoMode) {
                                "Demo portfolio • ${uiState.portfolio.cards.size} cards"
                            } else {
                                "My account • ${uiState.portfolio.cards.size} cards"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("clear_ai_chat_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat")
                }
            }

            if (uiState.isDemoMode) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    DemoModeBanner(
                        isDemoMode = true,
                        onSwitchMode = { onSwitchMode(false) }
                    )
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(uiState.aiMessages, key = { it.id }) { msg ->
                ChatBubble(message = msg)
            }
        }

        if (!isImeVisible) {
            // Suggested 1-tap question chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_PROMPTS.forEach { prompt ->
                    SuggestionChip(
                        onClick = {
                            if (!uiState.isAiResponding) {
                                onSendQuestion(prompt)
                            }
                        },
                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            // Compact disclaimer line
            Text(
                text = "Estimates based on tracked CardWise data — verify exact terms with your issuer.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        // Composer Bar
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask about balances, cards, rewards, fees…") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitInput() })
                )
                val isBusy = uiState.isAiResponding
                val canSend = inputText.isNotBlank() && !isBusy
                Surface(
                    shape = CircleShape,
                    color = when {
                        isBusy -> MaterialTheme.colorScheme.errorContainer
                        canSend -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    IconButton(
                        onClick = {
                            if (isBusy) {
                                onStopResponse()
                            } else {
                                submitInput()
                            }
                        },
                        enabled = isBusy || canSend,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(if (isBusy) "ai_stop_button" else "ai_send_button")
                    ) {
                        if (isBusy) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop response",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send question",
                                tint = if (canSend) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        val bubbleShape = if (message.isUser) {
            RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        } else {
            RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
        }
        val bgColor = if (message.isUser) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        }
        val textColor = if (message.isUser) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        val formattedText = remember(message.text, message.isUser) {
            if (message.isUser) {
                AnnotatedString(message.text)
            } else {
                formatAssistantMarkdown(message.text)
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 336.dp)
                .clip(bubbleShape)
                .background(bgColor)
                .then(
                    if (!message.isUser) {
                        Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            bubbleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (message.text.isBlank() && message.isStreaming) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Thinking…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = formattedText,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    color = textColor
                )
            }
            if (!message.isStreaming || message.text.isNotBlank()) {
                Text(
                    text = if (message.isStreaming) "Updating…" else message.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/**
 * Lightweight Compose formatter that renders clean executive responses without raw markdown clutter.
 * Supports **bold**, *italic*, clean bullets (`* ` / `- ` -> `• `), strips `#` headers and stray `*`.
 */
private fun formatAssistantMarkdown(raw: String): AnnotatedString {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val cleanedLines = lines.map { line ->
        val trimmedStart = line.trimStart()
        when {
            trimmedStart.startsWith("### ") -> trimmedStart.removePrefix("### ").trim()
            trimmedStart.startsWith("## ") -> trimmedStart.removePrefix("## ").trim()
            trimmedStart.startsWith("# ") -> trimmedStart.removePrefix("# ").trim()
            trimmedStart.startsWith("* ") -> "• " + trimmedStart.removePrefix("* ")
            trimmedStart.startsWith("- ") -> "• " + trimmedStart.removePrefix("- ")
            else -> line
        }
    }
    val text = cleanedLines
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        val inner = text.substring(i + 2, end).replace("*", "")
                        val startIdx = length
                        append(inner)
                        addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), startIdx, length)
                        i = end + 2
                    } else {
                        // Skip stray unmatched **
                        i += 2
                    }
                }
                text[i] == '*' -> {
                    val end = text.indexOf('*', i + 1)
                    val isInlineItalic = end != -1 && end > i + 1 && !text.substring(i + 1, end).contains('\n')
                    if (isInlineItalic) {
                        val inner = text.substring(i + 1, end)
                        val startIdx = length
                        append(inner)
                        addStyle(SpanStyle(fontStyle = FontStyle.Italic), startIdx, length)
                        i = end + 1
                    } else {
                        // Skip stray unmatched *
                        i += 1
                    }
                }
                else -> {
                    append(text[i])
                    i += 1
                }
            }
        }
    }
}
