package com.abdownloadmanager.android.util

import com.abdownloadmanager.shared.ui.theme.sk.SkText

/**
 * Every string the fork adds to the Android app, in English and in Japanese. See [SkText] for
 * why they live here and not in upstream's locale files.
 */
object SkS {
    // ---- the app ----
    val appName = SkText("白い熊 取得管理", "白い熊 取得管理")
    val uiPageTitle = SkText("白い熊 取得管理 UI", "白い熊 取得管理 UI")
    val uiPageRowDesc = SkText(
        "Colours, fonts and the rest of the app's look, in one place.",
        "色・書体など、UI の外観をまとめて設定する。",
    )

    // ---- common ----
    val ok = SkText("OK", "OK")
    val on = SkText("On", "入")
    val off = SkText("Off", "切")
    val default = SkText("Default", "既定")
    val unknownError = SkText("Unknown error", "不明なエラー")

    // ---- UI page: top ----
    val appSettings = SkText("App settings", "アプリの設定")
    val appSettingsDesc = SkText("Downloads, notifications, permissions and the rest.", "ダウンロード・通知・権限などの設定。")
    val sectionFolded = SkText("folded", "折りたたみ中")
    val sectionOpen = SkText("open", "展開中")

    // ---- App language ----
    val languageRow = SkText("Language: %s", "言語: %s")
    val languageRowDesc = SkText("The language of this app only.", "このアプリだけの言語。")
    val languageSystem = SkText("System default", "システムの既定")

    // ---- Export / Import ----
    val exportImport = SkText("Export / Import", "エクスポート / インポート")
    val exportImportOpen = SkText("Export / Import…", "エクスポート / インポート…")
    val exportImportDesc = SkText("Saves and restores every setting, by category.", "全設定をカテゴリ別に保存・復元する。")
    val exportDirUnset = SkText("No export directory is set.", "エクスポート先が未設定。")
    val exportNoneYet = SkText("There is no export in this place yet.", "この場所にはまだエクスポートがない。")
    val exportLatest = SkText("Latest export: %s", "最新エクスポート: %s")
    val exportDir = SkText("Export directory", "エクスポート先")
    val exportDirTap = SkText("Export directory (tap to choose)", "エクスポート先（タップで選択）")
    val exportDirUnsetTap = SkText("Not set — tap to choose", "未設定 — タップして選択")
    val selectAll = SkText("Select all", "すべて選択")
    val import = SkText("Import", "インポート")
    val export = SkText("Export", "エクスポート")
    val later = SkText("Later", "後で")
    val restartNow = SkText("Restart now", "今すぐ再起動")
    val noCategory = SkText("No category is selected", "カテゴリが未選択")
    val noCategoryDesc = SkText("Select at least one category.", "カテゴリを最低ひとつ選択すること。")
    val exportDirUnsetTitle = SkText("No export directory is set", "エクスポート先が未設定")
    val exportDirUnsetDesc = SkText("Tap the box above and choose where to save.", "上の枠をタップして保存先を選択すること。")
    val exportDone = SkText("✓ Export finished", "✓ エクスポート完了")
    val exportDoneBody = SkText("Saved %1\$d categories:\n%2\$s", "%1\$d カテゴリを保存した:\n%2\$s")
    val exportFailed = SkText("Export failed", "エクスポート失敗")
    val importDone = SkText("✓ Import finished", "✓ インポート完了")
    val importDoneBody = SkText(
        "Restored:\n\n%s\n\nRestart for everything to take effect.",
        "復元した:\n\n%s\n\n全反映には再起動する。",
    )
    val importFailed = SkText("Import failed", "インポート失敗")
    val importUnreadable = SkText("The file could not be read", "ファイルを読めなかった")
    val importNotOurs = SkText(
        "No 白い熊 取得管理 export was found in this file.",
        "このファイルに 白い熊 取得管理 のエクスポートが見つからない。",
    )
    val importNothing = SkText("(nothing could be imported)", "（何も取り込めなかった）")

    // export categories
    val catAppearance = SkText("Appearance (colours, fonts)", "外観（色・書体）")
    val catFonts = SkText("Font files", "書体ファイル")
    val catGeneral = SkText("General (language, display, units)", "一般（言語・表示・単位）")
    val catDownload = SkText("Download settings", "ダウンロード設定")
    val catNotifications = SkText("Notifications", "通知")
    val catSystem = SkText("System (start-up, API)", "システム（起動・API）")
    val catProxy = SkText("Proxy", "プロキシ")
    val catPerHost = SkText("Per-site settings", "サイト別設定")
    val catCategories = SkText("Download categories", "取得カテゴリ")
    val catBookmarks = SkText("Bookmarks", "ブックマーク")

    // automation
    val autoExport = SkText("Automatic export", "自動エクスポート")
    val autoExportDesc = SkText(
        "Lets a sister app start this app's export and keep a copy of its settings. Switched " +
            "off, this app alone is left out of a backup of all apps.",
        "姉妹アプリが、このアプリのエクスポートを起動し、設定を控えられるようにする。切ると、" +
            "このアプリだけを一括保存から外せる。",
    )
    val requireToken = SkText("Use an authentication token?", "認証トークンを使う？")
    val requireTokenDesc = SkText(
        "Off, any sister app may drive the automation. On, the caller must also show the " +
            "token below. The data door checks the caller's name and signature either way.",
        "切のときは、どの姉妹アプリでも自動化を動かせる。入にすると、呼び出し側は下のトークンも" +
            "示す必要がある。データ扉は、どちらでも呼び出し元の名前と署名を確かめる。",
    )
    val copyToken = SkText("Copy the token", "トークンをコピー")
    val copyTokenDesc = SkText(
        "Copies the whole token, to paste into the sister app's settings.",
        "全文をコピーし、姉妹アプリの設定に貼り付ける。",
    )
    val regenerate = SkText("Regenerate", "再生成")
    val regenerateDesc = SkText("Makes a new token; the present one stops working.", "新しいトークンを作る。今のものは無効になる。")
    val regenerateAsk = SkText("Regenerate the token?", "トークンを再生成？")
    val regenerateAskBody = SkText(
        "The present token stops working. Every copy already pasted somewhere — in 自由作業盤's " +
            "“保存復元の設定”, for one — must be replaced by the new token, or it stops working.",
        "今のトークンは無効になる。貼り付け済みの控え（自由作業盤の「保存復元の設定」など）は、" +
            "新しいトークンに更新しないと動かなくなる。",
    )
    val tokenClipLabel = SkText("Automation token", "自動化トークン")
    val cannotCopy = SkText("Cannot copy", "コピーできない")
    val cannotCopyDesc = SkText("The clipboard could not be reached.", "クリップボードを取得できなかった。")
    val tokenCopied = SkText("The token is copied", "トークンをコピーした")
    val tokenCopiedDesc = SkText(
        "Paste it into 自由作業盤's “保存復元の設定”.",
        "自由作業盤の「保存復元の設定」に貼り付けること。",
    )
    val tokenRegenerated = SkText("The token is regenerated", "トークンを再生成した")
    val tokenRegeneratedDesc = SkText(
        "Copy it and replace the copies pasted earlier.",
        "コピーして、貼り付け済みの控えを更新すること。",
    )
    val automationUnit = SkText("category", "区分")
    val automationDone = SkText("Done", "完了")
    val automationChannel = SkText("Automation data", "自動化データ")
    val automationImporting = SkText("Restoring settings", "設定を戻している")
    val automationExporting = SkText("Writing settings out", "設定を書き出している")

    // ---- Text ----
    val font = SkText("Font", "書体")
    val fontDesc = SkText(
        "The font of the whole app. External fonts (.ttf / .otf) can be added.",
        "アプリ全体の書体。外部フォント（.ttf / .otf）を追加できる。",
    )
    val fontDefault = SkText("Default", "既定")
    val fontMonospace = SkText("Monospace", "等幅")
    val fontAdd = SkText("Add a font…", "フォントを追加…")
    val textSize = SkText("Text size", "文字サイズ")
    val textSizeDesc = SkText("The size of text in the whole app.", "アプリ全体の文字の大きさ。")

    // ---- Layout ----
    val uiScale = SkText("UI scale", "UI の拡大率")
    val uiScaleDesc = SkText("The size of everything in the app.", "アプリ全体の大きさ。")
    val itemSpacing = SkText("Space between items", "項目の間隔")
    val itemSpacingDesc = SkText(
        "The vertical gap between items of the download list on the main screen. 0 = none.",
        "メイン画面の取得一覧で、項目同士の縦の間隔。0 = 隙間なし。",
    )

    // ---- colours ----
    val colourDefault = SkText("Default", "既定に戻す")
    val colourResetOne = SkText("Back to the default", "既定に戻す")

    // ---- Maintenance ----
    val resetOrder = SkText("Reset section order", "区分の順序を戻す")
    val resetOrderDesc = SkText(
        "Puts the sections of this page back in their original order.",
        "このページの区分を元の順序に戻す。",
    )
    val resetColours = SkText("Reset all colours", "すべての色を戻す")
    val resetColoursDesc = SkText("Sends every colour back to its default.", "すべての色を既定に戻す。")
    val resetColoursAsk = SkText("Reset all colours?", "すべての色を戻す？")
    val resetColoursAskBody = SkText(
        "Every colour set on this page goes back to its default. This cannot be undone.",
        "このページで設定した色がすべて既定に戻る。元には戻せない。",
    )
    val reset = SkText("Reset", "戻す")

    // ---- settings screen rows the fork adds ----
    val overlayPermission = SkText("Display over other apps", "他のアプリの上に表示")
    val overlayPermissionDesc = SkText(
        "Shows the finished-download message in the black-yellow look also while you are in " +
            "another app. Without it, the system's plain white message is shown instead.",
        "アプリの外にいるときも、完了通知を黒地に黄色の枠で表示する。許可しないと、標準の白い" +
            "トーストになる。",
    )
    val vibrateOnFinish = SkText("Vibrate when finished", "完了時に振動")
    val vibrateOnFinishDesc = SkText(
        "Two short buzzes when a download finishes.",
        "ダウンロードが終わったときに、短く二回振動する。",
    )

    // ---- the download list and its filters ----
    val stateDone = SkText("Finished", "完了")
    val stateActive = SkText("Downloading", "ダウンロード中")
    val stateWaiting = SkText("Waiting", "待機中")
    val statePaused = SkText("Paused", "一時停止")
    val stateFinishing = SkText("Finishing", "仕上げ中")
    val stateError = SkText("Failed", "エラー")
    val stateAll = SkText("All", "すべて")
    val groupState = SkText("State", "状態")
    val groupCategory = SkText("Category", "カテゴリ")
    val groupQueue = SkText("Queue", "キュー")
    val groupSort = SkText("Sort by", "並べ替え")
    val groupType = SkText("File type", "形式")
    val explainType = SkText(
        "Shows only the %s files. A tap on the chosen one shows every type again.",
        "%s ファイルだけを表示します。選択中のものをもう一度タップすると、すべての形式の表示に戻ります。",
    )
    // upstream's default categories, by their stored names
    val catCompressed = SkText("Compressed", "圧縮ファイル")
    val catApps = SkText("Apps", "アプリ")
    val catVideos = SkText("Videos", "動画")
    val catMusic = SkText("Music", "音楽")
    val catPictures = SkText("Pictures", "画像")
    val catDocuments = SkText("Documents", "文書")
    val sortDate = SkText("Date added", "追加日")
    val sortName = SkText("Name", "名前")
    val sortSize = SkText("Size", "サイズ")
    val sortStatus = SkText("State", "状態")
    val searchDownloads = SkText("Search downloads", "ダウンロードを検索")
    val clearSearch = SkText("Empty the search", "検索語を消す")
    val clearAllFilters = SkText("Switch every filter off", "すべての絞り込みを解除")
    val foldOpen = SkText("Show all filters", "すべての絞り込みを表示")
    val foldClose = SkText("Fold the filters away", "絞り込みを折りたたむ")
    val foldAll = SkText("All", "すべて")
    val foldLess = SkText("Less", "少なく")
    val foldHelp = SkText(
        "Hold a chip and drag it: rearrange, or pin it up in the row.",
        "チップを長押ししてドラッグ：並べ替え、または上の行に固定。",
    )
    val foldClear = SkText("Clear", "クリア")
    val manageCategories = SkText("Edit…", "編集…")
    val headingToday = SkText("Today", "今日")
    val headingYesterday = SkText("Yesterday", "昨日")
    val headingThisWeek = SkText("This week", "今週")
    val headingLastWeek = SkText("Last week", "先週")
    val headingMonthPattern = SkText("MMMM yyyy", "yyyy年M月")
    val headingCount = SkText("%d items · %s", "%d件 · %s")
    val headingCountOne = SkText("1 item · %s", "1件 · %s")
    val explainState = SkText(
        "Shows only the downloads that are “%s”. A tap on the chosen one shows all of them again.",
        "「%s」のダウンロードだけを表示します。選択中のものをもう一度タップすると、すべての表示に戻ります。",
    )
    val explainAll = SkText(
        "Shows the downloads in every state.",
        "すべての状態のダウンロードを表示します。",
    )
    val explainCategory = SkText(
        "Shows only the downloads of the category “%s”. A tap on the chosen one shows every category again.",
        "カテゴリ「%s」のダウンロードだけを表示します。選択中のものをもう一度タップすると、すべてのカテゴリの表示に戻ります。",
    )
    val explainQueue = SkText(
        "Shows the queue “%s” in its own order, where it can be started and stopped.",
        "キュー「%s」をその順番で表示します。ここで開始・停止もできます。",
    )
    val explainSort = SkText(
        "Sorts the list by %s. A second tap turns the order around. Sorted by date, the list is grouped under date headings.",
        "一覧を%sで並べ替えます。もう一度タップすると順序が逆になります。追加日順のときは、日付の見出しでまとめて表示します。",
    )
    val explainGroup = SkText(
        "The line of the group “%s”. Drag its heading to move the whole line.",
        "グループ「%s」の行です。見出しをドラッグすると、行ごと移動できます。",
    )
    val explainDrag = SkText(
        "Hold a chip and drag it to rearrange it in its group. Dragged up into the row, it is pinned there; dragged back down, it is unpinned.",
        "チップを長押ししてドラッグすると、グループの中で並べ替えられます。上の行へ運ぶと固定され、下へ戻すと固定が外れます。",
    )
    val explainSegment = SkText(
        "%s: %d. A tap shows only these; a tap on the chosen one shows all again.",
        "%s：%d件。タップするとこれだけを表示し、選択中のものをもう一度タップするとすべての表示に戻ります。",
    )
    val explainColours = SkText("Colours on the UI page", "UI ページで色を変える")
    val close = SkText("Close", "閉じる")

    val measures = SkText("Measures", "寸法")

    // ---- the browser's history ----
    val history = SkText("History", "履歴")
    val recentPages = SkText("Recent pages", "最近のページ")
    val allHistory = SkText("All history ›", "すべての履歴 ›")
    val searchHistory = SkText("Search the history", "履歴を検索")
    val historyHint = SkText("Tap: open in a new tab · Hold: delete", "タップで新しいタブに開く · 長押しで削除")
    val historyEmpty = SkText("No pages visited yet.", "まだ閲覧したページはありません。")
    val clearHistory = SkText("Clear history", "履歴を消去")
    val clearHistoryAsk = SkText(
        "Delete every page in the browser's history? This cannot be undone.",
        "ブラウザーの履歴をすべて削除しますか？元に戻せません。",
    )
    val back = SkText("Back", "戻る")
    val cancel = SkText("Cancel", "キャンセル")
    val historyRemoved = SkText("Removed from the history: %s", "履歴から削除しました: %s")
    val historyOn = SkText("Record the history", "履歴を記録する")
    val historyOnDesc = SkText(
        "Every page that finishes loading in the in-app browser is kept with its address, title and time — nothing typed into it.",
        "アプリ内ブラウザーで読み込みを終えたページを、アドレス・タイトル・日時とともに記録します。入力した内容は記録しません。",
    )
    val historyLimit = SkText("Visits kept", "保持する件数")
    val historyLimitDesc = SkText(
        "The oldest visits are dropped beyond this many.",
        "この件数を超えると、古いものから削除されます。",
    )
    val headingCountOnly = SkText("%d items", "%d件")
    val catHistory = SkText("Browser history", "ブラウザーの履歴")
    val resetOne = SkText("Back to the default", "既定に戻す")

    // ---- maintenance: the filters ----
    val resetFilterOrder = SkText("Reset filter order", "絞り込みの並びを元に戻す")
    val resetFilterOrderDesc = SkText(
        "The groups and chips of the filters above the download list go back to their default order, and the default chips are pinned again.",
        "ダウンロード一覧の上の絞り込みのグループとチップを既定の並びに戻し、既定のチップを再び固定します。",
    )

    // ---- streams in the browser ----
    val streamRing = SkText("Download this video", "この動画をダウンロード")
    val streamSheetTitle = SkText("Download video", "動画をダウンロード")
    val streamSource = SkText("Source", "取得元")
    val streamQuality = SkText("Quality", "画質")
    val streamAudio = SkText("Audio", "音声")
    val streamSubtitles = SkText("Subtitles", "字幕")
    val streamNoSubtitles = SkText("This video has no subtitles.", "この動画には字幕がありません。")
    val streamAudioInVideo = SkText("The audio is part of the chosen quality.", "音声は選んだ画質に含まれています。")
    val streamFileName = SkText("File name", "ファイル名")
    val streamDownload = SkText("Download", "ダウンロード")
    val streamProtected = SkText(
        "This video is protected by DRM or encryption and cannot be downloaded.",
        "この動画は DRM または暗号化で保護されているため、ダウンロードできません。",
    )
    val streamNeedsAudio = SkText(
        "No audio is chosen — the file will be silent.",
        "音声が選ばれていません。無音のファイルになります。",
    )
    val streamStarted = SkText("Downloading: %s", "ダウンロード中: %s")
    val streamFailed = SkText("The download could not be added: %s", "ダウンロードを追加できませんでした: %s")
    val streamUnknownLanguage = SkText("Unknown language", "言語不明")
    val streamOneMkv = SkText(
        "Everything chosen is saved together in one MKV file.",
        "選んだものはすべて一つの MKV ファイルに保存されます。",
    )
}
