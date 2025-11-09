package com.adam.storageorganizer

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.adam.storageorganizer.ui.navigation.AppNavGraph
import com.adam.storageorganizer.ui.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backstack by nav.currentBackStackEntryAsState()
    val route = backstack?.destination?.route

    // Choose the string *id* first…
    val titleRes = when {
        route == Screen.MainMenu.route -> Screen.MainMenu.titleRes
        route == Screen.Login.route -> Screen.Login.titleRes
        route == Screen.GamesTable.route -> Screen.GamesTable.titleRes
        route == Screen.Search.route -> Screen.Search.titleRes
        route == Screen.AddGame.route -> Screen.AddGame.titleRes
        // destination.route is usually the pattern "game/{gameId}".
        // Also handles concrete routes if you ever read them.
        route?.let { it.startsWith("game/") || it == Screen.Game.route } == true ->
            Screen.Game.titleRes

        else -> R.string.app_name
    }

    // …then resolve the localized text here.
    val title = stringResource(titleRes)

    // Show back button on all but the main menu
    val canNavigateBack = route != null && route != Screen.MainMenu.route

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        if (canNavigateBack) {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        } else null
                    }
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            // Provide the snackbar host to children if you want (optional)
            CompositionLocalProvider(LocalAppSnackbar provides snackbarHostState) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.padding(innerPadding)
                ) {
                    AppNavGraph(nav = nav)
                }
            }
        }
    }
}

// Optional: expose snackbar to screens without threading callbacks everywhere
val LocalAppSnackbar = staticCompositionLocalOf<SnackbarHostState?> { null }
