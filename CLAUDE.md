# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**白い熊 取得管理** — a personal fork of [AB Download Manager](https://github.com/amir1376/ab-download-manager),
an open-source download manager written in Kotlin / Compose Multiplatform. Upstream ships both a
desktop app and an Android app; **we build and ship only the Android APK** (the `android:app` module).

This repository (`ShiroiKuma0/shiroikuma-shutokukanri`) is a fork. We track upstream
(`amir1376/ab-download-manager`) and layer our own customizations on top of it.

## Fork Workflow — READ THIS FIRST

This is the most important section. The whole point of this repo is to maintain a small set of
customizations on top of upstream and rebuild as upstream releases new versions.

### Git remotes & branches

- `origin` → `git@github.com:ShiroiKuma0/shiroikuma-shutokukanri` — our fork (push here).
- `upstream` → `https://github.com/amir1376/ab-download-manager.git` — the original (fetch-only; its push address is `DISABLED`).
- **`master`** is set to the upstream release tag the fork is built on. We do **not** develop on it.
- **`custom`** is our development branch. **All our work lives here.** This is the default working branch.

### Our customizations (what makes this a fork)

| What | Value | Where |
| --- | --- | --- |
| Installed app ID | `shiroikuma.shutokukanri` | `gradle.properties` → `APP_ID`, applied in `android/app/build.gradle.kts` |
| Code namespace | `com.abdownloadmanager.android` (unchanged from upstream) | `android/app/build.gradle.kts` |
| App launcher label | `白い熊 取得管理` | `app_name` / `app_short_name` in `android/app/src/main/res/values/strings.xml` |
| Main-screen header title | `白い熊 取得管理` (hardcoded, replaces `Res.string.app_title`) | `android/app/src/main/kotlin/com/abdownloadmanager/android/pages/home/HomePage.kt` |
| Download-list tap | A tap on an unfinished download opens its details dialog (which already holds pause/resume); upstream toggled pause/resume in place | `onItemClicked` in `android/app/src/main/kotlin/com/abdownloadmanager/android/pages/home/HomeComponent.kt` |
| App icon | Traced black–yellow style: yellow-outlined glyph, black interiors, black square; source SVG `assets/shiroikuma/icon.svg` | launcher: `android/app/src/main/res/drawable/ic_launcher_{foreground,background,monochrome}.xml`; in-app: `shared/resources/src/commonMain/kotlin/com/abdownloadmanager/resources/icons/AppIcon.kt` |
| Black-yellow look | The app is **always** black-yellow: upstream's theme picker is removed (`DefaultThemes.getAll()` offers the one fork theme). Every colour is a **role** — `SkRole` in `shared/app/.../ui/theme/sk/SkRoles.kt`, where the two primaries `#FFFF00` / `#000000` and the meaning colours are written **once**. The MIXED way (白い熊, 2026-11-29): upstream's screens keep reading `myColors`, which `SkPalette.toMyColors()` feeds from the foundation roles; everything the fork draws reads per-item roles through `skColor(role)` / `LocalSkPalette` | `shared/app/.../ui/theme/sk/` (`SkRoles.kt`, `SkWidgets.kt`, `SkText.kt`, `SkLanguages.kt`); overrides stored in `ShiroikumaUiModel.roles` (`android/app/.../storage/ShiroikumaUiSettings.kt`) |
| Pills, switches, menus | One hook each, in upstream's own widgets, so every screen (and the desktop app) follows: `ActionButton` / `PrimaryMainActionButton` → `SkPill` (main = 3 dp bold, a deleting label red, never filled); `Switch` → `SkSwitchShape` (outlined, a dot); menu rows → `SkMenuRow` / `SkMenuDivider` (full-width pills, icons coloured by `skIconRoleFor(icon)`); check boxes, radio buttons, text fields, flash notifications and tooltips read their roles | `shared/app/.../ui/widget/{ActionButton,MainActionButton,Switch,CheckBox,RadioButton,MyTextField,Notification,Tooltip,PrimaryMainIconButton,AddUrlButton}.kt`, `shared/app/.../ui/widget/menu/custom/SubMenu.kt`, `android/app/.../ui/menu/Menu.kt`, `android/app/.../ui/SheetUI.kt` |
| 白い熊 取得管理 UI page | A folding accordion with a draggable chip index: the App settings pill, then one chip per section (`SkSection`, order = default order, "App language" first), every section folded by default; order and fold state in `ShiroikumaUiModel.sectionOrder` / `sectionsOpen` (exported). Each colour role is a swatch row in the section of its item, ↺ resets one, *Reset all colours* and *Reset section order* in Maintenance. Entry at top of Settings + long-press on the home hamburger | `android/app/.../pages/shiroikumaui/` (`ShiroikumaUiPage.kt`, `SkChipIndex.kt`, `SkLanguageDialog.kt`, `SkLanguage.kt`, `SkPickers.kt`, `ShiroikumaUiComponent.kt`), fonts `android/app/.../util/ShiroikumaFonts.kt` |
| App language | First section of the UI page; one stored value, upstream's own. Offered: 日本語, English, then the languages translated to four fifths or more (`SK_LISTED_LANGUAGES`, also filtering upstream's language setting). Flags are bundled PNGs from Noto Color Emoji, made by `tools/sk_flags.py` | `shared/app/.../ui/theme/sk/SkLanguages.kt`, `android/app/src/main/res/drawable-nodpi/sk_flag_*.png` |
| Fork strings | Every string the fork adds is an `SkText(en, ja)` — in Kotlin, never in upstream's locale files, so a release cannot conflict with them. Japanese shows when the app's language is Japanese, English otherwise. **A new string is added to `SkS` with both languages** | `android/app/.../util/SkS.kt`, `shared/app/.../ui/theme/sk/SkText.kt` |
| Settings export/import | Kōjiki category-ZIP (`shiroikuma-shutokukanri_<yyyy-MM-dd_HH-mm-ss>.zip`, one `<id>.json` per category + `fonts/`), merge-not-wipe import; first section of the UI page | `android/app/.../pages/shiroikumaui/ShiroikumaExport.kt`, `ExportImportSheet.kt` |
| 保存復元 automation | Token-gated **headless** export driven by 白い熊 自由作業盤: `<pkg>.action.EXPORT_STATE` / `.LIST_CATEGORIES` (`id⇥label⇥parent⇥on\|off`) / `.CANCEL_EXPORT` (fire-and-forget; unwinds at the next entry, deletes the `.part`, answers `ERROR:cancelled`), broadcast reply (`OK:<path>\|<bytes>\|<human>\|<n> categories`), count-based progress broadcasts; master switch (default off) + token rows at the bottom of the Export/Import section | `android/app/.../automation/StateExportReceiver.kt`, `AutomationAuth.kt`, receiver in `AndroidManifest.xml` |
| Stream downloads → one MKV | The in-app browser shows every request to `SkStreamDetector` (HLS, DASH, Vimeo config / playlist JSON, plain video files); a floating ↓ ring opens a picker (one quality, any audios, any subtitles). The choice travels in the link as `#skstream=<base64 JSON>`; `SkStreamDownloader` (registered beside upstream's HTTP and HLS downloaders) fetches every track's segments as parts and `SkStreamMuxer` joins them — MediaExtractor into an own Matroska writer, WebVTT as text tracks. DRM / encrypted streams are refused | engine: `downloader/core/src/androidMain/kotlin/ir/amirab/downloader/skstream/`; app: `android/app/.../skstream/` (detector, ring, picker, `ui/` = the DownloaderInUi clone); hook in `pages/browser/DownloadInterceptor.kt`, `BrowserComponent.kt`, `BrowserUi.kt`, `di/Di.kt` |
| Download list and filters | The main screen's list is the fork's: a fixed head (search field with found/all and clear-all ✕, share bar of the four states, the row of tokens or pinned chips, the fold button) and the fold-under as the list's first item; rows with state stripe, type tile, state word, bar and ›; date headings with count and size only while sorted by date added. It reads and writes upstream's own `filterState` and sort. Roles in the UI page sections `DOWNLOAD_LIST` and `FILTERS`; pins and order in `ShiroikumaUiModel.home*` (exported); the bottom bar keeps only ☰ and ＋ | `android/app/.../pages/home/sk/` (`SkHomeModel.kt`, `SkHomeHead.kt`, `SkHomeList.kt`, `SkHomeScreen.kt`); hooks in `HomePage.kt`, `BottomNavigation.kt` |
| Browser history | Visits recorded when the active tab finishes loading (`BrowserUi` → `BrowserComponent.recordVisit`), one per address, newest first, capped by `browserHistoryLimit`; kept in `filesDir/sk_browser_history.json`. Recent pages on the empty browser screen, full searchable screen from the 履歴 pill or the ☰ menu. Settings and roles in the UI page section `BROWSER`; export category `history`, `defaultOn = false` | `android/app/.../skbrowser/` (`SkBrowserHistory.kt`, `SkHistoryUi.kt`); hooks in `pages/browser/BrowserComponent.kt`, `BrowserUi.kt` |
| Fork versioning | `VERSION_NAME` + `BUILD_NUMBER` override of upstream's git-tag versioning; plain `FORK_VERSION_CODE` | `gradle.properties` + root `build.gradle.kts` |
| ABI | arm64-v8a only (`ndk.abiFilters`) | `android/app/build.gradle.kts` |
| Signing | `shiroikuma-shutokukanri.jks` via gitignored `keystore.properties` | `~/.android-keystores/shiroikuma-shutokukanri.jks`, alias `abdm` |
| JDK toolchain auto-provisioning | foojay resolver enabled (upstream has it commented out) | `settings.gradle.kts` |

The app ID is deliberately changed so this fork installs **alongside** upstream without conflict. The
namespace stays `com.abdownloadmanager.android` so `R`/`BuildConfig` and all source packages remain
unchanged — only the installed package id differs.

### Versioning & APK naming

Upstream derives its version from **git tags** (`git-version-plugin` in the root `build.gradle.kts`).
Our `custom` branch always sits between tags, so the root `build.gradle.kts` is patched to take the
version from `gradle.properties` instead:

- `VERSION_NAME` **is the upstream release tag the fork is built on**, without the `v`.
- `BUILD_NUMBER` is our build counter for the **next** build, stored as a plain integer and written
  zero-padded to three digits in the version (`1.11.4+005`), so APK names and release tags sort in
  build order. It starts again at `+000` on every new upstream version.
- `FORK_VERSION_CODE` is the versionCode of the next build: a **plain number**, one higher with every
  build, never reset and not computed from anything (it started at `52992405`, one above `1.11.4+004`).
- Output APK filename = `shiroikuma-shutokukanri_<VERSION_NAME>+<NNN>_arm64-v8a.apk` in `~/tmp`.

**Never rename what is already built or published.** Builds and tags made before the padding switch
(`1.10.1+5`, `1.10.1+7`, …) keep their unpadded names.

### Building

Requires the **Android SDK** (`sdk.dir` in gitignored `local.properties` → `/home/shiroikuma/android-sdk`).
The build uses a **JDK 25 toolchain** (`jvm.toolchain=25` in `gradle.properties`), auto-downloaded by
the foojay resolver on first build. Gradle itself must be launched with JDK 21 — the default `java` on
this machine is JDK 11:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildApk < /dev/null
```

`buildApk` (defined in `android/app/build.gradle.kts`):
1. builds `assembleRelease` for `android:app` (signed via `keystore.properties`),
2. copies the APK to `~/tmp/shiroikuma-shutokukanri_<version>_arm64-v8a.apk` — and fails rather
   than overwrite an existing file of that name,
3. raises `BUILD_NUMBER` and `FORK_VERSION_CODE` in `gradle.properties` for the next build.

### Sync, commit and release

Sync onto a new upstream release, commit-and-push, and release are the global skills **up**, **c**
and **p**, with this repository's sheet `~/.claude/skills/up/repos/shiroikuma-shutokukanri.md`.

## Build Commands

```bash
./gradlew buildApk                       # Our fork build: signed release APK → ~/tmp + raise BUILD_NUMBER, FORK_VERSION_CODE (use this)
./gradlew android:app:assembleRelease    # Build the signed release APK only
./gradlew android:app:assembleDebug      # Build debug APK (app id gets .debug suffix)
```

All Gradle invocations need `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64`.
The desktop app (`desktop:app`) builds too, but we do not ship it; don't break it gratuitously.
There are no unit tests we rely on in this repository.

## Repo layout (upstream's)

- `android/app` — the Android application (what we ship).
- `desktop/` — the Compose Desktop application.
- `shared/` — code shared between desktop and Android (UI, config, resources, updater…).
- `downloader/` — the download engine (core + monitor).
- `buildSrc/`, `compositeBuilds/` — build logic and convention plugins (`buildlogic.versioning` etc.).

---

**Commit convention — no Claude attribution.** Never add a `Co-Authored-By: Claude …` / "Generated with
Claude" trailer to commit messages or PR bodies; end the message at the last line of the body. This
overrides the harness default. (Global rule: `~/.claude/CLAUDE.md`.)
