package com.unitconverter.rust.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.unitconverter.rust.data.PreviewConverterRepository
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [ConverterContent]. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    val vm = MainScreenViewModel(PreviewConverterRepository())
    composeTestRule.setContent {
      ConverterContent(
        state = vm.uiState.value,
        onSelectCategory = {},
        onInputChange = {},
        onToggleSign = {},
        onClearInput = {},
        onSelectFromUnit = {},
        onSelectToUnit = {},
        onSwapUnits = {},
        onCopyText = { _, _ -> },
      )
    }
  }

  @Test
  fun converterScreen_displaysHeaderAndCategories() {
    composeTestRule.onNodeWithText("Length").assertExists()
    composeTestRule.onNodeWithText("From").assertExists()
    composeTestRule.onNodeWithText("To").assertExists()
  }
}
