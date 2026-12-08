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

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.material.appbar.MaterialToolbar
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential
import com.google.api.client.http.FileContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.databinding.ActivityExportBinding
import com.wirelessalien.android.moviedb.helper.CrashHelper
import com.wirelessalien.android.moviedb.helper.WebDavHelper
import com.wirelessalien.android.moviedb.helper.DirectoryHelper
import com.wirelessalien.android.moviedb.helper.GoogleCredSignIn
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.work.DatabaseBackupWorker
import com.wirelessalien.android.moviedb.work.GoogleDriveBackupWorker
import com.wirelessalien.android.moviedb.work.WebDavBackupWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

class ExportActivity : AppCompatActivity() {
    private lateinit var context: Context
    private lateinit var binding: ActivityExportBinding
    private var isJson: Boolean = false
    private var isCsv: Boolean = false
    private var isMovieOnly: Boolean = false
    private var isZip: Boolean = false
    private var backupDirectoryUri: Uri? = null
    private var exportDirectoryUri: Uri? = null
    private lateinit var preferences: SharedPreferences
    private lateinit var googleSignIn: GoogleCredSignIn
    private val serverClientId = "892148791583-lmjdmttoa7akrq1v7hnji8eb3p3h1ali.apps.googleusercontent.com"
    private lateinit var authorizationLauncher: ActivityResultLauncher<IntentSenderRequest>

    private val createFileLauncher = registerForActivityResult(object : ActivityResultContracts.CreateDocument("*/*") {
        override fun createIntent(context: Context, input: String): Intent {
            val intent = super.createIntent(context, input)
            val mimeType = when {
                input.endsWith(".json", true) -> "application/json"
                input.endsWith(".csv", true) -> "text/csv"
                input.endsWith(".db", true) -> "application/x-sqlite3"
                input.endsWith(".zip", true) -> "application/zip"
                else -> "application/octet-stream"
            }
            intent.type = mimeType
            return intent
        }
    }) { uri: Uri? ->
        uri?.let {
            saveFileToUri(it, isJson, isCsv, isMovieOnly, isZip)
        }
    }
    private val openBackupDirectoryLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            backupDirectoryUri = it
            preferences.edit().putString("db_backup_directory", it.toString()).commit()
            binding.backupBtn.icon = AppCompatResources.getDrawable(this, R.drawable.ic_check)
            binding.backupBtn.text = getString(R.string.backup_directory_selected)
            scheduleDatabaseExport()
        }
    }
    private val openExportDirectoryLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            exportDirectoryUri = it
            preferences.edit().putString("db_export_directory", it.toString()).commit()
            binding.selectedDirectoryText.text = getString(R.string.directory_path, it.path)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        CrashHelper.setDefaultUncaughtExceptionHandler(applicationContext)

        preferences = PreferenceManager.getDefaultSharedPreferences(this)
        context = this

        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        toolbar.title = getString(R.string.action_export)
        setSupportActionBar(toolbar)
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)
        supportActionBar!!.setHomeButtonEnabled(true)
        googleSignIn = GoogleCredSignIn(this, serverClientId)

        val bannerLayout = findViewById<View>(R.id.export_info_banner)
        val btnUnderstand = findViewById<View>(R.id.btn_understand_info)
        if (preferences.getBoolean("export_info_understood", false)) {
            bannerLayout.visibility = View.GONE
        }
        btnUnderstand.setOnClickListener {
            preferences.edit().putBoolean("export_info_understood", true).apply()
            bannerLayout.visibility = View.GONE
        }

        val lastBackupTime = preferences.getLong("last_backup_time", 0)
        if (lastBackupTime > 0) {
            binding.lastBackupTime.visibility = View.VISIBLE
            binding.lastBackupTime.text = getString(R.string.last_backup, java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastBackupTime)))
        }

        val lastBackupTimeDrive = preferences.getLong("last_backup_time_drive", 0)
        if (lastBackupTimeDrive > 0) {
            binding.lastBackupTimeDrive.visibility = View.VISIBLE
            binding.lastBackupTimeDrive.text = getString(R.string.last_backup, java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastBackupTimeDrive)))
        }

        val isAutoBackupEnabled = preferences.getBoolean("auto_backup_enabled", false)
        binding.autoBackupSwitch.isChecked = isAutoBackupEnabled
        binding.backupBtn.isEnabled = isAutoBackupEnabled

        val isAutoBackupEnableDrive = preferences.getBoolean("auto_backup_enabled_drive", false)
        binding.autoBackupSwitchDrive.isChecked = isAutoBackupEnableDrive

        val exportDirectory = DirectoryHelper.getExportDirectory(context)
        val exportDirectoryUri = preferences.getString("db_export_directory", null)

        if (exportDirectory != null && exportDirectoryUri != null) {
            binding.selectedDirectoryText.text = getString(R.string.directory_path, Uri.parse(exportDirectoryUri).path)
        } else if (exportDirectory != null) {
            binding.selectedDirectoryText.text = getString(R.string.directory_path, exportDirectory.absolutePath)
        } else if (exportDirectoryUri != null) {
            binding.selectedDirectoryText.text = getString(R.string.directory_path, Uri.parse(exportDirectoryUri).path)
        }

        binding.exportButton.setOnClickListener {
            val exportDirUri = preferences.getString("db_export_directory", null)
            val databaseHelper = MovieDatabaseHelper(applicationContext)
            databaseHelper.exportDatabase(context, exportDirUri)
        }

        binding.backupBtn.setOnClickListener {
            openBackupDirectoryLauncher.launch(null)
        }

        binding.editIcon.setOnClickListener {
            openExportDirectoryLauncher.launch(null)
        }

        val backupDirectoryUri = preferences.getString("db_backup_directory", null)

        if (backupDirectoryUri != null) {
            binding.backupBtn.icon = AppCompatResources.getDrawable(this, R.drawable.ic_check)
            binding.backupBtn.text = getString(R.string.backup_directory_selected)
        }

        binding.autoBackupSwitch.setOnCheckedChangeListener { _, isChecked ->
            preferences.edit().putBoolean("auto_backup_enabled", isChecked).apply()
            binding.backupBtn.isEnabled = isChecked

            if (isChecked) {
                val currentBackupUri = preferences.getString("db_backup_directory", null)
                if (currentBackupUri != null) {
                    binding.backupBtn.icon = AppCompatResources.getDrawable(this, R.drawable.ic_check)
                }
                scheduleDatabaseExport()
            } else {
                preferences.edit().remove("db_backup_directory").apply()
                binding.backupBtn.icon = null
                binding.backupBtn.text = getString(R.string.auto_backup_directory_selection)
                WorkManager.getInstance(this).cancelAllWorkByTag("DatabaseBackupWorker")
            }
        }

        if (!preferences.contains("backup_file_type")) {
            preferences.edit().putString("backup_file_type", "DB").commit()
        }

        val backupFileType = preferences.getString("backup_file_type", "DB")
        when (backupFileType) {
            "ZIP (Complete App Data)", "ZIP" -> binding.chipZip.isChecked = true
            else -> {
                binding.chipDb.isChecked = true
                if (backupFileType != "DB") {
                    preferences.edit().putString("backup_file_type", "DB").apply()
                }
            }
        }

        binding.backupFileTypeChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val fileType = when (checkedIds.first()) {
                    R.id.chip_zip -> "ZIP (Complete App Data)"
                    else -> "DB"
                }
                preferences.edit().putString("backup_file_type", fileType).apply()
                scheduleDatabaseExport()
            }
        }

        // Initialize Slider
        if (!preferences.contains("backup_frequency")) {
            preferences.edit().putInt("backup_frequency", 1440).commit()
        }
        val backupFrequency = preferences.getInt("backup_frequency", 1440)
        
        val sliderValue = when (backupFrequency) {
            15 -> 0.0f
            30 -> 1.0f
            60 -> 2.0f
            360 -> 3.0f
            720 -> 4.0f
            1440 -> 5.0f
            10080 -> 6.0f
            43200 -> 7.0f
            else -> 5.0f
        }
        binding.backupFrequencySlider.value = sliderValue
        updateFrequencyText(sliderValue)

        binding.backupFrequencySlider.addOnChangeListener { _, value, _ ->
            val frequencyInMinutes = when (value) {
                0.0f -> 15
                1.0f -> 30
                2.0f -> 60
                3.0f -> 360
                4.0f -> 720
                5.0f -> 1440
                6.0f -> 10080
                7.0f -> 43200
                else -> 1440
            }
            updateFrequencyText(value)
            preferences.edit().putInt("backup_frequency", frequencyInMinutes).apply()
            preferences.edit().putInt("backup_frequency_drive", frequencyInMinutes).apply()
            WebDavHelper.getEncryptedSharedPreferences(this).edit().putInt("backup_frequency_webdav", frequencyInMinutes).apply()
            scheduleDatabaseExport()
            
            val isAutoBackupEnableDrive = preferences.getBoolean("auto_backup_enabled_drive", false)
            if(isAutoBackupEnableDrive) {
                scheduleGoogleDriveBackup(frequencyInMinutes)
            }
            if (binding.webDavEnabledSwitch.isChecked) {
                scheduleWebDavBackup()
            }
        }

        binding.autoBackupSwitchDrive.setOnCheckedChangeListener { _, isChecked ->
            preferences.edit().putBoolean("auto_backup_enabled_drive", isChecked).apply()

            if (isChecked) {
                val backupFrequencyDrive = preferences.getInt("backup_frequency_drive", 1440)
                scheduleGoogleDriveBackup(backupFrequencyDrive)
            } else {
                preferences.edit().remove("backup_frequency_drive").apply()
                WorkManager.getInstance(this).cancelAllWorkByTag("GoogleDriveBackupWorker")
            }
        }

        // WebDAV Settings
        val webDavPrefs = WebDavHelper.getEncryptedSharedPreferences(this)
        val isWebDavEnabled = webDavPrefs.getBoolean(WebDavHelper.KEY_WEBDAV_ENABLED, false)
        binding.webDavEnabledSwitch.isChecked = isWebDavEnabled
        binding.webDavSettingsLayout.visibility = if (isWebDavEnabled) View.VISIBLE else View.GONE

        binding.webDavUrlET.setText(webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_URL, ""))
        binding.webDavUsernameET.setText(webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_USERNAME, ""))
        binding.webDavPasswordET.setText(webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_PASSWORD, ""))

        binding.webDavEnabledSwitch.setOnCheckedChangeListener { _, isChecked ->
            webDavPrefs.edit().putBoolean(WebDavHelper.KEY_WEBDAV_ENABLED, isChecked).apply()
            binding.webDavSettingsLayout.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (!isChecked) {
                WorkManager.getInstance(this).cancelAllWorkByTag("WebDavBackupWorker")
            }
        }

        val isWebDavSaved = webDavPrefs.getString(WebDavHelper.KEY_WEBDAV_URL, "")!!.isNotEmpty()
        if (isWebDavSaved) {
            binding.webDavInputFields.visibility = View.GONE
            binding.webDavSaveButton.visibility = View.GONE
            binding.webDavTestConnectionButton.visibility = View.GONE
            binding.webDavEditButton.visibility = View.VISIBLE
        }

        binding.webDavSaveButton.setOnClickListener {
            val url = binding.webDavUrlET.text.toString().trim()
            val username = binding.webDavUsernameET.text.toString().trim()
            val password = binding.webDavPasswordET.text.toString().trim()
            webDavPrefs.edit()
                .putString(WebDavHelper.KEY_WEBDAV_URL, url)
                .putString(WebDavHelper.KEY_WEBDAV_USERNAME, username)
                .putString(WebDavHelper.KEY_WEBDAV_PASSWORD, password)
                .apply()
            
            if (binding.webDavEnabledSwitch.isChecked) {
                scheduleWebDavBackup()
            }
            Toast.makeText(this, getString(R.string.webdav_settings_saved), Toast.LENGTH_SHORT).show()
            
            binding.webDavInputFields.visibility = View.GONE
            binding.webDavSaveButton.visibility = View.GONE
            binding.webDavTestConnectionButton.visibility = View.GONE
            binding.webDavEditButton.visibility = View.VISIBLE
        }

        binding.webDavEditButton.setOnClickListener {
            authenticateWithBiometrics()
        }

        binding.webDavTestConnectionButton.setOnClickListener {
            val url = binding.webDavUrlET.text.toString().trim()
            val username = binding.webDavUsernameET.text.toString().trim()
            val password = binding.webDavPasswordET.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, getString(R.string.please_enter_webdav_url), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            binding.webDavProgressIndicator.visibility = View.VISIBLE
            CoroutineScope(Dispatchers.IO).launch {
                val success = WebDavHelper.testConnection(url, username, password)
                withContext(Dispatchers.Main) {
                    binding.webDavProgressIndicator.visibility = View.GONE
                    if (success) {
                        Toast.makeText(this@ExportActivity, getString(R.string.connection_successful), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@ExportActivity, getString(R.string.connection_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }


        val googleEmail = preferences.getString("google_email", null)
        if (googleEmail != null) {
            binding.googleSignInButton.text = googleEmail
        }

        binding.googleSignInButton.setOnClickListener {
            googleSignIn.googleLogin {
                val emailId = this.id
                preferences.edit().putString("google_email", emailId).apply()
                binding.googleSignInButton.text = emailId
                requestDrivePermissions()
            }
        }

        binding.googleDriveButton.setOnClickListener {
            requestDrivePermissions()
        }

        authorizationLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val data = result.data
                val authorizationResult = Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(data)
                val accessToken = authorizationResult.accessToken
                if (accessToken != null) {
                    saveToDriveAppFolder(accessToken)
                }
            }
        }

        createNotificationChannel()
    }

    private fun authenticateWithBiometrics() {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(applicationContext, getString(R.string.auth_error, errString), Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    binding.webDavInputFields.visibility = View.VISIBLE
                    binding.webDavSaveButton.visibility = View.VISIBLE
                    binding.webDavTestConnectionButton.visibility = View.VISIBLE
                    binding.webDavEditButton.visibility = View.GONE
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(applicationContext, getString(R.string.auth_failed), Toast.LENGTH_SHORT).show()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.auth_required_title))
            .setSubtitle(getString(R.string.auth_required_subtitle))
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun updateFrequencyText(value: Float) {
        val predefinedValues = resources.getStringArray(R.array.backup_frequency_entries)
        val text = when (value) {
            0.0f -> predefinedValues[0]
            1.0f -> predefinedValues[1]
            2.0f -> predefinedValues[2]
            3.0f -> predefinedValues[3]
            4.0f -> predefinedValues[4]
            5.0f -> predefinedValues[5]
            6.0f -> predefinedValues[6]
            7.0f -> predefinedValues[7]
            else -> predefinedValues[5]
        }
        binding.backupFrequencyText.text = text
    }

    private fun requestDrivePermissions() {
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
                        Log.e("TAG", "Couldn't start Authorization UI: ${e.message}")
                    }
                } else {
                    val accessToken = authorizationResult.accessToken
                    if (accessToken != null) {
                        saveToDriveAppFolder(accessToken)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e("TAG", "Failed to authorize", e)
                Toast.makeText(this, getString(R.string.drive_access_failed), Toast.LENGTH_SHORT).show()
            }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
    private fun saveToDriveAppFolder(accessToken: String) {
        val credential = GoogleCredential.Builder()
            .setTransport(NetHttpTransport())
            .setJsonFactory(GsonFactory.getDefaultInstance())
            .build()
            .setAccessToken(accessToken)

        val driveService = Drive.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
            .setApplicationName(getString(R.string.app_name))
            .build()

        lifecycleScope.launch(Dispatchers.IO) {
            var tempZipFile: File? = null
            try {
                val backupFileType = preferences.getString("backup_file_type", "DB")
                val isZip = backupFileType == "ZIP (Complete App Data)" || backupFileType == "ZIP"

                val fileName = if (isZip) "showcase_app_data_backup.zip" else "showcase_database_backup.db"
                val mimeType = if (isZip) "application/zip" else "application/octet-stream"

                val uploadFile = if (isZip) {
                    tempZipFile = File(cacheDir, "showcase_app_data_backup.zip")
                    java.io.FileOutputStream(tempZipFile).use { outputStream ->
                        com.wirelessalien.android.moviedb.helper.AppDataZipHelper.exportAppDataToZip(applicationContext, outputStream)
                    }
                    tempZipFile
                } else {
                    File(getDatabasePath(MovieDatabaseHelper.databaseFileName).absolutePath).also {
                        com.wirelessalien.android.moviedb.helper.AppDataZipHelper.checkpointDatabase(it)
                    }
                }

                val fileMetadata = com.google.api.services.drive.model.File()
                fileMetadata.name = fileName
                val mediaContent = FileContent(mimeType, uploadFile)

                // Search for the existing file in the app data folder
                val result = driveService.files().list()
                    .setQ("name = '$fileName' and trashed = false and 'appDataFolder' in parents")
                    .setSpaces("appDataFolder")
                    .execute()
                val files = result.files

                val request = if (files != null && files.isNotEmpty()) {
                    val fileId = files[0].id
                    driveService.files().update(fileId, fileMetadata, mediaContent)
                        .setAddParents("appDataFolder")
                } else {
                    fileMetadata.parents = listOf("appDataFolder")
                    driveService.files().create(fileMetadata, mediaContent)
                }

                // Set up a progress listener
                request.mediaHttpUploader.setProgressListener { uploader ->
                    val progress = (uploader.progress * 100).toInt()
                    lifecycleScope.launch(Dispatchers.Main) {
                        binding.progressIndicator.visibility = View.VISIBLE
                        binding.progressIndicator.progress = progress
                    }
                }

                request.execute()

                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.GONE
                    Toast.makeText(this@ExportActivity, getString(R.string.database_backup_successful), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.GONE
                    Toast.makeText(this@ExportActivity,
                        getString(R.string.backup_failed, e.message), Toast.LENGTH_SHORT).show()
                }
            } finally {
                tempZipFile?.delete()
            }
        }
    }

    private fun scheduleGoogleDriveBackup(frequencyInMinutes: Int) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val backupWorkRequest = PeriodicWorkRequestBuilder<GoogleDriveBackupWorker>(frequencyInMinutes.toLong(), TimeUnit.MINUTES)
            .setConstraints(constraints)
            .addTag("GoogleDriveBackupWorker")
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "GoogleDriveBackupWorker",
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            backupWorkRequest
        )
    }

    private fun scheduleWebDavBackup() {
        val webDavPrefs = WebDavHelper.getEncryptedSharedPreferences(this)
        val isWebDavEnabled = webDavPrefs.getBoolean(WebDavHelper.KEY_WEBDAV_ENABLED, false)

        if (isWebDavEnabled) {
            val backupFileType = preferences.getString("backup_file_type", "DB")
            val inputData = workDataOf("backupFileType" to backupFileType)
            val frequency = webDavPrefs.getInt("backup_frequency_webdav", 1440)

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val exportWorkRequest = PeriodicWorkRequestBuilder<WebDavBackupWorker>(frequency.toLong(), TimeUnit.MINUTES)
                .setInputData(inputData)
                .setConstraints(constraints)
                .addTag("WebDavBackupWorker")
                .build()

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "WebDavBackupWorker",
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                exportWorkRequest
            )
        }
    }

    private fun scheduleDatabaseExport() {
        scheduleWebDavBackup()
        
        val dbBackupDirectory = preferences.getString("db_backup_directory", null)
        if (dbBackupDirectory != null) {
            val directoryUri = Uri.parse(dbBackupDirectory)
            val backupFileType = preferences.getString("backup_file_type", "DB")
            val inputData = workDataOf(
                "directoryUri" to directoryUri.toString(),
                "backupFileType" to backupFileType
            )

            val frequency = preferences.getInt("backup_frequency", 1440)

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val exportWorkRequest = PeriodicWorkRequestBuilder<DatabaseBackupWorker>(frequency.toLong(), TimeUnit.MINUTES)
                .setInputData(inputData)
                .setConstraints(constraints)
                .addTag("DatabaseBackupWorker")
                .build()

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "DatabaseBackupWorker",
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                exportWorkRequest
            )

        } else {
            Log.e("ExportActivity", "scheduleDatabaseExport: No backup directory selected")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.export_channel_name)
            val descriptionText = getString(R.string.export_channel_description)
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel("db_backup_channel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun promptUserToSaveFile(fileName: String, isJson: Boolean, isCsv: Boolean, isMovieOnly: Boolean, isZip: Boolean = false) {
        this.isJson = isJson
        this.isCsv = isCsv
        this.isMovieOnly = isMovieOnly
        this.isZip = isZip
        createFileLauncher.launch(fileName)
    }

    private fun saveFileToUri(uri: Uri, isJson: Boolean, isCsv: Boolean, isMovieOnly: Boolean, isZip: Boolean) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    if (isZip) {
                        com.wirelessalien.android.moviedb.helper.AppDataZipHelper.exportAppDataToZip(applicationContext, outputStream)
                    } else if (isJson) {
                        val databaseHelper = MovieDatabaseHelper(applicationContext)
                        val json = databaseHelper.readableDatabase.use { db ->
                            databaseHelper.getJSONExportString(db)
                        }
                        outputStream.write(json.toByteArray())
                        outputStream.flush()
                    } else if (isCsv) {
                        val databaseHelper = MovieDatabaseHelper(applicationContext)
                        val csv = databaseHelper.readableDatabase.use { db ->
                            databaseHelper.getCSVExportString(db, isMovieOnly)
                        }
                        outputStream.write(csv.toByteArray())
                        outputStream.flush()
                    } else {
                        val dynamicPath = context.getDatabasePath(MovieDatabaseHelper.databaseFileName).absolutePath
                        val currentDB = File(dynamicPath)

                        if (!currentDB.exists()) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@ExportActivity, getString(R.string.database_not_found), Toast.LENGTH_SHORT).show()
                            }
                            return@launch
                        }

                        com.wirelessalien.android.moviedb.helper.AppDataZipHelper.checkpointDatabase(currentDB)
                        FileInputStream(currentDB).use { fis ->
                            fis.copyTo(outputStream)
                        }
                        outputStream.flush()
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@ExportActivity, getString(R.string.write_to_external_storage_as) + uri.path, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ExportActivity, getString(R.string.error_saving_file), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
