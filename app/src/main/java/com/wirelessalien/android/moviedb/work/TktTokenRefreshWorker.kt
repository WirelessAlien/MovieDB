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

package com.wirelessalien.android.moviedb.work

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wirelessalien.android.moviedb.data.TktTokenResponse
import com.wirelessalien.android.moviedb.helper.ConfigHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class TktTokenRefreshWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        private val refreshLock = Any()
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        synchronized(refreshLock) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(applicationContext)
            val refreshToken = preferences.getString("trakt_refresh_token", null)
            val clientId = ConfigHelper.getConfigValue(applicationContext, "client_id")
            val redirectUri = "trakt.wirelessalien.showcase://callback"

            if (!refreshToken.isNullOrEmpty() && !clientId.isNullOrEmpty()) {
                val requestBody = FormBody.Builder()
                    .add("refresh_token", refreshToken)
                    .add("client_id", clientId)
                    .add("redirect_uri", redirectUri)
                    .add("grant_type", "refresh_token")
                    .build()

                val request = Request.Builder()
                    .url("https://api.trakt.tv/oauth/token")
                    .post(requestBody)
                    .build()

                val client = com.wirelessalien.android.moviedb.NetworkClient.client
                try {
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val responseBody = response.body?.string()
                            if (responseBody.isNullOrEmpty()) {
                                return@withContext Result.retry()
                            }
                            val jsonObject = JSONObject(responseBody)
                            val accessToken = jsonObject.optString("access_token", "")
                            val newRefreshToken = jsonObject.optString("refresh_token", "")
                            if (accessToken.isEmpty() || newRefreshToken.isEmpty()) {
                                return@withContext Result.failure()
                            }

                            val expiresIn = jsonObject.optLong("expires_in", 0L)
                            val createdAt = if (jsonObject.has("created_at")) {
                                jsonObject.optLong("created_at")
                            } else {
                                System.currentTimeMillis() / 1000
                            }

                            val tokenResponse = TktTokenResponse(
                                accessToken = accessToken,
                                refreshToken = newRefreshToken,
                                expiresIn = expiresIn,
                                createdAt = createdAt
                            )

                            // Save new token data
                            preferences.edit().apply {
                                putString("trakt_access_token", tokenResponse.accessToken)
                                putString("trakt_refresh_token", tokenResponse.refreshToken)
                                putLong("token_expires_in", tokenResponse.expiresIn)
                                putLong("token_created_at", tokenResponse.createdAt)
                                apply()
                            }

                            // Schedule next refresh
                            val constraints = Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build()

                            val refreshDelay = (tokenResponse.expiresIn - 3600).coerceAtLeast(60) // Refresh 1 hour before expiration

                            val nextRefreshWork = OneTimeWorkRequestBuilder<TktTokenRefreshWorker>()
                                .setInitialDelay(refreshDelay, TimeUnit.SECONDS)
                                .setConstraints(constraints)
                                .addTag("token_refresh")
                                .build()

                            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                                "token_refresh",
                                ExistingWorkPolicy.REPLACE,
                                nextRefreshWork
                            )

                            return@withContext Result.success()
                        } else if (response.code == 429 || response.code >= 500) {
                            return@withContext Result.retry()
                        } else {
                            if (response.code == 400 || response.code == 401) {
                                preferences.edit().apply {
                                    remove("trakt_access_token")
                                    remove("trakt_refresh_token")
                                    remove("token_expires_in")
                                    remove("token_created_at")
                                    apply()
                                }
                            }
                            return@withContext Result.failure()
                        }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    return@withContext Result.retry()
                }
            } else {
                return@withContext Result.failure()
            }
        }
    }
}