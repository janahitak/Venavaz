package com.venavaz.player

import android.app.Application

class VenavazApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContextHolder.context = applicationContext
    }
}

object AppContextHolder {
    lateinit var context: android.content.Context
}
