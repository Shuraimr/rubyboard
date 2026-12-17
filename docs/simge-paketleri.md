# Simge paketleri

Ayarlar › Görünüm › Simge paketi (Figma T5-5, `277:20449`). Dört paketin dördü de GPL-3.0 ile uyumlu açık lisanslıdır. Simgeler tuşlarda, şeritte ve panellerde birlikte değişir.

| Paket | Sürüm | Lisans | Kaynak |
|---|---|---|---|
| Material Symbols Rounded | `@material-symbols/svg-400` 0.51.0 (ağırlık 400) | Apache-2.0, © Google LLC | https://github.com/google/material-design-icons · npm paketi https://github.com/marella/material-symbols |
| Material Symbols Sharp | aynı paket, `sharp/` | Apache-2.0, © Google LLC | aynı |
| Lucide | `lucide-static` 1.94.0 | ISC, © 2026 Lucide Icons and Contributors; Feather'dan gelen simgeler MIT, © 2013-present Cole Bemis | https://github.com/lucide-icons/lucide · https://lucide.dev |
| Phosphor · Regular | `@phosphor-icons/core` 2.1.1 (`regular/`, dolu durumlar `fill/`) | MIT, © 2023 Phosphor Icons | https://github.com/phosphor-icons/core · https://phosphoricons.com |

Lisans bildirimleri uygulamada Ayarlar › Hakkında › Açık kaynak lisansları penceresinde durur (ISC ve MIT metinleri tam).

## Kodda nasıl duruyor

- `core/designsystem/.../icon/IconPackPaths.kt` **üretilmiş** dosyadır: her `RubyGlyph` için dört paketin resmî SVG yolu. Çalışırken SVG ayrıştırılmaz; yollar `ImageVector`'a bir kez çevrilip önbelleğe alınır (`IconPacks`).
- Material Symbols 960'lık ızgarada (`viewBox 0 -960 960 960`) çizilir, grup 960 aşağı kaydırılır. Phosphor 256'lık ızgarada dolgu yoludur.
- Lucide yalnız çizgidir: 24'lük ızgarada 1,5 dp yuvarlak uç ve birleşimle çizilir (tasarımdaki "ince çizgi, 1,5 dp"). `circle`, `rect`, `line`, `polyline` öğeleri üretimde yola çevrilir. Dolu durumlar (tek seferlik shift, caps lock, sabitlenmiş) aynı yolu ayrıca doldurur.
- Dolu durumlar Material'da `-fill` (FILL 1) çeşidi, Phosphor'da `fill` ağırlığıdır.
- Gizli mod simgesi (`PanelIcons.Incognito`) pakete bağlanmadı: gizli mod kaldırılıyor. Material Design Icons (Pictogrammers, Apache-2.0) yolu olarak kaldı.

## Eşleme

| RubyGlyph | Material Symbols | Lucide | Phosphor |
|---|---|---|---|
| BACKSPACE | backspace | delete | backspace |
| SHIFT | shift | arrow-big-up | arrow-fat-up |
| SHIFT_ONCE | shift (fill) | arrow-big-up (dolu) | arrow-fat-up (fill) |
| CAPS_LOCK | shift_lock (fill) | arrow-big-up-dash (dolu) | arrow-fat-line-up (fill) |
| RETURN | keyboard_return | corner-down-left | arrow-elbow-down-left |
| SEARCH | search | search | magnifying-glass |
| SEND | send | send | paper-plane-right |
| ARROW_FORWARD / ARROW_BACK | arrow_forward / arrow_back | arrow-right / arrow-left | arrow-right / arrow-left |
| CHECK | check | check | check |
| MOOD | mood | smile | smiley |
| LANGUAGE | language | globe | globe |
| KEYBOARD_HIDE | keyboard_hide | keyboard-off | keyboard |
| MIC | mic | mic | microphone |
| SPACE_BAR | space_bar | space | arrows-out-line-horizontal |
| OPEN_IN_FULL | open_in_full | maximize-2 | arrows-out-simple |
| SWAP_HORIZ | swap_horiz | arrow-left-right | arrows-left-right |
| CHEVRON_LEFT / RIGHT / UP / DOWN | chevron_left / chevron_right / keyboard_arrow_up / keyboard_arrow_down | chevron-* | caret-* |
| SETTINGS | settings | settings | gear |
| DELETE | delete | trash-2 | trash |
| CLOSE | close | x | x |
| GRID_VIEW | grid_view | layout-grid | squares-four |
| HISTORY | history | history | clock-counter-clockwise |
| PHONE | call | phone | phone |
| VISIBILITY_OFF | visibility_off | eye-off | eye-slash |
| UNDO / REDO | undo / redo | undo-2 / redo-2 | arrow-u-up-left / arrow-u-up-right |
| PASTE / COPY / CUT | content_paste / content_copy / content_cut | clipboard / copy / scissors | clipboard / copy / scissors |
| SELECT_ALL | select_all | text-select | selection-all |
| PIN / PIN_OUTLINE | keep (fill) / keep | pin (dolu) / pin | push-pin (fill) / push-pin |
| TEXT_FIELDS | text_fields | type | text-t |
| ONE_HANDED | vertical_split | panel-right | sidebar-simple |
| FIRST_PAGE / LAST_PAGE | first_page / last_page | arrow-left-to-line / arrow-right-to-line | arrow-line-left / arrow-line-right |
| KEYBOARD | keyboard | keyboard | keyboard |
| MORE_HORIZ | more_horiz | ellipsis | dots-three |
| DELETE_SWEEP | delete_sweep | brush-cleaning | broom |
| LINK / MAIL / KEY | link / mail / key | link / mail / key-round | link / envelope-simple / key |
| PETS / RESTAURANT / CAR / TROPHY / LIGHTBULB / TAG / FLAG | pets / restaurant / directions_car / trophy / lightbulb / tag / flag | paw-print / utensils / car / trophy / lightbulb / hash / flag | paw-print / fork-knife / car / trophy / lightbulb / hash / flag |
| SHORT_TEXT | short_text | text | text-align-left |

## Yeniden üretme

İnternet izni yalnız uygulamada yoktur; üretim geliştirici makinesinde yapılır. Paketler depoya girmez:

```sh
mkdir -p /tmp/simge && cd /tmp/simge
npm pack @material-symbols/svg-400@0.51.0 lucide-static@1.94.0 @phosphor-icons/core@2.1.1 --ignore-scripts
# her .tgz'yi ayrı klasöre aç: x/material, x/lucide, x/phosphor
```

Üretici betik (Python, tek dosya; tur 5'te geçici klasörde çalıştırıldı, henüz `tools/` altına alınmadı) eşleme tablosunu okur, her SVG'nin öğelerini tek yol verisine çevirir ve `IconPackPaths.kt` yazar. Yeni simge eklemek: `RubyGlyph`'e ad ekle, dört paketteki karşılığını tabloya yaz, yeniden üret.
