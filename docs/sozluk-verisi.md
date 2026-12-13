# Sözlük verisi

Klavyenin öneri, düzeltme ve kaydırarak yazma motoru (`core:dictionary`) gömülü kelime sıklık listeleriyle çalışır. Ağ yok; her şey cihazda.

## Dosyalar (`app/src/main/assets/dict/`)

| Dosya | İçerik | Boyut |
|---|---|---|
| `tr.txt` | Türkçe, 48 000 kelime, satır başına `kelime sayı`, sıklığa göre | ~690 KB |
| `en.txt` | İngilizce, 46 643 kelime, aynı biçim | ~580 KB |
| `tr_block.txt` | Türkçe saldırgan kelime listesi (öneride gizlenir) | küçük |
| `en_block.txt` | İngilizce saldırgan kelime listesi | küçük |

APK sıkıştırması sonrası iki liste toplam ~0,5 MB tutar. Yükleme masaüstü JVM'de iki dil için ~0,4 sn (arka planda).

## Kaynak ve lisans

- Kaynak: **hermitdave/FrequencyWords** (OpenSubtitles 2018 altyazılarından çıkarılmış sıklık listeleri), `tr_50k.txt` ve `en_50k.txt`.
- Veri lisansı: **CC BY-SA 4.0**. Kod lisansı (bizim kullanmadığımız betikler): MIT, © 2016 Hermit Dave.
- GPL-3.0 uyumu: Creative Commons, CC BY-SA 4.0'ın GPLv3 ile tek yönlü uyumlu olduğunu ilan etti; bu yüzden türetilmiş listeler GPL-3.0 uygulamada dağıtılabilir.
- Yükümlülük: **atıf**. Hakkında ekranında şu satır yer almalı:
  "Kelime sıklıkları: FrequencyWords (Hermit Dave), OpenSubtitles verisinden, CC BY-SA 4.0."
- Temizlenmiş listeler türetilmiş eserdir ve aynı lisansla (CC BY-SA 4.0) paylaşılır.
- Saldırgan kelime listeleri bu proje için elle yazıldı (projenin lisansı).

## Temizleme (`core/dictionary/tools/build_dict.py`)

```
python3 -I core/dictionary/tools/build_dict.py <ham_klasör> app/src/main/assets/dict
```

- Küçük harfe çevirme dile göre: Türkçede I→ı, İ→i (ham listede "İyi" gibi yanlış küçültülmüş kayıtlar "iyi" ile birleşir).
- Yalnız harf: Türkçe `a-z çğıöşü âîû`; q, w, x içeren kelimeler (yabancı) atılır. İngilizce `a-z` ve kesme işareti.
- Atılanlar: rakam, nokta, tire içerenler; aynı harfi üç kez yan yana içerenler ("ahhh"); gerçek kelime olmayan tek harfler (TR'de yalnız o, a, e; EN'de a, i kalır); 24 harften uzunlar.
- Türkçe şapkasız yazımlar: "cok", "guzel", "nasilsin" gibi biçimler, şapkalı hali 40 kat daha yaygınsa atılır. Yoksa motor yazım hatasını bilinen kelime sayar ve düzeltmez. 40 oranı "yas/yaş", "bas/baş", "kus/kuş" gibi gerçek çiftleri korur.
- İngilizce kısaltmalar: derlem "don't" kelimesini "don" + "'t" diye böldüğü için "don't, can't, I'm, it's, you're…" yeniden kurulur, sayıları kabaca dağıtılır. Kesmesiz yanlış biçimler ("dont", "im", "thats") ve bilinen yazım hataları ("helo", "teh") atılır, böylece düzeltilirler.
- Türkçede kesmeli kelime yok (derlem ayırmış). Motor "Ankara'da" gibi kesmeli yazımı özel ad + ek sayar, düzeltmez.

## Motor kuralları (kısa)

- Öneri: önek tamamlama + ağırlıklı Damerau düzeltme (komşu tuş 0,6; şapka farkı 0,15; çift harf atlama 0,35; yer değiştirme 0,6) + öğrenilen sayılar + önceki kelimeyle ikili. 0. sıra en iyisi (şeritte ortada).
- Otomatik düzeltme tutucu: bilinen, kişisel ya da öğrenilmiş kelimeye, rakam/URL/e-posta içerene, TAMAMI BÜYÜK ve "iPhone" gibi karışık yazıma dokunmaz.
- Öğrenilenler (`LearnedData`): `words` içinde **-1 "unutuldu"** demektir; kelime (sözlükte olsa bile) önerilmez, kullanıcı yeniden yazıp girene kadar. Sözlükte olmayan öğrenilmiş kelime 2 kullanımdan sonra öneriye girer. `userWords` her zaman geçerlidir.
- Saldırgan kelime listesinde `gövde*` satırı o gövdeyle başlayan her kelimeyi engeller (Türkçe ekler yüzünden).
