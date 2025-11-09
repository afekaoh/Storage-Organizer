package com.adam.storageorganizer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adam.storageorganizer.LocalAppSnackbar
import com.adam.storageorganizer.ui.UiText
import com.adam.storageorganizer.ui.asString
import com.adam.storageorganizer.R
import com.adam.storageorganizer.ui.resolve
import kotlinx.coroutines.launch
import rememberGoogleIdStarter

@Composable
fun LoginScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()

    val startGoogleSignIn = rememberGoogleIdStarter(
        onSuccess = {
            scope.launch { snackbar?.showSnackbar(UiText.FromRes(R.string.login_signed_in).resolve(ctx)) }
            onBack()
        },
        onError = { e ->
            val ui = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?.let { UiText.FromRes(R.string.login_failed, listOf(it)) }
                ?: UiText.FromRes(R.string.login_failed_generic)
            scope.launch { snackbar?.showSnackbar(ui.resolve(ctx)) }
        }
    )

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Button(onClick = { startGoogleSignIn(scope) }) {
            Text(UiText.FromRes(R.string.login_continue_google).asString())
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack) {
            Text(UiText.FromRes(R.string.cancel).asString())
        }
    }
}


