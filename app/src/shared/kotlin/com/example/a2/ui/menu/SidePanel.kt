package com.example.a2.ui.menu

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Pure Compose (no Android classes), so the desktop's tests can draw it and press it at phone size.

/** How much of the screen's width the Settings panel takes (2026-12-16: "make the settings page like only half"). */
internal const val SETTINGS_PANEL_SHARE = 0.5f

/** ...and the ☰ menu, whose rows need more room: it still leaves a strip of the page to press. */
internal const val MENU_PANEL_SHARE = 0.75f

/**
 * A panel over the left of the screen with the page still there beside it (2026-12-16): a press on what shows of the page, a swipe to the left or Back closes it. It only opens when asked to, never by a swipe
 * (a swipe over the page belongs to the page). [panel] draws the sheet at the width it is given — a `ModalDrawerSheet` with this [state], which is what makes Back close it.
 */
@Composable
internal fun SidePanel(state: DrawerState, share: Float, panel: @Composable (width: Dp) -> Unit, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val width = maxWidth * share
        ModalNavigationDrawer(
            drawerState = state,
            gesturesEnabled = state.isOpen,
            drawerContent = { panel(width) },
            content = content,
        )
    }
}

/** A switch in a narrow panel: its name beside the switch, and what it does underneath, across the whole width. */
@Composable
internal fun PanelSwitchRow(title: String, detail: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 6.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
}
