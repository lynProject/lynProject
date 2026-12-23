package com.example.lynproject.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lynproject.R
import com.example.lynproject.ui.components.AppIcon
import com.example.lynproject.ui.repertoire.RepertoireScreen
import com.example.lynproject.ui.repertoire.SongEditScreen
import com.example.lynproject.ui.repertoire.SongEditViewModel
import com.example.lynproject.ui.practice.PracticeLogScreen
import com.example.lynproject.ui.practice.PracticeLogViewModel
import com.example.lynproject.ui.practice.PracticeOverviewScreen
import com.example.lynproject.ui.search.SongSearchScreen
import com.example.lynproject.ui.setlist.SetlistDetailScreen
import com.example.lynproject.ui.setlist.SetlistDetailViewModel
import com.example.lynproject.ui.setlist.SetlistsScreen

/** All screen addresses ("routes") in one place. */
object Routes {
    const val REPERTOIRE = "repertoire"
    const val SETLISTS = "setlists"
    const val SONG_EDIT = "song_edit?${SongEditViewModel.SONG_ID_ARG}={${SongEditViewModel.SONG_ID_ARG}}"

    fun songEdit(songId: Long = SongEditViewModel.NEW_SONG_ID) =
        "song_edit?${SongEditViewModel.SONG_ID_ARG}=$songId"

    const val SONG_SEARCH = "song_search"

    const val PRACTICE = "practice"
    const val PRACTICE_LOG = "practice_log/{${PracticeLogViewModel.SONG_ID_ARG}}"

    fun practiceLog(songId: Long) = "practice_log/$songId"

    const val SETLIST_DETAIL = "setlist_detail/{${SetlistDetailViewModel.SETLIST_ID_ARG}}"

    fun setlistDetail(setlistId: Long) = "setlist_detail/$setlistId"
}

private data class BottomTab(val route: String, val label: String, @DrawableRes val icon: Int)

private val bottomTabs = listOf(
    BottomTab(Routes.REPERTOIRE, "Repertoire", R.drawable.ic_music_note), // Lyn
    BottomTab(Routes.SETLISTS, "Setlists", R.drawable.ic_queue_music),    // Rym
    BottomTab(Routes.PRACTICE, "Practice", R.drawable.ic_timer)           // Rym (final)
)

/**
 * The app shell: bottom bar with three tabs + the NavHost that swaps screens.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Each screen draws its own top bar, so the shell only reserves space for the bottom bar
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // Hide the bottom bar on the add/edit form
            if (currentRoute in bottomTabs.map { it.route }) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { AppIcon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.REPERTOIRE,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            // ---- Lyn: Repertoire feature ----
            composable(Routes.REPERTOIRE) {
                RepertoireScreen(
                    onAddSong = { navController.navigate(Routes.songEdit()) },
                    onEditSong = { id -> navController.navigate(Routes.songEdit(id)) },
                    onSearchOnline = { navController.navigate(Routes.SONG_SEARCH) }
                )
            }
            composable(
                route = Routes.SONG_EDIT,
                arguments = listOf(navArgument(SongEditViewModel.SONG_ID_ARG) {
                    type = NavType.LongType
                    defaultValue = SongEditViewModel.NEW_SONG_ID
                })
            ) {
                SongEditScreen(onBack = { navController.popBackStack() })
            }

            // ---- Lyn: online song search (final) ----
            composable(Routes.SONG_SEARCH) {
                SongSearchScreen(onBack = { navController.popBackStack() })
            }

            // ---- Rym: Setlist feature ----
            composable(Routes.SETLISTS) {
                SetlistsScreen(
                    onOpenSetlist = { id -> navController.navigate(Routes.setlistDetail(id)) }
                )
            }
            composable(
                route = Routes.SETLIST_DETAIL,
                arguments = listOf(navArgument(SetlistDetailViewModel.SETLIST_ID_ARG) {
                    type = NavType.LongType
                })
            ) {
                SetlistDetailScreen(onBack = { navController.popBackStack() })
            }

            // ---- Rym: practice log + reminder (final) ----
            composable(Routes.PRACTICE) {
                PracticeOverviewScreen(
                    onOpenSong = { id -> navController.navigate(Routes.practiceLog(id)) }
                )
            }
            composable(
                route = Routes.PRACTICE_LOG,
                arguments = listOf(navArgument(PracticeLogViewModel.SONG_ID_ARG) {
                    type = NavType.LongType
                })
            ) {
                PracticeLogScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
