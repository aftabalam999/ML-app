package org.navgurukul.mllab

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Who is using the app. Login is with a Google account, asked for by the app's owner (see README, "Login").
 * Only the first name is kept, on the phone, to greet the learner. Nothing is sent to a server of ours.
 */
class Account(context: Context) {
    private val prefs = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    /** Without a login everyone is simply a friend. */
    var name by mutableStateOf(prefs.getString("name", null) ?: if (BuildConfig.LOGIN) null else "dost")
        private set
    val signedIn get() = name != null

    /** False until a Google OAuth client id is put in gradle.properties (googleClientId). */
    val canSignIn = BuildConfig.GOOGLE_CLIENT_ID.isNotEmpty()

    /** Shows Google's account chooser. Returns a message for the learner if it did not work, or null. */
    suspend fun signIn(activity: Context): String? {
        val (who, problem) = GoogleLogin.signIn(activity)
        who?.let(::save)
        return problem
    }

    /** Only for a build with no client id, so the app can still be tested. */
    fun enterWithoutLogin() {
        if (!canSignIn) save("dost")
    }

    suspend fun signOut(context: Context) {
        if (canSignIn) GoogleLogin.signOut(context)
        prefs.edit().remove("name").apply()
        name = null
    }

    private fun save(value: String) {
        prefs.edit().putString("name", value).apply()
        name = value
    }
}
