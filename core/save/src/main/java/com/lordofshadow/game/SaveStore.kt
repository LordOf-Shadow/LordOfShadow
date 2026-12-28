package com.lordofshadow.game

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.gameDataStore by preferencesDataStore(name = "lord_of_shadow_save")

class SaveStore(private val context: Context) {
    private val chapterKey = intPreferencesKey("last_chapter")
    private val checkpointKey = stringPreferencesKey("checkpoint")

    suspend fun save(chapter: Int, checkpoint: String) {
        context.gameDataStore.edit {
            it[chapterKey] = chapter
            it[checkpointKey] = checkpoint
        }
    }

    suspend fun load(): Pair<Int, String> {
        val prefs = context.gameDataStore.data.first()
        return (prefs[chapterKey] ?: 1) to (prefs[checkpointKey] ?: "start")
    }
}
