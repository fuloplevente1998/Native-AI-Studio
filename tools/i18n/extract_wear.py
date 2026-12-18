#!/usr/bin/env python3
"""FIXES 205 – Wear overlay: builds the Wear source catalog and audits coverage.

python3 tools/i18n/extract_wear.py [--write] [--audit]

Catalog: wear/src/i18n/source_wear.json = Hungarian key -> {"en": ..., "f": ...}.
Sources: the existing hu/en/de/ro Wear mechanisms (WearLocalizedText, WearGpsText193,
WearOwnershipText193, WearSaveSyncText, WearMenu216, wearSummaryText, wearV2Text,
wearPulseLineText, WearCalendarLayout, WearHomeDashboard captions, dailyText,
WearTouchCopy189) plus the RAW table below for literals that used to sit directly
in code (their English equivalents were written for this catalog).

Audit mode scans every wear main-source .kt file for Hungarian-looking string
literals and reports those that are neither catalog keys, nor known en/de/ro
table values, nor allowlisted. It must print 0 before the work is done.
"""
import json, os, re, sys

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
WEAR = os.path.join(ROOT, "wear", "src", "main", "java", "com", "repforge", "app", "wear")
CATALOG_PATH = os.path.join(ROOT, "wear", "src", "i18n", "source_wear.json")

STR = r'"((?:[^"\\]|\\.)*)"'


def unescape(s):
    return (s.replace("\\n", "\n").replace("\\t", "\t").replace('\\"', '"')
             .replace("\\'", "'").replace("\\$", "$").replace("\\\\", "\\"))


def read(name):
    with open(os.path.join(WEAR, name), encoding="utf-8") as fh:
        return fh.read()


def strings(text):
    return [unescape(m.group(1)) for m in re.finditer(STR, text)]


# ---------------------------------------------------------------- mechanisms
def from_localized_text(cat, foreign):
    src = read("WearLocalizedText.kt")
    for m in re.finditer(STR + r"\s+to\s+listOf\(" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\)", src):
        hu, en, de, ro = (unescape(m.group(i)) for i in (1, 2, 3, 4))
        cat[hu] = {"en": en, "f": "WearLocalizedText"}
        foreign.update((de, ro))


def _lang_maps(src, langs=("hu", "en", "de", "ro")):
    """Split a file into its per-language mapOf blocks by `"xx" to mapOf(` markers."""
    marks = [(m.start(), m.group(1)) for m in re.finditer(r'"(hu|en|de|ro)"\s+to\s+(?:mapOf|listOf)\(', src)]
    out = {}
    for i, (pos, lang) in enumerate(marks):
        end = marks[i + 1][0] if i + 1 < len(marks) else len(src)
        out[lang] = src[pos:end]
    return out


def _pairs(block):
    return {unescape(m.group(1)): unescape(m.group(2))
            for m in re.finditer(STR + r"\s+to\s+" + STR, block)}


def from_keyed_maps(cat, foreign, filename, label):
    blocks = _lang_maps(read(filename))
    hu, en = _pairs(blocks["hu"]), _pairs(blocks["en"])
    for lang in ("de", "ro"):
        foreign.update(_pairs(blocks[lang]).values())
    for key, hu_text in hu.items():
        if hu_text in cat:
            continue
        cat[hu_text] = {"en": en[key], "f": label}


def from_gps(cat, foreign):
    from_keyed_maps(cat, foreign, "WearGpsText193.kt", "WearGpsText193")
    src = read("WearGpsText193.kt")
    m = re.search(r"private val received=mapOf\((.*)\)", src)
    pairs = _pairs(m.group(1))
    cat.setdefault(pairs["hu"], {"en": pairs["en"], "f": "WearGpsText193"})
    foreign.update((pairs["de"], pairs["ro"]))


def from_save_sync(cat, foreign):
    src = read("WearSaveSyncText.kt")
    for m in re.finditer(r"syncText\(" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR, src):
        hu, en, de, ro = (unescape(m.group(i)) for i in (1, 2, 3, 4))
        hu = hu.replace("${state.pending}", "%d")
        en = en.replace("${state.pending}", "%d")
        cat.setdefault(hu, {"en": en, "f": "WearSaveSyncText"})
        foreign.update((de, ro))


def from_menu(cat, foreign):
    src = read("WearMenu216.kt")
    blocks = _lang_maps(src)
    lists = {}
    for lang, block in blocks.items():
        m = re.search(r"listOf\((.*)\)", block, re.S)
        lists[lang] = strings(m.group(1))
    for hu, en in zip(lists["hu"], lists["en"]):
        cat.setdefault(hu, {"en": en, "f": "WearMenu216"})
    for lang in ("de", "ro"):
        foreign.update(lists[lang])


def from_label_lists(cat, foreign, filename, label):
    src = read(filename)
    for m in re.finditer(STR + r"\s*->\s*listOf\(" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\)", src):
        hu, en, de, ro = (unescape(m.group(i)) for i in (2, 3, 4, 5))
        cat.setdefault(hu, {"en": en, "f": label})
        foreign.update((de, ro))


def from_pulse_line(cat, foreign):
    src = read("WearWorkoutHandoverHr.kt")
    for m in re.finditer(r"listOf\(" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\)", src):
        hu, en, de, ro = (unescape(m.group(i)) for i in (1, 2, 3, 4))
        if hu.startswith("♥"):
            continue
        cat.setdefault(hu, {"en": en, "f": "WearWorkoutHandoverHr"})
        foreign.update((de, ro))


def from_calendar(cat, foreign):
    src = read("WearCalendarLayout.kt")
    cat.setdefault("%d. hét", {"en": "Week %d", "f": "WearCalendarLayout"})
    foreign.update(("KW %d", "Săpt. %d"))
    m = re.search(r"fun wearCalendarDayLabel.*?\{", src, re.S)
    lists = re.findall(r"listOf\(([^)]*)\)", src[m.start():])
    parsed = [strings(x) for x in lists[:4]]
    for hu, en in zip(parsed[0], parsed[1]):
        cat.setdefault(hu, {"en": en, "f": "WearCalendarLayout"})
    for extra in parsed[2:]:
        foreign.update(extra)


def from_daily_text(cat, foreign):
    src = read(os.path.join("ui", "WearDailyHealthScreen.kt"))
    for m in re.finditer(r"dailyText\(" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\s*,\s*" + STR + r"\)", src):
        hu, en, de, ro = (unescape(m.group(i)) for i in (1, 2, 3, 4))
        cat.setdefault(hu, {"en": en, "f": "WearDailyHealthScreen"})
        foreign.update((de, ro))


def from_touch_copy(cat, foreign):
    src = read("WearTouchLock189.kt")
    blocks = {}
    for m in re.finditer(r'"(en|de|ro)"\s*->\s*WearTouchCopy189\(([^)]*)\)', src):
        blocks[m.group(1)] = strings(m.group(2))
    m = re.search(r"else\s*->\s*WearTouchCopy189\(([^)]*)\)", src)
    hu = strings(m.group(1))
    for h, e in zip(hu, blocks["en"]):
        cat.setdefault(h, {"en": e, "f": "WearTouchLock189"})
    for lang in ("de", "ro"):
        foreign.update(blocks[lang])


# ---------------------------------------------------------------- raw literals
# Hungarian literals that sat directly in code (no translation path). The English
# equivalents were written for this catalog; the call sites now use
# wearText()/wearFormat() (or the owning mechanism's overlay lookup).
RAW = {
    # MainActivity toasts / published messages
    "Az edzés nem érkezett meg\n%s": "The workout has not arrived\n%s",
    "Az edzés átadása még nincs visszaigazolva. Ellenőrizd a telefon állapotát.": "The workout transfer is not confirmed yet. Check the phone status.",
    "A mérés indulása még nem igazolt. Nyisd meg az Órás mérések oldalt.": "The recording start is not confirmed yet. Open the Watch measurements page.",
    "Pontos helyengedély nélkül az órás GPS kikapcsolva marad. Az engedélyezett szenzorok mérése folytatódhat.": "Without precise location permission the watch GPS stays off. Approved sensors can keep recording.",
    "Órás méréshez engedély szükséges.": "Permission is needed for watch recording.",
    "Órás mérés kikapcsolva. Az Órás mérések oldalon bekapcsolhatod.": "Watch recording is off. You can enable it on the Watch measurements page.",
    "Az órás méréshez szenzorengedély szükséges.": "Sensor permission is needed for watch recording.",
    "A mérés nem indítható: %s": "Recording cannot start: %s",
    "Érvénytelen edzésindítás. Nyisd meg az aktuális edzést.": "Invalid workout start. Open the current workout.",
    "A telefon nem érhető el. Ellenőrizd a kapcsolatot.": "The phone is unreachable. Check the connection.",
    "A telefon nem érhető el.": "The phone is unreachable.",
    "A sorozat közben változott. Nyisd meg újra.": "The set changed in the meantime. Open it again.",
    "A mentés nem sikerült. Próbáld újra a Mentés és szinkron oldalon.": "Saving failed. Retry on the Save and sync page.",
    "A mentés nem sikerült. Az edzés adatai megmaradtak az órán.": "Saving failed. The workout data stayed on the watch.",
    "Megnyitva a telefonon": "Opened on the phone",
    # WearHealthService notification + fail() messages
    "Edzésmérés": "Workout recording",
    "TrainPilot edzésmérés": "TrainPilot workout recording",
    "A mérés kikapcsolt kijelzővel is folytatódik": "Recording continues with the screen off",
    "Mérés leállítása": "Stop recording",
    "A méréshez helyhozzáférés szükséges.": "Location access is needed for recording.",
    "Másik alkalmazás már edzést mér. A TrainPilot nem szakította meg.": "Another app is already recording a workout. TrainPilot did not interrupt it.",
    "Korábbi órás mérés tulajdonosa nem igazolható; nyisd meg az órás alkalmazást.": "The owner of the earlier watch recording cannot be verified; open the watch app.",
    "Az órás méréshez nyisd meg a TrainPilotot.": "Open TrainPilot for watch recording.",
    "Ezen az órán ez az edzéstípus nem mérhető.": "This workout type cannot be recorded on this watch.",
    "Az óra nem kínál támogatott mérési adatot.": "The watch offers no supported recording data.",
    "Mérési hiba: %s": "Recording error: %s",
    "ellenőrizd az engedélyeket": "check the permissions",
    "A mérési kapcsolat nem indult: %s": "The recording connection did not start: %s",
    "Az utolsó mérési csomag nem érkezett meg; a megőrzött adatok láthatók.": "The last recording packet has not arrived; the kept data is shown.",
    "A mérés lezárása nem sikerült: %s": "Ending the recording failed: %s",
    "A mérés megszakadt a háttérben.": "The recording was interrupted in the background.",
    # WearBackgroundMeasurement published messages
    "Órás mérés kikapcsolva.": "Watch recording is off.",
    # WearBackgroundSensorAccess dialog
    "Automatikus órás edzésmérés": "Automatic watch workout recording",
    "Ha a telefonon indítasz edzést, a TrainPilot az órán is megpróbálja elindítani a pulzusmérést anélkül, hogy megnyitnád az alkalmazást. Ehhez külön háttér-szenzorengedély szükséges. Ez opcionális; elutasítás esetén továbbra is mérhetsz a megnyitott óraalkalmazással. Az engedélyt később a rendszerbeállításokban módosíthatod.": "If you start a workout on your phone, TrainPilot also tries to start heart-rate recording on the watch without opening the app. This needs a separate background sensor permission. It is optional; if you decline, you can still record with the watch app open. You can change the permission later in system settings.",
    "Engedélyezés": "Allow",
    "Most nem": "Not now",
    # WearRecordingState status / retry labels (shown on the health screen)
    "Mérés indítása…": "Starting recording…",
    "Újrakapcsolódás a méréshez…": "Reconnecting to recording…",
    "Mérés folyamatban · háttérben is": "Recording in progress · also in background",
    "Az órás mérés szünetel": "Watch recording is paused",
    "Mérés lezárása…": "Ending recording…",
    "Mérés befejezve": "Recording finished",
    "Helyszolgáltatás kikapcsolva": "Location services off",
    "Pontos helyengedély szükséges": "Precise location permission needed",
    "A mérés megszakadt": "Recording interrupted",
    "Mérés megszakadt": "Recording interrupted",
    "Mérés kikapcsolva": "Recording off",
    "Az aktuális edzés mérése még nem indult": "The current workout recording has not started yet",
    "Mérés a következő edzésnél": "Recording at the next workout",
    "Helyadatok bekapcsolása": "Enable location",
    "Aktuális edzés mérése": "Current workout recording",
    "Legutóbbi adat": "Latest data",
    "Újrakapcsolódás…": "Reconnecting…",
    # WearClosureStore stored user-facing messages (translated at display)
    "A telefon ezt a lezárást már nem aktuálisnak jelölte. Ellenőrizd az állapotot, majd próbáld újra.": "The phone marked this closure as outdated. Check the status, then retry.",
    "A telefon nem igazolta a lezárást. Az órán megőrzött kérés újrapróbálható.": "The phone did not confirm the closure. The request kept on the watch can be retried.",
    "Nem érkezett telefonos visszaigazolás. A lezárási kérés újraküldhető.": "No phone confirmation arrived. The closure request can be resent.",
    "A lezárási kérés elküldése nem sikerült. Próbáld újra.": "Sending the closure request failed. Retry.",
    "A lezárás még nincs visszaigazolva. Az órán megőrzött kérés újrapróbálható.": "The closure is not confirmed yet. The request kept on the watch can be retried.",
    "A helyi mentés nem sikerült.": "Local saving failed.",
    # WearSurfaces glance / complication
    "Mentés várakozik": "Save pending",
    "Az edzés az órán megmaradt": "The workout stayed on the watch",
    "Nyisd meg az alkalmazást": "Open the app",
    "Szinkron": "Sync",
    "%d rögzített sorozat": "%d recorded sets",
    # Tile service
    "▶ Folytatás": "▶ Resume",
    "▶ Megnyitás": "▶ Open",
    # Health / journal screen templates
    "Frissítve: %s": "Updated: %s",
    "Összes mért energia: %s kcal": "Total measured energy: %s kcal",
    "Átlagpulzus: %s bpm": "Average heart rate: %s bpm",
    "Órás mérési idő: %s s": "Watch recording time: %s s",
    "Edzéskalória: %s kcal": "Workout calories: %s kcal",
    "Ablak összenergiája: %s kcal": "Window total energy: %s kcal",
    "Aktív energia: %s kcal": "Active energy: %s kcal",
    "Egészségapp edzésideje: %s perc": "Health app workout time: %s min",
    "Lépések: %s": "Steps: %s",
    "perc": "min",
    # Stored health messages, translated at display time (the stored Hungarian
    # value feeds WearHealthFutures keyword matching, so it must not change)
    "A mérési szolgáltatás pontos helyengedélyt kér. Engedélyezés: Aktuális edzés mérése.": "The recording service needs precise location permission. Allow it under: Current workout recording.",
    "Az óra helyszolgáltatása ki van kapcsolva. Kapcsold be a Helyadatok beállításnál, majd próbáld újra.": "The watch location services are off. Turn them on in the Location settings, then retry.",
    # Composed patterns matched by WearOverlay template matching at display time
    "%d/%d sorozat kész": "%d/%d sets done",
    "%d lépés": "%d steps",
    # Home dashboard settings caption (the central map has "Beállít."; this one differs)
    "Beáll.": "Settings",
}

ALLOWLIST = {
    "engedély",            # WearHealthFutures: keyword matched inside provider error texts
    "másik alkalmazás",    # WearHealthFutures: keyword matched inside provider error texts
    "/láb", "/kar",        # WatchHomeStore / WorkoutSnapshotStore: unit identifiers in stored data
    "A mérési szolgáltatás nem adott vissza adatot.",  # exception message (WearHealthFutures)
    "Edzés",               # WatchMiniJournal: fallback day name stored in journal data
    "[0-9]+/[0-9]+ sorozat kész",  # regex pattern in WearLocalizedText
    "<ok> <másodperc>s",   # WearClosureStore: duration format parsed from stored data
    "lépések", "kerék", "séta",  # WearRecordingState: keywords matched against workout data (units/names)
}

HU_CHARS = re.compile(r"[áéíóőúűÁÉÍÓŐÚŰ]")
HU_WORDS = re.compile(r"\b(perc|Szinkron|Most nem)\b")


def normalize_template(s):
    s = re.sub(r"\$\{[^}]*\}", "%s", s)
    s = re.sub(r"\$[A-Za-z_][A-Za-z0-9_]*", "%s", s)
    return s


def build_catalog():
    cat, foreign = {}, set()
    from_localized_text(cat, foreign)
    from_gps(cat, foreign)
    from_keyed_maps(cat, foreign, "WearOwnershipText193.kt", "WearOwnershipText193")
    from_save_sync(cat, foreign)
    from_menu(cat, foreign)
    from_label_lists(cat, foreign, os.path.join("ui", "WearFinishPreview.kt"), "WearFinishPreview")
    from_label_lists(cat, foreign, os.path.join("ui", "WearWorkoutV2.kt"), "WearWorkoutV2")
    from_pulse_line(cat, foreign)
    from_calendar(cat, foreign)
    from_daily_text(cat, foreign)
    from_touch_copy(cat, foreign)
    cat.setdefault("Telefon", {"en": "Phone", "f": "WearLocalizedText"})
    for hu, en in RAW.items():
        cat.setdefault(hu, {"en": en, "f": "raw"})
    return cat, foreign


def strip_comments(src):
    src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)
    return "\n".join(re.sub(r"(?<!:)//.*$", "", line) for line in src.splitlines())


def audit(cat, foreign):
    keys = set(cat)
    bad = []
    for dirpath, _dirs, files in os.walk(os.path.join(ROOT, "wear", "src", "main", "java")):
        for name in sorted(files):
            if not name.endswith(".kt"):
                continue
            path = os.path.join(dirpath, name)
            src = strip_comments(open(path, encoding="utf-8").read())
            for m in re.finditer(STR, src):
                raw = unescape(m.group(1))
                if not (HU_CHARS.search(raw) or HU_WORDS.search(raw)):
                    continue
                norm = normalize_template(raw)
                variants = {norm, norm.replace("%s", "%d")}
                if variants & keys or raw in keys or raw in foreign or variants & foreign or raw in ALLOWLIST or norm in ALLOWLIST:
                    continue
                bad.append((os.path.relpath(path, ROOT), raw))
    return bad


def main():
    cat, foreign = build_catalog()
    if "--write" in sys.argv:
        os.makedirs(os.path.dirname(CATALOG_PATH), exist_ok=True)
        with open(CATALOG_PATH, "w", encoding="utf-8") as fh:
            json.dump(cat, fh, ensure_ascii=False, indent=1, sort_keys=True)
        print("catalog written:", len(cat), "keys")
    if "--audit" in sys.argv:
        bad = audit(cat, foreign)
        for path, raw in bad:
            print("UNCOVERED |", path, "|", raw[:120])
        print("audit uncovered:", len(bad))
        return 1 if bad else 0
    if "--write" not in sys.argv and "--audit" not in sys.argv:
        print("catalog keys:", len(cat))
    return 0


if __name__ == "__main__":
    sys.exit(main())
