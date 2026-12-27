package com.coder.app

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** @author long */
class ThemeSwitchInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun themeCanSwitchAndSurviveActivityRecreation() {
        chooseTheme("theme-darcula")
        composeRule.onNodeWithTag("theme-selector").assertTextContains("Darcula 暗色")

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme-selector").assertTextContains("Darcula 暗色")

        chooseTheme("theme-high_contrast_light")
        composeRule.onNodeWithTag("theme-selector").assertTextContains("高对比亮色")
    }

    @Test
    fun gitCloneDialogUsesActiveDarkTheme() {
        chooseTheme("theme-darcula")
        composeRule.onNodeWithTag("navigation-home").performClick()
        composeRule.onNodeWithText("从 Git 克隆").performClick()
        composeRule.onNodeWithTag("git-clone-dialog").assertIsDisplayed()

        // 抽样弹窗顶部空白表面，防止弹窗漂出主题树后在暗色页面回退成默认亮色。 @author long
        val pixels = composeRule.onNodeWithTag("git-clone-dialog").captureToImage().toPixelMap()
        val surfaceColor = pixels[pixels.width / 2, 8]
        assertTrue("Git 弹窗必须继承暗色主题", surfaceColor.luminance() < 0.35f)

        composeRule.onNodeWithTag("git-clone-cancel").performClick()
        chooseTheme("theme-high_contrast_light")
    }

    /** 主题切换已收纳到设置，测试也走用户可见的正式入口，避免依赖已删除的首页快捷按钮。 @author long */
    private fun chooseTheme(optionTag: String) {
        composeRule.onNodeWithTag("navigation-settings").performClick()
        composeRule.onNodeWithTag("settings-category-appearance").performClick()
        composeRule.onNodeWithTag("theme-selector").performClick()
        composeRule.onNodeWithTag(optionTag).performClick()
    }
}
