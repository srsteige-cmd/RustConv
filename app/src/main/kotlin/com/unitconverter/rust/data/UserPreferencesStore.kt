package com.unitconverter.rust.data

import android.content.Context
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import uniffi.unit_converter_core.Category
import uniffi.unit_converter_core.FormatOptions
import uniffi.unit_converter_core.NotationMode

/** Represents a saved conversion snapshot in the user's conversion history. */
data class ConversionHistoryEntry(
  val id: Long,
  val timestampMillis: Long,
  val category: Category,
  val categoryName: String,
  val fromUnitId: String,
  val fromUnitSymbol: String,
  val toUnitId: String,
  val toUnitSymbol: String,
  val inputText: String,
  val formattedInput: String,
  val formattedOutput: String,
  val editableOutput: String,
) {
  /** Logical signature used to deduplicate consecutive identical conversions. */
  fun contentSignature(): String = "${fromUnitId}:${toUnitId}:${inputText.trim()}"
}

/** Persistence contract for bookmarked unit pairs, custom precision settings, and conversion history. */
interface UserPreferencesStore {
  fun loadFavoriteKeys(): List<String>

  fun saveFavoriteKeys(keys: List<String>)

  fun loadFormatOptions(): FormatOptions

  fun saveFormatOptions(options: FormatOptions)

  fun loadHistory(): List<ConversionHistoryEntry>

  fun saveHistory(entries: List<ConversionHistoryEntry>)

  companion object {
    const val MAX_HISTORY_ENTRIES = 50
    val DEFAULT_STARTER_FAVORITES = listOf("km:mi", "c:f", "GB:GiB")
    val DEFAULT_FORMAT_OPTIONS =
      FormatOptions(
        notation = NotationMode.AUTO,
        maxDecimals = 6u.toUByte(),
        useGrouping = true,
      )

    internal fun encodeHistory(entries: List<ConversionHistoryEntry>): String =
      entries.take(MAX_HISTORY_ENTRIES).joinToString("\n") { e ->
        listOf(
            e.id.toString(),
            e.timestampMillis.toString(),
            e.category.name,
            e.categoryName,
            e.fromUnitId,
            e.fromUnitSymbol,
            e.toUnitId,
            e.toUnitSymbol,
            e.inputText,
            e.formattedInput,
            e.formattedOutput,
            e.editableOutput,
          )
          .joinToString("|") { field ->
            URLEncoder.encode(field, StandardCharsets.UTF_8.name())
          }
      }

    internal fun decodeHistory(serialized: String): List<ConversionHistoryEntry> {
      if (serialized.isBlank()) return emptyList()
      return serialized.lineSequence().mapNotNull { line ->
        val parts = line.split('|')
        if (parts.size != 12) return@mapNotNull null
        try {
          val decoded = parts.map { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
          val category = Category.entries.find { it.name == decoded[2] } ?: return@mapNotNull null
          ConversionHistoryEntry(
            id = decoded[0].toLong(),
            timestampMillis = decoded[1].toLong(),
            category = category,
            categoryName = decoded[3],
            fromUnitId = decoded[4],
            fromUnitSymbol = decoded[5],
            toUnitId = decoded[6],
            toUnitSymbol = decoded[7],
            inputText = decoded[8],
            formattedInput = decoded[9],
            formattedOutput = decoded[10],
            editableOutput = decoded[11],
          )
        } catch (_: Throwable) {
          null
        }
      }.toList()
    }
  }
}

/** Android `SharedPreferences`-backed store preserving favorites, format options, and history. */
class SharedPreferencesStore(context: Context) : UserPreferencesStore {
  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun loadFavoriteKeys(): List<String> {
    val initialized = prefs.getBoolean(KEY_FAVORITES_INITIALIZED, false)
    if (!initialized) {
      saveFavoriteKeys(UserPreferencesStore.DEFAULT_STARTER_FAVORITES)
      return UserPreferencesStore.DEFAULT_STARTER_FAVORITES
    }
    val raw = prefs.getString(KEY_FAVORITES_CSV, "").orEmpty()
    return if (raw.isBlank()) {
      emptyList()
    } else {
      raw.split(',').map { it.trim() }.filter { it.contains(':') }.distinct()
    }
  }

  override fun saveFavoriteKeys(keys: List<String>) {
    prefs
      .edit()
      .putBoolean(KEY_FAVORITES_INITIALIZED, true)
      .putString(KEY_FAVORITES_CSV, keys.distinct().joinToString(","))
      .apply()
  }

  override fun loadFormatOptions(): FormatOptions {
    val notationName =
      prefs.getString(KEY_NOTATION, UserPreferencesStore.DEFAULT_FORMAT_OPTIONS.notation.name)
    val notation = NotationMode.entries.find { it.name == notationName } ?: NotationMode.AUTO
    val decimals =
      prefs
        .getInt(KEY_MAX_DECIMALS, UserPreferencesStore.DEFAULT_FORMAT_OPTIONS.maxDecimals.toInt())
        .coerceIn(0, 10)
        .toUByte()
    val useGrouping =
      prefs.getBoolean(KEY_USE_GROUPING, UserPreferencesStore.DEFAULT_FORMAT_OPTIONS.useGrouping)
    return FormatOptions(
      notation = notation,
      maxDecimals = decimals,
      useGrouping = useGrouping,
    )
  }

  override fun saveFormatOptions(options: FormatOptions) {
    prefs
      .edit()
      .putString(KEY_NOTATION, options.notation.name)
      .putInt(KEY_MAX_DECIMALS, options.maxDecimals.toInt())
      .putBoolean(KEY_USE_GROUPING, options.useGrouping)
      .apply()
  }

  override fun loadHistory(): List<ConversionHistoryEntry> =
    UserPreferencesStore.decodeHistory(prefs.getString(KEY_HISTORY_LINES, "").orEmpty())

  override fun saveHistory(entries: List<ConversionHistoryEntry>) {
    prefs
      .edit()
      .putString(KEY_HISTORY_LINES, UserPreferencesStore.encodeHistory(entries))
      .apply()
  }

  private companion object {
    const val PREFS_NAME = "unit_converter_prefs"
    const val KEY_FAVORITES_INITIALIZED = "favorites_initialized"
    const val KEY_FAVORITES_CSV = "favorites_csv"
    const val KEY_NOTATION = "format_notation"
    const val KEY_MAX_DECIMALS = "format_max_decimals"
    const val KEY_USE_GROUPING = "format_use_grouping"
    const val KEY_HISTORY_LINES = "conversion_history_lines"
  }
}

/** In-memory preferences store for Compose `@Preview` and JVM unit tests. */
class InMemoryPreferencesStore(
  initialFavorites: List<String> = UserPreferencesStore.DEFAULT_STARTER_FAVORITES,
  initialFormatOptions: FormatOptions = UserPreferencesStore.DEFAULT_FORMAT_OPTIONS,
  initialHistory: List<ConversionHistoryEntry> = emptyList(),
) : UserPreferencesStore {
  private var favoriteKeys: List<String> = initialFavorites.distinct()
  private var formatOptions: FormatOptions = initialFormatOptions
  private var historyEntries: List<ConversionHistoryEntry> =
    initialHistory.take(UserPreferencesStore.MAX_HISTORY_ENTRIES)

  override fun loadFavoriteKeys(): List<String> = favoriteKeys

  override fun saveFavoriteKeys(keys: List<String>) {
    favoriteKeys = keys.distinct()
  }

  override fun loadFormatOptions(): FormatOptions = formatOptions

  override fun saveFormatOptions(options: FormatOptions) {
    formatOptions = options
  }

  override fun loadHistory(): List<ConversionHistoryEntry> = historyEntries

  override fun saveHistory(entries: List<ConversionHistoryEntry>) {
    // Round-trip through encode/decode so unit tests also exercise serialization fidelity
    val encoded = UserPreferencesStore.encodeHistory(entries)
    historyEntries = UserPreferencesStore.decodeHistory(encoded)
  }
}
