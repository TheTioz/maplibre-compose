package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.ImageValue
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class BackgroundLayer actual constructor(id: String) : DesktopLayer() {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addBackgroundLayer(id = id, beforeLayerId = beforeLayerId)
    bindAfterAdd(map)
  }

  internal fun hydrateFromStyle(
    minZoom: Float?,
    maxZoom: Float?,
    visible: Boolean?,
    properties: Map<String, String>,
  ) {
    hydrateStyle(minZoom, maxZoom, visible, properties)
  }

  actual fun setBackgroundColor(color: CompiledExpression<ColorValue>) {
    setProperty("background-color", color)
  }

  actual fun setBackgroundPattern(pattern: CompiledExpression<ImageValue>) {
    setProperty("background-pattern", pattern)
  }

  actual fun setBackgroundOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("background-opacity", opacity)
  }
}
