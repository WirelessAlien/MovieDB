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
package com.wirelessalien.android.moviedb.fragment

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import androidx.core.content.ContextCompat
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.view.MenuProvider
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import info.appdev.charting.data.PieData
import info.appdev.charting.data.PieDataSet
import info.appdev.charting.data.PieEntry
import info.appdev.charting.data.BarData
import info.appdev.charting.data.BarDataSet
import info.appdev.charting.data.BarEntry
import info.appdev.charting.data.BarEntryFloat
import info.appdev.charting.components.Legend
import info.appdev.charting.components.XAxis
import info.appdev.charting.formatter.IAxisValueFormatter
import info.appdev.charting.components.AxisBase
import info.appdev.charting.charts.BarChart
import android.graphics.Color
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.transition.platform.MaterialSharedAxis
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.android.material.textfield.TextInputEditText
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.activity.CsvImportActivity
import com.wirelessalien.android.moviedb.activity.DetailActivity
import com.wirelessalien.android.moviedb.activity.ExportActivity
import com.wirelessalien.android.moviedb.activity.FilterActivity
import com.wirelessalien.android.moviedb.activity.ImportActivity
import com.wirelessalien.android.moviedb.activity.MainActivity
import com.wirelessalien.android.moviedb.adapter.ShowBaseAdapter
import com.wirelessalien.android.moviedb.activity.TaggedListActivity
import com.wirelessalien.android.moviedb.data.CategoryDTO
import com.wirelessalien.android.moviedb.data.ChipInfo
import com.wirelessalien.android.moviedb.data.Tag
import com.wirelessalien.android.moviedb.databinding.ActivityMainBinding
import com.wirelessalien.android.moviedb.databinding.BottomSheetTagsBinding
import com.wirelessalien.android.moviedb.databinding.DialogEpisodeDataExpBinding
import com.wirelessalien.android.moviedb.databinding.DialogProgressIndicatorBinding
import com.wirelessalien.android.moviedb.databinding.DialogSwitchBinding
import com.wirelessalien.android.moviedb.databinding.DialogTraktSyncMinimalBinding
import com.wirelessalien.android.moviedb.databinding.FragmentSavedBinding
import com.wirelessalien.android.moviedb.databinding.FragmentSavedSetupBinding
import com.wirelessalien.android.moviedb.databinding.WatchSummaryBinding
import com.wirelessalien.android.moviedb.helper.ConfigHelper
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.JustifyContent
import com.google.android.flexbox.FlexWrap
import com.wirelessalien.android.moviedb.helper.EpisodeReminderDatabaseHelper
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.listener.AdapterDataChangedListener
import com.wirelessalien.android.moviedb.tmdb.GetTmdbDetailsSaved
import com.wirelessalien.android.moviedb.simkl.SimklAutoSyncManager
import com.wirelessalien.android.moviedb.trakt.TraktAutoSyncManager
import com.wirelessalien.android.moviedb.work.GetTmdbTvDetailsWorker
import com.wirelessalien.android.moviedb.work.SimklAutoSyncWorker
import com.wirelessalien.android.moviedb.work.TktAutoSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 *
 * Shows the shows that are stored in the local database.
 */
class ListFragment : BaseFragment(), AdapterDataChangedListener {
    private val REQUEST_CODE_ASK_PERMISSIONS_EXPORT = 123
    private val REQUEST_CODE_ASK_PERMISSIONS_IMPORT = 124
    private var usedFilter = false
    private lateinit var mDatabase: SQLiteDatabase
    private val client = com.wirelessalien.android.moviedb.NetworkClient.client
    private lateinit var mDatabaseHelper: MovieDatabaseHelper
    private lateinit var epDbHelper: EpisodeReminderDatabaseHelper
    private var mLayoutManagerState: Parcelable? = null
    private var tmdbApiKey: String? = null
    private var accessToken: String? = null
    private var clientId: String? = null
    private val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private lateinit var filterActivityResultLauncher: ActivityResultLauncher<Intent>
    private lateinit var binding: FragmentSavedBinding
    private lateinit var activityBinding: ActivityMainBinding
    private lateinit var chipInfos: MutableList<ChipInfo>
    private val gson = Gson()

    override fun onAdapterDataChangedListener(isFullAppData: Boolean) {
        updateShowViewAdapter()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterTransition = MaterialSharedAxis(MaterialSharedAxis.X, true)
        exitTransition = MaterialSharedAxis(MaterialSharedAxis.X, false)
        epDbHelper = EpisodeReminderDatabaseHelper(requireContext().applicationContext)
        mDatabaseHelper = MovieDatabaseHelper(requireContext().applicationContext)
        tmdbApiKey = ConfigHelper.getConfigValue(requireContext(), "api_key")
        accessToken = preferences.getString("trakt_access_token", null)
        clientId = ConfigHelper.getConfigValue(requireContext(), "client_id")
        filterActivityResultLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                usedFilter = true
                mLayoutManagerState = null
                filterAdapter()
                updateShowViewAdapter()
            }
        }

        mShowArrayList = ArrayList()
        mUpcomingArrayList = ArrayList()
        mShowGenreList = HashMap()
        mShowView = RecyclerView(requireContext())
        preferences = PreferenceManager.getDefaultSharedPreferences(requireActivity())

        lifecycleScope.launch {
            loadInitialData()
            if (preferences.getBoolean(PERSISTENT_FILTERING_PREFERENCE, false)) {
                filterAdapter()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentSavedBinding.inflate(inflater, container, false)
        val fragmentView = binding.root
        activityBinding = (activity as MainActivity).getBinding()
        activityBinding.fab.setImageResource(R.drawable.ic_filter_list)
        activityBinding.fab.isEnabled = true
        activityBinding.fab.setOnClickListener {
            val intent = Intent(requireContext().applicationContext, FilterActivity::class.java)
            intent.putExtra("prefs_name", FilterActivity.FILTER_PREFERENCES)
            intent.putExtra("categories", true)
            intent.putExtra("most_popular", false)
            intent.putExtra("dates", false)
            intent.putExtra("keywords", false)
            intent.putExtra("startDate", true)
            intent.putExtra("finishDate", true)            
            intent.putExtra("account", false)
            intent.putExtra("tags", true)
            intent.putExtra("origin_country", false)
            intent.putExtra("watch_provider", false)
            filterActivityResultLauncher.launch(intent)
        }

        activityBinding.fab2.setImageResource(R.drawable.ic_sell)
        activityBinding.fab2.visibility = View.VISIBLE
        activityBinding.fab2.isEnabled = true
        activityBinding.fab2.setOnClickListener {
            startActivity(Intent(requireContext(), TaggedListActivity::class.java))
        }

        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshData()
        }
        showShowList(fragmentView)

        setupMediaTypeChips()
        binding.settingsButton.setOnClickListener {
            val dialog = ChipManagementDialogFragment(chipInfos) { updatedChips ->
                saveChipOrder(updatedChips)
                applyChipOrder()
            }
            dialog.show(parentFragmentManager, "ChipManagementDialog")
        }

        return fragmentView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_search, menu)
                menuInflater.inflate(R.menu.database_menu, menu)
                menuInflater.inflate(R.menu.tkt_auto_sync_menu, menu)
            }

            override fun onMenuItemSelected (menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {

                    R.id.action_wrapped -> {
                        val appContext = context?.applicationContext ?: return true
                        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                        val targetYear = if (currentYear >= 2026) currentYear else 2026
                        viewLifecycleOwner.lifecycleScope.launch {
                            val hasData = withContext(Dispatchers.IO) {
                                com.wirelessalien.android.moviedb.helper.WrappedHelper(appContext).hasDataForYear(targetYear)
                            }
                            val safeContext = context ?: return@launch
                            if (!isAdded) return@launch
                            if (hasData) {
                                val intent = Intent(safeContext, com.wirelessalien.android.moviedb.activity.YearWrappedActivity::class.java).apply {
                                    putExtra("year", targetYear)
                                }
                                startActivity(intent)
                            } else {
                                Toast.makeText(
                                    safeContext,
                                    getString(R.string.wrapped_no_data, targetYear),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        true
                    }

                    R.id.action_search -> {
                        activityBinding.searchView.show()
                        true
                    }

                    R.id.action_export -> {
                        // Handle export action
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            if (ActivityCompat.checkSelfPermission(
                                    requireContext(),
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                ActivityCompat.requestPermissions(
                                    requireActivity(),
                                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                                    REQUEST_CODE_ASK_PERMISSIONS_EXPORT
                                )
                            } else {
                                val intent = Intent(requireContext().applicationContext, ExportActivity::class.java)
                                startActivity(intent)
                            }
                        } else {
                            val intent = Intent(requireContext().applicationContext, ExportActivity::class.java)
                            startActivity(intent)
                        }
                        true
                    }

                    R.id.action_import -> {
                        // Handle import action
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            if (ActivityCompat.checkSelfPermission(
                                    requireContext(),
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                ActivityCompat.requestPermissions(
                                    requireActivity(),
                                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                                    REQUEST_CODE_ASK_PERMISSIONS_IMPORT
                                )
                            } else {
                                val intent = Intent(requireContext().applicationContext, ImportActivity::class.java)
                                startActivity(intent)
                            }
                        } else {
                            val intent = Intent(requireContext().applicationContext, ImportActivity::class.java)
                            startActivity(intent)
                        }
                        true
                    }

                    R.id.action_external_import -> {
                        val intent = Intent(requireContext().applicationContext, CsvImportActivity::class.java)
                        startActivity(intent)
                        true
                    }

                    R.id.action_auto_sync -> {
                        showAutoSyncDialog()
                        true
                    }

                    R.id.action_fetch_tmdb_data -> {
                        showTmdbDetailsExplanationDialog()
                        true
                    }

                    R.id.action_stats -> {
                        showWatchSummaryDialog()
                        true
                    }
                    
                    R.id.action_bulk_tags -> {
                        startActivity(Intent(requireContext(), com.wirelessalien.android.moviedb.activity.BulkTagActivity::class.java))
                        true
                    }

                    R.id.action_fix_dates -> {
                        showFixDatesBottomSheet()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        val dialogShown = preferences.getBoolean("quick_access_dialog_shown", false)
        if (!dialogShown) {
            showQuickAccessBottomSheet()
        }

        val badDatesChecked = preferences.getBoolean("bad_dates_auto_checked", false)
        if (!badDatesChecked) {
            preferences.edit { putBoolean("bad_dates_auto_checked", true) }
            val badDates = mDatabaseHelper.getBadDates()
            if (badDates.isNotEmpty()) {
                showFixDatesBottomSheet()
            }
        }
    }

    private fun setChipsEnabled(enabled: Boolean) {
        for (i in 0 until binding.chipGroup.childCount) {
            val chip = binding.chipGroup.getChildAt(i) as Chip
            chip.isEnabled = enabled
        }
        binding.settingsButton.isEnabled = enabled
    }

    private suspend fun loadInitialData() {
        withContext(Dispatchers.Main) {
            setChipsEnabled(false)
            binding.shimmerFrameLayout1.visibility = View.VISIBLE
            binding.shimmerFrameLayout1.startShimmer()
            mShowAdapter.updateData(ArrayList())
        }

        val shows = withContext(Dispatchers.IO) {
            getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", null)
        }
        val upcomingContent = withContext(Dispatchers.IO) {
            loadUpcomingContent()
        }

        withContext(Dispatchers.Main) {
            mShowArrayList = shows
            mUpcomingArrayList = upcomingContent
            mShowAdapter.updateData(mShowArrayList)

            if (!mSearchView) {
                mShowView.adapter = mShowAdapter
                if (usedFilter) {
                    filterAdapter()
                }
            }
            binding.shimmerFrameLayout1.stopShimmer()
            binding.shimmerFrameLayout1.visibility = View.GONE
            setChipsEnabled(true)
        }
    }

    private fun loadUpcomingContent(): ArrayList<JSONObject> {
        val upcomingContent = ArrayList<JSONObject>()
        val epDb = epDbHelper.readableDatabase
        val movieDb = mDatabaseHelper.readableDatabase
        val projection = arrayOf(
            EpisodeReminderDatabaseHelper.COLUMN_MOVIE_ID,
            EpisodeReminderDatabaseHelper.COLUMN_DATE,
            EpisodeReminderDatabaseHelper.COL_TYPE,
            EpisodeReminderDatabaseHelper.COL_SEASON,
            EpisodeReminderDatabaseHelper.COLUMN_NAME,
            EpisodeReminderDatabaseHelper.COLUMN_EPISODE_NUMBER
        )
        epDb.query(
            EpisodeReminderDatabaseHelper.TABLE_EPISODE_REMINDERS,
            projection,
            null,
            null,
            null,
            null,
            "${EpisodeReminderDatabaseHelper.COLUMN_DATE} ASC"
        ).use { epCursor ->
            while (epCursor.moveToNext()) {
                val movieId = epCursor.getInt(epCursor.getColumnIndexOrThrow(EpisodeReminderDatabaseHelper.COLUMN_MOVIE_ID))
                val movieProjection = arrayOf(
                    MovieDatabaseHelper.COLUMN_MOVIES_ID,
                    MovieDatabaseHelper.COLUMN_PERSONAL_RATING,
                    MovieDatabaseHelper.COLUMN_RATING,
                    MovieDatabaseHelper.COLUMN_IMAGE,
                    MovieDatabaseHelper.COLUMN_ICON,
                    MovieDatabaseHelper.COLUMN_TITLE,
                    MovieDatabaseHelper.COLUMN_SUMMARY,
                    MovieDatabaseHelper.COLUMN_GENRES_IDS,
                    MovieDatabaseHelper.COLUMN_MOVIE
                )
                movieDb.query(
                    MovieDatabaseHelper.TABLE_MOVIES,
                    movieProjection,
                    "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ?",
                    arrayOf(movieId.toString()),
                    null,
                    null,
                    null
                ).use { movieCursor ->
                    if (movieCursor.moveToFirst()) {
                        val isMovie = movieCursor.getInt(movieCursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE)) == 1
                        val upcomingType = epCursor.getString(epCursor.getColumnIndexOrThrow(EpisodeReminderDatabaseHelper.COL_TYPE))

                        if (isMovie && upcomingType == EPISODE) {
                            // Skip this entry
                        } else {
                            createMovieDetails(movieCursor, epCursor)?.let {
                                upcomingContent.add(it)
                            }
                        }
                    }
                }
            }
        }
        return upcomingContent
    }

    private fun showTmdbDetailsExplanationDialog() {
        val binding = DialogEpisodeDataExpBinding.inflate(LayoutInflater.from(context))

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.get_tmdb_progress_data))
            .setView(binding.root)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                showTmdbDetailsDialog()
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                dialog.dismiss()
            }
            .setNeutralButton(getString(R.string.schedule_update)) { dialog, _ ->
                showScheduleUpdateDialog()
                dialog.dismiss()
            }
            .show()
    }

    private fun showScheduleUpdateDialog() {
        val binding = DialogSwitchBinding.inflate(LayoutInflater.from(context))
        val workManager = WorkManager.getInstance(requireContext())
        val switchState = MutableLiveData(false)

        // Check if the worker is running
        workManager.getWorkInfosForUniqueWorkLiveData("monthlyTvShowUpdateWorker")
            .observe(viewLifecycleOwner) { workInfoList ->
                val isRunning = workInfoList?.any { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING } == true
                switchState.value = isRunning
            }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.schedule_monthly_update))
            .setView(binding.root)
            .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                if (switchState.value == true) {
                    scheduleMonthlyTvShowUpdate()
                } else {
                    workManager.cancelUniqueWork("monthlyTvShowUpdateWorker")
                }
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        binding.switchEnableUpdate.apply {
            switchState.observe(viewLifecycleOwner) { isChecked = it }
            setOnCheckedChangeListener { _, isChecked ->
                switchState.value = isChecked
            }
        }

        dialog.show()
    }

    private fun scheduleMonthlyTvShowUpdate() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val monthlyWorkRequest =
            PeriodicWorkRequestBuilder<GetTmdbTvDetailsWorker>(30, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()

        WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "monthlyTvShowUpdateWorker",
            ExistingPeriodicWorkPolicy.KEEP,
            monthlyWorkRequest
        )
    }

    private fun showTmdbDetailsDialog() {
        val binding = DialogProgressIndicatorBinding.inflate(LayoutInflater.from(context))
        var job: Job? = null

        val tmdbDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.fetching_episode_data))
            .setView(binding.root)
            .setCancelable(false)
            .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                job?.cancel()
                dialog.dismiss()
            }
            .show()

        job = lifecycleScope.launch {
            val getTmdbDetails = GetTmdbDetailsSaved(requireContext(), tmdbApiKey ?: "")
            getTmdbDetails.fetchAndSaveTmdbDetails { showTitle, progress ->
                lifecycleScope.launch(Dispatchers.Main) {
                    binding.progressText.text = getString(R.string.fetching_show_data, showTitle)
                    binding.progressIndicator.progress = progress
                }
            }
            tmdbDialog.dismiss()
            updateShowViewAdapter()
        }
    }

    private fun showFixDatesBottomSheet() {
        val badDates = mDatabaseHelper.getBadDates()
        if (badDates.isEmpty()) {
            Toast.makeText(
                requireContext(),
                getString(R.string.no_dates_need_fixing),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val binding = com.wirelessalien.android.moviedb.databinding.BottomSheetFixDatesBinding.inflate(LayoutInflater.from(requireContext()))
        val dialog = BottomSheetDialog(requireContext())
        dialog.setContentView(binding.root)
        dialog.edgeToEdgeEnabled
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED

        val adapter = com.wirelessalien.android.moviedb.adapter.FixDatesAdapter(badDates)
        binding.datesRecyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        binding.datesRecyclerView.adapter = adapter

        binding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        binding.btnConfirm.setOnClickListener {
            val itemsToFix = adapter.getSelectedItems()
            if (itemsToFix.isNotEmpty()) {
                mDatabaseHelper.updateBadDates(itemsToFix)
                Toast.makeText(requireContext(), "Fixed ${itemsToFix.size} dates.", Toast.LENGTH_SHORT).show()
                refreshData() // Refresh list to reflect potentially new states
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showQuickAccessBottomSheet() {
        preferences.edit { putBoolean("quick_access_dialog_shown", true) }
        val binding = FragmentSavedSetupBinding.inflate(LayoutInflater.from(requireContext()))
        val dialog = BottomSheetDialog(requireContext())
        dialog.setContentView(binding.root)
        dialog.show()
    }

    private fun refreshData() {
        CoroutineScope(Dispatchers.Main).launch {
            // Refresh data based on the selected chip
            when (binding.chipGroup.checkedChipId) {
                R.id.chipAll -> {
                    updateShowViewAdapter()
                }
                R.id.chipUpcoming -> {
                    setChipsEnabled(false)
                    mShowArrayList.clear()
                    mShowAdapter.notifyDataSetChanged()
                    binding.shimmerFrameLayout1.apply {
                        startShimmer()
                        visibility = View.VISIBLE
                    }

                    lifecycleScope.launch(Dispatchers.IO) {
                        fetchCalendarData {
                            val upcomingContent = loadUpcomingContent()

                            lifecycleScope.launch(Dispatchers.Main) {
                                mUpcomingArrayList = upcomingContent
                                mShowAdapter.updateData(mUpcomingArrayList)
                                binding.shimmerFrameLayout1.apply {
                                    stopShimmer()
                                    visibility = View.GONE
                                }
                                setChipsEnabled(true)
                            }
                        }
                    }
                }

                R.id.chipWatching -> {
                    setChipsEnabled(false)
                    // Refresh Watching shows
                    var watchingShows = withContext(Dispatchers.IO) {
                        getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", MovieDatabaseHelper.CATEGORY_WATCHING)
                    }
                    watchingShows = sortShowsByDate(watchingShows, "key_sort_watching_by_date")
                    mShowAdapter.updateData(watchingShows)
                    setChipsEnabled(true)
                }
                R.id.chipWatched -> {
                    setChipsEnabled(false)
                    var watchedShows = withContext(Dispatchers.IO) {
                        getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", MovieDatabaseHelper.CATEGORY_WATCHED)
                    }
                    watchedShows = sortShowsByDate(watchedShows, "key_sort_watched_by_date")
                    mShowAdapter.updateData(watchedShows)
                    setChipsEnabled(true)
                }
                R.id.chipOnHold -> {
                    setChipsEnabled(false)
                    var onHoldShows = withContext(Dispatchers.IO) {
                        getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", MovieDatabaseHelper.CATEGORY_ON_HOLD)
                    }
                    // onHoldShows = sortShowsByDate(onHoldShows, "key_sort_on_hold_by_date") // Add pref if needed
                    mShowAdapter.updateData(onHoldShows)
                    setChipsEnabled(true)
                }
                R.id.chipDropped -> {
                    setChipsEnabled(false)
                    var droppedShows = withContext(Dispatchers.IO) {
                        getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", MovieDatabaseHelper.CATEGORY_DROPPED)
                    }
                    // droppedShows = sortShowsByDate(droppedShows, "key_sort_dropped_by_date") // Add pref if needed
                    mShowAdapter.updateData(droppedShows)
                    setChipsEnabled(true)
                }
                R.id.chipPlanToWatch -> {
                    setChipsEnabled(false)
                    var planToWatchShows = withContext(Dispatchers.IO) {
                        getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH)
                    }
                    planToWatchShows = sortShowsByDate(planToWatchShows, "key_sort_plan_to_watch_by_date")
                    mShowAdapter.updateData(planToWatchShows)
                    setChipsEnabled(true)
                }
            }

            binding.swipeRefreshLayout.isRefreshing = false
        }
    }

    private fun sortShowsByDate(shows: ArrayList<JSONObject>, preferenceKey: String): ArrayList<JSONObject> {
        val sortEnabled = preferences.getBoolean(preferenceKey, true)
        if (sortEnabled) {
            shows.sortWith { o1, o2 ->
                val date1 = getSortDate(o1)
                val date2 = getSortDate(o2)
                when {
                    date1 == null && date2 == null -> 0
                    date1 == null -> 1
                    date2 == null -> -1
                    else -> date2.compareTo(date1)
                }
            }
        }
        return shows
    }

    override fun onResume() {
        super.onResume()

        requireActivity().invalidateOptionsMenu()

        if (mDatabaseUpdate) {
            // The database is updated, load the changes into the array list.
            updateShowViewAdapter()
            mDatabaseUpdate = false
        } else if (preferences.getBoolean(PERSISTENT_FILTERING_PREFERENCE, false)) {
            filterAdapter()
            restoreScrollState()
        } else {
            restoreScrollState()
        }

        if (preferences.getBoolean("key_show_continue_watching", true)) {
            activityBinding.upnextChip.visibility = View.VISIBLE
        } else {
            activityBinding.upnextChip.visibility = View.GONE
        }

        activityBinding.toggleButtonGroup.root.visibility = View.GONE

        when (binding.chipGroup.checkedChipId) {
            R.id.chipUpcoming, R.id.chipWatched, R.id.chipOnHold, R.id.chipDropped, R.id.chipPlanToWatch -> {
                activityBinding.fab.visibility = View.GONE
                activityBinding.fab2.visibility = View.GONE
            }
            R.id.chipWatching -> {
                activityBinding.fab2.visibility = View.GONE
                if (preferences.getBoolean("key_show_continue_watching", true)) {
                    activityBinding.fab.visibility = View.GONE
                } else {
                    activityBinding.fab.visibility = View.VISIBLE
                    activityBinding.fab.setImageResource(R.drawable.ic_next_plan)
                }
                activityBinding.fab.setOnClickListener {
                    val upNextFragment = UpNextFragment()
                    upNextFragment.show(parentFragmentManager, "UpNextFragment")
                }
            }
            else -> {
                // Otherwise, show and configure the FAB (your original logic)
                activityBinding.fab.setImageResource(R.drawable.ic_filter_list)
                activityBinding.fab.visibility = View.VISIBLE
                activityBinding.fab.isEnabled = true
                activityBinding.fab2.visibility = View.VISIBLE
                activityBinding.fab.setOnClickListener {
                    val intent = Intent(requireContext().applicationContext, FilterActivity::class.java)
                    intent.putExtra("prefs_name", FilterActivity.FILTER_PREFERENCES)
                    intent.putExtra("categories", true)
                    intent.putExtra("most_popular", false)
                    intent.putExtra("dates", false)
                    intent.putExtra("keywords", false)
                    intent.putExtra("startDate", true)
                    intent.putExtra("finishDate", true)
                    intent.putExtra("account", false)
                    intent.putExtra("tags", true)
                    intent.putExtra("origin_country", false)
                    intent.putExtra("watch_provider", false)
                    filterActivityResultLauncher.launch(intent)
                }
            }
        }
    }

    override fun onPause() {
        mShowView.layoutManager?.let {
            mLayoutManagerState = it.onSaveInstanceState()
        }
        super.onPause()
    }

    private fun restoreScrollState() {
        val state = mLayoutManagerState ?: return
        mShowView.post {
            if (isAdded) {
                mShowView.layoutManager?.onRestoreInstanceState(state)
            }
        }
    }

    private suspend fun getTotalItem(category: Int): Int = withContext(Dispatchers.IO) {
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val cursor = mDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_MOVIES} WHERE ${MovieDatabaseHelper.COLUMN_CATEGORIES} = ?",
            arrayOf(category.toString())
        )
        var totalItem = 0
        if (cursor.moveToFirst()) {
            totalItem = cursor.getInt(0)
        }
        cursor.close()
        totalItem
    }

    private suspend fun getTotalMoviesInWatchedCategory(): Int = withContext(Dispatchers.IO) {
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val cursor = mDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_MOVIES} WHERE ${MovieDatabaseHelper.COLUMN_CATEGORIES} = ? AND ${MovieDatabaseHelper.COLUMN_MOVIE} = 1",
            arrayOf(MovieDatabaseHelper.CATEGORY_WATCHED.toString())
        )
        var totalMovies = 0
        if (cursor.moveToFirst()) {
            totalMovies = cursor.getInt(0)
        }
        cursor.close()
        totalMovies
    }


    private suspend fun getTotalMoviesWatchedThisYear(): Int = withContext(Dispatchers.IO) {
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val currentYearStr = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
        val pattern = "$currentYearStr%"
        val cursor = mDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_MOVIES} WHERE ${MovieDatabaseHelper.COLUMN_CATEGORIES} = ? AND ${MovieDatabaseHelper.COLUMN_MOVIE} = 1 AND (${MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE} LIKE ? OR ${MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE} LIKE ?)",
            arrayOf(MovieDatabaseHelper.CATEGORY_WATCHED.toString(), pattern, pattern)
        )
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        count
    }

    private suspend fun getTotalTVShowsWatchedThisYear(): Int = withContext(Dispatchers.IO) {
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val currentYearStr = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
        val pattern = "$currentYearStr%"
        val cursor = mDatabase.rawQuery(
            "SELECT COUNT(DISTINCT ${MovieDatabaseHelper.COLUMN_MOVIES_ID}) FROM ${MovieDatabaseHelper.TABLE_EPISODES} WHERE ${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE} LIKE ?",
            arrayOf(pattern)
        )
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        count
    }

    private suspend fun getTotalTVShowsInWatchedCategory(): Int = withContext(Dispatchers.IO) {
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val cursor = mDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_MOVIES} WHERE ${MovieDatabaseHelper.COLUMN_CATEGORIES} = ? AND ${MovieDatabaseHelper.COLUMN_MOVIE} = 0",
            arrayOf(MovieDatabaseHelper.CATEGORY_WATCHED.toString())
        )
        var totalTVShows = 0
        if (cursor.moveToFirst()) {
            totalTVShows = cursor.getInt(0)
        }
        cursor.close()
        totalTVShows
    }

    private suspend fun getTotalItemCountForGenre(genreId: Int): Int = withContext(Dispatchers.IO) {
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val genreStr = genreId.toString()
        val cursor: Cursor = mDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_MOVIES} WHERE ${MovieDatabaseHelper.COLUMN_GENRES_IDS} LIKE ? OR ${MovieDatabaseHelper.COLUMN_GENRES_IDS} LIKE ? OR ${MovieDatabaseHelper.COLUMN_GENRES_IDS} LIKE ? OR ${MovieDatabaseHelper.COLUMN_GENRES_IDS} = ?",
            arrayOf("$genreStr,%", "%,$genreStr,%", "%,$genreStr", genreStr)
        )
        val totalItemCount = if (cursor.moveToFirst()) {
            cursor.getInt(0)
        } else {
            0
        }
        cursor.close()
        totalItemCount
    }

    private suspend fun getGenreIdsFromDatabase(): List<Int> = withContext(Dispatchers.IO) {
        val genreIds = mutableListOf<Int>()
        open()
        mDatabaseHelper.onCreate(mDatabase)
        val cursor: Cursor = mDatabase.rawQuery(
            "SELECT ${MovieDatabaseHelper.COLUMN_GENRES_IDS} FROM ${MovieDatabaseHelper.TABLE_MOVIES}",
            null
        )
        if (cursor.moveToFirst()) {
            do {
                val genreIdString = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_GENRES_IDS))
                val ids = genreIdString
                    .removeSurrounding("[", "]")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                genreIds.addAll(ids)
            } while (cursor.moveToNext())
        }
        cursor.close()
        genreIds.distinct()
    }

    private fun getGenreNamesFromSharedPreferences(context: Context): Map<Int, String> {
        val sharedPreferences: SharedPreferences = context.getSharedPreferences("GenreList", Context.MODE_PRIVATE)
        val genreNames = mutableMapOf<Int, String>()
        val allEntries = sharedPreferences.all

        // First, add individual genre entries
        for ((key, value) in allEntries) {
            if (key != "tvGenreJSONArrayList" && key != "movieGenreJSONArrayList") {
                try {
                    genreNames[key.toInt()] = value as String
                } catch (e: NumberFormatException) {
                    // Log or handle the exception if needed
                    e.printStackTrace()
                }
            }
        }

        // Then, add genres from tvGenreJSONArrayList
        val tvGenreJSONArrayList = sharedPreferences.getString("tvGenreJSONArrayList", null)
        if (tvGenreJSONArrayList != null) {
            val jsonArray = JSONArray(tvGenreJSONArrayList)
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                genreNames[jsonObject.getInt("id")] = jsonObject.getString("name")
            }
        }

        val defaultGenres = mapOf(
            10759 to "Action & Adventure", 16 to "Animation", 35 to "Comedy", 80 to "Crime", 
            99 to "Documentary", 18 to "Drama", 10751 to "Family", 10762 to "Kids", 
            9648 to "Mystery", 10763 to "News", 10764 to "Reality", 10765 to "Sci-Fi & Fantasy", 
            10766 to "Soap", 10767 to "Talk", 10768 to "War & Politics", 37 to "Western", 
            28 to "Action", 12 to "Adventure", 14 to "Fantasy", 36 to "History", 
            27 to "Horror", 10402 to "Music", 10749 to "Romance", 878 to "Science Fiction", 
            10770 to "TV Movie", 53 to "Thriller", 10752 to "War"
        )
        for ((key, value) in defaultGenres) {
            if (!genreNames.containsKey(key)) {
                genreNames[key] = value
            }
        }

        return genreNames
    }

    private fun displayGenresInChipGroup(context: Context, chipGroup: ChipGroup, genreIds: List<Int>, genreNames: Map<Int, String>) {
        val inflater = LayoutInflater.from(context)
        CoroutineScope(Dispatchers.Main).launch {
            for (genreId in genreIds) {
                val genreName = genreNames[genreId]
                if (genreName != null) {
                    val chip = inflater.inflate(R.layout.chip_item, chipGroup, false) as Chip
                    val totalItemCount = getTotalItemCountForGenre(genreId)
                    chip.text = String.format("%s: %d", genreName, totalItemCount)
                    chipGroup.addView(chip)
                }
            }
        }
    }

    private suspend fun setupGenreChips(context: Context, binding: com.wirelessalien.android.moviedb.databinding.WatchSummaryBinding) {
        val genreIds = getGenreIdsFromDatabase()
        val genreNames = getGenreNamesFromSharedPreferences(context)
        
        val genreCounts = mutableListOf<Pair<String, Int>>()
        for (genreId in genreIds) {
            val genreName = genreNames[genreId] ?: context.getString(R.string.unknown_genre)
            val count = getTotalItemCountForGenre(genreId)
            if (count > 0) {
                val existing = genreCounts.find { it.first == genreName }
                if (existing != null) {
                    genreCounts[genreCounts.indexOf(existing)] = Pair(genreName, existing.second + count)
                } else {
                    genreCounts.add(Pair(genreName, count))
                }
            }
        }
        
        genreCounts.sortByDescending { it.second }
        
        if (genreCounts.isEmpty()) {
            binding.genreChart.visibility = android.view.View.GONE
            return
        }
        
        val topN = 10
        val topGenres = genreCounts.take(topN)
        val othersCount = genreCounts.drop(topN).sumOf { it.second }
        
        val finalGenres = topGenres.toMutableList()
        if (othersCount > 0) {
            finalGenres.add(Pair(context.getString(R.string.others), othersCount))
        }
        
        val entries = ArrayList<info.appdev.charting.data.BarEntryFloat>()
        // BarChart needs entries in reverse order to display top on top
        for (i in finalGenres.indices.reversed()) {
            entries.add(info.appdev.charting.data.BarEntryFloat((finalGenres.size - 1 - i).toFloat(), finalGenres[i].second.toFloat()))
        }
        
        val dataSet = BarDataSet(entries, "").apply {
            val baseColor = Color.parseColor("#26A69A")
            color = baseColor
            valueTextSize = 10f
            valueTextColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
        }
        
        val barData = BarData(dataSet).apply {
            barWidth = 0.6f
        }
        
        binding.genreChart.apply {
            data = barData
            description.apply {
                isEnabled = true
                text = getString(R.string.genre_chart_desc)
                textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
            }
            legend.isEnabled = false
            extraLeftOffset = 50f


            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                isDrawGridLines = false
                granularity = 1f
                valueFormatter = object : IAxisValueFormatter {
                    override fun getFormattedValue(value: Float, axis: AxisBase?): String {
                        val index = (finalGenres.size - 1 - value.toInt())
                        return if (index >= 0 && index < finalGenres.size) finalGenres[index].first else ""
                    }
                }
                textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
            }
            
            axisLeft.apply {
                axisMinimum = 0f
                textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
            }
            
            axisRight.isEnabled = false
            animateY(1000)
            invalidate()
        }
    }

    private fun showAutoSyncDialog() {
        val binding = DialogTraktSyncMinimalBinding.inflate(LayoutInflater.from(requireContext()))
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .create()

        val workManager = WorkManager.getInstance(requireContext())
        var isTraktRunning = false
        var isSimklRunning = false
        var selectedProvider = if (preferences.getString("sync_provider", "local") == "simkl") "simkl" else "trakt"

        fun updateDialogForProvider(provider: String) {
            selectedProvider = provider
            val traktToken = preferences.getString("trakt_access_token", null)
            val simklToken = preferences.getString("simkl_access_token", null)

            if (provider == "simkl") {
                binding.tvSyncTitle.setText(R.string.sync_with_simkl)
                binding.tvSyncSubtitle.setText(R.string.auto_simkl_des1)
                binding.tvSyncDesc.setText(R.string.minimal_simkl_sync_desc)
                binding.btnLogin.setText(R.string.simkl_login_required_1)
                val hasToken = !simklToken.isNullOrEmpty()
                binding.btnOk.isEnabled = hasToken
                binding.btnLogin.visibility = if (hasToken) View.GONE else View.VISIBLE
                binding.btnCancelWorker.visibility = if (isSimklRunning) View.VISIBLE else View.GONE
            } else {
                binding.tvSyncTitle.setText(R.string.sync_with_trakt)
                binding.tvSyncSubtitle.setText(R.string.auto_tkt_des1)
                binding.tvSyncDesc.setText(R.string.minimal_tkt_sync_desc)
                binding.btnLogin.setText(R.string.trakt_login_required_1)
                val hasToken = !traktToken.isNullOrEmpty()
                binding.btnOk.isEnabled = hasToken
                binding.btnLogin.visibility = if (hasToken) View.GONE else View.VISIBLE
                binding.btnCancelWorker.visibility = if (isTraktRunning) View.VISIBLE else View.GONE
            }
        }

        workManager.getWorkInfosForUniqueWorkLiveData(TktAutoSyncWorker.WORK_NAME)
            .observe(viewLifecycleOwner) { workInfoList ->
                val workInfo = workInfoList?.firstOrNull()
                isTraktRunning = workInfo?.state == WorkInfo.State.RUNNING || workInfo?.state == WorkInfo.State.ENQUEUED
                if (selectedProvider == "trakt") {
                    binding.btnCancelWorker.visibility = if (isTraktRunning) View.VISIBLE else View.GONE
                }
            }

        workManager.getWorkInfosForUniqueWorkLiveData(SimklAutoSyncWorker.WORK_NAME)
            .observe(viewLifecycleOwner) { workInfoList ->
                val workInfo = workInfoList?.firstOrNull()
                isSimklRunning = workInfo?.state == WorkInfo.State.RUNNING || workInfo?.state == WorkInfo.State.ENQUEUED
                if (selectedProvider == "simkl") {
                    binding.btnCancelWorker.visibility = if (isSimklRunning) View.VISIBLE else View.GONE
                }
            }

        binding.toggleSyncProvider.check(
            if (selectedProvider == "simkl") R.id.btnSimklProvider else R.id.btnTraktProvider
        )
        updateDialogForProvider(selectedProvider)

        binding.toggleSyncProvider.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btnTraktProvider -> updateDialogForProvider("trakt")
                    R.id.btnSimklProvider -> updateDialogForProvider("simkl")
                }
            }
        }

        binding.btnLogin.setOnClickListener {
            if (selectedProvider == "simkl") {
                LoginFragmentSimkl().show(childFragmentManager, "LoginFragmentSimkl")
            } else {
                LoginFragmentTkt().show(childFragmentManager, "LoginFragmentTkt")
            }
            dialog.dismiss()
        }

        binding.btnCancelWorker.setOnClickListener {
            if (selectedProvider == "simkl") {
                workManager.cancelUniqueWork(SimklAutoSyncWorker.WORK_NAME)
            } else {
                workManager.cancelUniqueWork(TktAutoSyncWorker.WORK_NAME)
            }
            binding.btnCancelWorker.visibility = View.GONE
        }

        binding.btnOk.setOnClickListener {
            val appContext = context?.applicationContext ?: return@setOnClickListener
            CoroutineScope(Dispatchers.Main).launch {
                binding.progressBar.visibility = View.VISIBLE
                binding.btnOk.isEnabled = false
                binding.btnCancelWorker.isEnabled = false
                binding.btnTraktProvider.isEnabled = false
                binding.btnSimklProvider.isEnabled = false

                if (selectedProvider == "simkl") {
                    val syncManager = SimklAutoSyncManager(appContext)
                    syncManager.syncMediaToSimkl()
                    SimklAutoSyncWorker.setupPeriodicSync(appContext)
                } else {
                    val syncManager = TraktAutoSyncManager(appContext)
                    syncManager.syncMediaToTrakt()
                    TktAutoSyncWorker.setupPeriodicSync(appContext)
                }

                if (!isAdded) return@launch
                binding.progressBar.visibility = View.GONE
                binding.btnOk.isEnabled = true
                binding.btnCancelWorker.isEnabled = true
                binding.btnTraktProvider.isEnabled = true
                binding.btnSimklProvider.isEnabled = true
                if (dialog.isShowing) dialog.dismiss()
            }
        }

        binding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupTraktAutoSync() {
        TktAutoSyncWorker.setupPeriodicSync(requireContext())
    }

    private fun showWatchSummaryDialog() {
        if (!isAdded) {
            Log.w("ListFragment", "Fragment not attached to activity")
            return
        }

        val binding = WatchSummaryBinding.inflate(LayoutInflater.from(requireContext()))
        val bottomSheetDialog = BottomSheetDialog(requireContext())
        bottomSheetDialog.setContentView(binding.root)
        bottomSheetDialog.edgeToEdgeEnabled
        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        bottomSheetDialog.show()

        CoroutineScope(Dispatchers.Main).launch {
            binding.shimmerFrameLayout.visibility = View.VISIBLE
            binding.shimmerFrameLayout.startShimmer()

            val watching = getTotalItem(MovieDatabaseHelper.CATEGORY_WATCHING)
            val watched = getTotalItem(MovieDatabaseHelper.CATEGORY_WATCHED)
            val planToWatch = getTotalItem(MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH)
            val onHold = getTotalItem(MovieDatabaseHelper.CATEGORY_ON_HOLD)
            val dropped = getTotalItem(MovieDatabaseHelper.CATEGORY_DROPPED)
            val watchedMovies = getTotalMoviesInWatchedCategory()
            val watchedTVShows = getTotalTVShowsInWatchedCategory()
            val watchedMoviesThisYear = getTotalMoviesWatchedThisYear()
            val watchedTVShowsThisYear = getTotalTVShowsWatchedThisYear()

            val totalItems = watching + watched + planToWatch + onHold + dropped
            
            if (totalItems == 0) {
                binding.categoryChart.visibility = View.GONE
                                binding.genreChart.visibility = View.GONE
                binding.categoryTitle.visibility = View.GONE
                                binding.genresTitle.visibility = View.GONE
                binding.totalTrackedItems.text = getString(R.string.watch_summary) + ": 0"
            } else {
                binding.totalTrackedItems.text = getString(R.string.total_items_tracked, totalItems) + "\n" + getString(R.string.watched_this_year_summary, watchedMoviesThisYear, watchedTVShowsThisYear)
                
                // 1. Category Distribution
                val categoryEntries = ArrayList<info.appdev.charting.data.BarEntryFloat>()
                val categoryLabels = ArrayList<String>()
                val categoryCounts = ArrayList<Int>()
                var idx = 0
                if (watching > 0) { categoryEntries.add(info.appdev.charting.data.BarEntryFloat(idx++.toFloat(), watching.toFloat())); categoryLabels.add(getString(R.string.watching)); categoryCounts.add(watching) }
                if (watched > 0) { categoryEntries.add(info.appdev.charting.data.BarEntryFloat(idx++.toFloat(), watched.toFloat())); categoryLabels.add(getString(R.string.watched)); categoryCounts.add(watched) }
                if (planToWatch > 0) { categoryEntries.add(info.appdev.charting.data.BarEntryFloat(idx++.toFloat(), planToWatch.toFloat())); categoryLabels.add(getString(R.string.plan_to_watch)); categoryCounts.add(planToWatch) }
                if (onHold > 0) { categoryEntries.add(info.appdev.charting.data.BarEntryFloat(idx++.toFloat(), onHold.toFloat())); categoryLabels.add(getString(R.string.on_hold)); categoryCounts.add(onHold) }
                if (dropped > 0) { categoryEntries.add(info.appdev.charting.data.BarEntryFloat(idx++.toFloat(), dropped.toFloat())); categoryLabels.add(getString(R.string.dropped)); categoryCounts.add(dropped) }
                
                val categoryColorsFull = listOf(
                    Color.parseColor("#FFB300"), // watching
                    Color.parseColor("#43A047"), // watched
                    Color.parseColor("#1E88E5"), // plan
                    Color.parseColor("#8E24AA"), // on hold
                    Color.parseColor("#E53935")  // dropped
                )
                
                val categoryColors = ArrayList<Int>()
                if (watching > 0) categoryColors.add(categoryColorsFull[0])
                if (watched > 0) categoryColors.add(categoryColorsFull[1])
                if (planToWatch > 0) categoryColors.add(categoryColorsFull[2])
                if (onHold > 0) categoryColors.add(categoryColorsFull[3])
                if (dropped > 0) categoryColors.add(categoryColorsFull[4])
                
                val categoryDataSet = BarDataSet(categoryEntries, "").apply {
                    setColors(categoryColors)
                    valueTextSize = 12f
                    valueTextColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                }
                
                binding.categoryChart.apply {
                    data = BarData(categoryDataSet).apply { barWidth = 0.6f }
                    description.apply {
                        isEnabled = true
                        text = getString(R.string.category_chart_desc)
                        textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                    }
                    legend.isEnabled = false
                    xAxis.apply {
                        position = XAxis.XAxisPosition.BOTTOM
                        isDrawGridLines = false
                        granularity = 1f
                        valueFormatter = object : IAxisValueFormatter {
                            override fun getFormattedValue(value: Float, axis: AxisBase?): String {
                                val index = value.toInt()
                                return if (index >= 0 && index < categoryLabels.size) categoryLabels[index] else ""
                            }
                        }
                        textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                    }
                    axisLeft.apply {
                        axisMinimum = 0f
                        textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                    }
                    axisRight.isEnabled = false
                    animateY(1000)
                    invalidate()
                }
                
                // Build Category Legends
                val inflater = LayoutInflater.from(requireContext())
                val categoryContainer = binding.categoryLegendContainer
                if (categoryContainer != null) {
                    categoryContainer.removeAllViews()
                    for (i in categoryLabels.indices) {
                        val legendView = inflater.inflate(R.layout.legend_item, categoryContainer, false)
                        val colorBlock = legendView.findViewById<android.view.View>(R.id.legendColorBlock)
                        val label = legendView.findViewById<android.widget.TextView>(R.id.legendLabel)
                        val countLabel = legendView.findViewById<android.widget.TextView>(R.id.legendCount)
                        val percentLabel = legendView.findViewById<android.widget.TextView>(R.id.legendPercent)
                        
                        colorBlock.setBackgroundColor(categoryColors[i])
                        label.text = categoryLabels[i]
                        val count = categoryCounts[i]
                        countLabel.text = count.toString()
                        val percent = if (totalItems > 0) (count.toFloat() / totalItems) * 100 else 0f
                        percentLabel.text = String.format("(%.1f%%)", percent)
                        
                        categoryContainer.addView(legendView)
                    }
                }
                

                // Setup genre chips
                setupGenreChips(requireContext(), binding)

                // 3. Activity Trend & 4. Ratings Insight
                val activityMapResult = mutableMapOf<String, Int>() // "YYYY-MM" to Count
                val ratingBucketsResult = IntArray(11) // Buckets 0..10
                
                withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val cursor = mDatabase.query(
                        MovieDatabaseHelper.TABLE_MOVIES,
                        arrayOf(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, MovieDatabaseHelper.COLUMN_PERSONAL_RATING, MovieDatabaseHelper.COLUMN_MOVIES_ID, MovieDatabaseHelper.COLUMN_MOVIE),
                        null, null, null, null, null
                    )

                    while (cursor.moveToNext()) {
                        val isMovie = cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE)) == 1
                        val movieId = cursor.getLong(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIES_ID))
                        
                        if (isMovie) {
                            val finishDate = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                            val startDate = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                            val dateToUse = if (!finishDate.isNullOrEmpty()) finishDate else startDate
                            
                            if (!dateToUse.isNullOrEmpty()) {
                                try {
                                    val date = simpleDateFormat.parse(dateToUse)
                                    if (date != null) {
                                        val cal = Calendar.getInstance().apply { time = date }
                                        val key = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
                                        activityMapResult[key] = activityMapResult.getOrDefault(key, 0) + 1
                                    }
                                } catch (e: Exception) {
                                    // Ignore parse errors
                                }
                            }

                            val ratingIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
                            val rating = if (!cursor.isNull(ratingIdx)) com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayFloat(cursor.getInt(ratingIdx)) else 0f
                            if (rating > 0) {
                                val bucket = Math.round(rating).toInt().coerceIn(1, 10)
                                ratingBucketsResult[bucket]++
                            }
                        } else {
                            // For TV Shows, we need to query the episodes table
                            val episodesCursor = mDatabase.query(
                                MovieDatabaseHelper.TABLE_EPISODES,
                                arrayOf(MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE, MovieDatabaseHelper.COLUMN_EPISODE_RATING),
                                "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ?",
                                arrayOf(movieId.toString()),
                                null, null, null
                            )
                            while (episodesCursor.moveToNext()) {
                                val watchDate = episodesCursor.getString(episodesCursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE))
                                if (!watchDate.isNullOrEmpty()) {
                                    try {
                                        val date = simpleDateFormat.parse(watchDate)
                                        if (date != null) {
                                            val cal = Calendar.getInstance().apply { time = date }
                                            val key = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
                                            activityMapResult[key] = activityMapResult.getOrDefault(key, 0) + 1
                                        }
                                    } catch (e: Exception) {
                                        // Ignore parse errors
                                    }
                                }
                                
                                val epRatingIdx = episodesCursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_RATING)
                                val epRating = if (!episodesCursor.isNull(epRatingIdx)) com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayFloat(episodesCursor.getInt(epRatingIdx)) else 0f
                                if (epRating > 0) {
                                    val bucket = Math.round(epRating).toInt().coerceIn(1, 10)
                                    ratingBucketsResult[bucket]++
                                }
                            }
                            episodesCursor.close()
                        }
                    }
                    cursor.close()
                } // End Dispatchers.IO block

                val currentYearPrefix = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
                val filteredActivity = activityMapResult.filterKeys { it.startsWith(currentYearPrefix) }
                val sortedActivity = filteredActivity.toSortedMap()
                val activityEntries = ArrayList<info.appdev.charting.data.BarEntryFloat>()
                val activityLabels = ArrayList<String>()

                var activityIndex = 0
                for ((key, count) in sortedActivity) {
                    activityEntries.add(info.appdev.charting.data.BarEntryFloat(activityIndex.toFloat(), count.toFloat()))
                    activityLabels.add(key)
                    activityIndex++
                }

                if (activityEntries.isEmpty()) {
                    binding.activityTrendChart.visibility = View.GONE
                    binding.activityTrendTitle.visibility = View.GONE
                } else {
                    val activityDataSet = BarDataSet(activityEntries, "").apply {
                        color = Color.parseColor("#42A5F5") // Blue
                        valueTextSize = 10f
                        valueTextColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                    }

                    binding.activityTrendChart.apply {
                        data = BarData(activityDataSet).apply { barWidth = 0.6f }
                        description.apply {
                            isEnabled = true
                            text = getString(R.string.activity_trend_desc)
                            textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        }
                        legend.isEnabled = false
                        
                        xAxis.apply {
                            position = XAxis.XAxisPosition.BOTTOM
                            isDrawGridLines = false
                            granularity = 1f
                            valueFormatter = object : IAxisValueFormatter {
                                override fun getFormattedValue(value: Float, axis: AxisBase?): String {
                                    val index = value.toInt()
                                    return if (index >= 0 && index < activityLabels.size) activityLabels[index] else ""
                                }
                            }
                            textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        }
                        
                        axisLeft.apply {
                            axisMinimum = 0f
                            textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        }
                        axisRight.isEnabled = false
                        animateY(1000)
                        invalidate()
                    }
                }

                val ratingEntries = ArrayList<info.appdev.charting.data.EntryFloat>()
                val ratingLabels = ArrayList<String>()
                var hasRatings = false

                for (i in 1..10) {
                    val count = ratingBucketsResult[i]
                    ratingEntries.add(info.appdev.charting.data.EntryFloat((i - 1).toFloat(), count.toFloat()))
                    ratingLabels.add(i.toString())
                    if (count > 0) hasRatings = true
                }

                if (!hasRatings) {
                    binding.ratingsInsightChart.visibility = View.GONE
                    binding.ratingsInsightTitle.visibility = View.GONE
                } else {
                    val ratingsDataSet = info.appdev.charting.data.LineDataSet(ratingEntries, "").apply {
                        color = Color.parseColor("#FFA726") // Orange
                        valueTextSize = 10f
                        valueTextColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        lineMode = info.appdev.charting.data.LineDataSet.Mode.CUBIC_BEZIER
                        isDrawFilled = true
                        fillColor = Color.parseColor("#FFA726")
                        fillAlpha = 50
                    }

                    binding.ratingsInsightChart.apply {
                        data = info.appdev.charting.data.LineData(ratingsDataSet)
                        description.apply {
                            isEnabled = true
                            text = getString(R.string.ratings_insight_desc)
                            textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        }
                        legend.isEnabled = false
                        
                        xAxis.apply {
                            position = XAxis.XAxisPosition.BOTTOM
                            isDrawGridLines = false
                            granularity = 1f
                            valueFormatter = object : IAxisValueFormatter {
                                override fun getFormattedValue(value: Float, axis: AxisBase?): String {
                                    val index = value.toInt()
                                    return if (index >= 0 && index < ratingLabels.size) ratingLabels[index] else ""
                                }
                            }
                            textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        }
                        
                        axisLeft.apply {
                            axisMinimum = 0f
                            textColor = requireContext().getThemeColor(com.google.android.material.R.attr.colorOnSurface)
                        }
                        axisRight.isEnabled = false
                        animateY(1000)
                        invalidate()
                    }
                }
            }

            binding.shimmerFrameLayout.visibility = View.GONE
            binding.shimmerFrameLayout.stopShimmer()
        }
    }

    private fun Context.getThemeColor(attrRes: Int): Int {
        val typedValue = TypedValue()
        theme.resolveAttribute(attrRes, typedValue, true)
        return if (typedValue.resourceId != 0) {
            ContextCompat.getColor(this, typedValue.resourceId)
        } else {
            typedValue.data
        }
    }

    /**
     * Create and set the new adapter to update the show view.
     */
    private fun updateShowViewAdapter() {
        lifecycleScope.launch(Dispatchers.Main) {
            setChipsEnabled(false)
            binding.shimmerFrameLayout1.visibility = View.VISIBLE
            binding.shimmerFrameLayout1.startShimmer()

            try {
                // Perform the database operation in the IO dispatcher
                val showsDeferred = async(Dispatchers.IO) {
                    getShowsFromDatabase(null, MovieDatabaseHelper.COLUMN_ID + " DESC", null)
                }
                val showArrayList = showsDeferred.await()

                mShowArrayList = showArrayList

                filterAdapterByChip(binding.chipGroup.checkedChipId)

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                binding.shimmerFrameLayout1.visibility = View.GONE
                binding.shimmerFrameLayout1.stopShimmer()
                setChipsEnabled(true)
            }
        }
    }

    private fun filterAdapterByChip(chipId: Int) {
        when (chipId) {
            R.id.chipAll -> {
                updateFab(true)
                mShowAdapter.updateData(mShowArrayList)

                if (!mSearchView) {
                    if (mShowView.adapter !== mShowAdapter) {
                        mShowView.adapter = mShowAdapter
                    }
                    if (usedFilter || preferences.getBoolean(PERSISTENT_FILTERING_PREFERENCE, false)) {
                        filterAdapter()
                    }
                }
            }
            R.id.chipUpcoming -> {
                activityBinding.fab.visibility = View.GONE
                activityBinding.fab2.visibility = View.GONE
                mShowAdapter.updateData(mUpcomingArrayList)
            }
            R.id.chipWatching -> {
                if (preferences.getBoolean("key_show_continue_watching", true)) {
                    activityBinding.fab.visibility = View.GONE
                } else {
                    activityBinding.fab.visibility = View.VISIBLE
                    activityBinding.fab.setImageResource(R.drawable.ic_next_plan)
                }
                activityBinding.fab2.visibility = View.GONE
                activityBinding.fab.setOnClickListener {
                    val upNextFragment = UpNextFragment()
                    upNextFragment.show(parentFragmentManager, "UpNextFragment")
                }

                var watchingShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_WATCHING) {
                        watchingShows.add(show)
                    }
                }
                watchingShows = sortShowsByDate(watchingShows, "key_sort_watching_by_date")
                mShowAdapter.updateData(watchingShows)
            }
            R.id.chipWatched -> {
                updateFab(false)
                var watchedShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_WATCHED) {
                        watchedShows.add(show)
                    }
                }
                watchedShows = sortShowsByDate(watchedShows, "key_sort_watched_by_date")
                mShowAdapter.updateData(watchedShows)
            }
            R.id.chipOnHold -> {
                updateFab(false)
                var onHoldShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_ON_HOLD) {
                        onHoldShows.add(show)
                    }
                }
                // onHoldShows = sortShowsByDate(onHoldShows, "key_sort_on_hold_by_date")
                mShowAdapter.updateData(onHoldShows)
            }
            R.id.chipDropped -> {
                updateFab(false)
                var droppedShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_DROPPED) {
                        droppedShows.add(show)
                    }
                }
                // droppedShows = sortShowsByDate(droppedShows, "key_sort_dropped_by_date")
                mShowAdapter.updateData(droppedShows)
            }
            R.id.chipPlanToWatch -> {
                updateFab(false)
                var planToWatchShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH) {
                        planToWatchShows.add(show)
                    }
                }
                planToWatchShows = sortShowsByDate(planToWatchShows, "key_sort_plan_to_watch_by_date")
                mShowAdapter.updateData(planToWatchShows)
            }
        }
        if (!mSearchView) {
            restoreScrollState()
        }
    }

    private fun getSortDate(show: JSONObject): Date? {
        val isMovie = show.optInt(IS_MOVIE, 0) == 1
        return try {
            if (isMovie) {
                val dateStr = show.optString(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)
                parseSortableDate(dateStr)
            } else {
                var maxDate: Date? = null
                val seasons = show.optJSONObject(SEASONS)
                if (seasons != null) {
                    for (seasonKey in seasons.keys()) {
                        val episodes = seasons.optJSONArray(seasonKey)
                        if (episodes != null) {
                            for (i in 0 until episodes.length()) {
                                val episode = episodes.getJSONObject(i)
                                val dateStr = episode.optString(EPISODE_WATCH_DATE)
                                if (dateStr.isNotEmpty()) {
                                    val date = parseSortableDate(dateStr)
                                    if (maxDate == null || date?.after(maxDate) == true) {
                                        maxDate = date
                                    }
                                }
                            }
                        }
                    }
                }
                maxDate
            }
        } catch (e: ParseException) {
            null
        }
    }

    private fun setupMediaTypeChips() {
        loadChipOrder()
        applyChipOrder()
        setChipListeners()
    }

    private fun setChipListeners() {
        binding.chipGroup.findViewById<Chip>(R.id.chipAll)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipAll)) {
                updateFab(true)
                mShowAdapter.updateData(mShowArrayList)

                if (!mSearchView) {
                    if (mShowView.adapter !== mShowAdapter) {
                        mShowView.adapter = mShowAdapter
                    }
                    if (usedFilter || preferences.getBoolean(PERSISTENT_FILTERING_PREFERENCE, false)) {
                        filterAdapter()
                    }
                }
            }
        }

        binding.chipGroup.findViewById<Chip>(R.id.chipUpcoming)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipUpcoming)) {
                activityBinding.fab.visibility = View.GONE
                activityBinding.fab2.visibility = View.GONE
                mShowAdapter.updateData(mUpcomingArrayList)
            }
        }

        binding.chipGroup.findViewById<Chip>(R.id.chipWatching)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipWatching)) {
                if (preferences.getBoolean("key_show_continue_watching", true)) {
                    activityBinding.fab.visibility = View.GONE
                } else {
                    activityBinding.fab.visibility = View.VISIBLE
                    activityBinding.fab.setImageResource(R.drawable.ic_next_plan)
                }
                activityBinding.fab2.visibility = View.GONE
                activityBinding.fab.setOnClickListener {
                    val upNextFragment = UpNextFragment()
                    upNextFragment.show(parentFragmentManager, "UpNextFragment")
                }

                var watchingShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_WATCHING) {
                        watchingShows.add(show)
                    }
                }
                watchingShows = sortShowsByDate(watchingShows, "key_sort_watching_by_date")
                mShowAdapter.updateData(watchingShows)
            }
        }

        binding.chipGroup.findViewById<Chip>(R.id.chipWatched)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipWatched)) {
                updateFab(false)
                var watchedShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_WATCHED) {
                        watchedShows.add(show)
                    }
                }
                watchedShows = sortShowsByDate(watchedShows, "key_sort_watched_by_date")
                mShowAdapter.updateData(watchedShows)
            }
        }

        binding.chipGroup.findViewById<Chip>(R.id.chipOnHold)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipOnHold)) {
                updateFab(false)
                var onHoldShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_ON_HOLD) {
                        onHoldShows.add(show)
                    }
                }
                // onHoldShows = sortShowsByDate(onHoldShows, "key_sort_on_hold_by_date")
                mShowAdapter.updateData(onHoldShows)
            }
        }

        binding.chipGroup.findViewById<Chip>(R.id.chipDropped)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipDropped)) {
                updateFab(false)
                var droppedShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_DROPPED) {
                        droppedShows.add(show)
                    }
                }
                // droppedShows = sortShowsByDate(droppedShows, "key_sort_dropped_by_date")
                mShowAdapter.updateData(droppedShows)
            }
        }

        binding.chipGroup.findViewById<Chip>(R.id.chipPlanToWatch)?.setOnCheckedChangeListener { _, isChecked ->
            handleChipChange(isChecked, getOtherChips(R.id.chipPlanToWatch)) {
                updateFab(false)
                var planToWatchShows = ArrayList<JSONObject>()
                for (show in mShowArrayList) {
                    if (show.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES) == MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH) {
                        planToWatchShows.add(show)
                    }
                }
                planToWatchShows = sortShowsByDate(planToWatchShows, "key_sort_plan_to_watch_by_date")
                mShowAdapter.updateData(planToWatchShows)
            }
        }
    }

    private fun updateFab(show: Boolean) {
        if (show) {
            activityBinding.fab.visibility = View.VISIBLE
            activityBinding.fab2.visibility = View.VISIBLE
            activityBinding.fab.setImageResource(R.drawable.ic_filter_list)
            activityBinding.fab.setOnClickListener {
                val intent = Intent(requireContext().applicationContext, FilterActivity::class.java)
                intent.putExtra("prefs_name", FilterActivity.FILTER_PREFERENCES)
                intent.putExtra("categories", true)
                intent.putExtra("most_popular", false)
                intent.putExtra("dates", false)
                intent.putExtra("keywords", false)
                intent.putExtra("startDate", true)
                intent.putExtra("finishDate", true)
                intent.putExtra("account", false)
                intent.putExtra("tags", true)
                intent.putExtra("origin_country", false)
                intent.putExtra("watch_provider", false)
                filterActivityResultLauncher.launch(intent)
            }
        } else {
            activityBinding.fab.visibility = View.GONE
            activityBinding.fab2.visibility = View.GONE
        }
    }

    private fun handleChipChange(isChecked: Boolean, otherChips: List<Chip>, action: () -> Unit) {
        if (isChecked) {
            otherChips.forEach { it.isChecked = false }
            action()
        } else if (otherChips.none { it.isChecked }) {
            otherChips.firstOrNull()?.isChecked = true
        }
    }

    private fun createMovieDetails(movieCursor: Cursor, epCursor: Cursor): JSONObject? {
        return try {
            JSONObject().apply {
                val movieId = movieCursor.getInt(movieCursor.getColumnIndexOrThrow(
                    MovieDatabaseHelper.COLUMN_MOVIES_ID))

                put(ShowBaseAdapter.KEY_ID, movieId)
                put(ShowBaseAdapter.KEY_RATING, getMovieRating(movieCursor))
                put(ShowBaseAdapter.KEY_IMAGE, movieCursor.getString(movieCursor.getColumnIndexOrThrow(
                    MovieDatabaseHelper.COLUMN_IMAGE)))
                put(ShowBaseAdapter.KEY_POSTER, movieCursor.getString(movieCursor.getColumnIndexOrThrow(
                    MovieDatabaseHelper.COLUMN_ICON)))
                put(ShowBaseAdapter.KEY_TITLE, movieCursor.getString(movieCursor.getColumnIndexOrThrow(
                    MovieDatabaseHelper.COLUMN_TITLE)))
                put(ShowBaseAdapter.KEY_DESCRIPTION, movieCursor.getString(movieCursor.getColumnIndexOrThrow(
                    MovieDatabaseHelper.COLUMN_SUMMARY)))
                put(ShowBaseAdapter.KEY_GENRES, movieCursor.getString(movieCursor.getColumnIndexOrThrow(
                    MovieDatabaseHelper.COLUMN_GENRES_IDS)))

                val upcomingType = epCursor.getString(epCursor.getColumnIndexOrThrow(EpisodeReminderDatabaseHelper.COL_TYPE))
                if (upcomingType == EPISODE) {
                    put(IS_MOVIE, 0)
                } else {
                    put(IS_MOVIE, 1)
                }

                // Add upcoming specific data
                put(IS_UPCOMING, true)
                put(UPCOMING_DATE, epCursor.getString(epCursor.getColumnIndexOrThrow(
                    EpisodeReminderDatabaseHelper.COLUMN_DATE)))
                put(UPCOMING_TYPE, epCursor.getString(epCursor.getColumnIndexOrThrow(
                    EpisodeReminderDatabaseHelper.COL_TYPE)))

                if (epCursor.getString(epCursor.getColumnIndexOrThrow(
                        EpisodeReminderDatabaseHelper.COL_TYPE)) == EPISODE) {
                    addEpisodeDetails(this, epCursor)
                }
            }
        } catch (e: Exception) {
            Log.e("ListFragment", "Error creating movie details", e)
            null
        }
    }

    private fun getMovieRating(cursor: Cursor): Double {
        val personalRatingColIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
        return if (!cursor.isNull(personalRatingColIdx)) {
            com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayDouble(cursor.getInt(personalRatingColIdx))
        } else {
            cursor.getDouble(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_RATING))
        }
    }

    private fun addEpisodeDetails(jsonObject: JSONObject, cursor: Cursor) {
        jsonObject.apply {
            put(SEASONS, cursor.getString(cursor.getColumnIndexOrThrow(
                EpisodeReminderDatabaseHelper.COL_SEASON)))
            put(UPCOMING_EPISODE_NAME, cursor.getString(cursor.getColumnIndexOrThrow(
                EpisodeReminderDatabaseHelper.COLUMN_NAME)))
            put(UPCOMING_EPISODE_NUMBER, cursor.getString(cursor.getColumnIndexOrThrow(
                EpisodeReminderDatabaseHelper.COLUMN_EPISODE_NUMBER)))
        }
    }

    /**
     * Filters the shows based on the settings in the FilterActivity.
     */
    private fun filterAdapter() {
        // Get the parameters from the filter activity and reload the adapter
        val sharedPreferences =
            requireActivity().getSharedPreferences(FilterActivity.FILTER_PREFERENCES, Context.MODE_PRIVATE)

        val listToFilter = if (mSearchView) mSearchShowArrayList else mShowArrayList

        // Filter by show type (movie or TV)
        val showMovie = FilterActivity.convertStringToArrayList(
            sharedPreferences.getString(FilterActivity.FILTER_SHOW_MOVIE, null), ", "
        )
        if (showMovie != null && (!showMovie.contains("movie") || !showMovie.contains("tv"))) {
            listToFilter.removeIf { showObject: JSONObject ->
                val isMovie = showObject.optInt(IS_MOVIE) == 1
                (showMovie.contains("movie") && !isMovie) || (showMovie.contains("tv") && isMovie)
            }
        }

        // Filter by tags to include
        val withTags = FilterActivity.convertStringToArrayList(
            sharedPreferences.getString("filter_with_tags", null), ", "
        )
        if (withTags != null && withTags.isNotEmpty()) {
            listToFilter.removeIf { showObject ->
                val tagsArray = showObject.optJSONArray("tags")
                val itemTags = mutableListOf<String>()
                if (tagsArray != null) {
                    for (i in 0 until tagsArray.length()) {
                        itemTags.add(tagsArray.getString(i))
                    }
                }
                !itemTags.containsAll(withTags)
            }
        }

        // Filter by tags to exclude
        val withoutTags = FilterActivity.convertStringToArrayList(
            sharedPreferences.getString("filter_without_tags", null), ", "
        )
        if (withoutTags != null && withoutTags.isNotEmpty()) {
            listToFilter.removeIf { showObject ->
                val tagsArray = showObject.optJSONArray("tags")
                val itemTags = mutableListOf<String>()
                if (tagsArray != null) {
                    for (i in 0 until tagsArray.length()) {
                        itemTags.add(tagsArray.getString(i))
                    }
                }
                itemTags.any { tag -> withoutTags.contains(tag) }
            }
        }

        // --- Sorting Logic ---
        val sortPreference = sharedPreferences.getString(FilterActivity.FILTER_SORT, null)
        val nestedSortEnabled = sharedPreferences.getBoolean(FilterActivity.FILTER_NESTED_SORT, false)

        // Create category comparator
        val categoryOrderJson = sharedPreferences.getString(FilterActivity.CATEGORY_ORDER, null)
        val categoryComparator: java.util.Comparator<JSONObject>? = if (categoryOrderJson != null) {
            try {
                val type = object : TypeToken<List<CategoryDTO>>() {}.type
                val categoryOrder: List<CategoryDTO> = Gson().fromJson(categoryOrderJson, type)
                val categoryMap = categoryOrder.mapIndexed { index, categoryDTO -> categoryDTO.tag to index }.toMap()
                compareBy {
                    val category = it.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES)
                    val categoryTag = DetailActivity.getCategoryName(category)
                    categoryMap[categoryTag] ?: Int.MAX_VALUE
                }
            } catch (e: Exception) {
                null // Handle potential Gson parsing errors
            }
        } else {
            null
        }

        // Create primary sort comparator based on preference
        val primaryComparator: java.util.Comparator<JSONObject>? = sortPreference?.let {
            when (it) {
                "best_rated" -> compareByDescending<JSONObject> { obj ->
                    obj.optBoolean(ShowBaseAdapter.KEY_HAS_PERSONAL_RATING)
                }.thenByDescending { obj ->
                    if (obj.optBoolean(ShowBaseAdapter.KEY_HAS_PERSONAL_RATING)) {
                        obj.optDouble(ShowBaseAdapter.KEY_RATING, -1.0)
                    } else {
                        Double.NEGATIVE_INFINITY
                    }
                }.thenBy { obj ->
                    obj.optString(ShowBaseAdapter.KEY_TITLE)
                }

                "release_date" -> compareByDescending { obj ->
                    getDateFromString(obj.optString(ShowBaseAdapter.KEY_RELEASE_DATE))
                }

                "alphabetic_order" -> compareBy(String.CASE_INSENSITIVE_ORDER) { obj ->
                    obj.optString(ShowBaseAdapter.KEY_TITLE)
                }

                "start_date_order", "finish_date_order" -> {
                    val dateField = if (it == "start_date_order") {
                        MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE
                    } else {
                        MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE
                    }
                    compareByDescending { obj ->
                        parseSortableDate(obj.optString(dateField)) ?: Date(Long.MIN_VALUE)
                    }
                }

                "watch_category" -> categoryComparator
                else -> null
            }
        }

        // Combine comparators if nested sorting is enabled
        var finalComparator: java.util.Comparator<JSONObject>? = primaryComparator
        if (nestedSortEnabled && categoryComparator != null && sortPreference != "watch_category") {
            finalComparator = if (primaryComparator != null) {
                categoryComparator.then(primaryComparator)
            } else {
                categoryComparator
            }
        }

        // Apply the final sort
        if (finalComparator != null) {
            listToFilter.sortWith(finalComparator)
        }

        // Filter by selected categories
        val selectedCategories = FilterActivity.convertStringToArrayList(
            sharedPreferences.getString(
                FilterActivity.FILTER_CATEGORIES,
                null
            ), ", "
        )
        if (selectedCategories != null) {
            listToFilter.removeIf {
                val columnWatched = it.optInt(MovieDatabaseHelper.COLUMN_CATEGORIES)
                selectedCategories.none { category ->
                    columnWatched == DetailActivity.getCategoryNumber(category)
                }
            }
        }


        // Filter by genres to include
        val withGenres = FilterActivity.convertStringToIntegerArrayList(
            sharedPreferences.getString(
                FilterActivity.FILTER_WITH_GENRES,
                null
            ), ", "
        )
        if (withGenres != null && withGenres.isNotEmpty()) {
            listToFilter.removeIf {
                val idList = FilterActivity.convertStringToIntegerArrayList(
                    it.optString(ShowBaseAdapter.KEY_GENRES), ","
                )
                !idList.containsAll(withGenres)
            }
        }

        // Filter by genres to exclude
        val withoutGenres = FilterActivity.convertStringToIntegerArrayList(
            sharedPreferences.getString(
                FilterActivity.FILTER_WITHOUT_GENRES,
                null
            ), ", "
        )
        if (withoutGenres != null && withoutGenres.isNotEmpty()) {
            listToFilter.removeIf {
                val idList = FilterActivity.convertStringToIntegerArrayList(
                    it.optString(ShowBaseAdapter.KEY_GENRES), ","
                )
                idList.any { id -> withoutGenres.contains(id) }
            }
        }

        // Set a new adapter with the filtered ArrayList.
        mShowAdapter.currentSortMode = sortPreference
        if (mSearchView) {
            mShowAdapter.updateData(mSearchShowArrayList)
        } else {
            mShowAdapter.updateData(mShowArrayList)
        }
        if (mShowView.adapter !== mShowAdapter) {
            mShowView.adapter = mShowAdapter
        }
    }

    private fun getDateFromString(dateString: String): Date? {
        val formats = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd",
            "dd-MM-yyyy"
        )
        for (format in formats) {
            try {
                val sdf = SimpleDateFormat(format, Locale.US)
                sdf.isLenient = false // Important:  Make parsing strict
                return sdf.parse(dateString)
            } catch (e: ParseException) {
                // Try the next format
            }
        }
        return null
    }

    /**
     * Retrieves the shows from the database.
     *
     * @param searchQuery the text (if any) that the title should contain.
     * @param order       the order of the shows.
     * @param categoryFilter an optional category ID to filter by.
     * @return an ArrayList filled with the shows from the database
     * (optionally filtered and sorted on the given query, order, and category).
     */
    fun getShowsFromDatabase(searchQuery: String?, order: String?, categoryFilter: Int? = null): ArrayList<JSONObject> {
        // Add the order that the output should be sorted on.
        // When no order is specified leave the string empty.
        val dbOrder: String = if (order != null) {
            " ORDER BY $order"
        } else {
            ""
        }
        open()

        // Base query with LEFT JOIN to include episode data
        var baseQuery = """
        SELECT m.*, e.${MovieDatabaseHelper.COLUMN_SEASON_NUMBER}, 
               e.${MovieDatabaseHelper.COLUMN_EPISODE_NUMBER},
               e.${MovieDatabaseHelper.COLUMN_EPISODE_RATING},
               e.${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE},
               e.${MovieDatabaseHelper.COLUMN_EPISODE_REVIEW}
        FROM ${MovieDatabaseHelper.TABLE_MOVIES} m
        LEFT JOIN ${MovieDatabaseHelper.TABLE_EPISODES} e 
        ON m.${MovieDatabaseHelper.COLUMN_MOVIES_ID} = e.${MovieDatabaseHelper.COLUMN_MOVIES_ID}
    """

        val selectionArgs = mutableListOf<String>()
        val conditions = mutableListOf<String>()

        if (!searchQuery.isNullOrEmpty()) {
            conditions.add("m.${MovieDatabaseHelper.COLUMN_TITLE} LIKE ?")
            selectionArgs.add("%$searchQuery%")
        }

        if (categoryFilter != null) {
            conditions.add("m.${MovieDatabaseHelper.COLUMN_CATEGORIES} = ?")
            selectionArgs.add(categoryFilter.toString())
        }

        if (conditions.isNotEmpty()) {
            baseQuery += " WHERE " + conditions.joinToString(separator = " AND ")
        }

        // Search for shows that fulfill the searchQuery and fit in the list
        val cursor: Cursor = mDatabase.rawQuery("$baseQuery $dbOrder", selectionArgs.toTypedArray())

        return convertDatabaseListToArrayList(cursor)
    }

    /**
     * Goes through all the shows with the given cursor and adds them to the ArrayList.
     *
     * @param cursor the cursor containing the shows.
     * @return an ArrayList with all the shows from the cursor.
     */
    private fun convertDatabaseListToArrayList(cursor: Cursor): ArrayList<JSONObject> {
        val dbShowsArrayList = ArrayList<JSONObject>()
        val showEpisodesMap = mutableMapOf<Int, MutableMap<Int, JSONArray>>()
        val tagsMap = mDatabaseHelper.getAllMovieTagsMap()

        if (cursor.isClosed) {
            Log.e("ListFragment", "Cursor is closed, cannot convert database list to array list.")
            return dbShowsArrayList
        }

        if (!cursor.moveToFirst()) {
            Log.d("ListFragment", "Cursor is empty, no data to convert.")
            cursor.close()
            return dbShowsArrayList
        }

        // Proceed with processing the cursor only if it's not empty
        do {
            val movieId = cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIES_ID))

            // Create show object if it doesn't exist for this movieId
            if (!showEpisodesMap.containsKey(movieId)) {
                val showObject = JSONObject().apply {
                    try {
                        put(ShowBaseAdapter.KEY_ID, movieId)
                        val personalRatingColumnIndex = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
                        val generalRatingColumnIndex = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_RATING)

                        if (!cursor.isNull(personalRatingColumnIndex)) {
                            put(ShowBaseAdapter.KEY_RATING,
                                com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayDouble(cursor.getInt(personalRatingColumnIndex)))
                            put(ShowBaseAdapter.KEY_HAS_PERSONAL_RATING, true)
                        } else {
                            // Even if no personal rating, store the general rating for other sort types or display
                            put(ShowBaseAdapter.KEY_RATING,
                                cursor.getDouble(generalRatingColumnIndex))
                            put(ShowBaseAdapter.KEY_HAS_PERSONAL_RATING, false)
                        }
                        put(ShowBaseAdapter.KEY_IMAGE,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_IMAGE)))
                        put(ShowBaseAdapter.KEY_POSTER,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_ICON)))
                        put(ShowBaseAdapter.KEY_TITLE,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_TITLE)))
                        put(ShowBaseAdapter.KEY_DESCRIPTION,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_SUMMARY)))
                        put(ShowBaseAdapter.KEY_GENRES,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_GENRES_IDS)))
                        put(MovieDatabaseHelper.COLUMN_CATEGORIES,
                            cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_CATEGORIES)))
                        put(IS_MOVIE,
                            cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE)))
                        put(ShowBaseAdapter.KEY_DATE_MOVIE,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_RELEASE_DATE)))
                        put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)))
                        put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE,
                            cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE)))

                        if (cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE)) != 1) {
                            put(ShowBaseAdapter.KEY_NAME,
                                cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_TITLE)))
                            put(ShowBaseAdapter.KEY_DATE_SERIES,
                                cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_RELEASE_DATE)))
                        }

                        // Initialize seasons object
                        put(SEASONS, JSONObject())

                        val isMovie = cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE))
                        val key = "${movieId.toLong()}_$isMovie"
                        val tags = tagsMap[key]
                        if (tags != null) {
                            val tagsArray = JSONArray()
                            tags.forEach { tagsArray.put(it) }
                            put("tags", tagsArray)
                        }

                    } catch (je: JSONException) {
                        je.printStackTrace()
                    }
                }
                dbShowsArrayList.add(showObject)
                showEpisodesMap[movieId] = mutableMapOf()
            }

            // Process episode data if it exists
            val seasonNumber = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_SEASON_NUMBER)
            if (!cursor.isNull(seasonNumber)) {
                val season = cursor.getInt(seasonNumber)
                val episodeRatingIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_RATING)
                val episodeObject = JSONObject().apply {
                    put(EPISODE_NUMBER,
                        cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER)))
                    put(EPISODE_RATING,
                        if (!cursor.isNull(episodeRatingIdx)) com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayDouble(cursor.getInt(episodeRatingIdx)) else 0.0)
                    put(EPISODE_WATCH_DATE,
                        cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE)))
                    put(EPISODE_REVIEW,
                        cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_REVIEW)))
                }

                // Add episode to season array
                val seasonEpisodes = showEpisodesMap[movieId]?.getOrPut(season) { JSONArray() }
                seasonEpisodes?.put(episodeObject)
            }

        } while (cursor.moveToNext())

        // Add organized episodes to their respective shows
        dbShowsArrayList.forEach { showObject ->
            try {
                val movieId = showObject.getInt(ShowBaseAdapter.KEY_ID)
                val seasonMap = showEpisodesMap[movieId]
                val seasonsObject = showObject.getJSONObject(SEASONS)

                seasonMap?.forEach { (season, episodes) ->
                    seasonsObject.put(season.toString(), episodes)
                }
            } catch (je: JSONException) {
                je.printStackTrace()
            }
        }

        cursor.close()
        Log.d("ShowBaseAdapter", "dbShowsArrayList: $dbShowsArrayList")
        return dbShowsArrayList
    }

    private fun fetchCalendarData(callback: () -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val sdf = android.icu.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = sdf.format(Date())

            epDbHelper.writableDatabase.delete(
                EpisodeReminderDatabaseHelper.TABLE_EPISODE_REMINDERS,
                null,
                null
            )

            // Fetch shows calendar
            val showsUrl = "https://api.trakt.tv/calendars/all/shows/$today/7"
            val showsRequest = createRequest(showsUrl)
            executeRequest(showsRequest) { showResponse ->
                val showsArray = JSONArray(showResponse)
                for (i in 0 until showsArray.length()) {
                    val item = showsArray.getJSONObject(i)
                    val firstAired = item.optString("first_aired", "NULL")
                    val episode = item.getJSONObject("episode")
                    val show = item.getJSONObject("show")

                    val values = ContentValues().apply {
                        put(EpisodeReminderDatabaseHelper.COL_TYPE, "episode")
                        put(EpisodeReminderDatabaseHelper.COLUMN_DATE, firstAired)
                        // Required fields with default values
                        put(
                            EpisodeReminderDatabaseHelper.COLUMN_MOVIE_ID,
                            show.getJSONObject("ids").optInt("tmdb", 0)
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COLUMN_TV_SHOW_NAME,
                            show.optString("title", "NULL")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COLUMN_NAME,
                            episode.optString("title", "NULL")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COLUMN_EPISODE_NUMBER,
                            episode.optString("number", "NULL")
                        )

                        // Episode details
                        put(
                            EpisodeReminderDatabaseHelper.COL_SEASON,
                            episode.optInt("season")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_EPISODE_TRAKT_ID,
                            episode.getJSONObject("ids").optInt("trakt")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_EPISODE_TVDB,
                            episode.getJSONObject("ids").optInt("tvdb")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_EPISODE_IMDB,
                            episode.getJSONObject("ids").optString("imdb")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_EPISODE_TMDB,
                            episode.getJSONObject("ids").optInt("tmdb")
                        )

                        // Show details
                        put(
                            EpisodeReminderDatabaseHelper.COL_SHOW_YEAR,
                            show.optInt("year")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_SHOW_TRAKT_ID,
                            show.getJSONObject("ids").optInt("trakt")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_SHOW_SLUG,
                            show.getJSONObject("ids").optString("slug")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_SHOW_TVDB,
                            show.getJSONObject("ids").optInt("tvdb")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_SHOW_IMDB,
                            show.getJSONObject("ids").optString("imdb")
                        )
                    }
                    epDbHelper.writableDatabase.insert(
                        EpisodeReminderDatabaseHelper.TABLE_EPISODE_REMINDERS,
                        null,
                        values
                    )
                }
            }

            // Fetch movies calendar
            val moviesUrl = "https://api.trakt.tv/calendars/all/movies/$today/7"
            val moviesRequest = createRequest(moviesUrl)
            executeRequest(moviesRequest) { movieResponse ->
                val moviesArray = JSONArray(movieResponse)
                for (i in 0 until moviesArray.length()) {
                    val item = moviesArray.getJSONObject(i)
                    val releaseDate = item.optString("released", "NULL")
                    val movie = item.getJSONObject("movie")

                    val values = ContentValues().apply {
                        put(EpisodeReminderDatabaseHelper.COL_TYPE, "movie")
                        put(EpisodeReminderDatabaseHelper.COLUMN_DATE, releaseDate)
                        put(
                            EpisodeReminderDatabaseHelper.COLUMN_MOVIE_ID,
                            movie.getJSONObject("ids").optInt("tmdb", 0)
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COLUMN_TV_SHOW_NAME,
                            movie.optString("title", "NULL")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_YEAR,
                            movie.optInt("year")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_SHOW_TRAKT_ID,
                            movie.getJSONObject("ids").optInt("trakt")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_SLUG,
                            movie.getJSONObject("ids").optString("slug")
                        )
                        put(
                            EpisodeReminderDatabaseHelper.COL_IMDB,
                            movie.getJSONObject("ids").optString("imdb")
                        )
                        put(EpisodeReminderDatabaseHelper.COLUMN_NAME, "")
                        put(EpisodeReminderDatabaseHelper.COLUMN_EPISODE_NUMBER, "")
                    }
                    epDbHelper.writableDatabase.insert(
                        EpisodeReminderDatabaseHelper.TABLE_EPISODE_REMINDERS,
                        null,
                        values
                    )
                }
            }

            withContext(Dispatchers.Main) {
                callback()
            }
        }
    }

    private fun createRequest(url: String): Request {
        return Request.Builder()
            .url(url)
            .get()
            .addHeader("Content-Type", "application/json")
            .addHeader("trakt-api-version", "2")
            .addHeader("trakt-api-key", clientId ?: "")
            .build()
    }

    private fun executeRequest(request: Request, onResponse: (String) -> Unit) {
        try {
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                response.body.string().let { onResponse(it) }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /**
     * Gets (or creates) a writable database.
     *
     * @throws SQLException if the database cannot be opened for writing.
     */
    @Throws(SQLException::class)
    private fun open() {
        mDatabase = mDatabaseHelper.writableDatabase
    }

    /**
     * Shows a dialog with the given message and a positive (triggering the given listener) and
     * negative (does nothing) button.
     *
     * @param message    the message to be displayed
     * @param okListener the listener that should be triggered
     * when the user presses the positive button.
     */
    private fun showMessageOKCancel(message: String, okListener: DialogInterface.OnClickListener) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(message)
            .setPositiveButton(
                requireContext().applicationContext.resources.getString(R.string.no_permission_dialog_ok), okListener)
            .setNegativeButton(
                requireContext().applicationContext.resources.getString(R.string.no_permission_dialog_cancel), null)
            .create()
            .show()
    }

    /**
     * Sets a new adapter only containing the shows that fit the search query.
     * If a filter is being used, the retrieved shows will be filtered
     * and the adapter will be replaced again.
     *
     * @param query the text that the show title should contain.
     */
    fun search(query: String) {
        if (query != "") {
            mSearchView = true
            CoroutineScope(Dispatchers.Main).launch {
                // Database operations on IO dispatcher
                val shows = withContext(Dispatchers.IO) {
                    getShowsFromDatabase(query, MovieDatabaseHelper.COLUMN_ID + " DESC", null)
                }

                // UI updates on Main dispatcher
                mSearchShowArrayList = shows

                mSearchShowAdapter.updateData(mSearchShowArrayList)

                mShowView.adapter = mSearchShowAdapter
            }
            // Only use the filter if the user has gone to the FilterActivity in this session.
            if (usedFilter) {
                filterAdapter()
            }
        }
    }

    companion object {
        private var mDatabaseUpdate = false
        const val EPISODE_NUMBER = "episode_number"
        const val EPISODE_RATING = "episode_rating"
        const val EPISODE_WATCH_DATE = "episode_watch_date"
        const val EPISODE_REVIEW = "episode_review"
        const val SEASONS = "season"
        const val IS_MOVIE = "is_movie"
        const val IS_UPCOMING = "is_upcoming"
        const val UPCOMING_DATE = "upcoming_date"
        const val UPCOMING_TIME = "upcoming_time"
        const val UPCOMING_TYPE = "upcoming_type"
        const val UPCOMING_EPISODE_NAME = "upcoming_episode_name"
        const val UPCOMING_EPISODE_NUMBER = "number"
        const val EPISODE = "episode"

        fun newSavedInstance(): ListFragment {
            return ListFragment()
        }

        fun databaseUpdate() {
            mDatabaseUpdate = true
        }

        private val isoYearOnlyRegex = Regex("^\\d{4}-00-00$")
        private val isoYearMonthRegex = Regex("^\\d{4}-\\d{2}-00$")
        private val legacyYearOnlyRegex = Regex("^00-00-\\d{4}$")
        private val legacyMonthYearRegex = Regex("^00-\\d{2}-\\d{4}$")

        private val isoDateFormatLocal = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        }

        private val legacyDateFormatLocal = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false }
        }

        internal fun parseSortableDate(dateString: String?): Date? {
            if (dateString.isNullOrBlank()) return null
            val trimmed = dateString.trim()
            val normalized = when {
                isoYearOnlyRegex.matches(trimmed) -> "${trimmed.substring(0, 4)}-01-01"
                isoYearMonthRegex.matches(trimmed) -> "${trimmed.substring(0, 7)}-01"
                legacyYearOnlyRegex.matches(trimmed) -> "${trimmed.substring(6, 10)}-01-01"
                legacyMonthYearRegex.matches(trimmed) ->
                    "${trimmed.substring(6, 10)}-${trimmed.substring(3, 5)}-01"
                else -> trimmed
            }

            return try {
                isoDateFormatLocal.get()?.parse(normalized)
            } catch (e: ParseException) {
                try {
                    legacyDateFormatLocal.get()?.parse(normalized)
                } catch (e2: ParseException) {
                    null
                }
            }
        }
    }

    private fun loadChipOrder() {
        val json = preferences.getString("chip_order", null)
        if (json != null) {
            val type = object : TypeToken<MutableList<ChipInfo>>() {}.type
            val loadedChips: MutableList<ChipInfo> = gson.fromJson(json, type)

            // Update IDs to match current R.id values
            val currentIdMap = mapOf(
                "all" to R.id.chipAll,
                "watching" to R.id.chipWatching,
                "watched" to R.id.chipWatched,
                "on_hold" to R.id.chipOnHold,
                "dropped" to R.id.chipDropped,
                "plan_to_watch" to R.id.chipPlanToWatch,
                "upcoming" to R.id.chipUpcoming
            )

            chipInfos = loadedChips.map { chip ->
                val newId = currentIdMap[chip.tag]
                if (newId != null && newId != chip.id) {
                    chip.copy(id = newId)
                } else {
                    chip
                }
            }.toMutableList()

            // Check for newly added ones
            val existingTags = chipInfos.map { it.tag }.toSet()
            if (!existingTags.contains("on_hold")) {
                chipInfos.add(
                    chipInfos.size - 2, // Add before plan_to_watch and upcoming
                    ChipInfo(R.id.chipOnHold, getString(R.string.on_hold), "on_hold", true)
                )
            }
            if (!existingTags.contains("dropped")) {
                chipInfos.add(
                    chipInfos.size - 2, // Add before plan_to_watch and upcoming
                    ChipInfo(R.id.chipDropped, getString(R.string.dropped), "dropped", true)
                )
            }
        } else {
            chipInfos = mutableListOf(
                ChipInfo(R.id.chipAll, getString(R.string.all), "all", true),
                ChipInfo(R.id.chipWatching, getString(R.string.watching), "watching", true),
                ChipInfo(R.id.chipWatched, getString(R.string.watched), "watched", true),
                ChipInfo(R.id.chipOnHold, getString(R.string.on_hold), "on_hold", true),
                ChipInfo(R.id.chipDropped, getString(R.string.dropped), "dropped", true),
                ChipInfo(
                    R.id.chipPlanToWatch,
                    getString(R.string.plan_to_watch),
                    "plan_to_watch",
                    true
                ),
                ChipInfo(R.id.chipUpcoming, getString(R.string.upcoming), "upcoming", true)
            )
        }
    }

    private fun saveChipOrder(chips: List<ChipInfo>) {
        val json = gson.toJson(chips)
        preferences.edit {
            putString("chip_order", json)
        }
    }

    private fun applyChipOrder() {
        binding.chipGroup.removeAllViews()
        for (chipInfo in chipInfos) {
            val chip = Chip(requireContext()).apply {
                id = chipInfo.id
                text = chipInfo.name
                tag = chipInfo.tag
                isCheckable = true
                visibility = if (chipInfo.isVisible) View.VISIBLE else View.GONE

            }
            binding.chipGroup.addView(chip)
        }
        setChipListeners()

        if (binding.chipGroup.checkedChipId == -1) {
            val allChip = binding.chipGroup.findViewById<Chip>(R.id.chipAll)
            if (allChip != null && allChip.isVisible) {
                allChip.isChecked = true
            } else {
                for (chipInfo in chipInfos) {
                    if (chipInfo.isVisible) {
                        binding.chipGroup.findViewById<Chip>(chipInfo.id)?.isChecked = true
                        break
                    }
                }
            }
        }
    }

    private fun getOtherChips(chipId: Int): List<Chip> {
        val otherChips = mutableListOf<Chip>()
        for (i in 0 until binding.chipGroup.childCount) {
            val chip = binding.chipGroup.getChildAt(i) as Chip
            if (chip.id != chipId) {
                otherChips.add(chip)
            }
        }
        return otherChips
    }
}