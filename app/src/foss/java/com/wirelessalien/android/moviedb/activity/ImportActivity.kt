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
import android.net.Uri
import android.os.Bundle

import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.wirelessalien.android.moviedb.databinding.DialogProgressIndicatorBinding
import com.wirelessalien.android.moviedb.helper.ConfigHelper
import com.wirelessalien.android.moviedb.tmdb.GetTmdbDetailsSaved
import kotlinx.coroutines.Job
import android.provider.OpenableColumns
import android.view.MenuItem
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.snackbar.Snackbar
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.helper.CrashHelper
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.helper.PeopleDatabaseHelper
import com.wirelessalien.android.moviedb.helper.WebDavHelper
import com.wirelessalien.android.moviedb.listener.AdapterDataChangedListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.view.View
import android.widget.ProgressBar
import java.io.File
import java.io.FileOutputStream
import java.io.IOException


class ImportActivity : AppCompatActivity(), AdapterDataChangedListener {

    private lateinit var context: Context
    private lateinit var pickFileLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_import)

        CrashHelper.setDefaultUncaughtExceptionHandler(applicationContext)

        context = this
        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        toolbar.title = getString(R.string.action_import)
        setSupportActionBar(toolbar)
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

        val pickFileButton = findViewById<Button>(R.id.pick_file_button)
        pickFileButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "*/*"
            pickFileLauncher.launch(intent)
        }

        val importMovieDbButton = findViewById<Button>(R.id.import_movie_db_button)
        importMovieDbButton.setOnClickListener {
            val databaseHelper = MovieDatabaseHelper(applicationContext)
            databaseHelper.importDatabase(context, this)
        }
        
        val importWebdavDbButton = findViewById<Button>(R.id.import_webdav_db_button)
        importWebdavDbButton.setOnClickListener {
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

        val progressIndicator = findViewById<ProgressBar>(R.id.progressIndicator)
        progressIndicator.visibility = View.VISIBLE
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
                            progressIndicator.visibility = View.GONE
                            fetchEpisodeDataAfterImport(isFullAppData = matchedIsZip)
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            progressIndicator.visibility = View.GONE
                            Toast.makeText(this@ImportActivity, getString(R.string.failed_to_restore_database_from_webdav), Toast.LENGTH_SHORT).show()
                        }
                    }
                } finally {
                    tempFile.delete()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressIndicator.visibility = View.GONE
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
