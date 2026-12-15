# RUBY klavye (rubyboard) — kararlar

<!-- Güncel tutulur: karar değişince eskisinin üstüne yazılır. Tarih ve gerekçe korunur. -->

## Temel (2026-12-13, kullanıcı)

- RUBY ailesinin parçası: launcher ile aynı renkler (tela, `Renk` değişkenleri), Inter, `RubyCorners`, simge dili. Kararlar `~/Projeler/ruby-launcher/docs/KARARLAR.md` ile uyumlu.
- **İnternet izni yok.** Klavye her metni görür; ağ izni olmaması gizliliği sistem düzeyinde kanıtlar. GIF, çeviri, bulut ses tanıma bu yüzden yok.
- Özellik kapsamı: `docs/ozellikler.md`.

## Bilgi mimarisi (2026-12-13, onaylı)

- Üst şerit: boştayken araç çubuğu, yazarken öneri şeridi; gizli modda simge.
- Tuş alanı: TR-Q / TR-F / EN, büyük harf, semboller 1–2, sayı/telefon tuş takımı, e-posta/URL.
- Katmanlar: tuş önizleme, uzun basma, glide izi, imleç/silme kaydırması.
- Paneller tuş alanının yerine aynı yükseklikte: Emoji, Pano, Metin düzenleme.
- Modlar: tek el (sol/sağ), yüzen.
- Ayarlar: kurulum sihirbazı + ana liste (Diller, Tercihler, Görünüm, Kaydırarak yazma, Düzeltme, Kişisel sözlük, Ses ve titreşim, Pano, Gizlilik, Hakkında).

## Figma

- Dosya `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa "31 · RUBY klavye" (`226:2`), **kullanıcı onayladı (2026-12-13)**.
  - KB1 simgeler `226:3` (44 yeni `ikon/*`, Material yolları; var olanlar sayfa 30 B1'den).
  - Bileşenler: Tuş `227:37` (Harf, Harf basılı, Harf simge, İşlev, İşlev metin, İşlev etkin, İşlev etkin metin, Giriş, Boşluk), Klavye · tuş alanı `228:2261` (TR-Q, büyük, Caps, sayı satırı, TR-F, EN, Semboller 1–2, Sayı, Telefon, E-posta, URL, TR-Q dar), Şerit `229:1415` (Araç çubuğu, Öneriler, Gizli mod, Pano önerisi, Panel), Alt çubuk `229:1416`, Tuş önizleme balonu `229:1422`, Uzun basma harf `229:1424` / noktalama `229:1439`, Glide kelime balonu `229:1485`.
  - K0 bilgi mimarisi ve kurallar `241:14855`. Ekranlar `230:5240`: K01–K29 klavye durumları, A01–A12 ayarlar, açık tema kopyaları K01L–K29L, A01L–A12L.
- Renk eşlemesi: tuş `yuzey-3`, işlev tuşu ve açılırlar `ton`/`ton-ustu`, giriş ve etkin tuş `vurgu`/`vurgu-ustu`, klavye zemini `yuzey-1`. Gölge ve gradyan yok.
- Tur 3 (kullanıcı isteği "buttonları daha iyi tasarla"): işlev tuşları harf tuşundan bir nötr ton adım ayrı (iki token karışımı), giriş ve tek seferlik shift `ton`/`ton-ustu`, caps lock `vurgu`. Her tuşta 1 dp alt kenar (derinlik; gölge değil). Üst şerit `yuzey-2` + alt `kenar` çizgisi, simgeler tam `yazi`.
- Türkçe "İngilizce Q" düzeni (`EN_Q`): 10 sütun QWERTY, c g i o s u köşe ipucu ve uzun basma varsayılanı ç ğ ı ö ş ü; yukarı kaydırma ipucunu yazar. Öneriler etkin tüm dilleri harmanlar.
- Boşluğu yana kaydırmak imleci taşır; dil boşluğa uzun basınca açılan listeden değişir (isteğe bağlı küre tuşu).
- Not: sayfa 30'daki Kaydırıcı kartının izi (`207:156` › iz) otomatik yerleşime çevrildi; görünüm aynı. Değer gösteren kaydırıcılar ekranlarda ayrılmış (detach) durumda, çünkü örnekte iz genişliği değiştirilemiyor.

## Depo, sürüm ve güncelleme (2026-12-13, kullanıcı)

- Klasör ve depo adı `rubyboard` (`Shuraimr/rubyboard`, herkese açık, GPL-3.0). Paket `com.shurai.rubyboard`.
- Yapı launcher gibi: `build-logic` ortak eklentileri, aynı sürüm kataloğu, `flake.nix`. Modüller: `app` (IME servisi + ayarlar), `core:designsystem` (tela renkleri, Inter, `RubyCorners`).
- `main`'e her push imzalı GitHub sürümü yayımlar (`.github/workflows/surum.yml`, `vX.Y.Z`, notlarda SHA-256). Anahtar launcher'la aynı (`RUBY_KEYSTORE_B64`).
- **Güncellemeyi RUBY launcher yapar.** Klavyede INTERNET izni ve `core:update` yok. Launcher'ın güncelleme ekranı rubyboard sürümlerini de denetler, indirir, kurar.
- Klavyedeki "Güncellemeler" satırı launcher'ı `com.shurai.ruby.action.SHOW_UPDATES` eylemiyle açar; launcher bu eylemi henüz dışa açmıyorsa launcher'ın ana ekranı açılır.

## Kod yapısı (2026-12-13)

- Modüller: `core:model` (sözleşmeler), `core:data` (ayarlar, pano, öğrenilenler, emoji), `core:dictionary` (öneri, düzeltme, glide), `feature:keyboard` (tuş alanı), `feature:panels` (şerit ve paneller), `feature:settings` (ayarlar), `app` (IME denetleyicisi ve servis).
- Sözlük verisi FrequencyWords (CC-BY-SA 4.0), emoji verisi Unicode 18 + CLDR. Ayrıntı `docs/sozluk-verisi.md`.
- Referans klavye FlorisBoard 0.5.2 (kullanıcının sevdiği); ayar listesi hedef olarak alındı.
- Derleme yalnız `tools/gradle.sh` ile: flock ile tek derleme, 3 GB bellek kafesi.
