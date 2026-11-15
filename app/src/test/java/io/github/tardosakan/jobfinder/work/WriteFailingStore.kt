package io.github.tardosakan.jobfinder.work

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow

/** A settings file that reads as [real] but can't be written while [failing]. */
internal class WriteFailingStore(private val real: DataStore<Preferences>) :
    DataStore<Preferences> {
    var failing = true

    override val data: Flow<Preferences> = real.data

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences
    ): Preferences = if (failing) throw IOException("disk") else real.updateData(transform)
}
