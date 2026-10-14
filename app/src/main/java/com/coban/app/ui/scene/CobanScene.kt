package com.coban.app.ui.scene

import androidx.compose.ui.graphics.Color

/**
 * Uygulamadaki fotogerçekçi sahneler. Dosyalar `app/src/main/assets/scenes/` altına
 * `<fileName>.mp4` (ve isteğe bağlı `<fileName>.webp|jpg|png` afiş) olarak konur;
 * tools/import_scenes.sh bunları masaüstündeki Coban_gorseller klasöründen kopyalar.
 *
 * Renkler, dosya yokken gösterilen degradedir ve sahnenin ışığını taklit eder.
 */
enum class CobanScene(
    val fileName: String,
    val loop: Boolean,
    val topColor: Color,
    val bottomColor: Color
) {
    // Giriş / açılış: altın saatte tepedeki çoban.
    Giris("giris", loop = true, topColor = Color(0xFF8A5A2B), bottomColor = Color(0xFF1E1A14)),
    // Odak oturumu sürerken: sabah çiyinde otlayan sürü.
    Odak("odak", loop = true, topColor = Color(0xFF51653A), bottomColor = Color(0xFF141A10)),
    // Oturum başarıyla bitti: gün batımında ağılın yanında toplanan sürü.
    Tamamlandi("tamamlandi", loop = true, topColor = Color(0xFFB8642E), bottomColor = Color(0xFF231510)),
    // Oturum bozuldu: orman kıyısından çıkan kurt. Tek seferlik oynar, son karede durur.
    Kurt("kurt", loop = false, topColor = Color(0xFF233447), bottomColor = Color(0xFF080C12)),
    // Derin odak kilidi: gece fener ışığında ağıl.
    Agil("agil", loop = true, topColor = Color(0xFF5A3A1A), bottomColor = Color(0xFF0E0A06)),
    // Sofra: tepeden Türk kahvaltısı, ters çevrilmiş telefonlar.
    Sofra("sofra", loop = true, topColor = Color(0xFF7A4A28), bottomColor = Color(0xFF1C130C)),
    // Liderlik: yayla köyünün havadan görünümü.
    Liderlik("liderlik", loop = true, topColor = Color(0xFF5E6B44), bottomColor = Color(0xFF161A10)),
    // Zihin haritası: yaylanın üstünde Samanyolu.
    Zihin("zihin", loop = true, topColor = Color(0xFF1B2440), bottomColor = Color(0xFF05070D))
}
