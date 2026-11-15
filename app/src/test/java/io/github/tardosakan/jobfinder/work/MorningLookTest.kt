package io.github.tardosakan.jobfinder.work

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.MorningStore
import io.github.tardosakan.jobfinder.data.SettingsRepository
import io.github.tardosakan.jobfinder.data.network.NextRunDto
import io.github.tardosakan.jobfinder.data.network.RunDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The morning look: once a day, never twice at once, quiet while the app is open. */
class MorningLookTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 11, 14)
    private val fiveAfterEight = today.atTime(8, 5)
    private val notices = FakeNotices()
    private val log = mutableListOf<String>()
    private val api = FakeFeedApi(
        status = StatusDto(
            RunDto("ok", "Today 07:00", 12, started = "2026-11-14T07:00:12+01:00"),
            NextRunDto(false, "07:00")
        )
    )

    private fun TestScope.store(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { File(folder.root, "settings.preferences_pb") }
    )

    private fun look(
        store: DataStore<Preferences>,
        clock: () -> LocalDateTime = { fiveAfterEight }
    ) = MorningLook(
        FeedRepository(api),
        SettingsRepository(store),
        MorningStore(store),
        notices,
        { message, _ -> log += message },
        clock
    )

    @Test
    fun postsOnceAndRemembersTheDay() = runTest {
        val store = store()
        val look = look(store)
        look.look()
        assertEquals(1, notices.mornings)
        assertEquals(today, MorningStore(store).lastAnnounced())
        look.look()
        assertEquals(1, notices.mornings)
    }

    @Test
    fun twoLooksAtOncePostOnce() = runTest {
        val look = look(store())
        val gate = CompletableDeferred<Unit>()
        api.statusGate = gate
        val looks = listOf(launch { look.look() }, launch { look.look() })
        advanceUntilIdle()
        gate.complete(Unit)
        looks.joinAll() // the store writes on its own thread, outside the test clock
        assertEquals(1, notices.mornings)
    }

    @Test
    fun appOpenRemembersWithoutPosting() = runTest {
        val store = store()
        notices.inFront = true
        look(store).look()
        assertEquals(0, notices.mornings)
        assertEquals(today, MorningStore(store).lastAnnounced())
    }

    @Test
    fun noPermissionKeepsTheDay() = runTest {
        val store = store()
        val look = look(store)
        notices.allowed = false
        look.look()
        assertEquals(0, notices.mornings)
        assertNull(MorningStore(store).lastAnnounced())
        notices.allowed = true
        look.look()
        assertEquals(1, notices.mornings)
    }

    @Test
    fun aStoreFailureIsNotAServerFailure() = runTest {
        look(BrokenStore).look()
        assertEquals(listOf("Morning watcher couldn't use its settings"), log)
        assertEquals(0, notices.mornings)
    }

    @Test
    fun aFailedRememberPostsNothing() = runTest {
        val store = WriteFailingStore(store())
        val look = look(store)
        look.look()
        assertEquals(0, notices.mornings)
        assertEquals(listOf("Morning watcher couldn't use its settings"), log)

        store.failing = false
        look.look()
        assertEquals(1, notices.mornings)
    }

    @Test
    fun beforeEightAsksNothing() = runTest {
        look(store()) { today.atTime(7, 59) }.look()
        assertEquals(0, api.statusCalls)
    }
}

/** A settings file that can't be read or written. */
internal object BrokenStore : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow { throw IOException("disk") }

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences
    ): Preferences = throw IOException("disk")
}
