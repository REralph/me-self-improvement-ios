package androidx.compose.material.icons.filled

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

// The two icons the shared files take from the very large extended set, so the app does not have to carry the other two thousand.

private val left: ImageVector by lazy {
    materialIcon("Filled.ChevronLeft") {
        materialPath { moveTo(15.41f, 7.41f); lineTo(14f, 6f); lineTo(8f, 12f); lineTo(14f, 18f); lineTo(15.41f, 16.59f); lineTo(10.83f, 12f); close() }
    }
}

private val right: ImageVector by lazy {
    materialIcon("Filled.ChevronRight") {
        materialPath { moveTo(10f, 6f); lineTo(8.59f, 7.41f); lineTo(13.17f, 12f); lineTo(8.59f, 16.59f); lineTo(10f, 18f); lineTo(16f, 12f); close() }
    }
}

val Icons.Filled.ChevronLeft: ImageVector get() = left
val Icons.Filled.ChevronRight: ImageVector get() = right
