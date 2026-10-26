package io.github.tardosakan.jobfinder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Swaps `Dispatchers.Main` (Android's UI thread, missing in JVM tests) for [dispatcher]
 * around each test, so `viewModelScope` runs there. Tests use `runTest(rule.dispatcher)`
 * and step the coroutines with `advanceUntilIdle()`.
 */
@OptIn(ExperimentalCoroutinesApi::class) // setMain, resetMain: still marked experimental
class MainDispatcherRule(val dispatcher: TestDispatcher = StandardTestDispatcher()) :
    TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}
