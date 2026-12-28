package com.example.a2.ui.calendar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// The Calendar page split in two (2026-12-13): the top row and the month stay where they are, and what is under them scrolls on its own; a swipe to the left shows a second page there (Vitality).
// The month is always its small height (2026-12-22). Before that it was whole until the part under it was scrolled, which then slid up over it and made it small; the user found that glitchy and not smooth, so
// nothing slides over the month or changes its size now. Plain Compose only, so the desktop project can compile it in its tests.

/** How tall a week row of the month is, in dp. */
internal const val SMALL_MONTH_ROW_DP = 44

/** How much room the month line keeps on each side of it, in dp. */
internal const val SMALL_MONTH_LINE_MARGIN_DP = 6

/** The page is split only when the screen is at least this tall, in dp: a shorter one (the phone on its side) scrolls all of it as one. */
internal const val SPLIT_MIN_HEIGHT_DP = 560

/**
 * The page: [month] (the top row, the drop-down and the weeks) stays put; under it [line] (the white line) and [sections], which scroll by themselves; and, a swipe to the left, [beside] (with the line still above it).
 * On a short screen ([split] false) it is all one scroll, with [beside] under the sections.
 */
@Composable
internal fun SplitCalendarPage(
    scroll: ScrollState,
    split: Boolean,
    modifier: Modifier = Modifier,
    pager: PagerState = rememberPagerState(pageCount = { 2 }),
    month: @Composable () -> Unit,
    line: @Composable () -> Unit,
    beside: @Composable ColumnScope.() -> Unit = {},
    sections: @Composable ColumnScope.() -> Unit,
) {
    if (!split) {
        Column(modifier.fillMaxSize().verticalScroll(scroll)) {
            month()
            line()
            sections()
            beside()
        }
        return
    }
    Column(modifier.fillMaxSize()) {
        month()
        line()
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { page ->
            if (page == 0) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) { sections() }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { beside() }
            }
        }
    }
}
