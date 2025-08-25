package kz.plony.agents

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.tools
import ai.koog.prompt.dsl.Prompt
import ai.koog.prompt.executor.llms.all.simpleOpenRouterExecutor
import kz.plony.*
import kz.plony.tools.CalculationTool
import java.util.*

class CalculatorAgent(
) : KoogAgent(
    "Calculator",
    "Calculator agent, that can calculate or solve simple mathematical questions",
    {
        system(
            """
                You are helpful ai assistant. Infer the language user speaks, and answer in that language.
                If you have a complex problem, solve it step by step.
            """.trimIndent()
        )
    },
) {
    lateinit var sequentialThinking: ToolRegistry
    override suspend fun aiAgent(): AIAgent<String, String> {
        if (!::sequentialThinking.isInitialized) {
            sequentialThinking =
                mcpToolRegistry("Sequential Thinking", "npx", "-y", "@modelcontextprotocol/server-sequential-thinking")
        }
        return AIAgent(
            promptExecutor = simpleOpenRouterExecutor(apiKey),
            agentConfig = AIAgentConfig(
                model = CustomOpenRouterModel,
                prompt = Prompt(prompt.value, UUID.randomUUID().toString()),
                maxAgentIterations = Int.MAX_VALUE
            ),
            toolRegistry = ToolRegistry {
                tools(sequentialThinking.tools)
                tools(CalculationTool())
            },
            strategy = singleRunModeStrategy()
        ) {
            installDefaults()
        }
    }
}