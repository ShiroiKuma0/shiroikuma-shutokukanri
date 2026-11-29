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
- `upstream` → `https://github.com/amir1376/ab-download-manager.git` — the original (read-only, for rebasing).
- **`master`** mirrors upstream's `master`. We do **not** develop on it.
- **`custom`** is our development branch. **All our work lives here.** This is the default working branch.

### Our customizations (what makes this a fork)

| What | Value | Where |
| --- | --- | --- |
| Installed app ID | `shiroikuma.shutokukanri` | `gradle.properties` → `APP_ID`, applied in `android/app/build.gradle.kts` |
| Code namespace | `com.abdownloadmanager.android` (unchanged from upstream) | `android/app/build.gradle.kts` |
| App launcher label | `白い熊 取得管理` | `app_name` / `app_short_name` in `android/app/src/main/res/values/strings.xml` |
| Main-screen header title | `白い熊 取得管理` (hardcoded, replaces `Res.string.app_title`) | `android/app/src/main/kotlin/com/abdownloadmanager/android/pages/home/HomePage.kt` |
| Download-list tap | A tap on an unfinished download opens its details dialog (which already holds pause/resume); upstream toggled pause/resume in place | `onItemClicked` in `android/app/src/main/kotlin/com/abdownloadmanager/android/pages/home/HomeComponent.kt` |
| App icon | Traced black–yellow style: yellow-outlined glyph, black interiors, black square; source SVG `~/tmp/shutokukanri-icon.svg` | launcher: `android/app/src/main/res/drawable/ic_launcher_{foreground,background,monochrome}.xml`; in-app: `shared/resources/src/commonMain/kotlin/com/abdownloadmanager/resources/icons/AppIcon.kt` |
| Black-yellow look | The app is **always** black-yellow: upstream's theme picker is removed (`DefaultThemes.getAll()` offers the one fork theme). Every colour is a **role** — `SkRole` in `shared/app/.../ui/theme/sk/SkRoles.kt`, where the two primaries `#FFFF00` / `#000000` and the meaning colours are written **once**. The MIXED way (白い熊, 2026-11-29): upstream's screens keep reading `myColors`, which `SkPalette.toMyColors()` feeds from the foundation roles; everything the fork draws reads per-item roles through `skColor(role)` / `LocalSkPalette` | `shared/app/.../ui/theme/sk/` (`SkRoles.kt`, `SkWidgets.kt`, `SkText.kt`, `SkLanguages.kt`); overrides stored in `ShiroikumaUiModel.roles` (`android/app/.../storage/ShiroikumaUiSettings.kt`) |
| Pills, switches, menus | One hook each, in upstream's own widgets, so every screen (and the desktop app) follows: `ActionButton` / `PrimaryMainActionButton` → `SkPill` (main = 3 dp bold, a deleting label red, never filled); `Switch` → `SkSwitchShape` (outlined, a dot); menu rows → `SkMenuRow` / `SkMenuDivider` (full-width pills, icons coloured by `skIconRoleFor(icon)`); check boxes, radio buttons, text fields, flash notifications and tooltips read their roles | `shared/app/.../ui/widget/{ActionButton,MainActionButton,Switch,CheckBox,RadioButton,MyTextField,Notification,Tooltip,PrimaryMainIconButton,AddUrlButton}.kt`, `shared/app/.../ui/widget/menu/custom/SubMenu.kt`, `android/app/.../ui/menu/Menu.kt`, `android/app/.../ui/SheetUI.kt` |
| 白い熊 取得管理 UI page | A folding accordion with a draggable chip index: the App settings pill, then one chip per section (`SkSection`, order = default order, "App language" first), every section folded by default; order and fold state in `ShiroikumaUiModel.sectionOrder` / `sectionsOpen` (exported). Each colour role is a swatch row in the section of its item, ↺ resets one, *Reset all colours* and *Reset section order* in Maintenance. Entry at top of Settings + long-press on the home hamburger | `android/app/.../pages/shiroikumaui/` (`ShiroikumaUiPage.kt`, `SkChipIndex.kt`, `SkLanguageDialog.kt`, `SkLanguage.kt`, `SkPickers.kt`, `ShiroikumaUiComponent.kt`), fonts `android/app/.../util/ShiroikumaFonts.kt` |
| App language | First section of the UI page; one stored value, upstream's own. Offered: 日本語, English, then the languages translated to four fifths or more (`SK_LISTED_LANGUAGES`, also filtering upstream's language setting). Flags are bundled PNGs from Noto Color Emoji, made by `tools/sk_flags.py` | `shared/app/.../ui/theme/sk/SkLanguages.kt`, `android/app/src/main/res/drawable-nodpi/sk_flag_*.png` |
| Fork strings | Every string the fork adds is an `SkText(en, ja)` — in Kotlin, never in upstream's locale files, so a release cannot conflict with them. Japanese shows when the app's language is Japanese, English otherwise. **A new string is added to `SkS` with both languages** | `android/app/.../util/SkS.kt`, `shared/app/.../ui/theme/sk/SkText.kt` |
| Settings export/import | Kōjiki category-ZIP (`shiroikuma-shutokukanri_<yyyy-MM-dd_HH-mm-ss>.zip`, one `<id>.json` per category + `fonts/`), merge-not-wipe import; first section of the UI page | `android/app/.../pages/shiroikumaui/ShiroikumaExport.kt`, `ExportImportSheet.kt` |
| 保存復元 automation | Token-gated **headless** export driven by 白い熊 自由作業盤: `<pkg>.action.EXPORT_STATE` / `.LIST_CATEGORIES` (`id⇥label⇥parent⇥on\|off`) / `.CANCEL_EXPORT` (fire-and-forget; unwinds at the next entry, deletes the `.part`, answers `ERROR:cancelled`), broadcast reply (`OK:<path>\|<bytes>\|<human>\|<n> categories`), count-based progress broadcasts; master switch (default off) + token rows at the bottom of the Export/Import section | `android/app/.../automation/StateExportReceiver.kt`, `AutomationAuth.kt`, receiver in `AndroidManifest.xml` |
| Fork versioning | `VERSION_NAME` + `BUILD_NUMBER` override of upstream's git-tag versioning | `gradle.properties` + root `build.gradle.kts` |
| ABI | arm64-v8a only (`ndk.abiFilters`) | `android/app/build.gradle.kts` |
| Signing | `shiroikuma-shutokukanri.jks` via gitignored `keystore.properties` | `~/.android-keystores/shiroikuma-shutokukanri.jks`, alias `abdm` |
| JDK toolchain auto-provisioning | foojay resolver enabled (upstream has it commented out) | `settings.gradle.kts` |

The app ID is deliberately changed so this fork installs **alongside** upstream without conflict. The
namespace stays `com.abdownloadmanager.android` so `R`/`BuildConfig` and all source packages remain
unchanged — only the installed package id differs.

### Versioning & APK naming

Upstream derives its version from **git tags** (`git-version-plugin` in the root `build.gradle.kts`)
and bit-packs the semver into a versionCode: `(major shl 19) or (minor shl 9) or patch`
(see `buildSrc/src/main/kotlin/buildlogic/versioning/VersionUtil.kt`). Our `custom` branch always sits
between tags, so the root `build.gradle.kts` is patched to take the version from `gradle.properties`
instead:

- `VERSION_NAME` in `gradle.properties` **tracks the latest upstream release tag** (currently `1.10.1`).
- `BUILD_NUMBER` is **our** increment. It starts at `1` and bumps by `1` on every build with changes.
  **It must stay ≤ 99** (two decimal digits in the versionCode). `gradle.properties` stores it as a
  **plain integer** (`BUILD_NUMBER=8`) — the padding below is applied when the version string is built.
- Fork `versionName` = `"<VERSION_NAME>+<BUILD_NUMBER>"` with the counter **zero-padded to three
  digits** (e.g. `1.9.0+001`), so APK names and release tags sort in build order (`+010` after `+009`,
  not before `+9`). The padding is text only.
- Fork `versionCode` = upstream packed code × 100 + `BUILD_NUMBER`, **unpadded**
  (e.g. `1.9.0` packs to `528896`, so `1.9.0+001` → `52889601`).
- Output APK filename = `shiroikuma-shutokukanri_<VERSION_NAME>+<BUILD_NUMBER>_arm64-v8a.apk`
  (e.g. `shiroikuma-shutokukanri_1.9.0+002_arm64-v8a.apk`).

So the first build is `+001` (`52889601`), the next build with changes is `+002` (`52889602`), and so on.
When upstream's version climbs, the packed code climbs with it, keeping upgrades monotonic.

**Never rename what is already built or published.** Builds and tags made before the padding switch
(`1.10.1+5`, `1.10.1+7`, …) stay exactly as they are; the padding starts from `1.10.1+008`. For a while
the padded names sort *before* the older unpadded ones (`+008` < `+7` as text) — that settles as the
old builds age out.

### Building

Requires the **Android SDK** (`sdk.dir` in gitignored `local.properties` → `/home/shiroikuma/android-sdk`).
The build uses a **JDK 25 toolchain** (`jvm.toolchain=25` in `gradle.properties`), auto-downloaded by
the foojay resolver on first build. Gradle itself must be launched with JDK 21 — the default `java` on
this machine is JDK 11:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildApk
```

See the **build-apk** skill for the full build-and-push procedure.

`buildApk` (defined in `android/app/build.gradle.kts`):
1. builds `assembleRelease` for `android:app` (signed via `keystore.properties`),
2. copies the APK to `~/tmp/shiroikuma-shutokukanri_<version>_arm64-v8a.apk`,
3. **auto-increments `BUILD_NUMBER`** in `gradle.properties` for the next build.

### Rebasing onto a new upstream release

When the user says a new upstream version is out, follow the **upstream-new-version** skill. In short:
1. `git fetch upstream --tags`.
2. Advance `master` to the new upstream release.
3. Rebase `custom` onto `master`, preserving every customization in the table above.
4. Set `VERSION_NAME` to the new upstream tag and **reset `BUILD_NUMBER` to `1`**.
5. Build the new `+1` version with `./gradlew buildApk`; continue further changes as `+2`, `+3`, …

### HARD RULES (do not violate)

- **Never install APKs to the phone automatically.** After building, **ask** the user. Only when they
  confirm, `adb push` the APK to `/sdcard/tmp/` (the user installs it manually from there). Do **not**
  use `adb install`.
- **Never commit or push on your own.** Develop and build, let the user test, and **only commit/push
  when the user explicitly says "Push"**. Push goes to `origin` (`custom` branch).

## Build Commands

```bash
./gradlew buildApk                       # Our fork build: signed release APK → ~/tmp + bump BUILD_NUMBER (use this)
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
