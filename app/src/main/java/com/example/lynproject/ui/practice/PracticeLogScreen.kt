package com.example.lynproject.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.data.MAX_PRACTICE_MINUTES
import com.example.lynproject.data.PracticeSession
import com.example.lynproject.ui.theme.LynProjectTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val sessionDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm")

private fun formatSessionDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(sessionDateFormat)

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeLogContent(
    uiState: PracticeLogUiState,
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    onDeleteSession: (PracticeSession) -> Unit
) {
    var sessionToDelete by remember { mutableStateOf<PracticeSession?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.songTitle) },
                navigationIcon = { TextButton(onClick = onBack) { Text("← Back") } }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddClick) { Text("+ Log practice") }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                uiState.sessions.isEmpty() -> Text(
                    text = "No practice logged yet.\nTap \"+ Log practice\" after you practice this song.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Text(
                                text = "${uiState.totalMinutes} min in ${uiState.sessions.size} " +
                                    if (uiState.sessions.size == 1) "session" else "sessions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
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
            title = { Text("Delete this session?") },
            text = { Text("${session.durationMinutes} min on ${formatSessionDate(session.date)} will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSession(session)
                    sessionToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { sessionToDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SessionCard(session: PracticeSession, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${session.durationMinutes} min",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatSessionDate(session.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (session.notes.isNotBlank()) {
                    Text(session.notes, style = MaterialTheme.typography.bodyMedium)
                }
            }
            TextButton(onClick = onDelete) { Text("Delete") }
        }
    }
}

@Composable
private fun LogPracticeDialog(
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
        title = { Text("Log practice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = minutes,
                    onValueChange = onMinutesChange,
                    label = { Text("Minutes *") },
                    isError = minutesError,
                    supportingText = {
                        if (minutesError) Text("Enter a number from 1 to $MAX_PRACTICE_MINUTES")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text("Notes (what did you work on?)") },
                    maxLines = 4
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Preview(showBackground = true)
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
