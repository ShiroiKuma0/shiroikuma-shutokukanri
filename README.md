<div align="center">

<img src="assets/shiroikuma/icon.svg" width="120" alt="白い熊 取得管理 icon" />

# 白い熊 取得管理

**AB Download Manager in 白い熊 black and yellow — Android only, restyled end to end.**

A fork of [AB Download Manager](https://github.com/amir1376/ab-download-manager) with **major additions**: **streamed videos from any site saved as one MKV** with the audio languages and subtitles you pick, a redesigned download list with colour-coded states and file types and a filter head that pins what you use, browser history, an always-on pure-yellow-on-black look in which every button is an outlined pill and every colour a settable role, a folding appearance page with a draggable index (72 colour roles, external fonts, text-size and UI scale, list spacing), an app-language picker with flags, category-based settings export/import with headless automation and a verified data door that lets 白い熊 応用管理 back the app up with its data and restore it onto a wiped phone, fork-styled dialogs and notifications that follow you out of the app, and a traced black–yellow icon.

Installs **side-by-side** with the official app (app id `shiroikuma.shutokukanri`).

**📥 Latest release: [`1.12.0+011`](https://github.com/ShiroiKuma0/shiroikuma-shutokukanri/releases/latest)** — [all releases & APK downloads »](https://github.com/ShiroiKuma0/shiroikuma-shutokukanri/releases) · [changelog »](CHANGELOG-shiroikuma.md)

</div>

---

## 🎞️ Streamed videos → one MKV, from any site

While a page in the in-app browser plays a stream — HLS, DASH, Vimeo’s player (also behind a video password) or a plain video file — a floating **↓ ring** appears. It opens a sheet to choose the **quality**, **any number of audio languages** and **any number of subtitles**, and everything chosen lands in **one Matroska file**, each track named with its language. Nothing is re-encoded: the pieces download over the usual connections with pause and resume, and are joined at the end with audio and video in exact sync. DRM-protected or encrypted streams are shown as protected and left alone.

## 📋 A download list you read by colour

Each download carries a stripe in its state’s colour (green finished, yellow downloading, dim yellow waiting, red failed), a tile with its file type’s icon in that type’s colour, the state in words, a progress bar and › to its details; sorted by date, the list falls under date headings with count and total size. Above it sits a fixed **filter head**: a search field with *found / all*, a share bar of the four states, a row of pinned chips (categories coloured as their file types, plus **EPUB** and **PDF**), and a fold-under with every filter group — chips are rearranged, pinned and unpinned by dragging, and every colour and measure is settable on the UI page.

## 🕘 Browser history

Every page that finishes loading in the in-app browser is kept (address, title, time — never what was typed); the empty browser screen shows the recent pages under date headings, and a full, searchable history screen opens from its own pill. Recording can be switched off, the length capped, and the history exported as an optional category.

## 🖤💛 Always black and yellow

There is no theme picker any more: the app is black `#000000` with pure yellow `#FFFF00` text, icons and frames, everywhere, and every yellow is the pure one, never a washed-out material tone. Other colours appear only where they mean something — green for success and for what starts or downloads, red for errors and for what deletes, orange for warnings and for what copies or shares, blue for information and for files and places.

## 💊 Pills, switches and menus you can read at a glance

**Every button is an outlined pill, never a filled slab.** The main action of a dialog has a thick frame and a bold label, every other a thin one, and a button that deletes is red. Switches are outlined pills with a dot. Menus are columns of full-width pills, each with its icon inside, **coloured by what the row does**, so a menu is read by colour before it is read by word. Settings rows carry icons too, and a row that opens a screen is a pill ending in ›.

## 🎛️ 白い熊 取得管理 UI — an appearance page that tunes everything

A dedicated page (top of Settings, or long-press the home hamburger), built as a **folding accordion with a draggable index**: a grid of small chips, one per section, jumps to a section on a tap and reorders the page on a long-press drag. Inside: **72 colour roles**, each set where it belongs — buttons, dialogs, switches, text fields, menus, check boxes, messages, the page itself — with a picker sheet (hex entry, RGB sliders, palette) and a one-tap reset per colour; **external font import** (`.ttf`/`.otf`, every font previewed in its own glyphs); text-size scale; UI scale; download-list spacing. Everything applies live, persists, and travels in the export.

## 🌐 App language, first on the page

The first section sets the app's own language: 日本語 and English pinned on top, and under them a scrolling box with the other well-translated languages, each with its flag, its name in its own words and its tag. The fork's own screens are fully translated in English and Japanese.

## 📤 Category-based settings export/import

The first section of the UI page saves and restores **every settable item in the app** — appearance (every colour role, the page's own arrangement, and the font files themselves, separately selectable), general, download, notification, system/API, proxy, per-host settings, download categories, and browser bookmarks — as a ZIP of plain JSON, one file per selectable category, named `shiroikuma-shutokukanri_<yyyy-MM-dd_HH-mm-ss>.zip`. A settable export directory is queried on page open for the latest export; imports merge instead of wiping, tolerate missing keys, and offer an in-place restart.

## 🤖 保存復元 automation — headless export, no token required

The same export runs **without any UI** when a sister app asks for it: `EXPORT_STATE` writes the one ZIP (honouring an overriding `path` and a subset of category `items`) and answers with its absolute path, real byte count, and human size; `LIST_CATEGORIES` answers with the selectable ids, each carrying its parent and whether it is **on by default**; `CANCEL_EXPORT` stops a run in flight, unwinding at the next entry boundary and leaving the directory exactly as it found it — no short archive, no stray `.part`. Progress is broadcast as **real counts**, never a percentage.

Automation ships **enabled**, and the token is now **opt-in** — a pasted secret cannot survive a wipe, which is exactly the case this serves. 「認証トークンを使う？」 turns it back on, and the token row appears only then; a token sent to the app while it is not asking for one is ignored rather than refused, so a caller configured last year still works.

## 🗄️ The data door — surviving a clean phone

A `ContentProvider` at `<pkg>.automation` lets **白い熊 応用管理** back this app up *with its data* and put it back on a wiped device. It answers `describe` with a header — version, format, and the plain-language list of what a backup holds — so a caller can draw a row and judge compatibility **before** streaming anything, and it is the only door through which an `import` exists at all.

The caller is checked three ways: an exact package name (never a prefix — any sideloaded app may call itself `shiroikuma.evil`), cross-checked against the uid the kernel reports, and finally against a **pinned signing certificate**, because whichever caller is absent from the device is a name anyone can take — and a clean phone is precisely a device where not everything is installed yet.

The backup itself travels through a file descriptor the caller opens, so this app writes bytes and nothing else: no path to race, no file dropped into a directory about to be renamed, encrypted and checksummed around it.

**What a backup is here: settings, not downloads.** Every category is configuration, and nothing walks the download list or the files on disk — so a part-finished multi-gigabyte download cannot be swept in. The corollary, said plainly: **in-progress downloads do not survive a restore.** A restored install comes back with its settings, categories and bookmarks, and an empty queue.

## 👆 A tap opens a download, it does not pause it

Upstream makes a tap on a running download toggle it, which turns the list into a row of
screen-wide pause buttons: the easiest gesture to reach an item is also the one that stops it, and
a mis-tap is undone only by tapping again. Here the tap opens that download's **details dialog**
instead — progress bar, per-part strip, info, speed and on-completion tabs — with pause/resume as
its wide centre action next to cancel. Pausing stays one touch further away and deliberate, and the
details no longer need a long press. A finished item still opens its file on tap, and long-press
still selects.

## 🟨 Fork-styled chrome

Every dialog (add, edit, queues, categories, download info, finished, updater, prompts, …), every in-app flash notification and every brief message (toast) carries the fork's solid yellow border, drawn from colour roles of their own, so each follows the colours you set.

## 🔔 The finished-download box, outside the app too

A download that finishes while you are reading something else announces itself with **the same black box and yellow border** you see in-app — not the white system pill, which cannot be styled at all. It is a real overlay window rendering the app's own notification, so your colors, font and text scale come along; it never takes focus or swallows a tap meant for whatever is underneath, and it falls back to the plain toast if the "display over other apps" permission is withheld. A **short double buzz** lands with it, on by default and switchable in settings.

## 🐻‍❄️ Traced black–yellow icon

The launcher and in-app icon are redrawn in the fork's traced style: a yellow-outlined download glyph with black interiors on a black square.

## 📦 Lean Android packaging

Android APK only (the desktop app is not shipped), arm64-v8a only, signed releases, and fork versioning `<upstream>+<build>` (e.g. `1.10.2+001`) that stays upgrade-monotonic across upstream releases.

---

## Built on AB Download Manager

A fork of [amir1376/ab-download-manager](https://github.com/amir1376/ab-download-manager) (app id `shiroikuma.shutokukanri`, so it coexists with the official build). All download-engine features — queues, schedulers, browser integration, multi-connection downloads — come from upstream, which does the heavy lifting. The code remains under the [Apache License 2.0](LICENSE).

## Building

```bash
git clone git@github.com:ShiroiKuma0/shiroikuma-shutokukanri.git
cd shiroikuma-shutokukanri
git checkout custom

# Signed release APK → ~/tmp/shiroikuma-shutokukanri_<version>_arm64-v8a.apk
JAVA_HOME=/path/to/jdk-21 ./gradlew buildApk
```

Requires the Android SDK (`sdk.dir` in `local.properties`) and a `keystore.properties` in the repo root for release signing; the JDK 25 toolchain is auto-provisioned by the foojay resolver.
