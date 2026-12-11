package com.example

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.components.CapsuleStepperButton
import com.example.ui.components.HeaderCapsuleShape
import com.example.ui.components.iconCapsuleHeight
import com.example.ui.components.iconCapsuleWidth
import com.example.ui.components.unifiedButtonShape
import com.example.ui.theme.TrainPilotTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** V1 ikon-kapszula: léptető/+/X egy forma, 58x40 látható, legalább 48 dp magas érintési cél. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconCapsuleRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun roundedRectangleButtonRequestsBecomeTheCapsuleButOtherShapesStay() {
        assertSame(HeaderCapsuleShape, unifiedButtonShape(RoundedCornerShape(14.dp)))
        assertSame(HeaderCapsuleShape, unifiedButtonShape(RoundedCornerShape(10.dp)))
        assertSame(RectangleShape, unifiedButtonShape(RectangleShape))
    }

    @Test fun capsuleSizesAreTenPercentBelowTheApprovedV1AndNeverBelowTheTouchTarget() {
        assertEquals(58.dp, iconCapsuleWidth(glass = false))
        assertEquals(40.dp, iconCapsuleHeight(glass = false))
        assertEquals(48.dp, iconCapsuleWidth(glass = true))
        assertEquals(28.dp, iconCapsuleHeight(glass = true))
    }

    @Test fun flatStepperButtonsShareOneFrameAndKeepA48dpTouchHeight() {
        var minus = 0
        var plus = 0
        compose.setContent { TrainPilotTheme {
            Row {
                CapsuleStepperButton({ minus++ }, Icons.Default.Remove, "Csökkentés", "cap_minus", filled = false)
                CapsuleStepperButton({ plus++ }, Icons.Default.Add, "Növelés", "cap_plus", filled = true)
            }
        } }
        listOf("cap_minus", "cap_plus").forEach {
            compose.onNodeWithTag(it).assertWidthIsEqualTo(58.dp).assertHeightIsEqualTo(48.dp)
        }
        compose.onNodeWithTag("cap_minus").performClick()
        compose.onNodeWithTag("cap_plus").performClick()
        compose.runOnIdle { assertEquals(1, minus); assertEquals(1, plus) }
    }
}
