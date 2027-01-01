package com.lunchquest.app

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Material 3 draws the tab bar and sheets in surfaceContainer*, dark unless MobTheme sets them. */
class ThemeSurfaceRolesTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aLightThemeHasLightContainers() {
        lateinit var scheme: ColorScheme
        composeTestRule.setContent {
            MobTheme(mapOf("primary" to 0xFFC2410C, "surface" to 0xFFFFFFFF)) { scheme = MaterialTheme.colorScheme }
        }
        composeTestRule.waitForIdle()

        val containers = with(scheme) {
            listOf(
                surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
                surfaceContainerHigh, surfaceContainerHighest,
            )
        }
        assertTrue("$containers", containers.all { it.luminance() > 0.5f })
    }
}
