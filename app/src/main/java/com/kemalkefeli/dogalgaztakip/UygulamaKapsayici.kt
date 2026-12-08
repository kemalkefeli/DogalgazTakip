package com.kemalkefeli.dogalgaztakip

import android.content.Context
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.ayarlar.AyarlarDeposu
import com.kemalkefeli.dogalgaztakip.data.db.UygulamaVeritabani
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu

/**
 * Elle bağımlılık enjeksiyonu. Uygulama küçük olduğu için Hilt/Koin yerine tek kapsayıcı;
 * hesap motoru eklendiğinde FaturaHesaplayici ve TuketimTahmincisi de buradan verilecek.
 */
class UygulamaKapsayici(context: Context) {
    private val db = UygulamaVeritabani.olustur(context)

    val abonelikDeposu = AbonelikDeposu(db)
    val tarifeDeposu = TarifeDeposu(context)
    val ayarlarDeposu = AyarlarDeposu(context)
}
