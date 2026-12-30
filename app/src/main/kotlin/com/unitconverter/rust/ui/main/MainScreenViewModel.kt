package com.unitconverter.rust.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unitconverter.rust.data.ConversionHistoryEntry
import com.unitconverter.rust.data.ConverterRepository
import com.unitconverter.rust.data.InMemoryPreferencesStore
import com.unitconverter.rust.data.UserPreferencesStore
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uniffi.unit_converter_core.CategoryInfo
import uniffi.unit_converter_core.ConversionException
import uniffi.unit_converter_core.ConversionResult
import uniffi.unit_converter_core.FavoritePairInfo
import uniffi.unit_converter_core.FormatOptions
import uniffi.unit_converter_core.NotationMode
import uniffi.unit_converter_core.UnitInfo

enum class BottomSectionTab {
  ALL_UNITS,
  HISTORY,
}

data class ConverterUiState(
  val categories: List<CategoryInfo> = emptyList(),
  val selectedCategory: CategoryInfo? = null,
  val availableUnits: List<UnitInfo> = emptyList(),
  val fromUnit: UnitInfo? = null,
  val toUnit: UnitInfo? = null,
  val inputText: String = "1",
  val primaryResult: ConversionResult? = null,
  val allCategoryResults: List<ConversionResult> = emptyList(),
  val favorites: List<FavoritePairInfo> = emptyList(),
  val isCurrentPairFavorite: Boolean = false,
  val history: List<ConversionHistoryEntry> = emptyList(),
  val activeBottomTab: BottomSectionTab = BottomSectionTab.ALL_UNITS,
  val formatOptions: FormatOptions = UserPreferencesStore.DEFAULT_FORMAT_OPTIONS,
  val isPrecisionDialogOpen: Boolean = false,
  val precisionPreviewText: String = "1,609.344",
  val errorMessage: String? = null,
)

class MainScreenViewModel(
  private val repository: ConverterRepository,
  private val preferencesStore: UserPreferencesStore = InMemoryPreferencesStore(),
  private val autoHistoryDebounceMs: Long = 1_200L,
  private val clockMillis: () -> Long = System::currentTimeMillis,
) : ViewModel() {

  private val idCounter = AtomicLong(clockMillis())
  private var autoHistoryJob: Job? = null

  private val _uiState = MutableStateFlow(buildInitialState())
  val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

  private fun buildInitialState(): ConverterUiState {
    return try {
      val categories = repository.getCategories()
      val initialCategory = categories.firstOrNull() ?: return ConverterUiState()
      val savedOptions = preferencesStore.loadFormatOptions()
      val savedFavorites = repository.resolveFavoriteKeys(preferencesStore.loadFavoriteKeys())
      val savedHistory = preferencesStore.loadHistory()
      createCategoryState(
        categories = categories,
        categoryInfo = initialCategory,
        inputText = "1",
        favorites = savedFavorites,
        history = savedHistory,
        activeBottomTab = BottomSectionTab.ALL_UNITS,
        formatOptions = savedOptions,
        isPrecisionDialogOpen = false,
      )
    } catch (t: Throwable) {
      ConverterUiState(errorMessage = t.message ?: "Failed to initialize Rust conversion engine")
    }
  }

  private fun createCategoryState(
    categories: List<CategoryInfo>,
    categoryInfo: CategoryInfo,
    inputText: String,
    favorites: List<FavoritePairInfo>,
    history: List<ConversionHistoryEntry>,
    activeBottomTab: BottomSectionTab,
    formatOptions: FormatOptions,
    isPrecisionDialogOpen: Boolean,
    overrideFromUnitId: String? = null,
    overrideToUnitId: String? = null,
  ): ConverterUiState {
    val units = repository.getUnitsForCategory(categoryInfo.category)
    val targetFromId = overrideFromUnitId ?: categoryInfo.defaultFromUnitId
    val targetToId = overrideToUnitId ?: categoryInfo.defaultToUnitId
    val fromUnit = units.find { it.id == targetFromId } ?: units.firstOrNull()
    val toUnit = units.find { it.id == targetToId } ?: units.getOrNull(1) ?: fromUnit

    val base =
      ConverterUiState(
        categories = categories,
        selectedCategory = categoryInfo,
        availableUnits = units,
        fromUnit = fromUnit,
        toUnit = toUnit,
        inputText = inputText,
        favorites = favorites,
        history = history,
        activeBottomTab = activeBottomTab,
        formatOptions = formatOptions,
        isPrecisionDialogOpen = isPrecisionDialogOpen,
        precisionPreviewText = repository.formatSample(SAMPLE_PREVIEW_NUMBER, formatOptions),
      )
    return recompute(base)
  }

  fun selectCategory(categoryInfo: CategoryInfo) {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      if (current.selectedCategory?.category == categoryInfo.category) {
        current
      } else {
        val nextInput = current.inputText.ifBlank { "1" }
        createCategoryState(
          categories = current.categories,
          categoryInfo = categoryInfo,
          inputText = nextInput,
          favorites = current.favorites,
          history = current.history,
          activeBottomTab = current.activeBottomTab,
          formatOptions = current.formatOptions,
          isPrecisionDialogOpen = current.isPrecisionDialogOpen,
        )
      }
    }
  }

  fun updateInput(newText: String) {
    _uiState.update { current -> recompute(current.copy(inputText = newText)) }
    scheduleDebouncedHistoryCommit()
  }

  fun toggleSign() {
    _uiState.update { current ->
      val trimmed = current.inputText.trim()
      val toggled =
        when {
          trimmed.isEmpty() -> "-"
          trimmed.startsWith("-") -> trimmed.removePrefix("-")
          trimmed.startsWith("+") -> "-${trimmed.removePrefix("+")}"
          else -> "-$trimmed"
        }
      recompute(current.copy(inputText = toggled))
    }
    scheduleDebouncedHistoryCommit()
  }

  fun clearInput() {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      current.copy(
        inputText = "",
        primaryResult = null,
        allCategoryResults = emptyList(),
        errorMessage = null,
      )
    }
  }

  fun selectFromUnit(unit: UnitInfo) {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      val updated =
        if (current.toUnit?.id == unit.id) {
          current.copy(fromUnit = unit, toUnit = current.fromUnit)
        } else {
          current.copy(fromUnit = unit)
        }
      recompute(updated)
    }
  }

  fun selectToUnit(unit: UnitInfo) {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      val updated =
        if (current.fromUnit?.id == unit.id) {
          current.copy(toUnit = unit, fromUnit = current.toUnit)
        } else {
          current.copy(toUnit = unit)
        }
      recompute(updated)
    }
  }

  fun swapUnits() {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      val from = current.fromUnit ?: return@update current
      val to = current.toUnit ?: return@update current
      recompute(current.copy(fromUnit = to, toUnit = from))
    }
  }

  /** Immediately commits the active conversion to history (called on Done, Copy, Save, or debounce). */
  fun recordCurrentConversion() {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      val result = current.primaryResult ?: return@update current
      val categoryInfo = current.selectedCategory ?: return@update current
      val cleanInput = current.inputText.trim()
      if (cleanInput.isEmpty()) return@update current

      val formattedIn = repository.formatSample(result.inputValue, current.formatOptions)
      val candidate =
        ConversionHistoryEntry(
          id = idCounter.incrementAndGet(),
          timestampMillis = clockMillis(),
          category = categoryInfo.category,
          categoryName = categoryInfo.name,
          fromUnitId = result.fromUnit.id,
          fromUnitSymbol = result.fromUnit.symbol,
          toUnitId = result.toUnit.id,
          toUnitSymbol = result.toUnit.symbol,
          inputText = cleanInput,
          formattedInput = formattedIn,
          formattedOutput = result.formattedOutput,
          editableOutput = result.editableOutput,
        )

      // Deduplicate against existing identical conversion (move to top with fresh output/timestamp)
      val updatedHistory =
        (listOf(candidate) +
            current.history.filterNot { it.contentSignature() == candidate.contentSignature() })
          .take(UserPreferencesStore.MAX_HISTORY_ENTRIES)

      preferencesStore.saveHistory(updatedHistory)
      current.copy(history = updatedHistory)
    }
  }

  /** Restores a past conversion back into the active converter card. */
  fun restoreHistoryEntry(entry: ConversionHistoryEntry) {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      val matchingCategory =
        current.categories.find { it.category == entry.category } ?: return@update current
      createCategoryState(
        categories = current.categories,
        categoryInfo = matchingCategory,
        inputText = entry.inputText,
        favorites = current.favorites,
        history = current.history,
        activeBottomTab = current.activeBottomTab,
        formatOptions = current.formatOptions,
        isPrecisionDialogOpen = current.isPrecisionDialogOpen,
        overrideFromUnitId = entry.fromUnitId,
        overrideToUnitId = entry.toUnitId,
      )
    }
  }

  fun deleteHistoryEntry(id: Long) {
    _uiState.update { current ->
      val updatedHistory = current.history.filterNot { it.id == id }
      preferencesStore.saveHistory(updatedHistory)
      current.copy(history = updatedHistory)
    }
  }

  fun clearHistory() {
    _uiState.update { current ->
      preferencesStore.saveHistory(emptyList())
      current.copy(history = emptyList())
    }
  }

  fun selectBottomTab(tab: BottomSectionTab) {
    _uiState.update { it.copy(activeBottomTab = tab) }
  }

  private fun scheduleDebouncedHistoryCommit() {
    autoHistoryJob?.cancel()
    if (autoHistoryDebounceMs <= 0L) return
    val snapshot = _uiState.value
    if (snapshot.primaryResult == null || snapshot.inputText.isBlank()) return

    autoHistoryJob =
      viewModelScope.launch {
        delay(autoHistoryDebounceMs)
        recordCurrentConversion()
      }
  }

  fun toggleCurrentFavorite() {
    _uiState.update { current ->
      val from = current.fromUnit ?: return@update current
      val to = current.toUnit ?: return@update current
      val pairKey = "${from.id}:${to.id}"
      val exists = current.favorites.any { it.key == pairKey }

      val updatedFavorites =
        if (exists) {
          current.favorites.filterNot { it.key == pairKey }
        } else {
          val resolved = repository.resolveFavoritePair(from.id, to.id)
          if (resolved != null) current.favorites + resolved else current.favorites
        }

      preferencesStore.saveFavoriteKeys(updatedFavorites.map { it.key })
      current.copy(
        favorites = updatedFavorites,
        isCurrentPairFavorite = updatedFavorites.any { it.key == pairKey },
      )
    }
  }

  fun applyFavorite(favorite: FavoritePairInfo) {
    autoHistoryJob?.cancel()
    _uiState.update { current ->
      val matchingCategory =
        current.categories.find { it.category == favorite.category } ?: return@update current
      val nextInput = current.inputText.ifBlank { "1" }
      createCategoryState(
        categories = current.categories,
        categoryInfo = matchingCategory,
        inputText = nextInput,
        favorites = current.favorites,
        history = current.history,
        activeBottomTab = current.activeBottomTab,
        formatOptions = current.formatOptions,
        isPrecisionDialogOpen = current.isPrecisionDialogOpen,
        overrideFromUnitId = favorite.fromUnit.id,
        overrideToUnitId = favorite.toUnit.id,
      )
    }
  }

  fun removeFavorite(key: String) {
    _uiState.update { current ->
      val updatedFavorites = current.favorites.filterNot { it.key == key }
      preferencesStore.saveFavoriteKeys(updatedFavorites.map { it.key })
      val currentKey = currentPairKey(current.fromUnit, current.toUnit)
      current.copy(
        favorites = updatedFavorites,
        isCurrentPairFavorite = currentKey != null && updatedFavorites.any { it.key == currentKey },
      )
    }
  }

  fun openPrecisionDialog() {
    _uiState.update { it.copy(isPrecisionDialogOpen = true) }
  }

  fun closePrecisionDialog() {
    _uiState.update { it.copy(isPrecisionDialogOpen = false) }
  }

  fun updateNotation(notation: NotationMode) {
    applyFormatOptions(_uiState.value.formatOptions.copy(notation = notation))
  }

  fun updateMaxDecimals(decimals: Int) {
    val clamped = decimals.coerceIn(0, 10).toUByte()
    applyFormatOptions(_uiState.value.formatOptions.copy(maxDecimals = clamped))
  }

  fun updateUseGrouping(useGrouping: Boolean) {
    applyFormatOptions(_uiState.value.formatOptions.copy(useGrouping = useGrouping))
  }

  fun resetFormatOptions() {
    applyFormatOptions(UserPreferencesStore.DEFAULT_FORMAT_OPTIONS)
  }

  private fun applyFormatOptions(newOptions: FormatOptions) {
    preferencesStore.saveFormatOptions(newOptions)
    _uiState.update { current ->
      recompute(
        current.copy(
          formatOptions = newOptions,
          precisionPreviewText = repository.formatSample(SAMPLE_PREVIEW_NUMBER, newOptions),
        )
      )
    }
  }

  private fun currentPairKey(from: UnitInfo?, to: UnitInfo?): String? {
    if (from == null || to == null) return null
    return "${from.id}:${to.id}"
  }

  private fun recompute(state: ConverterUiState): ConverterUiState {
    val from = state.fromUnit ?: return state
    val to = state.toUnit ?: return state
    val activeKey = "${from.id}:${to.id}"
    val isFav = state.favorites.any { it.key == activeKey }
    val trimmed = state.inputText.trim()

    if (trimmed.isEmpty() || trimmed == "-" || trimmed == "." || trimmed == "-.") {
      return state.copy(
        primaryResult = null,
        allCategoryResults = emptyList(),
        isCurrentPairFavorite = isFav,
        errorMessage = null,
      )
    }

    return try {
      val primary = repository.parseAndConvert(trimmed, from.id, to.id, state.formatOptions)
      val allResults =
        repository.convertAllInCategory(primary.inputValue, from.id, state.formatOptions)
      state.copy(
        primaryResult = primary,
        allCategoryResults = allResults,
        isCurrentPairFavorite = isFav,
        errorMessage = null,
      )
    } catch (e: ConversionException.InvalidNumber) {
      state.copy(
        primaryResult = null,
        allCategoryResults = emptyList(),
        isCurrentPairFavorite = isFav,
        errorMessage = e.reason,
      )
    } catch (e: ConversionException) {
      state.copy(
        primaryResult = null,
        allCategoryResults = emptyList(),
        isCurrentPairFavorite = isFav,
        errorMessage = e.message,
      )
    } catch (t: Throwable) {
      state.copy(
        primaryResult = null,
        allCategoryResults = emptyList(),
        isCurrentPairFavorite = isFav,
        errorMessage = t.message ?: "Conversion error",
      )
    }
  }

  private companion object {
    const val SAMPLE_PREVIEW_NUMBER = 1609.344
  }
}
