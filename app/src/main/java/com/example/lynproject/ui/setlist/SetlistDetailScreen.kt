package com.example.lynproject.ui.setlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.Song
import com.example.lynproject.data.SongStatus
import com.example.lynproject.ui.components.AppCard
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.AppFab
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.EmptyState
import com.example.lynproject.ui.components.IconTile
import com.example.lynproject.ui.components.LoadingState
import com.example.lynproject.ui.components.PrimaryButton
import com.example.lynproject.ui.theme.LocalAppColors
import com.example.lynproject.ui.theme.LynProjectTheme
import com.example.lynproject.ui.theme.statusColor

@Composable
fun SetlistDetailScreen(
    onBack: () -> Unit,
    viewModel: SetlistDetailViewModel = viewModel(factory = SetlistDetailViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SetlistDetailContent(
        uiState = uiState,
        onBack = onBack,
        onAddSong = viewModel::addSong,
        onRemoveSong = viewModel::removeSong,
        onMoveUp = viewModel::moveUp,
        onMoveDown = viewModel::moveDown
    )
}

@Composable
fun SetlistDetailContent(
    uiState: SetlistDetailUiState,
    onBack: () -> Unit,
    onAddSong: (Song) -> Unit,
    onRemoveSong: (Song) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val count = uiState.songs.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = uiState.setlistName,
                subtitle = if (count == 1) "1 song" else "$count songs",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (uiState.songs.isNotEmpty()) {
                AppFab(text = "Add songs", icon = R.drawable.ic_add, onClick = { showAddDialog = true })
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

                uiState.songs.isEmpty() -> EmptyState(
                    icon = R.drawable.ic_playlist_add,
                    title = "This setlist is empty",
                    message = "Pick songs from your repertoire. You can reorder them afterwards.",
                    modifier = Modifier.align(Alignment.Center),
                    action = {
                        PrimaryButton("Add songs", onClick = { showAddDialog = true }, icon = R.drawable.ic_add)
                    }
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { OrderSavedHint() }
                    itemsIndexed(uiState.songs, key = { _, song -> song.id }) { index, song ->
                        SetlistSongRow(
                            number = index + 1,
                            song = song,
                            canMoveUp = index > 0,
                            canMoveDown = index < uiState.songs.lastIndex,
                            onMoveUp = { onMoveUp(index) },
                            onMoveDown = { onMoveDown(index) },
                            onRemove = { onRemoveSong(song) },
                            modifier = Modifier.animateItem() // rows slide smoothly when reordered
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddSongsDialog(
            availableSongs = uiState.availableSongs,
            onAddSong = onAddSong,
            onDismiss = { showAddDialog = false }
        )
    }
}

/** Tells the user there is nothing to save by hand: every move is stored in Room straight away. */
@Composable
private fun OrderSavedHint() {
    Row(
        modifier = Modifier.padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(
            R.drawable.ic_check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Use the arrows to reorder. The order is saved automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** One numbered song in the setlist with clear move up / move down / remove buttons. */
@Composable
private fun SetlistSongRow(
    number: Int,
    song: Song,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Position number in a purple circle
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$number",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(song.artist, song.musicalKey).filter { it.isNotBlank() }
                        .joinToString(" · ").ifBlank { song.status.label },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ReorderButton(R.drawable.ic_arrow_up, "Move ${song.title} up", canMoveUp, onMoveUp)
            ReorderButton(R.drawable.ic_arrow_down, "Move ${song.title} down", canMoveDown, onMoveDown)
            IconButton(onClick = onRemove) {
                AppIcon(
                    R.drawable.ic_close,
                    contentDescription = "Remove ${song.title} from setlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Lavender arrow on a lavender tile; faded with no tile when the song is already first/last. */
@Composable
private fun ReorderButton(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(40.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            // Disabled = no tile and a faded arrow, so it is obvious which moves are possible
            disabledContainerColor = Color.Transparent,
            disabledContentColor = LocalAppColors.current.mutedText.copy(alpha = 0.4f)
        )
    ) {
        AppIcon(icon, contentDescription = description)
    }
}

/** Lets the user tap songs from the repertoire to add them to the end of the setlist. */
@Composable
private fun AddSongsDialog(
    availableSongs: List<Song>,
    onAddSong: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Add songs") },
        text = {
            if (availableSongs.isEmpty()) {
                Text(
                    "Every song is already in this setlist. Add new songs in the Repertoire tab first.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableSongs, key = { it.id }) { song ->
                        // Tapping adds the song; the dialog stays open so you can add several
                        Surface(
                            onClick = { onAddSong(song) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconTile(R.drawable.ic_music_note, size = 36.dp, tint = statusColor(song.status))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        song.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (song.artist.isNotBlank()) {
                                        Text(
                                            song.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                AppIcon(
                                    R.drawable.ic_add,
                                    contentDescription = "Add ${song.title}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
@Composable
private fun SetlistDetailPreview() {
    LynProjectTheme {
        SetlistDetailContent(
            uiState = SetlistDetailUiState(
                setlistName = "Friday gig",
                songs = listOf(
                    Song(1, "Autumn Leaves", "G minor", 3, SongStatus.READY, artist = "Joseph Kosma"),
                    Song(2, "Blackbird", "G major", 4, SongStatus.READY, artist = "The Beatles")
                ),
                isLoading = false
            ),
            onBack = {}, onAddSong = {}, onRemoveSong = {}, onMoveUp = {}, onMoveDown = {}
        )
    }
}
