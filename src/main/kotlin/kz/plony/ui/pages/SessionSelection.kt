package kz.plony.ui.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Button
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.plony.agentRegistry
import kz.plony.ui.UiState
import java.util.*


@Composable
fun SessionSelection(changeState: (UiState) -> Unit) {
    var sessions by remember { mutableStateOf(agentRegistry.allSessions()) }
    Scaffold(
        Modifier.fillMaxSize()
            .padding(horizontal = 100.dp, vertical = 20.dp),
        floatingActionButton = {
            Button({
                agentRegistry.createSession(UUID.randomUUID())
                sessions = agentRegistry.allSessions()
            }) {
                Text("+")
            }
        }
    ) {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            stickyHeader {
                Row(Modifier.fillMaxWidth()) {
                    Text("id", Modifier.weight(1.0f))
                    Text("createdAt", Modifier.weight(1.0f))
                }
            }
            items(sessions) { session ->
                Row(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.weight(1.0f).clickable {
                                changeState(UiState.Session(session.id))
                            }) {
                        Text(session.id.toString(), fontSize = 16.sp)
                    }
                    Text(session.createdAt.toString(), Modifier.weight(1.0f))
                }
            }
        }
    }
}