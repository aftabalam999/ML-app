package org.navgurukul.mllab

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Google's account chooser. The Play version has no login, and its own empty copy of this. */
object GoogleLogin {
    /** The learner's name, or a message for them, or neither if they closed the chooser. */
    suspend fun signIn(activity: Context): Pair<String?, String?> = try {
        val google = GetGoogleIdOption.Builder().setServerClientId(BuildConfig.GOOGLE_CLIENT_ID).setFilterByAuthorizedAccounts(false).build()
        val result = CredentialManager.create(activity).getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(google).build())
        val who = GoogleIdTokenCredential.createFrom(result.credential.data)
        (who.givenName ?: who.displayName ?: "dost") to null
    } catch (e: GetCredentialCancellationException) {
        null to null
    } catch (e: NoCredentialException) {
        null to "Is phone mein Google account nahi mila. Settings mein Google account jodo, phir dobara try karo."
    } catch (e: Exception) {
        null to "Login nahi ho paya. Internet check karke dobara try karo."
    }

    suspend fun signOut(context: Context) {
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
