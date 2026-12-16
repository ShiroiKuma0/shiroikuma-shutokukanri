# Changelog — 白い熊 取得管理

The fork's own releases, newest on top. Each is named `<upstream version>+<build>` and says which
upstream [AB Download Manager](https://github.com/amir1376/ab-download-manager) release it is
built on. Upstream's own history is in `CHANGELOG.md`, unchanged.

## Unreleased

Built on upstream **v1.12.0** (the build `1.11.4+005` was still on v1.11.4).

### 白い熊 取得管理

- **Stream downloads have their sound again** (from `1.12.0+010`). Vimeo's AAC starts about 43 ms
  before zero (an edit list skips the encoder's priming); the joining step took those times for
  broken and dropped the whole audio track, so every stream MKV so far was silent. A start up to a
  minute below zero is now accepted and every track, subtitles included, is shifted by it.
- **A stream download whose audio comes out empty fails instead of saving a silent MKV** (from
  `1.12.0+009`). The temporary trace that found the cause (`files/diag/stream/` in
  `+009`–`+010`) is removed again in `+011`, which also deletes what it left on the phone.
- **Every brief message is black-yellow** (from `1.12.0+008`): the stream download's
  “Downloading: …”, the history's “Removed …”, and upstream's own notices when no overlay can be
  shown are drawn in the *Messages and hints* colours of the UI page (ground, frame, text) with
  the app's font, instead of the plain grey system bubble. Android allows an app's own look only
  while the app is in front; a message arriving in the background still shows plain.
- **Browser history** (from `1.12.0+007`). Every page that finishes loading in the in-app
  browser is kept with its address, title and time (never what was typed into it); a revisit
  moves it to the top. The empty browser screen shows the recent pages under date headings, with
  a new **履歴 / History** pill beside the bookmarks (also in the browser's ☰ menu); the full
  history screen has a search field with *found / all*, a tap opens a page in a new tab, holding
  one deletes it, and *Clear history* asks first. A new **Browser** section of the UI page switches
  recording off, sets how many visits are kept (default 1000) and holds the colours. The history
  is an export category of its own, off by default.
- **The download list is redesigned** (from `1.12.0+003`). Each download shows a stripe in its
  state's colour (green finished, yellow downloading, dim yellow waiting or paused, red failed),
  a framed tile with the file type's icon and extension in the type's colour, the name, the state
  in words with size, speed and time left, the date, a thick progress bar while unfinished, and
  › to its details. Sorted by date added, the list is grouped under **date headings** (today,
  yesterday, this week, last week, then by month) that carry the count and the total size; thin
  lines separate the downloads of a group.
- **Filters above the list**, in the look all 白い熊 apps share: a search field that is always
  there, with *found / all* and a ✕ that switches every filter off; a **share bar** of the four
  states (tap one to show only those; hold it to see the count); a row with what is on, or —
  when nothing is — the **pinned chips**; and a **fold-under** with one line per group (state,
  category, queue, sort by), which scrolls away with the list and remembers whether it was open
  and its size (*All* / *Less*). A chip held and dragged is rearranged in its group, pinned when
  carried up into the row, and unpinned when carried back down; held and let go, it explains
  itself. A queue chosen shows its start/stop button in the row; *Edit…* opens the category and
  queue management. The bottom bar keeps only ☰ and ＋.
- From `1.12.0+005`: a category chip is drawn and coloured as the rows draw the file type it
  holds (archives heavy blue, apps red, videos orange, …), and upstream's default categories are
  shown in the app's language. Upstream's category **Programs is renamed Apps**. A new group
  **File type** has the chips **EPUB** and **PDF**, pinned in the row by default.
- Every new colour is a role on the UI page, in the new sections **Download list** and
  **Filters**; from `1.12.0+004` the filters' measures are set there too (*Measures*: the chip
  frames off and on, the glow's width and strength, the share bar's heights and the dimming of
  the other segments, the badge, the fold-under's frame), each with ↺; *Reset filter order* in Maintenance puts the groups, chips and pins back. The
  arrangement travels in the settings export.
- **Streamed videos download from the browser, on any site** (from `1.12.0+001`). While a page
  plays a stream — HLS, DASH, Vimeo’s player (also behind a video password) or a plain video
  file — a floating **↓ ring** shows at the right edge of the in-app browser. Tapping it opens a
  sheet to choose the **quality**, **any number of audio languages** and **any number of
  subtitles**, and the file name; everything chosen is saved together in **one MKV file**, each
  audio and subtitle track named with its language. **Download** in the sheet adds and starts the
  download at once, into the default download directory (no second add screen). Nothing is re-encoded: the pieces are
  downloaded with the usual connections, pause and resume, and joined at the end.
  Videos protected by DRM or encryption are shown as protected and are not downloaded.
  From `1.12.0+006` the MKV's length is right: a sample without a known time, or with a time
  absurdly far ahead (a broken last piece), is no longer written — `1.12.0+002`–`+005` could end
  a file with one stray audio frame at an impossible time, which made the length nonsense.
- Rebased onto upstream v1.12.0. Upstream renamed the settings row that opens a screen
  (`NavigatableConfigurable` → `ClickableConfigurable`); the fork's pill-with-› look and the
  *白い熊 取得管理 UI* row moved with it. The long-press on the home hamburger keeps working beside
  upstream's new screen-reader roles.
- **Thai is offered again** in the App language picker, with its flag: upstream's translation rose
  from 77 % to 97 % of the strings.
- Upstream's new strings have proper Japanese: 昇順 / 降順 for the sort order (read out by the
  screen reader), and the deep-link rows.
- **The version code is a plain number now**, `FORK_VERSION_CODE` in `gradle.properties`, raised
  by one with every build and never reset. It no longer derives from upstream's packed version
  × 100, so the build counter is no longer capped at 99. The first build under it is
  `1.11.4+005`, `versionCode 52992405`, one above `1.11.4+004`.
- The build counter starts again at `+000` on a new upstream version (it used to start at 1).
- `buildApk` refuses to overwrite an APK of the same name in `~/tmp`.
- The fork's changelog moved out of upstream's `CHANGELOG.md` into this file;
  `CHANGELOG.md` is upstream's own again.

### Upstream AB Download Manager 1.12.0

- **Browser hand-over by deep link**: the official browser extension can pass downloads to the
  Android app through `abdm://add` links (#1585). The fork claims the same links, so with
  upstream's own app installed as well, Android asks which app should take them.
- **Downloads survive a storage failure**: when storage is disconnected mid-download, the file is
  no longer corrupted and the download's state is restored (#1575).
- **Accessibility on Android**: screen-reader labels, roles and selection state for the bottom
  navigation, the sort menu, filters, the download list and the selection controls (#1587).
- **Checksum input** is cleaned up and checked more reliably (#1586).
- Duplicate *Add Downloads* dialogs from browser integration are prevented.
- Dependencies: Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.3.3, Gradle 9.9.4, compile
  SDK 37.1; refreshed translations.
- Not shipped here, being desktop-side: deep-link registration on Windows and Linux, closing the
  focused window with Cmd+W on macOS (#1568), the *Open With* fix on Linux (#1572), the
  native-messaging path override (#1522) and the Homebrew instructions.

Upstream's own notes:

> **Added** — Android version can now capture downloads from external browsers using the official
> browser extension (#1585) · Added DeepLink support (#1585) · Added support for closing the
> focused window with `Cmd + W` on macOS (#1568)
> **Fixed** — Prevented download file corruption when storage is disconnected during a download
> (#1575) · Fixed a crash when using `Open With` on Linux (#1572) · Prevented duplicate
> `Add Downloads` dialogs from appearing when browser integration is used
> **Improved** — Improved accessibility on Android (#1587) · Updated translations · Improved
> checksum input handling (#1586) is a plain number now**, `FORK_VERSION_CODE` in `gradle.properties`, raised
  by one with every build and never reset. It no longer derives from upstream's packed version
  × 100, so the build counter is no longer capped at 99. The first build under it is
  `1.11.4+005`, `versionCode 52992405`, one above `1.11.4+004`.
- The build counter starts again at `+000` on a new upstream version (it used to start at 1).
- `buildApk` refuses to overwrite an APK of the same name in `~/tmp`.
- The fork's changelog moved out of upstream's `CHANGELOG.md` into this file;
  `CHANGELOG.md` is upstream's own again.

## 1.11.4+004 — 2026-11-29

Built on upstream **v1.11.4**. Builds `+001` to `+003` were not released: `+001` is the plain
rebase, `+002` and `+003` intermediate passes of the work below.

### 白い熊 取得管理

#### The look — always black and yellow

- **The theme picker is gone**; the app is always black-yellow. Upstream's other themes are no
  longer offered, on Android, in onboarding and on desktop.
- **Every colour is a settable role** — 72 of them, in a role table where the two primaries
  (`#FFFF00`, `#000000`) are written once. Upstream's screens keep reading their theme, which is
  now fed from the foundation roles; everything the fork draws reads a role of its own.
- **Status colours changed**: success `#00A550`, error `#FF0000`, warning `#FF8000`, information
  `#00B0FF` (the old warning stood too close to the accent yellow). A colour you had set yourself
  is kept.
- **Every button is an outlined pill, never filled.** The main action of a block has a 3 dp frame
  and a bold label, every other a 1.25 dp frame; a button that deletes is red. The home screen's
  add button is a ring.
- **Switches** are outlined pills with a dot: right and yellow when on, left and dim when off.
- **Menus**: every row is a full-width outlined pill with its icon inside, the icon coloured by
  what the row does (downloads and starts green, adds and edits blue, files and places light blue,
  copies and shares orange, pauses and stops rose, deletes red). Rows that open a submenu end
  in ›, groups are separated by a clear line, and a row upstream gave no icon gets one.
- **Settings**: every row has an icon coloured by what it is about; a row that opens a screen is a
  pill ending in ›. The bottom navigation's and the About list's icons are coloured the same way.
- Check boxes, radio buttons, text fields, sheets, flash notifications and tooltips each read
  colour roles of their own.

#### 白い熊 取得管理 UI — rebuilt

- The page is a **folding accordion with a chip index**: an *App settings* pill on top, then one
  small chip per section. A tap on a chip unfolds its section and scrolls to it; a long-press
  drags the chip, the chips reorder under the finger, and the sections follow on drop.
- **15 sections, all folded by default**, each with an icon in one of seven colours by meaning,
  the same on its chip. Order and fold state are remembered and travel in the export.
- Rows that do something are pills hugging their label, with the explanation beneath; rows with
  a control stay plain. Every row has an icon sized by its label, and rows sit 2 dp apart.
- Each colour role is a swatch row in the section of its item, with ↺ to reset it.
- New **Maintenance** section: *Reset section order* and *Reset all colours*.
- The theme row is gone from the page (see above).

#### App language

- **“App language” is the first section** of the UI page. Its picker shows 日本語 and English as
  two pinned pills, then a scrolling box with *System default* and the other languages, each with
  a bundled flag, its name in its own words, its country and its tag.
- **Only well-translated languages are offered**: 日本語, English and 22 others at four fifths or
  more of upstream's strings. Thai, Lithuanian, Georgian and Albanian are no longer offered; a
  language chosen earlier stays in force. Upstream's own language setting shows the same list.
- **The fork's own screens are in English as well as Japanese now.** Until this build they were
  Japanese whatever the app's language. Japanese shows when the app is set to Japanese, English
  otherwise.

#### Changed

- Rebased onto upstream v1.11.4, taking 1.11.0 to 1.11.3 along the way. Upstream's new camera
  permission meets the fork's overlay and vibrate permissions in the manifest and on the
  permissions row; both are kept.
- Fork counter reset for the new upstream line: `versionCode 52992404`, above every 1.10.4 build,
  so it installs straight over any earlier fork build.
- An export now carries every colour role and the UI page's arrangement. Exports made by earlier
  builds still import; the theme they name is ignored.

### Upstream AB Download Manager 1.11.0 to 1.11.4

- **QR codes**: share a download's link and credentials as a QR code — several downloads across
  several codes — and scan one to add it (#1511, #1520). The scanner needs the camera permission,
  which is optional; its screen was reworked in 1.11.3 (#1516), and codes render correctly on a
  dark ground and are read faster since 1.11.4.
- **Open with…** in the download menu and in the download-complete dialog, by a long press on
  *Open* (#1465).
- **Limit the download speed while other apps are in use** (#1466).
- A setting for the **minimum download part size** (#1467).
- An option to **disable the Add / Download button** while a link's information is still loading
  (#1508).
- A retried download no longer brings its progress window to the front (#1482).
- **The integration server enforces its API key** on further routes (#1512).
- Category icon names are saved correctly again. If a category shows the wrong icon, long-press
  it and choose *Reset to Defaults*.
- Refreshed translations.
- Not shipped here, being desktop-side: the start and finish dates, the download location and the
  selection summary in the download table, the Network settings section, the system-tray actions,
  and the Linux, macOS and Windows fixes.

## 1.10.4+002 — 2026-10-03

Built on upstream **v1.10.4**.

### 白い熊 取得管理

#### Changed

- **A tap on an unfinished download opens its details dialog instead of pausing it.** Upstream's
  home list toggles the item under your finger, so every running or paused row is a full-width
  pause button and a mis-tap stops a download, undone only by tapping again. The tap now opens the
  same dialog the long-press menu's *show properties* opens — progress bar, per-part strip, and the
  info / speed / on-completion tabs — where pause/resume already lives as the wide centre action
  beside cancel. Pausing is therefore still two touches away, but deliberate, and the details are
  reachable without a long press.
- Unchanged by this: a **finished** item still opens its file on tap, and long-press still selects.
  The now-callerless `toggleDownload` helper in `HomeComponent` was removed with it.

## 1.10.4+001 — 2026-09-13

Built on upstream **v1.10.4**.

### 白い熊 取得管理

#### Changed

- Rebased onto upstream v1.10.4, taking 1.10.3 along the way. Upstream moved `AppSettingsModel` out
  of the Android module into shared code and now validates settings through SchemaKt, so the two
  fork commits that touched the model were **ported to the new structure** rather than replayed:
  - the 白い熊 default theme now overrides `theme` / `defaultDarkTheme` in the Android
    `PlatformDefaultSettings` object, where upstream keeps per-platform defaults;
  - `notificationVibration` (the completion buzz) is a field of the shared Android
    `AppSettingsModel`, bound in its schema with a default of `true` — so an existing install keeps
    buzzing without a migration, exactly as before.
- `OverlayNotificationWindow` imports `BaseAppSettingsStorage` from its new package.
- Fork counter reset for the new upstream line: `versionName 1.10.4+001`, `versionCode 52941201`
  (upstream packed `529412` × 100 + 1), above the previous line's highest build (`52941004`), so it
  installs straight over any earlier fork build.

### Upstream AB Download Manager 1.10.3 and 1.10.4

- **Settings that would not stick** — UI scale among them — are saved properly now; the SchemaKt
  validation is non-strict, so an unknown or malformed field no longer discards its neighbours
  (upstream #1409).
- **Use the entered path as the default download location**: the location field on the add-download
  and add-multiple pages offers to remember the folder you just typed (#1406).
- **The integration server listens on localhost only**, so nothing on the LAN can reach it (#1402).
- **Better filename detection** when the name has to be extracted from the link itself (#1393).
- Compose Multiplatform 1.11.1 → 1.12.0, refreshed translations.
- Not shipped here: the system-tray sizing fix and the new window API are desktop-side, and this
  fork ships the Android APK only.

## 1.10.2+004 — 2026-09-04

Built on upstream **v1.10.2**.

This release implements **sister-app automation contract v2**: the app now answers automation out of
the box, and gains a **data door** through which 白い熊 応用管理 can back it up *with its data* and
restore it onto a wiped phone. It also fixes a defect that had been silent since the automation was
first added — every reply this fork sent to 自由作業盤 was being discarded by the platform.

### 白い熊 取得管理

#### Fixed

- **The fork had no `<queries>` element at all, so every automation reply was silently discarded.**
  On Android 11+ package visibility filtering makes `setPackage()` fail without an error when the
  target is not declared, so the 保存復元 export ran, wrote a correct ZIP, reported a correct byte
  count — and nothing was ever heard on the other side. The manifest now declares **both** callers,
  `shiroikuma.oyokanri` and `shiroikuma.jiyusagyoban`. The same filtering also applies to
  `getPackageInfo` and `getPackagesForUid`, so without it the new data door would refuse a genuine
  caller as "signature unreadable" rather than merely go unheard.
- **An import could report success over data that never reached disk.** Settings are persisted
  through a `MutableStateFlow` whose write-back runs `.debounce(500.milliseconds)` before DataStore
  is even asked to write, and 応用管理 force-stops an app with `SIGKILL` the instant it replies `OK`
  to an import. The reply now waits for the write-back to settle first — four times the debounce,
  because being a second late costs nothing and being early loses the whole restore.
- **A stale automation start could tear the foreground service down underneath a running export.**
  Android delivers every start to the same service object, so a caller retrying with a spent job id
  hit a teardown path that called `stopForeground` and `stopSelf` while the first export was still
  writing — dropping foreground protection mid-write and truncating the archive with the caller told
  nothing. Jobs in flight are now counted and only the last one out tears down. `stopSelf()` is
  called without a start id deliberately: with concurrent starts the stale start always carries the
  *newest* id, so the id-guarded form satisfies the very check meant to protect the running job.
- **A start that runs nothing must still go to the foreground.** Once `startForegroundService` has
  been called the platform requires `startForeground` whatever the service then decides, and kills
  the process with `ForegroundServiceDidNotStartInTimeException` otherwise — so a caller retrying
  with a stale id would have crashed the very app it was backing up.
- **Automation preferences are written with `commit()`, not `apply()`.** The master switch now
  defaults to *on*, so this gate **fails open**: a write that never reaches disk does not fall back
  to "off", it falls back to "on". Turning the app off is the one action that shuts a sister app out,
  and it is the action most likely to be running near a force-stop.

#### Added

- **The data door — a `ContentProvider` at `<pkg>.automation`.** Four synchronous methods:
  `describe` (a header of app id, version, format, `min_format_readable`, `requires_launch_first`,
  a size estimate and the human-readable list of what a backup contains), `export`, `import` and
  `cancel`. Every answer uses the same `OK:` / `ERROR:` grammar as the broadcast contract, and a
  refusal is returned rather than thrown — an exception across a binder tells the user nothing and a
  misbehaving caller rather more than it should.
- **`import` exists only here, never as a broadcast.** An import overwrites the app's data, and the
  broadcast receiver is exported without a permission, so an import there would let any app on the
  phone wipe this one.
- **The caller is identified three ways**: an exact package name from a fixed map — never a prefix,
  since any sideloaded app may call itself `shiroikuma.evil` — cross-checked against the uid the
  kernel reports, and finally against a **pinned signing certificate**, because whichever caller
  package is absent from the device is a name anyone can take, and a clean phone is precisely a
  device where not everything is installed yet.
- **The payload moves through a caller-supplied `ParcelFileDescriptor`**, not a path: a backup is not
  a stable directory while it is being assembled, encryption and checksums are computed per known
  file, and a descriptor is a capability that expires when it is closed. A consequence worth having
  is that the automation path no longer needs `MANAGE_EXTERNAL_STORAGE`.
- **`AutomationDataService`**, a foreground service where the export or import actually runs, so a
  binder call is never held for minutes and a backgrounded app is not frozen mid-stream into a
  truncated archive underneath a success reply.
- **Capability discovery through manifest `<meta-data>`** (`contract`, `format`, `min_format`), which
  a sister app can read for an app that is currently frozen and therefore cannot be asked anything.
- **A heartbeat on the data door.** The export writes into a descriptor the caller supplied, which
  may be a **pipe** — so a category blocks for exactly as long as the caller is slow to drain it, a
  stall with no relation to how much data the app holds. The last progress line is re-sent after
  25 seconds of quiet, well inside the two minutes after which a caller presumes an app is dead.
- **An incoming import is spooled to disk and capped**, rather than read straight into memory: the
  far end of that descriptor is the caller's file and its length is the caller's claim, not ours.

#### Changed

- **The authorization token is now optional, and automation ships enabled.** `automation_enabled`
  defaults to **true** and a new `automation_require_token` defaults to **false**. A pasted secret
  cannot survive a wipe, and the case this serves is a restore onto a clean phone where nothing has
  been configured and nobody has pasted anything. A one-time seed brings existing installs onto the
  new defaults — a plain change of default would not have reached them, because the old switch
  persisted its value the moment anything read it.
- **A token sent to the app while it does not require one is ignored, never refused.** Tokens live in
  task arguments that outlive the setting they were pasted for, and refusing them would turn "a
  switch was turned off" into "half the batch mysteriously fails".
- **Both switches are checked in one function**, so no receiver, provider or service can implement
  the two checks in a subtly different order — which is how "disabled" and "bad token" drift apart.
  The two remain distinct answers, because they debug differently.
- **The gate reads its preferences directly, with no dependency injection.** A `ContentProvider`'s
  `onCreate` runs *before* `Application.onCreate`, so a gate that needed the DI graph would carry a
  cold-start race — and that is not an edge case, it is the clean-phone case, where the provider call
  is what starts the process at all.
- **Three rows in the Export/Import section**, in place of two: the master switch, 「認証トークンを
  使う？」, and the token row — which is now **hidden unless a token is actually being asked for**, so
  a 48-character secret is not left sitting under an off switch inviting a pointless paste.
- The progress sender is now shared by both doors and parameterised on the correlation id, so the
  broadcast contract's `reply_id` and the data door's `job_id` are served by one implementation
  rather than two that drift.

#### Notes

- **A backup here is settings, not downloads.** Every category is configuration — appearance,
  download settings, download categories, per-host rules, proxy, bookmarks. Nothing walks the
  download list or the files on disk, so a part-finished multi-gigabyte download cannot be swept into
  a backup by construction rather than by a filter. The corollary, stated plainly: **in-progress
  downloads do not survive a restore** — a restored install comes back with its settings, categories
  and bookmarks, and an empty queue.
- The broadcast receiver of contract v1 is unchanged in behaviour and remains the deliberately
  unauthenticated half of the surface: it only ever writes where it was told to and reports what it
  did. It deliberately did *not* gain the heartbeat, because it writes a local file, finishes in
  seconds, and is already proven in use.

## 1.10.2+001 — 2026-08-24

Built on upstream **v1.10.2**.

### 白い熊 取得管理

#### Changed

- Rebased onto upstream v1.10.2 — a clean replay, no conflicts; all 26 fork commits went across untouched.
- Fork counter reset for the new upstream line: `versionName 1.10.2+001`, `versionCode 52941001`
  (upstream packed `529410` × 100 + 1), above the previous line's highest build (`52940912`), so it
  installs straight over any earlier fork build.

### Upstream AB Download Manager 1.10.2

- **Custom DNS / DNS-over-HTTPS**, present on Android as a new **DNS** row in Settings → network,
  directly under the proxy row: System resolver, or a validated `https://` DoH endpoint (upstream #1380).
- Native messaging manifests for additional browsers (#1366) and more browser-integration installation links.
- Refreshed translations across ~25 locales, dependency updates, and Gradle wrapper 9.6.1 → 9.7.1.
- Not shipped here: the tray-menu additions, the CLI `Win32Exception` fix and the donation-link change
  are desktop-side, and this fork ships the Android APK only.

## 1.10.1+011 — 2026-08-08

Built on upstream `master` at `db9ffad7`, seven commits past v1.10.1.

### 白い熊 取得管理

#### Added

- **The finished-download box now floats over other apps.** Outside the app a completed download used
  to arrive as a plain white system toast — all `Toast` can render for a background app. It now gets its
  own `TYPE_APPLICATION_OVERLAY` window hosting the very notification the app draws in-UI, so the black
  surface, yellow border, colour overrides, font and text scale all come along; it sits 96 dp above the
  bottom edge and fades like a toast.
- The overlay window is `NOT_FOCUSABLE` and `NOT_TOUCHABLE`, so it cannot take focus or swallow a tap
  meant for the app underneath, and putting it up is fully guarded — the toast is decided *after* the
  attempt rather than from a permission pre-check, so a refused window still yields the old toast.
- New optional permission 「他のアプリの上に表示」 (`SYSTEM_ALERT_WINDOW`), next to the
  battery-optimization row in settings.
- **A short double buzz when a download finishes** — two 60 ms taps 90 ms apart, riding on the completion
  event so it arrives in-app and over other apps alike, sent with notification audio attributes so Do Not
  Disturb silences it like the notification sound. A failed download stays silent.
- 「完了時に振動」 switch below the sound group, **on by default** (existing installs included), and part
  of the notification category of the settings ZIP.

## 1.10.1+008 — 2026-08-06

Built on upstream `master` at `db9ffad7`. Functionally identical to `1.10.1+7`.

### 白い熊 取得管理

#### Changed

- **Zero-padded build counter.** The root build script formats the counter `"%03d"`, so the versionName,
  the APK filename and the release tag all read `1.10.1+008`. Unpadded counters sort wrongly as text
  (`+10` before `+3`), burying the newest build in directory and release listings.
- The padding is text only: `gradle.properties` still stores the plain integer and the `versionCode` stays
  `packed code × 100 + BUILD_NUMBER`, so the counter cap remains 99 and the headroom is unchanged.
- Nothing already built or published was renamed; `1.10.1+7` and earlier tags stay as they are.

## 1.10.1+7 — 2026-08-06

Built on upstream `master` at `db9ffad7`, seven commits past v1.10.1.

### 白い熊 取得管理

#### Added

- **`CANCEL_EXPORT`** — a running 保存復元 export can be called off. Handled *before* the reply channel is
  demanded, so a caller that sends no `reply_action` still stops its export; fire-and-forget, with an
  unknown `reply_id` a silent no-op. The export core reads an `isCancelled` flag at **every entry boundary,
  fonts included, never mid-`write()`**, and the archive is written as `<final-name>.part` and renamed only
  once whole, the part deleted in a `finally` — so a cancelled run leaves the directory exactly as it found
  it. Terminal `ERROR:cancelled` goes through the guarded reply lambda; no foreground service, no wakelock.
- **Every category states a default on/off.** `LIST_CATEGORIES` now answers the four-field line
  `id⇥label⇥parent⇥on|off` (empty parent for a top-level item), so the in-app picker and 白い熊 自由作業盤's
  picker start from the same answer; an absent `items` extra means "the on ones".

#### Changed

- Rebased onto upstream `master` past v1.10.1, picking up dependency updates, the new Android multiplatform
  library plugin, the Gradle-script refactor and a Win32 startup fix. Gradle wrapper 9.5.1 → 9.6.1.
- `compileSdk`/`targetSdk` now follow upstream's version catalog (API 37, was a hardcoded 36).

## 1.10.1+5 — 2026-07-25

Built on upstream **v1.10.1**.

### 白い熊 取得管理

#### Added

- **保存復元 automation — token-gated headless export.** Two exported broadcast actions, gated on a master
  switch and a secret token, running with no Activity and no interaction:
  `EXPORT_STATE` runs the ordinary category-ZIP export headlessly (a `path` extra overrides the configured
  directory, an `items` extra exports a subset, an unknown id aborts and writes nothing) and answers
  `OK:<absolute path>|<bytes>|<human size>|<n> categories`; `LIST_CATEGORIES` answers instantly with one
  `id⇥label` line per selectable category, sub-options carrying their parent's id.
- **Progress broadcasts with real counts, never a percentage** — `区分 3/10 — 外観（テーマ・色・書体）`, plus
  structured `current`/`total`/`unit` extras, throttled to one per 500 ms with a forced final one.
- **The reply is always a fresh broadcast** (`setPackage` + `FLAG_INCLUDE_STOPPED_PACKAGES`), never a live
  Binder — no `ResultReceiver`, no `PendingIntent`, no `Messenger`, and never dependent on the
  ordered-broadcast result, which EMUI severs between third-party apps. Exactly one terminal reply per
  request, guarded by an `AtomicBoolean`; a partial ZIP is deleted when an export fails. Distinct errors:
  `automation disabled`, `bad token`, `no-directory`, `no-storage-access`.
- **Automation switch + token rows** inside the existing エクスポート / インポート section: 「自動エクスポート」
  master switch (**default off**), and 「自動化トークン」 showing the token abbreviated, tap-to-copy with a
  confirmation, 「再生成」 behind a confirm dialog. The token is 24 `SecureRandom` bytes, hex-encoded,
  generated lazily, compared constant-time (`MessageDigest.isEqual`), and stored in its own SharedPreferences
  file — so it can never travel inside an export ZIP.
- **Font files became their own selectable part** — `appearance.fonts`, a sub-option of `appearance`,
  exportable and importable on its own and shown indented under 外観 in the checklist.

#### Changed

- **Family backup-name convention** — every backup, from the panel and the automation path alike, is now
  `shiroikuma-shutokukanri_<yyyy-MM-dd_HH-mm-ss>.zip`: no version, no `-export` infix, so sister apps'
  backups sort uniformly in one directory. The app version moved into `manifest.json` as `appVersion`, and
  the old names stay recognised when the page looks for the latest export.
- **The export core is one headless-callable function** — `export(categories, OutputStream, onProgress)` —
  with the panel and the automation receiver as two thin callers; no export logic is duplicated. It reads
  the download categories straight from storage when the download system has not booted, so an automated
  backup can no longer capture an empty category list.

## 1.10.1+4 — 2026-07-25

Built on upstream **v1.10.1** (new speed limiter, Ktor-based integration server, per-download API keys).

### 白い熊 取得管理

#### Added

- **Category-based settings export/import** — the first section of the UI page: a settable export directory
  queried on page open for the latest export; export as **a ZIP of plain JSON, one file per category**, plus
  a manifest and the imported font files as real files under `fonts/`; **nine selectable categories** covering
  every settable item in the app (appearance, general, download settings, notifications, system/API, proxy,
  per-host settings, download categories, browser bookmarks); **merge-not-wipe import** tolerating missing and
  extra keys, upserting per-host rows and bookmarks, keeping this install's category item lists and never
  touching device-local state, where one failing category never fails the whole import; black yellow-bordered
  success dialogs where export **OK** and import **後で** close the whole chain and **今すぐ再起動** relaunches
  the app; and an Arcanechat-style pill button row.

#### Changed

- **kxkb-format UI page** — headings underlined exactly as wide as their text (20 sp bold sections, 18 sp
  sub-headings), a 1 px full-width hairline between top-level sections, and a 36 dp + 18 dp-per-tier indent
  ladder.
- Rebased onto upstream v1.10.1.

#### Fixed

- **Directory picker**: a null initial directory was stringified into the literal path `"null"` and browsed;
  it now stays absent and the picker falls back to the public Downloads directory (a latent upstream bug,
  exposed by the export-directory picker).

## 1.9.2+2 — 2026-07-16

Built on upstream **v1.9.2**.

### 白い熊 取得管理

#### Changed

- **Themed flash notifications on every screen** — the "Finished" flash after a completed download, and every
  other in-app flash (cancelled, errors, info, loading), now renders as the fork-styled card (black surface,
  solid yellow border) on **all** activities: the in-app browser, the download-completion dialog, the
  add-download pages — not just the main screen. Previously every screen other than the main one fell back to
  Android's unstylable white system toast. That fallback now fires only when no app UI is visible at all,
  tracked by a visible-screen counter so overlapping activity transitions cannot re-enable it prematurely.
  Flash cards draw above the dialog layer, matching the old toast's stacking.

## 1.9.2+1 — 2026-07-02

First published release of the fork, built on upstream **v1.9.2**. Everything below is what the fork adds
on top of stock.

### 白い熊 取得管理

#### Added

- **白い熊 theme** (id `shiroikuma`) — pure black `#000000` backgrounds and surfaces, pure yellow `#FFFF00`
  text, icons, accents and borders. **Default theme for fresh installs**; a one-time seed switches existing
  installs over on first boot after upgrade. Coexists with all upstream themes.
- **白い熊 取得管理 UI settings page** — a dedicated appearance page (sectioned layout with cascading indents),
  reachable from the top of Settings or by long-pressing the home-screen hamburger: theme picker; UI scale;
  **12 individually settable colors** layered over the active theme, each with a picker sheet offering hex
  entry, RGB sliders, a palette and a reset-to-theme-default; **external font import** (`.ttf`/`.otf`) with
  every font option rendered in its own glyphs; text-size scale; and a **download-list item spacing** slider
  (0–32 dp). All overrides persist in `shiroikumaUi.json` and apply app-wide, live.
- New configurable types and renderers powering the page: `ColorConfigurable` (picker sheet),
  `FontConfigurable` (in-glyph previews + add-font), `SliderConfigurable` (inline slider).
- **Yellow border on every dialog** — the shared SheetUI container draws the fork's border (theme
  `onSurface`, i.e. pure yellow under the 白い熊 theme), covering the add/edit download dialogs, queues,
  categories, batch, download-info, finished, updater, browser prompts and every other sheet.
- **Fork-styled flash notifications** — in-app flashes draw a solid full-opacity yellow border instead of
  upstream's near-invisible 10 %-alpha one; still theme-driven, so it follows colour overrides.
- **Traced black–yellow icon** for launcher and in-app use: yellow-outlined download glyph, black interiors,
  black square background; glyph scaled to 65 % in the launcher.

#### Changed

- **App id `shiroikuma.shutokukanri`** — installs side-by-side with the official app; the code namespace
  stays `com.abdownloadmanager.android`, so only the installed package id differs.
- **Launcher and browser labels** renamed to 白い熊 取得管理, and the main-screen header title hardcoded to it.
- **Android only** — the desktop app is not shipped; **arm64-v8a only** (`ndk.abiFilters`), keeping the APK lean.
- **Fork versioning** — `versionName = <upstream version>+<build>`, `versionCode = upstream packed semver × 100
  + build`, monotonic across upstream upgrades.
- **Signed releases** via a local keystore (`keystore.properties`), non-interactive, and the **foojay toolchain
  resolver enabled** so the JDK build toolchain auto-provisions.

#### Fixed

- **New-issue form** fixed and de-branded to point at this fork instead of upstream.
