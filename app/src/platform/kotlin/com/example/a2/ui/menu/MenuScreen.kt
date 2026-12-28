package com.example.a2.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.data.DeveloperSettingsRepository
import com.example.a2.ui.theme.DevId
import com.example.a2.ui.theme.MeLogo

/** The ☰ menu. The Android app's also has the gym, the link to the PC and the copy for an AI chat, which are not in this one yet. */
@Composable
fun AppMenuDrawerContent(drawerState: DrawerState, width: Dp, onOpen: (() -> Unit) -> Unit, onManageHabits: () -> Unit, onTasks: () -> Unit, onHistory: () -> Unit) {
    val developer = DeveloperSettingsRepository.getInstance(LocalContext.current)
    val references by developer.developerModeEnabled.collectAsState()
    val shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
    ModalDrawerSheet(
        drawerState = drawerState,
        drawerShape = shape,
        drawerContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(width).border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            DevId("0.6", "Menu")
            MeLogo(Modifier.padding(bottom = 4.dp))
            HorizontalDivider()
            Item("✅", "Manage habits") { onOpen(onManageHabits) }
            Item("🔁", "Repeating tasks") { onOpen(onTasks) }
            Item("🕘", "Done so far") { onOpen(onHistory) }
            NavigationDrawerItem(
                label = { Text("Reference mode") },
                icon = { Text("🔎", fontSize = 18.sp) },
                badge = { Switch(checked = references, onCheckedChange = developer::setDeveloperModeEnabled) },
                selected = references,
                onClick = { developer.setDeveloperModeEnabled(!references) },
            )
            Text(
                "Everything you record stays on this iPhone, in Files › On My iPhone › ME.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun Item(emoji: String, label: String, onClick: () -> Unit) {
    NavigationDrawerItem(label = { Text(label) }, icon = { Text(emoji, fontSize = 18.sp) }, selected = false, onClick = onClick, modifier = Modifier.padding(top = 4.dp))
}
