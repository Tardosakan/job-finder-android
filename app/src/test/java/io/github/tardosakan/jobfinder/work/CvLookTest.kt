package io.github.tardosakan.jobfinder.work

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.CvSeenStore
import io.github.tardosakan.jobfinder.data.FakeCvApi
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.SettingsRepository
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import retrofit2.Response

/** The CV and applied look: never twice at once, applied news without the CV answer. */
class CvLookTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val notices = FakeNotices()
    private val log = mutableListOf<String>()
    private val markedByEmail = SavedRowDto(
        decisionId = 7,
        postingId = 70,
        title = "Junior backend developer",
        meta = "Saved 13 Nov",
        score = 3,
        stage = "applied",
        applied = "Applied 14 Nov",
        url = "https://example.com/7",
        appliedBy = "email",
        company = "Minta Kft."
    )
    private val feedApi = FakeFeedApi(saved = SavedDto(listOf(markedByEmail)))
    private val cvApi = FakeCvApi(
        error = HttpException(Response.error<Unit>(500, "".toResponseBody()))
    )

    private fun TestScope.store(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { File(folder.root, "settings.preferences_pb") }
    )

    /** A look whose applied list was seen before (empty), so this is not the first look. */
    private suspend fun look(store: DataStore<Preferences>): CvLook {
        CvSeenStore(store).setAppliedSeen(emptySet())
        return CvLook(
            FeedRepository(feedApi),
            CvRepository(cvApi),
            CvSeenStore(store),
            SettingsRepository(store),
            notices
        ) { message, _ -> log += message }
    }

    @Test
    fun twoLooksAtOnceAnnounceOnce() = runTest {
        val look = look(store())
        val gate = CompletableDeferred<Unit>()
        feedApi.savedGate = gate
        val looks = listOf(launch { look.look() }, launch { look.look() })
        advanceUntilIdle()
        gate.complete(Unit)
        looks.joinAll() // the store writes on its own thread, outside the test clock
        assertEquals(1, notices.applied.size)
    }

    @Test
    fun appliedNewsWithoutTheCvAnswer() = runTest {
        look(store()).look()
        assertEquals(listOf(7L), notices.applied.map { it.decisionId })
        assertEquals(listOf("CV watcher was refused"), log)
    }

    @Test
    fun noPermissionKeepsTheNews() = runTest {
        val store = store()
        val look = look(store)
        notices.allowed = false
        look.look()
        assertEquals(0, notices.applied.size)
        assertEquals(emptySet<Long>(), CvSeenStore(store).appliedSeen())

        notices.allowed = true
        look.look()
        assertEquals(1, notices.applied.size)
    }

    @Test
    fun aFailedRememberPostsNothing() = runTest {
        val store = WriteFailingStore(store())
        CvSeenStore(store.also { it.failing = false }).setAppliedSeen(emptySet())
        store.failing = true
        val look = CvLook(
            FeedRepository(feedApi),
            CvRepository(cvApi),
            CvSeenStore(store),
            SettingsRepository(store),
            notices
        ) { message, _ -> log += message }
        look.look()
        assertEquals(0, notices.applied.size)
        assertEquals(listOf("CV watcher couldn't use its settings"), log)

        store.failing = false
        look.look()
        assertEquals(1, notices.applied.size)
    }

    @Test
    fun aStoreFailureIsNotAServerFailure() = runTest {
        CvLook(
            FeedRepository(feedApi),
            CvRepository(cvApi),
            CvSeenStore(BrokenStore),
            SettingsRepository(BrokenStore),
            notices
        ) { message, _ -> log += message }.look()
        assertEquals(listOf("CV watcher couldn't use its settings"), log)
    }
}
