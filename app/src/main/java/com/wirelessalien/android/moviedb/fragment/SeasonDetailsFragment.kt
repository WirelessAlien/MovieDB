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

import android.content.SharedPreferences
import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.activity.TVSeasonDetailsActivity
import com.wirelessalien.android.moviedb.adapter.EpisodeAdapter
import com.wirelessalien.android.moviedb.databinding.ActivityTvSeasonDetailsBinding
import com.wirelessalien.android.moviedb.databinding.FragmentTvSeasonDetailsBinding
import com.wirelessalien.android.moviedb.helper.EpisodeReminderDatabaseHelper
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.helper.SimklDatabaseHelper
import com.wirelessalien.android.moviedb.helper.TraktDatabaseHelper
import com.wirelessalien.android.moviedb.simkl.SimklSync
import com.wirelessalien.android.moviedb.tmdb.TVSeasonDetails
import com.wirelessalien.android.moviedb.trakt.TraktSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Date
import java.util.Locale

class SeasonDetailsFragment : Fragment() {

    companion object {
        private const val ARG_TV_SHOW_ID = "tvShowId"
        private const val ARG_SEASON_NUMBER = "seasonNumber"
        private const val ARG_TV_SHOW_NAME = "tvShowName"
        private const val ARG_TRAKT_ID = "traktId"
        private const val ARG_TMDB_OBJECT = "tmdbObject"

        fun newInstance(
            tvShowId: Int,
            seasonNumber: Int,
            tvShowName: String?,
            traktId: Int,
            tmdbObject: JSONObject
        ): SeasonDetailsFragment {
            val fragment = SeasonDetailsFragment()
            val args = Bundle()
            args.putInt(ARG_TV_SHOW_ID, tvShowId)
            args.putInt(ARG_SEASON_NUMBER, seasonNumber)
            args.putString(ARG_TV_SHOW_NAME, tvShowName)
            args.putInt(ARG_TRAKT_ID, traktId)
            args.putString(ARG_TMDB_OBJECT, tmdbObject.toString())
            fragment.arguments = args
            return fragment
        }
    }

    private var tvShowId = 0
    private var tvShowName: String = ""
    private var traktId = 0
    private var seasonNumber = 0
    private var currentTabNumber = 1
    private lateinit var tmdbObject: JSONObject
    private var tktaccessToken: String? = null
    private var simklAccessToken: String? = null
    private var isInWatched: Boolean = false
    private var isInSimklWatched: Boolean = false
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var pageChangeCallback: ViewPager2.OnPageChangeCallback
    private lateinit var dbHelper: EpisodeReminderDatabaseHelper
    private lateinit var binding: FragmentTvSeasonDetailsBinding
    private lateinit var activityBinding: ActivityTvSeasonDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tvShowId = requireArguments().getInt(ARG_TV_SHOW_ID)
        seasonNumber = requireArguments().getInt(ARG_SEASON_NUMBER)
        traktId = requireArguments().getInt(ARG_TRAKT_ID)
        tvShowName = requireArguments().getString(ARG_TV_SHOW_NAME) ?: ""
        val tmdbObjectString = requireArguments().getString(ARG_TMDB_OBJECT)
        tmdbObject = JSONObject(tmdbObjectString ?: "{}")

        val traktDbHelper = TraktDatabaseHelper(requireContext())
        isInWatched = traktDbHelper.isSasonInWatched(tvShowId, seasonNumber)
        traktDbHelper.close()

        SimklDatabaseHelper(requireContext()).use { simklDbHelper ->
            isInSimklWatched = simklDbHelper.isSeasonInWatched(tvShowId, seasonNumber)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentTvSeasonDetailsBinding.inflate(inflater, container, false)
        activityBinding = (activity as TVSeasonDetailsActivity).getBinding()
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        tktaccessToken = sharedPreferences.getString("trakt_access_token", null)
        simklAccessToken = sharedPreferences.getString("simkl_access_token", null)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        activityBinding.toolbar.title = getString(R.string.seasons)
        pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                currentTabNumber = position
                seasonNumber = if (currentTabNumber == 0) 0 else currentTabNumber
                SimklDatabaseHelper(requireContext()).use {
                    isInSimklWatched = it.isSeasonInWatched(tvShowId, seasonNumber)
                }
                TraktDatabaseHelper(requireContext()).use {
                    isInWatched = it.isSasonInWatched(tvShowId, seasonNumber)
                }
                loadSeasonDetails()
                if (isAdded) {
                    requireActivity().invalidateOptionsMenu()
                }
            }
        }
        activityBinding.viewPager.registerOnPageChangeCallback(pageChangeCallback)

        activityBinding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (isAdded) {
                    activity?.invalidateOptionsMenu()
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}

            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        loadSeasonDetails()

        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.notification_menu, menu)
                dbHelper = EpisodeReminderDatabaseHelper(requireContext())
            }

            override fun onPrepareMenu(menu: Menu) {
                val watchedItem = menu.findItem(R.id.action_watched)
                val watchedItemTkt = menu.findItem(R.id.action_watched_tkt)
                val watchedItemSimkl = menu.findItem(R.id.action_watched_simkl)
                val adapter = binding.episodeRecyclerView.adapter as EpisodeAdapter?
                if (adapter != null) {
                    val episodes = adapter.episodes
                    val db = MovieDatabaseHelper(requireContext())
                    var allEpisodesInDatabase = true
                    for (episode in episodes) {
                        val seasonEpisodeNumbers: MutableMap<Int, List<Int>> = HashMap()
                        seasonEpisodeNumbers[currentTabNumber] = listOf(episode.episodeNumber)
                        if (!db.isEpisodeInDatabase(tvShowId, currentTabNumber, listOf(episode.episodeNumber))) {
                            allEpisodesInDatabase = false
                            break
                        }
                    }
                    if (allEpisodesInDatabase) {
                        watchedItem.title = getString(R.string.mark_as_un_watched_l)
                    } else {
                        watchedItem.title = getString(R.string.mark_as_watched_l)
                    }
                }

                if (isInWatched) {
                    watchedItemTkt.title = getString(R.string.mark_as_un_watched_t)
                } else {
                    watchedItemTkt.title = getString(R.string.mark_as_watched_t)
                }

                if (isInSimklWatched) {
                    watchedItemSimkl?.title = getString(R.string.mark_as_un_watched_s)
                } else {
                    watchedItemSimkl?.title = getString(R.string.mark_as_watched_s)
                }
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_watched_tkt -> {
                        val adapter = binding.episodeRecyclerView.adapter as EpisodeAdapter?
                        if (adapter != null) {
                            val token = tktaccessToken
                            val ctx = context
                            if (token.isNullOrEmpty() || ctx == null) {
                                Toast.makeText(context, R.string.login_to_trakt, Toast.LENGTH_SHORT).show()
                                return true
                            }
                            val episodes = adapter.episodes
                            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH)
                            sdf.timeZone = TimeZone.getTimeZone("UTC")
                            val currentDateTime = sdf.format(Date())

                            val seasonsArray = JSONArray().apply {
                                put(JSONObject().apply {
                                    put("number", seasonNumber)
                                    put("watched_at", currentDateTime)
                                })
                            }

                            val idsObject = JSONObject().apply {
                                put("trakt", traktId)
                                put("tmdb", tvShowId)
                            }

                            val showsObject = JSONObject().apply {
                                put("shows", JSONArray().put(JSONObject().apply {
                                    put("ids", idsObject)
                                    put("seasons", seasonsArray)
                                }))
                            }

                            val traktApiService = TraktSync(token, ctx)
                            val endPoint = if (isInWatched) "sync/history/remove" else "sync/history"
                            traktApiService.post(endPoint, showsObject, object : Callback {
                                override fun onFailure(call: Call, e: IOException) {
                                    activity?.runOnUiThread {
                                        Toast.makeText(context, getString(R.string.failed_to_sync, "history"), Toast.LENGTH_SHORT).show()
                                    }
                                }

                                override fun onResponse(call: Call, response: Response) {
                                    response.use { res ->
                                        val wasSuccessful = res.isSuccessful
                                        val responseMsg = res.message
                                        val appContext = context?.applicationContext
                                        if (wasSuccessful && appContext != null) {
                                            lifecycleScope.launch(Dispatchers.IO) {
                                                TraktDatabaseHelper(appContext).use { dbHelper ->
                                                    when (isInWatched) {
                                                        true -> {
                                                            episodes.forEach { episode ->
                                                                dbHelper.removeEpisodeFromHistory(tvShowId, seasonNumber, episode.episodeNumber)
                                                                dbHelper.removeEpisodeFromWatched(tvShowId, seasonNumber, episode.episodeNumber)
                                                            }
                                                            isInWatched = false
                                                        }
                                                        false -> {
                                                            episodes.forEach { episode ->
                                                                dbHelper.addEpisodeToHistory(tvShowName, traktId, tvShowId, "episode", seasonNumber, episode.episodeNumber, currentDateTime)
                                                                dbHelper.addEpisodeToWatched(traktId, tvShowId, seasonNumber, episode.episodeNumber, currentDateTime)
                                                            }
                                                            dbHelper.addEpisodeToWatchedTable(tvShowId, traktId, "show", tvShowName, currentDateTime)
                                                            isInWatched = true
                                                        }
                                                    }
                                                }
                                                withContext(Dispatchers.Main) {
                                                    if (!isAdded) return@withContext
                                                    Toast.makeText(context, if (!isInWatched) R.string.episodes_removed else R.string.episodes_added, Toast.LENGTH_SHORT).show()
                                                    adapter.notifyDataSetChanged()
                                                    requireActivity().invalidateOptionsMenu()
                                                }
                                            }
                                        } else {
                                            activity?.runOnUiThread {
                                                Toast.makeText(context, responseMsg, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            })
                            true
                        } else {
                            false
                        }
                    }

                    R.id.action_watched_simkl -> {
                        val adapter = binding.episodeRecyclerView.adapter as EpisodeAdapter?
                        if (adapter != null) {
                            val token = simklAccessToken
                            val ctx = context
                            if (token.isNullOrEmpty() || ctx == null) {
                                Toast.makeText(context, R.string.simkl_login_required_1, Toast.LENGTH_SHORT).show()
                                return true
                            }
                            val episodes = adapter.episodes
                            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH)
                            sdf.timeZone = TimeZone.getTimeZone("UTC")
                            val currentDateTime = sdf.format(Date())

                            val episodesArray = JSONArray()
                            episodes.forEach { episode ->
                                episodesArray.put(JSONObject().apply {
                                    put("number", episode.episodeNumber)
                                    if (!isInSimklWatched) {
                                        put("watched_at", currentDateTime)
                                    }
                                })
                            }

                            val seasonObj = JSONObject().apply {
                                put("number", seasonNumber)
                                put("episodes", episodesArray)
                            }

                            val showsObject = JSONObject().apply {
                                put("shows", JSONArray().put(JSONObject().apply {
                                    if (!isInSimklWatched && tvShowName.isNotEmpty()) {
                                        put("title", tvShowName)
                                    }
                                    put("ids", JSONObject().apply { put("tmdb", tvShowId) })
                                    put("seasons", JSONArray().put(seasonObj))
                                }))
                            }

                            val wasWatched = isInSimklWatched
                            val simklSync = SimklSync(simklAccessToken!!, requireContext())
                            val endPoint = if (wasWatched) "sync/history/remove" else "sync/history"
                            simklSync.post(endPoint, showsObject, object : Callback {
                                override fun onFailure(call: Call, e: IOException) {
                                    activity?.runOnUiThread {
                                        Toast.makeText(context, getString(R.string.failed_to_sync, "history"), Toast.LENGTH_SHORT).show()
                                    }
                                }

                                override fun onResponse(call: Call, response: Response) {
                                    val isSuccess = response.isSuccessful
                                    val msg = response.message
                                    response.close()
                                    if (isSuccess) {
                                        CoroutineScope(Dispatchers.IO).launch {
                                            val appCtx = context?.applicationContext ?: return@launch
                                            SimklDatabaseHelper(appCtx).use { simklDb ->
                                                if (wasWatched) {
                                                    simklDb.removeSeasonFromWatched(tvShowId, seasonNumber)
                                                } else {
                                                    episodes.forEach { episode ->
                                                        simklDb.addEpisodeToWatched(
                                                            0,
                                                            tvShowId,
                                                            seasonNumber,
                                                            episode.episodeNumber,
                                                            currentDateTime
                                                        )
                                                    }
                                                }
                                            }
                                            withContext(Dispatchers.Main) {
                                                if (!isAdded) return@withContext
                                                isInSimklWatched = !wasWatched
                                                adapter.refreshSimklWatchedState()
                                                requireActivity().invalidateOptionsMenu()
                                                Toast.makeText(
                                                    context,
                                                    if (wasWatched) R.string.episodes_removed else R.string.episodes_added,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    } else {
                                        activity?.runOnUiThread {
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            })
                            true
                        } else {
                            false
                        }
                    }

                    R.id.action_watched -> {
                        val adapter = binding.episodeRecyclerView.adapter as EpisodeAdapter?
                        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                            .format(Calendar.getInstance().time)
                        if (adapter != null) {
                            val isGroup = arguments?.getBoolean("isGroup", false) ?: false
                            val episodes = adapter.episodes
                            val db = MovieDatabaseHelper(requireContext())
                            var allEpisodesInDatabase = true
                            for (episode in episodes) {
                                val sNum = if (isGroup) episode.seasonNumber else currentTabNumber
                                if (!db.isEpisodeInDatabase(tvShowId, sNum, listOf(episode.episodeNumber))) {
                                    allEpisodesInDatabase = false
                                    break
                                }
                            }
                            if (!allEpisodesInDatabase) {
                                for (episode in episodes) {
                                    val sNum = if (isGroup) episode.seasonNumber else currentTabNumber
                                    if (!db.isEpisodeInDatabase(tvShowId, sNum, listOf(episode.episodeNumber))) {
                                        db.addEpisodeNumber(tvShowId, sNum, listOf(episode.episodeNumber), currentDate)
                                    }
                                }
                                Toast.makeText(requireContext(), R.string.episodes_added, Toast.LENGTH_SHORT).show()
                            } else {
                                for (episode in episodes) {
                                    val sNum = if (isGroup) episode.seasonNumber else currentTabNumber
                                    db.removeEpisodeNumber(tvShowId, sNum, listOf(episode.episodeNumber))
                                }
                                Toast.makeText(requireContext(), R.string.episodes_removed, Toast.LENGTH_SHORT).show()
                            }
                            adapter.updateEpisodes(episodes)
                            adapter.notifyDataSetChanged()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun loadSeasonDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.defaultMessage.root.visibility = View.GONE
            binding.shimmerFrameLayout1.visibility = View.VISIBLE
            binding.shimmerFrameLayout1.startShimmer()

            try {
                val isGroup = arguments?.getBoolean("isGroup", false) ?: false

                if (isGroup) {
                    val groupEpisodesJson = arguments?.getString("groupEpisodesJson", "[]") ?: "[]"
                    val episodesArray = JSONArray(groupEpisodesJson)
                    val episodes = mutableListOf<com.wirelessalien.android.moviedb.data.Episode>()
                    for (i in 0 until episodesArray.length()) {
                        val epObj = episodesArray.optJSONObject(i)
                        if (epObj != null) {
                            episodes.add(
                                com.wirelessalien.android.moviedb.data.Episode(
                                    id = epObj.optInt("id"),
                                    airDate = epObj.optString("air_date", ""),
                                    episodeNumber = epObj.optInt("episode_number"),
                                    seasonNumber = epObj.optInt("season_number"),
                                    name = epObj.optString("name", ""),
                                    overview = epObj.optString("overview", ""),
                                    runtime = epObj.optInt("runtime", 0),
                                    posterPath = epObj.optString("still_path", ""),
                                    voteAverage = epObj.optDouble("vote_average", 0.0)
                                )
                            )
                        }
                    }

                    val adapter = EpisodeAdapter(
                        requireContext(),
                        episodes,
                        seasonNumber,
                        tvShowName,
                        tvShowId,
                        traktId,
                        tmdbObject
                    )
                    binding.episodeRecyclerView.layoutManager = LinearLayoutManager(requireContext())
                    binding.episodeRecyclerView.adapter = adapter
                    binding.episodeRecyclerView.visibility = View.VISIBLE
                    binding.defaultMessage.root.visibility = View.GONE
                } else {
                    val tvSeasonDetails = TVSeasonDetails(tvShowId, seasonNumber, requireContext())
                    val seasonDetails = tvSeasonDetails.fetchSeasonDetails()

                    if (seasonDetails != null) {
                        val adapter = EpisodeAdapter(
                            requireContext(),
                            seasonDetails.episodes,
                            seasonNumber,
                            tvShowName,
                            tvShowId,
                            traktId,
                            tmdbObject
                        )
                        binding.episodeRecyclerView.layoutManager = LinearLayoutManager(requireContext())
                        binding.episodeRecyclerView.adapter = adapter
                        binding.episodeRecyclerView.visibility = View.VISIBLE
                        binding.defaultMessage.root.visibility = View.GONE
                    } else {
                        if (seasonNumber == 0) {
                            binding.defaultMessage.root.visibility = View.VISIBLE
                            binding.episodeRecyclerView.visibility = View.GONE
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (!isAdded) return@launch
                binding.episodeRecyclerView.visibility = View.GONE
            } finally {
                if (isAdded) {
                    binding.shimmerFrameLayout1.stopShimmer()
                    binding.shimmerFrameLayout1.visibility = View.GONE
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        activityBinding.viewPager.unregisterOnPageChangeCallback(pageChangeCallback)
    }
}