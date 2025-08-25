import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.plony.SessionId
import kz.plony.agentRegistry
import kz.plony.agents.Agent
import kz.plony.agents.KoogAgent
import kz.plony.ui.UiState
import kz.plony.ui.components.AgentChat

@Composable
fun AgentSelection(sessionId: SessionId, selectedAgent: Agent?, changeState: (UiState) -> Unit) {
    var agents by remember { mutableStateOf(agentRegistry.allAgents(sessionId)?.toList()) }
    var addingNewAgent by remember { mutableStateOf(false) }
    var agentName by remember { mutableStateOf("") }
    var errorField by remember { mutableStateOf<String?>(null) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.border(1.dp, Color.Black), horizontalAlignment = Alignment.CenterHorizontally) {
            Button({
                changeState(UiState.SessionSelection)
            }, Modifier.align(Alignment.Start)) {
                Text("Back")
            }
            LazyColumn(Modifier.weight(1.0f).width(300.dp)) {
                items(agents ?: listOf()) {
                    Box(
                        Modifier.padding(10.dp)
                            .clickable {
                                changeState(UiState.Session(it.id, if (it.agent != selectedAgent) it.agent else null))
                            }) {
                        Text(it.agentName, fontSize = 16.sp, color = if (it.agent == selectedAgent) Color.Blue else Color.Black)
                    }
                }
            }
            if (selectedAgent == null) {
                Button({ addingNewAgent = !addingNewAgent }) {
                    Text("New agent")
                }
            }
        }
        if (selectedAgent == null && addingNewAgent) {
            Column(
                Modifier.weight(0.5f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    TextField(agentName, onValueChange = {
                        agentName = it
                        errorField = null
                    })
                    Button({
                        try {
                            agentRegistry.get(sessionId, agentName)
                        } catch (e: IllegalStateException) {
                            errorField = e.message
                        }
                        agents = agentRegistry.allAgents(sessionId)?.toList()
                    }) { Text("Add") }
                    errorField?.let {
                        Text("Error: $it", color = Color.Red)
                    }
                }
            }
        }
        if (selectedAgent != null) {
            AgentChat(selectedAgent, Modifier.weight(1.0f).padding(10.dp))
        }
    }
}
