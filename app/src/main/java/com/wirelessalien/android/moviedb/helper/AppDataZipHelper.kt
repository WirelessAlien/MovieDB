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

package com.wirelessalien.android.moviedb.helper

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object AppDataZipHelper {

    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private val SQLITE_AUX_SUFFIXES = listOf("-wal", "-shm", "-journal")

    private fun isSqliteDatabaseFile(file: File): Boolean {
        if (!file.isFile || file.length() < SQLITE_HEADER.size) return false
        val header = ByteArray(SQLITE_HEADER.size)
        FileInputStream(file).use { fis ->
            var totalRead = 0
            while (totalRead < header.size) {
                val read = fis.read(header, totalRead, header.size - totalRead)
                if (read == -1) return false
                totalRead += read
            }
        }
        return header.contentEquals(SQLITE_HEADER)
    }

    private fun isAuxiliarySqliteFile(file: File): Boolean {
        val name = file.name
        val baseName = SQLITE_AUX_SUFFIXES.firstOrNull { name.endsWith(it) }?.let { suffix ->
            name.removeSuffix(suffix)
        } ?: return false
        val baseFile = File(file.parentFile, baseName)
        return baseFile.exists() && isSqliteDatabaseFile(baseFile)
    }

    private val sensitivePrefKeys = setOf(
        "trakt_access_token",
        "trakt_refresh_token",
        "token_expires_in",
        "token_created_at",
        "trakt_code_verifier",
        "trakt_oauth_state",
        "simkl_access_token",
        "simkl_refresh_token",
        "simkl_token_expires_in",
        "simkl_token_created_at",
        "simkl_code_verifier",
        "simkl_oauth_state",
        "access_token",
        "session_id",
        "account_id",
        "google_email",
        "db_backup_directory",
        "db_export_directory"
    )

    private fun writeSanitizedSharedPrefsToZip(
        file: File,
        relativePath: String,
        zipOut: ZipOutputStream
    ) {
        val sanitizedBytes = java.io.ByteArrayOutputStream()
        val docBuilder = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val doc = FileInputStream(file).use { fis -> docBuilder.parse(fis) }
        val root = doc.documentElement
        if (root != null) {
            val children = root.childNodes
            for (i in children.length - 1 downTo 0) {
                val node = children.item(i)
                if (node.nodeType == org.w3c.dom.Node.ELEMENT_NODE) {
                    val nameAttr = (node as org.w3c.dom.Element).getAttribute("name")
                    if (nameAttr in sensitivePrefKeys) {
                        root.removeChild(node)
                    }
                }
            }
        }
        val transformer = javax.xml.transform.TransformerFactory.newInstance().newTransformer()
        transformer.transform(
            javax.xml.transform.dom.DOMSource(doc),
            javax.xml.transform.stream.StreamResult(sanitizedBytes)
        )

        zipOut.putNextEntry(ZipEntry(relativePath))
        try {
            sanitizedBytes.writeTo(zipOut)
        } finally {
            zipOut.closeEntry()
        }
    }

    fun checkpointDatabase(dbFile: File) {
        if (!dbFile.exists()) return
        try {
            SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READWRITE
            ).use { db ->
                db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                    cursor.moveToFirst()
                }
            }
        } catch (_: Exception) {
            // Best-effort checkpoint before raw file copy
        }
    }

    private fun writeSqliteSnapshotToZip(
        context: Context,
        dbFile: File,
        relativePath: String,
        zipOut: ZipOutputStream
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val snapshotFile = File.createTempFile("sqlite_backup_", ".db", context.cacheDir)
            snapshotFile.delete()
            try {
                SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READWRITE
                ).use { db ->
                    db.execSQL("VACUUM INTO ?", arrayOf(snapshotFile.absolutePath))
                }
                zipOut.putNextEntry(ZipEntry(relativePath))
                FileInputStream(snapshotFile).use { fis ->
                    fis.copyTo(zipOut)
                }
                zipOut.closeEntry()
                return
            } finally {
                snapshotFile.delete()
            }
        }

        SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE
        ).use { db ->
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                cursor.moveToFirst()
            }
        }
        zipOut.putNextEntry(ZipEntry(relativePath))
        FileInputStream(dbFile).use { fis ->
            fis.copyTo(zipOut)
        }
        zipOut.closeEntry()
    }

    fun exportAppDataToZip(context: Context, outputStream: OutputStream) {
        val dataDir = context.dataDir
        // Note: 'files' directory is omitted because the app does not store persistent user data there
        // that needs backing up, and to avoid system files like profileinstaller_*.dat.
        val directoriesToBackup = listOf("databases", "shared_prefs")

        ZipOutputStream(outputStream.buffered()).use { zipOut ->
            for (dirName in directoriesToBackup) {
                val dir = File(dataDir, dirName)
                if (dir.exists() && dir.isDirectory) {
                    dir.walkTopDown().filter { it.isFile }.forEach { file ->
                        if (file.name == "webdav_prefs.xml" ||
                            file.name == "billing_prefs.xml" ||
                            file.name == "androidx.work.util.preferences.xml"
                        ) {
                            return@forEach
                        }
                        if (dirName == "databases" && (isAuxiliarySqliteFile(file) || file.name.startsWith("androidx.work.workdb"))) {
                            return@forEach
                        }
                        val relativePath = file.relativeTo(dataDir).path.replace('\\', '/')
                        try {
                            if (dirName == "databases" && isSqliteDatabaseFile(file)) {
                                writeSqliteSnapshotToZip(context, file, relativePath, zipOut)
                            } else if (dirName == "shared_prefs" && file.extension.equals("xml", ignoreCase = true)) {
                                writeSanitizedSharedPrefsToZip(file, relativePath, zipOut)
                            } else {
                                zipOut.putNextEntry(ZipEntry(relativePath))
                                FileInputStream(file).use { fis ->
                                    fis.copyTo(zipOut)
                                }
                                zipOut.closeEntry()
                            }
                        } catch (e: IOException) {
                            throw e
                        } catch (e: Exception) {
                            throw IOException("Failed to export $relativePath", e)
                        }
                    }
                }
            }
            zipOut.finish()
        }
    }

    fun importAppDataFromZip(context: Context, inputStream: InputStream) {
        val dataDir = context.dataDir
        val canonicalDataDir = dataDir.canonicalPath
        val canonicalDataDirPrefix = if (canonicalDataDir.endsWith(File.separator)) {
            canonicalDataDir
        } else {
            canonicalDataDir + File.separator
        }
        // Note: 'files' directory is omitted because the app does not store persistent user data there
        // that needs backing up, and to avoid system files like profileinstaller_*.dat.
        val allowedDirectories = listOf("databases", "shared_prefs")

        ZipInputStream(inputStream.buffered()).use { zipIn ->
            var entry: ZipEntry? = zipIn.nextEntry
            while (entry != null) {
                val relativePath = entry.name.replace('\\', '/')
                val targetFile = File(dataDir, relativePath)
                val canonicalPath = targetFile.canonicalPath

                // Security check to prevent Zip Slip vulnerability before checking directory allowlist
                if (!entry.isDirectory && canonicalPath.startsWith(canonicalDataDirPrefix)) {
                    val canonicalRelative = canonicalPath.removePrefix(canonicalDataDirPrefix).replace('\\', '/')
                    val topDir = canonicalRelative.substringBefore('/')
                    val fileName = targetFile.name

                    if (canonicalRelative.contains('/') &&
                        topDir in allowedDirectories &&
                        fileName != "webdav_prefs.xml" &&
                        fileName != "billing_prefs.xml" &&
                        fileName != "androidx.work.util.preferences.xml" &&
                        !(topDir == "databases" && fileName.startsWith("androidx.work.workdb")) &&
                        !(topDir == "databases" && SQLITE_AUX_SUFFIXES.any { fileName.endsWith(it) })
                    ) {
                        val isSharedPrefXml = topDir == "shared_prefs" && fileName.endsWith(".xml", ignoreCase = true)
                        if (isSharedPrefXml) {
                            // Preload existing SharedPreferences into memory before overwriting the XML on disk
                            // so sensitivePrefKeys not included in the backup remain preserved.
                            val prefName = fileName.substring(0, fileName.length - 4)
                            context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                        }
                        targetFile.parentFile?.mkdirs()
                        FileOutputStream(targetFile).use { fos ->
                            zipIn.copyTo(fos)
                        }
                        if (topDir == "databases" && isSqliteDatabaseFile(targetFile)) {
                            File("${targetFile.absolutePath}-wal").delete()
                            File("${targetFile.absolutePath}-shm").delete()
                            File("${targetFile.absolutePath}-journal").delete()
                        } else if (isSharedPrefXml) {
                            reloadSharedPreferencesFromXml(context, targetFile)
                        }
                    }
                }
                zipIn.closeEntry()
                entry = zipIn.nextEntry
            }
        }
    }

    private fun reloadSharedPreferencesFromXml(context: Context, xmlFile: File) {
        val prefName = if (xmlFile.name.endsWith(".xml", ignoreCase = true)) {
            xmlFile.name.substring(0, xmlFile.name.length - 4)
        } else {
            xmlFile.name
        }
        try {
            val docBuilder = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
            val doc = FileInputStream(xmlFile).use { fis -> docBuilder.parse(fis) }
            val root = doc.documentElement ?: return

            val prefs = context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            for (key in prefs.all.keys) {
                if (key !in sensitivePrefKeys) {
                    editor.remove(key)
                }
            }

            val children = root.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node.nodeType != org.w3c.dom.Node.ELEMENT_NODE) continue
                val element = node as org.w3c.dom.Element
                val key = element.getAttribute("name")
                if (key.isEmpty() || key in sensitivePrefKeys) continue

                when (element.tagName) {
                    "string" -> editor.putString(key, element.textContent)
                    "int" -> element.getAttribute("value").toIntOrNull()?.let { editor.putInt(key, it) }
                    "long" -> element.getAttribute("value").toLongOrNull()?.let { editor.putLong(key, it) }
                    "float" -> element.getAttribute("value").toFloatOrNull()?.let { editor.putFloat(key, it) }
                    "boolean" -> editor.putBoolean(key, element.getAttribute("value").toBoolean())
                    "set" -> {
                        val setValues = HashSet<String>()
                        val setChildren = element.childNodes
                        for (j in 0 until setChildren.length) {
                            val child = setChildren.item(j)
                            if (child.nodeType == org.w3c.dom.Node.ELEMENT_NODE && child.nodeName == "string") {
                                setValues.add(child.textContent)
                            }
                        }
                        editor.putStringSet(key, setValues)
                    }
                }
            }
            editor.commit()
        } catch (_: Exception) {
            // Best-effort in-memory reload
        }
    }
}
