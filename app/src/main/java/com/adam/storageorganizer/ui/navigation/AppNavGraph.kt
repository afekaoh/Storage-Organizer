package com.adam.storageorganizer.ui.navigation

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.R
import com.adam.storageorganizer.ui.screens.*
import com.adam.storageorganizer.viewmodels.AddGameViewModel
import com.adam.storageorganizer.viewmodels.GameDetailViewModel
import com.adam.storageorganizer.viewmodels.GamesViewModel
import com.adam.storageorganizer.viewmodels.SearchViewModel
import com.adam.storageorganizer.utils.auth.AuthViewModel

@Composable
fun AppNavGraph(
    nav: NavHostController,
    startDestination: String = Screen.MainMenu.route,
) {

    val authVM: AuthViewModel = viewModel()
    val user by authVM.user.collectAsState()

    NavHost(navController = nav, startDestination = startDestination) {

        composable(Screen.MainMenu.route) {
            MainMenuScreen(
                isSignedIn = user != null,
                displayName = user?.displayName,
                email = user?.email,
                onLogin = { nav.navigate(Screen.Login.route) },
                onSignOut = { authVM.signOut() },
                onGoGames = { nav.navigate(Screen.GamesTable.route) },
                onGoSearch = { nav.navigate(Screen.Search.route) },
                onGoAdd = { nav.navigate(Screen.AddGame.route) }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(onBack = { nav.popBackStack() })
        }

        composable(Screen.GamesTable.route) {
            val gamesVM: GamesViewModel = viewModel()
            val ui = gamesVM.state.collectAsState().value

            LaunchedEffect(Unit) { gamesVM.start() }

            GamesTableScreen(
                items = ui.items,
                loading = ui.loading,
                error = ui.error,
                onRefresh = { gamesVM.refresh() },
                onSelectGame = { id -> nav.navigate(Screen.Game.route(id)) }
            )
        }

        composable(Screen.Search.route) {
            val vm: SearchViewModel = viewModel()
            SearchScreen(
                vm = vm,
                onSelectGame = { id -> nav.navigate(Screen.Game.route(id)) },
                onScan = { nav.navigate("scan") },
                onBack = { nav.popBackStack() }
            )
        }

        composable("scan") {
            val vm: SearchViewModel = viewModel()
            val snackbar = LocalAppSnackbar.current
            val ctx = LocalContext.current

            // 1) One-shot state for scan result
            var scannedCode by rememberSaveable { mutableStateOf<String?>(null) }
            // 2) Guard that prevents multiple dispatches if the scanner tries again
            var handled by rememberSaveable { mutableStateOf(false) }

            // 3) React to a new code with a LaunchedEffect (suspend-safe)
            LaunchedEffect(scannedCode) {
                val code = scannedCode ?: return@LaunchedEffect
                if (handled) return@LaunchedEffect
                handled = true

                val game = vm.findByBarcode(code)
                if (game != null) {
                    // Navigate to Game and remove the scan screen from the stack
                    nav.navigate(Screen.Game.route(game.id)) {
                        popUpTo(Screen.Search.route) { inclusive = false }
                        launchSingleTop = true
                    }
                } else {
                    snackbar?.showSnackbar(ctx.getString(R.string.no_game_found_for, code))
                    nav.popBackStack() // back to Search
                }

                // consume the event so we won't re-run if we come back
                scannedCode = null
            }

            // 4) Screen: deliver the scanned result exactly once
            BarcodeScanScreen(
                onBarcodeDetected = { code ->
                    if (!handled) {
                        scannedCode = code // triggers LaunchedEffect
                    }
                },
                onCancel = {
                    nav.popBackStack()
                }
            )
        }

        composable(Screen.AddGame.route) {
            val vm: AddGameViewModel = viewModel()

            AddGameScreen(
                vm = vm,
                onSaved = { id -> nav.navigate(Screen.Game.route(id)) }
            )
        }

        composable(
            route = Screen.Game.route,
            arguments = listOf(navArgument(Screen.Game.ARG_GAME_ID) { type = NavType.StringType })
        ) {
            // VM will receive gameId via SavedStateHandle automatically
            val vm: GameDetailViewModel = viewModel()

            GameScreen(
                vm = vm,
                onBack = { nav.popBackStack() }
            )
        }
    }
}
