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

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.Transformation
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.RelativeLayout
import android.widget.ScrollView
import android.widget.TableLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.color.MaterialColors
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.adapter.CategoryAdapter
import com.wirelessalien.android.moviedb.data.CategoryDTO
import com.wirelessalien.android.moviedb.helper.ConfigHelper
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.helper.ThemeHelper
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.PrintWriter
import java.io.StringWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

/**
 * This class handles all the different sorting and filtering on the shows.
 */
class FilterActivity : AppCompatActivity() {

    private var withGenres = ArrayList<Int>()
    private var withoutGenres = ArrayList<Int>()
    private var withTags = ArrayList<String>()
    private var withoutTags = ArrayList<String>()
    private var categoryAdapter: CategoryAdapter? = null
    private var categoryList: MutableList<CategoryDTO>? = null
    private var selectedCountries = ArrayList<String>()
    private val countryMap: MutableMap<String, String> = HashMap()
    private var selectedWatchProviders = ArrayList<String>()
    private val watchProviderMap: MutableMap<String, String> = HashMap()
    private var prefsName = FILTER_PREFERENCES

    companion object {
        const val FILTER_PREFERENCES = "filter_preferences"
        const val FILTER_SORT = "filter_sort"
        const val FILTER_CATEGORIES = "filter_categories"
        const val FILTER_SHOW_MOVIE = "filter_show_movie"
        const val FILTER_DATES = "filter_dates"
        const val FILTER_START_DATE = "filter_start_date"
        const val FILTER_END_DATE = "filter_end_date"
        const val FILTER_WITH_GENRES = "filter_with_genres"
        const val FILTER_WITHOUT_GENRES = "filter_without_genres"
        const val FILTER_WITH_KEYWORDS = "filter_with_keywords"
        const val FILTER_WITHOUT_KEYWORDS = "filter_without_keywords"
        const val FILTER_VOTE_COUNT = "filter_vote_count"
        const val CATEGORY_ORDER = "category_order"
        const val FILTER_NESTED_SORT = "filter_nested_sort"
        const val FILTER_WITH_TAGS = "filter_with_tags"
        const val FILTER_WITHOUT_TAGS = "filter_without_tags"
        const val FILTER_COUNTRIES = "filter_countries"
        const val FILTER_COUNTRY_AND_LOGIC = "filter_country_and_logic"
        const val FILTER_WATCH_PROVIDERS = "filter_watch_providers"
        const val FILTER_WATCH_PROVIDER_LOGIC = "filter_watch_provider_logic"

        private var crashHandlerInstalled = false

        /**
         * Uses Integer.parseInt on all characters in the string (except for splitArg).
         *
         * @param array    the string with integers.
         * @param splitArg the character that separates the integers.
         * @return an ArrayList with integers.
         */
        @JvmStatic
        fun convertStringToIntegerArrayList(array: String?, splitArg: String): ArrayList<Int> {
            val idArrayList = ArrayList<Int>()
            if (array != null && array.length >= 2) {
                val arrayList = array.substring(1, array.length - 1)
                if (arrayList != "") {
                    val ids = arrayList.split(splitArg.toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                    for (id in ids) {
                        idArrayList.add(id.toInt())
                    }
                }
            }

            // An empty ArrayList will be returned if the String is null or shorter than 2 characters.
            return idArrayList
        }

        /**
         * Splits the string into smaller strings and stores them in an ArrayList based on the splitArg.
         *
         * @param array    the string containing the substrings that needs to be split.
         * @param splitArg the character that separates the substrings.
         * @return an ArrayList with strings.
         */
        @JvmStatic
        fun convertStringToArrayList(array: String?, splitArg: String): ArrayList<String>? {
            val arrayList = ArrayList<String>()
            if (array != null && array.length >= 2) {
                val content = array.substring(1, array.length - 1)
                if (content != "") {
                    val items = content.split(splitArg.toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                    Collections.addAll(arrayList, *items)
                }
            }

            // null will be returned if the string did not contain any items.
            if (arrayList.isEmpty()) {
                return null
            }

            return arrayList
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.applyAmoledTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_filter)

        val intent = intent
        val customPrefsName = intent.getStringExtra("prefs_name")
        if (!customPrefsName.isNullOrEmpty()) {
            prefsName = customPrefsName
        }

        if (!crashHandlerInstalled) {
            crashHandlerInstalled = true
            val appContext = applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                val crashLog = StringWriter()
                val printWriter = PrintWriter(crashLog)
                throwable.printStackTrace(printWriter)

                val osVersion = android.os.Build.VERSION.RELEASE
                var appVersion: String? = ""
                try {
                    appVersion = appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
                } catch (e: PackageManager.NameNotFoundException) {
                    e.printStackTrace()
                }

                printWriter.write("\nDevice OS Version: $osVersion")
                printWriter.write("\nApp Version: $appVersion")
                printWriter.close()

                try {
                    val fileName = "Crash_Log.txt"
                    val targetFile = File(appContext.filesDir, fileName)
                    val fileOutputStream = FileOutputStream(targetFile, true)
                    fileOutputStream.write((crashLog.toString() + "\n").toByteArray())
                    fileOutputStream.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }

                if (previousHandler != null) {
                    previousHandler.uncaughtException(thread, throwable)
                } else {
                    android.os.Process.killProcess(android.os.Process.myPid())
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                saveFilterPreferences()
                setResult(RESULT_OK)
                finish()
            }
        })

        // Show different types of sorting depending on the activity that the user came from.
        val watchCategoryButton = findViewById<RadioButton>(R.id.watchCategory)
        if (intent.getBooleanExtra("categories", false)) {
            watchCategoryButton.visibility = View.VISIBLE
            val categoriesLayout = findViewById<LinearLayout>(R.id.categoriesLayout)
            categoriesLayout.visibility = View.VISIBLE
            val categoryRecyclerView = findViewById<RecyclerView>(R.id.categoryRecyclerView)
            categoryRecyclerView.layoutManager = LinearLayoutManager(this)
            initializeCategoryList()
            categoryAdapter = CategoryAdapter(this, categoryList ?: mutableListOf())
            categoryRecyclerView.adapter = categoryAdapter

            val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
                override fun onMove(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder,
                    target: RecyclerView.ViewHolder
                ): Boolean {
                    categoryAdapter?.onItemMove(viewHolder.bindingAdapterPosition, target.bindingAdapterPosition)
                    return true
                }

                override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
            })
            itemTouchHelper.attachToRecyclerView(categoryRecyclerView)
        }

        if (!intent.getBooleanExtra("most_popular", true)) {
            val radioButton = findViewById<RadioButton>(R.id.most_popular)
            radioButton.text = getString(R.string.default_sort)
        }

        if (intent.getBooleanExtra("startDate", false)) {
            val radioButton = findViewById<RadioButton>(R.id.startDate)
            radioButton.visibility = View.VISIBLE
        }

        if (intent.getBooleanExtra("finishDate", false)) {
            val radioButton = findViewById<RadioButton>(R.id.finishDate)
            radioButton.visibility = View.VISIBLE
        }

        if (!intent.getBooleanExtra("dates", true)) {
            val dateViewLayout = findViewById<RelativeLayout>(R.id.dateViewLayout)
            dateViewLayout.visibility = View.GONE
        }

        if (!intent.getBooleanExtra("keywords", true)) {
            val separator = findViewById<View>(R.id.genreViewSeparator)
            val advancedTitle = findViewById<RelativeLayout>(R.id.advancedTitle)

            separator.visibility = View.GONE
            advancedTitle.visibility = View.GONE
        }

        if (!intent.getBooleanExtra("origin_country", false)) {
            val originCountryLayout = findViewById<LinearLayout>(R.id.originCountryLayout)
            val countryViewSeparator = findViewById<View>(R.id.countryViewSeparator)

            originCountryLayout.visibility = View.GONE
            countryViewSeparator.visibility = View.GONE
        }

        if (!intent.getBooleanExtra("watch_provider", false)) {
            val watchProviderLayout = findViewById<LinearLayout>(R.id.watchProviderLayout)

            watchProviderLayout.visibility = View.GONE
        }

        if (!intent.getBooleanExtra("tags", false)) {
            val tagsText = findViewById<TextView>(R.id.tagsText)
            val tagButtons = findViewById<ChipGroup>(R.id.tagButtons)

            tagsText.visibility = View.GONE
            tagButtons.visibility = View.GONE
        }

        val sharedPreferences = getSharedPreferences("GenreList", Context.MODE_PRIVATE)
        val mode = intent.getStringExtra("mode")

        try {
            var genreArray: JSONArray? = null
            if (mode != null) {
                val genreList = sharedPreferences.getString(mode + "GenreJSONArrayList", null)
                if (genreList != null) {
                    genreArray = JSONArray(genreList)
                }
            } else {
                val movieGenreList = sharedPreferences.getString("movieGenreJSONArrayList", null)
                val tvGenreList = sharedPreferences.getString("tvGenreJSONArrayList", null)
                if (movieGenreList != null && tvGenreList != null) {
                    genreArray = concatJSONArray(
                        JSONArray(movieGenreList),
                        JSONArray(tvGenreList)
                    )
                }
            }

            if (genreArray != null) {
                val chipGroup = findViewById<ChipGroup>(R.id.genreButtons)
                for (i in 0 until genreArray.length()) {
                    val genre = genreArray.getJSONObject(i)

                    val chip = Chip(this)
                    chip.text = genre.getString("name")
                    chip.id = genre.getString("id").toInt()
                    chip.isCheckable = false
                    applyChipState(chip, ChipFilterState.NEUTRAL)
                    chip.setOnClickListener { v ->
                        val genreChip = v as Chip
                        val chipId = genreChip.id

                        if (withGenres.contains(chipId)) {
                            withGenres.remove(chipId)
                            if (!withoutGenres.contains(chipId)) {
                                withoutGenres.add(chipId)
                            }
                            applyChipState(genreChip, ChipFilterState.EXCLUDED)
                        } else if (withoutGenres.contains(chipId)) {
                            withoutGenres.remove(chipId)
                            applyChipState(genreChip, ChipFilterState.NEUTRAL)
                        } else {
                            withGenres.add(chipId)
                            applyChipState(genreChip, ChipFilterState.INCLUDED)
                        }
                    }
                    chipGroup.addView(chip)
                }
            }
        } catch (je: JSONException) {
            je.printStackTrace()
        }

        // Initialize Tags
        MovieDatabaseHelper(this).use { dbHelper ->
            val tags = dbHelper.getAllTags()
            val tagsChipGroup = findViewById<ChipGroup>(R.id.tagButtons)
            for (tag in tags) {
                val chip = Chip(this)
                chip.text = tag.name
                chip.tag = tag.name
                chip.isCheckable = false
                applyChipState(chip, ChipFilterState.NEUTRAL)
                chip.setOnClickListener { v ->
                    val tagChip = v as Chip
                    val tagName = tagChip.text.toString()

                    if (withTags.contains(tagName)) {
                        withTags.remove(tagName)
                        if (!withoutTags.contains(tagName)) {
                            withoutTags.add(tagName)
                        }
                        applyChipState(tagChip, ChipFilterState.EXCLUDED)
                    } else if (withoutTags.contains(tagName)) {
                        withoutTags.remove(tagName)
                        applyChipState(tagChip, ChipFilterState.NEUTRAL)
                    } else {
                        withTags.add(tagName)
                        applyChipState(tagChip, ChipFilterState.INCLUDED)
                    }
                }
                tagsChipGroup.addView(chip)
            }
        }

        // Add back button to the activity.
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setHomeButtonEnabled(true)
        }

        // Retrieve preferences from the last time.
        retrieveFilterPreferences()

        if (intent.getBooleanExtra("origin_country", false)) {
            loadCountries()
        }

        if (intent.getBooleanExtra("watch_provider", false)) {
            loadWatchProviders(mode)
        }
    }

    private fun fetchJson(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                reader.readText()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun loadCountries() {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val apiKey = ConfigHelper.getConfigValue(applicationContext, "api_key")
                fetchJson("https://api.themoviedb.org/3/configuration/countries?api_key=$apiKey")
            }

            if (result != null) {
                try {
                    val countriesArray = JSONArray(result)
                    val countryNames: MutableList<String> = ArrayList()
                    for (i in 0 until countriesArray.length()) {
                        val countryObj = countriesArray.getJSONObject(i)
                        val iso = countryObj.getString("iso_3166_1")
                        val name = countryObj.getString("english_name")
                        countryMap[name] = iso
                        countryNames.add(name)
                    }

                    val autoComplete = findViewById<MaterialAutoCompleteTextView>(R.id.countryAutoComplete)
                    val adapter = ArrayAdapter(this@FilterActivity, android.R.layout.simple_dropdown_item_1line, countryNames)
                    autoComplete.setAdapter(adapter)

                    autoComplete.setOnItemClickListener { parent, _, position, _ ->
                        val selectedName = parent.getItemAtPosition(position) as String
                        val selectedIso = countryMap[selectedName]
                        if (selectedIso != null && !selectedCountries.contains(selectedIso)) {
                            selectedCountries.add(selectedIso)
                            addCountryChip(selectedName, selectedIso)
                        }
                        autoComplete.setText("")
                    }

                    // Restore previously selected countries (we need to match ISO back to Name to display properly, but for simplicity we'll just show the ISO if name isn't found easily, though we can search the map)
                    val countryChipGroup = findViewById<ChipGroup>(R.id.countryChipGroup)
                    countryChipGroup.removeAllViews()
                    for (iso in selectedCountries) {
                        var name = iso // Fallback
                        for ((key, value) in countryMap) {
                            if (value == iso) {
                                name = key
                                break
                            }
                        }
                        addCountryChip(name, iso)
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                }
            }
        }
    }

    private enum class ChipFilterState {
        NEUTRAL,
        INCLUDED,
        EXCLUDED
    }

    private fun applyChipState(chip: Chip, state: ChipFilterState) {
        when (state) {
            ChipFilterState.INCLUDED -> {
                val bgColor = MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorPrimaryContainer,
                    ContextCompat.getColor(this, R.color.md_theme_primaryContainer)
                )
                val fgColor = MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorOnPrimaryContainer,
                    ContextCompat.getColor(this, R.color.md_theme_onPrimaryContainer)
                )
                chip.chipBackgroundColor = ColorStateList.valueOf(bgColor)
                chip.setTextColor(fgColor)
                chip.chipStrokeWidth = 0f
                chip.setCloseIconResource(R.drawable.ic_check)
                chip.closeIconTint = ColorStateList.valueOf(fgColor)
                chip.isCloseIconVisible = true
            }

            ChipFilterState.EXCLUDED -> {
                val bgColor = MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorErrorContainer,
                    ContextCompat.getColor(this, R.color.md_theme_errorContainer)
                )
                val fgColor = MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorOnErrorContainer,
                    ContextCompat.getColor(this, R.color.md_theme_onErrorContainer)
                )
                chip.chipBackgroundColor = ColorStateList.valueOf(bgColor)
                chip.setTextColor(fgColor)
                chip.chipStrokeWidth = 0f
                chip.setCloseIconResource(R.drawable.ic_close)
                chip.closeIconTint = ColorStateList.valueOf(fgColor)
                chip.isCloseIconVisible = true
            }

            ChipFilterState.NEUTRAL -> {
                val fgColor = MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorOnSurfaceVariant,
                    ContextCompat.getColor(this, R.color.md_theme_onSurfaceVariant)
                )
                val strokeColor = MaterialColors.getColor(
                    this,
                    com.google.android.material.R.attr.colorOutlineVariant,
                    ContextCompat.getColor(this, R.color.md_theme_outlineVariant)
                )
                chip.chipBackgroundColor = ColorStateList.valueOf(Color.TRANSPARENT)
                chip.setTextColor(fgColor)
                chip.chipStrokeColor = ColorStateList.valueOf(strokeColor)
                chip.chipStrokeWidth = resources.displayMetrics.density
                chip.isCloseIconVisible = false
            }
        }
    }

    private fun addCountryChip(name: String, iso: String) {
        val chipGroup = findViewById<ChipGroup>(R.id.countryChipGroup)
        val chip = Chip(this)
        chip.text = name
        chip.isCloseIconVisible = true
        chip.setOnCloseIconClickListener {
            chipGroup.removeView(chip)
            selectedCountries.remove(iso)
        }
        chipGroup.addView(chip)
    }

    private fun loadWatchProviders(mode: String?) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val apiKey = ConfigHelper.getConfigValue(applicationContext, "api_key")
                val region = Locale.getDefault().country
                val endpoint = if (mode != null && mode == "tv") "tv" else "movie"
                fetchJson("https://api.themoviedb.org/3/watch/providers/$endpoint?api_key=$apiKey&watch_region=$region")
            }

            if (result != null) {
                try {
                    val responseObj = JSONObject(result)
                    val providersArray = responseObj.getJSONArray("results")
                    val providerNames: MutableList<String> = ArrayList()
                    for (i in 0 until providersArray.length()) {
                        val providerObj = providersArray.getJSONObject(i)
                        val providerId = providerObj.getString("provider_id")
                        val providerName = providerObj.getString("provider_name")
                        watchProviderMap[providerName] = providerId
                        providerNames.add(providerName)
                    }

                    val autoComplete = findViewById<MaterialAutoCompleteTextView>(R.id.watchProviderAutoComplete)
                    val adapter = ArrayAdapter(this@FilterActivity, android.R.layout.simple_dropdown_item_1line, providerNames)
                    autoComplete.setAdapter(adapter)

                    autoComplete.setOnItemClickListener { parent, _, position, _ ->
                        val selectedName = parent.getItemAtPosition(position) as String
                        val selectedId = watchProviderMap[selectedName]
                        if (selectedId != null && !selectedWatchProviders.contains(selectedId)) {
                            selectedWatchProviders.add(selectedId)
                            addWatchProviderChip(selectedName, selectedId)
                        }
                        autoComplete.setText("")
                    }

                    // Restore previously selected watch providers
                    val chipGroup = findViewById<ChipGroup>(R.id.watchProviderChipGroup)
                    chipGroup.removeAllViews()
                    for (providerId in selectedWatchProviders) {
                        var name = providerId // Fallback
                        for ((key, value) in watchProviderMap) {
                            if (value == providerId) {
                                name = key
                                break
                            }
                        }
                        addWatchProviderChip(name, providerId)
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun addWatchProviderChip(name: String, id: String) {
        val chipGroup = findViewById<ChipGroup>(R.id.watchProviderChipGroup)
        val chip = Chip(this)
        chip.text = name
        chip.isCloseIconVisible = true
        chip.setOnCloseIconClickListener {
            chipGroup.removeView(chip)
            selectedWatchProviders.remove(id)
        }
        chipGroup.addView(chip)
    }

    private fun initializeCategoryList() {
        val sharedPreferences = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val categoryOrderJson = sharedPreferences.getString(CATEGORY_ORDER, null)
        if (categoryOrderJson != null) {
            val type = object : TypeToken<List<CategoryDTO>>() {}.type
            categoryList = Gson().fromJson(categoryOrderJson, type)
        } else {
            categoryList = ArrayList<CategoryDTO>().apply {
                add(CategoryDTO(getString(R.string.plan_to_watch), "plan_to_watch", false))
                add(CategoryDTO(getString(R.string.watching), "watching", false))
                add(CategoryDTO(getString(R.string.on_hold), "on_hold", false))
                add(CategoryDTO(getString(R.string.dropped), "dropped", false))
                add(CategoryDTO(getString(R.string.watched), "watched", false))
            }
        }
    }

    /**
     * Concatenates multiple JSONArrays.
     * @param arrays the arrays to concatenate.
     * @return the concatenated array.
     * @throws JSONException if there is a problem retrieving an item from the JSONArray.
     */
    @Throws(JSONException::class)
    private fun concatJSONArray(vararg arrays: JSONArray): JSONArray {
        val concatenatedArray = JSONArray()
        for (array in arrays) {
            for (i in 0 until array.length()) {
                val item = array.get(i)
                if (!isDuplicate(concatenatedArray, item)) {
                    concatenatedArray.put(item)
                }
            }
        }

        return concatenatedArray
    }

    /**
     * Checks if the item is already in the array.
     * @param array the array to be checked.
     * @param item the item that is a potential duplicate.
     * @return whether or not the item is already in the array.
     * @throws JSONException if there is a problem retrieving an item from the JSONArray.
     */
    @Throws(JSONException::class)
    private fun isDuplicate(array: JSONArray, item: Any): Boolean {
        for (i in 0 until array.length()) {
            val existing = array.get(i)
            when {
                item is String && existing is String -> {
                    if (existing == item) return true
                }
                item is JSONObject && existing is JSONObject -> {
                    if (item.has("id") && !item.isNull("id") && existing.has("id") && !existing.isNull("id")) {
                        if (existing.optString("id") == item.optString("id")) return true
                    } else if (existing.toString() == item.toString()) {
                        return true
                    }
                }
                existing == item -> return true
            }
        }

        return false
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            saveFilterPreferences()
            setResult(RESULT_OK)
            this.finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    /**
     * Replace all current filter preferences with the new ones (which can be equal to the old value).
     */
    private fun saveFilterPreferences() {
        val sharedPreferences = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val prefsEditor = sharedPreferences.edit()

        // Save all settings
        prefsEditor.putString(FILTER_WITH_GENRES, withGenres.toString())

        prefsEditor.putString(FILTER_WITHOUT_GENRES, withoutGenres.toString())

        prefsEditor.putString(FILTER_WITH_TAGS, withTags.toString())
        prefsEditor.putString(FILTER_WITHOUT_TAGS, withoutTags.toString())

        prefsEditor.putString(
            FILTER_SORT, getSelectedRadioButton(
                findViewById(R.id.sortSelection)
            )
        )

        categoryAdapter?.let { adapter ->
            val selectedCategories = ArrayList<String>()
            for (category in adapter.categoryList) {
                if (category.isChecked) {
                    selectedCategories.add(category.tag)
                }
            }
            prefsEditor.putString(FILTER_CATEGORIES, selectedCategories.toString())
            prefsEditor.putString(CATEGORY_ORDER, Gson().toJson(adapter.categoryList))
        }

        prefsEditor.putString(
            FILTER_SHOW_MOVIE, getSelectedCheckBoxes(
                findViewById(R.id.movieCheckBox),
                findViewById(R.id.tvCheckBox)
            ).toString()
        )

        prefsEditor.putString(
            FILTER_DATES, getSelectedCheckBox(
                findViewById(R.id.theaterCheckBox),
                findViewById(R.id.twoDatesCheckBox)
            )
        )

        val withKeywords = findViewById<EditText>(R.id.withKeywords)
        val withoutKeywords = findViewById<EditText>(R.id.withoutKeywords)
        val voteCountMin = findViewById<EditText>(R.id.voteCountMin)

        prefsEditor.putString(FILTER_WITH_KEYWORDS, withKeywords.text.toString())
        prefsEditor.putString(FILTER_WITHOUT_KEYWORDS, withoutKeywords.text.toString())
        prefsEditor.putString(FILTER_VOTE_COUNT, voteCountMin.text.toString())

        val nestedSortingSwitch = findViewById<MaterialSwitch>(R.id.nestedSortingSwitch)
        prefsEditor.putBoolean(FILTER_NESTED_SORT, nestedSortingSwitch.isChecked)

        prefsEditor.putString(FILTER_COUNTRIES, selectedCountries.toString())
        val countryLogicSwitch = findViewById<MaterialSwitch>(R.id.countryLogicSwitch)
        prefsEditor.putBoolean(FILTER_COUNTRY_AND_LOGIC, countryLogicSwitch.isChecked)

        prefsEditor.putString(FILTER_WATCH_PROVIDERS, selectedWatchProviders.toString())
        val watchProviderLogicSwitch = findViewById<MaterialSwitch>(R.id.watchProviderLogicSwitch)
        prefsEditor.putBoolean(FILTER_WATCH_PROVIDER_LOGIC, watchProviderLogicSwitch.isChecked)

        prefsEditor.apply()
    }

    /**
     * Only one of the checkboxes may be selected.
     *
     * @param checkBoxes the checkboxes that needs to be iterated through.
     * @return the tag of the checkbox that is checked.
     */
    private fun getSelectedCheckBox(vararg checkBoxes: CheckBox): String? {
        for (checkBox in checkBoxes) {
            if (checkBox.isChecked) {
                return checkBox.tag.toString()
            }
        }

        return null
    }

    /**
     * Checks which CheckBoxes are selected.
     *
     * @param checkBoxes the CheckBoxes that need to be checked.
     * @return an ArrayList with the tags of all selected CheckBoxes.
     */
    private fun getSelectedCheckBoxes(vararg checkBoxes: CheckBox): ArrayList<String> {
        val checkBoxArray = ArrayList<String>()
        for (checkBox in checkBoxes) {
            if (checkBox.isChecked) {
                checkBoxArray.add(checkBox.tag.toString())
            }
        }

        return checkBoxArray
    }

    /**
     * Checks which RadioButton is selected.
     *
     * @param radioGroup the group containing all the RadioButtons.
     * @return the RadioButton that is selected.
     */
    private fun getSelectedRadioButton(radioGroup: RadioGroup): String? {
        return if (radioGroup.checkedRadioButtonId != -1) {
            val id = radioGroup.checkedRadioButtonId
            val radioButton = radioGroup.findViewById<RadioButton>(id)
            radioButton.tag.toString()
        } else {
            null
        }
    }

    /**
     * Check the RadioButton that has a certain tag.
     *
     * @param tag        the tag that the RadioButton has (if any).
     * @param radioGroup the group of RadioButtons with the designated RadioButton.
     */
    private fun selectRadioButtonByTag(tag: String, radioGroup: RadioGroup) {
        val count = radioGroup.childCount
        for (i in 0 until count) {
            val view = radioGroup.getChildAt(i)
            if (view is RadioButton) {
                if (view.tag.toString() == tag) {
                    radioGroup.check(view.id)
                }
            }
        }
    }

    /**
     * Check the CheckBoxes that have certain tags.
     *
     * @param arrayList the list of different tags.
     * @param parent    the parent containing all the designated CheckBoxes.
     */
    private fun selectCheckBoxByTag(arrayList: ArrayList<String>?, parent: ViewGroup) {
        val count = parent.childCount
        for (i in 0 until count) {
            val checkBox = parent.getChildAt(i) as CheckBox
            if (arrayList != null && arrayList.contains(checkBox.tag.toString())) {
                checkBox.isChecked = true
            }
        }
    }

    /**
     * Retrieve all preferences needed by the filter
     * and load them in their respective UI elements
     */
    @SuppressLint("SetTextI18n")
    private fun retrieveFilterPreferences() {
        val sharedPreferences = getSharedPreferences(prefsName, Context.MODE_PRIVATE)

        withGenres = convertStringToIntegerArrayList(sharedPreferences.getString(FILTER_WITH_GENRES, null), ", ")
        withoutGenres = convertStringToIntegerArrayList(sharedPreferences.getString(FILTER_WITHOUT_GENRES, null), ", ")

        withTags = convertStringToArrayList(sharedPreferences.getString(FILTER_WITH_TAGS, null), ", ") ?: ArrayList()
        withoutTags = convertStringToArrayList(sharedPreferences.getString(FILTER_WITHOUT_TAGS, null), ", ") ?: ArrayList()

        // Select the criterion to sort by.
        val sortTag = sharedPreferences.getString(FILTER_SORT, null)
        // Select the default button.
        selectRadioButtonByTag(sortTag ?: "most_popular", findViewById(R.id.sortSelection))

        // Select the categories to filter (if any) the local database on.
        val categoriesTags = sharedPreferences.getString(FILTER_CATEGORIES, null)
        val currentCategories = categoryList
        if (currentCategories != null && categoriesTags != null && categoriesTags != "[]") {
            val categoryTagArray = convertStringToArrayList(categoriesTags, ", ")
            for (category in currentCategories) {
                if (categoryTagArray != null && categoryTagArray.contains(category.tag)) {
                    category.isChecked = true
                }
            }
        }

        val showMovieTag = sharedPreferences.getString(FILTER_SHOW_MOVIE, "") ?: ""
        var showMovieTagList = ArrayList<String>()

        if (showMovieTag.isEmpty() || showMovieTag == "[]" || (showMovieTag.contains("movie") && showMovieTag.contains("tv"))) {
            showMovieTagList.add("movie")
            showMovieTagList.add("tv")
        } else {
            showMovieTagList = convertStringToArrayList(showMovieTag, ", ") ?: ArrayList()
        }
        selectCheckBoxByTag(showMovieTagList, findViewById(R.id.mediaCheckBoxesLayout))

        // Select the dates that the shows were filtered on last time (if any).
        val dateTag = sharedPreferences.getString(FILTER_DATES, null)
        if (dateTag != null) {
            val checkBox: CheckBox = if (dateTag == "in_theater") {
                findViewById(R.id.theaterCheckBox)
            } else {
                findViewById(R.id.twoDatesCheckBox)
            }
            checkBox.isChecked = true
        }

        // Retrieve the starting date (if any).
        val startDate = sharedPreferences.getString(FILTER_START_DATE, null)
        if (startDate != null) {
            val button = findViewById<Button>(R.id.startDateButton)
            // TODO: Set the date in the user locale.
            button.text = startDate
        }

        // Retrieve the end date (if any).
        val endDate = sharedPreferences.getString(FILTER_END_DATE, null)
        val button = findViewById<Button>(R.id.endDateButton)
        if (endDate != null) {
            // TODO: Set the date in the user locale.
            button.text = endDate
        } else {
            // Set the date to 2000.
            // TODO: Set the date in the user locale.
            button.text = ""
        }

        // If any genres were included last time, select them as included in advance.
        for (i in withGenres.indices) {
            val id = withGenres[i]

            val genreChip = findViewById<Chip>(id)
            if (genreChip != null) {
                applyChipState(genreChip, ChipFilterState.INCLUDED)
            }
        }

        // If any genres were excluded last time, select them as excluded in advance.
        withoutGenres.removeAll(withGenres.toSet())
        for (i in withoutGenres.indices) {
            val id = withoutGenres[i]

            val genreChip = findViewById<Chip>(id)
            if (genreChip != null) {
                applyChipState(genreChip, ChipFilterState.EXCLUDED)
            }
        }

        // If any tags were included last time
        run {
            val tagsChipGroup = findViewById<ChipGroup>(R.id.tagButtons)
            for (tag in withTags) {
                val tagChip = tagsChipGroup.findViewWithTag<Chip>(tag)
                if (tagChip != null) {
                    applyChipState(tagChip, ChipFilterState.INCLUDED)
                }
            }
        }

        // If any tags were excluded last time
        run {
            withoutTags.removeAll(withTags.toSet())
            val tagsChipGroup = findViewById<ChipGroup>(R.id.tagButtons)
            for (tag in withoutTags) {
                val tagChip = tagsChipGroup.findViewWithTag<Chip>(tag)
                if (tagChip != null) {
                    applyChipState(tagChip, ChipFilterState.EXCLUDED)
                }
            }
        }

        // Load the included keywords in the EditText (if any).
        val withKeywords = sharedPreferences.getString(FILTER_WITH_KEYWORDS, null)
        if (withKeywords != null) {
            val withKeywordsView = findViewById<EditText>(R.id.withKeywords)
            withKeywordsView.setText(withKeywords)
        }

        // Load the excluded keywords in the EditText (if any).
        val withoutKeywords = sharedPreferences.getString(FILTER_WITHOUT_KEYWORDS, null)
        if (withoutKeywords != null) {
            val withoutKeywordsView = findViewById<EditText>(R.id.withoutKeywords)
            withoutKeywordsView.setText(withoutKeywords)
        }

        val voteCountMin = sharedPreferences.getString(FILTER_VOTE_COUNT, null)
        if (voteCountMin != null) {
            val voteCountMinView = findViewById<EditText>(R.id.voteCountMin)
            voteCountMinView.setText(voteCountMin)
        }

        val nestedSortingSwitch = findViewById<MaterialSwitch>(R.id.nestedSortingSwitch)
        nestedSortingSwitch.isChecked = sharedPreferences.getBoolean(FILTER_NESTED_SORT, false)

        selectedCountries = convertStringToArrayList(sharedPreferences.getString(FILTER_COUNTRIES, null), ", ") ?: ArrayList()

        val countryLogicSwitch = findViewById<MaterialSwitch>(R.id.countryLogicSwitch)
        countryLogicSwitch.isChecked = sharedPreferences.getBoolean(FILTER_COUNTRY_AND_LOGIC, false)

        selectedWatchProviders = convertStringToArrayList(sharedPreferences.getString(FILTER_WATCH_PROVIDERS, null), ", ") ?: ArrayList()

        val watchProviderLogicSwitch = findViewById<MaterialSwitch>(R.id.watchProviderLogicSwitch)
        watchProviderLogicSwitch.isChecked = sharedPreferences.getBoolean(FILTER_WATCH_PROVIDER_LOGIC, false)
    }

    /**
     * Shows or hides the selection of two dates.
     *
     * @param view the CheckBox view that was selected.
     */
    fun checkBoxSelected(view: View) {
        val theaterCheckBox = findViewById<CheckBox>(R.id.theaterCheckBox)
        val twoDatesCheckBox = findViewById<CheckBox>(R.id.twoDatesCheckBox)

        val tableLayout = findViewById<TableLayout>(R.id.dateDetailsLayout)
        if (view.id == twoDatesCheckBox.id) {
            if (twoDatesCheckBox.isChecked) {
                // If the other CheckBox is selected, deselect it.
                if (theaterCheckBox.isChecked) {
                    theaterCheckBox.isChecked = false
                }

                // Make the Views to choose the date visible.
                tableLayout.visibility = View.VISIBLE
            } else {
                // Make the Views to choose the date invisible.
                tableLayout.visibility = View.GONE
            }
        } else {
            // If the other CheckBox is selected, deselect it.
            if (twoDatesCheckBox.isChecked) {
                twoDatesCheckBox.isChecked = false

                // Also make the Views to choose the date invisible.
                tableLayout.visibility = View.GONE
            }
        }
    }

    /**
     * Creates a DatePicker on button press.
     *
     * @param view the button that is being pressed.
     */
    fun selectDate(view: View) {
        val builder = MaterialDatePicker.Builder.datePicker()
        builder.setTitleText("Select a date")

        val sharedPreferences = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val prefsEditor = sharedPreferences.edit()

        // Retrieve the date from SharedPreferences and set it in the DatePicker.
        if (view.tag == "start_date") {
            val startDate = sharedPreferences.getString(FILTER_START_DATE, null)
            if (startDate != null) {
                builder.setSelection(parseDateToMillis(startDate))
            }
        } else if (view.tag == "end_date") {
            val endDate = sharedPreferences.getString(FILTER_END_DATE, null)
            if (endDate != null) {
                builder.setSelection(parseDateToMillis(endDate))
            }
        }

        val datePicker = builder.build()
        datePicker.addOnPositiveButtonClickListener { selection ->
            val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dateFormat = simpleDateFormat.format(Date(selection))

            if (view.tag == "start_date") {
                prefsEditor.putString(FILTER_START_DATE, dateFormat)
                val button = findViewById<Button>(R.id.startDateButton)
                button.text = dateFormat
            } else {
                prefsEditor.putString(FILTER_END_DATE, dateFormat)
                val button = findViewById<Button>(R.id.endDateButton)
                button.text = dateFormat
            }

            prefsEditor.apply()
        }

        datePicker.show(supportFragmentManager, datePicker.toString())
    }

    private fun parseDateToMillis(date: String): Long {
        val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return try {
            val parsedDate = simpleDateFormat.parse(date)
            parsedDate?.time ?: 0L
        } catch (e: ParseException) {
            e.printStackTrace()
            0L
        }
    }

    /**
     * Hide the advanced view with an animation.
     */
    fun collapseAdvanced(view: View) {
        val advancedView = findViewById<RelativeLayout>(R.id.advancedView)
        val collapseIcon = findViewById<ImageView>(R.id.collapseIcon)

        if (advancedView.visibility == View.GONE) {
            expandAnimation(advancedView)
            collapseIcon.setImageResource(R.drawable.ic_keyboard_arrow_up)
        } else {
            collapseAnimation(advancedView)
            collapseIcon.setImageResource(R.drawable.ic_keyboard_arrow_down)
        }
    }

    /**
     * The animation that hides the view.
     *
     * @param view the view that is being hidden.
     */
    private fun collapseAnimation(view: View) {
        val initialHeight = view.measuredHeight

        // Decrease the height of the view until zero over the given time.
        val collapse = object : Animation() {
            override fun applyTransformation(interpolatedTime: Float, t: Transformation) {
                if (interpolatedTime == 1f) {
                    view.visibility = View.GONE
                } else {
                    view.layoutParams.height = initialHeight - (initialHeight * interpolatedTime).toInt()
                    view.requestLayout()
                }
            }

            override fun willChangeBounds(): Boolean {
                return super.willChangeBounds()
            }
        }

        collapse.duration = (initialHeight / view.context.resources.displayMetrics.density).toInt().toLong()
        view.startAnimation(collapse)
    }

    /**
     * The animation that shows the view.
     *
     * @param view the view that is to be shown.
     */
    private fun expandAnimation(view: View) {
        view.measure(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val targetHeight = view.measuredHeight

        view.layoutParams.height = 1
        view.visibility = View.VISIBLE

        // Slowly increases the height until the target height is reached over a given time.
        val expand = object : Animation() {
            override fun applyTransformation(interpolatedTime: Float, t: Transformation) {
                if (interpolatedTime == 1f) {
                    view.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    val scrollView = findViewById<ScrollView>(R.id.scrollView)
                    scrollView.scrollTo(0, scrollView.height)
                } else {
                    view.layoutParams.height = (targetHeight * interpolatedTime).toInt()
                }

                view.requestLayout()
            }

            override fun willChangeBounds(): Boolean {
                return super.willChangeBounds()
            }
        }

        expand.duration = (targetHeight / view.context.resources.displayMetrics.density).toInt().toLong()
        view.startAnimation(expand)
    }
}
