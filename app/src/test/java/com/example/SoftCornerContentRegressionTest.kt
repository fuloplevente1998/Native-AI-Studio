package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TrainPilotTheme
import com.repforge.app.ui.theme.SoftCorner
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import com.repforge.app.ui.theme.trainPilotClickable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.7.4 device report: a padding-less clickable row (Coach advice list) lost the first letters to the growing soft corner. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SoftCornerContentRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun contentSafeShapeKeepsTheLegacyFixedRadius() {
        val safe = SoftShape(10.dp).contentSafeShape() as RoundedCornerShape
        assertTrue(safe.topStart !is SoftCorner)
        assertEquals(RoundedCornerShape(10.dp), safe)
        val plain = RoundedCornerShape(12.dp)
        assertTrue(plain.contentSafeShape() === plain)
    }

    @Test fun paddinglessClickableRowKeepsItsLeftEdgeContent() {
        var host: View? = null
        compose.setContent { TrainPilotTheme {
            val view = LocalView.current
            SideEffect { host = view }
            Box(Modifier.size(300.dp, 100.dp).background(Color.White)) {
                Box(Modifier.fillMaxWidth().height(62.dp).trainPilotClickable(SoftShape(10.dp)) {}.background(Color.Red))
            }
        } }
        compose.waitForIdle()
        val bitmap = compose.runOnIdle {
            val view = requireNotNull(host)
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        val pixels = bitmap.asImageBitmap().toPixelMap()
        // 3 dp from the left edge and 10 dp from the top is inside a 10 dp corner but outside a grown 26 dp corner.
        assertEquals(Color.Red.toArgb(), pixels[3, 10].toArgb())
    }
}
