package id.unsia.kasirku

import android.app.Application
import id.unsia.kasirku.util.StorePreferences

class KasirKuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        StorePreferences.applySavedTheme(this)
    }
}
