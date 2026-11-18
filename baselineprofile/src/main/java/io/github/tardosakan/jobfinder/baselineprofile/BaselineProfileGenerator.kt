package io.github.tardosakan.jobfinder.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The journey whose code goes into the baseline profile: open the app, let the Feed load,
 * open the top job, scroll its detail, go back. Only taps and scrolls inside the detail:
 * a swipe on the Feed would like or pass a real job.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun openTheFeedAndAJob() = rule.collect(
        packageName = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: "io.github.tardosakan.jobfinder",
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait()
        // The Feed asks the server over Tailscale: give it time to show the jobs.
        device.waitForIdle()
        Thread.sleep(LOAD_MS)
        // The top card (or the List's first row) sits in the middle of the screen.
        device.click(device.displayWidth / 2, device.displayHeight / 2)
        device.waitForIdle()
        Thread.sleep(SETTLE_MS)
        // Up and down inside the detail, then back to the Feed.
        val x = device.displayWidth / 2
        device.swipe(x, device.displayHeight * 3 / 4, x, device.displayHeight / 4, STEPS)
        device.swipe(x, device.displayHeight / 4, x, device.displayHeight * 3 / 4, STEPS)
        device.pressBack()
        device.waitForIdle()
    }

    private companion object {
        const val LOAD_MS = 5_000L
        const val SETTLE_MS = 1_500L
        const val STEPS = 20
    }
}
