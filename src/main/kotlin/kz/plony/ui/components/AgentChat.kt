package kz.plony.ui.components

import ai.koog.prompt.message.Message
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kz.plony.agents.Agent
import kz.plony.scope

@Composable
fun AgentChat(
    agent: Agent,
    modifier: Modifier = Modifier
) {
    val prompt by agent.prompt.collectAsState()
    val toolCallExpanded = remember {
        mutableStateSetOf<Int>()
    }
    val messagesState = rememberLazyListState()
    val autoScroll by remember {
        derivedStateOf {
            !messagesState.canScrollForward
        }
    }

    LaunchedEffect(Unit) {
        agent.prompt
            .onEach {
                if (autoScroll) {
                    withFrameNanos {
                        launch {
                            messagesState.scrollToItem(prompt.lastIndex)
                            while (messagesState.canScrollForward) {
                                messagesState.scrollBy(100f)
                            }
                        }
                    }
                }
            }
            .launchIn(this)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            Modifier.weight(1.0f)
                .fillMaxWidth()
                .padding(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            state = messagesState
        ) {
            itemsIndexed(prompt) { index, message ->
                when (message) {
                    is Message.System -> {}
                    is Message.Tool.Call -> {
                        Row {
                            Text("^", modifier = Modifier.clickable {
                                if (index in toolCallExpanded) {
                                    toolCallExpanded.remove(index)
                                } else {
                                    toolCallExpanded.add(index)
                                }
                            })
                            SelectionContainer {
                                Text("Tool: ${message.tool} Args: ${message.contentJson}")
                            }
                        }
                    }

                    is Message.Tool.Result -> {
                        AnimatedVisibility(index - 1 in toolCallExpanded) {
                            SelectionContainer {
                                Text(message.content)
                            }
                        }
                    }

                    is Message.User -> {
                        SelectionContainer {
                            Text(
                                message.content,
                                Modifier.width(IntrinsicSize.Max)
                                    .border(1.dp, Color.Blue, RoundedCornerShape(5.dp))
                                    .padding(5.dp)
                            )
                        }
                    }

                    is Message.Assistant -> {
                        SelectionContainer {
                            Text(
                                message.content,
                                Modifier.width(IntrinsicSize.Max)
                                    .border(1.dp, Color.Black, RoundedCornerShape(5.dp))
                                    .padding(5.dp)
                            )
                        }
                    }
                }
            }
            if (prompt.lastOrNull() !is Message.System && prompt.lastOrNull() !is Message.Assistant) {
                item {
                    Text("...")
                }
            }
        }

        var inputBlocked by remember { mutableStateOf(false) }
        AgentInput(inputBlocked) {
            inputBlocked = true
            scope.launch {
                agent.ask(it)
                inputBlocked = false
            }
        }
    }
}
