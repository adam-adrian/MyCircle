package id.halaqohku.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class AttendanceCompletionMode(val label: String) {
    PER_SESI("Per Sesi"),
    SEMUA_SANTRI("Semua Santri")
}

data class AppSettings(
    val session1Name: String = DEFAULT_SESSION_1,
    val session2Name: String = DEFAULT_SESSION_2,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val attendanceCompletionMode: AttendanceCompletionMode = AttendanceCompletionMode.PER_SESI
) {
    fun nameForSession(session: Int): String = if (session == 1) session1Name else session2Name

    companion object {
        const val DEFAULT_SESSION_1 = "Halqoh Subuh"
        const val DEFAULT_SESSION_2 = "Halqoh Dhuha"
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readSettings(): AppSettings {
        val s1 = prefs.getString(KEY_SESSION_1, AppSettings.DEFAULT_SESSION_1)
            ?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_SESSION_1
        val s2 = prefs.getString(KEY_SESSION_2, AppSettings.DEFAULT_SESSION_2)
            ?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_SESSION_2
        val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        val completionName = prefs.getString(
            KEY_ATTENDANCE_COMPLETION_MODE,
            AttendanceCompletionMode.PER_SESI.name
        )
        val completionMode = AttendanceCompletionMode.entries.firstOrNull { it.name == completionName }
            ?: AttendanceCompletionMode.PER_SESI
        return AppSettings(
            session1Name = s1,
            session2Name = s2,
            themeMode = mode,
            attendanceCompletionMode = completionMode
        )
    }

    fun updateSessionName(session: Int, rawName: String) {
        val clean = rawName.trim()
        val fallback = if (session == 1) AppSettings.DEFAULT_SESSION_1 else AppSettings.DEFAULT_SESSION_2
        val finalName = clean.ifEmpty { fallback }
        val key = if (session == 1) KEY_SESSION_1 else KEY_SESSION_2
        prefs.edit().putString(key, finalName).apply()
        _settings.value = readSettings()
    }

    fun updateThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = readSettings()
    }

    fun updateAttendanceCompletionMode(mode: AttendanceCompletionMode) {
        prefs.edit().putString(KEY_ATTENDANCE_COMPLETION_MODE, mode.name).apply()
        _settings.value = readSettings()
    }

    companion object {
        private const val PREFS_NAME = "halaqohku_prefs"
        private const val KEY_SESSION_1 = "session_1_name"
        private const val KEY_SESSION_2 = "session_2_name"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ATTENDANCE_COMPLETION_MODE = "attendance_completion_mode"
    }
}
