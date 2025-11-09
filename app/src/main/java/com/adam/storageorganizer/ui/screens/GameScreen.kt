package com.adam.storageorganizer.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.R
import com.adam.storageorganizer.viewmodels.GameDetailUiState
import com.adam.storageorganizer.viewmodels.GameDetailViewModel
import com.adam.storageorganizer.utils.*
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
    vm: GameDetailViewModel,
    onBack: () -> Unit,
) {
    val ui = vm.state.collectAsState().value
    val snackbar = LocalAppSnackbar.current

    LaunchedEffect(ui.error) {
        ui.error?.let { snackbar?.showSnackbar(it) }
    }

    when {
        ui.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        ui.game == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.game_not_found), color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            }
        }

        else -> GameContent(ui = ui, onSaveStatus = { vm.updateStatus(it) }, saving = ui.saving)
    }
}

@Composable
private fun GameContent(
    ui: GameDetailUiState,
    onSaveStatus: (String) -> Unit,
    saving: Boolean,
) {
    var status by remember(ui.game?.status) { mutableStateOf(ui.game?.status ?: "IN_STORAGE") }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = LocalAppSnackbar.current

    // Barcode preview state
    val barcodeValue = ui.game?.barcode.orEmpty()
    var barcodeKind by remember { mutableStateOf(BarcodeKind.QR) }
    val label = ui.game!!.name
    var barcodePng by remember(barcodeValue to label) { mutableStateOf<ByteArray?>(null) }

    // Load (or generate + cache) barcode preview once the game is available
    LaunchedEffect(barcodeValue, label) {
        if (barcodeValue.isNotBlank()) {
            val cached = getCachedLabeledBarcodePng(ctx, barcodeValue, label, barcodeKind)
            barcodePng = cached ?: run {
                val file = cacheLabeledBarcodePng(ctx, barcodeValue, label, barcodeKind)
                file.readBytes()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.game_details), style = MaterialTheme.typography.titleLarge)

        InfoRow(stringResource(R.string.name), ui.game?.name.orEmpty())
        InfoRow(stringResource(R.string.barcode), barcodeValue)

        Text(stringResource(R.string.status), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = status == "IN_STORAGE",
                onClick = { status = "IN_STORAGE" },
                label = { Text(stringResource(R.string.status_in_storage)) })
            FilterChip(
                selected = status == "IN_USE",
                onClick = { status = "IN_USE" },
                label = { Text(stringResource(R.string.status_in_use)) })
        }

        Button(
            enabled = !saving && status != ui.game?.status,
            onClick = { onSaveStatus(status) }
        ) {
            if (saving) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.saving))
                }
            } else {
                Text(stringResource(R.string.save_changes))
            }
        }

        HorizontalDivider(Modifier.padding(top = 8.dp))

        Text(stringResource(R.string.barcode), style = MaterialTheme.typography.titleMedium)
        if (barcodePng != null) {
            val bmp = remember(barcodePng) { BitmapFactory.decodeByteArray(barcodePng, 0, barcodePng!!.size) }
            bmp?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Barcode",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    scope.launch {
                        val fileName = labeledBarcodeFileName(barcodeValue, label, barcodeKind)
                        val uri = savePngToDownloads(ctx, fileName, barcodePng!!)
                        snackbar?.showSnackbar(
                            if (uri != null) ctx.getString(R.string.saved_to_downloads) else ctx.getString(R.string.failed_to_save_barcode)
                        )
                    }
                }) { Text(stringResource(R.string.save_to_phone)) }

                val nextKind by remember { derivedStateOf { if (barcodeKind == BarcodeKind.QR) BarcodeKind.CODE128 else BarcodeKind.QR } }

                OutlinedButton(onClick = {
                    val targetKind = nextKind
                    barcodeKind = targetKind

                    scope.launch {

                        val file = cacheLabeledBarcodePng(
                            context = ctx,
                            value = barcodeValue,
                            label = label,
                            kind = targetKind,
                        )
                        barcodePng = file.readBytes()
                        snackbar?.showSnackbar(ctx.getString(R.string.switched_to_preview, targetKind.name))
                    }
                }) { Text(stringResource(R.string.use_barcode_kind, nextKind.name)) }
            }
        } else {
            Text(stringResource(R.string.generating_barcode_preview))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(value, Modifier.weight(2f))
    }
}
