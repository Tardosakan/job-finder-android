package io.github.tardosakan.jobfinder.ui.detail

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.toJobDetail
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class JobDetailViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val detail =
        JobDetailDto(
            postingId = 12,
            title = "Rendszergazda",
            company = "Minta Kft.",
            score = 3,
            scoreLabel = "Match score",
            facts = emptyList(),
            salary = listOf("Salary not posted"),
            keyTasks = emptyList(),
            requirements = emptyList(),
            reasons = emptyList(),
            url = "https://example.com/ad/12",
            site = "example.com"
        )
    private val api = FakeFeedApi(detail = detail)
    private val errors = mutableListOf<Exception>()
    private val messages = mutableListOf<String>()

    private fun viewModel() = JobDetailViewModel(12, FeedRepository(api)) { message, e ->
        messages += message
        errors += e
    }

    @Test
    fun loadsTheJobById() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        assertEquals(JobDetailUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(JobDetailUiState.Ready(detail.toJobDetail()), viewModel.uiState.value)
        assertEquals(listOf(12L), api.jobIds)
    }

    @Test
    fun aMissingJobIsGone() = runTest(rule.dispatcher) {
        api.error = HttpException(Response.error<JobDetailDto>(404, "".toResponseBody()))
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(JobDetailUiState.Error(DetailProblem.Gone), viewModel.uiState.value)
        assertEquals(emptyList<Exception>(), errors) // a gone job is no fault
    }

    @Test
    fun aFailedLoadIsAnErrorAndLogged() = runTest(rule.dispatcher) {
        val failure = IOException("no route to host")
        api.error = failure
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(JobDetailUiState.Error(DetailProblem.LoadFailed), viewModel.uiState.value)
        assertEquals(listOf<Exception>(failure), errors)
        assertEquals(listOf("Couldn't load job 12"), messages)
    }

    @Test
    fun retryLoadsAgain() = runTest(rule.dispatcher) {
        api.error = IOException("no route to host")
        val viewModel = viewModel()
        advanceUntilIdle()
        api.error = null
        viewModel.retry()
        assertEquals(JobDetailUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(JobDetailUiState.Ready(detail.toJobDetail()), viewModel.uiState.value)
    }

    @Test
    fun retryWhileLoadingIsIgnored() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(listOf(12L), api.jobIds)
    }

    @Test
    fun noServerIsLoadFailed() = runTest(rule.dispatcher) {
        val viewModel = JobDetailViewModel(12, null)
        advanceUntilIdle()
        assertEquals(JobDetailUiState.Error(DetailProblem.LoadFailed), viewModel.uiState.value)
    }

    @Test
    fun aJobSeenBeforeShowsAtOnce() = runTest(rule.dispatcher) {
        val repository = FeedRepository(api)
        JobDetailViewModel(12, repository)
        advanceUntilIdle()
        val again = JobDetailViewModel(12, repository)
        assertEquals(JobDetailUiState.Ready(detail.toJobDetail()), again.uiState.value)
        api.detail = detail.copy(title = "Rendszergazda (új)")
        advanceUntilIdle()
        assertEquals(
            JobDetailUiState.Ready(detail.copy(title = "Rendszergazda (új)").toJobDetail()),
            again.uiState.value
        )
        // Another job isn't kept: it loads.
        assertEquals(JobDetailUiState.Loading, JobDetailViewModel(13, repository).uiState.value)
    }

    @Test
    fun aFailedQuietLoadKeepsTheJobSeen() = runTest(rule.dispatcher) {
        val repository = FeedRepository(api)
        JobDetailViewModel(12, repository)
        advanceUntilIdle()
        api.error = IOException("no route to host")
        val again = JobDetailViewModel(12, repository)
        advanceUntilIdle()
        assertEquals(JobDetailUiState.Ready(detail.toJobDetail()), again.uiState.value)
    }
}
