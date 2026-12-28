package com.example.a2.ui.calendar

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/**
 * The Life tab of the bottom bar (2026-12-14: the two pages that opened from the Calendar's date, so the Calendar's top row stays one row): first the year in colour (Month Overview, 0.7), beside it the months of a
 * life (Life in Months, 0.21). Swipe from one to the other, or tap the page.
 */
@Composable
fun LifeScreen(viewModel: CalendarViewModel) {
    val pager = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val today by viewModel.today.collectAsState()
    LaunchedEffect(today.year) { viewModel.setOverviewYear(today.year) }
    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
        if (page == 0) {
            AnnualTableScreen(viewModel = viewModel, onTap = { scope.launch { pager.animateScrollToPage(1) } })
        } else {
            LifeInMonthsScreen(onBack = { scope.launch { pager.animateScrollToPage(0) } })
        }
    }
}
