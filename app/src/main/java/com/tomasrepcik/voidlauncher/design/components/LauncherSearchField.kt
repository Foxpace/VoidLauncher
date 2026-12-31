package com.tomasrepcik.voidlauncher.design.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.tomasrepcik.voidlauncher.R

@Composable
fun LauncherSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier,
    options: LauncherSearchOptions = LauncherSearchOptions(),
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    fun dismiss() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun submit() {
        dismiss()
        options.onSubmit?.invoke()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (isFocused) dismiss()
    }

    val fieldModifier = modifier
        .then(options.focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
        .onFocusChanged { isFocused = it.isFocused }
        .fillMaxWidth()
        .then(options.testTag?.let { Modifier.testTag(it) } ?: Modifier)
    val keyboardOptions = KeyboardOptions(
        imeAction = if (options.onSubmit != null) ImeAction.Search else ImeAction.Done,
    )
    val keyboardActions = KeyboardActions(onSearch = { submit() }, onDone = { submit() })
    val trailingIcon: @Composable () -> Unit = { SearchTrailingIcon(isFocused, ::dismiss, ::submit) }

    if (options.compact) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        ) { input ->
            CompactSearchBox(isFocused, placeholderText.takeIf { value.isEmpty() }, trailingIcon, input)
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier,
            placeholder = { Text(placeholderText) },
            trailingIcon = trailingIcon,
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
        )
    }
}

@Composable
private fun CompactSearchBox(
    focused: Boolean,
    placeholder: String?,
    trailingIcon: @Composable () -> Unit,
    input: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) colors.primary else colors.outline,
                shape = RoundedCornerShape(24.dp),
            )
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (placeholder != null) Text(placeholder, color = colors.onSurfaceVariant, maxLines = 1)
            input()
        }
        trailingIcon()
    }
}

@Composable
private fun SearchTrailingIcon(
    isFocused: Boolean,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val icon = if (isFocused) Icons.Outlined.Close else Icons.Outlined.Search
    val contentDescription = stringResource(
        if (isFocused) R.string.dismiss_search else R.string.search
    )
    IconButton(onClick = if (isFocused) onDismiss else onSubmit) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}
