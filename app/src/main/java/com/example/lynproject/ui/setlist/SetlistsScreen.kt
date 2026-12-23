package com.example.lynproject.ui.setlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lynproject.R
import com.example.lynproject.data.Setlist
import com.example.lynproject.data.SetlistWithCount
import com.example.lynproject.ui.components.AppCard
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.components.DeleteIconButton
import com.example.lynproject.ui.components.AppFab
import com.example.lynproject.ui.components.AppTopBar
import com.example.lynproject.ui.components.EmptyState
import com.example.lynproject.ui.components.IconTile
import com.example.lynproject.ui.components.LoadingState
import com.example.lynproject.ui.components.PrimaryButton
import com.example.lynproject.ui.components.appTextFieldColors
import com.example.lynproject.ui.theme.LynProjectTheme

@Composable
fun SetlistsScreen(
    onOpenSetlist: (Long) -> Unit,
    viewModel: SetlistsViewModel = viewModel(factory = SetlistsViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SetlistsContent(
        uiState = uiState,
        onCreateSetlist = viewModel::createSetlist,
        onOpenSetlist = onOpenSetlist,
        onDeleteSetlist = viewModel::deleteSetlist
    )
}

@Composable
fun SetlistsContent(
    uiState: SetlistsUiState,
    onCreateSetlist: (String) -> Unit,
    onOpenSetlist: (Long) -> Unit,
    onDeleteSetlist: (Setlist) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var setlistToDelete by remember { mutableStateOf<Setlist?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Setlists",
                subtitle = if (uiState.setlists.size == 1) "1 setlist" else "${uiState.setlists.size} setlists"
            )
        },
        floatingActionButton = {
            // The empty state has its own big button, so the floating one only shows once there are setlists
            if (uiState.setlists.isNotEmpty()) {
                AppFab(text = "New setlist", icon = R.drawable.ic_playlist_add, onClick = { showCreateDialog = true })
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

                uiState.setlists.isEmpty() -> EmptyState(
                    icon = R.drawable.ic_queue_music,
                    title = "No setlists yet",
                    message = "Create a setlist for your next performance and fill it with songs from your repertoire.",
                    modifier = Modifier.align(Alignment.Center),
                    action = {
                        PrimaryButton(
                            text = "Create setlist",
                            onClick = { showCreateDialog = true },
                            icon = R.drawable.ic_playlist_add
                        )
                    }
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.setlists, key = { it.setlist.id }) { item ->
                        SetlistCard(
                            item = item,
                            onClick = { onOpenSetlist(item.setlist.id) },
                            onDelete = { setlistToDelete = item.setlist }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateSetlistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                onCreateSetlist(name)
                showCreateDialog = false
            }
        )
    }

    setlistToDelete?.let { setlist ->
        AlertDialog(
            onDismissRequest = { setlistToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete setlist?") },
            text = { Text("\"${setlist.name}\" will be deleted. Your songs stay in the repertoire.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSetlist(setlist)
                    setlistToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { setlistToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SetlistCard(item: SetlistWithCount, onClick: () -> Unit, onDelete: () -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(R.drawable.ic_queue_music, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.setlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (item.songCount) {
                        0 -> "Empty · tap to add songs"
                        1 -> "1 song"
                        else -> "${item.songCount} songs"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DeleteIconButton(contentDescription = "Delete ${item.setlist.name}", onClick = onDelete)
        }
    }
}

@Composable
private fun CreateSetlistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = { AppIcon(R.drawable.ic_playlist_add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("New setlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                placeholder = { Text("e.g. Friday gig") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF100E18)
@Composable
private fun SetlistsPreview() {
    LynProjectTheme {
        SetlistsContent(
            uiState = SetlistsUiState(
                setlists = listOf(
                    SetlistWithCount(Setlist(1, "Friday gig"), 5),
                    SetlistWithCount(Setlist(2, "Wedding set"), 1)
                ),
                isLoading = false
            ),
            onCreateSetlist = {}, onOpenSetlist = {}, onDeleteSetlist = {}
        )
    }
}
