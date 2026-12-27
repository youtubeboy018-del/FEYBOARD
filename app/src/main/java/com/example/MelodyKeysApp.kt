package com.example

import android.app.Application
import com.example.audio.MelodyRecorder
import com.example.audio.SoundSynthEngine
import com.example.data.AppDatabase
import com.example.data.MelodyRepository
import com.example.data.SettingsStore

class AppContainer(app: Application) {
    val settingsStore = SettingsStore(app)
    val database = AppDatabase.getInstance(app)
    val melodyRepository = MelodyRepository(database.savedMelodyDao())
    val soundSynth = SoundSynthEngine()
    val melodyRecorder = MelodyRecorder()
}

class MelodyKeysApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        container.soundSynth.release()
        super.onTerminate()
    }
}
