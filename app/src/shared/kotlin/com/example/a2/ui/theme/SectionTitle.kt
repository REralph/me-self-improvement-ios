package com.example.a2.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight

// The name of a section ("Supplements", "Skin care", "To do", "Record" — no emoji, all the same style; each had its own glass box until 2026-12-14: "let's remove the box"). Plain Compose only, so the phone
// carries the very same file.

/** [text] as a section's title: bold white with a soft glow, no box round it. */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(shadow = Shadow(Color.White.copy(alpha = 0.55f), blurRadius = 8f)),
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}
