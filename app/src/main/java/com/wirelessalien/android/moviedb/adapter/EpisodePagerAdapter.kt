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
package com.wirelessalien.android.moviedb.adapter

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class EpisodePagerAdapter(fragmentActivity: FragmentActivity) :
    FragmentStateAdapter(fragmentActivity) {
    private data class EpisodeItem(val id: Long, val key: String?, val fragment: Fragment)

    private val items: MutableList<EpisodeItem> = ArrayList()
    private var nextId = 0L

    override fun createFragment(position: Int): Fragment {
        return items[position].fragment
    }

    override fun getItemCount(): Int {
        return items.size
    }

    override fun getItemId(position: Int): Long {
        return items[position].id
    }

    override fun containsItem(itemId: Long): Boolean {
        return items.any { it.id == itemId }
    }

    fun setFragments(entries: List<Pair<String, Fragment>>) {
        if (items.size == entries.size && items.indices.all { items[it].key == entries[it].first }) {
            return
        }
        val existingIds = items.mapNotNull { item ->
            item.key?.let { it to item.id }
        }.toMap()
        items.clear()
        entries.forEach { (key, fragment) ->
            val id = existingIds[key] ?: nextId++
            items.add(EpisodeItem(id, key, fragment))
        }
        notifyDataSetChanged()
    }

    fun addFragment(fragment: Fragment, position: Int) {
        val entry = EpisodeItem(nextId++, null, fragment)
        if (position < 0 || position > items.size) {
            items.add(entry)
        } else {
            items.add(position, entry)
        }
        notifyDataSetChanged()
    }

    fun clearFragments() {
        items.clear()
        notifyDataSetChanged()
    }
}
