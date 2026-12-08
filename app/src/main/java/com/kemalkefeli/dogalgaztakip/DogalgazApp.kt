package com.kemalkefeli.dogalgaztakip

import android.app.Application

class DogalgazApp : Application() {
    lateinit var kapsayici: UygulamaKapsayici
        private set

    override fun onCreate() {
        super.onCreate()
        kapsayici = UygulamaKapsayici(this)
    }
}
