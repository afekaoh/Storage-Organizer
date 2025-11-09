package com.adam.storageorganizer.utils.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adam.storageorganizer.core.SL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    val user: StateFlow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener {
            trySend(it.currentUser)
        }
        SL.auth.addAuthStateListener(listener)
        awaitClose { SL.auth.removeAuthStateListener(listener) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SL.auth.currentUser)

    fun signOut() = viewModelScope.launch { SL.auth.signOut() }
}
