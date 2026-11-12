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

/** As [CvWatcherScheduleTest]: opening the app many times queues one look, not many. */
@RunWith(AndroidJUnit4::class)
class MorningWatcherScheduleTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @Test
    fun oneLookAtATime() {
        repeat(3) { MorningWatcher.schedule(context) }

        val manager = WorkManager.getInstance(context)
        val now = manager.getWorkInfosForUniqueWork(MorningWatcher.NOW).get()
        assertEquals(1, now.count { it.state == WorkInfo.State.ENQUEUED })
        assertEquals(1, manager.getWorkInfosForUniqueWork(MorningWatcher.PERIODIC).get().size)
    }

    @Test
    fun itsOwnNamesBesideTheCvWatcher() {
        assertEquals("morning-watcher", MorningWatcher.PERIODIC)
        assertEquals("morning-watcher-now", MorningWatcher.NOW)
    }
}
