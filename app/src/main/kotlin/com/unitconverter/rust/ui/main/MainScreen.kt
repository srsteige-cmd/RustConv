package com.unitconverter.rust.ui.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.unitconverter.rust.R
import com.unitconverter.rust.data.ConversionHistoryEntry
import com.unitconverter.rust.data.InMemoryPreferencesStore
import com.unitconverter.rust.data.PreviewConverterRepository
import com.unitconverter.rust.data.RustConverterRepository
import com.unitconverter.rust.data.SharedPreferencesStore
import com.unitconverter.rust.ui.icons.ConverterIcons
import com.unitconverter.rust.ui.theme.UnitConverterTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import uniffi.unit_converter_core.CategoryInfo
import uniffi.unit_converter_core.ConversionResult
import uniffi.unit_converter_core.FavoritePairInfo
import uniffi.unit_converter_core.FormatOptions
import uniffi.unit_converter_core.NotationMode
import uniffi.unit_converter_core.UnitInfo

@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val viewModel: MainScreenViewModel = viewModel {
    MainScreenViewModel(
      repository = RustConverterRepository(),
      preferencesStore = SharedPreferencesStore(context),
    )
  }
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  ConverterContent(
    state = uiState,
    onSelectCategory = viewModel::selectCategory,
    onInputChange = viewModel::updateInput,
    onToggleSign = viewModel::toggleSign,
    onClearInput = viewModel::clearInput,
    onSelectFromUnit = viewModel::selectFromUnit,
    onSelectToUnit = viewModel::selectToUnit,
    onSwapUnits = viewModel::swapUnits,
    onToggleFavorite = viewModel::toggleCurrentFavorite,
    onApplyFavorite = viewModel::applyFavorite,
    onRemoveFavorite = viewModel::removeFavorite,
    onRecordHistory = viewModel::recordCurrentConversion,
    onRestoreHistoryEntry = viewModel::restoreHistoryEntry,
    onDeleteHistoryEntry = viewModel::deleteHistoryEntry,
    onClearHistory = viewModel::clearHistory,
    onSelectBottomTab = viewModel::selectBottomTab,
    onOpenPrecisionDialog = viewModel::openPrecisionDialog,
    onClosePrecisionDialog = viewModel::closePrecisionDialog,
    onUpdateNotation = viewModel::updateNotation,
    onUpdateMaxDecimals = viewModel::updateMaxDecimals,
    onUpdateUseGrouping = viewModel::updateUseGrouping,
    onResetFormatOptions = viewModel::resetFormatOptions,
    onCopyText = { label, value -> copyToClipboard(context, label, value) },
    modifier = modifier,
  )
}

private fun copyToClipboard(context: Context, label: String, value: String) {
  val clipboard = context.getSystemService(ClipboardManager::class.java)
  clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
}

private fun formatPrecisionBadge(options: FormatOptions): String {
  val modeShort =
    when (options.notation) {
      NotationMode.AUTO -> "Auto"
      NotationMode.FIXED -> "Fixed"
      NotationMode.SCIENTIFIC -> "Sci"
    }
  return "$modeShort • ${options.maxDecimals}d"
}

private fun formatTimestamp(timestampMillis: Long): String {
  if (timestampMillis <= 0L) return ""
  return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestampMillis))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConverterContent(
  state: ConverterUiState,
  onSelectCategory: (CategoryInfo) -> Unit,
  onInputChange: (String) -> Unit,
  onToggleSign: () -> Unit,
  onClearInput: () -> Unit,
  onSelectFromUnit: (UnitInfo) -> Unit,
  onSelectToUnit: (UnitInfo) -> Unit,
  onSwapUnits: () -> Unit,
  onToggleFavorite: () -> Unit = {},
  onApplyFavorite: (FavoritePairInfo) -> Unit = {},
  onRemoveFavorite: (String) -> Unit = {},
  onRecordHistory: () -> Unit = {},
  onRestoreHistoryEntry: (ConversionHistoryEntry) -> Unit = {},
  onDeleteHistoryEntry: (Long) -> Unit = {},
  onClearHistory: () -> Unit = {},
  onSelectBottomTab: (BottomSectionTab) -> Unit = {},
  onOpenPrecisionDialog: () -> Unit = {},
  onClosePrecisionDialog: () -> Unit = {},
  onUpdateNotation: (NotationMode) -> Unit = {},
  onUpdateMaxDecimals: (Int) -> Unit = {},
  onUpdateUseGrouping: (Boolean) -> Unit = {},
  onResetFormatOptions: () -> Unit = {},
  onCopyText: (String, String) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  if (state.isPrecisionDialogOpen) {
    PrecisionSettingsDialog(
      options = state.formatOptions,
      previewText = state.precisionPreviewText,
      onUpdateNotation = onUpdateNotation,
      onUpdateMaxDecimals = onUpdateMaxDecimals,
      onUpdateUseGrouping = onUpdateUseGrouping,
      onReset = onResetFormatOptions,
      onDismiss = onClosePrecisionDialog,
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(
        navigationIcon = {
          IconButton(
            onClick = {
              val nextTab =
                if (state.activeBottomTab == BottomSectionTab.HISTORY) {
                  BottomSectionTab.ALL_UNITS
                } else {
                  BottomSectionTab.HISTORY
                }
              onSelectBottomTab(nextTab)
            }
          ) {
            Icon(
              imageVector = ConverterIcons.History,
              contentDescription = "Toggle conversion history",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        },
        title = {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Rust Core • UniFFI",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
          }
        },
        actions = {
          AssistChip(
            onClick = onOpenPrecisionDialog,
            label = {
              Text(
                text = formatPrecisionBadge(state.formatOptions),
                style = MaterialTheme.typography.labelMedium,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = ConverterIcons.Tune,
                contentDescription = "Precision settings",
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.padding(end = 8.dp),
          )
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (state.favorites.isNotEmpty()) {
        item(key = "favorites_bar") {
          FavoritesChipsRow(
            favorites = state.favorites,
            activeFromId = state.fromUnit?.id,
            activeToId = state.toUnit?.id,
            onApplyFavorite = onApplyFavorite,
            onRemoveFavorite = onRemoveFavorite,
          )
        }
      }

      item(key = "category_chips") {
        CategoryChipsRow(
          categories = state.categories,
          selectedCategory = state.selectedCategory,
          onSelectCategory = onSelectCategory,
        )
      }

      item(key = "converter_card") {
        PrimaryConverterCard(
          state = state,
          onInputChange = onInputChange,
          onToggleSign = onToggleSign,
          onClearInput = onClearInput,
          onSelectFromUnit = onSelectFromUnit,
          onSelectToUnit = onSelectToUnit,
          onSwapUnits = onSwapUnits,
          onToggleFavorite = onToggleFavorite,
          onRecordHistory = onRecordHistory,
          onCopyText = onCopyText,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      item(key = "bottom_section_tabs") {
        BottomSectionHeader(
          categoryName = state.selectedCategory?.name ?: "Category",
          activeTab = state.activeBottomTab,
          historyCount = state.history.size,
          onSelectTab = onSelectBottomTab,
          onClearHistory = onClearHistory,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      when (state.activeBottomTab) {
        BottomSectionTab.ALL_UNITS -> {
          items(
            items = state.allCategoryResults,
            key = { result -> "unit_${result.toUnit.id}" },
          ) { result ->
            val isSelectedTarget = result.toUnit.id == state.toUnit?.id
            CategoryConversionRow(
              result = result,
              isSelectedTarget = isSelectedTarget,
              onClick = { onSelectToUnit(result.toUnit) },
              onCopy = {
                onCopyText(
                  "${result.toUnit.name} value",
                  "${result.editableOutput} ${result.toUnit.symbol}",
                )
              },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }

        BottomSectionTab.HISTORY -> {
          if (state.history.isEmpty()) {
            item(key = "history_empty_state") {
              EmptyHistoryCard(
                canSaveCurrent = state.primaryResult != null,
                onSaveCurrent = onRecordHistory,
                modifier = Modifier.padding(horizontal = 16.dp),
              )
            }
          } else {
            items(
              items = state.history,
              key = { entry -> "history_${entry.id}" },
            ) { entry ->
              HistoryEntryRow(
                entry = entry,
                onRestore = { onRestoreHistoryEntry(entry) },
                onCopy = {
                  onCopyText(
                    "Conversion history result",
                    "${entry.editableOutput} ${entry.toUnitSymbol}",
                  )
                },
                onDelete = { onDeleteHistoryEntry(entry.id) },
                modifier = Modifier.padding(horizontal = 16.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BottomSectionHeader(
  categoryName: String,
  activeTab: BottomSectionTab,
  historyCount: Int,
  onSelectTab: (BottomSectionTab) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(top = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = activeTab == BottomSectionTab.ALL_UNITS,
        onClick = { onSelectTab(BottomSectionTab.ALL_UNITS) },
        label = {
          Text(
            text = "All $categoryName Units",
            fontWeight =
              if (activeTab == BottomSectionTab.ALL_UNITS) FontWeight.SemiBold else FontWeight.Normal,
          )
        },
      )

      val historyLabel = if (historyCount > 0) "History ($historyCount)" else "History"
      FilterChip(
        selected = activeTab == BottomSectionTab.HISTORY,
        onClick = { onSelectTab(BottomSectionTab.HISTORY) },
        leadingIcon = {
          Icon(
            imageVector = ConverterIcons.History,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        label = {
          Text(
            text = historyLabel,
            fontWeight =
              if (activeTab == BottomSectionTab.HISTORY) FontWeight.SemiBold else FontWeight.Normal,
          )
        },
      )
    }

    if (activeTab == BottomSectionTab.HISTORY && historyCount > 0) {
      TextButton(
        onClick = onClearHistory,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
      ) {
        Icon(
          imageVector = ConverterIcons.DeleteOutline,
          contentDescription = "Clear all history",
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Clear", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
private fun EmptyHistoryCard(
  canSaveCurrent: Boolean,
  onSaveCurrent: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = ConverterIcons.History,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp),
      )
      Text(
        text = "No conversion history yet",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text =
          "Conversions are saved automatically after you type, press Done, copy a result, or tap the save-history icon.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (canSaveCurrent) {
        Spacer(modifier = Modifier.height(4.dp))
        FilledTonalButton(onClick = onSaveCurrent) {
          Text("Save Current Conversion")
        }
      }
    }
  }
}

@Composable
private fun HistoryEntryRow(
  entry: ConversionHistoryEntry,
  onRestore: () -> Unit,
  onCopy: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedCard(
    modifier = modifier.fillMaxWidth().clickable(onClick = onRestore),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text =
            "${entry.formattedInput} ${entry.fromUnitSymbol} → ${entry.formattedOutput} ${entry.toUnitSymbol}",
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val timeText = formatTimestamp(entry.timestampMillis)
        val subtitle =
          if (timeText.isNotEmpty()) "${entry.categoryName} • $timeText" else entry.categoryName
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onCopy) {
          Icon(
            imageVector = ConverterIcons.ContentCopy,
            contentDescription = "Copy history result",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = ConverterIcons.Clear,
            contentDescription = "Delete history entry",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun FavoritesChipsRow(
  favorites: List<FavoritePairInfo>,
  activeFromId: String?,
  activeToId: String?,
  onApplyFavorite: (FavoritePairInfo) -> Unit,
  onRemoveFavorite: (String) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
    Text(
      text = "Pinned Favorites",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 20.dp),
    )
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(items = favorites, key = { it.key }) { fav ->
        val isActive = fav.fromUnit.id == activeFromId && fav.toUnit.id == activeToId
        InputChip(
          selected = isActive,
          onClick = { onApplyFavorite(fav) },
          leadingIcon = {
            Icon(
              imageVector = ConverterIcons.StarFilled,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
          },
          label = {
            Text(
              text = fav.label,
              fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            )
          },
          trailingIcon = {
            Icon(
              imageVector = ConverterIcons.Clear,
              contentDescription = "Unpin ${fav.label}",
              modifier =
                Modifier.size(16.dp).clickable {
                  onRemoveFavorite(fav.key)
                },
            )
          },
        )
      }
    }
  }
}

@Composable
private fun CategoryChipsRow(
  categories: List<CategoryInfo>,
  selectedCategory: CategoryInfo?,
  onSelectCategory: (CategoryInfo) -> Unit,
) {
  LazyRow(
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(items = categories, key = { it.category.name }) { categoryInfo ->
      val selected = categoryInfo.category == selectedCategory?.category
      FilterChip(
        selected = selected,
        onClick = { onSelectCategory(categoryInfo) },
        label = {
          Text(
            text = categoryInfo.name,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
          )
        },
      )
    }
  }
}

@Composable
private fun PrimaryConverterCard(
  state: ConverterUiState,
  onInputChange: (String) -> Unit,
  onToggleSign: () -> Unit,
  onClearInput: () -> Unit,
  onSelectFromUnit: (UnitInfo) -> Unit,
  onSelectToUnit: (UnitInfo) -> Unit,
  onSwapUnits: () -> Unit,
  onToggleFavorite: () -> Unit,
  onRecordHistory: () -> Unit,
  onCopyText: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current

  ElevatedCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // FROM section + Favorite Star Toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "From",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        TextButton(
          onClick = onToggleFavorite,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
        ) {
          Icon(
            imageVector =
              if (state.isCurrentPairFavorite) {
                ConverterIcons.StarFilled
              } else {
                ConverterIcons.StarOutline
              },
            contentDescription =
              if (state.isCurrentPairFavorite) {
                "Unpin favorite conversion pair"
              } else {
                "Pin favorite conversion pair"
              },
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (state.isCurrentPairFavorite) "Pinned" else "Pin pair",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      UnitSelectorDropdown(
        selectedUnit = state.fromUnit,
        units = state.availableUnits,
        onSelectUnit = onSelectFromUnit,
        label = "Select source unit",
      )

      OutlinedTextField(
        value = state.inputText,
        onValueChange = onInputChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = {
          val unitLabel = state.fromUnit?.let { "${it.name} (${it.symbol})" } ?: "Value"
          Text(unitLabel)
        },
        leadingIcon = {
          TextButton(
            onClick = onToggleSign,
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier =
              Modifier.semantics { contentDescription = "Toggle positive or negative sign" },
          ) {
            Text("±", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
        },
        trailingIcon = {
          if (state.inputText.isNotEmpty()) {
            IconButton(onClick = onClearInput) {
              Icon(
                imageVector = ConverterIcons.Clear,
                contentDescription = "Clear value",
              )
            }
          }
        },
        isError = state.errorMessage != null,
        supportingText =
          state.errorMessage?.let { msg ->
            { Text(text = msg, color = MaterialTheme.colorScheme.error) }
          },
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
          ),
        keyboardActions =
          KeyboardActions(
            onDone = {
              onRecordHistory()
              focusManager.clearFocus()
            }
          ),
      )

      // Swap button + Formula pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text =
              state.primaryResult?.formulaSummary ?: state.selectedCategory?.subtitle.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        FilledTonalIconButton(onClick = onSwapUnits) {
          Icon(
            imageVector = ConverterIcons.SwapVert,
            contentDescription = "Swap units",
          )
        }
      }

      // TO section
      Text(
        text = "To",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      UnitSelectorDropdown(
        selectedUnit = state.toUnit,
        units = state.availableUnits,
        onSelectUnit = onSelectToUnit,
        label = "Select target unit",
      )

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            val displayValue = state.primaryResult?.formattedOutput ?: "—"
            val symbol = state.toUnit?.symbol.orEmpty()
            Text(
              text = if (state.primaryResult != null) "$displayValue $symbol" else displayValue,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            state.toUnit?.let { unit ->
              Text(
                text = unit.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          state.primaryResult?.let { res ->
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = onRecordHistory) {
                Icon(
                  imageVector = ConverterIcons.History,
                  contentDescription = "Save to conversion history",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  onRecordHistory()
                  onCopyText("Converted value", res.editableOutput)
                },
              ) {
                Icon(
                  imageVector = ConverterIcons.ContentCopy,
                  contentDescription = "Copy converted value",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrecisionSettingsDialog(
  options: FormatOptions,
  previewText: String,
  onUpdateNotation: (NotationMode) -> Unit,
  onUpdateMaxDecimals: (Int) -> Unit,
  onUpdateUseGrouping: (Boolean) -> Unit,
  onReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  val decimalChoices = listOf(0, 2, 3, 4, 6, 8)
  val notationItems =
    listOf(
      NotationMode.AUTO to "Auto",
      NotationMode.FIXED to "Fixed",
      NotationMode.SCIENTIFIC to "Scientific",
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "Precision & Formatting",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Number Notation",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            notationItems.forEach { (mode, label) ->
              FilterChip(
                selected = options.notation == mode,
                onClick = { onUpdateNotation(mode) },
                label = { Text(label) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text =
              if (options.notation == NotationMode.AUTO) {
                "Max Decimal Places"
              } else {
                "Decimal Places"
              },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            decimalChoices.forEach { count ->
              FilterChip(
                selected = options.maxDecimals.toInt() == count,
                onClick = { onUpdateMaxDecimals(count) },
                label = { Text(count.toString()) },
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Thousands Separator",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "Group digits with commas (1,609.34)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = options.useGrouping,
            onCheckedChange = onUpdateUseGrouping,
            enabled = options.notation != NotationMode.SCIENTIFIC,
          )
        }

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Preview (1 mi in m)",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = "$previewText m",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onReset) {
        Text("Reset")
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done")
      }
    },
  )
}

@Composable
private fun UnitSelectorDropdown(
  selectedUnit: UnitInfo?,
  units: List<UnitInfo>,
  onSelectUnit: (UnitInfo) -> Unit,
  label: String,
) {
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxWidth()) {
    OutlinedButton(
      onClick = { expanded = true },
      modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text =
            selectedUnit?.let { "${it.name} (${it.symbol})" }
              ?: "Select unit",
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = ConverterIcons.ArrowDropDown,
          contentDescription = null,
        )
      }
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      units.forEach { unit ->
        DropdownMenuItem(
          text = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(text = unit.name, style = MaterialTheme.typography.bodyMedium)
              Spacer(modifier = Modifier.width(16.dp))
              Text(
                text = unit.symbol,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          },
          onClick = {
            expanded = false
            onSelectUnit(unit)
          },
        )
      }
    }
  }
}

@Composable
private fun CategoryConversionRow(
  result: ConversionResult,
  isSelectedTarget: Boolean,
  onClick: () -> Unit,
  onCopy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val border =
    if (isSelectedTarget) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

  OutlinedCard(
    modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    border = border,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = result.toUnit.name,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = if (isSelectedTarget) FontWeight.SemiBold else FontWeight.Normal,
        )
        Text(
          text = result.toUnit.symbol,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "${result.formattedOutput} ${result.toUnit.symbol}",
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isSelectedTarget) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurface
            },
        )
        IconButton(onClick = onCopy) {
          Icon(
            imageVector = ConverterIcons.ContentCopy,
            contentDescription = "Copy ${result.toUnit.name}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainScreenPreview() {
  val previewRepo = remember { PreviewConverterRepository() }
  val previewPrefs = remember { InMemoryPreferencesStore(listOf("km:mi", "m:ft")) }
  val previewVm = remember { MainScreenViewModel(previewRepo, previewPrefs, autoHistoryDebounceMs = 0L) }
  val state by previewVm.uiState.collectAsStateWithLifecycle()
  UnitConverterTheme {
    ConverterContent(
      state = state,
      onSelectCategory = {},
      onInputChange = {},
      onToggleSign = {},
      onClearInput = {},
      onSelectFromUnit = {},
      onSelectToUnit = {},
      onSwapUnits = {},
    )
  }
}
