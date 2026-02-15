package org.maplibre.compose.material3.util

import androidx.compose.ui.text.intl.Locale

@JsFun(
  "(locale, maxFractionDigits) => new Intl.NumberFormat(locale, { maximumFractionDigits: maxFractionDigits })"
)
private external fun createNumberFormat(locale: String, maxFractionDigits: Int): JsAny

@JsFun("(formatter, value) => formatter.format(value)")
private external fun formatNumber(formatter: JsAny, value: Double): String

internal actual class NumberFormatter
actual constructor(locale: Locale, maximumFractionDigits: Int) {

  private val format =
    createNumberFormat(
      locale = locale.toLanguageTag(),
      maxFractionDigits = maximumFractionDigits.coerceAtMost(100),
    )

  actual fun format(value: Number): String = formatNumber(format, value.toDouble())
}
