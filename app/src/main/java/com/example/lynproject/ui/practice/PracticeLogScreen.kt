package com.example.lynproject.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.MAX_PRACTICE_MINUTES
import com.example.lynproject.data.PracticeSession
import com.example.lynproject.ui.components.AppCard
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.DeleteIconButton
import com.example.lynproject.ui.components.AppFab
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.EmptyState
import com.example.lynproject.ui.components.IconTile
import com.example.lynproject.ui.components.LoadingState
import com.example.lynproject.ui.components.PrimaryButton
import com.example.lynproject.ui.components.SectionHeader
import com.example.lynproject.ui.components.appTextFieldColors
import com.example.lynproject.ui.theme.LynProjectTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val sessionDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm")

private fun formatSessionDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(sessionDateFormat)

/** Quick picks for the minutes field; they only fill in the field, the same validation still runs on Save. */
private val quickMinutes = listOf(15, 30, 45, 60)

@Composable
fun PracticeLogScreen(
    onBack: () -> Unit,
    viewModel: PracticeLogViewModel = viewModel(factory = PracticeLogViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PracticeLogContent(
        uiState = uiState,
        onBack = onBack,
        onAddClick = viewModel::openAddDialog,
        onDeleteSession = viewModel::deleteSession
    )

    if (viewModel.isAddDialogOpen) {
        LogPracticeDialog(
            songTitle = uiState.songTitle,
            minutes = viewModel.minutesText,
            notes = viewModel.notesText,
            minutesError = viewModel.minutesError,
            onMinutesChange = viewModel::onMinutesChange,
            onNotesChange = viewModel::onNotesChange,
            onSave = viewModel::saveSession,
            onDismiss = viewModel::closeAddDialog
        )
    }
}

@Composable
fun PracticeLogContent(
    uiState: PracticeLogUiState,
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    onDeleteSession: (PracticeSession) -> Unit
) {
    var sessionToDelete by remember { mutableStateOf<PracticeSession?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = uiState.songTitle, subtitle = "Practice log", onBack = onBack) },
        floatingActionButton = {
            if (uiState.sessions.isNotEmpty()) {
                AppFab(text = "Log practice", icon = R.drawable.ic_add, onClick = onAddClick)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> LoadingState()

                uiState.sessions.isEmpty() -> EmptyState(
                    icon = R.drawable.ic_timer,
                    title = "No practice logged yet",
                    message = "After you practice this song, log how long you played and what you worked on.",
                    modifier = Modifier.align(Alignment.Center),
                    action = { PrimaryButton("Log practice", onClick = onAddClick, icon = R.drawable.ic_add) }
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { SummaryCard(totalMinutes = uiState.totalMinutes, sessionCount = uiState.sessions.size) }
                    item { SectionHeader("Sessions", modifier = Modifier.padding(top = 6.dp)) }
                    items(uiState.sessions, key = { it.id }) { session ->
                        SessionCard(session = session, onDelete = { sessionToDelete = session })
                    }
                }
            }
        }
    }

    sessionToDelete?.let { session ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete this session?") },
            text = { Text("${session.durationMinutes} min on ${formatSessionDate(session.date)} will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSession(session)
                    sessionToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { sessionToDelete = null }) { Text("Cancel") } }
        )
    }
}

/** Purple-tinted card with the song's totals. */
@Composable
private fun SummaryCard(totalMinutes: Int, sessionCount: Int) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(R.drawable.ic_timer, size = 44.dp, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = "$totalMinutes min",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "practiced in $sessionCount ${if (sessionCount == 1) "session" else "sessions"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SessionCard(session: PracticeSession, onDelete: () -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            // Minutes in a purple pill on the left
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "${session.durationMinutes} min",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatSessionDate(session.date),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = session.notes.ifBlank { "No notes" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DeleteIconButton(contentDescription = "Delete this session", onClick = onDelete)
        }
    }
}

@Composable
private fun LogPracticeDialog(
    songTitle: String,
    minutes: String,
    notes: String,
    minutesError: Boolean,
    onMinutesChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text("Log practice")
                Text(
                    songTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minutes,
                    onValueChange = onMinutesChange,
                    label = { Text("Minutes") },
                    isError = minutesError,
                    supportingText = {
                        // Always shows the rule, so the user knows it before making a mistake
                        Text(
                            if (minutesError) "Enter a whole number from 1 to $MAX_PRACTICE_MINUTES"
                            else "From 1 to $MAX_PRACTICE_MINUTES minutes"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickMinutes.forEach { value ->
                        FilterChip(
                            selected = minutes == value.toString(),
                            onClick = { onMinutesChange(value.toString()) },
                            label = { Text("$value", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text("Notes (optional)") },
                    placeholder = { Text("What did you work on?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Save session") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
@Composable
private fun PracticeLogPreview() {
    LynProjectTheme {
        PracticeLogContent(
            uiState = PracticeLogUiState(
                songTitle = "Autumn Leaves",
                sessions = listOf(
                    PracticeSession(1, 1, 1_765_000_000_000, 30, "Worked on the bridge, slow tempo"),
                    PracticeSession(2, 1, 1_764_900_000_000, 20, "")
                ),
                totalMinutes = 50,
                isLoading = false
            ),
            onBack = {}, onAddClick = {}, onDeleteSession = {}
        )
    }
}
