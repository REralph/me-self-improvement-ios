package me

import android.content.Context
import com.example.a2.data.AppDatabase
import com.example.a2.data.CustomHabit
import com.example.a2.data.HabitDisplayValue
import com.example.a2.data.HabitSeeds

/** A few habits to begin with, added the first time the app opens. All of them can be changed or removed under Manage habits. */
internal object StarterHabits {
    suspend fun addOnce() {
        val prefs = MeApplication.getSharedPreferences("starter_habits", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("added", false)) {
            val dao = AppDatabase.getInstance(MeApplication).customHabitDao()
            if (dao.allHabitsOnce().isEmpty()) {
                val streak = dao.insertHabit(
                    CustomHabit(emoji = "🔥", name = "Streak", nickname = "Streak", colorArgb = 0xFF81D4FA.toInt(), isStreakHabit = true, displayValues = setOf(HabitDisplayValue.STREAK)),
                )
                val counted = setOf(HabitDisplayValue.LAST_TIME, HabitDisplayValue.TOTAL)
                dao.insertHabit(CustomHabit(emoji = "🏋️", name = "Gym", nickname = "Gym", colorArgb = 0xFFFFB74D.toInt(), sortOrder = 1, displayValues = counted))
                dao.insertHabit(CustomHabit(emoji = "📖", name = "Reading", nickname = "Reading", colorArgb = 0xFF9CCC65.toInt(), sortOrder = 2, displayValues = counted))
                dao.insertHabit(CustomHabit(emoji = "🍕", name = "Takeaway", nickname = "Takeaway", colorArgb = 0xFFE57373.toInt(), sortOrder = 3, breaksStreakOfHabitId = streak, displayValues = counted))
            }
            prefs.edit().putBoolean("added", true).apply()
        }
        HabitSeeds.seedOnce(MeApplication) // meditating and morning stretches, as on Android
    }
}
