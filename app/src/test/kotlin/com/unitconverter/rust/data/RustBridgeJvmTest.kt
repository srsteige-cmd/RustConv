package com.unitconverter.rust.data

import com.unitconverter.rust.ui.main.MainScreenViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.unit_converter_core.Category
import uniffi.unit_converter_core.NotationMode

/**
 * End-to-end JVM integration test executing the real Rust `unit_converter_core` native library
 * through the generated UniFFI Kotlin bindings and `RustConverterRepository`.
 */
class RustBridgeJvmTest {
  private val repository = RustConverterRepository()

  @Test
  fun rustCore_exposesAllTwelveCategories() {
    val categories = repository.getCategories()
    assertEquals(12, categories.size)
    assertTrue(categories.any { it.category == Category.TEMPERATURE })
    assertTrue(categories.any { it.category == Category.DIGITAL_STORAGE })
    assertTrue(categories.any { it.category == Category.PRESSURE })
  }

  @Test
  fun rustCore_viewModelEndToEndFavoritesPrecisionAndHistory() {
    val prefs = InMemoryPreferencesStore(initialFavorites = listOf("km:mi", "c:f", "GB:GiB"))
    val vm = MainScreenViewModel(repository, prefs, autoHistoryDebounceMs = 0L)

    // Jump directly to Celsius ⇄ Fahrenheit via pinned favorite and record to history
    val tempFavorite = vm.uiState.value.favorites.first { it.key == "c:f" }
    vm.applyFavorite(tempFavorite)
    vm.updateInput("-40")
    vm.recordCurrentConversion()

    val tempResult = vm.uiState.value.primaryResult!!
    assertEquals(-40.0, tempResult.outputValue, 1e-9)
    assertEquals("-40", tempResult.formattedOutput)
    assertEquals(1, vm.uiState.value.history.size)

    // Switch precision to Fixed 2 decimals -> "-40.00"
    vm.updateNotation(NotationMode.FIXED)
    vm.updateMaxDecimals(2)
    assertEquals("-40.00", vm.uiState.value.primaryResult?.formattedOutput)

    // Switch to Scientific 3 decimals on 1 mi -> m ("1.609e3")
    val lengthFavorite = vm.uiState.value.favorites.first { it.key == "km:mi" }
    vm.applyFavorite(lengthFavorite)
    vm.swapUnits()
    val meterUnit = vm.uiState.value.availableUnits.first { it.id == "m" }
    vm.selectToUnit(meterUnit)
    vm.updateInput("1")
    vm.updateNotation(NotationMode.SCIENTIFIC)
    vm.updateMaxDecimals(3)
    assertEquals("1.609e3", vm.uiState.value.primaryResult?.formattedOutput)

    // Reset formatting, switch to Digital Storage, record, then restore the -40 °C history entry
    vm.resetFormatOptions()
    val storageCategory =
      vm.uiState.value.categories.first { it.category == Category.DIGITAL_STORAGE }
    vm.selectCategory(storageCategory)
    vm.updateInput("1")
    val giBUnit = vm.uiState.value.availableUnits.first { it.id == "GiB" }
    val miBUnit = vm.uiState.value.availableUnits.first { it.id == "MiB" }
    vm.selectFromUnit(giBUnit)
    vm.selectToUnit(miBUnit)
    vm.recordCurrentConversion()

    assertEquals(2, vm.uiState.value.history.size)
    assertEquals("1,024", vm.uiState.value.primaryResult?.formattedOutput)

    val savedTempHistory = vm.uiState.value.history.first { it.category == Category.TEMPERATURE }
    vm.restoreHistoryEntry(savedTempHistory)
    assertEquals(Category.TEMPERATURE, vm.uiState.value.selectedCategory?.category)
    assertEquals("c", vm.uiState.value.fromUnit?.id)
    assertEquals("f", vm.uiState.value.toUnit?.id)
    assertEquals("-40", vm.uiState.value.inputText)
  }
}
