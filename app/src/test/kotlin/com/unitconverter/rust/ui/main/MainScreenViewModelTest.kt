package com.unitconverter.rust.ui.main

import com.unitconverter.rust.data.InMemoryPreferencesStore
import com.unitconverter.rust.data.PreviewConverterRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.unit_converter_core.NotationMode

class MainScreenViewModelTest {
  @Test
  fun initialState_loadsDefaultCategoryFavoritesAndComputesConversion() {
    val prefs = InMemoryPreferencesStore(initialFavorites = listOf("km:mi"))
    val viewModel =
      MainScreenViewModel(PreviewConverterRepository(), prefs, autoHistoryDebounceMs = 0L)
    val state = viewModel.uiState.value

    assertEquals("Length", state.selectedCategory?.name)
    assertEquals("km", state.fromUnit?.id)
    assertEquals("mi", state.toUnit?.id)
    assertTrue(state.isCurrentPairFavorite)
    assertEquals(1, state.favorites.size)
    assertNotNull(state.primaryResult)
    assertNull(state.errorMessage)
  }

  @Test
  fun swapUnits_reversesDirectionAndRecomputes() {
    val viewModel =
      MainScreenViewModel(
        PreviewConverterRepository(),
        InMemoryPreferencesStore(),
        autoHistoryDebounceMs = 0L,
      )
    viewModel.updateInput("10")
    viewModel.swapUnits()

    val state = viewModel.uiState.value
    assertEquals("mi", state.fromUnit?.id)
    assertEquals("km", state.toUnit?.id)
    assertNotNull(state.primaryResult)
    assertEquals(16.09344, state.primaryResult!!.outputValue, 1e-4)
  }

  @Test
  fun toggleAndApplyFavorites_persistsInPreferencesStore() {
    val prefs = InMemoryPreferencesStore(initialFavorites = emptyList())
    val viewModel =
      MainScreenViewModel(PreviewConverterRepository(), prefs, autoHistoryDebounceMs = 0L)

    assertFalse(viewModel.uiState.value.isCurrentPairFavorite)
    viewModel.toggleCurrentFavorite()
    assertTrue(viewModel.uiState.value.isCurrentPairFavorite)
    assertEquals(listOf("km:mi"), prefs.loadFavoriteKeys())

    val meter = viewModel.uiState.value.availableUnits.first { it.id == "m" }
    val foot = viewModel.uiState.value.availableUnits.first { it.id == "ft" }
    viewModel.selectFromUnit(meter)
    viewModel.selectToUnit(foot)
    assertFalse(viewModel.uiState.value.isCurrentPairFavorite)

    val savedFav = viewModel.uiState.value.favorites.first { it.key == "km:mi" }
    viewModel.applyFavorite(savedFav)
    assertEquals("km", viewModel.uiState.value.fromUnit?.id)
    assertEquals("mi", viewModel.uiState.value.toUnit?.id)
    assertTrue(viewModel.uiState.value.isCurrentPairFavorite)
  }

  @Test
  fun customPrecisionControls_reformatsOutputAndPersists() {
    val prefs = InMemoryPreferencesStore()
    val viewModel =
      MainScreenViewModel(PreviewConverterRepository(), prefs, autoHistoryDebounceMs = 0L)

    viewModel.updateNotation(NotationMode.FIXED)
    viewModel.updateMaxDecimals(2)
    assertEquals("0.62", viewModel.uiState.value.primaryResult?.formattedOutput)
    assertEquals(NotationMode.FIXED, prefs.loadFormatOptions().notation)
    assertEquals(2, prefs.loadFormatOptions().maxDecimals.toInt())
  }

  @Test
  fun conversionHistory_recordsDeduplicatesRestoresDeletesAndClears() {
    val prefs = InMemoryPreferencesStore()
    var fakeTime = 1_700_000_000_000L
    val viewModel =
      MainScreenViewModel(
        repository = PreviewConverterRepository(),
        preferencesStore = prefs,
        autoHistoryDebounceMs = 0L,
        clockMillis = { fakeTime++ },
      )

    viewModel.updateInput("42")
    viewModel.recordCurrentConversion()
    assertEquals(1, viewModel.uiState.value.history.size)
    assertEquals("42", viewModel.uiState.value.history.first().inputText)

    // Recording identical conversion deduplicates instead of piling up duplicates
    viewModel.recordCurrentConversion()
    assertEquals(1, viewModel.uiState.value.history.size)

    // Record a second distinct conversion (m -> ft)
    val meter = viewModel.uiState.value.availableUnits.first { it.id == "m" }
    val foot = viewModel.uiState.value.availableUnits.first { it.id == "ft" }
    viewModel.selectFromUnit(meter)
    viewModel.selectToUnit(foot)
    viewModel.updateInput("10")
    viewModel.recordCurrentConversion()
    assertEquals(2, viewModel.uiState.value.history.size)
    assertEquals(2, prefs.loadHistory().size)

    // Restore the earlier 42 km -> mi entry
    val olderEntry = viewModel.uiState.value.history.last()
    viewModel.restoreHistoryEntry(olderEntry)
    assertEquals("km", viewModel.uiState.value.fromUnit?.id)
    assertEquals("mi", viewModel.uiState.value.toUnit?.id)
    assertEquals("42", viewModel.uiState.value.inputText)

    // Delete single entry and then clear remaining history
    viewModel.deleteHistoryEntry(olderEntry.id)
    assertEquals(1, viewModel.uiState.value.history.size)

    viewModel.clearHistory()
    assertTrue(viewModel.uiState.value.history.isEmpty())
    assertTrue(prefs.loadHistory().isEmpty())
  }

  @Test
  fun invalidInput_setsFriendlyErrorMessage() {
    val viewModel =
      MainScreenViewModel(
        PreviewConverterRepository(),
        InMemoryPreferencesStore(),
        autoHistoryDebounceMs = 0L,
      )
    viewModel.updateInput("abc")

    val state = viewModel.uiState.value
    assertNull(state.primaryResult)
    assertNotNull(state.errorMessage)
  }
}
