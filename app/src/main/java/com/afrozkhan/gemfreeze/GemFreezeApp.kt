package com.afrozkhan.gemfreeze

import android.app.Application
import com.afrozkhan.gemfreeze.core.TvAdbEngine
import com.afrozkhan.gemfreeze.core.TvFreezeController

class GemFreezeApp : Application() {
    lateinit var adbEngine: TvAdbEngine
        private set

    lateinit var controller: TvFreezeController
        private set

    override fun onCreate() {
        super.onCreate()
        adbEngine = TvAdbEngine(this)
        controller = TvFreezeController(adbEngine)
    }
}
