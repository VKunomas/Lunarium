package app.lunarium.data

import android.content.Context
import app.lunarium.R
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.OfflineCityMath
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.VerdictFocusLens

data class UserProfileState(
    val name: String = "",
    val birthYmd: String? = null,
    val cityId: String? = null,
    val pureAstronomy: Boolean = false,
    val defaultVerdictLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    val gender: ProfileGender = ProfileGender.UNSPECIFIED,
    val blueSpaceBackdrop: Boolean = false,
    val guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    val breathingVibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
    val tarotReadingStyle: TarotReadingStyle = TarotReadingStyle.ARCHETYPAL,
    val tarotTurnedAspect: Boolean = false,
    val perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    val welcomeCompleted: Boolean = false,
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
    private const val KEY_PURE_ASTRONOMY = "pure_astronomy"
    private const val KEY_DEFAULT_VERDICT_LENS = "default_verdict_lens"
    private const val KEY_PROFILE_GENDER = "profile_gender"
    private const val KEY_BLUE_SPACE_BACKDROP = "blue_space_backdrop"
    private const val KEY_BREATHING_VISUAL_THEME = "breathing_visual_theme"
    private const val KEY_GUIDANCE_VOICE = "guidance_voice"
    private const val KEY_BREATHING_VIBRATION = "breathing_vibration"
    private const val KEY_TAROT_READING_STYLE = "tarot_reading_style"
    private const val KEY_TAROT_STYLE_EXPLICIT = "tarot_style_explicit"
    private const val KEY_TAROT_TURNED_ASPECT = "tarot_turned_aspect"
    private const val KEY_TAROT_REVEALED_DAILY_YMD = "tarot_revealed_daily_ymd"
    private const val KEY_PERCEPTION_MODE = "perception_mode"
    private const val KEY_WELCOME_COMPLETED = "welcome_completed"
    private const val KEY_TELESCOPE_STABILIZER_HINT_SEEN = "telescope_stabilizer_hint_seen"
    private const val KEY_TELESCOPE_STAB_ENTRY_COUNT_V1 = "telescope_stabilizer_entry_count_v1"
    private const val KEY_TELESCOPE_STAB_DEEP_ZOOM_COUNT_V2 = "telescope_deep_zoom_count_v2"
    private const val KEY_TELESCOPE_STAB_TAPPED_V2 = "telescope_stabilizer_tapped_v2"
    private const val KEY_TELESCOPE_STAB_TAPPED_V1 = "telescope_stabilizer_tapped_v1"
    private const val KEY_OBSERVATORY_LAUNCH_COUNT_V1 = "observatory_icon_launch_count_v1"
    private const val KEY_OBSERVATORY_ICON_TAPPED_V1 = "observatory_icon_tapped_v1"

    @Volatile
    private var cachedCities: List<OfflineCity>? = null

    fun load(context: Context): UserProfileState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = PerceptionMode.fromKey(
            raw = prefs.getString(KEY_PERCEPTION_MODE, null),
            legacyPureAstronomy = prefs.getBoolean(KEY_PURE_ASTRONOMY, false),
        )
        return UserProfileState(
            name = prefs.getString(KEY_PROFILE_NAME, "").orEmpty(),
            birthYmd = prefs.getString(KEY_BIRTH_YMD, null)?.takeIf { it.isNotBlank() },
            cityId = prefs.getString(KEY_SELECTED_CITY_ID, null)?.takeIf { it.isNotBlank() },
            pureAstronomy = mode.isPureAstronomy,
            defaultVerdictLens = VerdictFocusLens.fromKey(prefs.getString(KEY_DEFAULT_VERDICT_LENS, null)),
            gender = ProfileGender.fromKey(prefs.getString(KEY_PROFILE_GENDER, null)),
            blueSpaceBackdrop = prefs.getBoolean(KEY_BLUE_SPACE_BACKDROP, false),
            guidanceVoice = GuidanceVoice.fromKey(prefs.getString(KEY_GUIDANCE_VOICE, null)),
            breathingVibration = BreathingVibrationLevel.fromKey(prefs.getString(KEY_BREATHING_VIBRATION, null)),
            tarotReadingStyle = TarotReadingStyle.fromKey(prefs.getString(KEY_TAROT_READING_STYLE, null)),
            tarotTurnedAspect = prefs.getBoolean(KEY_TAROT_TURNED_ASPECT, false),
            perceptionMode = mode,
            welcomeCompleted = prefs.getBoolean(KEY_WELCOME_COMPLETED, false),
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

    fun savePerceptionMode(context: Context, mode: PerceptionMode): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PERCEPTION_MODE, mode.key)
            .putBoolean(KEY_PURE_ASTRONOMY, mode.isPureAstronomy)
            .apply()
        return load(context)
    }

    fun savePureAstronomy(context: Context, enabled: Boolean): UserProfileState =
        savePerceptionMode(context, if (enabled) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM)

    fun saveWelcomeCompleted(context: Context, completed: Boolean): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WELCOME_COMPLETED, completed)
            .apply()
        return load(context)
    }

    fun saveDefaultVerdictLens(context: Context, lens: VerdictFocusLens): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DEFAULT_VERDICT_LENS, lens.key)
            .apply()
        return load(context)
    }

    fun saveGender(context: Context, gender: ProfileGender): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROFILE_GENDER, gender.key)
            .apply()
        return load(context)
    }

    fun saveBlueSpaceBackdrop(context: Context, enabled: Boolean): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BLUE_SPACE_BACKDROP, enabled)
            .apply()
        return load(context)
    }

    fun loadBreathingTheme(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BREATHING_VISUAL_THEME, "lunar_lotus")
            .orEmpty()
            .ifBlank { "lunar_lotus" }

    fun saveBreathingTheme(context: Context, themeId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BREATHING_VISUAL_THEME, themeId)
            .apply()
    }

    fun saveGuidanceVoice(context: Context, voice: GuidanceVoice): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GUIDANCE_VOICE, voice.key)
            .apply()
        return load(context)
    }

    fun loadBreathingVibration(context: Context): BreathingVibrationLevel =
        BreathingVibrationLevel.fromKey(
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_BREATHING_VIBRATION, null),
        )

    fun saveBreathingVibration(context: Context, level: BreathingVibrationLevel): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BREATHING_VIBRATION, level.key)
            .apply()
        return load(context)
    }

    fun loadTarotReadingStyle(context: Context): TarotReadingStyle =
        TarotReadingStyle.fromKey(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TAROT_READING_STYLE, null))

    fun loadEffectiveTarotStyle(context: Context, perceptionMode: PerceptionMode): TarotReadingStyle {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_TAROT_STYLE_EXPLICIT, false)) {
            return TarotReadingStyle.fromKey(prefs.getString(KEY_TAROT_READING_STYLE, null))
        }
        return if (perceptionMode == PerceptionMode.MYSTIC) TarotReadingStyle.MYSTIC else TarotReadingStyle.ARCHETYPAL
    }

    fun saveTarotReadingStyle(context: Context, style: TarotReadingStyle): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TAROT_READING_STYLE, style.key).putBoolean(KEY_TAROT_STYLE_EXPLICIT, true).apply()
        return load(context)
    }

    fun loadTarotTurnedAspect(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TAROT_TURNED_ASPECT, false)

    fun saveTarotTurnedAspect(context: Context, enabled: Boolean): UserProfileState {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TAROT_TURNED_ASPECT, enabled)
            .apply()
        return load(context)
    }

    fun loadTarotRevealedDailyYmd(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TAROT_REVEALED_DAILY_YMD, "")
            .orEmpty()

    fun saveTarotRevealedDailyYmd(context: Context, ymd: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TAROT_REVEALED_DAILY_YMD, ymd.trim())
            .apply()
    }

    fun isTelescopeStabilizerHintSeen(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TELESCOPE_STABILIZER_HINT_SEEN, false)

    fun markTelescopeStabilizerHintSeen(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TELESCOPE_STABILIZER_HINT_SEEN, true)
            .apply()
    }

    fun recordTelescopeStabilizerEntry(context: Context): Pair<Int, Boolean> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(KEY_TELESCOPE_STAB_ENTRY_COUNT_V1, 0) + 1
        val hasTapped = prefs.getBoolean(KEY_TELESCOPE_STAB_TAPPED_V1, false)
        prefs.edit().putInt(KEY_TELESCOPE_STAB_ENTRY_COUNT_V1, nextCount).apply()
        return nextCount to hasTapped
    }

    fun recordTelescopeDeepZoomEntry(context: Context): Pair<Int, Boolean> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(KEY_TELESCOPE_STAB_DEEP_ZOOM_COUNT_V2, 0) + 1
        val hasTapped = prefs.getBoolean(KEY_TELESCOPE_STAB_TAPPED_V2, false)
        prefs.edit().putInt(KEY_TELESCOPE_STAB_DEEP_ZOOM_COUNT_V2, nextCount).apply()
        return nextCount to hasTapped
    }

    fun markTelescopeStabilizerTapped(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_TELESCOPE_STAB_TAPPED_V2, false)) {
            prefs.edit().putBoolean(KEY_TELESCOPE_STAB_TAPPED_V2, true).apply()
        }
    }

    fun recordObservatoryIconLaunch(context: Context): Pair<Int, Boolean> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(KEY_OBSERVATORY_LAUNCH_COUNT_V1, 0) + 1
        val hasTapped = prefs.getBoolean(KEY_OBSERVATORY_ICON_TAPPED_V1, false)
        prefs.edit().putInt(KEY_OBSERVATORY_LAUNCH_COUNT_V1, nextCount).apply()
        return nextCount to hasTapped
    }

    fun markObservatoryIconTapped(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_OBSERVATORY_ICON_TAPPED_V1, false)) {
            prefs.edit().putBoolean(KEY_OBSERVATORY_ICON_TAPPED_V1, true).apply()
        }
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
