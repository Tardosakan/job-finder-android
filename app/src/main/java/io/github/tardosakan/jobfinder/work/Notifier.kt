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

/** The notification channel for CV news (Android shows its name in the app's settings). */
const val CV_CHANNEL = "cv"

/** Makes the CV channel; doing it again changes nothing. */
fun createCvChannel(context: Context) {
    val channel = NotificationChannel(
        CV_CHANNEL,
        context.getString(R.string.notify_channel),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/** Posts one notification per [news]; without the permission, nothing (the app still works). */
fun notify(context: Context, news: List<CvNews>) {
    val manager = NotificationManagerCompat.from(context)
    // Android 13+ asks the user; before it, notifications are on unless switched off.
    val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        manager.areNotificationsEnabled()
    }
    if (!allowed) return
    createCvChannel(context)
    for (item in news) {
        val (id, title, text, open, tailoredId) = when (item) {
            is CvNews.Ready -> Note(
                (item.tailoredId % Int.MAX_VALUE).toInt(),
                context.getString(R.string.notify_ready),
                item.title,
                OPEN_CHECK_CV,
                item.tailoredId
            )

            is CvNews.Failed -> Note(
                -(item.decisionId % Int.MAX_VALUE).toInt() - 1,
                context.getString(R.string.notify_failed, item.title),
                item.text.orEmpty(),
                OPEN_SAVED,
                -1
            )

            CvNews.MasterRead -> Note(
                0,
                context.getString(R.string.notify_master_read),
                "",
                OPEN_MASTER_CV,
                -1
            )

            is CvNews.MasterFailed ->
                Note(
                    0,
                    context.getString(R.string.notify_master_failed),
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
