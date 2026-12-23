package com.example.lynproject.ui.repertoire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.Song
import com.example.lynproject.data.SongStatus
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.DeleteIconButton
import com.example.lynproject.ui.components.AppFab
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.EmptyState
import com.example.lynproject.ui.components.LoadingState
import com.example.lynproject.ui.components.PrimaryButton
import com.example.lynproject.ui.components.SearchField
import com.example.lynproject.ui.components.SongCard
import com.example.lynproject.ui.theme.LynProjectTheme
import com.example.lynproject.ui.theme.statusColor

/**
 * "Stateful" screen: gets the ViewModel and passes plain data + callbacks down
 * to [RepertoireContent] (state hoisting).
 */
@Composable
fun RepertoireScreen(
    onAddSong: () -> Unit,
    onEditSong: (Long) -> Unit,
    onSearchOnline: () -> Unit,
    viewModel: RepertoireViewModel = viewModel(factory = RepertoireViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RepertoireContent(
        uiState = uiState,
        onFilterSelected = viewModel::onFilterSelected,
        onAddSong = onAddSong,
        onEditSong = onEditSong,
        onDeleteSong = viewModel::deleteSong,
        onSearchOnline = onSearchOnline
    )
}

/** "Stateless" UI: only draws what it is given. Easy to preview and test. */
@Composable
fun RepertoireContent(
    uiState: RepertoireUiState,
    onFilterSelected: (SongStatus?) -> Unit,
    onAddSong: () -> Unit,
    onEditSong: (Long) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onSearchOnline: () -> Unit
) {
    var songToDelete by remember { mutableStateOf<Song?>(null) }
    // The search box only filters what is already on screen (UI state, not saved anywhere)
    var query by rememberSaveable { mutableStateOf("") }
    val visibleSongs = remember(uiState.songs, query) {
        val q = query.trim()
        if (q.isEmpty()) uiState.songs
        else uiState.songs.filter {
            it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Repertoire",
                subtitle = songCountLabel(uiState.songs.size, uiState.selectedFilter),
                actions = { OnlineSearchButton(onClick = onSearchOnline) }
            )
        },
        floatingActionButton = {
            AppFab(text = "Add song", icon = R.drawable.ic_add, onClick = onAddSong)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search your songs",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            StatusFilterRow(
                selected = uiState.selectedFilter,
                onFilterSelected = onFilterSelected,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )

            when {
                uiState.isLoading -> LoadingState()

                uiState.songs.isEmpty() && uiState.selectedFilter == null -> CenteredState {
                    EmptyState(
                        icon = R.drawable.ic_music_note,
                        title = "Your repertoire is empty",
                        message = "Add your first song, or find one online and add it in one tap.",
                        action = { PrimaryButton("Add song", onClick = onAddSong, icon = R.drawable.ic_add) }
                    )
                }

                uiState.songs.isEmpty() -> CenteredState {
                    EmptyState(
                        icon = R.drawable.ic_queue_music,
                        title = "No songs here",
                        message = "No songs with status \"${uiState.selectedFilter?.label}\" yet."
                    )
                }

                visibleSongs.isEmpty() -> CenteredState {
                    EmptyState(
                        icon = R.drawable.ic_search,
                        title = "No matches",
                        message = "No song title or artist matches \"${query.trim()}\"."
                    )
                }

                else -> LazyColumn(
                    // Extra bottom space so the Add button never covers the last card
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleSongs, key = { it.id }) { song ->
                        SongCard(
                            song = song,
                            onClick = { onEditSong(song.id) },
                            trailing = {
                                DeleteIconButton(contentDescription = "Delete ${song.title}", onClick = { songToDelete = song })
                            }
                        )
                    }
                }
            }
        }
    }

    // Confirmation before deleting
    songToDelete?.let { song ->
        AlertDialog(
            onDismissRequest = { songToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete song?") },
            text = { Text("\"${song.title}\" will be removed from your repertoire.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSong(song)
                    songToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { songToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

private fun songCountLabel(count: Int, filter: SongStatus?): String {
    val songs = if (count == 1) "1 song" else "$count songs"
    return if (filter == null) songs else "$songs · ${filter.label}"
}

/** Purple pill in the top bar that opens the online song search. */
@Composable
private fun OnlineSearchButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(end = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(R.drawable.ic_search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Find online", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun StatusFilterRow(
    selected: SongStatus?,
    onFilterSelected: (SongStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            StatusFilterChip(label = "All", selected = selected == null, onClick = { onFilterSelected(null) })
        }
        items(SongStatus.entries) { status ->
            StatusFilterChip(
                label = status.label,
                selected = selected == status,
                accent = statusColor(status),
                onClick = { onFilterSelected(status) }
            )
        }
    }
}

@Composable
private fun StatusFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = accent.copy(alpha = 0.16f),
            selectedLabelColor = accent
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = accent.copy(alpha = 0.5f)
        )
    )
}

@Composable
private fun CenteredState(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 48.dp),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
@Composable
private fun RepertoirePreview() {
    LynProjectTheme {
        RepertoireContent(
            uiState = RepertoireUiState(
                songs = listOf(
                    Song(1, "Autumn Leaves", "G minor", 3, SongStatus.READY, artist = "Joseph Kosma"),
                    Song(2, "Blackbird", "G major", 4, SongStatus.PRACTICING, artist = "The Beatles"),
                    Song(3, "Hallelujah", "C major", 2, SongStatus.LEARNING, artist = "Leonard Cohen")
                ),
                isLoading = false
            ),
            onFilterSelected = {}, onAddSong = {}, onEditSong = {}, onDeleteSong = {}, onSearchOnline = {}
        )
    }
}
