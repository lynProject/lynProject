package com.example.lynproject.ui.practice

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.data.Song
import com.example.lynproject.data.SongStatus
import com.example.lynproject.data.SongWithPractice
import com.example.lynproject.reminder.PracticeNotifications
import com.example.lynproject.reminder.PracticeReminderTime
import com.example.lynproject.ui.theme.LynProjectTheme

/**
 * Stateful: gets the ViewModel and handles the notification permission (Android 13+).
 * Turning the reminder ON or sending a test first checks the permission and asks for it if needed.
 */
@Composable
fun PracticeOverviewScreen(
    onOpenSong: (Long) -> Unit,
    viewModel: PracticeOverviewViewModel = viewModel(factory = PracticeOverviewViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // What to do once the permission is granted (turn the reminder on, or send the test).
    var actionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPermissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) actionAfterPermission?.invoke() else showPermissionDenied = true
        actionAfterPermission = null
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (PracticeNotifications.canPostNotifications(context)) {
            action()
        } else {
            actionAfterPermission = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    PracticeOverviewContent(
        uiState = uiState,
        onReminderToggle = { enabled ->
            if (enabled) {
                runWithNotificationPermission { viewModel.setReminderEnabled(true) }
            } else {
                viewModel.setReminderEnabled(false) // turning off never needs a permission
            }
        },
        onSendTestReminder = { runWithNotificationPermission { viewModel.sendTestReminder() } },
        onOpenSong = onOpenSong
    )

    if (showPermissionDenied) {
        AlertDialog(
            onDismissRequest = { showPermissionDenied = false },
            title = { Text("Notifications are blocked") },
            text = { Text("To get practice reminders, allow notifications for this app in Settings.") },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionDenied = false
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }) { Text("Open settings") }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDenied = false }) { Text("Not now") }
            }
        )
    }
}

/** Stateless: only draws what it is given. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeOverviewContent(
    uiState: PracticeOverviewUiState,
    onReminderToggle: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onOpenSong: (Long) -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Practice") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ReminderCard(
                    enabled = uiState.reminderEnabled,
                    onToggle = onReminderToggle,
                    onSendTest = onSendTestReminder
                )
            }

            item {
                Text(
                    text = "Your songs",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            when {
                uiState.isLoading -> item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                    }
                }

                uiState.songs.isEmpty() -> item {
                    Text(
                        text = "No songs yet.\nAdd songs in the Repertoire tab, then log your practice here.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }

                else -> items(uiState.songs, key = { it.song.id }) { item ->
                    SongPracticeCard(item = item, onClick = { onOpenSong(item.song.id) })
                }
            }
        }
    }
}

@Composable
private fun ReminderCard(enabled: Boolean, onToggle: (Boolean) -> Unit, onSendTest: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily practice reminder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Every day at ${PracticeReminderTime.REMINDER_HOUR}:00, unless you already practiced that day.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            TextButton(onClick = onSendTest) { Text("Send test reminder now") }
        }
    }
}

@Composable
private fun SongPracticeCard(item: SongWithPractice, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(item.song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (item.sessionCount == 0) "Not practiced yet"
                else "${item.sessionCount} ${if (item.sessionCount == 1) "session" else "sessions"} · ${item.totalMinutes} min total",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PracticeOverviewPreview() {
    LynProjectTheme {
        PracticeOverviewContent(
            uiState = PracticeOverviewUiState(
                songs = listOf(
                    SongWithPractice(Song(1, "Autumn Leaves", "G minor", 3, SongStatus.READY), 3, 85),
                    SongWithPractice(Song(2, "Blackbird", "G major", 4, SongStatus.LEARNING), 0, 0)
                ),
                reminderEnabled = true,
                isLoading = false
            ),
            onReminderToggle = {}, onSendTestReminder = {}, onOpenSong = {}
        )
    }
}
