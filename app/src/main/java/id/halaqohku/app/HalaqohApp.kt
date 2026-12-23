package id.halaqohku.app

import android.app.Application
import id.halaqohku.app.data.AppPreferences
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.data.db.HalaqohDatabase

class HalaqohApp : Application() {
    val database: HalaqohDatabase by lazy { HalaqohDatabase.getInstance(this) }
    val repository: HalaqohRepository by lazy { HalaqohRepository(database) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
}
