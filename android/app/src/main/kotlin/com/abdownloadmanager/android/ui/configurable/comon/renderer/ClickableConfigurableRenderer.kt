package com.abdownloadmanager.android.ui.configurable.comon.renderer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.abdownloadmanager.android.ui.configurable.ConfigTemplate
import com.abdownloadmanager.android.ui.configurable.NextIcon
import com.abdownloadmanager.android.ui.configurable.TitleAndDescription
import com.abdownloadmanager.shared.ui.configurable.ConfigurableRenderer
import com.abdownloadmanager.shared.ui.configurable.ConfigurableUiProps
import com.abdownloadmanager.shared.ui.configurable.isConfigEnabled
import com.abdownloadmanager.shared.ui.configurable.item.ClickableConfigurable

object ClickableConfigurableRenderer : ConfigurableRenderer<ClickableConfigurable> {
    @Composable
    override fun RenderConfigurable(
        configurable: ClickableConfigurable,
        configurableUiProps: ConfigurableUiProps
    ) {
        RenderPerHostSettingsConfigurable(
            cfg = configurable,
            configurableUiProps = configurableUiProps,
            onRequestOpenConfigWindow = configurable.onClick,
        )
    }

    @Composable
    private fun RenderPerHostSettingsConfigurable(
        cfg: ClickableConfigurable,
        configurableUiProps: ConfigurableUiProps,
        onRequestOpenConfigWindow: () -> Unit
    ) {
//    val value by cfg.stateFlow.collectAsState()
        val enabled = isConfigEnabled()

        // 白い熊: a row that opens a screen is an outlined pill hugging its label, with its
        // icon inside and a ›; its explanation sits beneath in dim gold
        val title = cfg.title.rememberString()
        val description = cfg.description.rememberString()
        androidx.compose.foundation.layout.Column(
            configurableUiProps.modifier
                .padding(configurableUiProps.itemPaddingValues)
                .padding(8.dp)
        ) {
            com.abdownloadmanager.shared.ui.theme.sk.SkOpenPill(
                title = title,
                icon = androidx.compose.runtime.remember(cfg.title) { com.abdownloadmanager.shared.ui.theme.sk.skIconForSetting(cfg.title) },
                onClick = onRequestOpenConfigWindow,
            )
            if (description.isNotBlank()) {
                com.abdownloadmanager.shared.ui.widget.Text(
                    description,
                    fontSize = com.abdownloadmanager.shared.util.ui.theme.myTextSizes.sm,
                    color = com.abdownloadmanager.shared.ui.theme.sk.skColor(com.abdownloadmanager.shared.ui.theme.sk.SkRole.TEXT_NOTE),
                    modifier = androidx.compose.ui.Modifier.padding(start = 14.dp, top = 3.dp),
                )
            }
        }
    }

}
