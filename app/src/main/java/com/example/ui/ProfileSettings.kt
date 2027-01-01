package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MusicViewModel
import com.example.SoundProfile
import com.example.SoundProfileManager
import com.example.SoundProfiles
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme

/** Settings > Sound profiles */
@Composable
internal fun ProfileSettings(viewModel: MusicViewModel) {
    val saved by viewModel.soundProfiles.collectAsStateWithLifecycle()
    val profiles = remember(saved) { viewModel.soundProfilesNow() }
    var editedId by remember { mutableStateOf<String?>(null) }
    var isAdding by remember { mutableStateOf(false) }

    SettingsSubPage {
        Text(
            text = "Each profile keeps its own equalizer, crossfade, volume normalization, weighted shuffle and theme. " +
                "Change any of them and the profile that's on remembers it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        SettingsGroupCard {
            profiles.all.forEachIndexed { index, profile ->
                if (index > 0) GroupRowDivider()
                ProfileRow(
                    profile = profile,
                    isOn = profile.id == profiles.activeId,
                    onSelect = { viewModel.switchSoundProfile(profile.id) },
                    // Normal is what everything else falls back to, so it stays as it is
                    onEdit = { editedId = profile.id }.takeIf { profile.id != SoundProfiles.NORMAL }
                )
            }
            GroupRowDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { isAdding = true }
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .testTag("profile_add"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "New profile",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (isAdding) {
        NewProfileDialog(
            onAdd = { name ->
                viewModel.addSoundProfile(name)
                isAdding = false
            },
            onDismiss = { isAdding = false }
        )
    }
    profiles.find(editedId)?.let { profile ->
        EditProfileSheet(profile, viewModel, onDismiss = { editedId = null })
    }
}

@Composable
private fun ProfileRow(profile: SoundProfile, isOn: Boolean, onSelect: () -> Unit, onEdit: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            .testTag("profile_${profile.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = isOn, onClick = onSelect)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        ) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = profile.summary(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (profile.devices.isNotEmpty()) {
                Text(
                    text = "Turns on with ${profile.devices.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit, modifier = Modifier.testTag("profile_edit_${profile.id}")) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit ${profile.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NewProfileDialog(onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New profile", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "It starts with the way Fluidica sounds and looks now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ProfileNameField(name, onNameChange = { name = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(name.trim()) }, enabled = name.isNotBlank()) {
                Text("Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(FluidicaRadius.Base)
    )
}

@Composable
private fun ProfileNameField(name: String, onNameChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onNameChange(it.take(SoundProfiles.MAX_NAME_LENGTH)) },
        label = { Text("Name") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(FluidicaRadius.Base),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_name")
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditProfileSheet(profile: SoundProfile, viewModel: MusicViewModel, onDismiss: () -> Unit) {
    val connected by viewModel.connectedDevices.collectAsStateWithLifecycle()
    var name by remember(profile.id) { mutableStateOf(profile.name) }
    val devices = (profile.devices + connected + SoundProfileManager.WIRED).distinct()

    fun edit(change: (SoundProfile) -> SoundProfile) = viewModel.changeSoundProfiles { all ->
        all.find(profile.id)?.let { all.update(change(it)) } ?: all
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FluidicaTheme.colors.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            ProfileNameField(
                name = name,
                onNameChange = { newName ->
                    name = newName
                    if (newName.isNotBlank()) edit { it.copy(name = newName.trim()) }
                }
            )

            Column {
                Text("Turn on with", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = "To add your car or earbuds, connect them by Bluetooth and they show up here. " +
                        "Fluidica switches back when they disconnect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                devices.forEach { device ->
                    val isLinked = device in profile.devices
                    val toggle = {
                        viewModel.changeSoundProfiles {
                            if (isLinked) it.unlink(device) else it.link(profile.id, device, connected)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = toggle)
                            .testTag("profile_device_$device")
                    ) {
                        Checkbox(checked = isLinked, onCheckedChange = { toggle() })
                        Text(device, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (device in connected) {
                            Text(
                                text = "Connected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Start a sleep timer", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null, 15, 30, 45, 60).forEach { minutes ->
                        FilterChip(
                            selected = profile.sleepMinutes == minutes,
                            onClick = { edit { it.copy(sleepMinutes = minutes) } },
                            label = { Text(if (minutes == null) "Off" else "$minutes min") }
                        )
                    }
                }
            }

            TextButton(
                onClick = {
                    onDismiss()
                    viewModel.changeSoundProfiles { it.delete(profile.id) }
                },
                modifier = Modifier.testTag("profile_delete")
            ) {
                Text("Delete profile", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The quick switch in a song's menu. */
@Composable
internal fun SoundProfileMenu(expanded: Boolean, profiles: SoundProfiles, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        profiles.all.forEach { profile ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = profile.name,
                        fontWeight = if (profile.id == profiles.activeId) FontWeight.Bold else FontWeight.Normal
                    )
                },
                onClick = { onSelect(profile.id) }
            )
        }
    }
}
