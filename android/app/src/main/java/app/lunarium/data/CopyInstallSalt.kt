package app.lunarium.data

import android.content.Context
import java.security.SecureRandom

/**
 * Generates and persists a random per-install salt used by `CopySeed.personSeed`
 * when no birth date is configured. Uses zero device IDs and zero network calls.
 */
object CopyInstallSalt {
    const val PREFS_NAME = "lunarium_copy_core_v1"
    const val KEY_INSTALL_SALT = "install_salt"

    private val random = SecureRandom()

    @Synchronized
    fun get(context: Context): Long {
        val prefs = (context.applicationContext ?: context)
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_INSTALL_SALT)) {
            val saved = prefs.getLong(KEY_INSTALL_SALT, 0L)
            if (saved != 0L) return saved
        }
        var salt = 0L
        while (salt == 0L) {
            salt = random.nextLong()
        }
        prefs.edit().putLong(KEY_INSTALL_SALT, salt).apply()
        return salt
    }
}
