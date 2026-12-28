import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.unit.Density
import com.example.a2.data.AppDatabase
import com.example.a2.data.CalendarInformationSettingsRepository
import java.io.File
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import me.Files
import me.MeApp
import me.MeApplication
import me.Sample
import me.Tab
import org.jetbrains.skia.EncodedImageFormat

/** Draws each tab, full of made-up records, at the size of an iPhone screen: a look at the layout without a Mac. */
class PicturesTest {
    @OptIn(InternalComposeUiApi::class)
    @Test fun everyTabDraws() {
        Files.useSampleFolder()
        SharedPreferences.forgetAll()
        AppDatabase.reopen()
        runBlocking { Sample.fill(MeApplication) }
        for (tab in Tab.entries) draw(tab.name.lowercase()) { MeApp(tab, animate = false) }
        draw("vitality") { MeApp(vitality = true, animate = false) }
        CalendarInformationSettingsRepository.getInstance(MeApplication).update { it.copy(upcomingExpanded = false, supplementsExpanded = true) }
        draw("schedulers") { MeApp(animate = false) }
    }

    private fun <T> onMainThread(work: () -> T): T {
        var answer: Result<T>? = null
        SwingUtilities.invokeAndWait { answer = runCatching(work) }
        return answer!!.getOrThrow()
    }

    private fun draw(name: String, content: @Composable () -> Unit) {
        val scene = onMainThread { ImageComposeScene(width = 393 * 3, height = 852 * 3, density = Density(3f), content = content) }
        try {
            // Long enough for the flows to be read and the first effects to settle.
            for (frame in 0..60) {
                onMainThread { scene.render(frame * 50_000_000L) }
                Thread.sleep(20)
            }
            val png = onMainThread { scene.render(3_100_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes }
            val file = File(System.getProperty("me.pictures"), "$name.png").also { it.parentFile.mkdirs() }
            file.writeBytes(png)
            assertTrue(png.size > 20_000, "$name is empty")
        } finally {
            onMainThread { scene.close() }
        }
    }
}
