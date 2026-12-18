package com.aero.travel

import android.app.Application
import com.aero.travel.di.AeroAppContainer
import com.aero.travel.di.DefaultAeroAppContainer

class AeroApplication : Application() {
    lateinit var container: AeroAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAeroAppContainer(applicationContext = this)
    }
}
