package com.adam.storageorganizer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.R

@Composable
fun MainMenuScreen(
    isSignedIn: Boolean,
    displayName: String?,
    email: String?,
    onLogin: () -> Unit,
    onSignOut: () -> Unit,
    onGoGames: () -> Unit,
    onGoSearch: () -> Unit,
    onGoAdd: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isSignedIn) {
            ElevatedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Signed in", style = MaterialTheme.typography.titleMedium)
                    Text(displayName?.ifBlank { null } ?: email.orEmpty())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onSignOut) { Text(stringResource(R.string.sign_out)) }
                    }
                }
            }
        } else {
            Button(onClick = onLogin) { Text(stringResource(R.string.login_google)) }
        }

        HorizontalDivider()

        Button(onClick = onGoGames) { Text(stringResource(R.string.list_games)) }
        Button(onClick = onGoSearch) { Text(stringResource(R.string.search_scan)) }
        Button(onClick = onGoAdd) { Text(stringResource(R.string.add_games)) }
    }
}