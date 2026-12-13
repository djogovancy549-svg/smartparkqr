package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.crypto.SmartParkCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.smartParkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "smartpark_prefs"
)

data class UserSessionPrefs(
    val loggedInPlate: String = "",
    val registeredMemberId: String = "",
    val appsScriptWebAppUrl: String = "",
    val adminPin: String = "123456",
    val secretKey: String = SmartParkCrypto.DEFAULT_LOCAL_SECRET,
    val profileName: String = "",
    val profilePhone: String = "",
    val profileEmail: String = "",
    val profilePhotoUri: String = "",
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LOGGED_IN_PLATE = stringPreferencesKey("logged_in_plate")
        val REGISTERED_MEMBER_ID = stringPreferencesKey("registered_member_id")
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_web_app_url")
        val ADMIN_PIN = stringPreferencesKey("admin_pin")
        val SECRET_KEY = stringPreferencesKey("secret_key")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_PHONE = stringPreferencesKey("profile_phone")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_PHOTO_URI = stringPreferencesKey("profile_photo_uri")
    }

    val prefsFlow: Flow<UserSessionPrefs> = context.smartParkDataStore.data.map { prefs ->
        UserSessionPrefs(
            loggedInPlate = prefs[Keys.LOGGED_IN_PLATE] ?: "",
            registeredMemberId = prefs[Keys.REGISTERED_MEMBER_ID] ?: "",
            appsScriptWebAppUrl = prefs[Keys.APPS_SCRIPT_URL] ?: "",
            adminPin = prefs[Keys.ADMIN_PIN] ?: "123456",
            secretKey = prefs[Keys.SECRET_KEY] ?: SmartParkCrypto.DEFAULT_LOCAL_SECRET,
            profileName = prefs[Keys.PROFILE_NAME] ?: "",
            profilePhone = prefs[Keys.PROFILE_PHONE] ?: "",
            profileEmail = prefs[Keys.PROFILE_EMAIL] ?: "",
            profilePhotoUri = prefs[Keys.PROFILE_PHOTO_URI] ?: "",
        )
    }

    suspend fun setLoggedInVehicle(plate: String, memberId: String = "") {
        context.smartParkDataStore.edit { prefs ->
            prefs[Keys.LOGGED_IN_PLATE] = SmartParkCrypto.formatPlateDisplay(plate)
            prefs[Keys.REGISTERED_MEMBER_ID] = memberId.trim().uppercase()
        }
    }

    suspend fun setRegisteredMemberId(memberId: String) {
        context.smartParkDataStore.edit { prefs ->
            prefs[Keys.REGISTERED_MEMBER_ID] = memberId.trim().uppercase()
        }
    }

    suspend fun clearPlateSession() {
        context.smartParkDataStore.edit { prefs ->
            prefs[Keys.LOGGED_IN_PLATE] = ""
            prefs[Keys.REGISTERED_MEMBER_ID] = ""
        }
    }

    suspend fun updateProfile(
        name: String,
        phone: String,
        email: String,
        photoUri: String,
    ) {
        context.smartParkDataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = name.trim()
            prefs[Keys.PROFILE_PHONE] = phone.trim()
            prefs[Keys.PROFILE_EMAIL] = email.trim()
            prefs[Keys.PROFILE_PHOTO_URI] = photoUri.trim()
        }
    }

    suspend fun updateServerConfig(
        appsScriptUrl: String,
        adminPin: String,
        secretKey: String,
    ) {
        context.smartParkDataStore.edit { prefs ->
            prefs[Keys.APPS_SCRIPT_URL] = appsScriptUrl.trim()
            if (adminPin.isNotBlank()) prefs[Keys.ADMIN_PIN] = adminPin.trim()
            if (secretKey.isNotBlank()) prefs[Keys.SECRET_KEY] = secretKey.trim()
        }
    }
}
