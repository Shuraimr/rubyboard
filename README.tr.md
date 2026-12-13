# RUBY klavye (rubyboard)

[English](README.md)

Kotlin + Jetpack Compose ile yazılmış Android klavyesi; RUBY ailesinin parçası (RUBY launcher ile aynı renkler, yazı tipi ve köşeler).

- **İnternet izni yok.** Klavye yazdığın her kelimeyi görür; ağ erişimi olmaması hiçbir şeyin telefondan çıkmadığını sistem düzeyinde kanıtlar.
- Türkçe Q / F ve İngilizce düzen, öneriler, kaydırarak yazma, emoji, pano, tek el modu (`docs/ozellikler.md`).
- Güncelleme: `main`'e her push burada imzalı bir sürüm yayımlar; **RUBY launcher** denetler, indirir ve kurar.

## Derleme

```bash
nix develop -c ./gradlew :app:assembleDebug
```

## Lisans

GPL-3.0. Inter yazı tipi: OFL 1.1 (`docs/yazi-tipleri/`).
