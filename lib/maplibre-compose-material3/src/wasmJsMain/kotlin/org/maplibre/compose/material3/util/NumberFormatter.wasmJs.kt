package org.maplibre.compose.material3.util

import androidx.compose.ui.text.intl.Locale

internal actual class NumberFormatter
actual constructor(locale: Locale, maximumFractionDigits: Int) {

  private val maxFractionDigits = maximumFractionDigits.coerceAtMost(100)

  actual fun format(value: Number): String {
    val doubleValue = value.toDouble()
    val formatted = doubleValue.toString()

    // Simple formatting: limit fraction digits
    val dotIndex = formatted.indexOf('.')
    if (dotIndex < 0 || maxFractionDigits <= 0) {
      return if (dotIndex >= 0) formatted.substring(0, dotIndex) else formatted
    }

    val endIndex = minOf(dotIndex + maxFractionDigits + 1, formatted.length)
    return formatted.substring(0, endIndex)
  }
}
