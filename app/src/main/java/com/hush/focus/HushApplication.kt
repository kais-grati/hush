package com.hush.focus

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.imageLoader
import com.hush.focus.app.AppContainer
import com.hush.focus.session.HushNotifications

class HushApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        HushNotifications.createChannels(this)
        container.initialize()
    }

    override fun newImageLoader(): ImageLoader = container.imageLoader
}
