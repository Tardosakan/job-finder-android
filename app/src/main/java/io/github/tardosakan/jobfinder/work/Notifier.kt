package io.github.tardosakan.jobfinder.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.tardosakan.jobfinder.MainActivity
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.ui.me.inAppLanguage

/** The notification channel for CV news (Android shows its name in the app's settings). */
const val CV_CHANNEL = "cv"

/** Makes the CV channel; doing it again changes nothing. */
fun createCvChannel(context: Context) {
    val localized = context.inAppLanguage()
    val channel = NotificationChannel(
        CV_CHANNEL,
        localized.getString(R.string.notify_channel),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/** The channel for the morning notification: its own, so Android's settings turn it off alone. */
const val MORNING_CHANNEL = "morning"

/** The morning notification's tag: with it, its id 0 never meets a CV notification's. */
private const val MORNING_TAG = "morning"

/** Makes the morning channel; doing it again changes nothing. */
fun createMorningChannel(context: Context) {
    val localized = context.inAppLanguage()
    val channel = NotificationChannel(
        MORNING_CHANNEL,
        localized.getString(R.string.notify_morning_channel),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/** The channel for "Marked applied": its own, so Android's settings turn it off alone. */
const val APPLIED_CHANNEL = "applied"

/** The applied notifications' tag: with it, their decision ids never meet a CV notification's. */
private const val APPLIED_TAG = "applied"

/** Every applied tap opens Saved, so they share one request code, clear of the others. */
private const val APPLIED_REQUEST = Int.MIN_VALUE + 1

/** Makes the applied channel; doing it again changes nothing. */
fun createAppliedChannel(context: Context) {
    val localized = context.inAppLanguage()
    val channel = NotificationChannel(
        APPLIED_CHANNEL,
        localized.getString(R.string.notify_applied_channel),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/**
 * Posts "Marked applied" / "<title> at <company>" for each of [jobs] (just the title when the
 * company is unknown); a tap opens Saved. One per job (its decision id). Without the
 * permission, nothing (the app still works).
 */
fun notifyApplied(context: Context, jobs: List<SavedJob>) {
    val localized = context.inAppLanguage()
    if (jobs.isEmpty() || !allowed(context)) return
    createAppliedChannel(context)
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(EXTRA_OPEN, OPEN_SAVED)
    val tap = PendingIntent.getActivity(
        context,
        APPLIED_REQUEST,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    for (job in jobs) {
        val company = job.company
        val text = if (company == null) {
            job.title
        } else {
            localized.getString(R.string.notify_applied_text, job.title, company)
        }
        val notification = NotificationCompat.Builder(context, APPLIED_CHANNEL)
            .setSmallIcon(R.drawable.ic_check_circle)
            .setContentTitle(localized.getString(R.string.notify_applied_title))
            .setContentText(text)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context)
                .notify(APPLIED_TAG, (job.decisionId % Int.MAX_VALUE).toInt(), notification)
        } catch (_: SecurityException) {
            return // the permission was taken back meanwhile
        }
    }
}

/** Android 13+ asks the user; before it, notifications are on unless switched off. */
internal fun allowed(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

/**
 * Posts "New jobs are in"; a tap opens the Feed. A newer one replaces the older (one tag and
 * id). Without the permission, nothing (the app still works).
 */
fun notifyMorning(context: Context) {
    val localized = context.inAppLanguage()
    if (!allowed(context)) return
    createMorningChannel(context)
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(EXTRA_OPEN, OPEN_FEED)
    val tap = PendingIntent.getActivity(
        context,
        MORNING_REQUEST,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val notification = NotificationCompat.Builder(context, MORNING_CHANNEL)
        .setSmallIcon(R.drawable.ic_cards)
        .setContentTitle(localized.getString(R.string.notify_morning_title))
        .setContentText(localized.getString(R.string.notify_morning_text))
        .setContentIntent(tap)
        .setAutoCancel(true)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(MORNING_TAG, 0, notification)
    } catch (_: SecurityException) {
        // the permission was taken back meanwhile
    }
}

/**
 * The morning tap's PendingIntent request code. The CV ones use the notification id
 * (tailored ids, minus decision ids, 0), so this one stays clear of them.
 */
private const val MORNING_REQUEST = Int.MIN_VALUE

/** Posts one notification per [news]; without the permission, nothing (the app still works). */
fun notify(context: Context, news: List<CvNews>) {
    val localized = context.inAppLanguage()
    val manager = NotificationManagerCompat.from(context)
    if (!allowed(context)) return
    createCvChannel(context)
    for (item in news) {
        val (id, title, text, open, tailoredId) = when (item) {
            is CvNews.Ready -> Note(
                (item.tailoredId % Int.MAX_VALUE).toInt(),
                localized.getString(R.string.notify_ready),
                item.title,
                OPEN_CHECK_CV,
                item.tailoredId
            )

            is CvNews.Failed -> Note(
                -(item.decisionId % Int.MAX_VALUE).toInt() - 1,
                localized.getString(R.string.notify_failed, item.title),
                item.text.orEmpty(),
                OPEN_SAVED,
                -1
            )

            CvNews.MasterRead -> Note(
                0,
                localized.getString(R.string.notify_master_read),
                "",
                OPEN_MASTER_CV,
                -1
            )

            is CvNews.MasterFailed ->
                Note(
                    0,
                    localized.getString(R.string.notify_master_failed),
                    item.text,
                    OPEN_MASTER_CV,
                    -1
                )
        }
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN, open)
            .putExtra(EXTRA_TAILORED_ID, tailoredId)
        val tap = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CV_CHANNEL)
            .setSmallIcon(R.drawable.ic_cv_ready)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            return // the permission was taken back meanwhile
        }
    }
}

/** One notification's parts: its id (one per CV, so a newer one replaces it), words and tap. */
private data class Note(
    val id: Int,
    val title: String,
    val text: String,
    val open: String,
    val tailoredId: Long
)
