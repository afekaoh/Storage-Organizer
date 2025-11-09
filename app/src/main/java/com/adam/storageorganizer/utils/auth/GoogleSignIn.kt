import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.adam.storageorganizer.R

@Composable
fun rememberGoogleIdStarter(
    onSuccess: (FirebaseUser) -> Unit,
    onError: (Throwable) -> Unit,
): (CoroutineScope) -> Unit {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val credManager = remember { CredentialManager.create(context) }

    val googleIdOption = remember {
        GetGoogleIdOption.Builder()
            .setServerClientId(context.getString(R.string.default_web_client_id))
            .setFilterByAuthorizedAccounts(false) // or true if you want only authorized
            .setAutoSelectEnabled(true)
            .build()
    }

    return { scope ->
        scope.launch {
            try {
                val request = GetCredentialRequest(listOf(googleIdOption))
                val response = credManager.getCredential(context, request)

                val cred = response.credential
                val idToken: String = when (cred) {
                    is CustomCredential -> {
                        // Must check the credential type string and then parse from its data Bundle
                        if (cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            val google = GoogleIdTokenCredential.createFrom(cred.data)
                            google.idToken ?: throw IllegalStateException("Missing idToken")
                        } else {
                            throw IllegalStateException("Unexpected credential type: ${cred.type}")
                        }
                    }

                    else -> throw IllegalStateException("Unsupported credential: ${cred::class.java.simpleName}")
                }

                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                val result = auth.signInWithCredential(firebaseCred).await()
                onSuccess(result.user ?: error("No Firebase user"))
            } catch (e: GetCredentialException) {
                onError(e) // includes user cancellation & provider errors
            } catch (e: Exception) {
                onError(e)
            }
        }
    }
}
