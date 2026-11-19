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
import io.github.tardosakan.jobfinder.data.network.SavedCvDto
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import io.github.tardosakan.jobfinder.data.sampleView
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    private val t0 = LocalDateTime.of(2026, 11, 1, 9, 0)
    private var now = t0

    /** A look whose applied list was seen before (empty), so this is not the first look. */
    private suspend fun look(store: DataStore<Preferences>): CvLook {
        CvSeenStore(store).setAppliedSeen(emptySet())
        return CvLook(
            FeedRepository(feedApi),
            CvRepository(cvApi),
            CvSeenStore(store),
            SettingsRepository(store),
            notices,
            { message, _ -> log += message },
            { now }
        )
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
    fun aLongBlockCatchesUpQuietly() = runTest {
        val store = store()
        val look = look(store)
        notices.allowed = false
        look.look()
        notices.allowed = true
        now = t0.plusHours(25)
        look.look()
        assertEquals(0, notices.applied.size)
        assertEquals(setOf(7L), CvSeenStore(store).appliedSeen())
        assertNull(CvSeenStore(store).blockedSince())

        look.look()
        assertEquals(0, notices.applied.size)
    }

    @Test
    fun aLongBlockLeavesNoOldCvNews() = runTest {
        val store = store()
        val look = look(store)
        CvSeenStore(store).setSeen(mapOf("looked" to "1", "t:8" to "MAKING"))
        feedApi.saved = SavedDto(
            listOf(
                markedByEmail.copy(
                    decisionId = 8,
                    stage = "open",
                    applied = null,
                    appliedBy = null,
                    cv = SavedCvDto(stage = "draft", tailoredId = 80)
                )
            )
        )
        cvApi.error = null
        cvApi.view = sampleView()
        notices.allowed = false
        look.look()
        notices.allowed = true
        now = t0.plusHours(25)
        look.look()
        assertEquals(0, notices.cv.size)
    }

    @Test
    fun aCatchUpWithTheCvDownThenAnswerLeavesNoGapNews() = runTest {
        val store = store()
        val look = look(store)
        CvSeenStore(store).setSeen(mapOf("looked" to "1", "t:8" to "MAKING"))
        feedApi.saved = SavedDto(
            listOf(
                markedByEmail.copy(
                    decisionId = 8,
                    stage = "open",
                    applied = null,
                    appliedBy = null,
                    cv = SavedCvDto(stage = "draft", tailoredId = 80)
                )
            )
        )
        notices.allowed = false
        look.look()
        notices.allowed = true
        now = t0.plusHours(25)
        look.look() // the catch-up: /api/cv down (cvApi starts with an error)
        cvApi.error = null
        cvApi.view = sampleView()
        now = t0.plusHours(26)
        look.look() // the CV answers with the change made during the gap
        assertEquals(0, notices.cv.size)
    }

    @Test
    fun aShortBlockStillAnnounces() = runTest {
        val look = look(store())
        notices.allowed = false
        look.look()
        notices.allowed = true
        now = t0.plusHours(2)
        look.look()
        assertEquals(1, notices.applied.size)
    }

    @Test
    fun aShortBlockThenAnOutageStillAnnounces() = runTest {
        val look = look(store())
        notices.allowed = false
        look.look()
        notices.allowed = true
        now = t0.plusMinutes(10)
        feedApi.error = IOException("no route to host")
        look.look()
        feedApi.error = null
        now = t0.plusHours(25)
        look.look()
        assertEquals(1, notices.applied.size)
    }

    @Test
    fun theBlockCountsFromItsFirstLook() = runTest {
        val look = look(store())
        notices.allowed = false
        look.look()
        now = t0.plusHours(20)
        look.look()
        notices.allowed = true
        now = t0.plusHours(25)
        look.look()
        assertEquals(0, notices.applied.size)
    }

    @Test
    fun aFailedCatchUpStaysQuiet() = runTest {
        val store = store()
        val look = look(store)
        notices.allowed = false
        look.look()
        notices.allowed = true
        now = t0.plusHours(25)
        feedApi.error = IOException("no route to host")
        look.look()
        assertEquals(0, notices.applied.size)
        assertEquals(t0, CvSeenStore(store).blockedSince())

        feedApi.error = null
        now = t0.plusHours(26)
        look.look()
        assertEquals(0, notices.applied.size)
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
