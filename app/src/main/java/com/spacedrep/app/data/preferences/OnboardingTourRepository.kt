package com.spacedrep.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.tourDataStore: DataStore<Preferences> by preferencesDataStore(name = "spacedrep_onboarding_tour")

data class OnboardingTourPreferences(
    val hasCompletedOrSkippedTour: Boolean = false,
    val initialized: Boolean = false
)

interface OnboardingTourRepository {
    val tourPreferencesFlow: Flow<OnboardingTourPreferences>
    suspend fun getTourPreferences(): OnboardingTourPreferences
    suspend fun markTourCompleted()
    suspend fun markTourSkipped()
    suspend fun initializeForExistingInstallIfNeeded(isExistingUser: Boolean)
}

class OnboardingTourPreferencesRepository(
    private val context: Context
) : OnboardingTourRepository {

    private object Keys {
        val HAS_COMPLETED_OR_SKIPPED = booleanPreferencesKey("has_completed_or_skipped_tour")
        val INITIALIZED = booleanPreferencesKey("tour_migration_initialized")
    }

    override val tourPreferencesFlow: Flow<OnboardingTourPreferences> = context.tourDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            OnboardingTourPreferences(
                hasCompletedOrSkippedTour = prefs[Keys.HAS_COMPLETED_OR_SKIPPED] ?: false,
                initialized = prefs[Keys.INITIALIZED] ?: false
            )
        }

    override suspend fun getTourPreferences(): OnboardingTourPreferences = tourPreferencesFlow.first()

    override suspend fun markTourCompleted() {
        context.tourDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_OR_SKIPPED] = true
            prefs[Keys.INITIALIZED] = true
        }
    }

    override suspend fun markTourSkipped() {
        context.tourDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_OR_SKIPPED] = true
            prefs[Keys.INITIALIZED] = true
        }
    }

    /**
     * Upgrade protection: Users updating from v1.1.0 (who already have topics, review logs,
     * stored settings, or legacy completed_onboarding flag) must NOT be forced through the v1.2.0 tour.
     */
    override suspend fun initializeForExistingInstallIfNeeded(isExistingUser: Boolean) {
        context.tourDataStore.edit { prefs ->
            val alreadyInitialized = prefs[Keys.INITIALIZED] ?: false
            if (!alreadyInitialized) {
                prefs[Keys.INITIALIZED] = true
                if (isExistingUser && prefs[Keys.HAS_COMPLETED_OR_SKIPPED] == null) {
                    prefs[Keys.HAS_COMPLETED_OR_SKIPPED] = true
                } else if (prefs[Keys.HAS_COMPLETED_OR_SKIPPED] == null) {
                    prefs[Keys.HAS_COMPLETED_OR_SKIPPED] = false
                }
            }
        }
    }
}
