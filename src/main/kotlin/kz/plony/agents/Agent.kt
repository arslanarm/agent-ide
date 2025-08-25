package kz.plony.agents

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.*
import ai.koog.agents.features.eventHandler.feature.handleEvents
import ai.koog.prompt.dsl.PromptBuilder
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.message.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import java.util.*
import kotlin.coroutines.CoroutineContext

interface Agent {
    val name: String
    val description: String
    val prompt: StateFlow<List<Message>>

    suspend fun ask(query: String): String
}

abstract class KoogAgent(
    override val name: String,
    override val description: String,
    block: PromptBuilder.() -> Unit = {}
) : Agent, CoroutineScope {
    override val coroutineContext: CoroutineContext = Dispatchers.IO
    private val messages by lazy { MutableSharedFlow<Message>() }
    override val prompt by lazy {
        val initial = prompt(UUID.randomUUID().toString()) {
            block()
        }.messages
        messages.runningFold(initial, { acc, value ->
            acc + value
        }).stateIn(this, SharingStarted.Eagerly, initial)
    }

    abstract suspend fun aiAgent(): AIAgent<String, String>

    open fun connections(): List<Agent> = listOf()
    open suspend fun preAsk(query: String) {}
    open suspend fun postAsk(query: String, result: String) {}

    override suspend fun ask(query: String): String {
        val executor = aiAgent()
        preAsk(query)
        val result = executor.run(query)
        postAsk(query, result)
        return result
    }

    fun AIAgent.FeatureContext.installDefaults() {
        handleEvents {
            onBeforeLLMCall {
                messages.emit(it.prompt.messages.last())
            }
            onAfterLLMCall { result ->
                messages.emitAll(result.responses.asFlow())
            }
        }
    }
}

@Serializable
data class AgentArgs(
    val query: String
) : ToolArgs

fun Agent.asTool(
    name: String = "call${this.name}",
    description: String = """
        Calls a different ai agent.
        Agent's description:
        ${this.description}
        """.trimIndent()
): Tool<AgentArgs, ToolResult.Text> {
    return object : Tool<AgentArgs, ToolResult.Text>() {
        override val argsSerializer: KSerializer<AgentArgs> = AgentArgs.serializer()
        override val descriptor: ToolDescriptor = ToolDescriptor(
            name = name,
            description = description,
            requiredParameters = listOf(
                ToolParameterDescriptor(
                    "query",
                    "The query to the agent",
                    ToolParameterType.String
                )
            )
        )

        override suspend fun execute(args: AgentArgs): ToolResult.Text {
            val result = ask(args.query)
            return ToolResult.Text(result)
        }
    }
}
