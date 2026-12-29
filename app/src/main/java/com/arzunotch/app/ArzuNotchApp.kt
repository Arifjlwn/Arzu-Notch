package com.arzunotch.app

import android.app.Application
import com.arzunotch.app.features.island.IslandController

class ArzuNotchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        IslandController.viewModel.ensureLoaded(this)
    }
}