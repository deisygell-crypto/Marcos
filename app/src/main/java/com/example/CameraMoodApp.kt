package com.example

import android.app.Application
import com.example.cameramood.data.CameraPrefsStore
import com.example.cameramood.data.PhotoStorage
import com.example.cameramood.engine.PortraitBokehEngine

class CameraMoodApp : Application() {
    lateinit var prefsStore: CameraPrefsStore
        private set
    lateinit var photoStorage: PhotoStorage
        private set
    lateinit var bokehEngine: PortraitBokehEngine
        private set

    override fun onCreate() {
        super.onCreate()
        prefsStore = CameraPrefsStore(this)
        photoStorage = PhotoStorage(this)
        bokehEngine = PortraitBokehEngine()
    }
}
