package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.IlluminationAnchor
import org.maplibre.compose.sources.Source
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class HillshadeLayer actual constructor(id: String, actual val source: Source) :
  DesktopLayer() {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addHillshadeLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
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

  actual fun setHillshadeIlluminationDirection(direction: CompiledExpression<FloatValue>) {
    setProperty("hillshade-illumination-direction", direction)
  }

  actual fun setHillshadeIlluminationAnchor(anchor: CompiledExpression<IlluminationAnchor>) {
    setProperty("hillshade-illumination-anchor", anchor)
  }

  actual fun setHillshadeExaggeration(exaggeration: CompiledExpression<FloatValue>) {
    setProperty("hillshade-exaggeration", exaggeration)
  }

  actual fun setHillshadeShadowColor(shadowColor: CompiledExpression<ColorValue>) {
    setProperty("hillshade-shadow-color", shadowColor)
  }

  actual fun setHillshadeHighlightColor(highlightColor: CompiledExpression<ColorValue>) {
    setProperty("hillshade-highlight-color", highlightColor)
  }

  actual fun setHillshadeAccentColor(accentColor: CompiledExpression<ColorValue>) {
    setProperty("hillshade-accent-color", accentColor)
  }
}
