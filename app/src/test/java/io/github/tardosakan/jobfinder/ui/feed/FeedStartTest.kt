package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * On the phone `viewModelScope` starts the first load at once, inside the constructor
 * (`Dispatchers.Main.immediate`); an unconfined dispatcher does the same here.
 */
@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher: still marked experimental
class FeedStartTest {
    @get:Rule
    val rule = MainDispatcherRule(UnconfinedTestDispatcher())

    @Test
    fun theFirstLoadRunsInsideTheConstructor() {
        val jobs = listOf(Job(12, "Rendszergazda", "", 3, null))
        val api = FakeFeedApi(feedOf(jobs))

        val viewModel = FeedViewModel(FeedRepository(api))

        assertEquals(FeedUiState.Ready(jobs), viewModel.uiState.value)
        assertEquals(listOf("score"), api.sorts)
    }
}
