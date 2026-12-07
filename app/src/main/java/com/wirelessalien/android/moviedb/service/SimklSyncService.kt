/*
 *     This file is part of "ShowCase" formerly Movie DB. <https://github.com/WirelessAlien/MovieDB>
 *     forked from <https://notabug.org/nvb/MovieDB>
 *
 *     Copyright (C) 2024  WirelessAlien <https://github.com/WirelessAlien>
 *
 *     ShowCase is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     ShowCase is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with "ShowCase".  If not, see <https://www.gnu.org/licenses/>.
 */

package com.wirelessalien.android.moviedb.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.simkl.GetSimklSyncData
import com.wirelessalien.android.moviedb.tmdb.GetTmdbDetails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SimklSyncService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO)
    private val activeSyncCount = java.util.concurrent.atomic.AtomicInteger(0)
    private var getSimklSyncData: GetSimklSyncData? = null

    companion object {
        const val CHANNEL_ID = "SimklSyncServiceChannel"
        const val NOTIFICATION_ID = 5
        const val ACTION_START_SERVICE = "START_SERVICE"
        const val ACTION_STOP_SERVICE = "STOP_SERVICE"
        const val EXTRA_ACCESS_TOKEN = "access_token"
        const val EXTRA_CLIENT_ID = "client_id"
        const val EXTRA_TMDB_API_KEY = "tmdb_api_key"
        const val EXTRA_FORCE_FULL_SYNC = "force_full_sync"
        const val ACTION_SERVICE_COMPLETED = "com.wirelessalien.android.moviedb.SIMKL_SERVICE_COMPLETED"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SERVICE -> {
                val accessToken = intent.getStringExtra(EXTRA_ACCESS_TOKEN)
                val clientId = intent.getStringExtra(EXTRA_CLIENT_ID)
                val tmdbApi = intent.getStringExtra(EXTRA_TMDB_API_KEY)
                val forceFullSync = intent.getBooleanExtra(EXTRA_FORCE_FULL_SYNC, false)
                startForegroundService(accessToken, clientId, tmdbApi, forceFullSync)
            }
            ACTION_STOP_SERVICE -> {
                val fallbackNotification = NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle(getString(R.string.refresh))
                    .setSmallIcon(R.drawable.ic_refresh)
                    .build()
                startForeground(NOTIFICATION_ID, fallbackNotification)
                stopSelf()
            }
            else -> {
                val fallbackNotification = NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle(getString(R.string.refresh))
                    .setSmallIcon(R.drawable.ic_refresh)
                    .build()
                startForeground(NOTIFICATION_ID, fallbackNotification)
                if (activeSyncCount.get() == 0) {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundService(
        accessToken: String?,
        clientId: String?,
        tmdbApiKey: String?,
        forceFullSync: Boolean
    ) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        fun updateNotification(message: String, ongoing: Boolean = true) {
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.refresh))
                .setContentText(message)
                .setSmallIcon(R.drawable.ic_refresh)
                .setOngoing(ongoing)
                .build()
            notificationManager.notify(NOTIFICATION_ID, notification)
        }

        val initialNotification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.refresh))
            .setContentText(getString(R.string.fetching_data))
            .setSmallIcon(R.drawable.ic_refresh)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, initialNotification)

        if (!activeSyncCount.compareAndSet(0, 1)) {
            return
        }
        getSimklSyncData = GetSimklSyncData(this, accessToken, clientId)

        serviceScope.launch {
            try {
                updateNotification(getString(R.string.fetching_simkl_data))
                getSimklSyncData?.fetchData(forceFullSync)

                updateNotification(getString(R.string.fetching_tmdb_data1))
                val tmdbDetails = GetTmdbDetails(this@SimklSyncService, tmdbApiKey ?: "")
                tmdbDetails.fetchAndSaveSimklTmdbDetails { progressData, _ ->
                    updateNotification(progressData)
                }

                updateNotification(getString(R.string.sync_completed), ongoing = false)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                activeSyncCount.set(0)
                val intent = Intent(ACTION_SERVICE_COMPLETED).apply {
                    setPackage(packageName)
                }
                sendBroadcast(intent)
                stopSelf()
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.auto_fetch),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
