package com.centimusic.player.data.repository

import com.centimusic.player.data.database.HistoryDao
import com.centimusic.player.data.database.ListenEntity
import com.centimusic.player.data.database.PlayHistoryEntity
import com.centimusic.player.data.database.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HistoryRepository(private val dao: HistoryDao) {
    val recentSearches: Flow<List<String>> = dao.observeSearches().map { rows -> rows.map { it.query } }
    val recentlyPlayedIds: Flow<List<String>> = dao.observeRecentlyPlayed().map { rows -> rows.map { it.mediaId } }
    /** Play count per media id. */
    val playCounts: Flow<Map<String, Int>> = dao.observeAllPlays().map { rows -> rows.associate { it.mediaId to it.playCount } }

    /** When each media id was last played. */
    val lastPlayed: Flow<Map<String, Long>> = dao.observeAllPlays().map { rows -> rows.associate { it.mediaId to it.playedAt } }

    /** Songs played at least twice, most played first. */
    val mostPlayedIds: Flow<List<String>> = dao.observeMostPlayed().map { rows -> rows.map { it.mediaId } }

    suspend fun recordSearch(query: String) {
        val q = query.trim()
        if (q.length >= 2) dao.upsertSearch(SearchHistoryEntity(q, System.currentTimeMillis()))
    }

    suspend fun deleteSearch(query: String) = dao.deleteSearch(query)
    suspend fun clearSearches() = dao.clearSearches()

    suspend fun recordPlay(mediaId: String) {
        val now = System.currentTimeMillis()
        val count = dao.playEntry(mediaId)?.playCount ?: 0
        dao.upsertPlay(PlayHistoryEntity(mediaId, now, count + 1))
        dao.insertListen(ListenEntity(mediaId = mediaId, playedAt = now))
        dao.pruneListens(now - 60L * 24 * 60 * 60 * 1000)
    }

    /** Every play since [sinceMs]. */
    fun listensSince(sinceMs: Long): Flow<List<ListenEntity>> = dao.observeListensSince(sinceMs)
}
