package com.smashsus.gambitlab

import android.app.Application
import com.smashsus.gambitlab.data.AppGraph

class GambitLabApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
