package kz.plony.agents

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.tools
import ai.koog.prompt.dsl.Prompt
import ai.koog.prompt.executor.llms.all.simpleOpenRouterExecutor
import io.ktor.client.*
import kz.plony.CustomOpenRouterModel
import kz.plony.apiKey
import kz.plony.mcpToolRegistry
import kz.plony.singleRunModeStrategy
import kz.plony.tools.FetchTools
import java.util.*

private val httpClient = HttpClient {

}

class AnalyticAgent : KoogAgent(
    "AnalyticAgent",
    "Analytical agent, that can extract data from texts. Can do http requests to fetch data from urls.",
    {
        system("""
            You are helpful ai assistant. Infer the language user speaks, and answer in that language.
            If you have a complex problem, solve it step by step.
        """.trimIndent())
    }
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
                tools(FetchTools(httpClient))
            },
            strategy = singleRunModeStrategy()
        ) {
            installDefaults()
        }
    }
}