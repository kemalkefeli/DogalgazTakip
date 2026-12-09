package com.kemalkefeli.dogalgaztakip

import android.content.Context
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.ayarlar.AyarlarDeposu
import com.kemalkefeli.dogalgaztakip.data.db.UygulamaVeritabani
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.hesap.DogrusalTuketimTahmincisi
import com.kemalkefeli.dogalgaztakip.domain.hesap.FaturaHesaplayici
import com.kemalkefeli.dogalgaztakip.domain.hesap.KademeliFaturaHesaplayici
import com.kemalkefeli.dogalgaztakip.domain.hesap.TuketimTahmincisi

/**
 * Elle bağımlılık enjeksiyonu. Uygulama küçük olduğu için Hilt/Koin yerine tek kapsayıcı.
 */
class UygulamaKapsayici(context: Context) {
    private val db = UygulamaVeritabani.olustur(context)

    val abonelikDeposu = AbonelikDeposu(db)
    val tarifeDeposu = TarifeDeposu(context)
    val ayarlarDeposu = AyarlarDeposu(context)

    val faturaHesaplayici: FaturaHesaplayici = KademeliFaturaHesaplayici()
    val tuketimTahmincisi: TuketimTahmincisi = DogrusalTuketimTahmincisi(faturaHesaplayici)
}
