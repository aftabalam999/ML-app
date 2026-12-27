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
    var name by mutableStateOf(prefs.getString("name", null) ?: if (NEEDED) null else "dost")
        private set
    val signedIn get() = name != null

    /** Shows Google's account chooser. Returns a message for the learner if it did not work, or null. */
    suspend fun signIn(activity: Context): String? {
        val (who, problem) = GoogleLogin.signIn(activity)
        who?.let(::save)
        return problem
    }

    suspend fun signOut(context: Context) {
        GoogleLogin.signOut(context)
        prefs.edit().remove("name").apply()
        name = null
    }

    private fun save(value: String) {
        prefs.edit().putString("name", value).apply()
        name = value
    }

    companion object {
        /**
         * Whether the app opens with a login: only once a Google OAuth client id is in gradle.properties (googleClientId),
         * and never in the Play version. A login page that cannot work is worse than none.
         */
        val NEEDED = BuildConfig.LOGIN && BuildConfig.GOOGLE_CLIENT_ID.isNotEmpty()
    }
}
