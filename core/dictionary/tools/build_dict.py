#!/usr/bin/env python3
# Cleans the raw FrequencyWords lists (hermitdave/FrequencyWords, data CC-BY-SA 4.0) into the bundled
# "word count" files the engine loads. Runs on a developer machine only, never in the app.
# Ham FrequencyWords listelerini motorun yüklediği "kelime sayı" dosyalarına temizler.
# Yalnız geliştirici makinesinde çalışır, uygulamada değil.
#
# Usage / Kullanım:
#   python3 -I core/dictionary/tools/build_dict.py <raw_dir> app/src/main/assets/dict
# <raw_dir> must contain tr_50k.txt and en_50k.txt.
import re
import sys
from collections import defaultdict

TR_LETTERS = re.compile(r"^[a-zçğıöşüâîû]+$")
EN_LETTERS = re.compile(r"^[a-z]+(?:'[a-z]+)?$")
TRIPLE = re.compile(r"(.)\1\1")
TR_FOLD = str.maketrans("çğıöşüâîû", "cgiosuaiu")
MAX_LEN = 24
KEEP = 48000

# Single letters that are real words. / Gerçek kelime olan tek harfler.
TR_SINGLE = {"o", "a", "e"}
EN_SINGLE = {"a", "i"}

# Common misspellings that subtitle corpora contain; they must not count as known words.
# Altyazı derlemlerindeki yaygın yazım hataları; bilinen kelime sayılmamalılar.
EN_MISSPELLINGS = {
    "helo", "teh", "thier", "recieve", "wich", "becuase", "beleive", "untill", "alot",
    "definately", "seperate", "tommorow", "tomorow", "freind", "wierd", "goverment",
    "occured", "accomodate", "truely", "thats", "whats", "youre", "theyre", "doesnt",
    "didnt", "isnt", "wasnt", "couldnt", "wouldnt", "shouldnt", "havent", "hasnt", "arent",
    "werent", "dont", "im", "ive", "youve", "youll", "theyll", "itll", "lets'", "ill'",
}


def tr_lower(s):
    # Python's lower() turns İ into i + combining dot; map dotted/dotless I first.
    # Python lower() İ'yi i + birleşik noktaya çevirir; önce noktalı/noktasız I eşlenir.
    return s.replace("İ", "i").replace("I", "ı").lower()


def read(path, lower):
    counts = defaultdict(int)
    with open(path, encoding="utf-8") as f:
        for line in f:
            parts = line.split()
            if len(parts) != 2 or not parts[1].isdigit():
                continue
            counts[lower(parts[0])] += int(parts[1])
    return counts


def clean_tr(raw):
    out = {}
    for w, c in raw.items():
        if not TR_LETTERS.match(w) or len(w) > MAX_LEN or TRIPLE.search(w):
            continue
        if len(w) == 1 and w not in TR_SINGLE:
            continue
        # q, w, x are not Turkish letters: these are foreign words/names.
        # q, w, x Türkçe harf değil: yabancı kelime ya da ad.
        if any(ch in w for ch in "qwx"):
            continue
        out[w] = c
    # Drop ASCII spellings of diacritic words ("cok" for "çok") when the real form is far more common,
    # otherwise the engine would treat the typo as a known word and never correct it.
    # Ratio 40 keeps real pairs such as yas/yaş (3x) and bas/baş (4x).
    # Gerçek biçim çok daha yaygınsa şapkasız yazımı ("çok" için "cok") at; yoksa motor yazım hatasını
    # bilinen kelime sayar ve hiç düzeltmez. 40 oranı yas/yaş (3 kat), bas/baş (4 kat) gibi gerçek çiftleri korur.
    best_by_fold = defaultdict(int)
    for w, c in out.items():
        f = w.translate(TR_FOLD)
        if f != w:
            best_by_fold[f] = max(best_by_fold[f], c)
    for w in list(out):
        if w.translate(TR_FOLD) == w and best_by_fold.get(w, 0) >= 40 * out[w]:
            del out[w]
    return out


# Contractions are split by the corpus tokenizer ("don" + "'t"); rebuild the useful ones.
# share = fraction of the suffix token count given to this contraction (rough, only for ranking).
# Derlem ayırıcısı kısaltmaları böler ("don" + "'t"); yararlı olanları yeniden kur.
# share = ek belirtecinin sayısından bu kısaltmaya verilen pay (kaba, yalnız sıralama için).
EN_CONTRACTIONS = {
    "'m": {"i'm": 1.0},
    "'re": {"you're": 0.5, "we're": 0.25, "they're": 0.25},
    "'ll": {"i'll": 0.5, "you'll": 0.2, "we'll": 0.15, "it'll": 0.05, "they'll": 0.05, "he'll": 0.05},
    "'ve": {"i've": 0.5, "you've": 0.25, "we've": 0.15, "they've": 0.1},
    "'d": {"i'd": 0.5, "you'd": 0.2, "we'd": 0.1, "he'd": 0.1, "she'd": 0.05, "they'd": 0.05},
    "'s": {"it's": 0.3, "that's": 0.2, "what's": 0.1, "he's": 0.1, "let's": 0.08, "she's": 0.06,
           "there's": 0.06, "who's": 0.02, "where's": 0.02, "here's": 0.02},
    "'t": {"can't": 0.12, "won't": 0.06, "ain't": 0.01},
}
# Stems left behind by "n't" splitting: their count becomes the contraction's count.
# "n't" ayrımından kalan gövdeler: sayıları kısaltmanın sayısı olur.
EN_NT_STEMS = ["don", "didn", "doesn", "isn", "wasn", "couldn", "wouldn", "shouldn", "haven",
               "hasn", "aren", "weren"]
# Real words that look like a contraction without apostrophe; never drop them.
# Kesmesiz kısaltmaya benzeyen gerçek kelimeler; asla atılmaz.
EN_REAL = {"its", "well", "were", "hell", "shell", "id", "wed", "shed", "hed", "lets", "cant",
           "wont", "ill", "whos", "heres", "shes", "hes", "theres", "wheres", "haven", "don"}


def clean_en(raw_all):
    out = {}
    for w, c in raw_all.items():
        if w.startswith("'"):
            continue
        if not EN_LETTERS.match(w) or len(w) > MAX_LEN or TRIPLE.search(w):
            continue
        if len(w) == 1 and w not in EN_SINGLE:
            continue
        if w in EN_MISSPELLINGS:
            continue
        out[w] = c
    for suffix, table in EN_CONTRACTIONS.items():
        total = raw_all.get(suffix, 0)
        for word, share in table.items():
            out[word] = max(out.get(word, 0), int(total * share))
    for stem in EN_NT_STEMS:
        c = raw_all.get(stem, 0)
        if c == 0:
            continue
        out[stem + "'t"] = max(out.get(stem + "'t", 0), c)
        if stem in ("haven", "don"):
            out[stem] = max(1, c // 50)  # keep the real word, but rare / gerçek kelime kalsın ama nadir
        else:
            out.pop(stem, None)
    for w in [w for w in out if "'" in w]:
        bare = w.replace("'", "")
        if bare not in EN_REAL:
            out.pop(bare, None)
    return out


def write(path, words):
    items = sorted(words.items(), key=lambda kv: (-kv[1], kv[0]))[:KEEP]
    with open(path, "w", encoding="utf-8") as f:
        for w, c in items:
            f.write(f"{w} {c}\n")
    return len(items)


def main():
    raw_dir, out_dir = sys.argv[1], sys.argv[2]
    tr = clean_tr(read(f"{raw_dir}/tr_50k.txt", tr_lower))
    en_raw = read(f"{raw_dir}/en_50k.txt", str.lower)
    en = clean_en(en_raw)
    print("tr", write(f"{out_dir}/tr.txt", tr))
    print("en", write(f"{out_dir}/en.txt", en))


if __name__ == "__main__":
    main()
