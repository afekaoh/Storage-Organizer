package com.adam.storageorganizer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.R
import com.adam.storageorganizer.data.Game
import com.adam.storageorganizer.viewmodels.SearchViewModel

@Composable
fun SearchScreen(
    vm: SearchViewModel,
    onSelectGame: (String) -> Unit,
    onScan: () -> Unit,
    onBack: () -> Unit,
) {
    val ui = vm.state.collectAsState().value
    val snackbar = LocalAppSnackbar.current
    rememberCoroutineScope()

    LaunchedEffect(ui.error) { ui.error?.let { snackbar?.showSnackbar(it) } }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = ui.query,
            onValueChange = { vm.setQuery(it) }, // typing now auto-searches (debounced)
            label = { Text(stringResource(R.string.search_by_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { vm.search() }) { Text(stringResource(R.string.search)) }
            OutlinedButton(onClick = onScan) { Text(stringResource(R.string.scan_barcode)) }
        }

        HorizontalDivider()

        if (ui.loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (!ui.loading && ui.results.isEmpty() && ui.query.isNotBlank()) {
            Text(stringResource(R.string.no_results_for, ui.query))
        }

        LazyColumn {
            item {
                if (ui.results.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(stringResource(R.string.name), Modifier.weight(2f), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.status), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider()
                }
            }
            items(ui.results, key = { it.id }) { g ->
                SearchRow(g) { onSelectGame(g.id) }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun SearchRow(g: Game, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp)
    ) {
        Text(g.name, Modifier.weight(2f))
        Text(g.status, Modifier.weight(1f))
    }
}
