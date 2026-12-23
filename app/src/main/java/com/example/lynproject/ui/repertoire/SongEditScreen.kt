package com.example.lynproject.ui.repertoire

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.SongStatus
import com.example.lynproject.ui.components.AppCard
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.PrimaryButton
import com.example.lynproject.ui.components.SecondaryButton
import com.example.lynproject.ui.components.SectionHeader
import com.example.lynproject.ui.components.appTextFieldColors
import com.example.lynproject.ui.components.statusDescription
import com.example.lynproject.ui.theme.LynProjectTheme
import com.example.lynproject.ui.theme.statusColor

@Composable
fun SongEditScreen(
    onBack: () -> Unit,
    viewModel: SongEditViewModel = viewModel(factory = SongEditViewModel.Factory)
) {
    val form by viewModel.formState.collectAsStateWithLifecycle()

    // When the ViewModel reports the song was saved, go back to the list.
    LaunchedEffect(form.isSaved) {
        if (form.isSaved) onBack()
    }

    SongEditContent(
        form = form,
        onTitleChange = viewModel::onTitleChange,
        onArtistChange = viewModel::onArtistChange,
        onKeyChange = viewModel::onKeyChange,
        onDifficultyChange = viewModel::onDifficultyChange,
        onStatusChange = viewModel::onStatusChange,
        onSave = viewModel::save,
        onBack = onBack
    )
}

private val difficultyNames = listOf("Easy", "Fairly easy", "Medium", "Hard", "Very hard")


@Composable
fun SongEditContent(
    form: SongFormState,
    onTitleChange: (String) -> Unit,
    onArtistChange: (String) -> Unit,
    onKeyChange: (String) -> Unit,
    onDifficultyChange: (Int) -> Unit,
    onStatusChange: (SongStatus) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (form.isEditing) "Edit song" else "Add song",
                onBack = onBack
            )
        },
        // Save / Cancel stay visible at the bottom and move up above the keyboard
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SecondaryButton("Cancel", onClick = onBack, modifier = Modifier.weight(1f))
                        PrimaryButton(
                            text = if (form.isEditing) "Save changes" else "Add to repertoire",
                            onClick = onSave,
                            icon = R.drawable.ic_check,
                            modifier = Modifier.weight(1.6f)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader("Song details")
            AppCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = form.title,
                    onValueChange = onTitleChange,
                    label = { Text("Song title") },
                    isError = form.titleError,
                    supportingText = {
                        Text(if (form.titleError) "Please enter a title" else "Required")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = form.artist,
                    onValueChange = onArtistChange,
                    label = { Text("Artist") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = form.musicalKey,
                    onValueChange = onKeyChange,
                    label = { Text("Key") },
                    placeholder = { Text("e.g. G major") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(14.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionHeader("Difficulty", modifier = Modifier.padding(top = 4.dp))
            AppCard(modifier = Modifier.fillMaxWidth()) {
                DifficultySelector(level = form.difficulty, onSelect = onDifficultyChange)
            }

            SectionHeader("Status", modifier = Modifier.padding(top = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SongStatus.entries.forEach { status ->
                    StatusOption(
                        status = status,
                        selected = form.status == status,
                        onClick = { onStatusChange(status) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Five tappable steps; every step up to the chosen level is filled in purple. */
@Composable
private fun DifficultySelector(level: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (value in 1..5) {
            val filled = value <= level
            Surface(
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(12.dp),
                // Chosen level = solid lavender, levels below it = lavender tint, above = neutral
                color = when {
                    value == level -> MaterialTheme.colorScheme.primary
                    filled -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .semantics {
                        contentDescription = "Difficulty $value, ${difficultyNames[value - 1]}"
                        selected = value == level
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            value == level -> MaterialTheme.colorScheme.onPrimary
                            filled -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        text = "$level / 5 · ${difficultyNames[level.coerceIn(1, 5) - 1]}",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary
    )
}

/** One of the three status choices, each in its own colour, with a check mark when chosen. */
@Composable
private fun StatusOption(status: SongStatus, selected: Boolean, onClick: () -> Unit) {
    val color = statusColor(status)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) color.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) color else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    status.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) color else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    statusDescription(status),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                AppIcon(R.drawable.ic_check, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
@Composable
private fun SongEditPreview() {
    LynProjectTheme {
        SongEditContent(
            form = SongFormState(title = "Blackbird", artist = "The Beatles", musicalKey = "G major"),
            onTitleChange = {}, onArtistChange = {}, onKeyChange = {}, onDifficultyChange = {},
            onStatusChange = {}, onSave = {}, onBack = {}
        )
    }
}
