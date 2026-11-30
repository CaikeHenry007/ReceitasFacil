package com.receitasfacil.app

import android.app.Application

class ReceitasFacilApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
    }
}
