package com.wirelessalien.android.moviedb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.wirelessalien.android.moviedb.activity.MainActivity
import com.wirelessalien.android.moviedb.helper.ScheduledNotificationDatabaseHelper

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: return
        val episodeName = intent.getStringExtra("episodeName") ?: return
        val episodeNumber = intent.getStringExtra("episodeNumber") ?: return
        val notificationKey = intent.getStringExtra("notificationKey") ?: return
        val type = intent.getStringExtra("type") ?: return
        val notificationId = intent.getLongExtra("notificationId", 0).toInt()

        val notificationIntent: Intent
        if (type == "person_movie" || type == "person_tv") {
            notificationIntent = Intent(context, com.wirelessalien.android.moviedb.activity.DeepLinkActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                val pathPrefix = if (type == "person_movie") "movie" else "tv"
                data = android.net.Uri.parse("https://www.themoviedb.org/$pathPrefix/$episodeNumber") // episodeNumber holds mediaId for this type
            }
        } else {
            notificationIntent = Intent(context, MainActivity::class.java)
        }

        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (type == "episode") {
            context.getString(R.string.episode_airing_today, episodeNumber, episodeName)
        } else if (type == "person_movie" || type == "person_tv") {
            context.getString(R.string.notification_for_person_credit, title, episodeName) // title holds person name, episodeName holds movie/tv title
        } else {
            context.getString(R.string.movie_released_today, title)
        }

        val notification = NotificationCompat.Builder(context, "episode_reminders")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val notificationManager = NotificationManagerCompat.from(context)
        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            notificationManager.notify(notificationId, notification)
        }

        ScheduledNotificationDatabaseHelper(context).use { dbHelper ->
            dbHelper.deleteScheduledNotification(notificationKey)
        }
    }
}