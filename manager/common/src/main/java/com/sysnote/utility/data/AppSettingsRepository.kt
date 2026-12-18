package com.sysnote.utility.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.sysnote.utility.data.settings.CompanionBridgeConfig
import com.sysnote.utility.data.settings.LegacyPreferences
import com.sysnote.utility.data.settings.PlatformPreferences
import com.sysnote.utility.data.settings.SettingsGroup
import com.sysnote.utility.data.settings.ThemePreferences
import com.sysnote.utility.data.settings.appPreferences
import com.sysnote.utility.data.settings.backgroundPreferences
import com.sysnote.utility.data.settings.bridgeConfig
import com.sysnote.utility.data.settings.cardPreferences
import com.sysnote.utility.data.settings.encryptCredentials
import com.sysnote.utility.data.settings.modulePreferences
import com.sysnote.utility.data.settings.platformPreferences
import com.sysnote.utility.data.settings.themePreferences
import com.sysnote.utility.domain.model.AppPreferences
import com.sysnote.utility.domain.model.BackgroundPreferences
import com.sysnote.utility.domain.model.CardPreferences
import com.sysnote.utility.domain.model.ModulePreferences
import com.sysnote.utility.domain.model.ProxyConfig
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer

class AppSettingsRepository(
    context: Context,
    applicationScope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(appContext, "settings"),
            SharedPreferencesMigration(appContext, "theme_prefs"),
            SharedPreferencesMigration(appContext, "card_settings"),
            SharedPreferencesMigration(appContext, "susfs_config"),
            SharedPreferencesMigration(appContext, "kernel_flash_prefs"),
        ),
        scope = CoroutineScope(
            applicationScope.coroutineContext + Dispatchers.IO,
        ),
        produceFile = { appContext.preferencesDataStoreFile("app_preferences") },
    )

    private val writes = Channel<(MutablePreferences) -> Unit>(Channel.UNLIMITED)

    @Volatile internal var snapshot: Preferences? = null
        private set
    private val initialLoad = applicationScope.async(Dispatchers.IO) {
        snapshot = dataStore.data.catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }.first()
    }

    init {
        applicationScope.launch(Dispatchers.IO) {
            for (write in writes) {
                try {
                    dataStore.edit { write(it) }
                } catch (error: IOException) {
                    Log.w("AppSettings", "Could not persist settings", error)
                }
            }
        }
    }

    suspend fun preload() = initialLoad.await()

    internal val app = group("manager_options", AppPreferences.serializer(), AppPreferences(), LegacyPreferences::appPreferences)
    internal val bridge = group("companion_bridge", CompanionBridgeConfig.serializer(), CompanionBridgeConfig(), LegacyPreferences::bridgeConfig)
    internal val modules = group("module_options", ModulePreferences.serializer(), ModulePreferences(), LegacyPreferences::modulePreferences)
    internal val platform = group("platform_options", PlatformPreferences.serializer(), PlatformPreferences(), LegacyPreferences::platformPreferences)
    internal val theme = group("theme_options", ThemePreferences.serializer(), ThemePreferences(), LegacyPreferences::themePreferences)
    val background = group("background_options", BackgroundPreferences.serializer(), BackgroundPreferences(), LegacyPreferences::backgroundPreferences)
    val cards = group("card_options", CardPreferences.serializer(), CardPreferences(), LegacyPreferences::cardPreferences)
    private val proxySettings = group("network_proxy", ProxyConfig.serializer(), ProxyConfig())

    val proxy: ProxyConfig get() = proxySettings.value

    suspend fun saveProxy(config: ProxyConfig) {
        val stored = withContext(Dispatchers.IO) { config.encryptCredentials() }
        proxySettings.update { stored }
    }

    fun <T : Any> group(
        name: String,
        serializer: KSerializer<T>,
        default: T,
        migrate: (LegacyPreferences.() -> T)? = null,
    ) = SettingsGroup(this, name, serializer, default, migrate)

    @Synchronized
    internal fun persist(key: Preferences.Key<String>, value: String, legacy: Set<Preferences.Key<*>> = emptySet()) {
        val write: (MutablePreferences) -> Unit = { prefs ->
            legacy.forEach { prefs.remove(it) }
            prefs[key] = value
        }
        snapshot = checkNotNull(snapshot).toMutablePreferences().apply(write)
        writes.trySend(write).getOrThrow()
    }

    private val sourcesKey = stringPreferencesKey("module_repository_sources")
    internal val repositorySources get() = snapshot?.get(sourcesKey)

    val developerOptionsEnabled: Boolean get() = platform.value.developerOptions
    val webDebuggingEnabled: Boolean get() = platform.value.webDebugging
    val autoSoftRebootFlashEnabled: Boolean get() = platform.value.autoSoftRebootFlash

    fun setDeveloperOptionsEnabled(enabled: Boolean) {
        platform.update { it.copy(developerOptions = enabled) }
    }

    fun setWebDebuggingEnabled(enabled: Boolean) {
        platform.update { it.copy(webDebugging = enabled) }
    }

    fun setAutoSoftRebootFlashEnabled(enabled: Boolean) {
        platform.update { it.copy(autoSoftRebootFlash = enabled) }
    }

    internal suspend fun saveRepositorySources(json: String) {
        dataStore.edit { it[sourcesKey] = json }
        synchronized(this) {
            snapshot = checkNotNull(snapshot).toMutablePreferences().apply { this[sourcesKey] = json }
        }
    }
}
