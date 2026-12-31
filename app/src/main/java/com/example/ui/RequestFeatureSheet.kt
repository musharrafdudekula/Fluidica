package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.FeatureRequests
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme

/** Collects an idea and sends it to the developer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestFeatureSheet(
    onSend: (idea: String, onResult: (FeatureRequests.Result) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var idea by rememberSaveable { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FluidicaTheme.colors.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(text = "Request a feature", style = MaterialTheme.typography.headlineLarge)
            OutlinedTextField(
                value = idea,
                onValueChange = { idea = it.take(FeatureRequests.MAX_LENGTH) },
                enabled = !isSending,
                label = { Text("What should Fluidica do?") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(FluidicaRadius.Base),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 260.dp)
                    .testTag("request_feature_input")
            )
            Text(
                text = "Goes straight to the developer, with your app version, Android version and phone model.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    isSending = true
                    onSend(idea.trim()) { result ->
                        isSending = false
                        if (result == FeatureRequests.Result.SENT) onDismiss()
                    }
                },
                enabled = idea.isNotBlank() && !isSending,
                shape = FluidicaFullShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("request_feature_send")
            ) {
                Text(text = if (isSending) "Sending..." else "Send request", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
