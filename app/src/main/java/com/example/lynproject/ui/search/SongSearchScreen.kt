package com.example.lynproject.ui.search

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.OnlineSong
import com.example.lynproject.data.SongStatus
import com.example.lynproject.ui.components.statusDescription
import com.example.lynproject.ui.theme.statusColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import com.example.lynproject.ui.components.AppCard
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.EmptyState
import com.example.lynproject.ui.components.IconTile
import com.example.lynproject.ui.components.LoadingState
import com.example.lynproject.ui.components.PrimaryButton
import com.example.lynproject.ui.components.SearchField
import com.example.lynproject.ui.theme.LocalAppColors
import com.example.lynproject.ui.theme.LynProjectTheme

/** Stateful: gets the ViewModel and passes plain values + callbacks to [SongSearchContent]. */
@Composable
fun SongSearchScreen(
    onBack: () -> Unit,
    viewModel: SongSearchViewModel = viewModel(factory = SongSearchViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SongSearchContent(
        query = viewModel.query,
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::search,
        onRetry = viewModel::retry,
        onAdd = { song, status -> viewModel.addToRepertoire(song, status) },
        onBack = onBack
    )
}

/** Stateless: only draws what it is given. One layout per search state. */
@Composable
fun SongSearchContent(
    query: String,
    uiState: SongSearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    onAdd: (OnlineSong, SongStatus) -> Unit,
    onBack: () -> Unit
) {
    // The result the user tapped "Add" on; a small dialog then asks for its status
    var songToAdd by remember { mutableStateOf<OnlineSong?>(null) }
    val focusManager = LocalFocusManager.current
    val canSearch = query.isNotBlank() && uiState.status !is SearchStatus.Loading
    val submit = {
        focusManager.clearFocus() // hides the keyboard so the results are visible
        if (canSearch) onSearch()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Find songs online", subtitle = "iTunes music catalogue", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = "Song title or artist",
                    onSearch = submit,
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = submit,
                    enabled = canSearch,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContentColor = LocalAppColors.current.mutedText
                    )
                ) {
                    AppIcon(R.drawable.ic_search, contentDescription = "Search")
                }
            }

            // Fades smoothly between idle, loading, results, empty and error
            Crossfade(targetState = uiState.status, label = "searchState") { status ->
                when (status) {
                    SearchStatus.Idle -> CenteredState {
                        EmptyState(
                            icon = R.drawable.ic_album,
                            title = "Discover songs",
                            message = "Search by song title or artist, then add a result to your repertoire in one tap."
                        )
                    }

                    SearchStatus.Loading -> LoadingState(message = "Searching…")

                    is SearchStatus.Empty -> CenteredState {
                        EmptyState(
                            icon = R.drawable.ic_search,
                            title = "No songs found",
                            message = "Nothing matched \"${status.query}\". Check the spelling or try another title or artist."
                        )
                    }

                    is SearchStatus.Error -> CenteredState {
                        EmptyState(
                            icon = R.drawable.ic_warning,
                            iconTint = MaterialTheme.colorScheme.error,
                            title = "Couldn't load results",
                            message = status.message,
                            action = { PrimaryButton("Try again", onClick = onRetry, icon = R.drawable.ic_refresh) }
                        )
                    }

                    is SearchStatus.Results -> LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.results, key = { it.song.id }) { item ->
                            SearchResultCard(item = item, onAdd = { songToAdd = item.song })
                        }
                        item {
                            Text(
                                text = "Results from the iTunes Search API",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    songToAdd?.let { song ->
        ChooseStatusDialog(
            song = song,
            onChoose = { status ->
                onAdd(song, status)
                songToAdd = null
            },
            onDismiss = { songToAdd = null }
        )
    }
}

/** Asks where the new song goes: Learning, Practicing or Performance ready. One tap adds it. */
@Composable
private fun ChooseStatusDialog(
    song: OnlineSong,
    onChoose: (SongStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text("Add to repertoire")
                Text(
                    text = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Where are you with this song?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SongStatus.entries.forEach { status ->
                    val color = statusColor(status)
                    Surface(
                        onClick = { onChoose(status) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(status.label, style = MaterialTheme.typography.titleSmall, color = color)
                                Text(
                                    statusDescription(status),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SearchResultCard(item: SearchResultItem, onAdd: () -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Artwork placeholder (the app does not download cover images)
            IconTile(R.drawable.ic_album, size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(item.song.artist, item.song.album).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.song.genre.isNotBlank()) {
                    Text(
                        text = item.song.genre,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (item.isInRepertoire) {
                AddedBadge()
            } else {
                FilledTonalButton(
                    onClick = onAdd,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    AppIcon(R.drawable.ic_add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }
}

/** Shown instead of the Add button once the song is in the repertoire. */
@Composable
private fun AddedBadge() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
        contentColor = MaterialTheme.colorScheme.tertiary
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(R.drawable.ic_check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Added", style = MaterialTheme.typography.labelLarge)
        }
    }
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
private fun SongSearchResultsPreview() {
    LynProjectTheme {
        SongSearchContent(
            query = "blackbird",
            uiState = SongSearchUiState(
                status = SearchStatus.Results(emptyList()),
                results = listOf(
                    SearchResultItem(OnlineSong(1, "Blackbird", "The Beatles", "The Beatles (White Album)", "Rock"), true),
                    SearchResultItem(OnlineSong(2, "Blackbird", "Alter Bridge", "Blackbird", "Rock"), false)
                )
            ),
            onQueryChange = {}, onSearch = {}, onRetry = {}, onAdd = { _, _ -> }, onBack = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
@Composable
private fun SongSearchErrorPreview() {
    LynProjectTheme {
        SongSearchContent(
            query = "blackbird",
            uiState = SongSearchUiState(status = SearchStatus.Error("No internet connection. Check your connection and try again.")),
            onQueryChange = {}, onSearch = {}, onRetry = {}, onAdd = { _, _ -> }, onBack = {}
        )
    }
}
