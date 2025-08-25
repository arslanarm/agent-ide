package kz.plony.ui

import kz.plony.SessionId
import kz.plony.agents.Agent
import kz.plony.agents.KoogAgent

sealed class UiState {
    data object SessionSelection : UiState()
    data class Session(val sessionId: SessionId, val selectedAgent: Agent? = null) : UiState()
}