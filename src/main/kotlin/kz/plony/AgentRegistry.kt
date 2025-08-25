package kz.plony

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kz.plony.agents.Agent
import kz.plony.agents.KoogAgent
import java.util.UUID

typealias SessionId = UUID

data class AgentSession(
    val id: SessionId,
    val agentName: String,
    val agent: Agent
)

data class Session(
    val id: SessionId,
    val createdAt: Instant
)

class AgentRegistry {
    private val sessionToAgents = mutableMapOf<UUID, MutableList<AgentSession>>()
    private val sessions = mutableMapOf<UUID, Session>()
    private val providers = mutableMapOf<String, (SessionId) -> Agent>()

    fun register(agentName: String, agentProvider: (SessionId) -> Agent) {
        providers[agentName] = agentProvider
    }

    @Synchronized
    fun get(sessionId: SessionId, name: String): Agent {
        val provider = providers[name] ?: error("No agent with name=$name found")
        sessionToAgents[sessionId]?.find { it.agentName == name }?.let { return it.agent }
        val agent = provider(sessionId)
        sessionToAgents.getOrPut(sessionId) { mutableListOf() }.add(AgentSession(sessionId, name, agent))
        sessions.getOrPut(sessionId) { Session(sessionId, Clock.System.now()) }
        return agent
    }

    fun createSession(sessionId: SessionId) {
        sessionToAgents[sessionId] = mutableListOf()
        sessions[sessionId] = Session(sessionId, Clock.System.now())
    }

    fun allSessions(): List<Session> = sessions.values.toList()

    fun allAgents(sessionId: SessionId): List<AgentSession>? = sessionToAgents[sessionId]
}