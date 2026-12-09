package com.serranoie.app.minus.presentation.ui.theme.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test

class SwipeActionsReleaseTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var edits = 0
    private var deletes = 0

    private fun setContent() {
        composeTestRule.setContent {
            MinusTheme {
                SwipeActions(
                    modifier = Modifier.fillMaxWidth(),
                    startActionsConfig = SwipeActionsConfig(
                        threshold = 0.25f,
                        icon = Icons.Default.Edit,
                        iconTint = Color.White,
                        background = Color.Blue,
                        backgroundActive = Color.Blue,
                        stayDismissed = false,
                        onDismiss = { edits++ },
                    ),
                    endActionsConfig = SwipeActionsConfig(
                        threshold = 0.25f,
                        icon = Icons.Default.Delete,
                        iconTint = Color.White,
                        background = Color.Red,
                        backgroundActive = Color.Red,
                        stayDismissed = true,
                        onDismiss = { deletes++ },
                    ),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .testTag(ROW_TAG)
                    )
                }
            }
        }
    }

    @Test
    fun deleteSwipe_doesNotFireUntilFingerLifts() {
        setContent()

        composeTestRule.onNodeWithTag(ROW_TAG).performTouchInput {
            down(centerLeft)
            repeat(10) { moveBy(Offset(width * 0.07f, 0f)) }
        }
        composeTestRule.waitForIdle()
        assertThat(deletes).isEqualTo(0)

        composeTestRule.onNodeWithTag(ROW_TAG).performTouchInput { up() }
        composeTestRule.waitForIdle()
        assertThat(deletes).isEqualTo(1)
        assertThat(edits).isEqualTo(0)
    }

    @Test
    fun editSwipe_doesNotFireUntilFingerLifts() {
        setContent()

        composeTestRule.onNodeWithTag(ROW_TAG).performTouchInput {
            down(centerRight)
            repeat(10) { moveBy(Offset(-width * 0.07f, 0f)) }
        }
        composeTestRule.waitForIdle()
        assertThat(edits).isEqualTo(0)

        composeTestRule.onNodeWithTag(ROW_TAG).performTouchInput { up() }
        composeTestRule.waitForIdle()
        assertThat(edits).isEqualTo(1)
        assertThat(deletes).isEqualTo(0)
    }

    @Test
    fun swipeBelowThreshold_releasedWithoutFiring() {
        setContent()

        composeTestRule.onNodeWithTag(ROW_TAG).performTouchInput {
            down(centerLeft)
            repeat(5) { moveBy(Offset(width * 0.02f, 0f), delayMillis = 50) }
            advanceEventTime(300)
            up()
        }
        composeTestRule.waitForIdle()
        assertThat(deletes).isEqualTo(0)
        assertThat(edits).isEqualTo(0)
    }

    private companion object {
        const val ROW_TAG = "swipe_row"
    }
}
