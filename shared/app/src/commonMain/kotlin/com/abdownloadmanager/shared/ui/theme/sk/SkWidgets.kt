package com.abdownloadmanager.shared.ui.theme.sk

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.util.ui.WithContentColor
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.theme.mySpacings
import com.abdownloadmanager.shared.util.ui.theme.myTextSizes
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import ir.amirab.util.compose.IconSource
import ir.amirab.util.compose.localizationmanager.LanguageManager

/*
 * 白い熊 取得管理 — the shapes of the black-yellow look, drawn in one place: the pill, the
 * outlined switch and the menu row. Upstream's widgets call these, so every screen follows.
 */

val SK_FRAME_MAIN = 3.dp
val SK_FRAME_REGULAR = 1.25.dp
const val SK_DISABLED_ALPHA = 0.38f

/**
 * A button: a fully round outline with the ground showing through, never filled.
 *
 * @param main The main action of its block: 3 dp frame and a bold label. Any other: 1.25 dp.
 * @param destructive It deletes: frame and label take the delete colour, still unfilled.
 */
@Composable
fun SkPill(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    main: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(vertical = 6.dp, horizontal = 24.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    start: (@Composable RowScope.() -> Unit)? = null,
    end: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalSkPalette.current
    val frame = when {
        destructive -> palette[SkRole.BUTTON_DELETE]
        main -> palette[SkRole.BUTTON_MAIN_FRAME]
        else -> palette[SkRole.BUTTON_FRAME]
    }
    val label = when {
        destructive -> palette[SkRole.BUTTON_DELETE]
        main -> palette[SkRole.BUTTON_MAIN_TEXT]
        else -> palette[SkRole.BUTTON_TEXT]
    }
    val fade = if (enabled) 1f else SK_DISABLED_ALPHA
    Row(
        modifier
            .heightIn(mySpacings.thumbSize)
            .clip(CircleShape)
            .background(palette[SkRole.BUTTON_GROUND])
            .border(if (main) SK_FRAME_MAIN else SK_FRAME_REGULAR, frame.copy(alpha = fade), CircleShape)
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WithContentColor(label.copy(alpha = fade)) {
            start?.let { it() }
            Text(
                text = text,
                fontSize = myTextSizes.base,
                fontWeight = if (main) FontWeight.Bold else null,
                maxLines = 1,
                softWrap = false,
            )
            end?.let { it() }
        }
    }
}

/**
 * Whether a button's label says that it deletes. Upstream's buttons carry no such flag, so the
 * label is compared with upstream's own words for it, in the app's language.
 */
fun skIsDeleteLabel(text: String): Boolean {
    val manager = runCatching { LanguageManager.instance }.getOrNull() ?: return false
    return DELETE_KEYS.any { manager.getMessage(it) == text }
}

private val DELETE_KEYS = listOf("delete", "remove", "clear", "delete_category", "remove_queue", "clear_queue_items")

/**
 * The switch: an outlined pill with a solid dot — right and in the "on" colour when on, left and
 * in the opaque dim "off" colour when off. Never filled. It only draws; the caller makes it or
 * its row the touch target.
 *
 * @param compact The smaller 44 × 24 dp form that sits in a menu row.
 */
@Composable
fun SkSwitchShape(
    checked: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    width: Dp = if (compact) 44.dp else 52.dp,
    height: Dp = if (compact) 24.dp else 28.dp,
) {
    val palette = LocalSkPalette.current
    val color = if (checked) palette[SkRole.SWITCH_ON] else palette[SkRole.SWITCH_OFF]
    val bias by animateFloatAsState(
        targetValue = if (checked) 1f else -1f,
        animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing),
    )
    val dot = height * 0.46f
    Box(
        modifier
            .requiredSize(width = width, height = height)
            .border(2.dp, color, CircleShape)
            .padding((height - dot) / 2),
        contentAlignment = BiasAlignment(bias, 0f),
    ) {
        Box(Modifier.requiredSize(dot).background(color, CircleShape))
    }
}

/** What a row with this icon does. Upstream's menu items carry an icon and no role. */
fun skIconRoleFor(icon: IconSource?): SkIconRole {
    if (icon == null) return SkIconRole.VIEW
    val i = MyIcons
    return when (icon) {
        i.remove, i.clear -> SkIconRole.DELETE
        i.pause, i.stop, i.queueStop, i.lock, i.close, i.minus -> SkIconRole.BLOCK
        i.copy, i.share, i.qrCode, i.link, i.externalLink -> SkIconRole.SHARE
        i.add, i.edit, i.paste, i.editFolder, i.selectAll, i.selectInside, i.selectInvert -> SkIconRole.WRITE
        i.download, i.resume, i.queueStart, i.refresh, i.fast, i.speed, i.network,
        i.downloadEngine, i.browserIntegration, i.earth -> SkIconRole.CONNECT

        i.file, i.folder, i.folderOpen, i.fileOpen, i.folderFinished, i.folderUnfinished,
        i.pictureFile, i.musicFile, i.zipFile, i.videoFile, i.applicationFile, i.documentFile,
        i.otherFile, i.queue, i.group, i.data -> SkIconRole.PLACE

        else -> SkIconRole.VIEW
    }
}

/**
 * A row of a menu: an outlined pill spanning the menu's width, its icon inside at the left in
 * the colour of what the row does, a › at the right when it opens something.
 *
 * @param icon The row's icon. `null` keeps the icon column empty, so labels share one edge.
 * @param iconColumn `false` for a list of pure choices, where no row has an icon.
 */
@Composable
fun SkMenuRow(
    title: String,
    icon: IconSource?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    opens: Boolean = false,
    iconColumn: Boolean = true,
    iconSize: Dp = 20.dp,
    role: SkIconRole = skIconRoleFor(icon),
    destructive: Boolean = role == SkIconRole.DELETE,
    onClick: () -> Unit,
    extraContent: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalSkPalette.current
    val delete = palette[SkRole.ICON_DELETE]
    val frame = if (destructive) delete else palette[SkRole.MENU_FRAME]
    val label = if (destructive) delete else palette[SkRole.MENU_LABEL]
    val iconColor = if (destructive) delete else palette[role.role]
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .alpha(if (enabled) 1f else SK_DISABLED_ALPHA)
            .clip(CircleShape)
            .border(SK_FRAME_REGULAR, frame, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(mySpacings.thumbSize)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconColumn) {
            Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                if (icon != null) {
                    MyIcon(icon, null, Modifier.size(iconSize), tint = iconColor)
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        WithContentColor(label) {
            Text(
                title,
                Modifier.weight(1f),
                fontSize = myTextSizes.base,
                softWrap = false,
                maxLines = 1,
            )
            extraContent()
            if (opens) {
                Spacer(Modifier.width(8.dp))
                Text("›", fontSize = myTextSizes.lg)
            }
        }
    }
}

/** The line between two groups of a menu: 1 dp, opaque, its ends meeting the pill edges. */
@Composable
fun SkMenuDivider(modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .height(1.dp)
            .background(skColor(SkRole.MENU_DIVIDER))
    )
}

/** An icon coloured by what its row does. */
@Composable
fun SkRoleIcon(
    icon: IconSource,
    modifier: Modifier = Modifier,
    role: SkIconRole = skIconRoleFor(icon),
    color: Color = skColor(role.role),
) {
    MyIcon(icon, null, modifier, tint = color)
}

/**
 * The icon of a settings row, told from the key of its title — upstream's settings carry a
 * title and no icon. The colour follows from the icon, through [skIconRoleFor].
 */
fun skIconForSetting(title: ir.amirab.util.compose.StringSource): IconSource {
    val key = (title as? ir.amirab.util.compose.StringSource.FromStringResource)?.value?.id?.lowercase()
        ?: return if (title.getString().contains("UI")) MyIcons.appearance else MyIcons.settings
    fun has(vararg words: String) = words.any { key.contains(it) }
    val i = MyIcons
    return when {
        has("language") -> i.language
        has("theme", "font", "scale", "appearance", "icon_label", "relative") -> i.appearance
        has("sound", "notification", "vibrat", "dialog") -> i.speaker
        has("delete", "remove", "track") -> i.remove
        has("folder", "location", "path", "category", "file", "extension", "sparse") -> i.folder
        has("proxy", "network", "agent", "ssl", "certificate", "dns") -> i.network
        has("thread", "speed", "retry", "part", "download", "concurrent", "limit") -> i.download
        has("permission", "battery", "camera", "overlay", "lock") -> i.permission
        has("browser", "integration", "api", "port", "server", "auth") -> i.browserIntegration
        has("start", "boot", "launch", "resume") -> i.resume
        has("time", "date", "schedule") -> i.clock
        has("size", "unit") -> i.data
        else -> i.settings
    }
}

/**
 * The icon of a menu row that brings none, told from the key of its title. Upstream gives most
 * rows an icon but not all; a row of an action menu without one is unfinished.
 */
fun skIconForMenuTitle(title: ir.amirab.util.compose.StringSource): IconSource {
    val key = (title as? ir.amirab.util.compose.StringSource.FromStringResource)?.value?.id?.lowercase()
        ?: return MyIcons.next // a name: a queue, a category
    fun has(vararg words: String) = words.any { key.contains(it) }
    val i = MyIcons
    return when {
        has("delete", "remove") -> i.remove
        has("clear") -> i.clear
        has("copy") -> i.copy
        has("share", "export") -> i.share
        has("qr") -> i.qrCode
        has("pause") -> i.pause
        has("stop", "cancel") -> i.stop
        has("resume", "start") -> i.resume
        has("download", "import") -> i.download
        has("refresh", "restart", "update", "reset") -> i.refresh
        has("edit", "rename", "modify") -> i.edit
        has("add", "new", "create") -> i.add
        has("paste") -> i.paste
        has("folder", "location", "category") -> i.folder
        has("file", "open") -> i.fileOpen
        has("queue") -> i.queue
        has("select") -> i.selectAll
        has("sort") -> i.sortDown
        has("search", "find") -> i.search
        has("checksum", "check", "verify") -> i.check
        has("setting", "option", "preference") -> i.settings
        has("website", "browser", "link", "url") -> i.earth
        has("about", "info", "credit", "translator", "license", "property", "detail") -> i.info
        has("donate", "support") -> i.hearth
        has("exit", "quit", "close") -> i.exit
        has("time", "date", "schedule") -> i.clock
        else -> i.next
    }
}

/**
 * A row of a settings screen that opens something: an outlined pill as wide as its label, its
 * icon inside at the left and a › at its right end.
 */
@Composable
fun SkOpenPill(
    title: String,
    icon: IconSource,
    modifier: Modifier = Modifier,
    main: Boolean = false,
    role: SkIconRole = skIconRoleFor(icon),
    onClick: () -> Unit,
) {
    val palette = LocalSkPalette.current
    val label = palette[if (main) SkRole.BUTTON_MAIN_TEXT else SkRole.BUTTON_TEXT]
    val iconSize = with(androidx.compose.ui.platform.LocalDensity.current) {
        (myTextSizes.base * 1.25f).toDp().let { if (it < 18.dp) 18.dp else it }
    }
    Row(
        modifier
            .clip(CircleShape)
            .border(
                if (main) SK_FRAME_MAIN else SK_FRAME_REGULAR,
                palette[if (main) SkRole.BUTTON_MAIN_FRAME else SkRole.BUTTON_FRAME],
                CircleShape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MyIcon(icon, null, Modifier.size(iconSize), tint = palette[role.role])
        Spacer(Modifier.width(iconSize / 2))
        val weight = if (main) FontWeight.Bold else null
        Text(title, fontSize = myTextSizes.base, fontWeight = weight, color = label)
        Spacer(Modifier.width(8.dp))
        Text("›", fontSize = myTextSizes.base, fontWeight = weight, color = label)
    }
}
