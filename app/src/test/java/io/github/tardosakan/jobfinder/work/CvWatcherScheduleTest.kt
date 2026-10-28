package io.github.tardosakan.jobfinder.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Opening the app many times (offline, or turning the phone) queues one look, not many. */
@RunWith(AndroidJUnit4::class)
class CvWatcherScheduleTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @Test
    fun oneLookAtATime() {
        repeat(3) { CvWatcher.schedule(context) }

        val manager = WorkManager.getInstance(context)
        val now = manager.getWorkInfosForUniqueWork(CvWatcher.NOW).get()
        val waiting = now.filter { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(1, waiting.size)
        assertEquals(1, manager.getWorkInfosForUniqueWork(CvWatcher.PERIODIC).get().size)
    }
}
