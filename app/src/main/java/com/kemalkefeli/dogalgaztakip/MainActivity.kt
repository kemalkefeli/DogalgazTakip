package com.kemalkefeli.dogalgaztakip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kemalkefeli.dogalgaztakip.ui.gezinme.UygulamaKoku
import com.kemalkefeli.dogalgaztakip.ui.tema.DogalgazTema

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DogalgazTema {
                UygulamaKoku()
            }
        }
    }
}
