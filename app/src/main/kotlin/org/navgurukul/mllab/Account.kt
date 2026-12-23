package org.navgurukul.mllab

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Who is using the app. Login is with a Google account, asked for by the app's owner (see README, "Login").
 * Only the first name is kept, on the phone, to greet the learner. Nothing is sent to a server of ours.
 */
class Account(context: Context) {
    private val prefs = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    var name by mutableStateOf(prefs.getString("name", null))
        private set
    val signedIn get() = name != null

    /** False until a Google OAuth client id is put in gradle.properties (googleClientId). */
    val canSignIn = BuildConfig.GOOGLE_CLIENT_ID.isNotEmpty()

    /** Shows Google's account chooser. Returns a message for the learner if it did not work, or null. */
    suspend fun signIn(activity: Context): String? = try {
        val google = GetGoogleIdOption.Builder().setServerClientId(BuildConfig.GOOGLE_CLIENT_ID).setFilterByAuthorizedAccounts(false).build()
        val result = CredentialManager.create(activity).getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(google).build())
        val who = GoogleIdTokenCredential.createFrom(result.credential.data)
        save(who.givenName ?: who.displayName ?: "dost")
        null
    } catch (e: GetCredentialCancellationException) {
        null
    } catch (e: NoCredentialException) {
        "Is phone mein Google account nahi mila. Settings mein Google account jodo, phir dobara try karo."
    } catch (e: Exception) {
        "Login nahi ho paya. Internet check karke dobara try karo."
    }

    /** Only for a build with no client id, so the app can still be tested. */
    fun enterWithoutLogin() {
        if (!canSignIn) save("dost")
    }

    suspend fun signOut(context: Context) {
        if (canSignIn) runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
        prefs.edit().remove("name").apply()
        name = null
    }

    private fun save(value: String) {
        prefs.edit().putString("name", value).apply()
        name = value
    }
}
