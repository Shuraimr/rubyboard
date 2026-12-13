# RUBY keyboard (rubyboard)

[Türkçe](README.tr.md)

An Android keyboard in Kotlin + Jetpack Compose, part of the RUBY family (same colours, type and corners as RUBY launcher).

- **No INTERNET permission.** A keyboard sees every word you type; having no network access proves at system level that nothing leaves the phone.
- Turkish Q / F and English layouts, suggestions, glide typing, emoji, clipboard, one-handed mode (see `docs/ozellikler.md`).
- Updates: every push to `main` publishes a signed release here; **RUBY launcher** checks, downloads and installs it.

## Build

```bash
nix develop -c ./gradlew :app:assembleDebug
```

## License

GPL-3.0. Inter font: OFL 1.1 (`docs/yazi-tipleri/`).
