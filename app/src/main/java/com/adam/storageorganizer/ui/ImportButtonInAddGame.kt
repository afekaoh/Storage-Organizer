package com.adam.storageorganizer.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.viewmodels.ImportProgress
import com.adam.storageorganizer.viewmodels.ImportViewModel
import com.adam.storageorganizer.R

@Composable
fun ImportButtonInAddGame() {
    val vm: ImportViewModel = viewModel()
    val progress by vm.progress.collectAsState()
    val ctx = LocalContext.current
    val snackbar = LocalAppSnackbar.current

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            vm.enqueue(it)
        }
    }

    Column {
        OutlinedButton(
            onClick = { launcher.launch(arrayOf("text/csv")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.import_button_label))
        }

        when (val p = progress) {
            is ImportProgress.Running -> {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.importing_with_count, p.processed))
            }

            is ImportProgress.Finished -> {
                LaunchedEffect(p) {
                    val msg = if (p.success) {
                        ctx.resources.getQuantityString(R.plurals.import_success_count, p.imported, p.imported)
                    } else
                        ctx.resources.getQuantityString(R.plurals.import_failed_after_count, p.imported, p.imported)
                    snackbar?.showSnackbar(msg)
                }
            }

            else -> {}
        }
    }
}

