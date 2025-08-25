package kz.plony.agents

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.prompt.dsl.Prompt
import ai.koog.prompt.executor.llms.all.simpleOpenRouterExecutor
import kz.plony.CustomOpenRouterModel
import kz.plony.apiKey
import kz.plony.singleRunModeStrategy
import java.util.*

class SupervisorAgent(
    private val helpers: List<Agent>
) : KoogAgent(
    "Supervisor",
    """
        Supervising agent
    """.trimIndent(),
    {
        system("""
            You are a supervisor ai agent.
            Your task is to delegate incoming questions to other agents.
            You can split the question to tasks and delegate them to different, sometimes same agents.
            Agents can either respond to your task normally, or decide that they can't answer that task, so you will need to delegate that task to other agents.
            In case no agent seems to suitable for the task, you need to answer to the user, that this question is out of your scope.
        """.trimIndent())
    }
) {
    private val helperTools = helpers.map { it.asTool() }
    override fun connections(): List<Agent> = helpers

    override suspend fun aiAgent(): AIAgent<String, String> {
        return AIAgent(
            promptExecutor = simpleOpenRouterExecutor(apiKey),
            agentConfig = AIAgentConfig(
                model = CustomOpenRouterModel,
                prompt = Prompt(prompt.value, UUID.randomUUID().toString()),
                maxAgentIterations = Int.MAX_VALUE
            ),
            toolRegistry = ToolRegistry {
                tools(helperTools)
            },
            strategy = singleRunModeStrategy()
        ) {
            installDefaults()
        }
    }
}