package kz.plony.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AgentInput(inputBlocked: Boolean = false, onClick: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    val block = block@{
        if (input.isBlank()) return@block
        val message = input
        onClick(message)
        input = ""
    }

    Row(Modifier) {
        TextField(
            value = input,
            onValueChange = { if (!inputBlocked) input = it },
            enabled = !inputBlocked,
            modifier = Modifier
                .requiredHeightIn(20.dp, 100.dp)
                .weight(1.0f),
            keyboardActions = KeyboardActions(
                onDone = {
                    block()
                }
            )
        )
        Spacer(Modifier.width(10.dp))
        Button(block, Modifier.width(50.dp)) {
            Text(">")
        }
    }
}