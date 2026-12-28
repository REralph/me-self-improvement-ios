package com.example.a2.care

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The sun the skin-care plan goes by. The live forecast needs the PC link, which this app does not have yet, so it is the seasonal estimate. */
class UvDays {
    fun lookup(nowMillis: Long): UvLookup = SeasonalUv
}

class UvForecastRepository private constructor() {
    val days: StateFlow<UvDays> = MutableStateFlow(UvDays())

    /** Nothing to fetch yet: there is no town to ask about. */
    suspend fun refresh(town: String) = Unit

    companion object {
        private val instance = UvForecastRepository()
        fun getInstance(context: Context): UvForecastRepository = instance
    }
}
