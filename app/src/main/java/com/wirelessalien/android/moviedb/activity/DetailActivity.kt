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
import android.app.Activity
import android.app.UiModeManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.icu.text.DateFormat
import android.icu.text.DateFormatSymbols
import android.icu.text.NumberFormat
import android.os.Bundle
import android.text.InputType
import android.text.SpannableString
import android.util.Log
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.View.OnFocusChangeListener
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcher
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.core.view.WindowCompat
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.palette.graphics.Palette
import androidx.preference.PreferenceManager
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.squareup.picasso.Picasso
import com.squareup.picasso.Picasso.LoadedFrom
import com.squareup.picasso.Target
import com.wirelessalien.android.moviedb.BuildConfig
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.adapter.CastBaseAdapter
import com.wirelessalien.android.moviedb.adapter.EpisodePagerAdapter
import com.wirelessalien.android.moviedb.adapter.ReleaseDatesAdapter
import com.wirelessalien.android.moviedb.adapter.ReviewAdapter
import com.wirelessalien.android.moviedb.adapter.SectionsPagerAdapter
import com.wirelessalien.android.moviedb.adapter.SimilarMovieBaseAdapter
import com.wirelessalien.android.moviedb.adapter.VideoAdapter
import com.wirelessalien.android.moviedb.adapter.WatchProviderAdapter
import com.wirelessalien.android.moviedb.databinding.ActivityDetailBinding
import com.wirelessalien.android.moviedb.databinding.BottomSheetVideosBinding
import com.wirelessalien.android.moviedb.databinding.CollectionDialogTraktBinding
import com.wirelessalien.android.moviedb.databinding.DialogDateFormatBinding
import com.wirelessalien.android.moviedb.databinding.DialogReleaseDetailsBinding
import com.wirelessalien.android.moviedb.databinding.DialogYearMonthPickerBinding
import com.wirelessalien.android.moviedb.databinding.FragmentButtonsDescriptionBinding
import com.wirelessalien.android.moviedb.databinding.HistoryDialogTraktBinding
import com.wirelessalien.android.moviedb.databinding.RatingDialogBinding
import com.wirelessalien.android.moviedb.databinding.RatingDialogTraktBinding
import com.wirelessalien.android.moviedb.databinding.ReviewItemBinding
import com.wirelessalien.android.moviedb.fragment.LastEpisodeFragment
import com.wirelessalien.android.moviedb.fragment.LastEpisodeFragment.Companion.newInstance
import com.wirelessalien.android.moviedb.fragment.ListBottomSheetFragmentTkt
import com.wirelessalien.android.moviedb.fragment.ListFragment.Companion.databaseUpdate
import com.wirelessalien.android.moviedb.fragment.ListTmdbBottomSheetFragment
import com.wirelessalien.android.moviedb.fragment.ReviewFragment
import com.wirelessalien.android.moviedb.fragment.SimklEpisodeBottomSheetFragment
import com.wirelessalien.android.moviedb.fragment.TraktEpisodeBottomSheetFragment
import com.wirelessalien.android.moviedb.helper.ConfigHelper.getConfigValue
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.helper.SimklDatabaseHelper
import com.wirelessalien.android.moviedb.helper.TmdbDetailsDatabaseHelper
import com.wirelessalien.android.moviedb.helper.TraktDatabaseHelper
import com.wirelessalien.android.moviedb.simkl.SimklSync
import com.wirelessalien.android.moviedb.tmdb.account.AddRating
import com.wirelessalien.android.moviedb.tmdb.account.AddToFavourites
import com.wirelessalien.android.moviedb.tmdb.account.AddToWatchlist
import com.wirelessalien.android.moviedb.tmdb.account.DeleteRating
import com.wirelessalien.android.moviedb.tmdb.account.GetAccountState
import com.wirelessalien.android.moviedb.trakt.TraktSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.round

/**
 * This class provides all the details about the shows.
 * It also manages personal show data.
 */
class DetailActivity : BaseActivity(), ListTmdbBottomSheetFragment.OnListCreatedListener, LastEpisodeFragment.OnUpcomingEpisodeClickListener {
    private var apiKey: String? = null
    private var tktaccessToken: String? = null
    private var simklAccessToken: String? = null
    private var simklClientId: String? = null
    private var simklStatus: String? = null
    private var simklRating: Int = 0
    private var apiReadAccessToken: String? = null
    private var tktApiKey: String? = null
    private lateinit var castAdapter: CastBaseAdapter
    private lateinit var crewAdapter: CastBaseAdapter
    private lateinit var castArrayList: ArrayList<JSONObject>
    private lateinit var crewArrayList: ArrayList<JSONObject>
    private lateinit var similarMovieAdapter: SimilarMovieBaseAdapter
    private lateinit var episodeViewPager: ViewPager2
    private lateinit var episodePagerAdapter: EpisodePagerAdapter
    private lateinit var similarMovieArrayList: ArrayList<JSONObject>
    private var sessionId: String? = null
    private var accountId: String? = null
    private lateinit var database: SQLiteDatabase
    private lateinit var databaseHelper: MovieDatabaseHelper
    private var movieId = 0
    private var currentImdbId: String? = null
    private var seasons: JSONArray? = null
    private var lastEpisode: JSONObject? = null
    private var nextEpisode: JSONObject? = null
    private lateinit var target: Target
    private val voteAverage: String? = null
    private var numSeason = 0
    private var showName: String? = null
    private var totalEpisodes: Int? = null
    private var seenEpisode = 0
    private var isMovie = true
    private var context: Context = this
    private lateinit var jMovieObject: JSONObject
    private lateinit var movieDataObject: JSONObject
    private var imdbId: String? = null
    private var traktCheckingObject: JSONObject? = null
    private var traktMediaObject: JSONObject? = null
    private var genres: String? = ""
    private var startDate: Date? = null
    private var finishDate: Date? = null
    private lateinit var mActivity: Activity
    private val MAX_RETRY_COUNT = 2
    private var retryCount = 0
    private var added = false
    private var showTitle: SpannableString? = null
    private var movieTitle: String? = null
    private var movieYear: String? = null
    private lateinit var palette: Palette
    private var darkMutedColor = 0
    private var lightMutedColor = 0
    private var isInCollection = false
    private var isInWatchlist = false
    private var isInHistory = false
    private var isInFavourite = false
    private var isInWatched = false
    private var isInRating = false
    private lateinit var binding: ActivityDetailBinding

    private lateinit var preferences: SharedPreferences
    private var showNextEpisodePref: Boolean = false
    private var hideFetchedRatings: Boolean = false
    private var currentPosterPath: String? = null
    private var currentBackdropPath: String? = null

    // Indicate whether network items have loaded.
    private var mMovieDetailsLoaded = false
    private var mSimilarMoviesLoaded = false
    private var mCastAndCrewLoaded = false
    private var mVideosLoaded = false
    private var videos: JSONArray? = null
    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(
            layoutInflater
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        preferences = PreferenceManager.getDefaultSharedPreferences(this)
        showNextEpisodePref = preferences.getBoolean(PREFS_SHOW_NEXT_EPISODE, false)
        hideFetchedRatings = preferences.getBoolean("key_hide_fetched_ratings", false)
        
        val hiddenChipsPlay = preferences.getStringSet("hidden_chips", emptySet()) ?: emptySet()
        if (!hiddenChipsPlay.contains("playBtn")) {
            binding.playBtn.visibility = android.view.View.VISIBLE
            binding.playBtn.setOnClickListener {
                handlePlayAction()
            }
        } else {
            binding.playBtn.visibility = android.view.View.GONE
        }

        val hiddenChips = preferences.getStringSet("hidden_chips", emptySet()) ?: emptySet()
        if (hiddenChips.contains("searchBtn")) {
            binding.searchBtn.visibility = View.GONE
        }
        apiKey = getConfigValue(applicationContext, "api_key")
        apiReadAccessToken = getConfigValue(applicationContext, "api_read_access_token")
        tktApiKey = getConfigValue(applicationContext, "client_id")
        tktaccessToken = preferences.getString("trakt_access_token", null)
        simklClientId = getConfigValue(applicationContext, "simkl_client_id")
        simklAccessToken = preferences.getString("simkl_access_token", null)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        binding.appBarLayout.addOnOffsetChangedListener { appBarLayout, verticalOffset ->
            if (abs(verticalOffset) == appBarLayout.totalScrollRange) {
                // Collapsed
                supportActionBar?.title = showTitle
            } else if (verticalOffset == 0) {
                // Expanded
                supportActionBar?.title = ""
            } else {
                // Somewhere in between
                supportActionBar?.title = ""
            }
        }
        episodeViewPager = binding.episodeViewPager
        episodePagerAdapter = EpisodePagerAdapter(this)

        // Create a variable with the application context that can be used
        // when data is retrieved.
        mActivity = this
        movieId = 0
        context = this
        seenEpisode = 0
        movieDataObject = JSONObject()

        // RecyclerView to display the cast of the show.
        binding.castRecyclerView.setHasFixedSize(true) // Improves performance (if size is static)
        val castLinearLayoutManager = LinearLayoutManager(
            this,
            LinearLayoutManager.HORIZONTAL, false
        )
        binding.castRecyclerView.layoutManager = castLinearLayoutManager

        // RecyclerView to display the crew of the show.
        binding.crewRecyclerView.setHasFixedSize(true) // Improves performance (if size is static)
        val crewLinearLayoutManager = LinearLayoutManager(
            this,
            LinearLayoutManager.HORIZONTAL, false
        )
        binding.crewRecyclerView.layoutManager = crewLinearLayoutManager

        // RecyclerView to display similar shows to this one.
        binding.movieRecyclerView.setHasFixedSize(true) // Improves performance (if size is static)
        val movieLinearLayoutManager = LinearLayoutManager(
            this,
            LinearLayoutManager.HORIZONTAL, false
        )
        binding.movieRecyclerView.layoutManager = movieLinearLayoutManager

        // RecyclerView to display review shows to this one.
        binding.recyclerViewReviews.setHasFixedSize(true) // Improves performance (if size is static)
        val reviewLinearLayoutManager = LinearLayoutManager(
            this,
            LinearLayoutManager.HORIZONTAL, false
        )
        binding.recyclerViewReviews.layoutManager = reviewLinearLayoutManager

        val adapter = ArrayAdapter.createFromResource(this, R.array.categories, android.R.layout.simple_dropdown_item_1line)
        binding.categories.setAdapter(adapter)

        // Make the views invisible if the user collapsed the view.
        if (!preferences.getBoolean(CAST_VIEW_PREFERENCE, false)) {
            binding.castRecyclerView.visibility = View.GONE
            binding.castTitle.visibility = View.GONE
        }

        if (!preferences.getBoolean(CREW_VIEW_PREFERENCE, false)) {
            binding.crewRecyclerView.visibility = View.GONE
            binding.crewTitle.visibility = View.GONE
        }

        if (!preferences.getBoolean(RECOMMENDATION_VIEW_PREFERENCE, false)) {
            binding.movieRecyclerView.visibility = View.GONE
            val similarMovieTitle = binding.similarMovieTitle
            similarMovieTitle.visibility = View.GONE
        }

        when (preferences.getString("sync_provider", "local")) {
            "tmdb" -> {
                binding.btnAddToTraktWatchlist.visibility = View.GONE
                binding.btnAddToTraktFavorite.visibility = View.GONE
                binding.btnAddToTraktCollection.visibility = View.GONE
                binding.btnAddToTraktHistory.visibility = View.GONE
                binding.btnAddToTraktList.visibility = View.GONE
                binding.btnAddTraktRating.visibility = View.GONE
                binding.simklActionsLayout.visibility = View.GONE
                binding.ratingBtnTmdb.visibility = View.VISIBLE
                binding.favouriteButtonTmdb.visibility = View.VISIBLE
                binding.addToListTmdb.visibility = View.VISIBLE
                binding.watchListButtonTmdb.visibility = View.VISIBLE
                if (preferences.getBoolean("force_local_sync", false)) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
            }
            "trakt" -> {
                binding.btnAddToTraktWatchlist.visibility = View.VISIBLE
                binding.btnAddToTraktFavorite.visibility = View.VISIBLE
                binding.btnAddToTraktCollection.visibility = View.VISIBLE
                binding.btnAddToTraktHistory.visibility = View.VISIBLE
                binding.btnAddToTraktList.visibility = View.VISIBLE
                binding.btnAddTraktRating.visibility = View.VISIBLE
                binding.simklActionsLayout.visibility = View.GONE
                binding.ratingBtnTmdb.visibility = View.GONE
                binding.favouriteButtonTmdb.visibility = View.GONE
                binding.addToListTmdb.visibility = View.GONE
                binding.watchListButtonTmdb.visibility = View.GONE
                if (preferences.getBoolean("force_local_sync", false)) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
            }
            "simkl" -> {
                binding.btnAddToTraktWatchlist.visibility = View.GONE
                binding.btnAddToTraktFavorite.visibility = View.GONE
                binding.btnAddToTraktCollection.visibility = View.GONE
                binding.btnAddToTraktHistory.visibility = View.GONE
                binding.btnAddToTraktList.visibility = View.GONE
                binding.btnAddTraktRating.visibility = View.GONE
                binding.ratingBtnTmdb.visibility = View.GONE
                binding.favouriteButtonTmdb.visibility = View.GONE
                binding.addToListTmdb.visibility = View.GONE
                binding.watchListButtonTmdb.visibility = View.GONE
                binding.simklActionsLayout.visibility = View.VISIBLE
                if (preferences.getBoolean("force_local_sync", false)) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
            }
            else -> {
                binding.btnAddToTraktWatchlist.visibility = View.GONE
                binding.btnAddToTraktFavorite.visibility = View.GONE
                binding.btnAddToTraktCollection.visibility = View.GONE
                binding.btnAddToTraktHistory.visibility = View.GONE
                binding.btnAddToTraktList.visibility = View.GONE
                binding.btnAddTraktRating.visibility = View.GONE
                binding.simklActionsLayout.visibility = View.GONE
                binding.ratingBtnTmdb.visibility = View.GONE
                binding.favouriteButtonTmdb.visibility = View.GONE
                binding.addToListTmdb.visibility = View.GONE
                binding.watchListButtonTmdb.visibility = View.GONE
                binding.fabSave.visibility = View.VISIBLE
            }
        }

        sessionId = preferences.getString("access_token", null)
        accountId = preferences.getString("account_id", null)
        if (sessionId == null || accountId == null) {
            // Disable the buttons
            binding.watchListButtonTmdb.isEnabled = false
            binding.favouriteButtonTmdb.isEnabled = false
            binding.ratingBtnTmdb.isEnabled = false
            binding.addToListTmdb.isEnabled = false
            //            binding.episodeRateBtn.setEnabled(false);
        } else {
            // Enable the buttons
            binding.watchListButtonTmdb.isEnabled = true
            binding.favouriteButtonTmdb.isEnabled = true
            binding.ratingBtnTmdb.isEnabled = true
            binding.addToListTmdb.isEnabled = true
            //            binding.episodeRateBtn.setEnabled(true);
        }

        if (tktaccessToken == null) {
            binding.btnAddToTraktWatchlist.isEnabled = false
            binding.btnAddToTraktFavorite.isEnabled = false
            binding.btnAddToTraktCollection.isEnabled = false
            binding.btnAddToTraktHistory.isEnabled = false
            binding.btnAddToTraktList.isEnabled = false
            binding.btnAddTraktRating.isEnabled = false
        } else {
            binding.btnAddToTraktWatchlist.isEnabled = true
            binding.btnAddToTraktFavorite.isEnabled = true
            binding.btnAddToTraktCollection.isEnabled = true
            binding.btnAddToTraktHistory.isEnabled = true
            binding.btnAddToTraktList.isEnabled = true
            binding.btnAddTraktRating.isEnabled = true
        }

        val hasSimklToken = !simklAccessToken.isNullOrEmpty()
        binding.btnSimklStatus.isEnabled = hasSimklToken
        binding.btnSimklHistory.isEnabled = hasSimklToken
        binding.btnSimklRating.isEnabled = hasSimklToken

        // Get the movieObject from the intent that contains the necessary
        // data to display the right movie and related RecyclerViews.
        // Send the JSONObject to setMovieData() so all the data
        // will be displayed on the screen.
        val intent = intent
        isMovie = intent.getBooleanExtra("isMovie", true)
        jMovieObject = JSONObject()
        try {
            val movieObjectString = intent.getStringExtra("movieObject")
            if (movieObjectString != null) {
                setMovieData(JSONObject(movieObjectString))
                jMovieObject = JSONObject(movieObjectString)

                // Set the adapter with the (still) empty ArrayList.
                castArrayList = ArrayList()
                castAdapter = CastBaseAdapter(castArrayList, applicationContext)
                binding.castRecyclerView.adapter = castAdapter

                // Set the adapter with the (still) empty ArrayList.
                crewArrayList = ArrayList()
                crewAdapter = CastBaseAdapter(crewArrayList, applicationContext)
                binding.crewRecyclerView.adapter = crewAdapter

                // Set the adapter with the (still) empty ArrayList.
                similarMovieArrayList = ArrayList()
                similarMovieAdapter = SimilarMovieBaseAdapter(similarMovieArrayList, applicationContext)
                binding.movieRecyclerView.adapter = similarMovieAdapter
            } else {
                Log.e("DetailActivity", "movieObjectString is null")
            }
        } catch (e: JSONException) {
            e.printStackTrace()
        }
        checkNetwork()
        databaseHelper = MovieDatabaseHelper(applicationContext)
        database = databaseHelper.writableDatabase
        databaseHelper.onCreate(database)

        initializeTags()

        // Check if the show is already in the database.
        val cursor = databaseHelper.getMovieCursor(movieId)
        cursor.use { cursor1 ->
            if (cursor1.count > 0) {
                // A record has been found
                binding.fabSave.icon = ContextCompat.getDrawable(
                    applicationContext,
                    R.drawable.ic_star
                )
                binding.fabSave.text = getString(R.string.saved_tab_title)
                added = true
                binding.fabSave.visibility = View.GONE
            }
            updatePersonalDetailsViews()
        }

        binding.shimmerFrameLayout1.visibility = View.VISIBLE
        binding.shimmerFrameLayout1.startShimmer()

        lifecycleScope.launch {
            if (accountId != null && sessionId != null) {
                val typeCheck = if (isMovie) "movie" else "tv"
                val getAccountState = GetAccountState(movieId, typeCheck, mActivity)

                withContext(Dispatchers.IO) {
                    getAccountState.fetchAccountState()
                }

                val isInWatchlist = getAccountState.isInWatchlist
                val isFavourite = getAccountState.isInFavourites
                val ratingValue = getAccountState.rating

                withContext(Dispatchers.Main) {
                    if (isInWatchlist) {
                        binding.watchListButtonTmdb.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_bookmark
                        )
                    } else {
                        binding.watchListButtonTmdb.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_bookmark_border
                        )
                    }
                    if (isFavourite) {
                        binding.favouriteButtonTmdb.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_favorite
                        )
                    } else {
                        binding.favouriteButtonTmdb.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_favorite_border
                        )
                    }
                    if (ratingValue != 0.0) {
                        binding.ratingBtnTmdb.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_thumb_up
                        )
                        binding.ratingBtnTmdb.text = ratingValue.toString()
                        binding.ratingBtnTmdb.iconPadding = TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP, 2f, resources.displayMetrics
                        ).toInt()
                    } else {
                        binding.ratingBtnTmdb.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_thumb_up_border
                        )
                    }
                }
            }
            binding.shimmerFrameLayout1.visibility = View.GONE
            binding.shimmerFrameLayout1.stopShimmer()
        }

        loadBackdropImage(jMovieObject)

        val dialogShown = preferences.getBoolean("sync_provider_action_dialog_shown", false)
        if (!dialogShown) {
            showSyncProviderActionsDialog()
        }

        binding.typeChip.text = if (isMovie) getString(R.string.movie) else getString(R.string.show)

        binding.watchListButtonTmdb.setOnClickListener {
            lifecycleScope.launch {
                if (accountId != null) {
                    val typeCheck = if (isMovie) "movie" else "tv"
                    val getAccountState = GetAccountState(movieId, typeCheck, mActivity)

                    withContext(Dispatchers.IO) {
                        getAccountState.fetchAccountState()
                    }

                    val isInWatchlist = getAccountState.isInWatchlist

                    withContext(Dispatchers.Main) {
                        if (isInWatchlist) {
                            binding.watchListButtonTmdb.icon = ContextCompat.getDrawable(
                                context,
                                R.drawable.ic_bookmark_border
                            )
                            withContext(Dispatchers.IO) {
                                AddToWatchlist(movieId, typeCheck, false, mActivity).addToWatchlist()
                            }
                            binding.watchListButtonTmdb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        } else {
                            binding.watchListButtonTmdb.icon = ContextCompat.getDrawable(
                                context,
                                R.drawable.ic_bookmark
                            )
                            withContext(Dispatchers.IO) {
                                AddToWatchlist(movieId, typeCheck, true, mActivity).addToWatchlist()
                            }
                            binding.watchListButtonTmdb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    }
                } else {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.failed_to_retrieve_account_id), Toast.LENGTH_SHORT).show()
                    binding.watchListButtonTmdb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
        }

        binding.addToListTmdb.setOnClickListener {
            val typeCheck = if (isMovie) "movie" else "tv"
            val listTmdbBottomSheetFragment =
                ListTmdbBottomSheetFragment(movieId, typeCheck, mActivity, true, this)
            listTmdbBottomSheetFragment.show(
                supportFragmentManager,
                listTmdbBottomSheetFragment.tag
            )
        }
        binding.favouriteButtonTmdb.setOnClickListener {
            lifecycleScope.launch {
                if (accountId != null) {
                    val typeCheck = if (isMovie) "movie" else "tv"
                    val getAccountState = GetAccountState(movieId, typeCheck, mActivity)

                    withContext(Dispatchers.IO) {
                        getAccountState.fetchAccountState()
                    }

                    val isInFavourites = getAccountState.isInFavourites

                    withContext(Dispatchers.Main) {
                        if (isInFavourites) {
                            binding.favouriteButtonTmdb.icon = ContextCompat.getDrawable(
                                context,
                                R.drawable.ic_favorite_border
                            )
                            withContext(Dispatchers.IO) {
                                AddToFavourites(movieId, typeCheck, false, mActivity).addToFavourites()
                            }
                            binding.favouriteButtonTmdb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        } else {
                            binding.favouriteButtonTmdb.icon = ContextCompat.getDrawable(
                                context,
                                R.drawable.ic_favorite
                            )
                            withContext(Dispatchers.IO) {
                                AddToFavourites(movieId, typeCheck, true, mActivity).addToFavourites()
                            }
                            binding.favouriteButtonTmdb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    }
                } else {
                    Toast.makeText(applicationContext,
                        getString(R.string.account_id_fail_try_login_again), Toast.LENGTH_SHORT).show()
                    binding.favouriteButtonTmdb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
        }

        binding.ratingBtnTmdb.setOnClickListener {
            val dialog = BottomSheetDialog(mActivity)
            val dialogViewBinding = RatingDialogBinding.inflate(layoutInflater)
            dialog.setContentView(dialogViewBinding.root)
            dialog.show()

            val ratingSlider = dialogViewBinding.ratingSlider
            val submitButton = dialogViewBinding.btnSubmit
            val cancelButton = dialogViewBinding.btnCancel
            val deleteButton = dialogViewBinding.btnDelete
            val movieTitle = dialogViewBinding.tvTitle
            val changeStepSizeButton = dialogViewBinding.btnChangeStepSize

            // Initialize step size from SharedPreferences
            var currentStepSize = preferences.getFloat("rating_step_size", 0.1f)
            ratingSlider.stepSize = currentStepSize

            changeStepSizeButton.setOnClickListener {
                currentStepSize = if (currentStepSize == 0.1f) 1.0f else 0.1f
                preferences.edit().putFloat("rating_step_size", currentStepSize).apply()
                val newValue = round(ratingSlider.value / currentStepSize) * currentStepSize
                if (newValue != ratingSlider.value) {
                    ratingSlider.value = newValue
                }
                ratingSlider.stepSize = currentStepSize
                Toast.makeText(context, "Step size: $currentStepSize", Toast.LENGTH_SHORT).show()
            }

            movieTitle.text = showTitle
            lifecycleScope.launch {
                val typeCheck = if (isMovie) "movie" else "tv"
                val getAccountState = GetAccountState(movieId, typeCheck, mActivity)

                withContext(Dispatchers.IO) {
                    getAccountState.fetchAccountState()
                }

                val previousRating = getAccountState.rating
                if (previousRating != 0.0) {
                    if (previousRating.toFloat() % currentStepSize > 0.0001) {
                        currentStepSize = 0.1f
                        preferences.edit().putFloat("rating_step_size", currentStepSize).apply()
                        ratingSlider.stepSize = currentStepSize
                    }
                    val roundedValue = round(previousRating.toFloat() / currentStepSize) * currentStepSize
                    ratingSlider.value = roundedValue
                }

                submitButton.setOnClickListener {
                    lifecycleScope.launch {
                        val type = if (isMovie) "movie" else "tv"
                        val rating = round(ratingSlider.value.toDouble())
                        val addRating = AddRating(movieId, rating, type, mActivity)
                        withContext(Dispatchers.IO) {
                            addRating.addRating()
                        }
                        if (addRating.isSuccessful()) {
                            binding.ratingBtnTmdb.icon = ContextCompat.getDrawable(
                                context,
                                R.drawable.ic_thumb_up
                            )
                            binding.ratingBtnTmdb.text = getString(R.string.number, rating.toInt())
                            binding.ratingBtnTmdb.iconPadding = TypedValue.applyDimension(
                                TypedValue.COMPLEX_UNIT_DIP, 2f, resources.displayMetrics
                            ).toInt()
                        }
                        submitButton.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        dialog.dismiss()
                    }
                }

                deleteButton.setOnClickListener {
                    lifecycleScope.launch {
                        val type = if (isMovie) "movie" else "tv"
                        val deleteRating = DeleteRating(movieId, type, mActivity)
                        withContext(Dispatchers.IO) {
                            deleteRating.deleteRating()
                        }
                        if (deleteRating.isSuccessful()) {
                            binding.ratingBtnTmdb.icon = ContextCompat.getDrawable(
                                context,
                                R.drawable.ic_thumb_up_border
                            )
                            binding.ratingBtnTmdb.text = ""
                            binding.ratingBtnTmdb.iconPadding = 0
                        }
                        deleteButton.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        dialog.dismiss()
                    }
                }

                cancelButton.setOnClickListener { dialog.dismiss() }
            }
        }

        val customTabsIntent = CustomTabsIntent.Builder().build()
        val packageName = CustomTabsClient.getPackageName(mActivity, null)

        if (packageName != null) {
            customTabsIntent.intent.setPackage(packageName)
            val connection = object : CustomTabsServiceConnection() {
                override fun onCustomTabsServiceConnected(
                    componentName: ComponentName,
                    customTabsClient: CustomTabsClient
                ) {
                    customTabsClient.warmup(0L)
                }

                override fun onServiceDisconnected(name: ComponentName) {}
            }
            if (CustomTabsClient.bindCustomTabsService(mActivity, packageName, connection)) {
                customTabsConnection = connection
            }
        } else {
            Log.w("CT", "No CT supported browser available")
        }

        binding.fab.setOnClickListener(object : View.OnClickListener {
            val typeCheck = if (isMovie) "movie" else "tv"
            override fun onClick(view: View) {
                val title = movieTitle ?: ""
                val overview = binding.movieDescription.text.toString()
                val tmdbId = movieId
                val metacriticRating = binding.metacriticRatingChip.text.toString().replace(getString(R.string.metacritic, ""), "").trim()
                val rottenTomatoRating = binding.rottenTomatoesRatingChip.text.toString().replace(getString(R.string.r_tomatoes, ""), "").trim()
                val imdbRating = binding.imdbRatingChip.text.toString().replace(getString(R.string.imdb, ""), "").trim()
                val tmdbRating = binding.rating.text.toString().trim()
                val tmdbLink = "https://www.themoviedb.org/$typeCheck/$tmdbId"

                var userRatingString = ""
                var reviewString = ""
                var timesWatchedString = "0"
                val cursorr = databaseHelper.getMovieCursor(movieId)
                cursorr.use {
                    if (it.moveToFirst()) {
                        val ratingIdx = it.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
                        val personalRating = if (!it.isNull(ratingIdx)) com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayFloat(it.getInt(ratingIdx)) else 0f
                        if (personalRating > 0) {
                            val localizedTen = String.format(Locale.getDefault(), "%d", 10)
                            userRatingString = getString(R.string.rating_format, personalRating, localizedTen)
                        }
                        reviewString = it.getString(it.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW)) ?: ""
                        
                        var watched = 0
                        if (!it.isNull(it.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                            && it.getString(it.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED)) != ""
                        ) {
                            watched = it.getInt(it.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                        } else if (it.getInt(it.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_CATEGORIES)) == MovieDatabaseHelper.CATEGORY_WATCHED) {
                            watched = 1
                        }
                        timesWatchedString = if (watched > 0) watched.toString() else "0"
                    }
                }

                val sb = java.lang.StringBuilder()
                val typeName = if (isMovie) "movie" else "show"
                sb.append("Check out this $typeName: *$title*\n\n")
                
                if (overview.isNotEmpty() && overview != "Overview not available") {
                    sb.append("*Overview:*\n$overview\n\n")
                }
                
                sb.append("*TMDB Link:*\n$tmdbLink\n\n")

                val tapToReveal = getString(R.string.tap_to_reveal)
                val notAvailable = "N/A"
                val isShareableRating: (String) -> Boolean = {
                    it.isNotBlank() &&
                        !it.equals(tapToReveal, ignoreCase = true) &&
                        !it.equals(notAvailable, ignoreCase = true)
                }
                val hasRealRatings = listOf(tmdbRating, imdbRating, metacriticRating, rottenTomatoRating)
                    .any(isShareableRating)
                if (hasRealRatings) {
                    sb.append("*Ratings:*\n")
                    if (isShareableRating(tmdbRating)) sb.append("• TMDB: $tmdbRating\n")
                    if (isShareableRating(imdbRating)) sb.append("• IMDb: $imdbRating\n")
                    if (isShareableRating(metacriticRating)) sb.append("• Metacritic: $metacriticRating\n")
                    if (isShareableRating(rottenTomatoRating)) sb.append("• Rotten Tomatoes: $rottenTomatoRating\n")
                    sb.append("\n")
                }

                if (userRatingString.isNotEmpty() || reviewString.isNotEmpty() || timesWatchedString != "0") {
                    sb.append("*My Thoughts:*\n")
                    if (timesWatchedString != "0") sb.append("• I watched this $timesWatchedString times\n")
                    if (userRatingString.isNotEmpty()) sb.append("• My Rating: $userRatingString\n")
                    if (reviewString.isNotEmpty()) sb.append("• My Review: $reviewString\n")
                    sb.append("\n")
                }

                val shareText = sb.toString().trimEnd()

                val shareIntent = Intent(Intent.ACTION_SEND)
                shareIntent.type = "text/plain"
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_2)))
            }
        })

        if (!isMovie) {
            binding.revenueText.visibility = View.GONE
            binding.revenueDataText.visibility = View.GONE
        }

        if (isMovie) {
            binding.episodeViewPager.visibility = View.GONE
            binding.episodeButtonsContainer.visibility = View.GONE
            binding.allEpisodeBtn.visibility = View.GONE
            binding.episodeText.visibility = View.GONE
        }

        binding.episodeGroupBtn.setOnClickListener {
            binding.shimmerFrameLayout1.visibility = View.VISIBLE
            binding.shimmerFrameLayout1.startShimmer()
            
            lifecycleScope.launch {
                val traktAccessToken = preferences.getString("trakt_access_token", null)
                val traktId = if (traktAccessToken != null) {
                    fetchTraktId(movieId, imdbId)
                } else {
                    null
                }
                
                binding.shimmerFrameLayout1.visibility = View.GONE
                binding.shimmerFrameLayout1.stopShimmer()
                
                val bottomSheet = com.wirelessalien.android.moviedb.fragment.EpisodeGroupBottomSheet()
                val bundle = Bundle().apply {
                    putInt("tvShowId", movieId)
                    putString("tvShowName", showName)
                    putString("tmdbObject", movieDataObject.toString())
                    
                    if (traktId != null) {
                        putInt("traktId", traktId)
                    }
                    
                    val groups = movieDataObject.optJSONObject("episode_groups")?.optJSONArray("results")?.toString() ?: "[]"
                    putString("episodeGroupsJson", groups)
                    
                }
                bottomSheet.arguments = bundle
                bottomSheet.show(supportFragmentManager, "EpisodeGroupBottomSheet")
            }
        }

        binding.allEpisodeBtn.setOnClickListener {
            binding.shimmerFrameLayout1.visibility = View.VISIBLE
            binding.shimmerFrameLayout1.startShimmer()

            lifecycleScope.launch {
                val traktAccessToken = preferences.getString("trakt_access_token", null)
                val traktId = if (traktAccessToken != null) {
                    fetchTraktId(movieId, imdbId)
                } else {
                    null
                }

                binding.shimmerFrameLayout1.visibility = View.GONE
                binding.shimmerFrameLayout1.stopShimmer()

                val iIntent = Intent(applicationContext, TVSeasonDetailsActivity::class.java).apply {
                    putExtra("tvShowId", movieId)
                    putExtra("numSeasons", numSeason)
                    putExtra("tvShowName", showName)
                    putExtra("traktId", traktId)
                    putExtra("tmdbObject", movieDataObject.toString())
                }
                startActivity(iIntent)
            }
        }

        binding.moviePoster.setOnClickListener {
            val imageIntent = Intent(applicationContext, MovieImageActivity::class.java)
            imageIntent.putExtra("movieId", movieId)
            imageIntent.putExtra("isMovie", isMovie)
            imageIntent.putExtra("image_type", "poster")
            startActivity(imageIntent)
        }

        binding.movieImage.setOnClickListener {
            val imageIntent = Intent(applicationContext, MovieImageActivity::class.java)
            imageIntent.putExtra("movieId", movieId)
            imageIntent.putExtra("isMovie", isMovie)
            imageIntent.putExtra("image_type", "backdrop")
            startActivity(imageIntent)
        }

        binding.fabSave.setOnClickListener {
            if (added) {

                // Remove the show from the database.
                databaseHelper.deleteMovie(movieId)

                // Remove all episodes related to the show from the database.
                databaseHelper.deleteEpisodesForMovie(movieId)

                added = false
                binding.fabSave.icon = ContextCompat.getDrawable(
                    this,
                    R.drawable.ic_star_border
                )
                databaseUpdate()
                binding.fabSave.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                finish()
            } else {
                val showValues = ContentValues()

                // Only show the dialog if the user specified so in the preferences.
                if (preferences.getBoolean(SHOW_SAVE_DIALOG_PREFERENCE, false)) {

                    // Ask in which category the show should be placed.
                    val categoriesDialog = MaterialAlertDialogBuilder(this)
                    categoriesDialog.setTitle(getString(R.string.category_picker))
                    categoriesDialog.setItems(R.array.categories) { _: DialogInterface?, which: Int ->
                        val category = getCategoryNumber(which)
                        showValues.put(
                            MovieDatabaseHelper.COLUMN_CATEGORIES,
                            category
                        )

                        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
                        if (category == MovieDatabaseHelper.CATEGORY_WATCHING) {
                            showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, currentDate)
                        } else if (category == MovieDatabaseHelper.CATEGORY_WATCHED) {
                            showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, currentDate)
                            showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, currentDate)
                        }

                        // Add the show to the database
                        addMovieToDatabase(showValues)
                        addItemtoTmdb()
                        // If the selected category is CATEGORY_WATCHED, add seasons and episodes to the database
                        if (getCategoryNumber(which) == MovieDatabaseHelper.CATEGORY_WATCHED) {
                            addSeasonsAndEpisodesToDatabase()
                            lifecycleScope.launch {
                                if (!isMovie) {
                                    updateEpisodeFragments()
                                }
                            }
                        }
                        if (showNextEpisodePref && !isMovie && added) {
                            lifecycleScope.launch {
                                updateEpisodeFragments()
                            }
                        }
                        binding.fabSave.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        binding.editIcon.visibility = View.VISIBLE
                        updatePersonalDetailsViews()
                    }
                    categoriesDialog.show()
                } else {
                    // If no dialog is shown, add the show to the default category.
                    showValues.put(
                        MovieDatabaseHelper.COLUMN_CATEGORIES,
                        MovieDatabaseHelper.CATEGORY_WATCHING
                    )
                    val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
                    showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, currentDate)
                    addMovieToDatabase(showValues)
                    addItemtoTmdb()
                    if (showNextEpisodePref && !isMovie && added) {
                        lifecycleScope.launch {
                            updateEpisodeFragments()
                        }
                    }
                    binding.fabSave.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    binding.editIcon.visibility = View.VISIBLE
                    updatePersonalDetailsViews()
                }
            }
        }

        val searchEngineUrl =
            preferences.getString(SEARCH_ENGINE_PREFERENCE, "https://www.google.com/search?q=")
        binding.searchBtn.setOnClickListener {
            val url = "$searchEngineUrl$movieTitle $movieYear"
            val builder = CustomTabsIntent.Builder()
            val customTabIntent = builder.build()
            if (customTabIntent.intent.resolveActivity(packageManager) != null) {
                customTabIntent.launchUrl(this, url.toUri())
            } else {
                val browserIntent = Intent(Intent.ACTION_VIEW, url.toUri())
                startActivity(browserIntent)
            }
        }

        OnBackPressedDispatcher().addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val editShowDetails = binding.editShowDetails
                if (editShowDetails.visibility != View.GONE) {
                    // Clear the focus (in case it has the focus)
                    // so the content will be saved when the user leaves.
                    binding.categories.clearFocus()
                    binding.timesWatched.clearFocus()
                    binding.showRating.clearFocus()
                    binding.movieReview.clearFocus()
                }
                setResult(RESULT_CANCELED)
                finish()
            }
        })

        isInCollection = TraktDatabaseHelper(context).use { db ->
            db.isMovieInCollection(movieId)
        }

        isInWatchlist = TraktDatabaseHelper(context).use { db ->
            db.isMovieInWatchlist(movieId)
        }

        isInFavourite = TraktDatabaseHelper(context).use { db ->
            db.isMovieInFavorite(movieId)
        }

        isInWatched = TraktDatabaseHelper(context).use { db ->
            db.isMovieInWatched(movieId)
        }

        isInRating = TraktDatabaseHelper(context).use { db ->
            db.isMovieInRating(movieId)
        }

        val rating = TraktDatabaseHelper(context).use { db ->
            db.getMovieRating(movieId)
        }

        binding.btnAddToTraktWatchlist.icon = if (isInWatchlist) {
            ContextCompat.getDrawable(context, R.drawable.ic_bookmark)
        } else {
            ContextCompat.getDrawable(context, R.drawable.ic_bookmark_border)
        }

        binding.btnAddToTraktFavorite.icon = if (isInFavourite) {
            ContextCompat.getDrawable(context, R.drawable.ic_favorite)
        } else {
            ContextCompat.getDrawable(context, R.drawable.ic_favorite_border)
        }

        binding.btnAddToTraktCollection.icon = if (isInCollection) {
            ContextCompat.getDrawable(context, R.drawable.ic_collection)
        } else {
            ContextCompat.getDrawable(context, R.drawable.ic_collection_border)
        }

        binding.btnAddTraktRating.icon = if (isInRating) {
            ContextCompat.getDrawable(context, R.drawable.ic_thumb_up)
        } else {
            ContextCompat.getDrawable(context, R.drawable.ic_thumb_up_border)
        }

        if (isInWatched) {
            binding.btnAddToTraktHistory.icon = ContextCompat.getDrawable(context, R.drawable.ic_done_2)
            binding.btnAddToTraktHistory.text = getString(R.string.history)
        } else {
            binding.btnAddToTraktHistory.icon = ContextCompat.getDrawable(context, R.drawable.ic_history)
            binding.btnAddToTraktHistory.text = getString(R.string.history)

        }

        SimklDatabaseHelper(context).use { simklDb ->
            simklStatus = simklDb.getItemStatus(movieId, isMovie)
            simklRating = simklDb.getItemRating(movieId, isMovie)
        }
        updateSimklButtonsUI()

        binding.btnSimklStatus.setOnClickListener {
            showSimklStatusDialog()
        }

        binding.btnSimklHistory.setOnClickListener {
            showSimklHistoryDialog()
        }

        binding.btnSimklRating.setOnClickListener {
            showSimklRatingDialog()
        }

        if (showNextEpisodePref && !isMovie) {
            lifecycleScope.launch {
                updateEpisodeFragments()
            }
        }

        binding.editIcon.setOnClickListener {
            editDetails()
        }

        binding.btnAddToTraktHistory.setOnClickListener {
            showWatchOptionsDialog()
        }

        binding.btnAddToTraktCollection.setOnClickListener {
            showCollectionDialog()
        }

        binding.btnAddToTraktWatchlist.setOnClickListener {
            val currentDateTime = android.icu.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.ENGLISH
            ).apply {
                timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
            }.format(Date())

            if (isInWatchlist) {
                syncTraktData("sync/watchlist/remove", 0, "", null, null, null, null, null, null, null)
                syncTraktData("sync/watchlist/remove", 0, "", null, null, null, null, null, null, null)
            } else {
                syncTraktData("sync/watchlist", 0, "", null, currentDateTime, null, null, null, null, null)
            }
        }

        binding.btnAddToTraktFavorite.setOnClickListener {
            val currentDateTime = android.icu.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.ENGLISH
            ).apply {
                timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
            }.format(Date())

            if (isInFavourite) {
                syncTraktData("sync/favorites/remove", 0, "", null, null, null, null, null, null, null)
            } else {
                syncTraktData("sync/favorites", 0, "", currentDateTime, null, null, null, null, null, null)
            }
        }

        binding.btnAddTraktRating.setOnClickListener {
            showRateOptionDialog()
        }

        binding.btnAddToTraktList.setOnClickListener {
            val typeCheck = if (isMovie) "movie" else "show"
            val jsonBody = JSONObject().apply {
                if (isMovie) {
                    put("movies", JSONArray().apply { put(traktMediaObject) })
                } else {
                    put("shows", JSONArray().apply { put(traktMediaObject) })
                }
            }
            val listBottomSheetFragmentTkt = ListBottomSheetFragmentTkt(movieId, mActivity, true, typeCheck, jsonBody, movieDataObject, null)
            listBottomSheetFragmentTkt.show(supportFragmentManager, listBottomSheetFragmentTkt.tag)
        }

        if (preferences.getString(OMDB_API_KEY, "") == "") {
            binding.imdbRatingChip.text = "IMDb"
            binding.rottenTomatoesRatingChip.visibility = View.GONE
            binding.metacriticRatingChip.visibility = View.GONE
        }

        val rottenTomatoesUrl = "https://www.rottentomatoes.com/search?search=$movieTitle $movieYear"
        val metacriticUrl = "https://www.metacritic.com/search/$movieTitle"

        binding.rottenTomatoesRatingChip.setOnClickListener {
            launchUrl(context, rottenTomatoesUrl)
        }

        binding.metacriticRatingChip.setOnClickListener {
            launchUrl(context, metacriticUrl)
        }

        binding.justwatchIv.setOnClickListener {
            val typeCheck = if (isMovie) "movie" else "tv"
            val url = "https://www.themoviedb.org/$typeCheck/$movieId/watch?locale=${Locale.getDefault().country}"
            launchUrl(context, url)
        }

        addMenuProvider()

        binding.movieTitle.setOnLongClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("Copied Text", binding.movieTitle.text)
            clipboard.setPrimaryClip(clip)
            true
        }

        binding.releaseDateCv.setOnClickListener {
            if (isMovie) {
                showReleaseDetailsDialog()
            }
        }
    }

    private fun showReleaseDetailsDialog() {
        val dialogBinding = DialogReleaseDetailsBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this, R.style.MaterialDialog)
            .setView(dialogBinding.root)
            .create()

        dialog.show()

        if (!movieDataObject.has("release_dates")) {
            dialogBinding.emptyView.visibility = View.VISIBLE
            return
        }

        try {
            val releaseDatesObject = movieDataObject.getJSONObject("release_dates")
            val resultsArray = releaseDatesObject.getJSONArray("results")

            val localeCountry = Locale.getDefault().country
            var localeReleaseDatesJson: JSONArray? = null

            for (i in 0 until resultsArray.length()) {
                val result = resultsArray.getJSONObject(i)
                if (result.getString("iso_3166_1") == localeCountry) {
                    localeReleaseDatesJson = result.getJSONArray("release_dates")
                    break
                }
            }

            if (localeReleaseDatesJson == null || localeReleaseDatesJson.length() == 0) {
                dialogBinding.emptyView.visibility = View.VISIBLE
            } else {
                val releaseDateList = mutableListOf<JSONObject>()
                for (i in 0 until localeReleaseDatesJson.length()) {
                    releaseDateList.add(localeReleaseDatesJson.getJSONObject(i))
                }

                val adapter = ReleaseDatesAdapter(this@DetailActivity, releaseDateList)
                dialogBinding.releaseDatesRecyclerview.layoutManager = LinearLayoutManager(this@DetailActivity)
                dialogBinding.releaseDatesRecyclerview.adapter = adapter
                dialogBinding.releaseDatesRecyclerview.visibility = View.VISIBLE
            }
        } catch (e: JSONException) {
            e.printStackTrace()
            dialogBinding.emptyView.text = getString(R.string.error_loading_data)
            dialogBinding.emptyView.visibility = View.VISIBLE
        }
    }

    private fun addMenuProvider() {
        val menuHost: MenuHost = this
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_link, menu)
            }

            override fun onPrepareMenu(menu: Menu) {
                val removeMenuItem = menu.findItem(R.id.action_remove)
                removeMenuItem?.isVisible = added
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                val id = menuItem.itemId

                if (id == R.id.action_link) {
                    if (isMovie) {
                        val url = "https://www.themoviedb.org/movie/$movieId"
                        launchUrl(this@DetailActivity, url)
                    } else {
                        val url = "https://www.themoviedb.org/tv/$movieId"
                        launchUrl(this@DetailActivity, url)
                    }
                    return true
                } else if (id == R.id.action_remove) {
                    showDeleteConfirmationDialog()
                    return true
                }
                return false
            }

        }, this, Lifecycle.State.RESUMED)
    }

    private fun showDeleteConfirmationDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_deletion)
            .setMessage(R.string.confirm_delete_message)
            .setPositiveButton(R.string.yes) { _, _ ->
                databaseHelper.deleteMovie(movieId)
                databaseHelper.deleteEpisodesForMovie(movieId)
                added = false
                databaseUpdate()
                finish()
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun showSyncProviderActionsDialog() {
        val editor = preferences.edit()
        val dialog = BottomSheetDialog(this)
        val dialogViewBinding = FragmentButtonsDescriptionBinding.inflate(layoutInflater)
        dialog.setContentView(dialogViewBinding.root)
        dialog.show()

        dialogViewBinding.displayConfirmation.setOnCheckedChangeListener { _, _ ->
            editor.putBoolean("sync_provider_action_dialog_shown", true).apply()
        }
    }

    private fun tmdbBtnsVisible() {
        binding.btnAddToTraktWatchlist.visibility = View.GONE
        binding.btnAddToTraktFavorite.visibility = View.GONE
        binding.btnAddToTraktCollection.visibility = View.GONE
        binding.btnAddToTraktHistory.visibility = View.GONE
        binding.btnAddToTraktList.visibility = View.GONE
        binding.btnAddTraktRating.visibility = View.GONE
        binding.simklActionsLayout.visibility = View.GONE
        binding.ratingBtnTmdb.visibility = View.VISIBLE
        binding.favouriteButtonTmdb.visibility = View.VISIBLE
        binding.addToListTmdb.visibility = View.VISIBLE
        binding.watchListButtonTmdb.visibility = View.VISIBLE
        if (preferences.getBoolean("force_local_sync", false) && !added) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
    }

    private fun tktBtnsVisible() {
        binding.btnAddToTraktWatchlist.visibility = View.VISIBLE
        binding.btnAddToTraktFavorite.visibility = View.VISIBLE
        binding.btnAddToTraktCollection.visibility = View.VISIBLE
        binding.btnAddToTraktHistory.visibility = View.VISIBLE
        binding.btnAddToTraktList.visibility = View.VISIBLE
        binding.btnAddTraktRating.visibility = View.VISIBLE
        binding.simklActionsLayout.visibility = View.GONE
        binding.ratingBtnTmdb.visibility = View.GONE
        binding.favouriteButtonTmdb.visibility = View.GONE
        binding.addToListTmdb.visibility = View.GONE
        binding.watchListButtonTmdb.visibility = View.GONE
        if (preferences.getBoolean("force_local_sync", false) && !added) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
    }

    private fun localBtnsVisible() {
        binding.btnAddToTraktWatchlist.visibility = View.GONE
        binding.btnAddToTraktFavorite.visibility = View.GONE
        binding.btnAddToTraktCollection.visibility = View.GONE
        binding.btnAddToTraktHistory.visibility = View.GONE
        binding.btnAddToTraktList.visibility = View.GONE
        binding.btnAddTraktRating.visibility = View.GONE
        binding.simklActionsLayout.visibility = View.GONE
        binding.ratingBtnTmdb.visibility = View.GONE
        binding.favouriteButtonTmdb.visibility = View.GONE
        binding.addToListTmdb.visibility = View.GONE
        binding.watchListButtonTmdb.visibility = View.GONE
        if (!added) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
    }

    private fun simklBtnsVisible() {
        binding.btnAddToTraktWatchlist.visibility = View.GONE
        binding.btnAddToTraktFavorite.visibility = View.GONE
        binding.btnAddToTraktCollection.visibility = View.GONE
        binding.btnAddToTraktHistory.visibility = View.GONE
        binding.btnAddToTraktList.visibility = View.GONE
        binding.btnAddTraktRating.visibility = View.GONE
        binding.ratingBtnTmdb.visibility = View.GONE
        binding.favouriteButtonTmdb.visibility = View.GONE
        binding.addToListTmdb.visibility = View.GONE
        binding.watchListButtonTmdb.visibility = View.GONE
        binding.simklActionsLayout.visibility = View.VISIBLE
        if (preferences.getBoolean("force_local_sync", false) && !added) binding.fabSave.visibility = View.VISIBLE else binding.fabSave.visibility = View.GONE
    }

    private fun formatSimklStatusLabel(status: String?): String {
        return when (status) {
            "watching" -> getString(R.string.watching)
            "plantowatch" -> getString(R.string.plan_to_watch)
            "completed" -> getString(R.string.completed)
            "hold" -> getString(R.string.on_hold)
            "dropped" -> getString(R.string.dropped)
            else -> getString(R.string.status)
        }
    }

    private fun updateSimklButtonsUI() {
        binding.btnSimklStatus.text = formatSimklStatusLabel(simklStatus)
        binding.btnSimklStatus.icon = ContextCompat.getDrawable(
            context,
            if (!simklStatus.isNullOrEmpty()) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
        )

        val isSimklCompleted = simklStatus == "completed"
        binding.btnSimklHistory.icon = ContextCompat.getDrawable(
            context,
            if (isSimklCompleted) R.drawable.ic_done_2 else R.drawable.ic_history
        )
        binding.btnSimklHistory.text = getString(R.string.history)

        if (simklRating > 0) {
            binding.btnSimklRating.icon = ContextCompat.getDrawable(context, R.drawable.ic_thumb_up)
            binding.btnSimklRating.text = simklRating.toString()
        } else {
            binding.btnSimklRating.icon = ContextCompat.getDrawable(context, R.drawable.ic_thumb_up_border)
            binding.btnSimklRating.text = getString(R.string.rating1)
        }
    }

    private fun buildSimklMediaItemJson(
        toStatus: String? = null,
        watchedAt: String? = null,
        rating: Int? = null,
        ratedAt: String? = null,
        idsOnly: Boolean = false
    ): JSONObject {
        val title = if (isMovie) movieDataObject.optString("title", movieTitle ?: "")
        else movieDataObject.optString("name", movieTitle ?: "")
        val dateStr = if (isMovie) movieDataObject.optString("release_date", "")
        else movieDataObject.optString("first_air_date", "")
        val year = dateStr.take(4).toIntOrNull() ?: movieYear?.toIntOrNull() ?: 0

        val idsObj = JSONObject().apply {
            put("tmdb", movieId)
            val resolvedImdb = currentImdbId ?: imdbId
            if (!resolvedImdb.isNullOrEmpty() && resolvedImdb != "null") {
                put("imdb", resolvedImdb)
            }
        }

        val mediaItem = JSONObject().apply {
            if (!idsOnly) {
                if (toStatus != null) put("to", toStatus)
                if (watchedAt != null) put("watched_at", watchedAt)
                if (rating != null) put("rating", rating)
                if (ratedAt != null) put("rated_at", ratedAt)
                if (title.isNotEmpty()) put("title", title)
                if (year > 0) put("year", year)
            }
            put("ids", idsObj)
        }

        return JSONObject().apply {
            if (isMovie) {
                put("movies", JSONArray().put(mediaItem))
            } else {
                put("shows", JSONArray().put(mediaItem))
            }
        }
    }

    private fun showSimklStatusDialog() {
        // Simkl movies only accept plantowatch, completed, and dropped (movies skip watching and hold)
        val statusOptions: List<Pair<String, String>> = if (isMovie) {
            mutableListOf(
                getString(R.string.plan_to_watch) to "plantowatch",
                getString(R.string.completed) to "completed",
                getString(R.string.dropped) to "dropped"
            )
        } else {
            mutableListOf(
                getString(R.string.watching) to "watching",
                getString(R.string.plan_to_watch) to "plantowatch",
                getString(R.string.completed) to "completed",
                getString(R.string.on_hold) to "hold",
                getString(R.string.dropped) to "dropped"
            )
        }.apply {
            if (!simklStatus.isNullOrEmpty()) {
                add(getString(R.string.remove_from_simkl) to "remove")
            }
        }

        val labels = statusOptions.map { it.first }.toTypedArray()
        val currentIdx = statusOptions.indexOfFirst { it.second == simklStatus }

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.status))
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                val chosen = statusOptions[which].second
                if (chosen == "remove") {
                    removeSimklItemFromHistoryAndWatchlist()
                } else {
                    syncSimklStatus(chosen)
                }
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun syncSimklStatus(status: String) {
        val token = simklAccessToken ?: return
        val nowIso = android.icu.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).apply {
            timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
        }.format(Date())

        val payload = buildSimklMediaItemJson(toStatus = status)
        val simklSync = SimklSync(token, context)
        simklSync.post("sync/add-to-list", payload, object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, "sync/add-to-list"), Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val isSuccess = response.isSuccessful
                val responseStr = try { response.body?.string() } catch (_: Exception) { null }
                val notFound = try {
                    if (!responseStr.isNullOrEmpty()) {
                        val root = JSONObject(responseStr)
                        val nf = root.optJSONObject("not_found")
                        val key = if (isMovie) "movies" else "shows"
                        (nf?.optJSONArray(key)?.length() ?: 0) > 0
                    } else false
                } catch (_: Exception) { false }

                val effectiveSuccess = isSuccess && !notFound
                val msg = if (notFound) getString(R.string.media_details_not_found) else response.message
                response.close()
                if (effectiveSuccess) {
                    val title = if (isMovie) movieDataObject.optString("title", movieTitle ?: "")
                    else movieDataObject.optString("name", movieTitle ?: "")
                    val type = if (isMovie) "movie" else "show"
                    lifecycleScope.launch(Dispatchers.IO) {
                        addItemtoTmdb()
                        SimklDatabaseHelper(context).use { simklDb ->
                            simklDb.updateItemStatus(movieId, type, title, status, nowIso)
                            if (!isMovie && status == "completed") {
                                markAllSimklEpisodesWatched(simklDb, nowIso)
                            }
                        }
                    }
                }
                runOnUiThread {
                    if (effectiveSuccess) {
                        simklStatus = status
                        updateSimklButtonsUI()
                        Toast.makeText(this@DetailActivity, getString(R.string.success), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }

    private fun removeSimklItemFromHistoryAndWatchlist() {
        val token = simklAccessToken ?: return
        val removeListPayload = buildSimklMediaItemJson(toStatus = "remove")
        val removeHistoryPayload = buildSimklMediaItemJson(idsOnly = true)
        val simklSync = SimklSync(token, context)

        simklSync.post("sync/add-to-list", removeListPayload, object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, "sync/add-to-list"), Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val isSuccess = response.isSuccessful
                val msg = response.message
                response.close()
                if (!isSuccess) {
                    runOnUiThread {
                        Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                    return
                }
                simklSync.post("sync/history/remove", removeHistoryPayload, object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            Toast.makeText(
                                this@DetailActivity,
                                getString(R.string.failed_to_sync, "sync/history/remove"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onResponse(call: Call, histResponse: Response) {
                        val histSuccess = histResponse.isSuccessful
                        val histMsg = histResponse.message
                        histResponse.close()
                        if (!histSuccess) {
                            runOnUiThread {
                                Toast.makeText(this@DetailActivity, histMsg, Toast.LENGTH_SHORT).show()
                            }
                            return
                        }
                        lifecycleScope.launch(Dispatchers.IO) {
                            SimklDatabaseHelper(context).use { simklDb ->
                                simklDb.clearItemStatusAndHistory(movieId, isMovie)
                            }
                        }
                        runOnUiThread {
                            simklStatus = null
                            updateSimklButtonsUI()
                            Toast.makeText(this@DetailActivity, getString(R.string.success), Toast.LENGTH_SHORT).show()
                        }
                    }
                })
            }
        })
    }

    private fun syncSimklHistoryWatched(watchedAt: String) {
        val token = simklAccessToken ?: return
        val payload = buildSimklMediaItemJson(watchedAt = watchedAt)
        val simklSync = SimklSync(token, context)
        simklSync.post("sync/history", payload, object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, "sync/history"), Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val isSuccess = response.isSuccessful
                val responseStr = try { response.body?.string() } catch (_: Exception) { null }
                val notFound = try {
                    if (!responseStr.isNullOrEmpty()) {
                        val root = JSONObject(responseStr)
                        val nf = root.optJSONObject("not_found")
                        val key = if (isMovie) "movies" else "shows"
                        (nf?.optJSONArray(key)?.length() ?: 0) > 0
                    } else false
                } catch (_: Exception) { false }

                val effectiveSuccess = isSuccess && !notFound
                val msg = if (notFound) getString(R.string.media_details_not_found) else response.message
                response.close()
                if (effectiveSuccess) {
                    val title = if (isMovie) movieDataObject.optString("title", movieTitle ?: "")
                    else movieDataObject.optString("name", movieTitle ?: "")
                    val type = if (isMovie) "movie" else "show"
                    lifecycleScope.launch(Dispatchers.IO) {
                        addItemtoTmdb()
                        SimklDatabaseHelper(context).use { simklDb ->
                            simklDb.updateItemStatus(movieId, type, title, "completed", watchedAt)
                            if (!isMovie) {
                                markAllSimklEpisodesWatched(simklDb, watchedAt)
                            }
                        }
                    }
                }
                runOnUiThread {
                    if (effectiveSuccess) {
                        simklStatus = "completed"
                        updateSimklButtonsUI()
                        Toast.makeText(this@DetailActivity, getString(R.string.success), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }

    private fun markAllSimklEpisodesWatched(simklDb: SimklDatabaseHelper, watchedAt: String) {
        val allEpisodes = mutableListOf<Pair<Int, Int>>()
        val seasonsArray = movieDataObject.optJSONArray("seasons")
        if (seasonsArray != null && seasonsArray.length() > 0) {
            for (i in 0 until seasonsArray.length()) {
                val season = seasonsArray.optJSONObject(i) ?: continue
                val seasonNumber = season.optInt("season_number", 0)
                if (seasonNumber <= 0) continue
                val episodeCount = season.optInt("episode_count", 0)
                for (ep in 1..episodeCount) {
                    allEpisodes.add(seasonNumber to ep)
                }
            }
        }
        if (allEpisodes.isEmpty()) {
            TmdbDetailsDatabaseHelper(context).use { tmdbDb ->
                val seasons = tmdbDb.getSeasonsForShow(movieId)
                for (seasonNumber in seasons) {
                    if (seasonNumber <= 0) continue
                    val episodes = tmdbDb.getEpisodesForSeason(movieId, seasonNumber)
                    for (ep in episodes) {
                        allEpisodes.add(seasonNumber to ep)
                    }
                }
            }
        }
        if (allEpisodes.isNotEmpty()) {
            simklDb.markAllEpisodesWatched(movieId, allEpisodes, watchedAt)
        }
    }

    private fun showSimklHistoryDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogViewBinding = HistoryDialogTraktBinding.inflate(layoutInflater)
        dialog.setContentView(dialogViewBinding.root)
        dialog.show()

        val iconSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 36f, resources.displayMetrics).toInt()
        dialogViewBinding.providerIcon.layoutParams = dialogViewBinding.providerIcon.layoutParams.apply {
            width = iconSizePx
            height = iconSizePx
        }
        dialogViewBinding.providerIcon.setImageResource(R.drawable.ic_simkl_black)
        dialogViewBinding.tvTitle.text = showTitle
        dialogViewBinding.btnWatchingNow.visibility = View.GONE
        dialogViewBinding.progressIndicator.visibility = View.VISIBLE

        lifecycleScope.launch {
            val lastWatchedStr = withContext(Dispatchers.IO) {
                SimklDatabaseHelper(context).use { it.getLastWatched(movieId, isMovie) }
            }
            dialogViewBinding.progressIndicator.visibility = View.GONE
            if (!lastWatchedStr.isNullOrEmpty()) {
                dialogViewBinding.historyCard.visibility = View.VISIBLE
                dialogViewBinding.timePlayed.visibility = View.GONE
                dialogViewBinding.lastWatched.text = getString(R.string.last_watched, lastWatchedStr)
            } else {
                dialogViewBinding.historyCard.visibility = View.GONE
            }
        }

        dialogViewBinding.removeHistory.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.remove_from_history))
                .setMessage(getString(R.string.remove_from_history_confirmation))
                .setPositiveButton(getString(R.string.yes)) { _, _ ->
                    removeSimklItemFromHistoryAndWatchlist()
                    dialog.dismiss()
                }
                .setNegativeButton(getString(R.string.no), null)
                .show()
        }

        dialogViewBinding.btnWatchedNow.setOnClickListener {
            val currentDateTime = android.icu.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.ENGLISH
            ).apply {
                timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
            }.format(Date())
            syncSimklHistoryWatched(currentDateTime)
            dialog.dismiss()
        }

        dialogViewBinding.btnWatchedAtRelease.setOnClickListener {
            val releaseDateStr = if (isMovie) movieDataObject.optString("release_date", "")
            else movieDataObject.optString("first_air_date", "")
            val watchedAt = if (releaseDateStr.isNotEmpty() && releaseDateStr != "null") "${releaseDateStr}T00:00:00.000Z" else {
                android.icu.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).apply {
                    timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
                }.format(Date())
            }
            syncSimklHistoryWatched(watchedAt)
            dialog.dismiss()
        }

        dialogViewBinding.btnSelectDate.setOnClickListener {
            dialogViewBinding.btnSave.visibility = View.VISIBLE
            showDatePicker { selectedDate ->
                dialogViewBinding.etSelectedDate.setText(selectedDate)
            }
        }

        dialogViewBinding.btnSave.setOnClickListener {
            val selectedDate = dialogViewBinding.etSelectedDate.text.toString()
            if (selectedDate.isNotEmpty()) {
                syncSimklHistoryWatched(selectedDate)
                dialog.dismiss()
            } else {
                Toast.makeText(this, getString(R.string.please_select_a_date), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showSimklRatingDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogViewBinding = RatingDialogTraktBinding.inflate(layoutInflater)
        dialog.setContentView(dialogViewBinding.root)
        dialog.show()

        val iconSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 36f, resources.displayMetrics).toInt()
        dialogViewBinding.providerIcon.layoutParams = dialogViewBinding.providerIcon.layoutParams.apply {
            width = iconSizePx
            height = iconSizePx
        }
        dialogViewBinding.providerIcon.setImageResource(R.drawable.ic_simkl_black)

        val ratingSlider = dialogViewBinding.ratingSlider
        val submitButton = dialogViewBinding.btnSubmit
        val cancelButton = dialogViewBinding.btnCancel
        val deleteButton = dialogViewBinding.btnDelete
        val ratedAtField = dialogViewBinding.ratedDate
        val progressIndicator = dialogViewBinding.progressIndicator

        dialogViewBinding.tvTitle.text = showTitle
        ratingSlider.stepSize = 1.0f
        dialogViewBinding.btnChangeStepSize.visibility = View.GONE

        progressIndicator.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            val currentRating = SimklDatabaseHelper(context).use { it.getItemRating(movieId, isMovie) }
            withContext(Dispatchers.Main) {
                progressIndicator.visibility = View.GONE
                ratingSlider.value = currentRating.coerceIn(0, 10).toFloat()
            }
        }

        val currentDateTime = android.icu.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            Locale.ENGLISH
        ).apply {
            timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
        }.format(Date())
        ratedAtField.setText(currentDateTime)

        dialogViewBinding.btnSelectDate.setOnClickListener {
            showDatePicker { selectedDate ->
                ratedAtField.setText(selectedDate)
            }
        }

        submitButton.setOnClickListener {
            val rating = ratingSlider.value.toInt().coerceIn(1, 10)
            val ratedAt = ratedAtField.text.toString().ifEmpty { currentDateTime }
            val token = simklAccessToken ?: return@setOnClickListener
            val title = if (isMovie) movieDataObject.optString("title", movieTitle ?: "")
            else movieDataObject.optString("name", movieTitle ?: "")
            val dateStr = if (isMovie) movieDataObject.optString("release_date", "")
            else movieDataObject.optString("first_air_date", "")
            val year = dateStr.take(4).toIntOrNull() ?: movieYear?.toIntOrNull() ?: 0

            val mediaItem = JSONObject().apply {
                put("rating", rating)
                put("rated_at", ratedAt)
                if (title.isNotEmpty()) put("title", title)
                if (year > 0) put("year", year)
                put("ids", JSONObject().apply { put("tmdb", movieId) })
            }
            val payload = JSONObject().apply {
                if (isMovie) put("movies", JSONArray().put(mediaItem))
                else put("shows", JSONArray().put(mediaItem))
            }

            val simklSync = SimklSync(token, context)
            simklSync.post("sync/ratings", payload, object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread {
                        Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, "sync/ratings"), Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    val isSuccess = response.isSuccessful
                    val msg = response.message
                    response.close()
                    if (isSuccess) {
                        val type = if (isMovie) "movie" else "show"
                        lifecycleScope.launch(Dispatchers.IO) {
                            SimklDatabaseHelper(context).use { simklDb ->
                                simklDb.upsertItemRating(movieId, type, title, rating, ratedAt)
                            }
                            addItemtoTmdb()
                        }
                    }
                    runOnUiThread {
                        if (isSuccess) {
                            simklRating = rating
                            updateSimklButtonsUI()
                            Toast.makeText(this@DetailActivity, getString(R.string.success), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            })
            dialog.dismiss()
        }

        deleteButton.setOnClickListener {
            val token = simklAccessToken ?: return@setOnClickListener
            val mediaItem = JSONObject().apply {
                put("ids", JSONObject().apply { put("tmdb", movieId) })
            }
            val payload = JSONObject().apply {
                if (isMovie) put("movies", JSONArray().put(mediaItem))
                else put("shows", JSONArray().put(mediaItem))
            }

            val simklSync = SimklSync(token, context)
            simklSync.post("sync/ratings/remove", payload, object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread {
                        Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, "sync/ratings/remove"), Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    val isSuccess = response.isSuccessful
                    val msg = response.message
                    response.close()
                    if (isSuccess) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            SimklDatabaseHelper(context).use { simklDb ->
                                simklDb.removeItemRating(movieId, isMovie)
                            }
                        }
                    }
                    runOnUiThread {
                        if (isSuccess) {
                            simklRating = 0
                            updateSimklButtonsUI()
                            Toast.makeText(this@DetailActivity, getString(R.string.success), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            })
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }
    }

    private fun launchUrl(context: Context, url: String) {
        val builder = CustomTabsIntent.Builder()
        val customTabsIntent = builder.build()

        val customTabsPackage = CustomTabsClient.getPackageName(context, null)
        if (customTabsPackage != null) {
            // Launch the URL in a Custom Tab
            customTabsIntent.intent.setPackage(customTabsPackage)
            customTabsIntent.launchUrl(context, url.toUri())
        } else {
            // Fallback to ACTION_VIEW if Custom Tabs is not available
            val browserIntent = Intent(Intent.ACTION_VIEW, url.toUri())
            if (browserIntent.resolveActivity(packageManager) != null) {
                startActivity(browserIntent)
            } else {
                Toast.makeText(context, R.string.no_browser_available, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showCollectionDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogViewBinding = CollectionDialogTraktBinding.inflate(layoutInflater)
        dialog.setContentView(dialogViewBinding.root)
        dialog.show()

        val mediaTypes = resources.getStringArray(R.array.media_types)
        val resolutions = resources.getStringArray(R.array.resolutions)
        val hdrTypes = resources.getStringArray(R.array.hdr_types)
        val audioTypes = resources.getStringArray(R.array.audio_types)
        val audioChannels = resources.getStringArray(R.array.audio_channels)

        val mediaTypeAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mediaTypes)
        val resolutionAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, resolutions)
        val hdrAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, hdrTypes)
        val audioAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, audioTypes)
        val audioChannelsAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, audioChannels)

        dialogViewBinding.mediaType.setAdapter(mediaTypeAdapter)
        dialogViewBinding.resolution.setAdapter(resolutionAdapter)
        dialogViewBinding.hdr.setAdapter(hdrAdapter)
        dialogViewBinding.audio.setAdapter(audioAdapter)
        dialogViewBinding.audioChannels.setAdapter(audioChannelsAdapter)

        dialogViewBinding.tvTitle.text = showTitle
        dialogViewBinding.progressIndicator.visibility = View.VISIBLE
        lifecycleScope.launch {
            val collectionDetails = TraktDatabaseHelper(context).use { db ->
                db.getMovieCollectionDetails(movieId)
            }

            withContext(Dispatchers.Main) {
                dialogViewBinding.progressIndicator.visibility = View.GONE
                if (collectionDetails != null) {
                    dialogViewBinding.isCollected.visibility = View.VISIBLE
                    dialogViewBinding.collectedCard.visibility = View.VISIBLE
                    dialogViewBinding.etSelectedDate.setText(collectionDetails.collectedAt)
                    dialogViewBinding.mediaType.setText(collectionDetails.mediaType, false)
                    dialogViewBinding.resolution.setText(collectionDetails.resolution, false)
                    dialogViewBinding.hdr.setText(collectionDetails.hdr, false)
                    dialogViewBinding.audio.setText(collectionDetails.audio, false)
                    dialogViewBinding.audioChannels.setText(collectionDetails.audioChannels, false)
                    dialogViewBinding.switch3D.isChecked = collectionDetails.thd == 1
                } else {
                    dialogViewBinding.isCollected.visibility = View.GONE
                    dialogViewBinding.collectedCard.visibility = View.GONE
                }
            }
        }

        dialogViewBinding.removeCollection.setOnClickListener {
            val dialogBuilder = MaterialAlertDialogBuilder(this)
            dialogBuilder.setTitle(getString(R.string.remove_from_collection))
            dialogBuilder.setMessage(getString(R.string.remove_from_collection_confirmation))
            dialogBuilder.setPositiveButton(getString(R.string.yes)) { _, _ ->
                syncTraktData("sync/collection/remove", 0, "", null, null, null, null, null, null, null)
                dialog.dismiss()
            }
            dialogBuilder.setNegativeButton(getString(R.string.no)) { _, _ -> }
            dialogBuilder.show()
        }

        val currentDateTime = android.icu.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            Locale.ENGLISH
        ).apply {
            timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
        }.format(Date())
        dialogViewBinding.etSelectedDate.setText(currentDateTime)

        dialogViewBinding.btnSelectDate.setOnClickListener {
            showDatePicker { selectedDate ->
                dialogViewBinding.etSelectedDate.setText(selectedDate)
            }
        }

        dialogViewBinding.btnSave.setOnClickListener {
            val selectedDate = dialogViewBinding.etSelectedDate.text.toString()
            val mediaType = dialogViewBinding.mediaType.text.toString()
            val resolution = dialogViewBinding.resolution.text.toString()
            val hdr = dialogViewBinding.hdr.text.toString()
            val audio =dialogViewBinding.audio.text.toString()
            val audioChannel = dialogViewBinding.audioChannels.text.toString()
            val is3D = dialogViewBinding.switch3D.isChecked

            updateMediaObjectWithMetadata(selectedDate, mediaType, resolution, hdr, audio, audioChannel, is3D)
            dialog.dismiss()
        }
    }

    private fun updateMediaObjectWithMetadata(selectedDate: String?, mediaType: String?, resolution: String?, hdr: String?, audio: String?, audioChannels: String?, is3D: Boolean) {
        selectedDate?.takeIf { it.isNotEmpty() }?.let { traktMediaObject?.put("collected_at", it) }
        mediaType?.takeIf { it.isNotEmpty() }?.let { traktMediaObject?.put("media_type", it) }
        resolution?.takeIf { it.isNotEmpty() }?.let { traktMediaObject?.put("resolution", it) }
        hdr?.takeIf { it.isNotEmpty() }?.let { traktMediaObject?.put("hdr", it) }
        audio?.takeIf { it.isNotEmpty() }?.let { traktMediaObject?.put("audio", it) }
        audioChannels?.takeIf { it.isNotEmpty() }?.let { traktMediaObject?.put("audio_channels", it) }
        traktMediaObject?.put("3d", is3D)
        syncTraktData("sync/collection", 0, "", selectedDate, mediaType, resolution, hdr, audio, audioChannels, is3D)
    }

    private fun showWatchOptionsDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogViewBinding = HistoryDialogTraktBinding.inflate(layoutInflater)
        dialog.setContentView(dialogViewBinding.root)
        dialog.show()

        val movieTitle = dialogViewBinding.tvTitle
        val watchingNowButton = dialogViewBinding.btnWatchingNow
        val watchedNowButton = dialogViewBinding.btnWatchedNow
        val watchedAtReleaseButton = dialogViewBinding.btnWatchedAtRelease
        val selectDateButton = dialogViewBinding.btnSelectDate
        val selectedDateEditText = dialogViewBinding.etSelectedDate
        val updateButton = dialogViewBinding.btnSave
        val timesPlayed = dialogViewBinding.timePlayed
        val lastWatched = dialogViewBinding.lastWatched
        val historyCard = dialogViewBinding.historyCard
        val removeHistory = dialogViewBinding.removeHistory
        val progressBar = dialogViewBinding.progressIndicator

        movieTitle.text = showTitle

        if (!isMovie) {
            watchingNowButton.isEnabled = false
        }

        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            val watchedData = withContext(Dispatchers.IO) {
                val dbHelper = TraktDatabaseHelper(context)
                val timesPlayedD = dbHelper.getTimesPlayed(movieId)
                val lastWatchedD = dbHelper.getLastWatched(movieId)
                if (lastWatchedD != null) {
                    val dateFormats = listOf(
                        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                        "yyyy-MM-dd",
                        "dd-MM-yyyy"
                    )
                    val date = dateFormats.firstNotNullOfOrNull { format ->
                        try {
                            SimpleDateFormat(format, Locale.getDefault()).parse(lastWatchedD)
                        } catch (e: ParseException) {
                            null
                        }
                    }
                    val formattedDate = date?.let { DateFormat.getDateInstance(DateFormat.DEFAULT).format(it) } ?: lastWatchedD
                    Pair(timesPlayedD, formattedDate)
                } else {
                    null
                }
            }

            progressBar.visibility = View.GONE
            if (watchedData != null) {
                historyCard.visibility = View.VISIBLE
                timesPlayed.text = watchedData.first.toString()
                lastWatched.text = getString(R.string.last_watched, watchedData.second)
            } else {
                timesPlayed.visibility = View.GONE
                lastWatched.visibility = View.GONE
                historyCard.visibility = View.GONE
            }
        }

        removeHistory.setOnClickListener {
            val dialogBuilder = MaterialAlertDialogBuilder(this)
            dialogBuilder.setTitle(getString(R.string.remove_from_history))
            dialogBuilder.setMessage(getString(R.string.remove_from_history_confirmation))
            dialogBuilder.setPositiveButton(getString(R.string.yes)) { _, _ ->
                syncTraktData("sync/history/remove", 0, "", null, null, null, null, null, null, null)
                dialog.dismiss()
            }
            dialogBuilder.setNegativeButton(getString(R.string.no)) { _, _ -> }
            dialogBuilder.show()
        }

        watchingNowButton.setOnClickListener {
            val currentDateTime = android.icu.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.ENGLISH
            ).apply {
                timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
            }.format(Date())
            traktCheckin("/checkin", currentDateTime)
            dialog.dismiss()
        }

        watchedAtReleaseButton.setOnClickListener {
            updateMediaObjectWithWatchedAt("released")
            dialog.dismiss()
        }

        watchedNowButton.setOnClickListener {
            val currentDateTime = android.icu.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.ENGLISH
            ).apply {
                timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
            }.format(Date())
            updateMediaObjectWithWatchedAt(currentDateTime)
            dialog.dismiss()
        }

        selectDateButton.setOnClickListener {
            updateButton.visibility = View.VISIBLE
            showDatePicker { selectedDate ->
                selectedDateEditText.setText(selectedDate)
            }
        }

        updateButton.setOnClickListener {
            val selectedDate = selectedDateEditText.text.toString()
            if (selectedDate.isNotEmpty()) {
                updateMediaObjectWithWatchedAt(selectedDate)
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Please select a date and time first", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showRateOptionDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogViewBinding = RatingDialogTraktBinding.inflate(layoutInflater)
        dialog.setContentView(dialogViewBinding.root)
        dialog.show()

        val ratingSlider = dialogViewBinding.ratingSlider
        val submitButton = dialogViewBinding.btnSubmit
        val cancelButton = dialogViewBinding.btnCancel
        val deleteButton = dialogViewBinding.btnDelete
        val movieTitle = dialogViewBinding.tvTitle
        val ratedAt = dialogViewBinding.ratedDate
        val progressIndicator = dialogViewBinding.progressIndicator
        val selectDateButton = dialogViewBinding.btnSelectDate
        val changeStepSizeButton = dialogViewBinding.btnChangeStepSize

        // Initialize step size from SharedPreferences
        var currentStepSize = preferences.getFloat("rating_step_size", 0.1f)
        ratingSlider.stepSize = currentStepSize

        changeStepSizeButton.setOnClickListener {
            currentStepSize = if (currentStepSize == 0.1f) 1.0f else 0.1f
            preferences.edit().putFloat("rating_step_size", currentStepSize).apply()
            ratingSlider.stepSize = currentStepSize
            Toast.makeText(context, "Step size: $currentStepSize", Toast.LENGTH_SHORT).show()
        }

        movieTitle.text = showTitle
        progressIndicator.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            val rating = TraktDatabaseHelper(context).use { db ->
                db.getMovieRating(movieId)
            }

            withContext(Dispatchers.Main) {
                progressIndicator.visibility = View.GONE
                ratingSlider.value = rating.toFloat()
            }
        }

        val currentDateTime = android.icu.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            Locale.ENGLISH
        ).apply {
            timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
        }.format(Date())
        ratedAt.setText(currentDateTime)

        selectDateButton.setOnClickListener {
            showDatePicker { selectedDate ->
                ratedAt.setText(selectedDate)
            }
        }

        submitButton.setOnClickListener {
            val rating = ratingSlider.value.toInt()
            val selectedDate = ratedAt.text.toString()
            if (selectedDate.isNotEmpty()) {
                updateMediaObjectWithRating(rating, selectedDate)
                dialog.dismiss()
            } else {
                syncTraktData("sync/watchlist/remove", 0, "", null, null, null, null, null, null, null)
                Toast.makeText(this, getString(R.string.please_select_a_date), Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        deleteButton.setOnClickListener {
            syncTraktData("sync/ratings/remove", 0, "", null, null, null, null, null, null, null)
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val builder = MaterialDatePicker.Builder.datePicker()
        builder.setTitleText(getString(R.string.select_a_date))
        val datePicker = builder.build()
        datePicker.show(supportFragmentManager, datePicker.toString())
        datePicker.addOnPositiveButtonClickListener { selection ->
            val calendar = Calendar.getInstance()
            calendar.timeZone = TimeZone.getTimeZone("UTC")
            calendar.timeInMillis = selection

            val timePicker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(calendar.get(Calendar.HOUR_OF_DAY))
                .setMinute(calendar.get(Calendar.MINUTE))
                .setTitleText(getString(R.string.select_time))
                .build()
            timePicker.show(supportFragmentManager, timePicker.toString())

            timePicker.addOnPositiveButtonClickListener {
                calendar.set(Calendar.HOUR_OF_DAY, timePicker.hour)
                calendar.set(Calendar.MINUTE, timePicker.minute)

                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val selectedDateTime = sdf.format(calendar.time)
                onDateSelected(selectedDateTime)
            }
        }
    }

    private fun updateMediaObjectWithWatchedAt(watchedAt: String) {
        traktMediaObject?.put("watched_at", watchedAt)
        syncTraktData("sync/history", 0, watchedAt, null, null, null, null, null, null, null)
    }

    private fun updateMediaObjectWithRating(rating: Int, ratedAt: String) {
        traktMediaObject?.put("rated_at", ratedAt)
        traktMediaObject?.put("rating", rating)
        syncTraktData("sync/ratings", rating, "", ratedAt, null, null, null, null, null, null)
    }
    private fun syncTraktData(endpoint: String, rating: Int, watchedAt: String, collectedAt: String?, mediaType: String?, resolution: String?, hdr: String?, audio: String?, audioChannels: String?, is3D: Boolean?) {
        val token = tktaccessToken
        if (token.isNullOrEmpty()) {
            Toast.makeText(this@DetailActivity, R.string.login_to_trakt, Toast.LENGTH_SHORT).show()
            return
        }
        val traktApiService = TraktSync(token, context)
        val jsonBody = JSONObject().apply {
            if (isMovie) {
                put("movies", JSONArray().apply { put(traktMediaObject) })
            } else {
                put("shows", JSONArray().apply { put(traktMediaObject) })
            }
        }
        traktApiService.post(endpoint, jsonBody, object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, endpoint), Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                runOnUiThread {
                    val message = if (response.isSuccessful) {
                        updateTraktButtonsUI(endpoint)
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                handleDatabaseUpdate(endpoint, rating, watchedAt, collectedAt, mediaType, resolution, hdr, audio, audioChannels, is3D)
                                addItemtoTmdb()
                                updateBoolean(endpoint)
                            }
                        }
                        getString(R.string.success)
                    } else {
                        response.message
                    }
                    Toast.makeText(this@DetailActivity, message, Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun updateBoolean(endpoint: String) {
        when (endpoint) {
            "sync/watchlist" -> isInWatchlist = true
            "sync/watchlist/remove" -> isInWatchlist = false
            "sync/favorites" -> isInFavourite = true
            "sync/favorites/remove" -> isInFavourite = false
            "sync/collection" -> isInCollection = true
            "sync/collection/remove" -> isInCollection = false
            "sync/ratings" -> isInRating = true
            "sync/ratings/remove" -> isInRating = false
            "sync/history" -> isInWatched = true
            "sync/history/remove" -> isInWatched = false
        }
    }

    private fun addItemtoTmdb() {
        val dbHelper = TmdbDetailsDatabaseHelper(context)
        val tmdbId = movieDataObject.optInt("id")
        val name = if (isMovie) movieDataObject.optString("title") else movieDataObject.optString("name")
        val backdropPath = movieDataObject.optString("backdrop_path")
        val posterPath = movieDataObject.optString("poster_path")
        val summary = movieDataObject.optString("overview")
        val voteAverage = movieDataObject.optDouble("vote_average")
        val type = if (isMovie) "movie" else "show"
        val releaseDate = if (isMovie) movieDataObject.optString("release_date") else movieDataObject.optString("first_air_date")
        val genreIds = movieDataObject.optJSONArray("genres")?.let { genresArray ->
            val ids = (0 until genresArray.length()).joinToString(",") { i ->
                genresArray.getJSONObject(i).getInt("id").toString()
            }
            "[$ids]"
        }
        val seasonEpisodeCount = movieDataObject.optJSONArray("seasons")
        val seasonsEpisodes = StringBuilder()

        for (i in 0 until (seasonEpisodeCount?.length() ?: 0)) {
            val season = seasonEpisodeCount?.getJSONObject(i)
            val seasonNumber = season?.getInt("season_number")

            // Skip specials (season_number == 0)
            if (seasonNumber == 0) continue

            val episodeCount = season?.getInt("episode_count")?: 0
            val episodesList = (1..episodeCount).toList()

            seasonsEpisodes.append("$seasonNumber{${episodesList.joinToString(",")}}")
            if (i < (seasonEpisodeCount?.length() ?: 0) - 1) {
                seasonsEpisodes.append(",")
            }
        }

        dbHelper.addItem(
            tmdbId,
            name,
            backdropPath,
            posterPath,
            summary,
            voteAverage,
            releaseDate,
            genreIds?: "",
            seasonsEpisodes.toString(),
            type
        )
    }

    private fun updateTraktButtonsUI(endpoint: String) {
        when (endpoint) {
            "sync/watchlist" -> {
                binding.btnAddToTraktWatchlist.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_bookmark
                )
            }
            "sync/watchlist/remove" -> {
                binding.btnAddToTraktWatchlist.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_bookmark_border
                )
            }
            "sync/favorites" -> {
                binding.btnAddToTraktFavorite.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_favorite
                )
            }
            "sync/favorites/remove" -> {
                binding.btnAddToTraktFavorite.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_favorite_border
                )
            }
            "sync/collection" -> {
                binding.btnAddToTraktCollection.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_collection
                )
            }
            "sync/collection/remove" -> {
                binding.btnAddToTraktCollection.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_collection_border
                )
            }
            "sync/ratings" -> {
                binding.btnAddTraktRating.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_thumb_up
                )
            }
            "sync/ratings/remove" -> {
                binding.btnAddTraktRating.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_thumb_up_border
                )
            }
            "sync/history" -> {
                binding.btnAddToTraktHistory.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_done_2
                )
                binding.btnAddToTraktHistory.text = getString(R.string.history)
            }
            "sync/history/remove" -> {
                binding.btnAddToTraktHistory.icon = ContextCompat.getDrawable(
                    context,
                    R.drawable.ic_history
                )
                binding.btnAddToTraktHistory.text = getString(R.string.history)
            }
        }
    }

    private fun handleDatabaseUpdate(endpoint: String, rating: Int, watchedAt: String, collectedAt: String?, mediaType: String?, resolution: String?, hdr: String?, audio: String?, audioChannels: String?, is3D: Boolean?) {
        val dbHelper = TraktDatabaseHelper(context)
        val movieTitle = if (isMovie) movieDataObject.optString("title") else movieDataObject.optString("name")
        val tmdbId = movieDataObject.optInt("id")
        val type = if (isMovie) "movie" else "show"
        val watchedAtN = if (watchedAt == "released") {
            if (isMovie) {
                movieDataObject.optString("release_date")
            } else {
                movieDataObject.optString("first_air_date")
            }
        } else {
            watchedAt
        }

        when (endpoint) {
            "sync/watchlist" -> dbHelper.addMovieToWatchlist(movieTitle, type, tmdbId, collectedAt)
            "sync/watchlist/remove" -> dbHelper.removeMovieFromWatchlist(tmdbId)
            "sync/favorites" -> dbHelper.addMovieToFavorites(movieTitle, type, tmdbId, collectedAt)
            "sync/favorites/remove" -> dbHelper.removeMovieFromFavorites(tmdbId)
            "sync/collection" -> dbHelper.addMovieToCollection(movieTitle, type, tmdbId, collectedAt, mediaType, resolution, hdr, audio, audioChannels, is3D)
            "sync/collection/remove" -> dbHelper.removeFromCollection(tmdbId)
            "sync/history" -> {
                dbHelper.addMovieToHistory(movieTitle, type, tmdbId, watchedAtN)
                dbHelper.addMovieToWatched(movieTitle, type, tmdbId, watchedAtN)
            }
            "sync/history/remove" -> {
                if (isMovie) {
                    dbHelper.removeMovieFromHistory(tmdbId)
                    dbHelper.removeMovieFromWatched(tmdbId)
                } else {
                    dbHelper.removeShowAndEpisodesFromHistory(tmdbId)
                    dbHelper.removeShowAndEpisodesFromWatched(tmdbId)
                }
            }
            "sync/ratings" -> dbHelper.addMovieRating(movieTitle, type, tmdbId, rating, collectedAt)
            "sync/ratings/remove" -> dbHelper.removeMovieRating(tmdbId)
        }
    }
    private fun traktCheckin(endpoint: String, currentTime: String) {
        val token = tktaccessToken
        if (token.isNullOrEmpty()) {
            Toast.makeText(this@DetailActivity, R.string.login_to_trakt, Toast.LENGTH_SHORT).show()
            return
        }
        val traktApiService = TraktSync(token, context)
        val jsonBody = traktCheckingObject ?: JSONObject()
        traktApiService.post(endpoint, jsonBody, object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@DetailActivity, getString(R.string.failed_to_sync, endpoint), Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                runOnUiThread {
                    val message = if (response.isSuccessful) {
                        updateTraktButtonsUI("sync/history")
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                handleDatabaseUpdate("sync/history", 0, currentTime, null, null, null, null, null, null, null)
                            }
                        }
                        getString(R.string.success)
                    } else {
                        response.message
                    }
                    Toast.makeText(this@DetailActivity, message, Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private suspend fun fetchTraktId(tmdbId: Int, imdbId: String?): Int? {
        return withContext(Dispatchers.IO) {
            val client = com.wirelessalien.android.moviedb.NetworkClient.client

            var url = "https://api.trakt.tv/search/tmdb/$tmdbId?type=show"
            var request = Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .addHeader("trakt-api-version", "2")
                .addHeader("trakt-api-key", tktApiKey ?: "")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val jsonArray = JSONArray(response.body.string())
                    if (jsonArray.length() > 0) {
                        return@withContext jsonArray.getJSONObject(0).getJSONObject("show").getJSONObject("ids").getInt("trakt")
                    }
                }
            }

            if (!imdbId.isNullOrEmpty()) {
                url = "https://api.trakt.tv/search/imdb/$imdbId?type=show"
                request = Request.Builder()
                    .url(url)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("trakt-api-version", "2")
                    .addHeader("trakt-api-key", tktApiKey ?: "")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val jsonArray = JSONArray(response.body.string())
                        if (jsonArray.length() > 0) {
                            return@withContext jsonArray.getJSONObject(0).getJSONObject("show").getJSONObject("ids").getInt("trakt")
                        }
                    }
                }
            }

            return@withContext null
        }
    }

    private suspend fun fetchMovieDetailsByExternalId(externalId: String, type: String): JSONObject? {
        return withContext(Dispatchers.IO) {
            try {
                val client = com.wirelessalien.android.moviedb.NetworkClient.client
                val url = "https://api.themoviedb.org/3/find/$externalId?external_source=$type"
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .addHeader("accept", "application/json")
                    .addHeader("Authorization", "Bearer $apiReadAccessToken")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e("NetworkError", "TMDB API request failed: ${response.code} - ${response.message}")
                        return@withContext null
                    }

                    val responseBody = response.body.string() ?: run {
                        Log.e("NetworkError", "Empty response body from TMDB API")
                        return@withContext null
                    }

                    try {
                        val jsonObject = JSONObject(responseBody)
                        Log.d("DetailActivity", jsonObject.toString())

                        val results = if (type == "imdb_id") {
                            jsonObject.getJSONArray("movie_results")
                        } else {
                            jsonObject.getJSONArray("tv_results")
                        }

                        if (results.length() > 0) {
                            return@withContext results.getJSONObject(0)
                        }

                        return@withContext null
                    } catch (e: JSONException) {
                        Log.e("NetworkError", "Failed to parse TMDB API response: ${e.message}")
                        return@withContext null
                    }
                }
            } catch (e: SocketTimeoutException) {
                Log.e("NetworkError", "TMDB API request timed out: ${e.message}")
                null
            } catch (e: UnknownHostException) {
                Log.e("NetworkError", "Network unavailable for TMDB API: ${e.message}")
                null
            } catch (e: IOException) {
                Log.e("NetworkError", "Network IO error with TMDB API: ${e.message}")
                null
            } catch (e: Exception) {
                Log.e("NetworkError", "Unexpected error with TMDB API: ${e.message}")
                null
            }
        }
    }

    private suspend fun fetchMovieDetailsByTitleAndYear(type: String, title: String, year: String): JSONObject? {
        return withContext(Dispatchers.IO) {
            try {
                val client = com.wirelessalien.android.moviedb.NetworkClient.client
                val url = "https://api.themoviedb.org/3/search/$type?query=$title&year=$year"

                val request = Request.Builder()
                    .url(url)
                    .get()
                    .addHeader("accept", "application/json")
                    .addHeader("Authorization", "Bearer $apiReadAccessToken")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e("TMDB_API", "Request failed: ${response.code} ${response.message}")
                        return@withContext null
                    }

                    val responseBody = response.body.string() ?: run {
                        Log.e("TMDB_API", "Empty response body")
                        return@withContext null
                    }

                    try {
                        val jsonObject = JSONObject(responseBody)
                        val results = jsonObject.getJSONArray("results")

                        if (results.length() > 0) {
                            return@withContext results.getJSONObject(0)
                        }

                        Log.d("TMDB_API", "No results found for $title ($year)")
                        return@withContext null

                    } catch (e: JSONException) {
                        Log.e("TMDB_API", "JSON parsing error: ${e.message}")
                        return@withContext null
                    }
                }

            } catch (e: SocketTimeoutException) {
                Log.e("TMDB_API", "Request timed out")
                null
            } catch (e: UnknownHostException) {
                Log.e("TMDB_API", "Network unavailable")
                null
            } catch (e: IOException) {
                Log.e("TMDB_API", "Network error: ${e.message}")
                null
            } catch (e: Exception) {
                Log.e("TMDB_API", "Unexpected error: ${e.message}")
                null
            }
        }
    }

    override fun doNetworkWork() {
        // Get the cast and crew for the CastListAdapter and get the movies for the MovieListAdapter.
        if (!mCastAndCrewLoaded) {
            lifecycleScope.launch {
                fetchCastList()
            }
        }
        if (!mSimilarMoviesLoaded) {
            startSimilarMovieList()
        }

        if (!mMovieDetailsLoaded) {
            fetchMovieDetailsCoroutine()
        }
        if (!mVideosLoaded) {
            lifecycleScope.launch {
                fetchWatchProviders()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            if (!isMovie) {
                updateMovieEpisodes()
            }
            updateEpisodeFragments()
        }
    }

    private fun saveTotalEpisodes(totalEpisodes: Int) {
        val sharedPreferences = getSharedPreferences("totalEpisodes", MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putInt("totalEpisodes_$movieId", totalEpisodes)
        editor.commit()
    }

    private suspend fun updateMovieEpisodes() {
        val sharedPreferences = getSharedPreferences("totalEpisodes", MODE_PRIVATE)
        withContext(Dispatchers.IO) {
            seenEpisode = databaseHelper.getSeenEpisodesCount(movieId)
            totalEpisodes = sharedPreferences.getInt("totalEpisodes_$movieId", 0)
        }

        withContext(Dispatchers.Main) {
            if (seenEpisode != 0) {
                binding.movieEpisodes.text = getString(R.string.episodes_seen, seenEpisode, totalEpisodes ?: 0)
                binding.movieEpisodesLayout.visibility = View.VISIBLE
            }
        }
    }

    private fun buildEpisodeFragmentEntry(episode: JSONObject, label: String): Pair<String, androidx.fragment.app.Fragment> {
        val showId = episode.optInt("show_id", movieId)
        val seasonNum = episode.optInt("season_number", -1)
        val epNum = episode.optInt("episode_number", -1)
        val epName = episode.optString("name", "")
        val airDate = episode.optString("air_date", "")
        val key = "$label|$showId|$seasonNum|$epNum|$epName|$airDate"
        return key to newInstance(episode, label)
    }

    private suspend fun updateEpisodeFragments() {
        if (isMovie) return

        val entries = mutableListOf<Pair<String, androidx.fragment.app.Fragment>>()
        if (showNextEpisodePref && added) {
            val actualNextEpisode = determineActualNextEpisodeToWatch()
            if (actualNextEpisode != null) {
                entries.add(buildEpisodeFragmentEntry(actualNextEpisode, "Up Next"))
            } else {
                // Optionally, display a message like "All episodes watched"
                // For now, just clear and show nothing or keep latest if available
                val lastEpisodeLocal = lastEpisode
                if (lastEpisodeLocal is JSONObject) {
                    entries.add(buildEpisodeFragmentEntry(lastEpisodeLocal, "Latest Episode"))
                }
            }
        } else {
            val lastEpisodeLocal = lastEpisode
            if (lastEpisodeLocal is JSONObject) {
                entries.add(buildEpisodeFragmentEntry(lastEpisodeLocal, "Latest Episode"))
            }
            val nextEpisodeLocal = nextEpisode
            if (nextEpisodeLocal is JSONObject) {
                entries.add(buildEpisodeFragmentEntry(nextEpisodeLocal, "Next Episode"))
            }
        }

        withContext(Dispatchers.Main) {
            episodePagerAdapter.setFragments(entries)
            if (episodeViewPager.adapter !== episodePagerAdapter) {
                episodeViewPager.adapter = episodePagerAdapter
            }
        }
    }
    private suspend fun determineActualNextEpisodeToWatch(): JSONObject? {
        if (!added) return null

        val lastWatched = databaseHelper.getLastWatchedEpisode(movieId)

        var calculatedNextSeasonVar: Int? = null
        var calculatedNextEpisodeNumVar: Int? = null

        if (lastWatched == null) {
            val seasonsFromCache = TmdbDetailsDatabaseHelper(this).use { it.getSeasonsForShow(movieId) }
            if (seasonsFromCache.contains(1)) {
                calculatedNextSeasonVar = 1
                calculatedNextEpisodeNumVar = 1
            } else {
                seasonsFromCache.minOrNull()?.let { firstSeason ->
                    calculatedNextSeasonVar = firstSeason
                    calculatedNextEpisodeNumVar = 1
                }
            }
        } else {
            val lastWatchedSeason = lastWatched.getInt(MovieDatabaseHelper.COLUMN_SEASON_NUMBER)
            val lastWatchedEpisodeNum = lastWatched.getInt(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER)

            val tmdbHelper = TmdbDetailsDatabaseHelper(this)
            val episodesInLastSeason = tmdbHelper.use { it.getEpisodesForSeason(movieId, lastWatchedSeason) }

            if (episodesInLastSeason.isNotEmpty() && lastWatchedEpisodeNum >= episodesInLastSeason.last()) {
                val nextSeasonNumberCandidate = lastWatchedSeason + 1
                val allSeasonsFromCache = tmdbHelper.use { it.getSeasonsForShow(movieId) }
                if (allSeasonsFromCache.contains(nextSeasonNumberCandidate)) {
                    calculatedNextSeasonVar = nextSeasonNumberCandidate
                    calculatedNextEpisodeNumVar = 1
                } else {
                    return null
                }
            } else if (episodesInLastSeason.isNotEmpty()) {
                calculatedNextSeasonVar = lastWatchedSeason
                calculatedNextEpisodeNumVar = lastWatchedEpisodeNum + 1
            } else {
                val nextSeasonNumberCandidate = lastWatchedSeason + 1
                val allSeasonsFromCache = tmdbHelper.use { it.getSeasonsForShow(movieId) }
                if (allSeasonsFromCache.contains(nextSeasonNumberCandidate)) {
                    calculatedNextSeasonVar = nextSeasonNumberCandidate
                    calculatedNextEpisodeNumVar = 1
                } else {
                    return null
                }
            }
        }

        val currentCalculatedSeason = calculatedNextSeasonVar
        val currentCalculatedEpisodeNum = calculatedNextEpisodeNumVar

        if (currentCalculatedSeason != null && currentCalculatedEpisodeNum != null) {
            val specificEpisodeDetails = getSpecificEpisodeDetails(movieId, currentCalculatedSeason, currentCalculatedEpisodeNum)
            return if (specificEpisodeDetails != null) {
                specificEpisodeDetails
            } else {
                Log.w("DetailActivity", "Failed to fetch specific details for S${currentCalculatedSeason}E${currentCalculatedEpisodeNum}. Using default data.")
                JSONObject().apply {
                    put("season_number", currentCalculatedSeason)
                    put("episode_number", currentCalculatedEpisodeNum)
                    put("name", "Episode $currentCalculatedEpisodeNum")
                    put("air_date", "Not found")
                    put("overview", "Overview could not be loaded")
                }
            }
        } else if (nextEpisode != null) {
            if (!nextEpisode!!.has("show_id")) {
                nextEpisode!!.put("show_id", movieId)
            }
            return nextEpisode
        }

        return null
    }

    private suspend fun getSpecificEpisodeDetails(showId: Int, seasonNumber: Int, episodeNumber: Int): JSONObject? {
        if (apiKey.isNullOrEmpty()) {
            Log.e("DetailActivity", "API key is missing for getSpecificEpisodeDetails")
            return null
        }

        val client = com.wirelessalien.android.moviedb.NetworkClient.client
        val url = "https://api.themoviedb.org/3/tv/$showId/season/$seasonNumber/episode/$episodeNumber?api_key=$apiKey&append_to_response=external_ids"

        val request = Request.Builder().url(url).build()

        return withContext(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val responseBody = response.body.string()
                        if (responseBody != null) {
                            val episodeJson = JSONObject(responseBody)
                            episodeJson.put("show_id", showId)
                            episodeJson
                        } else {
                            Log.e("DetailActivity", "Empty response body for episode details: S$seasonNumber E$episodeNumber")
                            null
                        }
                    } else {
                        Log.e("DetailActivity", "API call failed for episode S$seasonNumber E$episodeNumber: ${response.code} ${response.message}")
                        null
                    }
                }
            } catch (e: Exception) {
                Log.e("DetailActivity", "Exception fetching episode S$seasonNumber E$episodeNumber: ", e)
                null
            }
        }
    }

    private fun addSeasonsAndEpisodesToDatabase() {
        if (!isMovie && seasons != null) {
            try {
                val firstSeasonNumber = seasons!!.getJSONObject(0).getInt("season_number")
                val startSeasonIndex = if (firstSeasonNumber == 0) 1 else 0

                for (i in startSeasonIndex until seasons!!.length()) {
                    val season = seasons!!.getJSONObject(i)
                    val seasonNumber = season.getInt("season_number")
                    val episodeCount = season.getInt("episode_count")
                    for (j in 1..episodeCount) {
                        if (!databaseHelper.isEpisodeInDatabase(movieId, seasonNumber, listOf(j))) {
                            val values = ContentValues().apply {
                                put(MovieDatabaseHelper.COLUMN_MOVIES_ID, movieId)
                                put(MovieDatabaseHelper.COLUMN_SEASON_NUMBER, seasonNumber)
                                put(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER, j)
                            }
                            val newRowId = database.insert(MovieDatabaseHelper.TABLE_EPISODES, null, values)
                            if (newRowId == -1L) {
                                Toast.makeText(this, R.string.error_adding_episode_to_database, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            } catch (e: JSONException) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Adds all necessary values to the ContentValues
     * and then inserts it into the database.
     *
     * @param showValues the ContentValuese with the already specified values.
     */
    private fun addMovieToDatabase(showValues: ContentValues) {
        // Add the show to the database.
        try {
            // Put the necessary values into ContentValues object.
            showValues.put(MovieDatabaseHelper.COLUMN_MOVIES_ID, movieDataObject.getString("id").toInt())
            showValues.put(MovieDatabaseHelper.COLUMN_IMAGE, movieDataObject.getString("backdrop_path"))
            showValues.put(MovieDatabaseHelper.COLUMN_ICON, movieDataObject.getString("poster_path"))
            val title = if (isMovie) "title" else "name"
            showValues.put(MovieDatabaseHelper.COLUMN_TITLE, movieDataObject.getString(title))
            showValues.put(MovieDatabaseHelper.COLUMN_SUMMARY, movieDataObject.getString("overview"))
            showValues.put(MovieDatabaseHelper.COLUMN_GENRES, genres)
            var genreIds = jMovieObject.optString("genre_ids", "")
            if (genreIds.isEmpty() || genreIds == "null") {
                val genresArray = movieDataObject.optJSONArray("genres") ?: jMovieObject.optJSONArray("genres")
                if (genresArray != null) {
                    val ids = (0 until genresArray.length()).joinToString(",") { i ->
                        genresArray.getJSONObject(i).optInt("id").toString()
                    }
                    genreIds = "[$ids]"
                } else {
                    genreIds = "[]"
                }
            }
            showValues.put(MovieDatabaseHelper.COLUMN_GENRES_IDS, genreIds)
            showValues.put(MovieDatabaseHelper.COLUMN_MOVIE, isMovie)
            showValues.put(MovieDatabaseHelper.COLUMN_RATING, movieDataObject.getString("vote_average"))
            val releaseDate = if (isMovie) "release_date" else "first_air_date"
            showValues.put(MovieDatabaseHelper.COLUMN_RELEASE_DATE, movieDataObject.getString(releaseDate))

            // Insert the show into the database.
            database.insert(MovieDatabaseHelper.TABLE_MOVIES, null, showValues)

            // Inform the user of the addition to the database
            added = true
            binding.fabSave.visibility = View.GONE
            invalidateOptionsMenu()
            binding.fabSave.icon = ContextCompat.getDrawable(this, R.drawable.ic_star)
            binding.fabSave.text = getString(R.string.saved_tab_title)
            if (isMovie) {
                Toast.makeText(applicationContext, resources.getString(R.string.movie_added), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(applicationContext, resources.getString(R.string.series_added), Toast.LENGTH_SHORT).show()
            }
        } catch (je: JSONException) {
            je.printStackTrace()
            Toast.makeText(this, resources.getString(R.string.show_added_error), Toast.LENGTH_SHORT).show()
        }

        // Update the ListFragment to include the newly added show.
        databaseUpdate()
    }

    /**
     * Checks if the current data is different than the data from the
     * specified JSONObject. If that's the case, replace the data with the
     * data from the specified JSONObject.
     *
     * @param movieObject JSONObject with the information about the show.
     */
    private fun setMovieData(movieObject: JSONObject) {

        lifecycleScope.launch {
            if (!movieObject.has("id")) {
                val externalId = movieObject.optString("imdb")
                var fetchedMovieObject = fetchMovieDetailsByExternalId(externalId, "imdb_id")

                if (fetchedMovieObject == null && !isMovie) {
                    val tvdbId = movieObject.optString("tvdb")
                    fetchedMovieObject = fetchMovieDetailsByExternalId(tvdbId, "tvdb_id")
                }

                if (fetchedMovieObject == null) {
                    val type = if (isMovie) "movie" else "tv"
                    val title = movieObject.optString("title")
                    val year = movieObject.optString("year")
                    fetchedMovieObject = fetchMovieDetailsByTitleAndYear(type, title, year)
                }

                if (fetchedMovieObject != null) {
                    if (fetchedMovieObject.has("id")) {
                        movieId = fetchedMovieObject.getInt("id")

                        if (!mCastAndCrewLoaded) {
                            lifecycleScope.launch {
                                fetchCastList()
                            }
                        }
                        if (!mSimilarMoviesLoaded) {
                            startSimilarMovieList()
                        }

                        if (!mMovieDetailsLoaded) {
                            fetchMovieDetailsCoroutine()
                        }
                        if (!mVideosLoaded) {
                            lifecycleScope.launch {
                                fetchWatchProviders()
                            }
                        }
                    }
                    return@launch
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@DetailActivity,
                            getString(R.string.media_details_not_found),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return@launch
                }
            }
        }

        val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val loadHDImage = defaultSharedPreferences.getBoolean(HD_IMAGE_SIZE, false)
        val imageSize = if (loadHDImage) "w780" else "w500"

        // Check if movieObject values differ from the current values,
        // if they do, use the movieObject values.
        try {
            // Set the movieId
            movieId = movieObject.optInt("id")

            if (movieObject.has("poster_path")) {
                val posterPath = movieObject.optString("poster_path")
                if (com.wirelessalien.android.moviedb.helper.PosterImageHelper.isValidPosterPath(posterPath) && posterPath != currentPosterPath) {
                    currentPosterPath = posterPath
                    Picasso.get().load(
                        "https://image.tmdb.org/t/p/" + imageSize +
                                currentPosterPath
                    )
                        .into(binding.moviePoster)
                }
            }

            if (movieObject.has("backdrop_path")) {
                loadBackdropImage(movieObject)
            }

            // Check if it is a movie or a TV series.
            val title = if (movieObject.has("title")) "title" else "name"
            movieTitle = if (isMovie) movieObject.optString("title") else movieObject.optString("name")
            movieYear = if (movieObject.has("release_date")) {
                movieObject.optString("release_date").take(4)
            } else {
                movieObject.optString("first_air_date").take(4)
            }
            showName = movieObject.optString("name")
            if (movieObject.has(title) &&
                movieObject.optString(title) != binding.movieTitle
                    .text.toString()
            ) {
                binding.movieTitle.text = movieObject.optString(title)

                // Initialise global variables (will become visible when scrolling down).
                showTitle = SpannableString(movieObject.optString(title))
            }

            // The rating also uses a class variable for the same reason
            // as the image.
            databaseHelper = MovieDatabaseHelper(applicationContext)
            database = databaseHelper.writableDatabase
            databaseHelper.onCreate(database)

            // Retrieve and present saved data of the show.
            val cursor = databaseHelper.getMovieCursor(movieId, isMovie)
            try {
                if (cursor.count > 0) {
                cursor.moveToFirst()
                val savedIconIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_ICON)
                val savedIcon = if (!cursor.isNull(savedIconIdx)) cursor.getString(savedIconIdx) else null
                val incomingPoster = currentPosterPath
                if (com.wirelessalien.android.moviedb.helper.PosterImageHelper.isValidPosterPath(incomingPoster) &&
                    (!com.wirelessalien.android.moviedb.helper.PosterImageHelper.isValidPosterPath(savedIcon) || savedIcon != incomingPoster)
                ) {
                    val iconValues = ContentValues().apply {
                        put(MovieDatabaseHelper.COLUMN_ICON, incomingPoster)
                    }
                    val updatedIconRows = database.update(
                        MovieDatabaseHelper.TABLE_MOVIES,
                        iconValues,
                        "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ? AND ${MovieDatabaseHelper.COLUMN_MOVIE} = ?",
                        arrayOf(movieId.toString(), if (isMovie) "1" else "0")
                    )
                    if (updatedIconRows > 0) {
                        databaseUpdate()
                    }
                }
                // Set the rating to the personal rating of the user.
                val ratingIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
                val personalRating = if (!cursor.isNull(ratingIdx)) com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayFloat(cursor.getInt(ratingIdx)) else 0f
                if (personalRating > 0) {
                    val localizedTen = String.format(Locale.getDefault(), "%d", 10)
                    binding.movieRating.text = getString(R.string.rating_format, personalRating, localizedTen)
                } else {
                    binding.movieRating.text = getString(R.string.my_rating_unknown)
                }

                var dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

                // If the database has a start date, use it, otherwise print unknown.
                val dateString = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                if (dateString != null) {
                    dbDateFormat = if (dateString.indexOf('-') == 4) {
                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { isLenient = false }
                    } else {
                        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply { isLenient = false }
                    }
                    // Use dbDateFormat as needed
                } else {
                    // Handle the null case, e.g., set a default value or log a message
                    Log.e("DetailActivity", "dateString is null")
                }

                // Start Date
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)) != ""
                ) {
                    val startDateString =
                        cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                    try {
                        val formattedStartDate = when {
                            startDateString.endsWith("-00-00") -> {
                                val year = startDateString.substring(0, 4)
                                year
                            }
                            startDateString.startsWith("00-00-") -> {
                                val year = startDateString.substring(6)
                                year
                            }
                            startDateString.endsWith("-00") -> {
                                val monthYear = startDateString.substring(0, 7)
                                SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            startDateString.startsWith("00-") -> {
                                val monthYear = startDateString.substring(3)
                                SimpleDateFormat("MM-yyyy", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            else -> {
                                dbDateFormat.parse(startDateString)?.let {
                                    DateFormat.getDateInstance(DateFormat.DEFAULT).format(it)
                                }
                            }
                        }
                        val startDateText = if (formattedStartDate != null) {
                            getString(R.string.start_date, formattedStartDate)
                        } else {
                            getString(R.string.start_date_unknown)
                        }
                        binding.movieStartDate.text = startDateText
                    } catch (e: ParseException) {
                        e.printStackTrace()
                        val formattedStartDate = when {
                            startDateString.endsWith("-00-00") -> {
                                val year = startDateString.substring(0, 4)
                                year
                            }
                            startDateString.startsWith("00-00-") -> {
                                val year = startDateString.substring(6)
                                year
                            }
                            startDateString.endsWith("-00") -> {
                                val monthYear = startDateString.substring(0, 7)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[0]}-${parts[1]}" else monthYear
                            }
                            startDateString.startsWith("00-") -> {
                                val monthYear = startDateString.substring(3)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[1]}-${parts[0]}" else monthYear
                            }
                            else -> {
                                startDateString
                            }
                        }
                        binding.movieStartDate.text = getString(R.string.start_date, formattedStartDate)
                    }
                } else {
                    binding.movieStartDate.text = getString(R.string.start_date_unknown)
                }

                // Finish Date
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE)) != ""
                ) {
                    val finishDateString =
                        cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                    try {
                        val formattedFinishDate = when {
                            finishDateString.endsWith("-00-00") -> {
                                val year = finishDateString.substring(0, 4)
                                year
                            }
                            finishDateString.startsWith("00-00-") -> {
                                val year = finishDateString.substring(6)
                                year
                            }
                            finishDateString.endsWith("-00") -> {
                                val monthYear = finishDateString.substring(0, 7)
                                SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            finishDateString.startsWith("00-") -> {
                                val monthYear = finishDateString.substring(3)
                                SimpleDateFormat("MM-yyyy", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            else -> {
                                dbDateFormat.parse(finishDateString)?.let {
                                    DateFormat.getDateInstance(DateFormat.DEFAULT).format(it)
                                }
                            }
                        }
                        val finishDateText = if (formattedFinishDate != null) {
                            getString(R.string.finish_date, formattedFinishDate)
                        } else {
                            getString(R.string.finish_date_unknown)
                        }
                        binding.movieFinishDate.text = finishDateText
                    } catch (e: ParseException) {
                        e.printStackTrace()
                        val formattedFinishDate = when {
                            finishDateString.endsWith("-00-00") -> {
                                val year = finishDateString.substring(0, 4)
                                year
                            }
                            finishDateString.startsWith("00-00-") -> {
                                val year = finishDateString.substring(6)
                                year
                            }
                            finishDateString.endsWith("-00") -> {
                                val monthYear = finishDateString.substring(0, 7)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[0]}-${parts[1]}" else monthYear
                            }
                            finishDateString.startsWith("00-") -> {
                                val monthYear = finishDateString.substring(3)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[1]}-${parts[0]}" else monthYear
                            }
                            else -> {
                                finishDateString
                            }
                        }
                        binding.movieFinishDate.text = getString(R.string.finish_date, formattedFinishDate)
                    }
                } else {
                    binding.movieFinishDate.text = getString(R.string.finish_date_unknown)
                }

                // If the database has a rewatched count, use it, otherwise it is 0.
                var watched = 0
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                    && cursor.getString(
                        cursor.getColumnIndexOrThrow(
                            MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED
                        )
                    ) != ""
                ) {
                    watched =
                        cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                } else if (cursor.getInt(
                        cursor.getColumnIndexOrThrow(
                            MovieDatabaseHelper.COLUMN_CATEGORIES
                        )
                    ) == 1
                ) {
                    watched = 1
                }
                binding.movieRewatched.text = getString(R.string.times_watched, watched)
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW))) {
                    binding.movieReviewText.text = getString(R.string.reviews, cursor.getString(
                        cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW)))
                    binding.movieReviewText.visibility = View.VISIBLE
                } else {
                    binding.movieReviewText.text = getString(R.string.no_reviews)
                }

                if (!isMovie) {
                    // Get the total amount of episodes.
                    if (movieObject.has("number_of_episodes")) {
                        totalEpisodes = movieObject.getInt("number_of_episodes")
                    } else if (movieObject.has("seasons")) {
                        val seasonArray = movieObject.getJSONArray("seasons")
                        var episodeCount = 0
                        // Iterate through all seasons, including season 0.
                        for (i in 0 until seasonArray.length()) {
                            if (seasonArray[i] != null) {
                                episodeCount += (seasonArray[i] as JSONObject).getInt("episode_count")
                            }
                        }
                        totalEpisodes = episodeCount
                    }
                    seenEpisode = databaseHelper.getSeenEpisodesCount(movieId)
                    binding.movieEpisodes.text = getString(R.string.episodes_seen, seenEpisode, totalEpisodes)
                    binding.movieEpisodesLayout.visibility = View.VISIBLE
                }

                // Make all the views visible (if the show is in the database).
                binding.personalStatsLayout.visibility = View.VISIBLE
                if (binding.movieReviewText.text.isNotEmpty() && binding.movieReviewText.text != getString(R.string.no_reviews)) {
                    binding.movieReviewCard.visibility = View.VISIBLE
                }

                // Make it possible to change the values.
                binding.editIcon.visibility = View.VISIBLE
            }
            } finally {
                cursor.close()
            }

            // Set TMDB rating if it exists
            if (movieObject.has("vote_average") &&
                movieObject.optString("vote_average") != voteAverage
            ) {
                val voteAverage = movieObject.optDouble("vote_average").toFloat()
                val localizedTen = String.format(Locale.getDefault(), "%d", 10)
                val ratingText = String.format(Locale.getDefault(), "%.2f/%s", voteAverage, localizedTen)

                if (hideFetchedRatings) {
                    binding.rating.text = getString(R.string.tap_to_reveal)
                    binding.rating.setOnClickListener {
                        binding.rating.text = ratingText
                    }
                } else {
                    binding.rating.text = ratingText
                }
            }

            // If the overview (summary) is different in the new dataset, change it.
            if (movieObject.has("overview") &&
                movieObject.optString("overview") != binding.movieDescription
                    .text.toString() && movieObject.optString("overview") != "" && movieObject.optString(
                    "overview"
                ) != "Overview not available"
            ) {
                binding.movieDescription.text = movieObject.optString("overview")
            }

            // Set the genres
            if (movieObject.has("genre_ids")) {
                // This works a bit different,
                // the ids will be converted to genres first after that
                // the new text with genres will be compared to the old one.

                // Remove the [ and ] from the String
                val genreIdsString = movieObject.optString("genre_ids")
                val genreIds = if (genreIdsString.length > 1) genreIdsString.substring(1, genreIdsString.length - 1) else ""

                // Split the String with the ids and set them into an array.
                val genreArray =
                    genreIds.split(",".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()

                // Get the sharedPreferences
                val sharedPreferences = applicationContext
                    .getSharedPreferences("GenreList", MODE_PRIVATE)

                // Add all the genres in one String.
                val genreNames = StringBuilder()
                binding.genreChipGroup.removeAllViews() // Clear previous chips if any

                val inflater = LayoutInflater.from(this)
                for (aGenreArray in genreArray) {
                    val genreName = sharedPreferences.getString(aGenreArray, aGenreArray)
                    genreNames.append(", ").append(genreName)

                    val chip = inflater.inflate(R.layout.genre_chip_item,  binding.genreChipGroup, false) as Chip
                    chip.text = genreName

                    binding.genreChipGroup.addView(chip)
                }
            }

            updateTagsView()

            if (movieObject.has("popularity")) {
                val popularity = movieObject.optDouble("popularity")
                val formattedPopularity = NumberFormat.getNumberInstance(Locale.getDefault()).format(popularity)
                binding.popularityText.text = formattedPopularity
            }

            if (movieObject.has("spoken_languages")) {
                val spokenLanguagesArray = movieObject.getJSONArray("spoken_languages")
                val languagesList = mutableListOf<String>()

                for (i in 0 until spokenLanguagesArray.length()) {
                    val languageObject = spokenLanguagesArray.getJSONObject(i)
                    val languageName = languageObject.getString("name")
                    languagesList.add(languageName)
                }

                val languagesText = languagesList.joinToString(", ")
                binding.languageText.text = languagesText
            }

            if (!isMovie) {
                val fetchedLast = movieObject.optJSONObject("last_episode_to_air")
                val fetchedNext = movieObject.optJSONObject("next_episode_to_air")
                if (fetchedLast != null) {
                    lastEpisode = fetchedLast
                }
                if (fetchedNext != null) {
                    nextEpisode = fetchedNext
                }

                if (!(showNextEpisodePref && added)) {
                    val entries = mutableListOf<Pair<String, androidx.fragment.app.Fragment>>()
                    lastEpisode?.let { entries.add(buildEpisodeFragmentEntry(it, "Latest Episode")) }
                    nextEpisode?.let { entries.add(buildEpisodeFragmentEntry(it, "Next Episode")) }
                    episodePagerAdapter.setFragments(entries)
                    if (episodeViewPager.adapter !== episodePagerAdapter) {
                        episodeViewPager.adapter = episodePagerAdapter
                    }
                }
            }

            if (movieObject.has("tagline")) {
                val tagline = movieObject.optString("tagline")
                if (tagline != binding.tagline.text.toString()) {
                    binding.tagline.text = tagline
                    binding.tagline.visibility = View.VISIBLE
                }
            } else {
                binding.tagline.visibility = View.GONE
            }
            if (!isMovie) {
                if (movieObject.has("first_air_date")) {
                    val firstAirDateStr = movieObject.optString("first_air_date")
                    try {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val firstAirDate = sdf.parse(firstAirDateStr)
                        if (firstAirDate != null) {
                            val dateFormat =
                                DateFormat.getDateInstance(DateFormat.DEFAULT, Locale.getDefault())
                            val formattedDate = dateFormat.format(firstAirDate)
                            if (formattedDate != binding.releaseDate.text.toString()) {
                                binding.releaseDate.text = formattedDate
                            }
                        }
                    } catch (e: ParseException) {
                        e.printStackTrace()
                    }
                }
            }

            if (isMovie) {
                if (movieObject.has("runtime") && movieObject.optString("runtime") != binding.runtime.text.toString()) {
                    val totalMinutes = movieObject.optInt("runtime")
                    val hours = totalMinutes / 60
                    val minutes = totalMinutes % 60
                    val formattedRuntime =
                        String.format(Locale.getDefault(), "%dh %dm", hours, minutes)
                    binding.runtime.text = formattedRuntime
                }
            } else {
                if (movieObject.has("episode_run_time")) {
                    val episodeRuntimes = movieObject.getJSONArray("episode_run_time")
                    if (episodeRuntimes.length() > 0) {
                        val episodeRuntimeMinutes = episodeRuntimes.getInt(0)
                        val hours = episodeRuntimeMinutes / 60
                        val minutes = episodeRuntimeMinutes % 60
                        val formattedRuntime =
                            String.format(Locale.getDefault(), "%dh %dm", hours, minutes)
                        binding.runtime.text = formattedRuntime
                    } else {
                        binding.runtime.setText(R.string.unknown)
                    }
                } else {
                    binding.runtime.setText(R.string.unknown)
                }
            }
            if (movieObject.has("status") && movieObject.optString("status") != binding.statusDataText.text.toString()) {
                binding.statusDataText.text = movieObject.optString("status")
            }
            if (movieObject.has("production_countries")) {
                val productionCountries = movieObject.getJSONArray("production_countries")
                val countries = StringBuilder()
                for (i in 0 until productionCountries.length()) {
                    val country = productionCountries.getJSONObject(i)
                    countries.append(country.getString("name"))
                    if (i < productionCountries.length() - 1) {
                        countries.append(", ")
                    }
                }
                binding.countryDataText.text = countries.toString()
            }
            if (movieObject.has("production_companies")) {
                val productionCompanies = movieObject.getJSONArray("production_companies")
                if (productionCompanies.length() > 0) {
                    val adapter = com.wirelessalien.android.moviedb.adapter.ProductionCompanyAdapter(this@DetailActivity)
                    binding.productionCompaniesRv.layoutManager = LinearLayoutManager(this@DetailActivity, LinearLayoutManager.HORIZONTAL, false)
                    binding.productionCompaniesRv.adapter = adapter
                    
                    val companiesList = mutableListOf<com.wirelessalien.android.moviedb.adapter.ProductionCompanyAdapter.CompanyItem>()
                    for (i in 0 until productionCompanies.length()) {
                        val company = productionCompanies.getJSONObject(i)
                        val logoPath = company.optString("logo_path")
                        val name = company.optString("name")
                        val country = company.optString("origin_country")
                        
                        val hasLogo = logoPath.isNotEmpty() && logoPath != "null"
                        val hasName = name.isNotEmpty() && name != "null"
                        val hasCountry = country.isNotEmpty() && country != "null"
                        
                        if ((hasLogo && hasName) || (hasName && hasCountry)) {
                            companiesList.add(
                                com.wirelessalien.android.moviedb.adapter.ProductionCompanyAdapter.CompanyItem(
                                    logoPath = logoPath,
                                    name = name,
                                    country = country
                                )
                            )
                        }
                    }
                    if (companiesList.isNotEmpty()) {
                        adapter.updateCompanies(companiesList)
                        binding.productionCompaniesRv.visibility = View.VISIBLE
                        binding.productionCompaniesText.visibility = View.VISIBLE
                    } else {
                        binding.productionCompaniesRv.visibility = View.GONE
                        binding.productionCompaniesText.visibility = View.GONE
                    }
                } else {
                    binding.productionCompaniesRv.visibility = View.GONE
                    binding.productionCompaniesText.visibility = View.GONE
                }
            } else {
                binding.productionCompaniesRv.visibility = View.GONE
                binding.productionCompaniesText.visibility = View.GONE
            }
            val formattedRevenue: String = if (movieObject.has("revenue")) {
                val revenue = movieObject.optLong("revenue")
                formatCurrency(revenue)
            } else {
                getString(R.string.unknown)
            }
            val formattedBudget: String = if (movieObject.has("budget")) {
                val budget = movieObject.optLong("budget")
                formatCurrency(budget)
            } else {
                getString(R.string.unknown)
            }
            val combinedText = "$formattedBudget / $formattedRevenue"
            binding.revenueDataText.text = combinedText
            cursor.close()

            if (added) {
                addItemtoTmdb()
            }
        } catch (e: JSONException) {
            e.printStackTrace()
        }
    }

    private fun formatCurrency(value: Long): String {
        return if (value >= 1000000000) {
            String.format(Locale.getDefault(), "$%.1fB", value / 1000000000.0)
        } else if (value >= 1000000) {
            String.format(Locale.getDefault(), "$%.1fM", value / 1000000.0)
        } else if (value >= 1000) {
            String.format(Locale.getDefault(), "$%.1fK", value / 1000.0)
        } else {
            String.format(Locale.getDefault(), "$%d", value)
        }
    }

    private fun loadBackdropImage(movieObject: JSONObject) {
        val backdropPath = movieObject.optString("backdrop_path", "")
        if (backdropPath.isEmpty() || backdropPath == currentBackdropPath) {
            return
        }
        currentBackdropPath = backdropPath

        val isDarkTheme = com.wirelessalien.android.moviedb.helper.ThemeHelper.isDarkTheme(this)
        val color: Int = if (isDarkTheme) Color.BLACK else Color.WHITE
        val loadHDImage = preferences.getBoolean(HD_IMAGE_SIZE, false)
        val imageSize = if (loadHDImage) "w1280" else "w780"
        val imageUrl = "https://image.tmdb.org/t/p/$imageSize$backdropPath"

        if (preferences.getBoolean(DYNAMIC_COLOR_DETAILS_ACTIVITY, false)) {
            target = object : Target {
                override fun onBitmapLoaded(bitmap: Bitmap, from: LoadedFrom) {
                    binding.movieImage.setImageBitmap(bitmap)
                    palette = Palette.from(bitmap).generate()
                    val fallbackSwatch = palette.getMutedColor(Color.TRANSPARENT)
                    darkMutedColor = com.wirelessalien.android.moviedb.helper.ThemeHelper.adjustBackgroundForTheme(
                        palette.getDarkMutedColor(fallbackSwatch),
                        isDarkTheme = true,
                        fallback = Color.TRANSPARENT
                    )
                    lightMutedColor = com.wirelessalien.android.moviedb.helper.ThemeHelper.adjustBackgroundForTheme(
                        palette.getLightMutedColor(fallbackSwatch),
                        isDarkTheme = false,
                        fallback = Color.TRANSPARENT
                    )
                    val mutedColor = if (isDarkTheme) darkMutedColor else lightMutedColor
                    val gradientStartColor = if (mutedColor != Color.TRANSPARENT) mutedColor else color
                    val gradientDrawable = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(gradientStartColor, color)
                    )
                    binding.root.background = gradientDrawable
                    binding.appBarLayout.setBackgroundColor(Color.TRANSPARENT)

                    val foregroundGradientDrawable = GradientDrawable(
                        GradientDrawable.Orientation.BOTTOM_TOP,
                        intArrayOf(mutedColor, Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                    binding.movieImage.foreground = foregroundGradientDrawable

                    val colorStateList = ColorStateList.valueOf(mutedColor)
                    if (mutedColor != Color.TRANSPARENT) {
                        val onMutedColor = com.wirelessalien.android.moviedb.helper.ThemeHelper.contrastingContentColor(mutedColor)
                        val onMutedColorStateList = ColorStateList.valueOf(onMutedColor)
                        binding.fab.backgroundTintList = colorStateList
                        binding.fab.imageTintList = onMutedColorStateList
                        binding.toolbar.setBackgroundColor(Color.TRANSPARENT)
                        binding.collapsingToolbar.setContentScrimColor(mutedColor)
                        binding.collapsingToolbar.setCollapsedTitleTextColor(onMutedColor)
                        binding.toolbar.setNavigationIconTint(onMutedColor)
                        binding.toolbar.overflowIcon?.mutate()?.setTint(onMutedColor)
                        binding.showRating.backgroundTintList = colorStateList
                        listOf(
                            binding.allEpisodeBtn,
                            binding.episodeGroupBtn,
                            binding.editIcon,
                            binding.fabSave,
                            binding.btnAddToTraktWatchlist,
                            binding.btnAddToTraktFavorite,
                            binding.btnAddToTraktCollection,
                            binding.btnAddToTraktHistory,
                            binding.btnAddToTraktList,
                            binding.btnAddTraktRating,
                            binding.ratingBtnTmdb,
                            binding.favouriteButtonTmdb,
                            binding.addToListTmdb,
                            binding.watchListButtonTmdb
                        ).forEach { btn ->
                            btn.backgroundTintList = colorStateList
                            btn.setTextColor(onMutedColor)
                            btn.iconTint = onMutedColorStateList
                        }
                        binding.syncProviderChip.chipBackgroundColor = colorStateList
                        binding.syncProviderChip.setTextColor(onMutedColor)
                        binding.syncProviderChip.chipIconTint = onMutedColorStateList
                    }
                    val animation = AnimationUtils.loadAnimation(applicationContext, R.anim.slide_in_right)
                    binding.movieImage.startAnimation(animation)
                }

                override fun onBitmapFailed(e: Exception, errorDrawable: Drawable?) {
                    if (retryCount < MAX_RETRY_COUNT) {
                        Picasso.get().load(imageUrl).into(this)
                        retryCount++
                    } else {
                        val surfaceColor = MaterialColors.getColor(
                            context,
                            com.google.android.material.R.attr.colorSurface,
                            ContextCompat.getColor(context, R.color.md_theme_surface)
                        )
                        errorDrawable ?: ContextCompat.getDrawable(context, R.color.md_theme_surface)
                        binding.movieImage.setBackgroundColor(surfaceColor)
                    }
                }

                override fun onPrepareLoad(placeHolderDrawable: Drawable?) {
                    placeHolderDrawable?.let {
                        val surfaceColor = MaterialColors.getColor(
                            context,
                            com.google.android.material.R.attr.colorSurface,
                            ContextCompat.getColor(context, R.color.md_theme_surface)
                        )
                        binding.movieImage.setBackgroundColor(surfaceColor)
                    }
                }
            }
            Picasso.get().load(imageUrl).into(target)
        } else {
            binding.movieImage.foreground = ContextCompat.getDrawable(context, R.drawable.bg_gradient)
            Picasso.get().load(imageUrl).into(binding.movieImage)
            val animation = AnimationUtils.loadAnimation(applicationContext, R.anim.fade_in)
            binding.movieImage.startAnimation(animation)
        }
    }

    /**
     * Makes the showDetails layout invisible and the editShowDetails visible
     * (or the other way around).
     */
    private fun editDetails() {

        if (binding.editShowDetails.isGone) {
            fadeOutAndHideAnimation(binding.showDetails)
            fadeInAndShowAnimation(binding.editShowDetails)

            // Set the adapter for categoriesView before calling updateEditShowDetails
            val categoriesView = binding.categories
            val adapter = ArrayAdapter.createFromResource(
                this,
                R.array.categories, android.R.layout.simple_dropdown_item_1line
            )
            categoriesView.setAdapter(adapter)

            // Disable text input
            categoriesView.inputType = InputType.TYPE_NULL
            categoriesView.keyListener = null

            // Show dropdown on click
            categoriesView.setOnClickListener { categoriesView.showDropDown() }
            categoriesView.onItemClickListener = AdapterView.OnItemClickListener { _: AdapterView<*>?, _: View?, position: Int, _: Long ->
                // Save the category to the database
                val showValues = ContentValues()
                database = databaseHelper.writableDatabase
                val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
                val category = getCategoryNumber(position)

                databaseHelper.getMovieCursor(movieId).use { cursor ->
                    if (cursor.moveToFirst()) {
                        if (category == MovieDatabaseHelper.CATEGORY_WATCHING) {
                            if (cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)) == null) {
                                showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, currentDate)
                                binding.startDateButton.text = currentDate
                                binding.movieStartDate.text = getString(R.string.start_date, currentDate)
                            }
                        } else if (category == MovieDatabaseHelper.CATEGORY_WATCHED) {
                            val startDate = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                            if (startDate == null) {
                                showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, currentDate)
                                binding.startDateButton.text = currentDate
                                binding.movieStartDate.text = getString(R.string.start_date, currentDate)
                            }
                            showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, currentDate)
                            binding.endDateButton.text = currentDate
                            binding.movieFinishDate.text = getString(R.string.finish_date, currentDate)
                        }

                        // Check if the show is already watched and if the user changed the category.
                        if (getCategoryNumber(position) == 1 && cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_CATEGORIES)) != getCategoryNumber(position)) {

                            // If the user hasn't set their own watched value, automatically set it.
                            val timesWatchedCount = cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                            if (timesWatchedCount == 0) { showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED, 1)
                                binding.timesWatched.setText("1")
                            }

                            // Fetch seasons data and add to database if category is changed to "watched"
                            lifecycleScope.launch {
                                fetchMovieDetailsCoroutine()
                                addSeasonsAndEpisodesToDatabase()
                            }
                        }
                    }
                }

                showValues.put(MovieDatabaseHelper.COLUMN_CATEGORIES, getCategoryNumber(position))
                database.update(MovieDatabaseHelper.TABLE_MOVIES, showValues, MovieDatabaseHelper.COLUMN_MOVIES_ID + "=" + movieId, null)
            }

            // Initialize step size from SharedPreferences
            var currentStepSize = preferences.getFloat("rating_step_size", 0.1f)

            // Listen to changes to the EditText.
            binding.timesWatched.onFocusChangeListener = OnFocusChangeListener { _: View?, hasFocus: Boolean ->
                if (!hasFocus && binding.timesWatched.text.toString().isNotEmpty()) {
                    // Save the number to the database
                    val showValues = ContentValues()
                    val timesWatched = binding.timesWatched.text.toString().toInt()
                    showValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED, timesWatched)
                    database = databaseHelper.writableDatabase
                    database.update(MovieDatabaseHelper.TABLE_MOVIES, showValues, MovieDatabaseHelper.COLUMN_MOVIES_ID + "=" + movieId, null)

                    // Update the view
                    binding.movieRewatched.text = getString(R.string.times_watched, timesWatched)
                    binding.movieRewatched.visibility = View.VISIBLE
                }
            }

            binding.showRating.stepSize = currentStepSize

            binding.btnChangeStepSize.setOnClickListener {
                currentStepSize = if (currentStepSize == 0.1f) 1.0f else 0.1f
                preferences.edit().putFloat("rating_step_size", currentStepSize).apply()
                val newValue = round(binding.showRating.value / currentStepSize) * currentStepSize
                if (newValue != binding.showRating.value) {
                    binding.showRating.value = newValue
                }
                binding.showRating.stepSize = currentStepSize
                Toast.makeText(context, "Step size: $currentStepSize", Toast.LENGTH_SHORT).show()
            }

            // Listen to changes to the ShowRating Slider.
            binding.showRating.addOnChangeListener { _, value, fromUser ->
                if (fromUser) {
                    // Save the number to the database
                    val showValues = ContentValues()
                    showValues.put(
                        MovieDatabaseHelper.COLUMN_PERSONAL_RATING,
                        com.wirelessalien.android.moviedb.helper.RatingStorage.toStoredInt(value)
                    )
                    database = databaseHelper.writableDatabase
                    database.update(
                        MovieDatabaseHelper.TABLE_MOVIES,
                        showValues,
                        "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ? AND ${MovieDatabaseHelper.COLUMN_MOVIE} = ?",
                        arrayOf(movieId.toString(), if (isMovie) "1" else "0")
                    )

                    // Update the view
                    val localizedTen = String.format(Locale.getDefault(), "%.1f", 10.0f)
                    binding.movieRating.text =
                        getString(R.string.rating_format, value, localizedTen)
                }
            }

            // Listen to changes to the MovieReview EditText.
            binding.movieReview.onFocusChangeListener = OnFocusChangeListener { _: View?, hasFocus: Boolean ->
                if (!hasFocus) {
                    // Save the review to the database
                    val showValues = ContentValues()
                    val review = binding.movieReview.text.toString()
                    showValues.put(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW, review)
                    database = databaseHelper.writableDatabase
                    database.update(MovieDatabaseHelper.TABLE_MOVIES, showValues, MovieDatabaseHelper.COLUMN_MOVIES_ID + "=" + movieId, null)

                    if (review.isNotEmpty()) {
                        binding.movieReviewText.text = getString(R.string.reviews, review)
                        binding.movieReviewText.visibility = View.VISIBLE
                    } else {
                        binding.movieReviewText.text = getString(R.string.no_reviews)
                        binding.movieReviewText.visibility = View.VISIBLE
                    }
                }
            }

            if (!isMovie) {
                binding.episodeSliderLayout.visibility = View.VISIBLE
                binding.episodeTextH.visibility = View.VISIBLE
                binding.progressModeToggleGroup.visibility = View.VISIBLE

                val defaultBySeasons = preferences.getBoolean("key_track_by_seasons", false)
                var isSeasonsMode = defaultBySeasons
                binding.progressModeToggleGroup.check(
                    if (defaultBySeasons) R.id.btnModeSeasons else R.id.btnModeEpisodes
                )

                fun getStandardSeasons(): List<Int> =
                    getSeasonsFromTmdbDatabase(movieId).filter { it > 0 }.sorted()

                fun getWatchedSeasonsCount(): Int {
                    val seasonsS = getStandardSeasons()
                    val seasonsString = getSeasonsStringFromTmdbDatabase(movieId)
                    val allWatchedEpisodes = getAllWatchedEpisodesFromDb(movieId)
                    return seasonsS.count { seasonNumber ->
                        val episodesInSeason = if (seasonsString.isNotEmpty()) {
                            parseEpisodesForSeasonTmdb(seasonsString, seasonNumber)
                        } else {
                            emptyList()
                        }
                        val watchedInSeason = allWatchedEpisodes[seasonNumber] ?: emptyList()
                        episodesInSeason.isNotEmpty() && episodesInSeason.all { watchedInSeason.contains(it) }
                    }
                }

                fun configureProgressSlider() {
                    if (isSeasonsMode) {
                        val totalSeasons = getStandardSeasons().size.coerceAtLeast(0)
                        val watchedSeasons = getWatchedSeasonsCount().coerceAtLeast(0)
                        binding.episodeTextH.text = getString(R.string.seasons_seen, watchedSeasons, totalSeasons)
                        binding.episodeSlider.isEnabled = totalSeasons > 0
                        binding.episodeSlider.apply {
                            val newMax = if (totalSeasons > 0) totalSeasons.toFloat() else 1f
                            if (value > newMax || value < 0f) {
                                value = 0f
                            }
                            valueFrom = 0f
                            valueTo = newMax
                            stepSize = 1f
                            value = watchedSeasons.coerceIn(0, totalSeasons).toFloat()
                        }
                        binding.saveBtn.isEnabled = false
                    } else {
                        val totalEpisodesCount = getTotalEpisodesFromTmdb(context, movieId).coerceAtLeast(0)
                        val watchedEpisodesCount = getWatchedEpisodesCount(movieId).coerceAtLeast(0)
                        binding.episodeTextH.text = getString(R.string.episodesL)
                        binding.episodeSlider.isEnabled = totalEpisodesCount > 0
                        binding.episodeSlider.apply {
                            val newMax = if (totalEpisodesCount > 0) totalEpisodesCount.toFloat() else 1f
                            if (value > newMax || value < 0f) {
                                value = 0f
                            }
                            valueFrom = 0f
                            valueTo = newMax
                            stepSize = 1f
                            value = watchedEpisodesCount.coerceIn(0, totalEpisodesCount).toFloat()
                        }
                        binding.saveBtn.isEnabled = false
                    }
                }

                configureProgressSlider()

                binding.progressModeToggleGroup.clearOnButtonCheckedListeners()
                binding.progressModeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
                    if (isChecked) {
                        isSeasonsMode = (checkedId == R.id.btnModeSeasons)
                        configureProgressSlider()
                    }
                }

                val currentDate = android.icu.text.SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                    .format(android.icu.util.Calendar.getInstance().time)

                binding.episodeSlider.clearOnChangeListeners()
                binding.episodeSlider.addOnChangeListener { _, value, _ ->
                    binding.saveBtn.isEnabled = if (isSeasonsMode) {
                        value.toInt() != getWatchedSeasonsCount()
                    } else {
                        value.toInt() != getWatchedEpisodesCount(movieId)
                    }
                }

                binding.saveBtn.setOnClickListener {
                    val dbHelper = MovieDatabaseHelper(context)
                    val seasonsString = getSeasonsStringFromTmdbDatabase(movieId)
                    val allWatchedEpisodes = getAllWatchedEpisodesFromDb(movieId)

                    if (isSeasonsMode) {
                        val targetSeasons = binding.episodeSlider.value.toInt()
                        val seasonsS = getStandardSeasons()
                        val seasonsToKeepWatched = seasonsS.take(targetSeasons).toSet()
                        val seasonsAndEpisodesToAdd = mutableMapOf<Int, List<Int>>()
                        val seasonsAndEpisodesToRemove = mutableMapOf<Int, List<Int>>()
                        var markedSeasonsCount = 0
                        var unmarkedSeasonsCount = 0

                        for (seasonNumber in seasonsS) {
                            val episodesInSeason = if (seasonsString.isNotEmpty()) {
                                parseEpisodesForSeasonTmdb(seasonsString, seasonNumber)
                            } else {
                                emptyList()
                            }
                            val watchedInSeason = allWatchedEpisodes[seasonNumber] ?: emptyList()
                            if (seasonsToKeepWatched.contains(seasonNumber)) {
                                val toAdd = episodesInSeason.filter { !watchedInSeason.contains(it) }
                                if (toAdd.isNotEmpty()) {
                                    seasonsAndEpisodesToAdd[seasonNumber] = toAdd
                                    markedSeasonsCount++
                                }
                            } else {
                                if (watchedInSeason.isNotEmpty()) {
                                    seasonsAndEpisodesToRemove[seasonNumber] = watchedInSeason
                                    unmarkedSeasonsCount++
                                }
                            }
                        }

                        if (seasonsAndEpisodesToAdd.isNotEmpty()) {
                            dbHelper.addEpisodes(movieId, seasonsAndEpisodesToAdd, currentDate)
                        }
                        if (seasonsAndEpisodesToRemove.isNotEmpty()) {
                            dbHelper.removeEpisodes(movieId, seasonsAndEpisodesToRemove)
                        }

                        if (markedSeasonsCount > 0) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.marked_seasons_as_watched, markedSeasonsCount),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (unmarkedSeasonsCount > 0) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.marked_seasons_as_unwatched, unmarkedSeasonsCount),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        binding.episodeTextH.text = getString(R.string.seasons_seen, getWatchedSeasonsCount(), seasonsS.size)
                    } else {
                        val episodesToMark = binding.episodeSlider.value.toInt()
                        var episodesMarked = 0

                        val seasonsS = getSeasonsFromTmdbDatabase(movieId)
                        val markedEpisodes = mutableMapOf<Int, List<Int>>()

                        // First, get total marked episodes across all seasons
                        val totalMarkedEpisodes = seasonsS.sumOf { seasonNumber ->
                            allWatchedEpisodes[seasonNumber]?.size ?: 0
                        }

                        if (episodesToMark < totalMarkedEpisodes) {
                            // Need to remove episodes
                            val seasonsAndEpisodesToRemove = mutableMapOf<Int, List<Int>>()
                            for (seasonNumber in seasonsS.reversed()) {
                                val watchedEpisodesR = (allWatchedEpisodes[seasonNumber] ?: emptyList()).sorted()
                                val episodesToRemove = mutableListOf<Int>()

                                for (episodeNumber in watchedEpisodesR.reversed()) {
                                    if (totalMarkedEpisodes - episodesMarked > episodesToMark) {
                                        episodesToRemove.add(episodeNumber)
                                        episodesMarked++
                                    } else {
                                        break
                                    }
                                }

                                if (episodesToRemove.isNotEmpty()) {
                                    seasonsAndEpisodesToRemove[seasonNumber] = episodesToRemove
                                    markedEpisodes[seasonNumber] = episodesToRemove
                                }
                            }
                            if (seasonsAndEpisodesToRemove.isNotEmpty()) {
                                dbHelper.removeEpisodes(movieId, seasonsAndEpisodesToRemove)
                            }

                            Toast.makeText(context,
                                context.getString(R.string.marked_episodes_as_unwatched, episodesMarked), Toast.LENGTH_SHORT).show()
                        } else {
                            // Add episodes
                            episodesMarked = totalMarkedEpisodes
                            val seasonsAndEpisodesToAdd = mutableMapOf<Int, List<Int>>()
                            for (seasonNumber in seasonsS) {
                                val episodesInSeason = if (seasonsString.isNotEmpty()) parseEpisodesForSeasonTmdb(seasonsString, seasonNumber) else emptyList()
                                val watchedEpisodesA = allWatchedEpisodes[seasonNumber] ?: emptyList()
                                val markedEpisodesInSeason = mutableListOf<Int>()
                                val episodesToAdd = mutableListOf<Int>()

                                for (episodeNumber in episodesInSeason) {
                                    if (episodesMarked < episodesToMark && !watchedEpisodesA.contains(episodeNumber)) {
                                        episodesToAdd.add(episodeNumber)
                                        markedEpisodesInSeason.add(episodeNumber)
                                        episodesMarked++
                                    }
                                }

                                if (episodesToAdd.isNotEmpty()) {
                                    seasonsAndEpisodesToAdd[seasonNumber] = episodesToAdd
                                }

                                if (markedEpisodesInSeason.isNotEmpty()) {
                                    markedEpisodes[seasonNumber] = markedEpisodesInSeason
                                }
                            }
                            if (seasonsAndEpisodesToAdd.isNotEmpty()) {
                                dbHelper.addEpisodes(movieId, seasonsAndEpisodesToAdd, currentDate)
                            }

                            // Show a toast message for added episodes
                            val episodesAdded = episodesMarked - totalMarkedEpisodes
                            if (episodesAdded > 0) {
                                Toast.makeText(context,
                                    context.getString(
                                        R.string.marked_episodes_as_watched,
                                        episodesAdded
                                    ), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    lifecycleScope.launch {
                        updateMovieEpisodes()
                    }
                    // Disable the save button after saving
                    binding.saveBtn.isEnabled = false
                }
            } else {
                binding.episodeSliderLayout.visibility = View.GONE
                binding.episodeTextH.visibility = View.GONE
                binding.progressModeToggleGroup.visibility = View.GONE
            }

            binding.copyStartToEndBtn.setOnClickListener {
                val startDateText = binding.startDateButton.text.toString()
                if (startDateText != getString(R.string.change_start_date_2)) {
                    binding.endDateButton.text = startDateText

                    val movieValues = ContentValues()
                    movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, startDateText)

                    database = databaseHelper.writableDatabase
                    database.update(MovieDatabaseHelper.TABLE_MOVIES, movieValues, "${MovieDatabaseHelper.COLUMN_MOVIES_ID}=$movieId", null)

                    // Format and show in detail view
                    try {
                        val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val parsedDate = dbDateFormat.parse(startDateText)
                        if (parsedDate != null) {
                            val formattedDate = DateFormat.getDateInstance(DateFormat.DEFAULT).format(parsedDate)
                            binding.movieFinishDate.text = getString(R.string.finish_date, formattedDate)
                        }
                    } catch (e: ParseException) {
                        e.printStackTrace()
                    }

                    updateCopyDateButtonsVisibility()
                }
            }

            binding.copyEndToStartBtn.setOnClickListener {
                val endDateText = binding.endDateButton.text.toString()
                if (endDateText != getString(R.string.change_finish_date_2)) {
                    binding.startDateButton.text = endDateText

                    val movieValues = ContentValues()
                    movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, endDateText)

                    database = databaseHelper.writableDatabase
                    database.update(MovieDatabaseHelper.TABLE_MOVIES, movieValues, "${MovieDatabaseHelper.COLUMN_MOVIES_ID}=$movieId", null)

                    // Format and show in detail view
                    try {
                        val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val parsedDate = dbDateFormat.parse(endDateText)
                        if (parsedDate != null) {
                            val formattedDate = DateFormat.getDateInstance(DateFormat.DEFAULT).format(parsedDate)
                            binding.movieStartDate.text = getString(R.string.start_date, formattedDate)
                        }
                    } catch (e: ParseException) {
                        e.printStackTrace()
                    }

                    updateCopyDateButtonsVisibility()
                }
            }

            binding.addTagInputLayout.setEndIconOnClickListener {
                val newTagName = binding.newTagInput.text.toString().trim()
                if (newTagName.isNotEmpty()) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val tagId = databaseHelper.addTag(newTagName)
                        // Automatically add the new tag to the movie
                        databaseHelper.addMovieTag(movieId, tagId, isMovie)
                        withContext(Dispatchers.Main) {
                            binding.newTagInput.text?.clear()
                            updateEditTagsView()
                            updateTagsView()
                        }
                    }
                }
            }

            updateEditShowDetails(currentStepSize)
            updateEditTagsView()
            binding.showDetails.visibility = View.GONE
            binding.editShowDetails.visibility = View.VISIBLE

            binding.editIcon.icon = ContextCompat.getDrawable(this, R.drawable.ic_check)
            binding.editIcon.setText(R.string.done)
            binding.fabSave.isEnabled = false
        } else {

            binding.categories.clearFocus()
            binding.timesWatched.clearFocus()
            binding.movieReview.clearFocus()

            fadeOutAndHideAnimation(binding.editShowDetails)
            fadeInAndShowAnimation(binding.showDetails)
            updatePersonalDetailsViews()
            binding.showDetails.visibility = View.VISIBLE
            binding.editShowDetails.visibility = View.GONE

            binding.editIcon.icon = ContextCompat.getDrawable(this, R.drawable.ic_edit)
            binding.editIcon.setText(R.string.edit)
            binding.fabSave.isEnabled = true
            if (showNextEpisodePref && !isMovie && added) {
                lifecycleScope.launch {
                    updateEpisodeFragments()
                }
            }
        }
    }

    private fun updateCopyDateButtonsVisibility() {
        val startDateText = binding.startDateButton.text.toString()
        val endDateText = binding.endDateButton.text.toString()
        val defaultStartText = getString(R.string.change_start_date_2)
        val defaultEndText = getString(R.string.change_finish_date_2)

        val hasStartDate = startDateText != defaultStartText
        val hasEndDate = endDateText != defaultEndText

        if (hasStartDate && !hasEndDate) {
            binding.copyStartToEndBtn.visibility = View.VISIBLE
            binding.copyEndToStartBtn.visibility = View.GONE
            try {
                val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                dbDateFormat.isLenient = false
                val parsedDate = dbDateFormat.parse(startDateText)
                if (parsedDate != null) {
                    val formattedDate = DateFormat.getDateInstance(DateFormat.DEFAULT).format(parsedDate)
                    binding.copyStartToEndBtn.text = formattedDate
                } else {
                    binding.copyStartToEndBtn.text = startDateText
                }
            } catch (e: Exception) {
                binding.copyStartToEndBtn.text = startDateText
            }
        } else if (hasEndDate && !hasStartDate) {
            binding.copyEndToStartBtn.visibility = View.VISIBLE
            binding.copyStartToEndBtn.visibility = View.GONE
            try {
                val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                dbDateFormat.isLenient = false
                val parsedDate = dbDateFormat.parse(endDateText)
                if (parsedDate != null) {
                    val formattedDate = DateFormat.getDateInstance(DateFormat.DEFAULT).format(parsedDate)
                    binding.copyEndToStartBtn.text = formattedDate
                } else {
                    binding.copyEndToStartBtn.text = endDateText
                }
            } catch (e: Exception) {
                binding.copyEndToStartBtn.text = endDateText
            }
        } else {
            binding.copyStartToEndBtn.visibility = View.GONE
            binding.copyEndToStartBtn.visibility = View.GONE
        }
    }

    private fun updatePersonalDetailsViews() {
        databaseHelper.getMovieCursor(movieId).use { cursor ->
            if (cursor.count > 0) {
                cursor.moveToFirst()
                // Set the rating to the personal rating of the user.
                val ratingIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
                val personalRating = if (!cursor.isNull(ratingIdx)) com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayFloat(cursor.getInt(ratingIdx)) else 0f
                if (personalRating > 0) {
                    val localizedTen = String.format(Locale.getDefault(), "%d", 10)
                    binding.movieRating.text = getString(R.string.rating_format, personalRating, localizedTen)
                } else {
                    binding.movieRating.text = getString(R.string.my_rating_unknown)
                }

                var dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

                // If the database has a start date, use it, otherwise print unknown.
                val dateString = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                if (dateString != null) {
                    dbDateFormat = if (dateString.indexOf('-') == 4) {
                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { isLenient = false }
                    } else {
                        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply { isLenient = false }
                    }
                } else {
                    // Handle the null case, e.g., set a default value or log a message
                    Log.e("DetailActivity", "dateString is null")
                }

                // Start Date
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)) != ""
                ) {
                    val startDateString =
                        cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                    try {
                        val formattedStartDate = when {
                            startDateString.endsWith("-00-00") -> {
                                val year = startDateString.substring(0, 4)
                                year
                            }
                            startDateString.startsWith("00-00-") -> {
                                val year = startDateString.substring(6)
                                year
                            }
                            startDateString.endsWith("-00") -> {
                                val monthYear = startDateString.substring(0, 7)
                                SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            startDateString.startsWith("00-") -> {
                                val monthYear = startDateString.substring(3)
                                SimpleDateFormat("MM-yyyy", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            else -> {
                                dbDateFormat.parse(startDateString)?.let {
                                    DateFormat.getDateInstance(DateFormat.DEFAULT).format(it)
                                }
                            }
                        }
                        val startDateText = if (formattedStartDate != null) {
                            getString(R.string.start_date, formattedStartDate)
                        } else {
                            getString(R.string.start_date_unknown)
                        }
                        binding.movieStartDate.text = startDateText
                    } catch (e: ParseException) {
                        e.printStackTrace()
                        val formattedStartDate = when {
                            startDateString.endsWith("-00-00") -> {
                                val year = startDateString.substring(0, 4)
                                year
                            }
                            startDateString.startsWith("00-00-") -> {
                                val year = startDateString.substring(6)
                                year
                            }
                            startDateString.endsWith("-00") -> {
                                val monthYear = startDateString.substring(0, 7)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[0]}-${parts[1]}" else monthYear
                            }
                            startDateString.startsWith("00-") -> {
                                val monthYear = startDateString.substring(3)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[1]}-${parts[0]}" else monthYear
                            }
                            else -> {
                                startDateString
                            }
                        }
                        binding.movieStartDate.text = getString(R.string.start_date, formattedStartDate)
                    }
                } else {
                    binding.movieStartDate.text = getString(R.string.start_date_unknown)
                }

                // Finish Date
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE)) != ""
                ) {
                    val finishDateString =
                        cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                    try {
                        val formattedFinishDate = when {
                            finishDateString.endsWith("-00-00") -> {
                                val year = finishDateString.substring(0, 4)
                                year
                            }
                            finishDateString.startsWith("00-00-") -> {
                                val year = finishDateString.substring(6)
                                year
                            }
                            finishDateString.endsWith("-00") -> {
                                val monthYear = finishDateString.substring(0, 7)
                                SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            finishDateString.startsWith("00-") -> {
                                val monthYear = finishDateString.substring(3)
                                SimpleDateFormat("MM-yyyy", Locale.getDefault()).parse(monthYear)?.let {
                                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
                                }
                            }
                            else -> {
                                dbDateFormat.parse(finishDateString)?.let {
                                    DateFormat.getDateInstance(DateFormat.DEFAULT).format(it)
                                }
                            }
                        }
                        val finishDateText = if (formattedFinishDate != null) {
                            getString(R.string.finish_date, formattedFinishDate)
                        } else {
                            getString(R.string.finish_date_unknown)
                        }
                        binding.movieFinishDate.text = finishDateText
                    } catch (e: ParseException) {
                        e.printStackTrace()
                        val formattedFinishDate = when {
                            finishDateString.endsWith("-00-00") -> {
                                val year = finishDateString.substring(0, 4)
                                year
                            }
                            finishDateString.startsWith("00-00-") -> {
                                val year = finishDateString.substring(6)
                                year
                            }
                            finishDateString.endsWith("-00") -> {
                                val monthYear = finishDateString.substring(0, 7)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[0]}-${parts[1]}" else monthYear
                            }
                            finishDateString.startsWith("00-") -> {
                                val monthYear = finishDateString.substring(3)
                                val parts = monthYear.split("-")
                                if (parts.size == 2) "${parts[1]}-${parts[0]}" else monthYear
                            }
                            else -> {
                                finishDateString
                            }
                        }
                        binding.movieFinishDate.text = getString(R.string.finish_date, formattedFinishDate)
                    }
                } else {
                    binding.movieFinishDate.text = getString(R.string.finish_date_unknown)
                }

                // If the database has a rewatched count, use it, otherwise it is 0.
                var watched = 0
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                    && cursor.getString(
                        cursor.getColumnIndexOrThrow(
                            MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED
                        )
                    ) != ""
                ) {
                    watched =
                        cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                } else if (cursor.getInt(
                        cursor.getColumnIndexOrThrow(
                            MovieDatabaseHelper.COLUMN_CATEGORIES
                        )
                    ) == 1
                ) {
                    watched = 1
                }
                binding.movieRewatched.text = getString(R.string.times_watched, watched)
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW))) {
                    val review = cursor.getString(
                        cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW))
                    if (review.isNotEmpty()) {
                        binding.movieReviewText.text = getString(R.string.reviews, review)
                        binding.movieReviewText.visibility = View.VISIBLE
                    } else {
                        binding.movieReviewText.text = getString(R.string.no_reviews)
                        binding.movieReviewText.visibility = View.VISIBLE
                    }
                } else {
                    binding.movieReviewText.text = getString(R.string.no_reviews)
                }

                if (!isMovie) {
                    seenEpisode = databaseHelper.getSeenEpisodesCount(movieId)
                    binding.movieEpisodes.text = getString(R.string.episodes_seen, seenEpisode, totalEpisodes)
                    binding.movieEpisodesLayout.visibility = View.VISIBLE
                }

                // Make all the views visible (if the show is in the database).
                binding.personalStatsLayout.visibility = View.VISIBLE
                if (binding.movieReviewText.text.isNotEmpty() && binding.movieReviewText.text != getString(R.string.no_reviews)) {
                    binding.movieReviewCard.visibility = View.VISIBLE
                }

                // Show category in poster
                val categoryNumber = cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_CATEGORIES))

                val categoryText = when (categoryNumber) {
                    MovieDatabaseHelper.CATEGORY_WATCHING -> getString(R.string.watching)
                    MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH -> getString(R.string.plan_to_watch)
                    MovieDatabaseHelper.CATEGORY_WATCHED -> getString(R.string.watched)
                    MovieDatabaseHelper.CATEGORY_ON_HOLD -> getString(R.string.on_hold)
                    MovieDatabaseHelper.CATEGORY_DROPPED -> getString(R.string.dropped)
                    else -> null
                }

                if (categoryText != null) {
                    binding.syncProviderChip.text = categoryText.uppercase(java.util.Locale.getDefault())
                    binding.syncProviderChip.maxLines = 1
                } else {
                    binding.syncProviderChip.text = ""
                }
            } else {
                val currentDate = java.util.Date()
                val calendar = java.util.Calendar.getInstance()
                calendar.time = currentDate
                calendar.add(java.util.Calendar.MONTH, -6)
                val sixMonthsAgo = calendar.time
                
                var releaseDateStr = if (isMovie) jMovieObject.optString("release_date") else jMovieObject.optString("first_air_date")
                
                if (releaseDateStr.isEmpty()) {
                    releaseDateStr = if (isMovie) movieDataObject.optString("release_date") else movieDataObject.optString("first_air_date")
                }
                
                if (releaseDateStr.isNotEmpty()) {
                    try {
                        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                        val releaseDate = sdf.parse(releaseDateStr)
                        if (releaseDate != null) {
                            if (releaseDate.after(currentDate)) {
                                binding.syncProviderChip.text = getString(R.string.upcoming).uppercase(java.util.Locale.getDefault())
                            } else if (releaseDate.after(sixMonthsAgo)) {
                                binding.syncProviderChip.text = getString(R.string.chip_new).uppercase(java.util.Locale.getDefault())
                            } else {
                                binding.syncProviderChip.text = getString(R.string.chip_released).uppercase(java.util.Locale.getDefault())
                            }
                            binding.syncProviderChip.maxLines = 1
                        }
                    } catch (e: Exception) {
                        binding.syncProviderChip.text = getString(R.string.chip_new).uppercase(java.util.Locale.getDefault())
                        binding.syncProviderChip.maxLines = 1
                    }
                } else {
                    binding.syncProviderChip.text = getString(R.string.chip_new).uppercase(java.util.Locale.getDefault())
                    binding.syncProviderChip.maxLines = 1
                }
            }
        }
    }

    private fun getEpisodesForSeasonFromTmdbDatabase(showId: Int, seasonNumber: Int): List<Int> {
        val dbHelper = TmdbDetailsDatabaseHelper(context)
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            TmdbDetailsDatabaseHelper.TABLE_TMDB_DETAILS,
            arrayOf(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB),
            "${TmdbDetailsDatabaseHelper.COL_TMDB_ID} = ?",
            arrayOf(showId.toString()),
            null, null, null
        )
        val episodes = if (cursor.moveToFirst()) {
            parseEpisodesForSeasonTmdb(cursor.getString(cursor.getColumnIndexOrThrow(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB)), seasonNumber)
        } else {
            emptyList()
        }
        cursor.close()
        db.close()
        return episodes
    }

    private fun getAllWatchedEpisodesFromDb(showTraktId: Int): Map<Int, List<Int>> {
        val dbHelper = MovieDatabaseHelper(context)
        return try {
            val db = dbHelper.readableDatabase
            val cursor = db.query(
                MovieDatabaseHelper.TABLE_EPISODES,
                arrayOf(MovieDatabaseHelper.COLUMN_SEASON_NUMBER, MovieDatabaseHelper.COLUMN_EPISODE_NUMBER),
                "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ?",
                arrayOf(showTraktId.toString()),
                null, null, null
            )

            val watchedEpisodes = mutableMapOf<Int, MutableList<Int>>()
            cursor.use { c ->
                if (c.moveToFirst()) {
                    do {
                        val seasonNumber = c.getInt(c.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_SEASON_NUMBER))
                        val episodeNumber = c.getInt(c.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER))
                        watchedEpisodes.getOrPut(seasonNumber) { mutableListOf() }.add(episodeNumber)
                    } while (c.moveToNext())
                }
            }
            watchedEpisodes
        } catch (e: Exception) {
            Log.e("ShowBaseAdapter", "Error getting all watched episodes from db", e)
            emptyMap()
        }
    }

    private fun getWatchedEpisodesFromDb(showTraktId: Int, seasonNumber: Int): List<Int> {
        val dbHelper = MovieDatabaseHelper(context)
        return try {
            val db = dbHelper.readableDatabase
            val cursor = db.query(
                MovieDatabaseHelper.TABLE_EPISODES,
                arrayOf(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER),
                "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ? AND ${MovieDatabaseHelper.COLUMN_SEASON_NUMBER} = ?",
                arrayOf(showTraktId.toString(), seasonNumber.toString()),
                null, null, null
            )

            val watchedEpisodes = mutableListOf<Int>()
            cursor.use { c ->
                if (c.moveToFirst()) {
                    do {
                        val episodeNumber = c.getInt(c.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER))
                        watchedEpisodes.add(episodeNumber)
                    } while (c.moveToNext())
                }
            }
            watchedEpisodes
        } catch (e: Exception) {
            Log.e("ShowBaseAdapter", "Error getting watched episodes from db", e)
            emptyList()
        }
    }

    private fun getWatchedEpisodesCount(showTraktId: Int): Int {
        val dbHelper = MovieDatabaseHelper(context)
        return try {
            val db = dbHelper.readableDatabase
            val cursor = db.query(
                MovieDatabaseHelper.TABLE_EPISODES,
                arrayOf(MovieDatabaseHelper.COLUMN_EPISODE_NUMBER),
                "${MovieDatabaseHelper.COLUMN_MOVIES_ID} = ?",
                arrayOf(showTraktId.toString()),
                null, null, null
            )

            val watchedEpisodesCount = cursor.count
            cursor.close()
            watchedEpisodesCount
        } catch (e: Exception) {
            Log.e("ShowBaseAdapter", "Error getting watched episodes count from db", e)
            0
        }
    }

    private fun getSeasonsFromTmdbDatabase(showId: Int): List<Int> {
        val dbHelper = TmdbDetailsDatabaseHelper(context)
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            TmdbDetailsDatabaseHelper.TABLE_TMDB_DETAILS,
            arrayOf(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB),
            "${TmdbDetailsDatabaseHelper.COL_TMDB_ID} = ?",
            arrayOf(showId.toString()),
            null, null, null
        )
        val seasons = if (cursor.moveToFirst()) {
            parseSeasonsTmdb(cursor.getString(cursor.getColumnIndexOrThrow(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB)))
        } else {
            emptyList()
        }
        cursor.close()
        db.close()
        return seasons
    }

    private fun getSeasonsStringFromTmdbDatabase(showId: Int): String {
        val dbHelper = TmdbDetailsDatabaseHelper(context)
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            TmdbDetailsDatabaseHelper.TABLE_TMDB_DETAILS,
            arrayOf(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB),
            "${TmdbDetailsDatabaseHelper.COL_TMDB_ID} = ?",
            arrayOf(showId.toString()),
            null, null, null
        )
        val seasonsString = if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB)) ?: "" else ""
        cursor.close()
        db.close()
        return seasonsString
    }

    private fun getTotalEpisodesFromTmdb(context: Context, movieId: Int): Int {
        val tmdbDbHelper = TmdbDetailsDatabaseHelper(context)
        val tmdbDb = tmdbDbHelper.readableDatabase

        val cursor = tmdbDb.query(
            TmdbDetailsDatabaseHelper.TABLE_TMDB_DETAILS,
            arrayOf(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB),
            "${TmdbDetailsDatabaseHelper.COL_TMDB_ID} = ?",
            arrayOf(movieId.toString()),
            null, null, null
        )

        var totalEpisodes = 0
        if (cursor.moveToFirst()) {
            val seasonsEpisodeString = cursor.getString(
                cursor.getColumnIndexOrThrow(TmdbDetailsDatabaseHelper.SEASONS_EPISODE_SHOW_TMDB)
            )

            if (!seasonsEpisodeString.isNullOrEmpty()) {
                val regex = Regex("""\d+\{(\d+(,\d+)*)\}""")
                totalEpisodes = regex.findAll(seasonsEpisodeString).sumOf { matchResult ->
                    matchResult.groupValues[1].split(",").size
                }
            }
        }

        cursor.close()
        tmdbDb.close()
        return totalEpisodes
    }

    private fun parseEpisodesForSeasonTmdb(seasonsString: String, seasonNumber: Int): List<Int> {
        val regex = Regex("""$seasonNumber\{(\d+(,\d+)*)\}""")
        val matchResult = regex.find(seasonsString) ?: return emptyList()
        return matchResult.groupValues[1].split(",").map { it.toInt() }
    }

    private fun parseSeasonsTmdb(seasonsString: String): List<Int> {
        val regex = Regex("""(\d+)\{.*?\}""")
        return regex.findAll(seasonsString).map { it.groupValues[1].toInt() }.toList()
    }

    private fun initializeTags() {
        lifecycleScope.launch(Dispatchers.IO) {
            databaseHelper.initializePredefinedTags()
        }
    }

    private fun updateTagsView() {
        lifecycleScope.launch(Dispatchers.IO) {
            val tags = databaseHelper.getTagsForMovie(movieId, isMovie)
            withContext(Dispatchers.Main) {
                // Remove existing dynamic tag views
                val viewsToRemove = mutableListOf<View>()
                for (i in 0 until binding.tagsLayout.childCount) {
                    val child = binding.tagsLayout.getChildAt(i)
                    if (child.tag == "dynamic_tag") {
                        viewsToRemove.add(child)
                    }
                }
                for (view in viewsToRemove) {
                    binding.tagsLayout.removeView(view)
                }

                tags.forEach { tag ->
                    val chip = layoutInflater.inflate(R.layout.chip_choice_item, binding.tagsLayout, false) as com.google.android.material.chip.Chip

                    chip.text = tag.name
                    chip.tag = "dynamic_tag"

                    chip.setOnClickListener {
                        val intent = Intent(this@DetailActivity, TaggedListActivity::class.java)
                        intent.putExtra("tag_id", tag.id)
                        intent.putExtra("tag_name", tag.name)
                        startActivity(intent)
                    }

                    binding.tagsLayout.addView(chip)
                }
            }
        }
    }

    private fun updateEditTagsView() {
        lifecycleScope.launch(Dispatchers.IO) {
            val allTags = databaseHelper.getAllTags()
            val movieTags = databaseHelper.getTagsForMovie(movieId, isMovie)
            val movieTagIds = movieTags.map { it.id }.toSet()

            withContext(Dispatchers.Main) {
                binding.editTagsChipGroup.removeAllViews()
                for (tag in allTags) {
                    val chip = Chip(this@DetailActivity)
                    chip.text = tag.name
                    chip.isCheckable = true
                    chip.isChecked = movieTagIds.contains(tag.id)
                    chip.setOnCheckedChangeListener { _, isChecked ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            if (isChecked) {
                                databaseHelper.addMovieTag(movieId, tag.id, isMovie)
                            } else {
                                databaseHelper.removeMovieTag(movieId, tag.id, isMovie)
                            }
                            updateTagsView()
                        }
                    }
                    binding.editTagsChipGroup.addView(chip)
                }
            }
        }
    }

    private fun updateEditShowDetails(initialStepSize: Float) {
        var currentStepSize = initialStepSize
        database = databaseHelper.writableDatabase
        databaseHelper.getMovieCursor(movieId).use { cursor ->
            if (cursor.count > 0) {
                cursor.moveToFirst()
                when (cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_CATEGORIES))) {
                    MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH -> binding.categories.setText(
                        binding.categories.adapter.getItem(1).toString(), false
                    )
                    MovieDatabaseHelper.CATEGORY_WATCHED -> binding.categories.setText(
                        binding.categories.adapter.getItem(2).toString(), false
                    )
                    MovieDatabaseHelper.CATEGORY_ON_HOLD -> binding.categories.setText(
                        binding.categories.adapter.getItem(3).toString(), false
                    )
                    MovieDatabaseHelper.CATEGORY_DROPPED -> binding.categories.setText(
                        binding.categories.adapter.getItem(4).toString(), false
                    )
                    else -> binding.categories.setText(
                        binding.categories.adapter.getItem(0).toString(), false
                    )
                }
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)) != ""
                ) {
                    val startDateString = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE))
                    if (startDateString.startsWith("00-")) {
                        val parts = startDateString.split("-")
                        val month = parts[1]
                        val year = parts[2]
                        binding.startDateButton.text = getString(R.string.month_year_format1, month, year)
                    } else {
                        try {
                            binding.startDateButton.text = startDateString
                        } catch (e: ParseException) {
                            e.printStackTrace()
                        }
                    }
                } else {
                    binding.startDateButton.setText(R.string.change_start_date_2)
                }
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE)) != ""
                ) {
                    val finishDateString = cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE))
                    if (finishDateString.startsWith("00-")) {
                        val parts = finishDateString.split("-")
                        val month = parts[1]
                        val year = parts[2]
                        binding.endDateButton.text = getString(R.string.month_year_format1, month, year)
                    } else {
                        try {
                            binding.endDateButton.text = finishDateString
                        } catch (e: ParseException) {
                            e.printStackTrace()
                        }
                    }
                } else {
                    binding.endDateButton.setText(R.string.change_finish_date_2)
                }
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED))
                    && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED)) != "") {
                    binding.timesWatched.setText(cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_REWATCHED)))
                } else {
                    if (cursor.getInt(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_CATEGORIES)) == 1) {
                        binding.timesWatched.setText("1")
                    } else {
                        binding.timesWatched.setText("0")
                    }
                }
                val ratingColIdx = cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_PERSONAL_RATING)
                if (!cursor.isNull(ratingColIdx) && cursor.getString(ratingColIdx) != "") {
                    val storedInt = cursor.getInt(ratingColIdx)
                    val rating = com.wirelessalien.android.moviedb.helper.RatingStorage.toDisplayFloat(storedInt).coerceIn(0f, 10f)
                    if (storedInt % 10 != 0 && currentStepSize >= 1.0f) {
                        currentStepSize = 0.1f
                        preferences.edit().putFloat("rating_step_size", currentStepSize).apply()
                        binding.showRating.stepSize = currentStepSize
                    }
                    binding.showRating.value = rating
                }
                if (!cursor.isNull(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW)) && cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW)) != "") {
                    binding.movieReview.setText(cursor.getString(cursor.getColumnIndexOrThrow(MovieDatabaseHelper.COLUMN_MOVIE_REVIEW)))
                }
            }
        }
        val watchedEpisode = databaseHelper.getSeenEpisodesCount(movieId)

        binding.movieEpisodes.text = getString(R.string.episodes_seen, watchedEpisode, totalEpisodes)
        updateCopyDateButtonsVisibility()
        databaseUpdate()
    }

    fun showDateSelectionDialog(view: View) {
        val context = view.context
        val dialog = BottomSheetDialog(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = DialogDateFormatBinding.inflate(inflater)
        dialog.setContentView(dialogView.root)

        val isStartDate = view.tag == "start_date"
        val dateColumn = if (isStartDate) {
            MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE
        } else {
            MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE
        }
        val movieFlag = if (isMovie) 1 else 0
        val hasSavedDate = databaseHelper.readableDatabase.query(
            MovieDatabaseHelper.TABLE_MOVIES,
            arrayOf(dateColumn),
            "${MovieDatabaseHelper.COLUMN_MOVIES_ID}=? AND ${MovieDatabaseHelper.COLUMN_MOVIE}=?",
            arrayOf(movieId.toString(), movieFlag.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val colIndex = cursor.getColumnIndexOrThrow(dateColumn)
                !cursor.isNull(colIndex) && cursor.getString(colIndex).isNotBlank()
            } else {
                false
            }
        }
        dialogView.btnClearDate.visibility = if (hasSavedDate) View.VISIBLE else View.GONE

        dialogView.btnClearDate.setOnClickListener {
            database = databaseHelper.writableDatabase
            databaseHelper.onCreate(database)

            val movieValues = ContentValues()
            if (isStartDate) {
                movieValues.putNull(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE)
                startDate = null
                binding.startDateButton.setText(R.string.change_start_date_2)
                binding.movieStartDate.setText(R.string.start_date_unknown)
            } else {
                movieValues.putNull(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE)
                finishDate = null
                binding.endDateButton.setText(R.string.change_finish_date_2)
                binding.movieFinishDate.setText(R.string.finish_date_unknown)
            }
            val movieFlag = if (isMovie) 1 else 0
            database.update(
                MovieDatabaseHelper.TABLE_MOVIES,
                movieValues,
                "${MovieDatabaseHelper.COLUMN_MOVIES_ID}=? AND ${MovieDatabaseHelper.COLUMN_MOVIE}=?",
                arrayOf(movieId.toString(), movieFlag.toString())
            )
            updateCopyDateButtonsVisibility()
            databaseUpdate()
            dialog.dismiss()
        }

        dialog.show()

        dialogView.btnCurrentDate.setOnClickListener {
            database = databaseHelper.writableDatabase
            databaseHelper.onCreate(database)

            val currentDate = android.icu.text.SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                .format(android.icu.util.Calendar.getInstance().time)

            val movieValues = ContentValues()
            if (view.tag == "start_date") {
                movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, currentDate)
                binding.startDateButton.text = currentDate
                binding.movieStartDate.text = getString(R.string.start_date, currentDate)
            } else {
                movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, currentDate)
                binding.endDateButton.text = currentDate
                binding.movieFinishDate.text = getString(R.string.finish_date, currentDate)
            }
            database.update(MovieDatabaseHelper.TABLE_MOVIES, movieValues, "${MovieDatabaseHelper.COLUMN_MOVIES_ID}=$movieId", null)
            updateCopyDateButtonsVisibility()
            dialog.dismiss()
        }

        dialogView.btnFullDate.setOnClickListener {
            selectDate(view)
            dialog.dismiss()
        }

        dialogView.btnYear.setOnClickListener {
            showYearMonthPickerDialog(context) { selectedYear, selectedMonth ->
                val dateText = if (selectedMonth == null) {
                    "$selectedYear-00-00"
                } else {
                    String.format(Locale.ENGLISH, "%d-%02d-00", selectedYear, selectedMonth)
                }

                val movieValues = ContentValues()
                database = databaseHelper.writableDatabase
                databaseHelper.onCreate(database)

                if (view.tag == "start_date") {
                    movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, dateText)
                } else {
                    movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, dateText)
                }
                database.update(MovieDatabaseHelper.TABLE_MOVIES, movieValues, "${MovieDatabaseHelper.COLUMN_MOVIES_ID}=$movieId", null)
                val currentStepSize = preferences.getFloat("rating_step_size", 0.1f)
                updateEditShowDetails(currentStepSize)
                dialog.dismiss()
            }
        }
    }

//    private fun formatDateString(dateString: String): String {
//        return when {
//            dateString.startsWith("00-00-") -> {
//                val year = dateString.substring(6)
//                year
//            }
//            dateString.startsWith("00-") -> {
//                val monthYear = dateString.substring(3)
//                SimpleDateFormat("MM-yyyy", Locale.getDefault()).parse(monthYear)?.let {
//                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it)
//                } ?: dateString
//            }
//            else -> {
//                val dbDateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
//                dbDateFormat.parse(dateString)?.let {
//                    DateFormat.getDateInstance(DateFormat.DEFAULT).format(it)
//                } ?: dateString
//            }
//        }
//    }

    private fun showYearMonthPickerDialog(context: Context, onYearMonthSelected: (Int, Int?) -> Unit) {
        val binding = DialogYearMonthPickerBinding.inflate(LayoutInflater.from(context))
        val dialogView = binding.root

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        binding.yearPicker.minValue = 1900
        binding.yearPicker.maxValue = currentYear
        binding.yearPicker.value = currentYear

        val months = DateFormatSymbols.getInstance(Locale.getDefault()).months
        binding.monthPicker.minValue = 0
        binding.monthPicker.maxValue = months.size - 1
        binding.monthPicker.displayedValues = months
        binding.monthPicker.value = Calendar.getInstance().get(Calendar.MONTH)

        binding.disableMonthPicker.setOnCheckedChangeListener { _, isChecked ->
            binding.monthPicker.isEnabled = !isChecked
            binding.monthPicker.visibility = if (isChecked) View.GONE else View.VISIBLE
            binding.monthTitle.visibility = if (isChecked) View.GONE else View.VISIBLE
            binding.monthLayout.visibility = if (isChecked) View.GONE else View.VISIBLE
        }

        MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.select_year_and_month))
            .setView(dialogView)
            .setPositiveButton(context.getString(R.string.ok)) { _, _ ->
                val selectedYear = binding.yearPicker.value
                val selectedMonth = if (binding.disableMonthPicker.isChecked) null else binding.monthPicker.value + 1
                onYearMonthSelected(selectedYear, selectedMonth)
            }
            .setNegativeButton(context.getString(R.string.cancel), null)
            .show()
    }

    fun selectDate(view: View) {
        val builder = MaterialDatePicker.Builder.datePicker()
        builder.setTitleText(getString(R.string.select_a_date))
        val datePicker = builder.build()
        datePicker.show(supportFragmentManager, datePicker.toString())
        datePicker.addOnPositiveButtonClickListener { selection: Long? ->
            // Get the date from the MaterialDatePicker.
            val calendar = Calendar.getInstance()
            calendar.timeZone = TimeZone.getTimeZone("UTC")
            calendar.timeInMillis = selection!!
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            val dateFormat = sdf.format(calendar.time)

            // Save the date to the database and update the view
            val movieValues = ContentValues()
            if (view.tag == "start_date") {
                movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_START_DATE, dateFormat)
                binding.startDateButton.text = dateFormat

                // Convert the date to DateFormat.DEFAULT
                val dateFormatDefault = DateFormat.getDateInstance(DateFormat.DEFAULT)
                val formattedDate = dateFormatDefault.format(calendar.time)
                binding.movieStartDate.text = getString(R.string.start_date, formattedDate)
                startDate = calendar.time
            } else {
                movieValues.put(MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE, dateFormat)
                binding.endDateButton.text = dateFormat

                // Convert the date to DateFormat.DEFAULT
                val dateFormatDefault = DateFormat.getDateInstance(DateFormat.DEFAULT)
                val formattedDate = dateFormatDefault.format(calendar.time)
                binding.movieFinishDate.text = getString(R.string.finish_date, formattedDate)
                finishDate = calendar.time
            }
            database = databaseHelper.writableDatabase
            databaseHelper.onCreate(database)
            database.update(
                MovieDatabaseHelper.TABLE_MOVIES,
                movieValues,
                MovieDatabaseHelper.COLUMN_MOVIES_ID + "=" + movieId,
                null
            )
            updateCopyDateButtonsVisibility()
        }
    }

    private fun fadeOutAndHideAnimation(view: View) {
        val fadeOut: Animation = AlphaAnimation(1f, 0f)
        fadeOut.interpolator = AccelerateInterpolator()
        fadeOut.duration = 300
        view.startAnimation(fadeOut)
    }

    private fun fadeInAndShowAnimation(view: View) {
        val fadeIn: Animation = AlphaAnimation(0f, 1f)
        fadeIn.interpolator = AccelerateInterpolator()
        fadeIn.duration = 300
        fadeIn.setAnimationListener(object : Animation.AnimationListener {
            override fun onAnimationEnd(animation: Animation) {
                view.visibility = View.VISIBLE
            }

            override fun onAnimationRepeat(animation: Animation) {}
            override fun onAnimationStart(animation: Animation) {}
        })
        view.startAnimation(fadeIn)
    }

    private fun hideEmptyRecyclerView(recyclerView: RecyclerView, titleView: View) {
        if (recyclerView.adapter!!.itemCount == 0) {
            recyclerView.visibility = View.GONE
            titleView.visibility = View.GONE
        }
    }

    // Load the list of actors.
    private suspend fun fetchCastList() {
        val response = withContext(Dispatchers.IO) {
            var response: String? = null
            try {
                val apiUrl: URL = if (isMovie) {
                    URL("https://api.themoviedb.org/3/movie/$movieId/credits" + getLanguageParameter2(applicationContext))
                } else {
                    URL("https://api.themoviedb.org/3/tv/$movieId/aggregate_credits" + getLanguageParameter2(applicationContext))
                }
                val client = com.wirelessalien.android.moviedb.NetworkClient.client
                val request = Request.Builder()
                    .url(apiUrl)
                    .get()
                    .addHeader("Content-Type", "application/json;charset=utf-8")
                    .addHeader("Authorization", "Bearer $apiReadAccessToken")
                    .build()
                client.newCall(request).execute().use { res ->
                    if (res.body != null) {
                        response = res.body.string()
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
            response
        }

        if (!response.isNullOrEmpty()) {
            onCastPostExecute(response)
        }
    }

    private fun onCastPostExecute(response: String?) {
        if (!response.isNullOrEmpty()) {
            try {
                val reader = JSONObject(response)

                // Handle cast
                if (reader.getJSONArray("cast").length() <= 0) {
                    binding.castTitle.visibility = View.GONE
                    binding.castRecyclerView.visibility = View.GONE
                } else {
                    val castArray = reader.getJSONArray("cast")
                    castArrayList.clear()
                    for (i in 0 until castArray.length()) {
                        val castData = castArray.getJSONObject(i)

                        // For TV shows (aggregate credits), we need to get the character from the first role
                        if (!isMovie) {
                            val roles = castData.getJSONArray("roles")
                            if (roles.length() > 0) {
                                val firstRole = roles.getJSONObject(0)
                                castData.put("character", firstRole.getString("character"))
                            }
                        }

                        castArrayList.add(castData)
                    }
                    castAdapter = CastBaseAdapter(castArrayList, applicationContext)
                    binding.castRecyclerView.adapter = castAdapter
                }

                // Handle crew
                if (reader.getJSONArray("crew").length() <= 0) {
                    binding.crewTitle.visibility = View.GONE
                    binding.crewRecyclerView.visibility = View.GONE
                } else {
                    val crewArray = reader.getJSONArray("crew")
                    crewArrayList.clear()
                    for (i in 0 until crewArray.length()) {
                        val crewData = crewArray.getJSONObject(i)

                        // For TV shows (aggregate credits), we need to get the job from the first job entry
                        if (!isMovie) {
                            val jobs = crewData.getJSONArray("jobs")
                            if (jobs.length() > 0) {
                                val firstJob = jobs.getJSONObject(0)
                                crewData.put("job", firstJob.getString("job"))
                            }
                        }

                        crewData.put("character", crewData.getString("job"))
                        crewArrayList.add(crewData)
                    }

                    // Sort the crewArrayList to show "director" first, then "producer", then others
                    crewArrayList.sortWith(compareBy(
                        { it.getString("job") != "Director" },
                        { it.getString("job") != "Producer" }
                    ))

                    crewAdapter = CastBaseAdapter(crewArrayList, applicationContext)
                    binding.crewRecyclerView.adapter = crewAdapter
                }
                mCastAndCrewLoaded = true
            } catch (je: JSONException) {
                je.printStackTrace()
            }
        }
        hideEmptyRecyclerView(binding.castRecyclerView, binding.castTitle)
        hideEmptyRecyclerView(binding.crewRecyclerView, binding.crewTitle)
    }

    private fun fetchWatchProviders() {
        val movie = if (isMovie) "movie" else "tv"
        val url = "https://api.themoviedb.org/3/$movie/$movieId/watch/providers"

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val client = com.wirelessalien.android.moviedb.NetworkClient.client
                val request = Request.Builder()
                    .url(url)
                    .addHeader("accept", "application/json")
                    .addHeader("Authorization", "Bearer $apiReadAccessToken")
                    .build()

                client.newCall(request).execute().use { response ->
                    val jsonResponse = response.body.string()
                    if (jsonResponse != null) {
                        val jsonObject = JSONObject(jsonResponse)
                        val results = jsonObject.optJSONObject("results")

                        // Get current locale country code
                        val countryCode = Locale.getDefault().country

                        val countryData = results?.optJSONObject(countryCode)

                        withContext(Dispatchers.Main) {
                            if (countryData != null) {
                                displayWatchProviders(countryData)
                            } else {
                                binding.watchProvidersRL.visibility = View.GONE
                                binding.watchProvidersRv.visibility = View.GONE
                                binding.justwatchCard.visibility = View.GONE
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.watchProvidersRL.visibility = View.GONE
                    binding.watchProvidersRv.visibility = View.GONE
                    binding.justwatchCard.visibility = View.GONE
                }
            }
        }
    }

    private fun displayWatchProviders(countryData: JSONObject) {
        binding.watchProvidersRv.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            setHasFixedSize(true)
        }

        val adapter = WatchProviderAdapter(this) { _ ->
            val typeCheck = if (isMovie) "movie" else "tv"
            val url = "https://www.themoviedb.org/$typeCheck/$movieId/watch?locale=${Locale.getDefault().country}"
            launchUrl(context, url)
        }
        binding.watchProvidersRv.adapter = adapter

        val providerMap = mutableMapOf<String, MutableSet<String>>()
        val types = arrayOf("flatrate" to "Stream", "rent" to "Rent", "buy" to "Buy")

        for ((type, label) in types) {
            val providerArray = countryData.optJSONArray(type)
            if (providerArray != null && providerArray.length() > 0) {
                for (i in 0 until providerArray.length()) {
                    val provider = providerArray.getJSONObject(i)
                    val providerName = provider.optString("provider_name")
                    val logoPath = provider.optString("logo_path")

                    if (logoPath.isNotEmpty()) {
                        providerMap.getOrPut(providerName) { mutableSetOf() }.add(label)
                    }
                }
            }
        }

        val providers = providerMap.map { (providerName, types) ->
            val provider = countryData.optJSONArray("flatrate")?.let { array ->
                (0 until array.length())
                    .map { array.getJSONObject(it) }
                    .find { it.optString("provider_name") == providerName }
            } ?: countryData.optJSONArray("rent")?.let { array ->
                (0 until array.length())
                    .map { array.getJSONObject(it) }
                    .find { it.optString("provider_name") == providerName }
            } ?: countryData.optJSONArray("buy")?.let { array ->
                (0 until array.length())
                    .map { array.getJSONObject(it) }
                    .find { it.optString("provider_name") == providerName }
            }

            WatchProviderAdapter.ProviderItem(
                logoPath = provider?.optString("logo_path") ?: "",
                name = providerName,
                type = types.joinToString(", ")
            )
        }

        mVideosLoaded = true

        if (providers.isNotEmpty()) {
            adapter.updateProviders(providers)
            binding.watchProvidersRL.visibility = View.VISIBLE
            binding.watchProvidersRv.visibility = View.VISIBLE
            binding.justwatchIv.visibility = View.VISIBLE
            binding.justwatchCard.visibility = View.VISIBLE
        } else {
            binding.watchProvidersRL.visibility = View.GONE
            binding.watchProvidersRv.visibility = View.GONE
            binding.justwatchIv.visibility = View.GONE
        }
    }

    private fun startSimilarMovieList() {
        lifecycleScope.launch {
            val response = fetchSimilarMovies()
            onPostExecuteSimilarMovies(response)
        }
    }

    private suspend fun fetchSimilarMovies(): String? = withContext(Dispatchers.IO) {
        var response: String? = null
        val movie = if (isMovie) SectionsPagerAdapter.MOVIE else SectionsPagerAdapter.TV
        val url = "https://api.themoviedb.org/3/$movie/$movieId/recommendations" + getLanguageParameter2(applicationContext) + getAdultContentParameter(applicationContext)
        val client = com.wirelessalien.android.moviedb.NetworkClient.client
        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("Content-Type", "application/json;charset=utf-8")
            .addHeader("Authorization", "Bearer $apiReadAccessToken")
            .build()
        try {
            client.newCall(request).execute().use { res ->
                if (res.body != null) {
                    response = res.body.string()
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
        response
    }

    private fun onPostExecuteSimilarMovies(response: String?) {
        if (!response.isNullOrEmpty()) {
            try {
                val reader = JSONObject(response)
                val similarMovieArray = reader.getJSONArray("results")
                similarMovieArrayList.clear()
                for (i in 0 until similarMovieArray.length()) {
                    val movieData = similarMovieArray.getJSONObject(i)
                    similarMovieArrayList.add(movieData)
                }
                similarMovieAdapter = SimilarMovieBaseAdapter(
                    similarMovieArrayList, applicationContext
                )
                binding.movieRecyclerView.adapter = similarMovieAdapter
                mSimilarMoviesLoaded = false
            } catch (je: JSONException) {
                je.printStackTrace()
            }
        }
        hideEmptyRecyclerView(binding.movieRecyclerView, binding.similarMovieTitle)
    }

    // Load the movie details.
    private fun fetchMovieDetails(url: String): JSONObject {
        val client = com.wirelessalien.android.moviedb.NetworkClient.client
        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("accept", "application/json")
            .addHeader("Authorization", "Bearer $apiReadAccessToken")
            .build()
        client.newCall(request).execute().use { response ->
            val responseBody = response.body.string()
            return JSONObject(responseBody)
        }
    }

    private fun onPostExecute(movieData: JSONObject?) {
        if (movieData != null) {
            try {
                setMovieData(movieData)
                showTrailer(movieData)
                showKeywords(movieData)
                showExternalIds(movieData)
                showReview(movieData)
                if (movieData.has("number_of_seasons")) {
                    numSeason = movieData.getInt("number_of_seasons")
                }
                if (movieData.has("number_of_episodes")) {
                    totalEpisodes = movieData.getInt("number_of_episodes")
                    saveTotalEpisodes(totalEpisodes!!)
                }
                if (movieData.has("seasons")) {
                    seasons = movieData.getJSONArray("seasons")
                }
                if (movieData.has("belongs_to_collection") && !movieData.isNull("belongs_to_collection")) {
                    val collectionObject = movieData.getJSONObject("belongs_to_collection")
                    binding.collectionLayout.visibility = View.VISIBLE
                    binding.collectionName.text = collectionObject.getString("name")
                    Picasso.get().load("https://image.tmdb.org/t/p/w500" + collectionObject.getString("poster_path")).into(binding.collectionPoster)
                    binding.collectionDetailsButton.setOnClickListener {
                        val collectionId = collectionObject.getInt("id")
                        val bottomSheet = com.wirelessalien.android.moviedb.fragment.CollectionBottomSheetFragment.newInstance(collectionId)
                        bottomSheet.show(supportFragmentManager, com.wirelessalien.android.moviedb.fragment.CollectionBottomSheetFragment.TAG)
                    }
                }
                if (movieData.has("last_episode_to_air")) {
                    lastEpisode = movieData.optJSONObject("last_episode_to_air")
                }
                if (movieData.has("next_episode_to_air")) {
                    nextEpisode = movieData.optJSONObject("next_episode_to_air")
                }
                if (isMovie) {
                    val releaseDatesObject = movieData.getJSONObject("release_dates")
                    val resultsArray = releaseDatesObject.getJSONArray("results")
                    var defaultResult: JSONObject? = null
                    for (i in 0 until resultsArray.length()) {
                        val result = resultsArray.getJSONObject(i)
                        val isoCountry = result.getString("iso_3166_1")
                        if (isoCountry == Locale.getDefault().country) {
                            processReleaseDates(result)
                            return
                        }
                        if (isoCountry == "US") {
                            defaultResult = result
                        }
                    }
                    defaultResult?.let { processReleaseDates(it) }
                } else {
                    val contentRatingsObject = movieData.getJSONObject("content_ratings")
                    val contentRrArray = contentRatingsObject.getJSONArray("results")
                    var isLocaleRatingFound = false
                    var usRating: String? = null
                    for (i in 0 until contentRrArray.length()) {
                        val result = contentRrArray.getJSONObject(i)
                        val isoCountry = result.getString("iso_3166_1")
                        val rating = result.getString("rating")
                        if (isoCountry.equals(Locale.getDefault().country, ignoreCase = true)) {
                            binding.certification.text = getString(R.string.certification_with_country, rating, isoCountry)
                            isLocaleRatingFound = true
                            break
                        }
                        if (isoCountry.equals("US", ignoreCase = true)) {
                            usRating = rating
                        }
                    }
                    if (!isLocaleRatingFound && usRating != null) {
                        binding.certification.text = "$usRating (US)"
                    }
                }
                mMovieDetailsLoaded = true
            } catch (e: JSONException) {
                e.printStackTrace()
            }
        }
    }

    private fun showExternalIds(movieData: JSONObject) {
        try {
            val externalIdsObject = movieData.getJSONObject("external_ids")
            imdbId = externalIdsObject.getString("imdb_id")

            val hiddenChips = preferences.getStringSet("hidden_chips", emptySet()) ?: emptySet()
            if (isMovie && !imdbId.isNullOrEmpty() && imdbId != "null" && !hiddenChips.contains("boxOfficeChip")) {
                binding.boxOfficeChip.visibility = View.VISIBLE
                binding.boxOfficeChip.setOnClickListener {
                    val boxOfficeUrl = "https://www.boxofficemojo.com/title/$imdbId"
                    launchUrl(context, boxOfficeUrl)
                }
            } else {
                binding.boxOfficeChip.visibility = View.GONE
            }

            if (hiddenChips.contains("imdbRatingChip")) {
                binding.imdbRatingChip.visibility = View.GONE
            }
            if (hiddenChips.contains("rottenTomatoesRatingChip")) {
                binding.rottenTomatoesRatingChip.visibility = View.GONE
            }
            if (hiddenChips.contains("metacriticRatingChip")) {
                binding.metacriticRatingChip.visibility = View.GONE
            }

            binding.imdbRatingChip.setOnClickListener {

                val url: String = if (imdbId == "null" || imdbId.isNullOrEmpty()) {
                    "https://www.imdb.com/find/?q=$movieTitle $movieYear"
                } else {
                    "https://www.imdb.com/title/$imdbId"
                }
                launchUrl(context, url)
            }

            mMovieDetailsLoaded = true
        } catch (e: JSONException) {
            e.printStackTrace()
        }
    }

    private fun showReview(movieData: JSONObject) {
        try {
            val reviewsObject = movieData.getJSONObject("reviews")
            val resultsArray = reviewsObject.getJSONArray("results")

            // Extract the first three reviews
            val reviewList = mutableListOf<JSONObject>()
            for (i in 0 until minOf(3, resultsArray.length())) {
                reviewList.add(resultsArray.getJSONObject(i))
            }

            // Set up the RecyclerView
            val reviewAdapter = object : RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewAdapter.ReviewViewHolder {
                    val binding = ReviewItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                    return ReviewAdapter.ReviewViewHolder(binding)
                }

                override fun onBindViewHolder(holder: ReviewAdapter.ReviewViewHolder, position: Int) {
                    holder.bind(reviewList[position])
                }

                override fun getItemCount(): Int = reviewList.size
            }

            binding.recyclerViewReviews.layoutManager = LinearLayoutManager(this)
            binding.recyclerViewReviews.adapter = reviewAdapter

            // Hide "All Reviews" button if there are 3 or fewer reviews
            if (resultsArray.length() <= 3) {
                binding.allReviewBtn.visibility = View.GONE
            } else {
                binding.allReviewBtn.visibility = View.VISIBLE
                binding.allReviewBtn.setOnClickListener {
                    val type = if (isMovie) "movie" else "tv"
                    val reviewFragment = ReviewFragment(movieId, type)
                    reviewFragment.show(supportFragmentManager, "ReviewFragment")
                }
            }

            if (reviewList.isEmpty()) {
                binding.allReviewBtn.visibility = View.GONE
                binding.reviewText.visibility = View.GONE
                binding.recyclerViewReviews.visibility = View.GONE
                binding.revealReviewCard.visibility = View.GONE
                return
            }

            if (hideFetchedRatings) {
                binding.recyclerViewReviews.visibility = View.GONE
                binding.allReviewBtn.visibility = View.GONE
                binding.revealReviewCard.visibility = View.VISIBLE
                
                binding.revealReviewCard.setOnClickListener {
                    binding.revealReviewCard.visibility = View.GONE
                    binding.recyclerViewReviews.visibility = View.VISIBLE
                    if (resultsArray.length() > 3) {
                        binding.allReviewBtn.visibility = View.VISIBLE
                    }
                }
            } else {
                binding.recyclerViewReviews.visibility = View.VISIBLE
                binding.revealReviewCard.visibility = View.GONE
            }

        } catch (e: JSONException) {
            e.printStackTrace()
            binding.allReviewBtn.visibility = View.GONE
            binding.reviewText.visibility = View.GONE
            binding.recyclerViewReviews.visibility = View.GONE
            binding.revealReviewCard.visibility = View.GONE
        }
    }

    private fun showTrailer(movieData: JSONObject) {
        videos = movieData.getJSONObject("videos").getJSONArray("results")

        var officialTrailerKey: String? = null
        if (videos != null && videos!!.length() > 0) {
            for (i in 0 until videos!!.length()) {
                val video = videos!!.getJSONObject(i)
                if (video.optBoolean("official") && video.optString("type").equals("Trailer", ignoreCase = true)) {
                    officialTrailerKey = video.optString("key")
                    break
                }
            }
        }

        val hiddenChips = preferences.getStringSet("hidden_chips", emptySet()) ?: emptySet()
        if (officialTrailerKey != null && !hiddenChips.contains("trailerBtn")) {
            binding.trailerBtn.visibility = View.VISIBLE
            binding.trailerBtn.setOnClickListener {
                val videoUrl = "https://www.youtube.com/watch?v=$officialTrailerKey"
                val intent = Intent(Intent.ACTION_VIEW, videoUrl.toUri())
                if (intent.resolveActivity(packageManager) != null) {
                    startActivity(intent)
                } else {
                    val builder = CustomTabsIntent.Builder()
                    val customTabIntent = builder.build()
                    customTabIntent.launchUrl(this, videoUrl.toUri())
                }
            }
        } else {
            binding.trailerBtn.visibility = View.GONE
        }

        if (hiddenChips.contains("videosBtn")) {
            binding.videosBtn.visibility = View.GONE
        }

        binding.videosBtn.setOnClickListener {
            if (videos != null && videos!!.length() > 0) {
                val bottomSheetDialog = BottomSheetDialog(this)
                val bottomSheetBinding = BottomSheetVideosBinding.inflate(layoutInflater)
                bottomSheetDialog.setContentView(bottomSheetBinding.root)

                val videoList = mutableListOf<JSONObject>()
                var trailerIndex = -1
                for (i in 0 until videos!!.length()) {
                    val video = videos!!.getJSONObject(i)
                    if (trailerIndex == -1 && video.optString("type").equals("Trailer", ignoreCase = true)) {
                        trailerIndex = i
                        videoList.add(0, video)
                    } else {
                        videoList.add(video)
                    }
                }

                val videoAdapter = VideoAdapter(videoList) { video ->
                    val key = video.getString("key")
                    val videoUrl = "https://www.youtube.com/watch?v=$key"
                    val intent = Intent(Intent.ACTION_VIEW, videoUrl.toUri())
                    if (intent.resolveActivity(packageManager) != null) {
                        startActivity(intent)
                    } else {
                        val builder = CustomTabsIntent.Builder()
                        val customTabIntent = builder.build()
                        customTabIntent.launchUrl(this, videoUrl.toUri())
                    }
                    bottomSheetDialog.dismiss()
                }

                bottomSheetBinding.videosRecyclerView.layoutManager = LinearLayoutManager(this)
                bottomSheetBinding.videosRecyclerView.adapter = videoAdapter

                bottomSheetDialog.show()
            } else {
                Toast.makeText(this, getString(R.string.no_videos_available), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showKeywords(movieData: JSONObject) {
        try {
            val keywordsObject = movieData.getJSONObject("keywords")
            val keywordsArray = if (isMovie) keywordsObject.getJSONArray("keywords") else keywordsObject.getJSONArray("results")
            binding.keywordsLayout.removeAllViews()
            for (i in 0 until keywordsArray.length()) {
                val keyword = keywordsArray.getJSONObject(i)
                val keywordId = keyword.getInt("id")
                val keywordName = keyword.getString("name")
                val cardView = MaterialCardView(context)
                cardView.radius = 5f
                cardView.setCardBackgroundColor(Color.TRANSPARENT)
                cardView.strokeWidth = 2
                cardView.setContentPadding(5, 5, 5, 5)
                val keywordTextView = TextView(context)
                keywordTextView.text = keywordName
                keywordTextView.setPadding(8, 4, 8, 4)
                keywordTextView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                cardView.addView(keywordTextView)
                cardView.setOnClickListener {
                    val intent = Intent(context, KeywordSearchActivity::class.java)
                    intent.putExtra("keywordId", keywordId)
                    intent.putExtra("keywordName", keywordName)
                    startActivity(intent)
                }
                val params = FlexboxLayout.LayoutParams(
                    FlexboxLayout.LayoutParams.WRAP_CONTENT,
                    FlexboxLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(8, 8, 8, 8)
                cardView.layoutParams = params
                binding.keywordsLayout.addView(cardView)
            }
        } catch (e: JSONException) {
            e.printStackTrace()
            binding.keywordsLayout.visibility = View.GONE
        }
    }

    private fun fetchMovieDetailsCoroutine() {
        lifecycleScope.launch {
            try {
                val type = if (isMovie) SectionsPagerAdapter.MOVIE else SectionsPagerAdapter.TV
                val additionalEndpoint = if (isMovie) "release_dates,external_ids,videos,keywords,reviews" else "content_ratings,external_ids,videos,keywords,reviews,episode_groups"
                val baseUrl = "https://api.themoviedb.org/3/$type/$movieId?append_to_response=$additionalEndpoint"
                val urlWithLanguage = baseUrl + getLanguageParameter(applicationContext)

                var movieData: JSONObject = withContext(Dispatchers.IO) {
                    fetchMovieDetails(urlWithLanguage)
                }

                if (movieData.getString("overview").isEmpty()) {
                    movieData = withContext(Dispatchers.IO) {
                        fetchMovieDetails(baseUrl)
                    }
                }

                withContext(Dispatchers.Main) {
                    onPostExecute(movieData)
                    
                    val groupsArray = movieData.optJSONObject("episode_groups")?.optJSONArray("results")
                    if (!isMovie && groupsArray != null && groupsArray.length() > 0) {
                        binding.episodeGroupBtn.visibility = View.VISIBLE
                    } else {
                        binding.episodeGroupBtn.visibility = View.GONE
                    }
                }

                withContext(Dispatchers.IO) {
                    movieDataObject = movieData
                    traktMediaObject = createTraktMediaObject(movieData)
                    traktCheckingObject = createTraktCheckinObject(movieData)
                    val rawImdbId = movieData.getJSONObject("external_ids").getString("imdb_id")
                    val imdbId = if (rawImdbId == "null" || rawImdbId.isBlank()) null else rawImdbId
                    currentImdbId = imdbId
                    val omdbType = if (isMovie) "movie" else "series"

                    // Check for user-provided API key first, then fallback to BuildConfig
                    var apiKey = preferences.getString(OMDB_API_KEY, "")
                    if (apiKey.isNullOrEmpty()) {
                        apiKey = BuildConfig.OMDB_API_KEY
                    }

                    if (apiKey.isNotEmpty()) {
                        val omdbResponse = fetchMovieRatings(imdbId, movieTitle, movieYear, omdbType, apiKey)
                        omdbResponse?.let { response ->
                            val ratings = parseRatings(response)
                            withContext(Dispatchers.Main) {
                                displayRatings(ratings)
                            }
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    updatePersonalDetailsViews()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun fetchMovieRatings(imdbId: String?, title: String?, year: String?, type: String, apiKey: String): JSONObject? {
        val client = com.wirelessalien.android.moviedb.NetworkClient.client
        val url = if (imdbId != null) {
            "http://www.omdbapi.com/?i=$imdbId&plot=short&apikey=$apiKey"
        } else {
            "http://www.omdbapi.com/?t=$title&y=$year&type=$type&plot=short&apikey=$apiKey"
        }

        val request = Request.Builder()
            .url(url)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Unexpected code $response")
            val responseBody = response.body.string()
            return if (responseBody != null) JSONObject(responseBody) else null
        }
    }

    @Throws(JSONException::class)
    private fun processReleaseDates(result: JSONObject) {
        val releaseDates = result.getJSONArray("release_dates")
        var date = "Unknown"
        var certification = "Unknown"
        for (j in 0 until releaseDates.length()) {
            val releaseDate = releaseDates.getJSONObject(j)
            if (releaseDate.getString("type") == "3") { // Theatrical release
                date = releaseDate.getString("release_date")
                certification = releaseDate.getString("certification")
                break
            } else if (releaseDate.getString("type") == "4") { // Digital release
                date = releaseDate.getString("release_date")
                certification = releaseDate.getString("certification")
            }
        }

        // Parse the date string and format it to only include the date
        if (isMovie) {
            try {
                val inputFormat =
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
                val parsedDate = inputFormat.parse(date)
                if (parsedDate != null) {
                    val outputFormat =
                        DateFormat.getDateInstance(DateFormat.DEFAULT, Locale.getDefault())
                    val formattedDate = outputFormat.format(parsedDate)
                    binding.releaseDate.text = formattedDate
                }
            } catch (e: ParseException) {
                e.printStackTrace()
            }
        }
        if (certification.isNotEmpty()) {
            binding.certification.text = certification
        } else binding.certification.setText(R.string.not_rated)
    }

    private fun parseRatings(response: JSONObject): Map<String, String> {
        val ratings = mutableMapOf<String, String>()
        val ratingsArray = response.optJSONArray("Ratings") ?: return ratings

        for (i in 0 until ratingsArray.length()) {
            val rating = ratingsArray.getJSONObject(i)
            when (rating.getString("Source")) {
                "Internet Movie Database" -> ratings["IMDb"] = rating.getString("Value")
                "Rotten Tomatoes" -> ratings["Rotten Tomatoes"] = rating.getString("Value")
                "Metacritic" -> ratings["Metacritic"] = rating.getString("Value")
            }
        }

        return ratings
    }

    private fun displayRatings(ratings: Map<String, String>) {
        val numberFormat = NumberFormat.getNumberInstance(Locale.getDefault())

        val imdbRating = formatImdbRating(ratings["IMDb"], numberFormat) ?: "N/A"
        val rottenTomatoesRating = formatRottenTomatoesRating(ratings["Rotten Tomatoes"], numberFormat) ?: "N/A"
        val metacriticRating = formatMetacriticRating(ratings["Metacritic"], numberFormat) ?: "N/A"

        if (hideFetchedRatings) {
            binding.imdbRatingChip.text = getString(R.string.tap_to_reveal)
            binding.imdbRatingChip.setOnClickListener {
                binding.imdbRatingChip.text = getString(R.string.imdb, imdbRating)
                setExternalIdClickListener()
            }

            binding.rottenTomatoesRatingChip.text = getString(R.string.tap_to_reveal)
            binding.rottenTomatoesRatingChip.setOnClickListener {
                binding.rottenTomatoesRatingChip.text = getString(R.string.r_tomatoes, rottenTomatoesRating)
                setRottenTomatoesClickListener()
            }

            binding.metacriticRatingChip.text = getString(R.string.tap_to_reveal)
            binding.metacriticRatingChip.setOnClickListener {
                binding.metacriticRatingChip.text = getString(R.string.metacritic, metacriticRating)
                setMetacriticClickListener()
            }
        } else {
            binding.imdbRatingChip.text = getString(R.string.imdb, imdbRating)
            binding.rottenTomatoesRatingChip.text = getString(R.string.r_tomatoes, rottenTomatoesRating)
            binding.metacriticRatingChip.text = getString(R.string.metacritic, metacriticRating)
        }
    }

    private fun formatImdbRating(raw: String?, numberFormat: NumberFormat): String? {
        if (raw.isNullOrBlank() || raw.equals("N/A", ignoreCase = true)) return null
        return try {
            val value = raw.substringBefore("/").toFloatOrNull() ?: return null
            "${numberFormat.format(value)}/${numberFormat.format(10)}"
        } catch (e: Exception) {
            null
        }
    }

    private fun formatRottenTomatoesRating(raw: String?, numberFormat: NumberFormat): String? {
        if (raw.isNullOrBlank() || raw.equals("N/A", ignoreCase = true)) return null
        return try {
            val value = raw.substringBefore("%").toIntOrNull() ?: return null
            "${numberFormat.format(value)}%"
        } catch (e: Exception) {
            null
        }
    }

    private fun formatMetacriticRating(raw: String?, numberFormat: NumberFormat): String? {
        if (raw.isNullOrBlank() || raw.equals("N/A", ignoreCase = true)) return null
        return try {
            val value = raw.substringBefore("/").toIntOrNull() ?: return null
            "${numberFormat.format(value)}/${numberFormat.format(100)}"
        } catch (e: Exception) {
            null
        }
    }

    private fun setExternalIdClickListener() {
        binding.imdbRatingChip.setOnClickListener {
            val url: String = if (imdbId == "null" || imdbId.isNullOrEmpty()) {
                "https://www.imdb.com/find/?q=$movieTitle $movieYear"
            } else {
                "https://www.imdb.com/title/$imdbId"
            }
            launchUrl(context, url)
        }
    }

    private fun setRottenTomatoesClickListener() {
        val rottenTomatoesUrl = "https://www.rottentomatoes.com/search?search=$movieTitle $movieYear"
        binding.rottenTomatoesRatingChip.setOnClickListener {
            launchUrl(context, rottenTomatoesUrl)
        }
    }

    private fun setMetacriticClickListener() {
        val metacriticUrl = "https://www.metacritic.com/search/$movieTitle"
        binding.metacriticRatingChip.setOnClickListener {
            launchUrl(context, metacriticUrl)
        }
    }

    private fun createTraktMediaObject(tmdbMovieData: JSONObject): JSONObject? {
        return try {
            val tmdbId = tmdbMovieData.getInt("id")
            val imdbId = tmdbMovieData.optString("imdb_id")
            currentImdbId = imdbId
            val title = tmdbMovieData.getString(if (isMovie) "title" else "name")
            val year = tmdbMovieData.getString(if (isMovie) "release_date" else "first_air_date").substring(0, 4).toInt()

            val ids = JSONObject().apply {
                put("tmdb", tmdbId)
                put("imdb", imdbId)
            }

            val traktMediaObject = JSONObject().apply {
                put("title", title)
                put("year", year)
                put("ids", ids)
            }

            traktMediaObject

        } catch (e: JSONException) {
            e.printStackTrace()
            null
        }
    }

    private fun createTraktCheckinObject(tmdbMovieData: JSONObject): JSONObject? {
        return try {
            val tmdbId = tmdbMovieData.getInt("id")
            val imdbId = tmdbMovieData.optString("imdb_id")
            currentImdbId = imdbId
            val title = tmdbMovieData.getString(if (isMovie) "title" else "name")
            val year = tmdbMovieData.getString(if (isMovie) "release_date" else "first_air_date").substring(0, 4).toInt()

            val ids = JSONObject().apply {
                put("trakt", 0)
                put("slug", "")
                put("tmdb", tmdbId)
                put("imdb", imdbId)
            }

            val traktCheckinObject = JSONObject().apply {
                put("title", title)
                put("year", year)
                put("ids", ids)
            }

            JSONObject().apply {
                if (isMovie) {
                    put("movie", traktCheckinObject)
                } else {
                    put("show", traktCheckinObject)
                }
            }

        } catch (e: JSONException) {
            e.printStackTrace()
            null
        }
    }

    override fun onListCreated() {
    }

    override fun onUpcomingEpisodeClicked(showId: Int, seasonNumber: Int, episodeNumber: Int, episodeName: String?) {
        val syncProvider = preferences.getString("sync_provider", "local")
        if (syncProvider == "trakt") {
            lifecycleScope.launch {
                val traktId = fetchTraktId(showId, imdbId)
                if (traktId != null) {
                    val bottomSheet = TraktEpisodeBottomSheetFragment.newInstance(showId, traktId, seasonNumber, episodeNumber, movieTitle ?: "", isMovie, movieDataObject)
                    bottomSheet.show(supportFragmentManager, TraktEpisodeBottomSheetFragment.TAG)
                } else {
                    Toast.makeText(context, getString(R.string.could_not_get_trakt_id_for_this_show), Toast.LENGTH_SHORT).show()
                }
            }
        } else if (syncProvider == "simkl") {
            val bottomSheet = SimklEpisodeBottomSheetFragment.newInstance(
                showId,
                seasonNumber,
                episodeNumber,
                movieTitle ?: "",
                isMovie,
                movieDataObject
            )
            bottomSheet.show(supportFragmentManager, SimklEpisodeBottomSheetFragment.TAG)
        } else if (syncProvider == "local" || preferences.getBoolean("force_local_sync", false)) {
            val bottomSheetDialog = BottomSheetDialog(this)
            val bottomSheetBinding = com.wirelessalien.android.moviedb.databinding.BottomSheetSeasonEpisodeBinding.inflate(layoutInflater)
            bottomSheetDialog.setContentView(bottomSheetBinding.root)

            bottomSheetBinding.episodeTitle.visibility = View.VISIBLE
            bottomSheetBinding.episodeSliderLayout.visibility = View.VISIBLE
            val chipGroupSeasons = bottomSheetBinding.chipGroupSeasons
            val recyclerViewEpisodes = bottomSheetBinding.recyclerViewEpisodes
            val episodeSlider = bottomSheetBinding.episodeSlider
            val saveButton = bottomSheetBinding.saveBtn
            recyclerViewEpisodes.layoutManager = LinearLayoutManager(this)

            val currentDate = android.icu.text.SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                .format(android.icu.util.Calendar.getInstance().time)

            val totalEpisodes = TmdbDetailsDatabaseHelper(this).use { it.getTotalEpisodesForShow(showId) }
            val watchedEpisodesCount = databaseHelper.getSeenEpisodesCount(showId)

            if (totalEpisodes == 0) {
                Toast.makeText(this, getString(R.string.show_not_in_database), Toast.LENGTH_SHORT).show()
                return
            }

            episodeSlider.apply {
                valueFrom = 0f
                valueTo = totalEpisodes.toFloat()
                value = watchedEpisodesCount.coerceIn(valueFrom.toInt(), valueTo.toInt()).toFloat()
                stepSize = 1f
            }

            val seasons = TmdbDetailsDatabaseHelper(this).use { it.getSeasonsForShow(showId) }

            val maxVisibleChips = 5
            var isExpanded = false
            val showMoreChip = Chip(this).apply {
                text = getString(R.string.show_more)
                isCheckable = false
                visibility = if (seasons.size > maxVisibleChips) View.VISIBLE else View.GONE
            }

            fun updateChipsVisibility() {
                chipGroupSeasons.children.forEachIndexed { index, view ->
                    if (view != showMoreChip) {
                        view.visibility = if (isExpanded || index < maxVisibleChips) View.VISIBLE else View.GONE
                    }
                }
            }

            val seasonActionButton = bottomSheetBinding.seasonActionButton
            var selectedSeasonForAction: Int? = null

            fun updateSeasonActionButton(sNum: Int) {
                val episodes = TmdbDetailsDatabaseHelper(this@DetailActivity).use { it.getEpisodesForSeason(showId, sNum) }
                if (episodes.isEmpty()) {
                    seasonActionButton.visibility = View.GONE
                    seasonActionButton.isEnabled = false
                    return
                }
                val watchedEpisodes = databaseHelper.getWatchedEpisodesForSeason(showId, sNum)
                val allWatched = episodes.all { watchedEpisodes.contains(it) }
                seasonActionButton.text = getString(
                    if (allWatched) R.string.mark_season_unwatched else R.string.mark_season_watched
                )
                seasonActionButton.visibility = View.VISIBLE
                seasonActionButton.isEnabled = true
            }

            seasonActionButton.setOnClickListener {
                val sNum = selectedSeasonForAction ?: return@setOnClickListener
                val episodes = TmdbDetailsDatabaseHelper(this@DetailActivity).use { it.getEpisodesForSeason(showId, sNum) }
                if (episodes.isEmpty()) return@setOnClickListener
                val watchedEpisodes = databaseHelper.getWatchedEpisodesForSeason(showId, sNum)
                val allWatched = episodes.all { watchedEpisodes.contains(it) }
                val currentAdapter = bottomSheetBinding.recyclerViewEpisodes.adapter as? com.wirelessalien.android.moviedb.adapter.EpisodeSavedAdapter

                if (allWatched) {
                    databaseHelper.removeEpisodeNumber(showId, sNum, watchedEpisodes)
                    episodes.forEach { currentAdapter?.updateEpisodeWatched(it, false) }
                } else {
                    val toAdd = episodes.filter { !watchedEpisodes.contains(it) }
                    if (toAdd.isNotEmpty()) {
                        databaseHelper.addEpisodeNumber(showId, sNum, toAdd, currentDate)
                    }
                    episodes.forEach { currentAdapter?.updateEpisodeWatched(it, true) }
                }

                val newTotalWatched = databaseHelper.getSeenEpisodesCount(showId)
                episodeSlider.value = newTotalWatched.coerceIn(0, totalEpisodes).toFloat()
                saveButton.isEnabled = false
                updateSeasonActionButton(sNum)
                lifecycleScope.launch {
                    updateMovieEpisodes()
                    updateEpisodeFragments()
                }
            }

            chipGroupSeasons.removeAllViews() // Clear any previous chips
            seasons.forEach { sNum ->
                val chip = Chip(this).apply {
                    text = getString(R.string.season_p, sNum)
                    isCheckable = true
                    setOnClickListener {
                        selectedSeasonForAction = sNum
                        val episodes = TmdbDetailsDatabaseHelper(this@DetailActivity).use { it.getEpisodesForSeason(showId, sNum) }
                        val watchedEpisodes = databaseHelper.getWatchedEpisodesForSeason(showId, sNum)

                        val episodeAdapter = com.wirelessalien.android.moviedb.adapter.EpisodeSavedAdapter(
                            episodes,
                            watchedEpisodes.toMutableList(),
                            showId,
                            sNum,
                            this@DetailActivity,
                            object : com.wirelessalien.android.moviedb.adapter.EpisodeSavedAdapter.EpisodeClickListener {
                                override fun onEpisodeClick(tvShowId: Int, seasonNumber: Int, episodeNumber: Int) {
                                    showInitialEpisodeInBottomSheet(bottomSheetBinding, tvShowId, seasonNumber, episodeNumber)
                                }
                                override fun onEpisodeWatchedStatusChanged(tvShowId: Int, seasonNumber: Int, episodeNumber: Int, isWatched: Boolean) {
                                    val currentAdapter = bottomSheetBinding.recyclerViewEpisodes.adapter as? com.wirelessalien.android.moviedb.adapter.EpisodeSavedAdapter
                                    currentAdapter?.updateEpisodeWatched(episodeNumber, isWatched)
                                    updateSeasonActionButton(seasonNumber)
                                    lifecycleScope.launch { updateEpisodeFragments() }
                                }
                            }
                        )
                        recyclerViewEpisodes.adapter = episodeAdapter
                        updateSeasonActionButton(sNum)
                    }
                }
                chipGroupSeasons.addView(chip)
            }

            if (seasons.size > maxVisibleChips) {
                chipGroupSeasons.addView(showMoreChip)
                showMoreChip.setOnClickListener {
                    isExpanded = !isExpanded
                    showMoreChip.text = getString(if (isExpanded) R.string.show_less else R.string.show_more)
                    updateChipsVisibility()
                }
                updateChipsVisibility()
            }

            showInitialEpisodeInBottomSheet(bottomSheetBinding, showId, seasonNumber, episodeNumber)
            chipGroupSeasons.children.filterIsInstance<Chip>().find {
                it.text == getString(R.string.season_p, seasonNumber)
            }?.performClick()


            saveButton.isEnabled = false
            episodeSlider.addOnChangeListener { _, value, _ ->
                saveButton.isEnabled = value.toInt() != databaseHelper.getSeenEpisodesCount(showId)
            }

            saveButton.setOnClickListener {
                val episodesToMark = episodeSlider.value.toInt()
                val currentTotalWatched = databaseHelper.getSeenEpisodesCount(showId)
                var markedCountChange = 0

                if (episodesToMark < currentTotalWatched) {
                    var episodesToUnmark = currentTotalWatched - episodesToMark
                    for (sNum in seasons.reversed()) {
                        if (episodesToUnmark == 0) break
                        val watchedInSeason = databaseHelper.getWatchedEpisodesForSeason(showId, sNum).sortedDescending()
                        val toRemoveThisSeason = mutableListOf<Int>()
                        for (epNum in watchedInSeason) {
                            if (episodesToUnmark == 0) break
                            toRemoveThisSeason.add(epNum)
                            episodesToUnmark--
                        }
                        if (toRemoveThisSeason.isNotEmpty()) {
                            databaseHelper.removeEpisodeNumber(showId, sNum, toRemoveThisSeason)
                            markedCountChange += toRemoveThisSeason.size
                        }
                    }
                    Toast.makeText(this, getString(R.string.marked_episodes_as_unwatched, markedCountChange), Toast.LENGTH_SHORT).show()

                } else {
                    var episodesToAdd = episodesToMark - currentTotalWatched
                    for (sNum in seasons) {
                        if (episodesToAdd == 0) break
                        val allInSeason = TmdbDetailsDatabaseHelper(this@DetailActivity).use { it.getEpisodesForSeason(showId, sNum) }
                        val watchedInSeason = databaseHelper.getWatchedEpisodesForSeason(showId, sNum)
                        val toAddThisSeason = mutableListOf<Int>()
                        for (epNum in allInSeason) {
                            if (episodesToAdd == 0) break
                            if (!watchedInSeason.contains(epNum)) {
                                toAddThisSeason.add(epNum)
                                episodesToAdd--
                            }
                        }
                        if (toAddThisSeason.isNotEmpty()) {
                            databaseHelper.addEpisodeNumber(showId, sNum, toAddThisSeason, currentDate)
                            markedCountChange += toAddThisSeason.size
                        }
                    }
                    if (markedCountChange > 0) {
                        Toast.makeText(this, getString(R.string.marked_episodes_as_watched, markedCountChange), Toast.LENGTH_SHORT).show()
                    }
                }
                saveButton.isEnabled = false
                lifecycleScope.launch {
                    updateMovieEpisodes()
                    updateEpisodeFragments()
                }
                val currentChip = chipGroupSeasons.children.filterIsInstance<Chip>().find { it.isChecked }
                currentChip?.performClick()
            }

            bottomSheetDialog.show()
        } else {
            //do nothing
        }
    }

    private fun showInitialEpisodeInBottomSheet(binding: com.wirelessalien.android.moviedb.databinding.BottomSheetSeasonEpisodeBinding, showId: Int, seasonNumber: Int, episodeNumber: Int) {
        binding.linearLayout.visibility = View.VISIBLE
        binding.addToWatched.visibility = View.VISIBLE
        binding.chipEpS.visibility = View.VISIBLE
        binding.chipEpS.text = "S${seasonNumber}:E${episodeNumber}"

        val currentDate = android.icu.text.SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            .format(android.icu.util.Calendar.getInstance().time)

        val isEpWatched = databaseHelper.isEpisodeInDatabase(showId, seasonNumber, listOf(episodeNumber))
        binding.addToWatched.icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this,
            if (isEpWatched) R.drawable.ic_visibility else R.drawable.ic_visibility_off
        )

        binding.addToWatched.setOnClickListener {
            val currentlyWatched = databaseHelper.isEpisodeInDatabase(showId, seasonNumber, listOf(episodeNumber))
            val newWatchedStatus = !currentlyWatched

            if (currentlyWatched) {
                databaseHelper.removeEpisodeNumber(showId, seasonNumber, listOf(episodeNumber))
            } else {
                databaseHelper.addEpisodeNumber(showId, seasonNumber, listOf(episodeNumber), currentDate)
            }
            binding.addToWatched.icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this,
                if (newWatchedStatus) R.drawable.ic_visibility else R.drawable.ic_visibility_off
            )

            val adapter = binding.recyclerViewEpisodes.adapter as? com.wirelessalien.android.moviedb.adapter.EpisodeSavedAdapter
            adapter?.updateEpisodeWatched(episodeNumber, newWatchedStatus)

            lifecycleScope.launch {
                updateMovieEpisodes()
                updateEpisodeFragments()
            }
        }

        lifecycleScope.launch {
            val episodeDetails = getSpecificEpisodeDetails(showId, seasonNumber, episodeNumber)
            if (episodeDetails != null) {
                binding.episodeName.text = episodeDetails.optString("name", "N/A")
                binding.episodeOverview.text = episodeDetails.optString("overview", "No overview available.")
                val airDateStr = episodeDetails.optString("air_date")
                if (airDateStr.isNotEmpty()){
                    try {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val parsedDate = sdf.parse(airDateStr)
                        binding.episodeAirDate.text = parsedDate?.let { DateFormat.getDateInstance(DateFormat.DEFAULT).format(it) } ?: airDateStr
                    } catch (e: ParseException) {
                        binding.episodeAirDate.text = airDateStr
                    }
                } else {
                    binding.episodeAirDate.text = "N/A"
                }

                val stillPath = episodeDetails.optString("still_path")
                if (stillPath != "null" && stillPath.isNotEmpty()) {
                    val loadHDImage = preferences.getBoolean("key_hq_images", false)
                    val imageSize = if (loadHDImage) "w780" else "w500"
                    Picasso.get().load("https://image.tmdb.org/t/p/$imageSize$stillPath").into(binding.imageView)
                    binding.imageView.visibility = View.VISIBLE
                } else {
                    binding.imageView.visibility = View.GONE
                }
                binding.episodeName.visibility = if(binding.episodeName.text.isNotEmpty()) View.VISIBLE else View.GONE
                binding.episodeOverview.visibility = if(binding.episodeOverview.text.isNotEmpty()) View.VISIBLE else View.GONE
                binding.episodeAirDate.visibility = if(binding.episodeAirDate.text.isNotEmpty()) View.VISIBLE else View.GONE
            } else {
                binding.episodeName.visibility = View.GONE
                binding.episodeOverview.visibility = View.GONE
                binding.episodeAirDate.visibility = View.GONE
                binding.imageView.visibility = View.GONE
            }
        }
    }

    companion object {
        private const val CAST_VIEW_PREFERENCE = "key_show_cast"
        private const val CREW_VIEW_PREFERENCE = "key_show_crew"
        private const val OMDB_API_KEY = "omdb_api_key"
        private const val RECOMMENDATION_VIEW_PREFERENCE = "key_show_similar_movies"
        private const val SHOW_SAVE_DIALOG_PREFERENCE = "key_show_save_dialog"
        private const val DYNAMIC_COLOR_DETAILS_ACTIVITY = "dynamic_color_details_activity"
        private const val HD_IMAGE_SIZE = "key_hq_images"
        private const val SEARCH_ENGINE_PREFERENCE = "key_search_engine"
        private const val PREFS_SHOW_NEXT_EPISODE = "prefs_show_next_episode_to_watch"

        /**
         * Returns the category number when supplied with
         * the category string array index.
         *
         * @param index the position in the string array.
         * @return the category number of the specified position.
         */
        private fun getCategoryNumber(index: Int): Int {
            return when (index) {
                0 -> MovieDatabaseHelper.CATEGORY_WATCHING
                1 -> MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH
                2 -> MovieDatabaseHelper.CATEGORY_WATCHED
                3 -> MovieDatabaseHelper.CATEGORY_ON_HOLD
                4 -> MovieDatabaseHelper.CATEGORY_DROPPED
                else -> MovieDatabaseHelper.CATEGORY_WATCHING
            }
        }

        /**
         * Returns the category number when supplied with
         * the category string.
         *
         * @param category the name of the category in snake case style.
         * @return the category number of the specified category string.
         */
        fun getCategoryNumber(category: String?): Int {
            return when (category) {
                "watching" -> MovieDatabaseHelper.CATEGORY_WATCHING
                "plan_to_watch" -> MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH
                "watched" -> MovieDatabaseHelper.CATEGORY_WATCHED
                "on_hold" -> MovieDatabaseHelper.CATEGORY_ON_HOLD
                "dropped" -> MovieDatabaseHelper.CATEGORY_DROPPED
                else -> MovieDatabaseHelper.CATEGORY_WATCHING
            }
        }

        fun getCategoryName(category: Int): String {
            return when (category) {
                MovieDatabaseHelper.CATEGORY_WATCHING -> "watching"
                MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH -> "plan_to_watch"
                MovieDatabaseHelper.CATEGORY_WATCHED -> "watched"
                MovieDatabaseHelper.CATEGORY_ON_HOLD -> "on_hold"
                MovieDatabaseHelper.CATEGORY_DROPPED -> "dropped"
                else -> "watching"
            }
        }
    }


    private data class OttApp(
        val id: String,
        val defaultName: String,
        val packageName: String,
        val onLaunch: () -> Unit
    )

    private fun handlePlayAction() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
        val defaultApp = prefs.getString("key_default_play_app", "always_ask")
        
        when (defaultApp) {
            "netflix" -> openNetflix()
            "prime_video" -> openPrimeVideo()
            "disney_plus" -> openDisneyPlus()
            "hulu" -> openHulu()
            "stremio" -> openStremio()
            "custom_app" -> openCustomApp()
            else -> showPlayDialog()
        }
    }

    private fun showPlayDialog() {
        val allApps = listOf(
            OttApp("netflix", getString(R.string.netflix), "com.netflix.mediaclient") { openNetflix() },
            OttApp("prime_video", getString(R.string.prime_video), "com.amazon.avod.thirdpartyclient") { openPrimeVideo() },
            OttApp("disney_plus", getString(R.string.disney_plus), "com.disney.disneyplus") { openDisneyPlus() },
            OttApp("hulu", getString(R.string.hulu), "com.hulu.plus") { openHulu() },
            OttApp("stremio", getString(R.string.stremio), "com.stremio.one") { openStremio() }
        ).toMutableList()

        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
        val customPkg = prefs.getString("key_custom_ott_package", "") ?: ""
        val customLink = prefs.getString("key_custom_ott_link", "") ?: ""
        val customName = prefs.getString("key_custom_ott_name", "") ?: ""
        
        if (customPkg.isNotEmpty() || customLink.isNotEmpty()) {
            val displayName = if (customName.isNotEmpty()) customName else getString(R.string.custom_ott_app)
            allApps.add(OttApp("custom_app", displayName, customPkg) { openCustomApp() })
        }

        val pm = packageManager
        val apps = allApps.filter { app ->
            if (app.id == "custom_app") {
                true
            } else {
                try {
                    pm.getApplicationInfo(app.packageName, 0)
                    true
                } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
                    false
                }
            }
        }.toMutableList()

        if (apps.isEmpty()) {
            Snackbar.make(binding.root,getString(R.string.no_supported_apps_installed),Snackbar.LENGTH_SHORT).show()
            return
        }
        
        val adapter = object : android.widget.ArrayAdapter<OttApp>(this, R.layout.item_ott_app, apps) {
            override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                val view = convertView ?: layoutInflater.inflate(R.layout.item_ott_app, parent, false)
                val iconView = view.findViewById<android.widget.ImageView>(R.id.app_icon)
                val nameView = view.findViewById<android.widget.TextView>(R.id.app_name)

                val app = getItem(position)!!
                try {
                    if (app.packageName.isEmpty()) throw android.content.pm.PackageManager.NameNotFoundException()
                    val info = pm.getApplicationInfo(app.packageName, 0)
                    nameView.text = if (app.id == "custom_app") app.defaultName else pm.getApplicationLabel(info)
                    iconView.setImageDrawable(pm.getApplicationIcon(info))
                    iconView.visibility = android.view.View.VISIBLE
                } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
                    nameView.text = app.defaultName
                    if (app.id == "custom_app") {
                        iconView.setImageResource(R.drawable.ic_play_arrow)
                        iconView.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.GRAY)
                        iconView.visibility = android.view.View.VISIBLE
                    } else {
                        iconView.setImageDrawable(null)
                        iconView.visibility = android.view.View.GONE
                    }
                }

                return view
            }
        }

        val builder = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
        builder.setTitle(getString(R.string.play_in))
        builder.setAdapter(adapter) { dialog, which ->
            apps[which].onLaunch()
            dialog.dismiss()
        }
        builder.show()
    }

    private fun getEncodedTitlePlay(): String {
        return android.net.Uri.encode(movieTitle ?: "")
    }

    private fun openCustomApp() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
        val linkTemplate = prefs.getString("key_custom_ott_link", "") ?: ""
        val customPkg = prefs.getString("key_custom_ott_package", "") ?: ""
        
        if (linkTemplate.isNotEmpty()) {
            var url = linkTemplate.replace("{title}", getEncodedTitlePlay())
            url = url.replace("{imdbId}", currentImdbId ?: "")
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            if (customPkg.isNotEmpty()) {
                intent.setPackage(customPkg)
            }
            try { startActivity(intent) } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.could_not_open_custom_app_or_deep_link), Toast.LENGTH_SHORT).show()
            }
        } else if (customPkg.isNotEmpty()) {
            val intent = packageManager.getLaunchIntentForPackage(customPkg)
            if (intent != null) {
                try { startActivity(intent) } catch (e: Exception) {
                    Toast.makeText(this, getString(R.string.could_not_open_custom_app), Toast.LENGTH_SHORT).show()
                }
            } else {
                try {
                    val fallbackIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                        addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                        setPackage(customPkg)
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(fallbackIntent)
                } catch (e: Exception) {
                    Toast.makeText(this, getString(R.string.custom_app_not_found), Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(this, getString(R.string.custom_app_not_found), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openNetflix() {
        val title = getEncodedTitlePlay()
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("nflx://www.netflix.com/search?q=$title"))
        try {
            startActivity(intent)
        } catch (e: Exception) {
            val webIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("http://www.netflix.com/search?q=$title"))
            try { startActivity(webIntent) } catch(e2: Exception) {}
        }
    }

    private fun openPrimeVideo() {
        val title = getEncodedTitlePlay()
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://app.primevideo.com/search?searchTerm=$title"))
        try { startActivity(intent) } catch (e: Exception) {}
    }

    private fun openDisneyPlus() {
        val title = getEncodedTitlePlay()
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.disneyplus.com/search/$title"))
        try { startActivity(intent) } catch (e: Exception) {}
    }

    private fun openHulu() {
        val title = getEncodedTitlePlay()
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("hulu://search/$title"))
        try { startActivity(intent) } catch (e: Exception) {
            val webIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.hulu.com/search?q=$title"))
            try { startActivity(webIntent) } catch(e2: Exception) {}
        }
    }

    private fun openStremio() {
        val imdbId = currentImdbId
        if (!imdbId.isNullOrEmpty()) {
            val typeStr = if (isMovie) "movie" else "series"
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("stremio://detail/$typeStr/$imdbId/$imdbId"))
            try { 
                startActivity(intent) 
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.custom_app_not_found), Toast.LENGTH_SHORT).show()
            }
        } else {
            val title = getEncodedTitlePlay()
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("stremio://search?q=$title"))
            try { 
                startActivity(intent) 
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.custom_app_not_found), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private var customTabsConnection: CustomTabsServiceConnection? = null

    override fun onDestroy() {
        super.onDestroy()
        customTabsConnection?.let {
            try {
                unbindService(it)
            } catch (_: Exception) {}
            customTabsConnection = null
        }
    }
}
