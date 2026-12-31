import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.example.a2.data.AppDatabase
import com.example.a2.ui.calendar.EventDialog
import com.example.a2.ui.calendar.TaskDialog
import com.example.a2.ui.theme.A2Theme
import java.time.LocalDate
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import me.Files

/** The pages of an event and a task are taller than any iPhone. Their buttons must be in reach all the same, also in the little room above the keyboard. */
@OptIn(ExperimentalTestApi::class)
class SaveInSightTest {
    private val today = LocalDate.of(2026, 12, 31)

    @BeforeTest fun startEmpty() {
        Files.useSampleFolder()
        SharedPreferences.forgetAll()
        AppDatabase.reopen()
    }

    @Test fun aNewEventCanBeSaved() {
        val saved = mutableListOf<String>()
        write("Event name", "Dentist") { EventDialog(null, today, onDismiss = {}, onSave = { saved += it.title }, onDelete = null) }
        assertEquals(ROOMS.map { "Dentist" }, saved)
    }

    @Test fun aNewTaskCanBeSaved() {
        val saved = mutableListOf<String>()
        write("Task name", "Water the plants") { TaskDialog(null, onDismiss = {}, onSave = { saved += it.name }, onDelete = null) }
        assertEquals(ROOMS.map { "Water the plants" }, saved)
    }

    private fun write(field: String, words: String, page: @Composable () -> Unit) {
        for ((width, height) in ROOMS) {
            runDesktopComposeUiTest(width, height) {
                mainClock.autoAdvance = false
                setContent { A2Theme { page() } }
                settle()
                onNodeWithText(field).performTextInput(words)
                settle()
                onNodeWithText("Cancel").assertIsDisplayed()
                onNodeWithText("Save").assertIsDisplayed().performClick()
                settle()
            }
        }
    }

    private fun DesktopComposeUiTest.settle() = mainClock.advanceTimeBy(1_000)

    private companion object {
        /** The largest and the smallest iPhone's screen, and what the keyboard leaves of the smallest. */
        val ROOMS = listOf(440 to 956, 375 to 667, 375 to 340)
    }
}
