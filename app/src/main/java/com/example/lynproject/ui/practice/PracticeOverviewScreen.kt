package com.example.lynproject.ui.practice

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.Song
import com.example.lynproject.data.SongStatus
import com.example.lynproject.data.SongWithPractice
import com.example.lynproject.data.ThemeMode
import com.example.lynproject.ui.settings.ThemeViewModel
import com.example.lynproject.reminder.PracticeNotifications
import com.example.lynproject.reminder.ReminderTime
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.AppCard
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.EmptyState
import com.example.lynproject.ui.components.IconTile
import com.example.lynproject.ui.components.LoadingState
import com.example.lynproject.ui.components.PracticeStatCard
import com.example.lynproject.ui.components.SecondaryButton
import com.example.lynproject.ui.components.SectionHeader
import com.example.lynproject.ui.theme.LynProjectTheme
import com.example.lynproject.ui.theme.statusColor

/**
 * Stateful: gets the ViewModel and handles the notification permission (Android 13+).
 * Turning the reminder ON or sending a test first checks the permission and asks for it if needed.
 */
@Composable
fun PracticeOverviewScreen(
    onOpenSong: (Long) -> Unit,
    viewModel: PracticeOverviewViewModel = viewModel(factory = PracticeOverviewViewModel.Factory),
    themeViewModel: ThemeViewModel = viewModel(factory = ThemeViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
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
        onReminderTimeChange = viewModel::setReminderTime,
        onOpenSong = onOpenSong,
        themeMode = themeMode,
        onThemeModeChange = themeViewModel::setThemeMode
    )

    if (showPermissionDenied) {
        AlertDialog(
            onDismissRequest = { showPermissionDenied = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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

/** Stateless: only draws what it is given. All numbers are worked out from the songs list. */
@Composable
fun PracticeOverviewContent(
    uiState: PracticeOverviewUiState,
    onReminderToggle: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onReminderTimeChange: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    onOpenSong: (Long) -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {}
) {
    val totalMinutes = uiState.songs.sumOf { it.totalMinutes }
    val totalSessions = uiState.songs.sumOf { it.sessionCount }
    val practicedSongs = uiState.songs.count { it.sessionCount > 0 }
    // Longest total, used to scale the small bar under each song (0 when nothing is logged yet)
    val maxMinutes = uiState.songs.maxOfOrNull { it.totalMinutes } ?: 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Practice", subtitle = "Progress, reminder and appearance") }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Same height for all three cards, even when one label wraps onto two lines
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PracticeStatCard(
                        label = "Total time",
                        value = formatMinutes(totalMinutes),
                        icon = R.drawable.ic_timer,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    PracticeStatCard(
                        label = if (totalSessions == 1) "Session" else "Sessions",
                        value = "$totalSessions",
                        icon = R.drawable.ic_check,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    PracticeStatCard(
                        label = "Songs practiced",
                        value = "$practicedSongs/${uiState.songs.size}",
                        icon = R.drawable.ic_music_note,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            item { SectionHeader("Settings", modifier = Modifier.padding(top = 8.dp)) }

            item {
                ReminderCard(
                    enabled = uiState.reminderEnabled,
                    onToggle = onReminderToggle,
                    onSendTest = onSendTestReminder,
                    time = uiState.reminderTime,
                    onTimeChange = onReminderTimeChange
                )
            }

            item { AppearanceCard(selected = themeMode, onSelect = onThemeModeChange) }

            item { SectionHeader("Time per song", modifier = Modifier.padding(top = 8.dp)) }

            when {
                uiState.isLoading -> item { LoadingState(Modifier.height(160.dp)) }

                uiState.songs.isEmpty() -> item {
                    EmptyState(
                        icon = R.drawable.ic_timer,
                        title = "Nothing to practice yet",
                        message = "Add songs in the Repertoire tab, then log your practice here."
                    )
                }

                else -> items(uiState.songs, key = { it.song.id }) { item ->
                    SongPracticeCard(item = item, maxMinutes = maxMinutes, onClick = { onOpenSong(item.song.id) })
                }
            }
        }
    }
}

/** 45 -> "45 min", 135 -> "2h 15m" */
private fun formatMinutes(minutes: Int): String =
    if (minutes < 60) "$minutes min" else "${minutes / 60}h ${minutes % 60}m"

@Composable
private fun ReminderCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onSendTest: () -> Unit,
    time: ReminderTime,
    onTimeChange: (hour: Int, minute: Int) -> Unit
) {
    var showTimePicker by remember { mutableStateOf(false) }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                R.drawable.ic_notifications,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (enabled) "On · every day at ${time.label}" else "Off",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
        Spacer(Modifier.height(12.dp))
        // Reminder time row: tap to open the clock
        Surface(
            onClick = { showTimePicker = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(R.drawable.ic_timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Reminder time", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(time.label, style = MaterialTheme.typography.titleLarge)
                }
                Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Skipped automatically on days you already logged practice.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        SecondaryButton(
            text = "Preview reminder now",
            onClick = onSendTest,
            icon = R.drawable.ic_send,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Shows the reminder right away so you can see how it looks.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            initial = time,
            onConfirm = { hour, minute ->
                onTimeChange(hour, minute)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

/** Material 3 clock (24-hour) in a dialog. Nothing changes until the user taps Set. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initial: ReminderTime,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Reminder time") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surfaceContainer,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("Set") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** System default / Light / Dark. The choice is saved and applied to the whole app at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (selected == ThemeMode.SYSTEM) "Follows your phone's light or dark setting."
            else "${selected.label} theme, whatever your phone uses.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }
    }
}

@Composable
private fun SongPracticeCard(item: SongWithPractice, maxMinutes: Int, onClick: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(R.drawable.ic_music_note, size = 40.dp, tint = statusColor(item.song.status))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.sessionCount == 0) "Not practiced yet · tap to log"
                    else "${item.sessionCount} ${if (item.sessionCount == 1) "session" else "sessions"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatMinutes(item.totalMinutes),
                style = MaterialTheme.typography.titleMedium,
                color = if (item.totalMinutes > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        // Small bar: this song's minutes compared with the most-practiced song
        val fraction = if (maxMinutes == 0) 0f else item.totalMinutes.toFloat() / maxMinutes
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            if (fraction > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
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
