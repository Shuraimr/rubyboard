#!/usr/bin/env python3
# Generates IconPackPaths.kt from the official SVGs of the four icon packs.
import sys, os, re
import xml.etree.ElementTree as ET

SRC = sys.argv[1]  # .../icons/x
OUT = sys.argv[2]

MAT = SRC + "/material/package"
LUC = SRC + "/lucide/package/icons"
PHO = SRC + "/phosphor/package/assets"

# glyph: (material name, lucide name, phosphor name). Suffix "*" on lucide = also filled.
# Material "-fill" = FILL 1 variant; phosphor "-fill" = fill weight.
G = [
    ("BACKSPACE", "backspace", "delete", "backspace"),
    ("SHIFT", "shift", "arrow-big-up", "arrow-fat-up"),
    ("SHIFT_ONCE", "shift-fill", "arrow-big-up*", "arrow-fat-up-fill"),
    ("CAPS_LOCK", "shift_lock-fill", "arrow-big-up-dash*", "arrow-fat-line-up-fill"),
    ("RETURN", "keyboard_return", "corner-down-left", "arrow-elbow-down-left"),
    ("SEARCH", "search", "search", "magnifying-glass"),
    ("SEND", "send", "send", "paper-plane-right"),
    ("ARROW_FORWARD", "arrow_forward", "arrow-right", "arrow-right"),
    ("ARROW_BACK", "arrow_back", "arrow-left", "arrow-left"),
    ("CHECK", "check", "check", "check"),
    ("MOOD", "mood", "smile", "smiley"),
    ("LANGUAGE", "language", "globe", "globe"),
    ("KEYBOARD_HIDE", "keyboard_hide", "keyboard-off", "keyboard"),
    ("MIC", "mic", "mic", "microphone"),
    ("SPACE_BAR", "space_bar", "space", "arrows-out-line-horizontal"),
    ("OPEN_IN_FULL", "open_in_full", "maximize-2", "arrows-out-simple"),
    ("SWAP_HORIZ", "swap_horiz", "arrow-left-right", "arrows-left-right"),
    ("CHEVRON_LEFT", "chevron_left", "chevron-left", "caret-left"),
    ("CHEVRON_RIGHT", "chevron_right", "chevron-right", "caret-right"),
    ("CHEVRON_UP", "keyboard_arrow_up", "chevron-up", "caret-up"),
    ("CHEVRON_DOWN", "keyboard_arrow_down", "chevron-down", "caret-down"),
    ("SETTINGS", "settings", "settings", "gear"),
    ("DELETE", "delete", "trash-2", "trash"),
    ("CLOSE", "close", "x", "x"),
    ("GRID_VIEW", "grid_view", "layout-grid", "squares-four"),
    ("HISTORY", "history", "history", "clock-counter-clockwise"),
    ("PHONE", "call", "phone", "phone"),
    ("VISIBILITY_OFF", "visibility_off", "eye-off", "eye-slash"),
    ("UNDO", "undo", "undo-2", "arrow-u-up-left"),
    ("REDO", "redo", "redo-2", "arrow-u-up-right"),
    ("PASTE", "content_paste", "clipboard", "clipboard"),
    ("COPY", "content_copy", "copy", "copy"),
    ("CUT", "content_cut", "scissors", "scissors"),
    ("SELECT_ALL", "select_all", "text-select", "selection-all"),
    ("PIN", "keep-fill", "pin*", "push-pin-fill"),
    ("PIN_OUTLINE", "keep", "pin", "push-pin"),
    ("TEXT_FIELDS", "text_fields", "type", "text-t"),
    ("ONE_HANDED", "vertical_split", "panel-right", "sidebar-simple"),
    ("FIRST_PAGE", "first_page", "arrow-left-to-line", "arrow-line-left"),
    ("LAST_PAGE", "last_page", "arrow-right-to-line", "arrow-line-right"),
    ("KEYBOARD", "keyboard", "keyboard", "keyboard"),
    ("MORE_HORIZ", "more_horiz", "ellipsis", "dots-three"),
    ("DELETE_SWEEP", "delete_sweep", "brush-cleaning", "broom"),
    ("LINK", "link", "link", "link"),
    ("MAIL", "mail", "mail", "envelope-simple"),
    ("KEY", "key", "key-round", "key"),
    ("PETS", "pets", "paw-print", "paw-print"),
    ("RESTAURANT", "restaurant", "utensils", "fork-knife"),
    ("CAR", "directions_car", "car", "car"),
    ("TROPHY", "trophy", "trophy", "trophy"),
    ("LIGHTBULB", "lightbulb", "lightbulb", "lightbulb"),
    ("TAG", "tag", "hash", "hash"),
    ("FLAG", "flag", "flag", "flag"),
    ("SHORT_TEXT", "short_text", "text", "text-align-left"),
]


def strip_ns(tag):
    return tag.split("}")[-1]


def f(v):
    x = float(v)
    s = ("%.4f" % x).rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def element_to_path(el):
    t = strip_ns(el.tag)
    a = el.attrib
    if t == "path":
        return a["d"].strip()
    if t == "circle":
        cx, cy, r = float(a["cx"]), float(a["cy"]), float(a["r"])
        return f"M{f(cx - r)} {f(cy)}a{f(r)} {f(r)} 0 1 0 {f(2 * r)} 0a{f(r)} {f(r)} 0 1 0 {f(-2 * r)} 0Z"
    if t == "ellipse":
        cx, cy, rx, ry = (float(a[k]) for k in ("cx", "cy", "rx", "ry"))
        return f"M{f(cx - rx)} {f(cy)}a{f(rx)} {f(ry)} 0 1 0 {f(2 * rx)} 0a{f(rx)} {f(ry)} 0 1 0 {f(-2 * rx)} 0Z"
    if t == "line":
        return f"M{f(a['x1'])} {f(a['y1'])}L{f(a['x2'])} {f(a['y2'])}"
    if t in ("polyline", "polygon"):
        nums = re.findall(r"-?[\d.]+(?:e-?\d+)?", a["points"])
        pts = [(nums[i], nums[i + 1]) for i in range(0, len(nums), 2)]
        d = "M" + " L".join(f"{f(x)} {f(y)}" for x, y in pts)
        return d + ("Z" if t == "polygon" else "")
    if t == "rect":
        x, y = float(a.get("x", 0)), float(a.get("y", 0))
        w, h = float(a["width"]), float(a["height"])
        rx = a.get("rx"); ry = a.get("ry")
        rx = float(rx) if rx is not None else (float(ry) if ry is not None else 0.0)
        ry = float(ry) if ry is not None else rx
        rx = min(rx, w / 2); ry = min(ry, h / 2)
        if rx == 0:
            return f"M{f(x)} {f(y)}h{f(w)}v{f(h)}h{f(-w)}Z"
        return (f"M{f(x + rx)} {f(y)}h{f(w - 2 * rx)}a{f(rx)} {f(ry)} 0 0 1 {f(rx)} {f(ry)}"
                f"v{f(h - 2 * ry)}a{f(rx)} {f(ry)} 0 0 1 {f(-rx)} {f(ry)}h{f(2 * rx - w)}"
                f"a{f(rx)} {f(ry)} 0 0 1 {f(-rx)} {f(-ry)}v{f(2 * ry - h)}a{f(rx)} {f(ry)} 0 0 1 {f(rx)} {f(-ry)}Z")
    raise ValueError("unsupported element " + t)


def svg_path(file):
    root = ET.parse(file).getroot()
    parts = []
    for el in root.iter():
        t = strip_ns(el.tag)
        if t in ("svg", "g", "title", "desc"):
            if t == "g" and el.attrib:
                raise ValueError(f"{file}: group with attributes {el.attrib}")
            continue
        for bad in ("fill-rule", "transform", "opacity", "clip-rule"):
            if bad in el.attrib:
                raise ValueError(f"{file}: {bad}")
        parts.append(element_to_path(el))
    return "".join(parts)


def chunk(s, n=110):
    return [s[i:i + n] for i in range(0, len(s), n)]


def kt_string(s, indent):
    cs = chunk(s)
    if len(cs) == 1:
        return '"' + cs[0] + '"'
    pad = " " * indent
    return (" +\n" + pad).join('"' + c + '"' for c in cs)


packs = {
    "materialRounded": lambda m, l, p: (svg_path(f"{MAT}/rounded/{m}.svg"), False),
    "materialSharp": lambda m, l, p: (svg_path(f"{MAT}/sharp/{m}.svg"), False),
    "lucide": lambda m, l, p: (svg_path(f"{LUC}/{l.rstrip('*')}.svg"), l.endswith("*")),
    "phosphor": lambda m, l, p: (svg_path(f"{PHO}/{'fill' if p.endswith('-fill') else 'regular'}/{p}.svg"), False),
}
srcname = {"materialRounded": 0, "materialSharp": 0, "lucide": 1, "phosphor": 2}

out = []
out.append("// GENERATED by a one-off script from the official SVG sources; do not edit by hand. Sources and licences:")
out.append("// docs/simge-paketleri.md. Material Symbols 0.51.0 (Apache-2.0), lucide-static 1.94.0 (ISC),")
out.append("// @phosphor-icons/core 2.1.1 (MIT).")
out.append("// ÜRETİLDİ: resmî SVG kaynaklarından tek seferlik betikle; elle düzenlemeyin. Kaynaklar ve lisanslar:")
out.append("// docs/simge-paketleri.md.")
out.append("@file:Suppress(\"LargeClass\", \"MaxLineLength\")")
out.append("")
out.append("package com.shurai.rubyboard.core.designsystem.icon")
out.append("")
out.append("/**")
out.append(" * Semantic glyphs the keyboard, strip and panels draw; each pack maps every glyph to one of its own icons.")
out.append(" * Klavyenin, şeridin ve panellerin çizdiği anlamsal simgeler; her paket her birini kendi simgesine eşler.")
out.append(" */")
out.append("enum class RubyGlyph {")
for g in G:
    out.append(f"    {g[0]},")
out.append("}")
out.append("")
lucide_filled = []
for pk, fn in packs.items():
    out.append(f"/** SVG path data of each glyph in the pack's own viewport. / Her simgenin paketin kendi görünüm alanındaki yolu. */")
    out.append(f"internal fun {pk}Path(glyph: RubyGlyph): String = when (glyph) {{")
    for g in G:
        name, m, l, p = g
        d, filled = fn(m, l, p)
        if filled:
            lucide_filled.append(name)
        src = (m, l, p)[srcname[pk]]
        out.append(f"    // {src}")
        out.append(f"    RubyGlyph.{name} -> " + kt_string(d, 8))
    out.append("}")
    out.append("")
out.append("/** Lucide glyphs drawn filled as well as stroked (solid shift, caps lock, pin). / Lucide'de dolu da çizilenler. */")
out.append("internal val LUCIDE_FILLED: Set<RubyGlyph> = setOf(" + ", ".join("RubyGlyph." + n for n in lucide_filled) + ")")
out.append("")
open(OUT, "w").write("\n".join(out))
print("ok", len(G), "glyphs", os.path.getsize(OUT), "bytes")
