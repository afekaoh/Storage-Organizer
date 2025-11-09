package com.adam.storageorganizer.ui.navigation

import androidx.annotation.StringRes
import com.adam.storageorganizer.R

sealed class Screen(val route: String, @StringRes val titleRes: Int) {
    data object MainMenu : Screen("main", R.string.app_name)
    data object Login : Screen("login", R.string.login)
    data object GamesTable : Screen("games", R.string.list_games_title)
    data object Search : Screen("search", R.string.search_scan)
    data object AddGame : Screen("add", R.string.add_games)
    data object Game : Screen("game/{gameId}", R.string.game_details) {
        fun route(gameId: String) = "game/$gameId"
        const val ARG_GAME_ID = "gameId"
    }
}
