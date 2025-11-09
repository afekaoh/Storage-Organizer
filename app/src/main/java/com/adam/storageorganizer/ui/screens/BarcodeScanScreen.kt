// BarcodeScanScreen.kt
package com.adam.storageorganizer.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.R
import com.adam.storageorganizer.ui.UiText
import com.adam.storageorganizer.ui.resolve
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@Composable
fun BarcodeScanScreen(
    onBarcodeDetected: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val ctx = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()

    var starting by remember { mutableStateOf(false) }   // prevent double starts
    var lastError by remember { mutableStateOf<String?>(null) }

    fun start() {
        if (starting) return
        starting = true
        lastError = null
        scope.launch {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128)
                .enableAutoZoom()
                .build()

            // No cast to Activity needed
            val scanner = GmsBarcodeScanning.getClient(ctx, options)

            when (val res = awaitScan(scanner.startScan())) {
                is ScanResult.Success -> {
                    onBarcodeDetected(res.value)
                    // usually you navigate away; if not, also set starting = false
                }

                is ScanResult.Canceled -> {
                    starting = false
                    onCancel()
                }

                is ScanResult.Failure -> {
                    val msg = res.message.resolve(ctx)   // <-- resolve UiText here
                    lastError = msg
                    snackbar?.showSnackbar(msg)
                    starting = false // allow retry
                }
            }
        }
    }

    // Auto-start on first composition
    LaunchedEffect(Unit) { start() }

    Scaffold(
        bottomBar = {
            BottomAppBar {
                Spacer(Modifier.weight(1f))
                if (!starting) {
                    OutlinedButton(onClick = { start() }, modifier = Modifier.padding(8.dp)) {
                        Text(stringResource(R.string.retry))
                    }
                }
                OutlinedButton(onClick = onCancel, modifier = Modifier.padding(8.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
            if (starting) Text(stringResource(R.string.open_code_scanner))
            else Text(lastError ?: stringResource(R.string.scanner_tap_retry))
        }
    }
}

private suspend fun awaitScan(task: Task<Barcode>): ScanResult =
    suspendCancellableCoroutine { cont ->
        task
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue?.trim()
                if (!raw.isNullOrEmpty()) {
                    cont.resume(ScanResult.Success(raw))
                } else {
                    cont.resume(
                        ScanResult.Failure(UiText.FromRes(R.string.scan_no_data))
                    )
                }
            }
            .addOnCanceledListener {
                cont.resume(ScanResult.Canceled)
            }
            .addOnFailureListener { e ->
                val uiMessage =
                    (e as? ApiException)?.statusCode?.let { codeToMessage(it) }
                        ?: e.localizedMessage?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.FromRes(R.string.scan_failed_generic)
                cont.resume(ScanResult.Failure(uiMessage))
            }
    }

private fun codeToMessage(code: Int): UiText = when (code) {
    CommonStatusCodes.CANCELED ->
        UiText.FromRes(R.string.scan_canceled)

    CommonStatusCodes.ERROR ->
        UiText.FromRes(R.string.scan_error)

    CommonStatusCodes.TIMEOUT ->
        UiText.FromRes(R.string.scan_timeout)

    CommonStatusCodes.API_NOT_CONNECTED,
    CommonStatusCodes.NETWORK_ERROR,
    CommonStatusCodes.SERVICE_VERSION_UPDATE_REQUIRED,
        ->
        UiText.FromRes(R.string.scan_not_ready)

    else ->
        UiText.FromRes(R.string.scan_failed_code, listOf(code))
}

private sealed class ScanResult {
    data class Success(val value: String) : ScanResult()
    data object Canceled : ScanResult()
    data class Failure(val message: UiText) : ScanResult()
}

