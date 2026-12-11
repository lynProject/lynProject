package com.example.lynproject.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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

private data class BottomTab(val route: String, val label: String, val icon: String)

private val bottomTabs = listOf(
    BottomTab(Routes.REPERTOIRE, "Repertoire", "🎵"),  // Lyn
    BottomTab(Routes.SETLISTS, "Setlists", "📋"),      // Rym
    BottomTab(Routes.PRACTICE, "Practice", "⏱")        // Rym (final)
)

/**
 * The app shell: bottom bar with two tabs + the NavHost that swaps screens.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        // Each screen draws its own top bar, so the shell only reserves space for the bottom bar
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // Hide the bottom bar on the add/edit form
            if (currentRoute in bottomTabs.map { it.route }) {
                NavigationBar {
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
                            icon = { Text(tab.icon) },
                            label = { Text(tab.label) }
                        )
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
