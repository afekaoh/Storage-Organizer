// ui/UiText.kt
package com.adam.storageorganizer.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

sealed interface UiText {
    data class FromRes(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText
    data class Dynamic(val value: String) : UiText
}

// Use this in coroutines / non-composable places
fun UiText.resolve(context: Context): String = when (this) {
    is UiText.FromRes -> context.getString(resId, *args.toTypedArray())
    is UiText.Dynamic  -> value
}

// Keep the composable helper for places where you are in composition
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.FromRes -> stringResource(resId, *args.toTypedArray())
    is UiText.Dynamic  -> value
}
