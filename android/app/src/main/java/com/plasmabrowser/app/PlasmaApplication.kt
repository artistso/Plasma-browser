package com.plasmabrowser.app

import android.app.Application
import android.webkit.WebView

class PlasmaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
    }
}
