package io.github.tardosakan.jobfinder.ui.apply

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FakeCvApi
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.ApplyKitDto
import io.github.tardosakan.jobfinder.data.network.KitFieldDto
import io.github.tardosakan.jobfinder.files.ApplyFiles
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.ui.feed.Problem
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Writes nothing: notes what Apply asked for, as "mail name" and "downloads name". */
private class FakeApplyFiles : ApplyFiles {
    val asked = mutableListOf<String>()
    var error: IOException? = null

    override suspend fun forMail(name: String, pdf: ByteArray): String {
        error?.let { throw it }
        asked += "mail $name"
        return "content://io.github.tardosakan.jobfinder.apply/apply/$name"
    }

    override suspend fun toDownloads(name: String, pdf: ByteArray) {
        error?.let { throw it }
        asked += "downloads $name"
    }
}

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class ApplyViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    // A made-up job, sent by email by default.
    private val kit = ApplyKitDto(
        decisionId = 11,
        route = "email",
        url = "https://example.com/apply/11",
        email = "hr@example.com",
        subject = "Rendszergazda – Minta Péter",
        body = "Tisztelt Hölgyem / Uram!",
        tailoredId = 5,
        pdfName = "CV_Minta.pdf",
        fields = listOf(KitFieldDto("name", "Name", "Minta Péter"))
    )
    private val api = FakeFeedApi().also { it.kit = kit }
    private val cvApi = FakeCvApi()
    private val files = FakeApplyFiles()
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): ApplyViewModel {
        val viewModel =
            ApplyViewModel(11, FeedRepository(api), CvRepository(cvApi), files) { _, e ->
                errors += e
            }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadsTheKit() = runTest(rule.dispatcher) {
        val state = loaded().uiState.value
        assertEquals(ApplyRoute.EMAIL, state.kit?.route)
        assertEquals("hr@example.com", state.kit?.email)
        assertNull(state.problem)
    }

    @Test
    fun noServerSaysSo() = runTest(rule.dispatcher) {
        val viewModel = ApplyViewModel(11, null, null, files)
        advanceUntilIdle()
        assertEquals(Problem.NoServer, viewModel.uiState.value.problem)
    }

    @Test
    fun aFailedLoadSaysSoAndTriesAgain() = runTest(rule.dispatcher) {
        api.kitError = IOException("Tailscale off")
        val viewModel = loaded()
        assertEquals(Problem.LoadFailed, viewModel.uiState.value.problem)

        api.kitError = null
        viewModel.refresh()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.problem)
        assertEquals(11L, viewModel.uiState.value.kit?.decisionId)
    }

    @Test
    fun aRouteTapSendsItAndShowsTheAnswer() = runTest(rule.dispatcher) {
        val viewModel = loaded()

        viewModel.setRoute(ApplyRoute.QUICK)
        advanceUntilIdle()

        assertEquals(listOf<String?>("quick"), api.routes)
        assertEquals(ApplyRoute.QUICK, viewModel.uiState.value.kit?.route)
        assertTrue(viewModel.uiState.value.kit!!.chosen)
        assertFalse(viewModel.uiState.value.busy)
    }

    @Test
    fun letTheAppPickSendsNull() = runTest(rule.dispatcher) {
        val viewModel = loaded()

        viewModel.setRoute(null)
        advanceUntilIdle()

        assertEquals(listOf<String?>(null), api.routes)
        assertFalse(viewModel.uiState.value.kit!!.chosen)
    }

    @Test
    fun aFailedRouteChangeKeepsTheRoute() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.kitError = IOException("lost")

        viewModel.setRoute(ApplyRoute.FORM)
        advanceUntilIdle()

        assertEquals(ApplyRoute.EMAIL, viewModel.uiState.value.kit?.route)
        assertEquals(ApplyNotice.RouteFailed, viewModel.uiState.value.notice)
    }

    @Test
    fun emailAttachesThePdfThenOpensTheMailApp() = runTest(rule.dispatcher) {
        val viewModel = loaded()

        viewModel.apply()
        advanceUntilIdle()

        assertEquals(listOf("mail CV_Minta.pdf"), files.asked)
        assertEquals(
            ApplyLaunch.Email(
                "hr@example.com",
                kit.subject,
                kit.body,
                "content://io.github.tardosakan.jobfinder.apply/apply/CV_Minta.pdf"
            ),
            viewModel.uiState.value.launch
        )
    }

    @Test
    fun quickSavesToDownloadsThenOpensThePage() = runTest(rule.dispatcher) {
        api.kit = kit.copy(route = "quick")
        val viewModel = loaded()

        viewModel.apply()
        advanceUntilIdle()

        assertEquals(listOf("downloads CV_Minta.pdf"), files.asked)
        assertEquals(ApplyLaunch.Browser(kit.url), viewModel.uiState.value.launch)
    }

    @Test
    fun formOpensThePageAndDownloadCvSaves() = runTest(rule.dispatcher) {
        api.kit = kit.copy(route = "form")
        val viewModel = loaded()

        viewModel.apply()
        assertEquals(ApplyLaunch.Browser(kit.url), viewModel.uiState.value.launch)
        assertTrue(files.asked.isEmpty()) // the form needs no PDF to open

        viewModel.launched()
        viewModel.downloadCv()
        advanceUntilIdle()
        assertEquals(listOf("downloads CV_Minta.pdf"), files.asked)
        assertEquals(ApplyNotice.Downloaded, viewModel.uiState.value.notice)
    }

    @Test
    fun noApprovedCvDoesNothing() = runTest(rule.dispatcher) {
        api.kit = kit.copy(body = "", tailoredId = null, pdfName = null)
        val viewModel = loaded()

        viewModel.apply()
        viewModel.downloadCv()
        advanceUntilIdle()

        assertTrue(files.asked.isEmpty())
        assertNull(viewModel.uiState.value.launch)
    }

    @Test
    fun aPdfThatCantBeFetchedOpensNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        cvApi.error = IOException("lost")

        viewModel.apply()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.launch)
        assertEquals(ApplyNotice.CvFailed, viewModel.uiState.value.notice)
        assertFalse(viewModel.uiState.value.busy)
    }

    @Test
    fun comingBackAfterALaunchAsksDidYouApply() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.resumed() // the screen's first resume: nothing opened yet
        assertFalse(viewModel.uiState.value.askApplied)

        viewModel.apply()
        advanceUntilIdle()
        viewModel.launched()
        assertNull(viewModel.uiState.value.launch)
        viewModel.resumed()

        assertTrue(viewModel.uiState.value.askApplied)
    }

    @Test
    fun notYetAsksNoMore() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.launched()
        viewModel.resumed()

        viewModel.notYet()
        viewModel.resumed()

        assertFalse(viewModel.uiState.value.askApplied)
        assertTrue(api.marked.isEmpty())
    }

    @Test
    fun noAppSaysSoAndAsksNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()

        viewModel.launchFailed()
        viewModel.resumed()

        assertEquals(ApplyNotice.NoApp, viewModel.uiState.value.notice)
        assertFalse(viewModel.uiState.value.askApplied)
    }

    @Test
    fun yesMarksAppliedAndIsDone() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.launched()
        viewModel.resumed()

        viewModel.markApplied()
        advanceUntilIdle()

        assertEquals(listOf(11L), api.marked)
        assertTrue(viewModel.uiState.value.done)
        assertFalse(viewModel.uiState.value.askApplied)
    }

    @Test
    fun aFailedMarkSaysSoAndStays() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.markError = IOException("lost")

        viewModel.markApplied()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.done)
        assertEquals(ApplyNotice.MarkFailed, viewModel.uiState.value.notice)
        assertEquals(1, errors.size)
    }
}
