package com.adam.storageorganizer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.R
import com.adam.storageorganizer.data.Game

@Composable
fun GamesTableScreen(
    items: List<Game>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onSelectGame: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {

        // Header row
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.name), Modifier.weight(2f), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.status), Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
        }
        HorizontalDivider()

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Failed to load games", color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Text(error, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRefresh) { Text(stringResource(R.string.try_again)) }
                }
            }

            items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.no_games_yet))
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.add_your_first_game))
                }
            }

            else -> LazyColumn {
                item {
                    HorizontalDivider()
                }
                items(items, key = { it.id }) { g ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelectGame(g.id) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(g.name, Modifier.weight(2f))
                        Text(statusToDisplay(g.status), Modifier.weight(1f))
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun statusToDisplay(status: String): String {
    return when (status) {
        "IN_STORAGE" -> stringResource(R.string.status_in_storage)
        "IN_USE" -> stringResource(R.string.status_in_use)
        else -> status
    }
}

