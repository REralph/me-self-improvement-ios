package icon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

/** Draws the app's icon at the 1024 pixels Apple asks for: a full square with no see-through part (the phone rounds the corners itself). */
class IconTest {
    @OptIn(InternalComposeUiApi::class)
    @Test fun theIconIsDrawnAtAppleSize() {
        // The picture is a 432 px layer of which the middle 288 px are the icon.
        val scene = ImageComposeScene(SIDE, SIDE, Density(1f)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0A1328)), contentAlignment = Alignment.Center) {
                Box(Modifier.requiredSize(ICON_ART_SIZE.dp).scale(SIDE / 288f)) { MeIconForeground() }
            }
        }
        val drawn = try {
            scene.render(0L)
            ImageIO.read(ByteArrayInputStream(scene.render(100_000_000L).encodeToData()!!.bytes))
        } finally {
            scene.close()
        }
        val solid = BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB).apply { createGraphics().apply { drawImage(drawn, 0, 0, null); dispose() } }
        val file = File(System.getProperty("me.pictures"), "icon.png").also { it.parentFile.mkdirs() }
        ImageIO.write(solid, "png", file)
        assertEquals(SIDE to SIDE, solid.width to solid.height)
    }

    private companion object {
        const val SIDE = 1024
    }
}
