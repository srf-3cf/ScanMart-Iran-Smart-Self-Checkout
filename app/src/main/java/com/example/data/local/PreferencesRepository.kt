package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.IranStore
import com.example.util.AppLanguage
import com.example.util.CurrencyUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.scanMartDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "scanmart_iran_prefs",
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.FA,
    val currency: CurrencyUnit = CurrencyUnit.TOMAN,
    val usePersianDigits: Boolean = true,
    val darkMode: Boolean = false,
    val selectedStore: IranStore = IranStore.OFOGH_KOUROSH,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SELECTED_STORE = stringPreferencesKey("selected_store")
    }

    val preferences: Flow<UserPreferences> = context.scanMartDataStore.data.map { prefs ->
        val language = when (prefs[Keys.LANGUAGE]) {
            AppLanguage.EN.code -> AppLanguage.EN
            else -> AppLanguage.FA
        }
        val currency = when (prefs[Keys.CURRENCY]) {
            CurrencyUnit.RIAL.name -> CurrencyUnit.RIAL
            else -> CurrencyUnit.TOMAN
        }
        UserPreferences(
            language = language,
            currency = currency,
            usePersianDigits = prefs[Keys.PERSIAN_DIGITS] ?: (language == AppLanguage.FA),
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            selectedStore = IranStore.fromId(prefs[Keys.SELECTED_STORE]),
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
            prefs[Keys.PERSIAN_DIGITS] = (language == AppLanguage.FA)
        }
    }

    suspend fun setCurrency(currency: CurrencyUnit) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.CURRENCY] = currency.name
        }
    }

    suspend fun setUsePersianDigits(enabled: Boolean) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.PERSIAN_DIGITS] = enabled
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setSelectedStore(store: IranStore) {
        context.scanMartDataStore.edit { prefs ->
            prefs[Keys.SELECTED_STORE] = store.id
        }
    }
}
