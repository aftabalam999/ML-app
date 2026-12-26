package org.navgurukul.mllab

import android.content.Context

/** The Play version has no login: nobody can reach this. */
object GoogleLogin {
    suspend fun signIn(@Suppress("UNUSED_PARAMETER") activity: Context): Pair<String?, String?> = null to null
    suspend fun signOut(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
}
