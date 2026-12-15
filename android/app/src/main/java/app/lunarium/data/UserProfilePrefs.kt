package app.lunarium.data

import android.content.Context
import app.lunarium.R
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.OfflineCityMath

data class UserProfileState(
    val name: String = "",
    val birthYmd: String? = null,
    val cityId: String? = null,
)

/**
 * Single source of truth on `"lunarium_prefs"` for local-only user profile, synced `"birth_ymd"`,
 * and offline selected city. Zero network or location permissions.
 */
object UserProfilePrefs {
    private const val PREFS_NAME = "lunarium_prefs"
    private const val KEY_PROFILE_NAME = "profile_name"
    private const val KEY_BIRTH_YMD = "birth_ymd"
    private const val KEY_SELECTED_CITY_ID = "selected_city_id"

    @Volatile
    private var cachedCities: List<OfflineCity>? = null

    fun load(context: Context): UserProfileState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return UserProfileState(
            name = prefs.getString(KEY_PROFILE_NAME, "").orEmpty(),
            birthYmd = prefs.getString(KEY_BIRTH_YMD, null)?.takeIf { it.isNotBlank() },
            cityId = prefs.getString(KEY_SELECTED_CITY_ID, null)?.takeIf { it.isNotBlank() },
        )
    }

    fun saveName(context: Context, name: String): UserProfileState {
        val clean = name.take(40)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROFILE_NAME, clean)
            .apply()
        return load(context)
    }

    fun saveBirthYmd(context: Context, ymd: String?): UserProfileState {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (ymd.isNullOrBlank()) editor.remove(KEY_BIRTH_YMD) else editor.putString(KEY_BIRTH_YMD, ymd.trim())
        editor.apply()
        return load(context)
    }

    fun saveCityId(context: Context, cityId: String?): UserProfileState {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (cityId.isNullOrBlank()) editor.remove(KEY_SELECTED_CITY_ID) else editor.putString(KEY_SELECTED_CITY_ID, cityId.trim())
        editor.apply()
        return load(context)
    }

    fun loadCities(context: Context): List<OfflineCity> {
        cachedCities?.let { return it }
        val parsed = context.resources.openRawResource(R.raw.cities_v1).bufferedReader(Charsets.UTF_8).use { reader ->
            OfflineCityMath.parseCities(reader.lineSequence())
        }
        cachedCities = parsed
        return parsed
    }

    fun loadSelectedCity(context: Context): OfflineCity? {
        val id = load(context).cityId ?: return null
        return OfflineCityMath.findById(loadCities(context), id)
    }
}
