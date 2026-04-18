package de.schenkei.mobileterminal.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.hostDataStore: DataStore<Preferences>
        by preferencesDataStore(name = "host_prefs")

/**
 * Persistiert Host-Configs als JSON in DataStore. Fuer MVP ausreichend;
 * bei 50+ Hosts auf Room umstellen.
 *
 * Geheimes Material (Passphrases, Private-Keys) NICHT hier —
 * siehe [EncryptedKeyStore].
 */
class HostRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val KEY_HOSTS = stringPreferencesKey("hosts_json")

    val hosts: Flow<List<HostConfig>> = context.hostDataStore.data.map { prefs ->
        val raw = prefs[KEY_HOSTS] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<HostConfig>>(raw) }.getOrElse { emptyList() }
    }

    suspend fun save(hosts: List<HostConfig>) {
        val raw = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(HostConfig.serializer()), hosts)
        context.hostDataStore.edit { prefs ->
            prefs[KEY_HOSTS] = raw
        }
    }

    suspend fun upsert(host: HostConfig) {
        val current = currentOnce()
        val next = if (current.any { it.id == host.id }) {
            current.map { if (it.id == host.id) host else it }
        } else {
            current + host
        }
        save(next)
    }

    suspend fun delete(id: String) {
        save(currentOnce().filterNot { it.id == id })
    }

    private suspend fun currentOnce(): List<HostConfig> {
        var result: List<HostConfig> = emptyList()
        hosts.collect {
            result = it
            return@collect
        }
        return result
    }
}
