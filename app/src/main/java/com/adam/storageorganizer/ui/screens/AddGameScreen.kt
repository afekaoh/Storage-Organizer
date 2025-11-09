package com.adam.storageorganizer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.R
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.ui.ImportButtonInAddGame
import com.adam.storageorganizer.viewmodels.AddGameViewModel

@Composable
fun AddGameScreen(
    vm: AddGameViewModel,
    onSaved: (String) -> Unit,
) {
    val ui = vm.state.collectAsState().value
    val snackbar = LocalAppSnackbar.current

    var name by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("IN_STORAGE") }

    LaunchedEffect(ui.error) {
        ui.error?.let { snackbar?.showSnackbar(it) }
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.game_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Simple 2-option status picker
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = status == "IN_STORAGE",
                onClick = { status = "IN_STORAGE" },
                label = { Text(stringResource(R.string.status_in_storage)) }
            )
            FilterChip(
                selected = status == "IN_USE",
                onClick = { status = "IN_USE" },
                label = { Text(stringResource(R.string.status_in_use)) }
            )
        }

        Spacer(Modifier.height(8.dp))

        Button(
            enabled = name.isNotBlank() && !ui.saving,
            onClick = {
                vm.addGame(
                    name = name,
                    status = status,
                    onSuccess = { newId ->
                        onSaved(newId)
                    }
                )
            },
        ) {
            if (ui.saving) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.saving))
                }
            } else {
                Text(stringResource(R.string.add_games))
            }
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))

        Text(
            stringResource(R.string.bulk_actions_title),
            style = MaterialTheme.typography.titleMedium
        )
        ImportButtonInAddGame()
    }
}
