package com.abdownloadmanager.android.pages.shiroikumaui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.ui.theme.sk.SK_FRAME_MAIN
import com.abdownloadmanager.shared.ui.theme.sk.SK_FRAME_REGULAR
import com.abdownloadmanager.shared.ui.theme.sk.SkPill
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.SkSection
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.theme.myTextSizes
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import ir.amirab.util.compose.localizationmanager.LanguageManager

/**
 * The language picker in its settled form. From top to bottom: the title with the globe; 日本語
 * and English as two full-width outlined pills that never scroll; one framed box that scrolls by
 * itself, with "System default" first and the other listed languages by their own name as plain
 * rows; Cancel. Every pill and row carries its selection ring, a bundled flag, the language in
 * its own words with the country beneath in dim gold, and the tag in dim monospace in a
 * right-hand column of its own — also for a right-to-left language. Choosing applies at once.
 */
@Composable
internal fun SkLanguageDialog(manager: LanguageManager, onDismiss: () -> Unit) {
    val current = remember { SkLanguage.tag(manager) }
    val pinned = remember { SkLanguage.pinned(manager) }
    val boxed = remember { SkLanguage.boxed(manager) }
    val frame = skColor(SkRole.DIALOG_FRAME)
    val hairline = skColor(SkRole.MENU_DIVIDER)
    val choose: (SkLanguage.Entry) -> Unit = { entry ->
        onDismiss()
        if (entry.tag != current) SkLanguage.set(manager, entry)
    }
    val panel = RoundedCornerShape(16.dp)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(panel)
                .border(2.dp, frame, panel)
                .background(skColor(SkRole.DIALOG_GROUND))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MyIcon(MyIcons.language, null, Modifier.size(24.dp), tint = skColor(SkSection.LANGUAGE.iconRole))
                Spacer(Modifier.width(10.dp))
                Text(
                    SkSection.LANGUAGE.title.text(),
                    fontSize = myTextSizes.xl,
                    fontWeight = FontWeight.Bold,
                    color = skColor(SkRole.DIALOG_TITLE),
                )
            }
            Spacer(Modifier.height(12.dp))
            // The tag column stays at the right whatever the language of the app.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                pinned.forEach { row ->
                    val selected = row.tag == current
                    LanguageRow(
                        row = row,
                        selected = selected,
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .border(if (selected) SK_FRAME_MAIN else SK_FRAME_REGULAR, frame, CircleShape),
                        onClick = { choose(row) },
                    )
                }
                // the dialog opens with the current row in view
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = boxed.indexOfFirst { it.tag == current }.coerceAtLeast(0)
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .border(SK_FRAME_REGULAR, frame, panel)
                        .clip(panel)
                        .padding(4.dp),
                ) {
                    itemsIndexed(boxed, key = { _, row -> row.tag }) { index, row ->
                        val selected = row.tag == current
                        val nextSelected = boxed.getOrNull(index + 1)?.tag == current
                        LanguageRow(
                            row = row,
                            selected = selected,
                            modifier = if (selected) {
                                Modifier.padding(vertical = 3.dp).border(SK_FRAME_MAIN, frame, CircleShape)
                            } else {
                                Modifier
                            },
                            onClick = { choose(row) },
                        )
                        // no hairline directly above or below the current row's pill
                        if (index < boxed.lastIndex && !selected && !nextSelected) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .height(1.dp)
                                    .background(hairline)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            SkPill(text = SkS.cancel.text(), onClick = onDismiss)
        }
    }
}

/** One language: ring, flag, name over country, tag. The caller's [modifier] draws any frame. */
@Composable
private fun LanguageRow(
    row: SkLanguage.Entry,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val note = skColor(SkRole.TEXT_NOTE)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ring = skColor(if (selected) SkRole.RADIO_ON else SkRole.RADIO_OFF)
        Box(
            modifier = Modifier.size(18.dp).border(2.dp, ring, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(8.dp).background(ring, CircleShape))
        }
        Spacer(Modifier.width(10.dp))
        Image(
            painter = painterResource(row.flag),
            contentDescription = null,
            modifier = Modifier.size(width = 26.dp, height = 24.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = row.name.ifEmpty { SkS.languageSystem.text() },
                fontSize = myTextSizes.base,
                fontWeight = if (selected) FontWeight.Bold else null,
                color = skColor(SkRole.DIALOG_TEXT),
            )
            if (row.country.isNotEmpty()) {
                Text(text = row.country, fontSize = myTextSizes.sm, color = note)
            }
        }
        if (row.shownTag.isNotEmpty()) {
            Text(
                text = row.shownTag,
                fontSize = myTextSizes.sm,
                fontFamily = FontFamily.Monospace,
                color = note,
            )
        }
    }
}
