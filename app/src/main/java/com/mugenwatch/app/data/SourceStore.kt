package com.mugenwatch.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mugenwatch.app.data.model.EnabledSource
import com.mugenwatch.app.data.model.SourceDefinitionDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.sourceDataStore by preferencesDataStore(name = "mugen_sources")

class SourceStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val key = stringPreferencesKey("enabled_sources")

    val sources: Flow<List<EnabledSource>> = context.sourceDataStore.data.map { prefs ->
        val raw = prefs[key] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<EnabledSource>>(raw) }
            .getOrDefault(emptyList())
            .sortedBy { it.order }
    }

    suspend fun syncDefaults(definitions: List<SourceDefinitionDto>) {
        context.sourceDataStore.edit { prefs ->
            val existing = prefs[key]?.let {
                runCatching { json.decodeFromString<List<EnabledSource>>(it) }.getOrDefault(emptyList())
            } ?: emptyList()

            val byId = existing.associateBy { it.id }
            val merged = definitions.mapIndexed { index, definition ->
                val current = byId[definition.id]
                EnabledSource(
                    id = definition.id,
                    name = definition.name,
                    language = definition.language,
                    baseUrl = current?.baseUrl ?: definition.defaultBaseUrl,
                    enabled = current?.enabled ?: false,
                    order = current?.order ?: index
                )
            }
            prefs[key] = json.encodeToString(merged.sortedBy { it.order })
        }
    }

    suspend fun setEnabled(sourceId: String, enabled: Boolean) {
        update { list -> list.map { if (it.id == sourceId) it.copy(enabled = enabled) else it } }
    }

    suspend fun updateBaseUrl(sourceId: String, baseUrl: String) {
        update { list -> list.map { if (it.id == sourceId) it.copy(baseUrl = baseUrl.trim()) else it } }
    }

    suspend fun moveUp(sourceId: String) {
        update { list ->
            val mutable = list.sortedBy { it.order }.toMutableList()
            val index = mutable.indexOfFirst { it.id == sourceId }
            if (index <= 0) return@update list
            val item = mutable.removeAt(index)
            mutable.add(index - 1, item)
            mutable.mapIndexed { i, source -> source.copy(order = i) }
        }
    }

    suspend fun moveDown(sourceId: String) {
        update { list ->
            val mutable = list.sortedBy { it.order }.toMutableList()
            val index = mutable.indexOfFirst { it.id == sourceId }
            if (index < 0 || index >= mutable.lastIndex) return@update list
            val item = mutable.removeAt(index)
            mutable.add(index + 1, item)
            mutable.mapIndexed { i, source -> source.copy(order = i) }
        }
    }

    private suspend fun update(transform: (List<EnabledSource>) -> List<EnabledSource>) {
        context.sourceDataStore.edit { prefs ->
            val current = prefs[key]?.let {
                runCatching { json.decodeFromString<List<EnabledSource>>(it) }.getOrDefault(emptyList())
            } ?: emptyList()
            prefs[key] = json.encodeToString(transform(current))
        }
    }
}
