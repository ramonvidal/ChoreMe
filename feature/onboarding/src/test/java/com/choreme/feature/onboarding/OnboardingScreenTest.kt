package com.choreme.feature.onboarding

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choreme.core.model.session.SessionState
import com.choreme.core.ui.ActionState
import com.choreme.core.ui.theme.ChoreMeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The first screen a new family sees: creating a family, asking to join, and what kids can't do. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en-w411dp-h1100dp")
class OnboardingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val created = mutableListOf<Pair<String, String>>()
    private val joined = mutableListOf<Triple<String, String, Boolean>>()

    private fun show(isKid: Boolean, name: String = "Ramon", state: ActionState = ActionState()) {
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                Surface {
                    OnboardingContent(
                        SessionState.NoFamily(isKid = isKid, suggestedName = name, requestDeclined = false),
                        state,
                        OnboardingActions(
                            createFamily = { family, you -> created += family to you },
                            join = { code, you, asKid -> joined += Triple(code, you, asKid) },
                        ),
                    )
                }
            }
        }
    }

    @Test
    fun `a parent creates a family with its name and their own`() {
        show(isKid = false)
        compose.onNodeWithText("Family name").performTextInput("The Vidals")
        compose.onNodeWithText("Create family").performScrollTo().performClick()
        assertEquals(listOf("The Vidals" to "Ramon"), created)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/onboarding-parent.png")
    }

    @Test
    fun `a parent can ask to join, as a kid if they tick the box`() {
        show(isKid = false)
        compose.onNodeWithText("Invite code").performScrollTo().performTextInput("ABC234")
        compose.onNodeWithText("I'm a kid").performScrollTo().performClick()
        compose.onNodeWithText("Ask to join").performScrollTo().performClick()
        assertEquals(listOf(Triple("ABC234", "Ramon", true)), joined)
    }

    @Test
    fun `a kid only sees asking to join, and always joins as a kid`() {
        show(isKid = true, name = "")
        compose.onAllNodesWithText("Create family").assertCountEquals(0)
        compose.onAllNodesWithText("I'm a kid").assertCountEquals(0)
        compose.onNodeWithText("Your name").performTextReplacement("Leo")
        compose.onNodeWithText("Invite code").performScrollTo().performTextInput("ABC234")
        compose.onNodeWithText("Ask to join").performScrollTo().performClick()
        assertEquals(listOf(Triple("ABC234", "Leo", true)), joined)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/onboarding-kid.png")
    }

    @Test
    fun `while busy the buttons wait`() {
        show(isKid = false, state = ActionState(busy = true))
        compose.onNodeWithText("Family name").performTextInput("The Vidals")
        compose.onNodeWithText("Create family").performScrollTo().performClick()
        assertEquals(emptyList<Pair<String, String>>(), created)
    }
}
