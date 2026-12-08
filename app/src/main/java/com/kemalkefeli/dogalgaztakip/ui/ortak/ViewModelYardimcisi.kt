package com.kemalkefeli.dogalgaztakip.ui.ortak

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kemalkefeli.dogalgaztakip.DogalgazApp
import com.kemalkefeli.dogalgaztakip.UygulamaKapsayici

/** ViewModel'leri uygulama kapsayıcısındaki depolarla oluşturur. */
@Composable
inline fun <reified VM : ViewModel> uygulamaViewModel(
    crossinline olustur: (UygulamaKapsayici) -> VM,
): VM {
    val kapsayici = (LocalContext.current.applicationContext as DogalgazApp).kapsayici
    return viewModel(factory = viewModelFactory { initializer { olustur(kapsayici) } })
}
