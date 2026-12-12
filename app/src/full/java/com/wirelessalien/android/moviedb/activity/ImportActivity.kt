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
package com.wirelessalien.android.moviedb.activity

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Bundle

import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.wirelessalien.android.moviedb.databinding.DialogProgressIndicatorBinding
import com.wirelessalien.android.moviedb.helper.ConfigHelper
import com.wirelessalien.android.moviedb.tmdb.GetTmdbDetailsSaved
import kotlinx.coroutines.Job
import android.provider.OpenableColumns
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.material.snackbar.Snackbar
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.databinding.ActivityImportBinding
import com.wirelessalien.android.moviedb.helper.CrashHelper
import com.wirelessalien.android.moviedb.helper.GoogleCredSignIn
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.helper.PeopleDatabaseHelper
import com.wirelessalien.android.moviedb.helper.WebDavHelper
import com.wirelessalien.android.moviedb.listener.AdapterDataChangedListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream


class ImportActivity : AppCompatActivity(), AdapterDataChangedListener {

    private lateinit var context: Context
    private lateinit var binding: ActivityImportBinding
    private lateinit var pickFileLauncher: ActivityResultLauncher<Intent>
    private lateinit var authorizationLauncher: ActivityResultLauncher<IntentSenderRequest>
    private lateinit var googleSignIn: GoogleCredSignIn
    private val serverClientId = "892148791583-lmjdmttoa7akrq1v7hnji8eb3p3h1ali.apps.googleusercontent.com"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        CrashHelper.setDefaultUncaughtExceptionHandler(applicationContext)

        context = this
        binding.toolbar.title = getString(R.string.action_import)
        setSupportActionBar(binding.toolbar)
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)
        supportActionBar!!.setHomeButtonEnabled(true)

        val preferences = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
        val bannerLayout = findViewById<View>(R.id.import_info_banner)
        val btnUnderstand = findViewById<View>(R.id.btn_understand_info)
        
        if (preferences.getBoolean("import_info_understood", false)) {
            bannerLayout.visibility = View.GONE
        }
        btnUnderstand.setOnClickListener {
            preferences.edit().putBoolean("import_info_understood", true).apply()
            bannerLayout.visibility = View.GONE
        }

        googleSignIn = GoogleCredSignIn(this, serverClientId)
        pickFileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                val archiveFileUri = result.data?.data ?: run {
                    Toast.makeText(this, getString(R.string.file_picked_fail), Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }
                val rawFileName = getArchiveFileName(archiveFileUri) ?: "imported_file"
                val fileName = File(rawFileName).name.ifEmpty { "imported_file" }
                
                if (fileName.endsWith(".json", true)) {
                    Toast.makeText(this, getString(R.string.json_import_not_supported), Toast.LENGTH_LONG).show()
                    return@registerForActivityResult
                }
                
                Toast.makeText(this, getString(R.string.file_picked_success), Toast.LENGTH_SHORT).show()
                try {
                    contentResolver.openInputStream(archiveFileUri!!)?.use { inputStream ->
                        val cacheFile = File(cacheDir, fileName)
                        FileOutputStream(cacheFile).use { fileOutputStream ->
                            inputStream.copyTo(fileOutputStream)
                        }

                        // Check if file has extension, if not try to detect it
                        if (!cacheFile.name.endsWith(".db", true) && !cacheFile.name.endsWith(".csv", true) && !cacheFile.name.endsWith(".zip", true)) {
                            if (isSQLite(cacheFile)) {
                                val newFile = File(cacheDir, "$fileName.db")
                                cacheFile.renameTo(newFile)
                            } else if (isZipFile(cacheFile)) {
                                val newFile = File(cacheDir, "$fileName.zip")
                                cacheFile.renameTo(newFile)
                            } else {
                                val mimeType = contentResolver.getType(archiveFileUri)
                                if (mimeType != null && (mimeType == "text/csv" || mimeType == "text/comma-separated-values")) {
                                    val newFile = File(cacheDir, "$fileName.csv")
                                    cacheFile.renameTo(newFile)
                                }
                            }
                        }
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            } else {
                Toast.makeText(this, getString(R.string.file_picked_fail), Toast.LENGTH_SHORT).show()
            }
        }

        binding.pickFileButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "*/*"
            pickFileLauncher.launch(intent)
        }

        binding.importMovieDbButton.setOnClickListener {
            val databaseHelper = MovieDatabaseHelper(applicationContext)
            databaseHelper.importDatabase(context, this)
        }

        authorizationLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val data = result.data
                val authorizationResult = Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(data)
                val accessToken = authorizationResult.accessToken
                if (accessToken != null) {
                    downloadFromDriveAppFolder(accessToken)
                }
            }
        }

        binding.importDriveDb.setOnClickListener {
            requestDrivePermissionsForDownload()
        }
        
        binding.importWebdavDbButton.setOnClickListener {
            downloadFromWebDav()
        }
    }
    
    private fun downloadFromWebDav() {
        val webDavPrefs = WebDavHelper.getEncryptedSharedPreferences(this)
        val isWebDavEnabled = webDavPrefs.getBoolean(WebDavHelper.KEY_WEBDAV_ENABLED, false)
        var url = webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_URL, "") ?: ""
        val username = webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_USERNAME, "") ?: ""
        val password = webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_PASSWORD, "") ?: ""

        if (!isWebDavEnabled || url.isEmpty()) {
            Toast.makeText(this, getString(R.string.webdav_not_configured_or_enabled), Toast.LENGTH_SHORT).show()
            return
        }

        val backupFileType = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this).getString("backup_file_type", "DB")
        val preferZip = backupFileType == "ZIP (Complete App Data)" || backupFileType == "ZIP"
        val primaryName = if (preferZip) "app_data_backup.zip" else "movies.db"
        val fallbackName = if (preferZip) "movies.db" else "app_data_backup.zip"

        fun buildWebDavUrl(baseUrl: String, targetFileName: String): String {
            val lastSlash = baseUrl.lastIndexOf('/')
            return if (lastSlash != -1 && lastSlash < baseUrl.length - 1) {
                val lastSegment = baseUrl.substring(lastSlash + 1)
                if (lastSegment.endsWith(".db", true) || lastSegment.endsWith(".json", true) || lastSegment.endsWith(".csv", true) || lastSegment.endsWith(".zip", true)) {
                    baseUrl.substring(0, lastSlash + 1) + targetFileName
                } else {
                    "$baseUrl/$targetFileName"
                }
            } else if (baseUrl.endsWith("/")) {
                baseUrl + targetFileName
            } else {
                "$baseUrl/$targetFileName"
            }
        }

        val primaryUrl = buildWebDavUrl(url, primaryName)
        val fallbackUrl = buildWebDavUrl(url, fallbackName)

        if (!primaryUrl.endsWith(".db", true) && !primaryUrl.endsWith(".zip", true)) {
            Toast.makeText(this, getString(R.string.json_import_not_supported), Toast.LENGTH_LONG).show()
            return
        }

        binding.progressIndicator.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                var matchedIsZip = primaryName.endsWith(".zip", true)
                var tempFile = File(cacheDir, if (matchedIsZip) "webdav_backup.zip" else "webdav_backup.db")
                try {
                    var success = WebDavHelper.downloadFile(primaryUrl, username, password, tempFile)
                    if (!success) {
                        tempFile.delete()
                        matchedIsZip = fallbackName.endsWith(".zip", true)
                        tempFile = File(cacheDir, if (matchedIsZip) "webdav_backup.zip" else "webdav_backup.db")
                        success = WebDavHelper.downloadFile(fallbackUrl, username, password, tempFile)
                    }
                    if (success) {
                        if (matchedIsZip) {
                            tempFile.inputStream().use { input ->
                                com.wirelessalien.android.moviedb.helper.AppDataZipHelper.importAppDataFromZip(applicationContext, input)
                            }
                        } else {
                            val dbPath = getDatabasePath(MovieDatabaseHelper.databaseFileName).absolutePath
                            val dbFile = File(dbPath)
                            
                            // Copy temporary file to database file
                            tempFile.inputStream().use { input ->
                                dbFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                            
                            // Delete WAL, SHM and journal files to prevent corruption
                            File("$dbPath-wal").delete()
                            File("$dbPath-shm").delete()
                            File("$dbPath-journal").delete()
                        }
                        
                        withContext(Dispatchers.Main) {
                            binding.progressIndicator.visibility = View.GONE
                            fetchEpisodeDataAfterImport(isFullAppData = matchedIsZip)
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            binding.progressIndicator.visibility = View.GONE
                            Toast.makeText(this@ImportActivity, getString(R.string.failed_to_restore_database_from_webdav), Toast.LENGTH_SHORT).show()
                        }
                    }
                } finally {
                    tempFile.delete()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.GONE
                    Toast.makeText(this@ImportActivity, getString(R.string.could_not_import_backup, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun requestDrivePermissionsForDownload() {
        val requestedScopes = listOf(
            Scope(DriveScopes.DRIVE_APPDATA),
            Scope(DriveScopes.DRIVE_FILE)
        )
        val authorizationRequest = AuthorizationRequest.Builder()
            .setRequestedScopes(requestedScopes)
            .build()

        Identity.getAuthorizationClient(this)
            .authorize(authorizationRequest)
            .addOnSuccessListener { authorizationResult ->
                if (authorizationResult.hasResolution()) {
                    val pendingIntent = authorizationResult.pendingIntent
                    try {
                        if (pendingIntent != null) {
                            val intentSenderRequest = IntentSenderRequest.Builder(pendingIntent).build()
                            authorizationLauncher.launch(intentSenderRequest)
                        }
                    } catch (e: IntentSender.SendIntentException) {
                        Log.e("TAG", "Couldn't start Authorization UI: ${e.localizedMessage}")
                    }
                } else {
                    val accessToken = authorizationResult.accessToken
                    if (accessToken != null) {
                        downloadFromDriveAppFolder(accessToken)
                    } else {
                        googleSignIn.googleLogin {
                            requestDrivePermissionsForDownload()
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e("TAG", "Failed to authorize", e)
            }
    }

    private fun downloadFromDriveAppFolder(accessToken: String) {
        val credential = GoogleCredential.Builder()
            .setTransport(NetHttpTransport())
            .setJsonFactory(GsonFactory.getDefaultInstance())
            .build()
            .setAccessToken(accessToken)

        val driveService = Drive.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
            .setApplicationName(getString(R.string.app_name))
            .build()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val backupFileType = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this@ImportActivity).getString("backup_file_type", "DB")
                val preferZip = backupFileType == "ZIP (Complete App Data)" || backupFileType == "ZIP"
                val primaryName = if (preferZip) "showcase_app_data_backup.zip" else "showcase_database_backup.db"
                val fallbackName = if (preferZip) "showcase_database_backup.db" else "showcase_app_data_backup.zip"

                var result = driveService.files().list()
                    .setQ("name = '$primaryName' and trashed = false and 'appDataFolder' in parents")
                    .setSpaces("appDataFolder")
                    .execute()
                var files = result.files
                var matchedName = primaryName

                if (files.isNullOrEmpty()) {
                    result = driveService.files().list()
                        .setQ("name = '$fallbackName' and trashed = false and 'appDataFolder' in parents")
                        .setSpaces("appDataFolder")
                        .execute()
                    files = result.files
                    matchedName = fallbackName
                }

                if (files != null && files.isNotEmpty()) {
                    val fileId = files[0].id
                    val isZip = matchedName.endsWith(".zip", true)
                    val tempDriveFile = File(cacheDir, matchedName)

                    try {
                        // Download the file
                        FileOutputStream(tempDriveFile).use { outputStream ->
                            val request = driveService.files().get(fileId)

                            // Set up a progress listener
                            request.mediaHttpDownloader.setProgressListener { downloader ->
                                val progress = (downloader.progress * 100).toInt()
                                lifecycleScope.launch(Dispatchers.Main) {
                                    binding.progressIndicator.visibility = View.VISIBLE
                                    binding.progressIndicator.progress = progress
                                }
                            }

                            request.executeMediaAndDownloadTo(outputStream)
                        }

                        if (isZip) {
                            tempDriveFile.inputStream().use { input ->
                                com.wirelessalien.android.moviedb.helper.AppDataZipHelper.importAppDataFromZip(applicationContext, input)
                            }
                        } else {
                            val dbPath = getDatabasePath(MovieDatabaseHelper.databaseFileName).absolutePath
                            val dbFile = File(dbPath)
                            val totalSize = tempDriveFile.length()
                            var bytesCopied: Long = 0
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var bytesRead: Int

                            tempDriveFile.inputStream().use { inputStream ->
                                FileOutputStream(dbFile).use { dbOutputStream ->
                                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                                        dbOutputStream.write(buffer, 0, bytesRead)
                                        bytesCopied += bytesRead
                                        if (totalSize > 0) {
                                            val progress = (bytesCopied * 100 / totalSize).toInt()
                                            withContext(Dispatchers.Main) {
                                                binding.progressIndicator.visibility = View.VISIBLE
                                                binding.progressIndicator.progress = progress
                                            }
                                        }
                                    }
                                }
                            }
                            File("$dbPath-wal").delete()
                            File("$dbPath-shm").delete()
                            File("$dbPath-journal").delete()
                        }

                        withContext(Dispatchers.Main) {
                            binding.progressIndicator.visibility = View.GONE
                            fetchEpisodeDataAfterImport(isFullAppData = isZip)
                        }
                    } finally {
                        tempDriveFile.delete()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        binding.progressIndicator.visibility = View.GONE
                        Toast.makeText(this@ImportActivity, getString(R.string.file_not_found_exception), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.GONE
                    Toast.makeText(this@ImportActivity, getString(R.string.could_not_import_backup, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun getArchiveFileName(uri: Uri?): String? {
        if (uri == null) return null
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) {
                        result = cursor.getString(idx)
                    }
                }
            }
        }
        if (result == null) {
            val path = uri.path ?: return null
            val cut = path.lastIndexOf('/')
            if (cut != -1) {
                result = path.substring(cut + 1)
            }
        }
        return result
    }

    private fun isSQLite(file: File): Boolean {
        return try {
            java.io.FileInputStream(file).use { fis ->
                val header = ByteArray(16)
                if (fis.read(header) != 16) return false
                val expected = "SQLite format 3\u0000".toByteArray()
                header.contentEquals(expected)
            }
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    private fun isZipFile(file: File): Boolean {
        return try {
            java.io.FileInputStream(file).use { fis ->
                val header = ByteArray(4)
                if (fis.read(header) != 4) return false
                header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                        header[2] == 0x03.toByte() && header[3] == 0x04.toByte()
            }
        } catch (e: Exception) {
            false
        }
    }

    override fun onAdapterDataChangedListener(isFullAppData: Boolean) {
        fetchEpisodeDataAfterImport(isFullAppData)
    }

    private fun fetchEpisodeDataAfterImport(isFullAppData: Boolean = false) {
        val tmdbApiKey = ConfigHelper.getConfigValue(this, "api_key")
        val binding = DialogProgressIndicatorBinding.inflate(layoutInflater)

        val tmdbDialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (isFullAppData) getString(R.string.fetching_show_data_title) else getString(R.string.fetching_episode_data))
            .setView(binding.root)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                finishAffinity()
                val intent = Intent(this@ImportActivity, MainActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                dialog.dismiss()
            }
            .show()

        // Disable positive button initially
        val positiveButton = tmdbDialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
        positiveButton.isEnabled = false

        lifecycleScope.launch {
            try {
                val getTmdbDetails = GetTmdbDetailsSaved(this@ImportActivity, tmdbApiKey ?: "")
                getTmdbDetails.fetchAndSaveTmdbDetails { showTitle, progress ->
                    lifecycleScope.launch(Dispatchers.Main) {
                        binding.progressText.text = getString(R.string.fetching_show_data, showTitle)
                        binding.progressIndicator.progress = progress
                    }
                }
                withContext(Dispatchers.Main) {
                    binding.progressText.text = getString(R.string.database_import_successful)
                    binding.progressIndicator.visibility = View.GONE
                    positiveButton.isEnabled = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressText.text = getString(R.string.could_not_import_backup, e.message ?: "")
                    binding.progressIndicator.visibility = View.GONE
                    positiveButton.isEnabled = true
                }
            }
        }
    }
}
