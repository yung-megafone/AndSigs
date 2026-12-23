package io.github.yungmegafone.opensophia.data

import android.content.Context
import io.github.yungmegafone.opensophia.classify.Classifier
import io.github.yungmegafone.opensophia.scan.ScanCoordinator

/** Tiny manual DI container, created once in [io.github.yungmegafone.opensophia.OpenSophiaApp]. */
class AppContainer(context: Context) {
    private val database = AppDatabase.get(context)
    val classifier = Classifier()
    val repository = Repository(database.watchDao(), database.observationDao())
    val scanCoordinator = ScanCoordinator(context.applicationContext, classifier)
}
