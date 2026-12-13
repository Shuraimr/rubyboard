# RUBY klavye (rubyboard) — proje rehberi

Kotlin + Jetpack Compose ile yazılmış Android klavyesi (InputMethodService). Kararlar `docs/KARARLAR.md`, özellik kapsamı `docs/ozellikler.md`. Yapı ve kurallar `~/Projeler/ruby-launcher` ile aynı.

## Korkuluklar
- **INTERNET izni yok, eklenmez.** Güncellemeyi RUBY launcher yapar (`core:update` yok).
- Yeni kütüphane = önce kullanıcıya sor (sürümler `gradle/libs.versions.toml`, launcher ile aynı). Lisans GPL-3.0 ile uyumlu olmalı.
- Renk yalnızca tema token'larından (`core:designsystem`, Figma `Renk` değişkenleriyle aynı adlar). Sabit renk yok.
- Kod yorumları önce İngilizce, sonra Türkçe ve "neden"i anlatır. Arayüz metinleri `strings.xml` (varsayılan İngilizce, `values-tr` Türkçe).

## Derleme ve telefon
- Kabuk: `nix develop`. Derleme kullanıcının onayıyla, arka planda, aynı anda tek derleme:
  `systemd-run --user --scope -p MemoryMax=3G nice -n 19 ionice -c3 nix develop -c ./gradlew :app:assembleDebug`
- **`adb install`, `adb kill-server`, `adb reconnect` YASAK** (PC interneti telefonun USB paylaşımından gelir).
- `main`'e her push `.github/workflows/surum.yml` ile imzalı sürüm yayımlar (`vX.Y.Z`, notlarda SHA-256). Anahtar: secret `RUBY_KEYSTORE_B64` (launcher ile aynı).

## Çalışma
- Her arayüz değişikliği önce Figma (`Bf4YZWhL8XfzEUx6H5ErfY`, sayfa "31 · RUBY klavye"), onay, sonra kod.
- Kullanıcıya raporlar kısa: Yapıldı / Sırada / Senden.
