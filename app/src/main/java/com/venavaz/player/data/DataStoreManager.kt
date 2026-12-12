package com.venavaz.player.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "venavaz_settings")

enum class MediaItemType { LOCAL_AUDIO, LOCAL_VIDEO, ONLINE_URL }

enum class SubtitleFontSize { SMALL, LARGE, EXTRA_LARGE }

data class PlaylistEntry(
    val id: String,
    val title: String,
    val uri: String,
    val type: MediaItemType
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("uri", uri)
        put("type", type.name)
    }

    companion object {
        fun fromJson(o: JSONObject): PlaylistEntry = PlaylistEntry(
            id = o.getString("id"),
            title = o.getString("title"),
            uri = o.getString("uri"),
            type = MediaItemType.valueOf(o.getString("type"))
        )
    }
}

data class Playlist(
    val id: String,
    val name: String,
    val entries: List<PlaylistEntry>,
    val repeatMode: Int = 0,
    val shuffleEnabled: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("repeatMode", repeatMode)
        put("shuffleEnabled", shuffleEnabled)
        put("entries", JSONArray().apply { entries.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): Playlist = Playlist(
            id = o.getString("id"),
            name = o.getString("name"),
            entries = run {
                val arr = o.optJSONArray("entries")
                if (arr == null) emptyList()
                else (0 until arr.length()).map { PlaylistEntry.fromJson(arr.getJSONObject(it)) }
            },
            repeatMode = o.optInt("repeatMode", 0),
            shuffleEnabled = o.optBoolean("shuffleEnabled", false)
        )
    }
}

/**
 * DataStoreManager — perzist settings for Venavaz:
 *  - Playlists (hybrid: local audio / local video / online URLs)
 *  - Saved online streams
 *  - Repeat/Shuffle mode per playlist
 *  - Seek increment (5/10/15/30/60 s, default 10)
 *  - Picture-in-Picture toggle (default OFF)
 *  - Subtitle font size (Small / Large / Extra Large, default Large)
 */
class DataStoreManager(private val context: Context) {

    private object Keys {
        val PLAYLISTS = stringPreferencesKey("playlists_json")
        val SAVED_STREAMS = stringPreferencesKey("saved_streams_json")
        val SEEk_INCREMENT_SECONDS = intPreferencesKey("seek_increment_seconds")
        val PICTURE_IN_PICTURE_ENABLED = booleanPreferencesKey("pip_enabled")
        val SUBTITLE_FONT_SIZE = stringPreferencesKey("subtitle_font_size")
        val LAST_RESUME_URI = stringPreferencesKey("last_resume_uri")
        val LAST_RESUME_MS = longPreferencesKey("last_resume_ms")
    }

    // ---------- Playlists ----------
    val playlists: Flow<List<Playlist>> = context.dataStore.data.map { prefs ->
        parsePlaylists(prefs[Keys.PLAYLISTS])
    }

    suspend fun savePlaylist(playlist: Playlist) {
        context.dataStore.edit { prefs ->
            val current = parsePlaylists(prefs[Keys.PLAYLISTS]).toMutableList()
            val idx = current.indexOfFirst { it.id == playlist.id }
            if (idx >= 0) current[idx] = playlist else current.add(playlist)
            prefs[Keys.PLAYLISTS] = encodePlaylists(current)
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        context.dataStore.edit { prefs ->
            val current = parsePlaylists(prefs[Keys.PLAYLISTS]).filter { it.id != playlistId }
            prefs[Keys.PLAYLISTS] = encodePlaylists(current)
        }
    }

    suspend fun updatePlaylistMode(playlistId: String, repeatMode: Int, shuffleEnabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = parsePlaylists(prefs[Keys.PLAYLISTS]).map {
                if (it.id == playlistId) it.copy(repeatMode = repeatMode, shuffleEnabled = shuffleEnabled) else it
            }
            prefs[Keys.PLAYLISTS] = encodePlaylists(current)
        }
    }

    // ---------- Saved online streams ----------
    val savedStreams: Flow<List<PlaylistEntry>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SAVED_STREAMS] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { PlaylistEntry.fromJson(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    suspend fun addSavedStream(entry: PlaylistEntry) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val arr = JSONArray(prefs[Keys.SAVED_STREAMS].orEmpty())
                (0 until arr.length()).map { PlaylistEntry.fromJson(arr.getJSONObject(it)) }.toMutableList()
            }.getOrDefault(mutableListOf())
            if (current.none { it.id == entry.id }) current.add(entry)
            prefs[Keys.SAVED_STREAMS] = JSONArray().apply { current.forEach { put(it.toJson()) } }.toString()
        }
    }

    suspend fun removeSavedStream(entryId: String) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                val arr = JSONArray(prefs[Keys.SAVED_STREAMS].orEmpty())
                (0 until arr.length()).map { PlaylistEntry.fromJson(arr.getJSONObject(it)) }
            }.getOrDefault(emptyList())
            prefs[Keys.SAVED_STREAMS] = JSONArray().apply {
                current.filter { it.id != entryId }.forEach { put(it.toJson()) }
            }.toString()
        }
    }

    // ---------- Seek increment ----------
    val seekIncrementSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.SEEk_INCREMENT_SECONDS] ?: 10
    }

    suspend fun setSeekIncrement(seconds: Int) {
        context.dataStore.edit { it[Keys.SEEk_INCREMENT_SECONDS] = seconds }
    }

    // ---------- PiP ----------
    val pictureInPictureEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PICTURE_IN_PICTURE_ENABLED] ?: false
    }

    suspend fun setPictureInPictureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PICTURE_IN_PICTURE_ENABLED] = enabled }
    }

    // ---------- Subtitle font size ----------
    val subtitleFontSize: Flow<SubtitleFontSize> = context.dataStore.data.map { prefs ->
        runCatching { SubtitleFontSize.valueOf(prefs[Keys.SUBTITLE_FONT_SIZE].orEmpty()) }
            .getOrDefault(SubtitleFontSize.LARGE)
    }

    suspend fun setSubtitleFontSize(size: SubtitleFontSize) {
        context.dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = size.name }
    }

    // ---------- Resume playback (last position) ----------
    suspend fun saveResume(uri: String?, positionMs: Long) {
        context.dataStore.edit { prefs ->
            if (uri != null) prefs[Keys.LAST_RESUME_URI] = uri
            prefs[Keys.LAST_RESUME_MS] = positionMs
        }
    }

    suspend fun loadResume(): Pair<String?, Long> {
        val prefs = context.dataStore.data.first()
        return prefs[Keys.LAST_RESUME_URI] to (prefs[Keys.LAST_RESUME_MS] ?: 0L)
    }

    // ---------- private helpers ----------
    private fun parsePlaylists(raw: String?): List<Playlist> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Playlist.fromJson(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    private fun encodePlaylists(playlists: List<Playlist>): String =
        JSONArray().apply { playlists.forEach { put(it.toJson()) } }.toString()
}
