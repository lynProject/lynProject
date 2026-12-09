package com.example.lynproject.ui.search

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.data.OnlineSong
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
        onAdd = viewModel::addToRepertoire,
        onBack = onBack
    )
}

/** Stateless: only draws what it is given. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongSearchContent(
    query: String,
    uiState: SongSearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    onAdd: (OnlineSong) -> Unit,
    onBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus() // hides the keyboard so the results are visible
        onSearch()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search songs online") },
                navigationIcon = { TextButton(onClick = onBack) { Text("← Back") } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Song or artist") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = submit,
                    enabled = query.isNotBlank() && uiState.status !is SearchStatus.Loading
                ) { Text("Search") }
            }

            when (val status = uiState.status) {
                SearchStatus.Idle -> CenteredMessage(
                    "Search Apple's music catalog by song title or artist,\nthen add a song to your repertoire in one tap."
                )

                SearchStatus.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Searching…", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                is SearchStatus.Empty -> CenteredMessage(
                    "No songs found for \"${status.query}\".\nTry another title or artist."
                )

                is SearchStatus.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = status.message,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onRetry) { Text("Retry") }
                    }
                }

                is SearchStatus.Results -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.results, key = { it.song.id }) { item ->
                        SearchResultCard(item = item, onAdd = { onAdd(item.song) })
                    }
                    item {
                        Text(
                            text = "Results from the iTunes Search API",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(item: SearchResultItem, onAdd: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(item.song.artist, item.song.album).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.song.genre.isNotBlank()) {
                    Text(
                        text = item.song.genre,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (item.isInRepertoire) {
                Text(
                    text = "Added ✓",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            } else {
                FilledTonalButton(onClick = onAdd) { Text("Add") }
            }
        }
    }
}

@Composable
private fun CenteredMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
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
            onQueryChange = {}, onSearch = {}, onRetry = {}, onAdd = {}, onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SongSearchErrorPreview() {
    LynProjectTheme {
        SongSearchContent(
            query = "blackbird",
            uiState = SongSearchUiState(status = SearchStatus.Error("No internet connection. Check your connection and try again.")),
            onQueryChange = {}, onSearch = {}, onRetry = {}, onAdd = {}, onBack = {}
        )
    }
}
