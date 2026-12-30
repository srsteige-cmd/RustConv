package com.unitconverter.rust.data

import java.util.Locale
import uniffi.unit_converter_core.Category
import uniffi.unit_converter_core.CategoryInfo
import uniffi.unit_converter_core.ConversionException
import uniffi.unit_converter_core.ConversionResult
import uniffi.unit_converter_core.FavoritePairInfo
import uniffi.unit_converter_core.FormatOptions
import uniffi.unit_converter_core.NotationMode
import uniffi.unit_converter_core.UnitInfo
import uniffi.unit_converter_core.convertAllInCategoryWithOptions as rustConvertAllInCategoryWithOptions
import uniffi.unit_converter_core.formatWithOptions as rustFormatWithOptions
import uniffi.unit_converter_core.getCategories as rustGetCategories
import uniffi.unit_converter_core.getUnitsForCategory as rustGetUnitsForCategory
import uniffi.unit_converter_core.parseAndConvertWithOptions as rustParseAndConvertWithOptions
import uniffi.unit_converter_core.resolveFavoriteKeys as rustResolveFavoriteKeys
import uniffi.unit_converter_core.resolveFavoritePair as rustResolveFavoritePair

/**
 * Abstraction over the Rust UniFFI unit conversion core so ViewModels and Compose Previews can run
 * both against the native library and lightweight preview/test doubles.
 */
interface ConverterRepository {
  fun getCategories(): List<CategoryInfo>

  fun getUnitsForCategory(category: Category): List<UnitInfo>

  @Throws(ConversionException::class)
  fun parseAndConvert(
    input: String,
    fromUnitId: String,
    toUnitId: String,
    options: FormatOptions = UserPreferencesStore.DEFAULT_FORMAT_OPTIONS,
  ): ConversionResult

  @Throws(ConversionException::class)
  fun convertAllInCategory(
    value: Double,
    fromUnitId: String,
    options: FormatOptions = UserPreferencesStore.DEFAULT_FORMAT_OPTIONS,
  ): List<ConversionResult>

  fun formatSample(value: Double, options: FormatOptions): String

  fun resolveFavoriteKeys(keys: List<String>): List<FavoritePairInfo>

  fun resolveFavoritePair(fromUnitId: String, toUnitId: String): FavoritePairInfo?
}

/** Production repository backed directly by the Rust `unit_converter_core` library via UniFFI. */
class RustConverterRepository : ConverterRepository {
  override fun getCategories(): List<CategoryInfo> = rustGetCategories()

  override fun getUnitsForCategory(category: Category): List<UnitInfo> =
    rustGetUnitsForCategory(category)

  override fun parseAndConvert(
    input: String,
    fromUnitId: String,
    toUnitId: String,
    options: FormatOptions,
  ): ConversionResult = rustParseAndConvertWithOptions(input, fromUnitId, toUnitId, options)

  override fun convertAllInCategory(
    value: Double,
    fromUnitId: String,
    options: FormatOptions,
  ): List<ConversionResult> = rustConvertAllInCategoryWithOptions(value, fromUnitId, options)

  override fun formatSample(value: Double, options: FormatOptions): String =
    rustFormatWithOptions(value, options)

  override fun resolveFavoriteKeys(keys: List<String>): List<FavoritePairInfo> =
    rustResolveFavoriteKeys(keys)

  override fun resolveFavoritePair(fromUnitId: String, toUnitId: String): FavoritePairInfo? =
    rustResolveFavoritePair(fromUnitId, toUnitId)
}

/** Pure-Kotlin fallback used exclusively for Android Studio `@Preview` rendering and fake tests. */
class PreviewConverterRepository : ConverterRepository {
  private val lengthUnits =
    listOf(
      UnitInfo("km", "Kilometer", "km", Category.LENGTH),
      UnitInfo("m", "Meter", "m", Category.LENGTH),
      UnitInfo("mi", "Mile", "mi", Category.LENGTH),
      UnitInfo("ft", "Foot", "ft", Category.LENGTH),
    )

  private val factors = mapOf("km" to 1000.0, "m" to 1.0, "mi" to 1609.344, "ft" to 0.3048)

  override fun getCategories(): List<CategoryInfo> =
    listOf(
      CategoryInfo(Category.LENGTH, "Length", "Meters, kilometers, miles", "km", "mi"),
      CategoryInfo(Category.MASS, "Mass & Weight", "Kilograms, pounds", "km", "m"),
      CategoryInfo(Category.TEMPERATURE, "Temperature", "Celsius, Fahrenheit", "km", "m"),
      CategoryInfo(Category.DIGITAL_STORAGE, "Digital Storage", "Bytes, GB, GiB", "km", "m"),
    )

  override fun getUnitsForCategory(category: Category): List<UnitInfo> = lengthUnits

  override fun parseAndConvert(
    input: String,
    fromUnitId: String,
    toUnitId: String,
    options: FormatOptions,
  ): ConversionResult {
    val parsed =
      input.replace(",", "").trim().toDoubleOrNull()
        ?: throw ConversionException.InvalidNumber("'$input' is not a valid number")
    val from =
      lengthUnits.find { it.id == fromUnitId }
        ?: throw ConversionException.UnknownUnit(fromUnitId)
    val to =
      lengthUnits.find { it.id == toUnitId } ?: throw ConversionException.UnknownUnit(toUnitId)
    val ratio = (factors[from.id] ?: 1.0) / (factors[to.id] ?: 1.0)
    val out = parsed * ratio
    val formatted = formatSample(out, options)
    val editable = formatSample(out, options.copy(useGrouping = false))
    return ConversionResult(
      inputValue = parsed,
      outputValue = out,
      formattedOutput = formatted,
      editableOutput = editable,
      fromUnit = from,
      toUnit = to,
      formulaSummary = "1 ${from.symbol} = ${formatSample(ratio, options)} ${to.symbol}",
    )
  }

  override fun convertAllInCategory(
    value: Double,
    fromUnitId: String,
    options: FormatOptions,
  ): List<ConversionResult> =
    lengthUnits.map { target -> parseAndConvert(value.toString(), fromUnitId, target.id, options) }

  override fun formatSample(value: Double, options: FormatOptions): String {
    val dec = options.maxDecimals.toInt().coerceIn(0, 10)
    return when (options.notation) {
      NotationMode.SCIENTIFIC -> String.format(Locale.US, "%.${dec}e", value)
      NotationMode.FIXED -> {
        val pattern = if (options.useGrouping) "%,.${dec}f" else "%.${dec}f"
        String.format(Locale.US, pattern, value)
      }
      NotationMode.AUTO -> {
        val pattern = if (options.useGrouping) "%,.${dec}f" else "%.${dec}f"
        val raw = String.format(Locale.US, pattern, value)
        if (raw.contains('.')) raw.trimEnd('0').trimEnd('.') else raw
      }
    }
  }

  override fun resolveFavoriteKeys(keys: List<String>): List<FavoritePairInfo> =
    keys.mapNotNull { key ->
      val parts = key.split(':')
      if (parts.size == 2) resolveFavoritePair(parts[0], parts[1]) else null
    }

  override fun resolveFavoritePair(fromUnitId: String, toUnitId: String): FavoritePairInfo? {
    val from = lengthUnits.find { it.id == fromUnitId } ?: return null
    val to = lengthUnits.find { it.id == toUnitId } ?: return null
    return FavoritePairInfo(
      key = "${from.id}:${to.id}",
      category = from.category,
      categoryName = "Length",
      fromUnit = from,
      toUnit = to,
      label = "${from.symbol} ⇄ ${to.symbol}",
    )
  }
}
