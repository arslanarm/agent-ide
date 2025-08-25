
package kz.plony

import AgentSelection
import ai.koog.agents.core.dsl.builder.forwardTo
import ai.koog.agents.core.dsl.builder.strategy
import ai.koog.agents.core.dsl.extension.*
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.mcp.McpToolRegistryProvider
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.plony.agents.AnalyticAgent
import kz.plony.agents.CalculatorAgent
import kz.plony.agents.SupervisorAgent
import kz.plony.ui.UiState
import kz.plony.ui.pages.SessionSelection

val apiKey = System.getenv("API_KEY") ?: throw IllegalArgumentException("API_KEY must be set")

val scope = CoroutineScope(Dispatchers.IO)


fun singleRunModeStrategy() = strategy("single_run") {
    val nodeCallLLM by nodeLLMRequest()
    val nodeExecuteTool by nodeExecuteTool()
    val nodeSendToolResult by nodeLLMSendToolResult()

    edge(nodeStart forwardTo nodeCallLLM)
    edge(nodeCallLLM forwardTo nodeExecuteTool onToolCall { true })
    edge(nodeCallLLM forwardTo nodeFinish onAssistantMessage { true })
    edge(nodeExecuteTool forwardTo nodeSendToolResult)
    edge(nodeSendToolResult forwardTo nodeFinish onAssistantMessage { true })
    edge(nodeSendToolResult forwardTo nodeExecuteTool onToolCall { true })
}

val agentRegistry = AgentRegistry().apply {
    register("analytic") { AnalyticAgent() }
    register("calculator") { CalculatorAgent() }
    register("supervisor") { SupervisorAgent(listOf(get(it, "analytic"), get(it, "calculator"))) }
}

fun main() = application {
    Window(
        onCloseRequest = { exitApplication() },
        title = "Agent IDE",
        state = WindowState(
            position = WindowPosition.Aligned(Alignment.Center)
        )
    ) {
        var state by remember { mutableStateOf<UiState>(UiState.SessionSelection) }
        when (val currentState = state) {
            is UiState.Session -> AgentSelection(currentState.sessionId, currentState.selectedAgent) { state = it }
            UiState.SessionSelection -> SessionSelection { state = it }
        }
    }
}





val modelName = "google/gemini-2.5-flash"
val CustomOpenRouterModel: LLModel = LLModel(
    LLMProvider.OpenRouter, modelName, listOf(
        LLMCapability.Temperature,
        LLMCapability.Schema.JSON.Full,
        LLMCapability.Speculation,
        LLMCapability.Tools,
        LLMCapability.ToolChoice,
        LLMCapability.Completion,
        LLMCapability.Vision.Image
    )
)

suspend fun mcpToolRegistry(name: String, vararg args: String, processBuilder: ProcessBuilder.() -> Unit = {}): ToolRegistry {
    val mcpServerProcess = withContext(Dispatchers.IO) {
        ProcessBuilder(*args)
            .apply { processBuilder() }
            .start()
    }
    val transport = McpToolRegistryProvider.defaultStdioTransport(mcpServerProcess)
    val toolRegistry = McpToolRegistryProvider.fromTransport(
        transport,
        name = name,
        version = "1.0.0"
    )
    return toolRegistry
}