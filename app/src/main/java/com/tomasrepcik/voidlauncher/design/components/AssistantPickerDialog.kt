package com.tomasrepcik.voidlauncher.design.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.tomasrepcik.voidlauncher.R
import com.tomasrepcik.voidlauncher.launcher.action.TextAssistant

@Composable
internal fun TextAssistant.displayName(): String = stringResource(
    when (this) {
        TextAssistant.ChatGpt -> R.string.chatgpt
        TextAssistant.Claude -> R.string.claude
        TextAssistant.Gemini -> R.string.gemini
    },
)

@Composable
internal fun AssistantPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (TextAssistant) -> Unit,
    onAskEveryTime: (() -> Unit)? = null,
) {
    val title = if (onAskEveryTime == null) R.string.choose_ai_assistant else R.string.default_ai_assistant
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (onAskEveryTime != null) {
                    TextButton(onClick = onAskEveryTime, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ask_every_time))
                    }
                }
                TextAssistant.entries.forEach { assistant ->
                    TextButton(
                        onClick = { onSelect(assistant) },
                        modifier = Modifier.fillMaxWidth().testTag("home_assistant_$assistant"),
                    ) {
                        Text(assistant.displayName())
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
