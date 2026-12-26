package org.navgurukul.mllab

import androidx.lifecycle.ViewModelProvider
import org.junit.rules.ExternalResource
import java.lang.reflect.Modifier

/**
 * A screen test starts with an empty app. Robolectric gives every test a new one, but androidx keeps the first Application
 * it sees for all later view models, with what that test saved. Forget it before the screen opens: use with order = 0.
 */
class NewLearner : ExternalResource() {
    override fun before() {
        val factory = ViewModelProvider.AndroidViewModelFactory::class.java
        factory.declaredFields.single { Modifier.isStatic(it.modifiers) && it.type == factory }.apply { isAccessible = true }.set(null, null)
    }
}
