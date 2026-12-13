# RUBY klavye (rubyboard) — özellik envanteri

<!-- Hedef: Gboard ile yapabildiğimiz kadar özellik eşitliği, Material 3 dilinde. 2026-12-13 -->

Sınıflar: **İlk sürüm** · **Sonra** · **Yok** (yapamayız ya da gerek yok).

## Temel ilke: İnternet izni yok

Klavye her şifreyi ve mesajı görür. `INTERNET` izni almayan bir klavye, "hiçbir şey dışarı gitmez" sözünü
sistem düzeyinde kanıtlar. Gboard'un ağa bağlı özellikleri (GIF, çeviri, bulut ses tanıma, arama) bu yüzden
"Yok" sınıfında. Kullanıcı onayladı (2026-12-13), `KARARLAR.md`'de.

## Yazma

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Türkçe Q klavye | İlk sürüm | Ana düzen. |
| Türkçe F klavye | İlk sürüm | Yalnız tuş dizilişi farklı; aynı motor. |
| İngilizce QWERTY | İlk sürüm | İkinci dil için gerekli. |
| Tuş önizleme balonu | İlk sürüm | Basılan harfi parmağın üstünde gösterir; temel geri bildirim. |
| Uzun basınca aksanlar / semboller | İlk sürüm | Harf tuşunun köşesinde ipucu; uzun basınca açılır seçenek şeridi. |
| Sayı satırı | İlk sürüm | Ayarla açılıp kapanır; kapalıyken rakamlar üst satırda uzun basmayla. |
| Büyük harf, Caps Lock (çift dokunma) | İlk sürüm | Temel. Türkçe i/İ, ı/I eşleşmesi doğru yapılır. |
| Otomatik büyük harf | İlk sürüm | Cümle başında. Ayarla kapanır. |
| Çift boşluk = nokta | İlk sürüm | Ucuz, Gboard alışkanlığı. |
| Alana göre düzen (sayı, telefon, e-posta, URL) | İlk sürüm | `EditorInfo` türüne göre: sayı tuş takımı, `@` ve `.com` tuşları. |
| Semboller (iki sayfa: `?123`, `=\<`) | İlk sürüm | Temel. |
| Kaydırarak yazma (glide) | İlk sürüm | Gboard'un en çok kullanılan özelliği. Kendi Kotlin çözücümüz (iz ile sözlük kelimelerinin şekil eşleşmesi). İlk kalite Gboard'un altında kalır, kullanımla iyileşir. |
| Glide izi | İlk sürüm | Parmağın arkasında ince vurgu rengi iz; ayarla kapanır. |
| İmleç kaydırma (boşluk tuşunda) | İlk sürüm | Basit hareket; düzenlemede çok iş görür. |
| Silme kaydırması (geri tuşundan sola) | İlk sürüm | Kelime kelime seçip siler; bırakınca uygular. |
| Uzun basınca geri tuşu hızlanır | İlk sürüm | Önce harf, sonra kelime silme. |
| Elle yazma (handwriting) | Yok | Model ve veri gerekir; Türkçe için değeri düşük. |

## Öneri ve düzeltme

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Öneri şeridi (3 öneri) | İlk sürüm | Ortadaki en olası, kalın. |
| Otomatik düzeltme | İlk sürüm | Boşlukta uygulanır; geri tuşu son düzeltmeyi geri alır. Ayarla kapanır. |
| Sonraki kelime tahmini | İlk sürüm | Basit iki kelimelik (bigram) model, cihazda. |
| Türkçe sözlük | İlk sürüm | Türkçe eklemeli dil: kök + ek modeli ya da sık kullanılan çekimli biçimlerle büyük liste. Kaynak ve lisans (GPL-3.0 uyumlu) ayrıca seçilecek. |
| Öneriyi uzun basıp kaldırma | İlk sürüm | Yanlış öğrenilen kelimeyi silmek için. |
| Kişisel sözlük (öğrenilen kelimeler) | İlk sürüm | Cihazda; ayarlarda liste, düzenle, sil, dışa/içe aktar. |
| Metin kısayolları ("adr" → adres) | Sonra | Kişisel sözlüğün üstüne kolay eklenir. |
| Şeritte emoji önerisi | Sonra | Kelime → emoji eşleme tablosu gerekir. |
| Yazım denetimi servisi (kırmızı alt çizgi) | Sonra | Ayrı `SpellCheckerService`; aynı sözlüğü kullanır. |
| Yapay zekâ ile düzeltme / cümle tamamlama | Yok | Ağ ya da büyük model ister. |

## Diller

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Dil değiştirme (TR ↔ EN) | İlk sürüm | Boşluğa uzun basınca dil listesi açılır; isteğe bağlı dil (küre) tuşu var. Boşluğu yana kaydırmak imleci taşır, dil değiştirmez. Boşlukta etkin dil yazar. |
| Çok dilli yazma (iki dil aynı anda öneri) | Sonra | İki sözlüğü birlikte puanlamak gerekir; önce tek dil sağlam olsun. |
| Başka diller | Sonra | Düzen + sözlük eklemek yeterli olacak şekilde kurulur. |

## Paneller

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Emoji paneli | İlk sürüm | Kategoriler, son kullanılanlar, ten rengi (uzun basma). Sistem emoji yazı tipiyle. |
| Emoji arama | İlk sürüm | Türkçe/İngilizce anahtar kelimelerle, cihazda (Unicode CLDR verisi). |
| Emoticon (`:)` ve ¯\\\_(ツ)\_/¯) | Sonra | Kolay; sekme olarak eklenir. |
| GIF | Yok | Tenor/Giphy API anahtarı ve internet ister. |
| Çıkartmalar / Emoji Kitchen | Yok | Google'ın içeriği; internet ister. |
| Pano geçmişi | İlk sürüm | Son öğeler, sabitleme, silme. Bir saat sonra kendiliğinden silinir (sabitlenenler hariç). Hassas işaretli kopyalar (şifre) kaydedilmez. |
| Metin düzenleme paneli | İlk sürüm | Ok tuşları, seçim modu, tümünü seç, kes/kopyala/yapıştır, satır başı/sonu. |
| Araç çubuğu (öneri şeridinin yerine) | İlk sürüm | Yazmıyorken öneri şeridi araç çubuğuna döner: emoji, pano, düzenleme, tek el, ayarlar, ses. |
| Sesle yazma | İlk sürüm (yönlendirme) | Mikrofon tuşu cihazdaki ses giriş klavyesine geçer (ör. Google Ses Yazma). Kendi tanıyıcımız sonra; cihazda tanıma (Android 12+) denenecek. |
| Çeviri | Yok | Çeviri modeli ya Google'a ait (ML Kit, GPL ile uyumsuz) ya da internet ister. |
| Arama (klavyeden web araması) | Yok | Launcher'ın araması zaten var. |
| Metni tara (kamera) | Yok | Model ve kamera izni; klavyenin işi değil. |

## Yerleşim ve görünüm

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Tek elle mod (sol / sağ) | İlk sürüm | Klavye daralır, boş tarafta taraf değiştir ve tam boyut düğmeleri. |
| Yüzen klavye | Sonra | Tasarımı şimdi çizilir. Kodda dokunma bölgesi ve uygulama içeriği taşmaları uygulamadan uygulamaya sorun çıkarır; ilk sürüm kararlı olsun. |
| Bölünmüş klavye (tablet, katlanabilir) | Sonra | Hedef cihaz telefon. |
| Yükseklik ayarı | İlk sürüm | 5 adım (çok kısa → çok uzun), canlı önizleme. |
| Tema | İlk sürüm | RUBY tela, açık/koyu/sistemi izle, Material You dinamik renk. Tuş kenarı açık/kapalı. |
| Launcher temasıyla eşitleme | Sonra | Ayrı uygulama; paylaşım için launcher'da içerik sağlayıcı gerekir. |
| Köşe yuvarlaklığı (RubyCorners) | İlk sürüm | Launcher'daki %0–100 ayarın aynısı; tuşlar ve paneller ölçeklenir. |
| Kendi resmini arka plan yapma | Yok | Sade dile aykırı; okunabilirliği bozar. |

## Geri bildirim

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Titreşim (aç/kapa + güç) | İlk sürüm | Sistem titreşim efektleriyle (`HapticFeedbackConstants`), güç kaydırıcısı. |
| Tuş sesi (aç/kapa + ses düzeyi) | İlk sürüm | Sistem tuş sesleri. |
| Uzun basma süresi | İlk sürüm | Kaydırıcı (200–700 ms). |

## Gizlilik

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Gizli mod | İlk sürüm | Uygulama "kişiselleştirme yok" isterse (`IME_FLAG_NO_PERSONALIZED_LEARNING`, gizli sekmeler) ya da şifre alanında: öğrenme ve pano geçmişi durur; şeritte gizli mod simgesi görünür. |
| Şifre alanında öneri yok | İlk sürüm | Temel güvenlik. |
| Otomatik doldurma önerileri (şifre yöneticisi) | Sonra | Android 11+ satır içi otomatik doldurma şeritte gösterilir; ilk sürümden sonra. |
| Öğrenilen verileri sil | İlk sürüm | Ayarlarda tek düğme (onaylı). |

## Güncelleme

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| Uygulama içi güncelleme | Yok (launcher yapar) | İnternet izni yok. RUBY launcher rubyboard sürümlerini denetler, indirir, kurar. Klavyede yalnız sürüm ve launcher'ı açan satır. |

## Kurulum

| Özellik | Sınıf | Gerekçe |
|---|---|---|
| İlk açılış sihirbazı | İlk sürüm | 1) Klavyeyi etkinleştir 2) Varsayılan yap 3) Dil ve düzen seç. Android bunu kendi ekranlarına yönlendirerek ister. |
| Klavye değiştirme (dünya tuşu) | İlk sürüm | Başka bir klavye yüklüyse görünür. |
