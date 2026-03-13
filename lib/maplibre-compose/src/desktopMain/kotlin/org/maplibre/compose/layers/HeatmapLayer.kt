package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.DpValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.sources.Source
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class HeatmapLayer actual constructor(id: String, source: Source) :
  DesktopFeatureStyleLayer(source) {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addHeatmapLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
    bindAfterAdd(map)
  }

  internal fun hydrateFromStyle(
    sourceLayer: String?,
    minZoom: Float?,
    maxZoom: Float?,
    visible: Boolean?,
    properties: Map<String, String>,
  ) {
    hydrateStyle(sourceLayer, minZoom, maxZoom, visible, properties)
  }

  actual fun setHeatmapRadius(radius: CompiledExpression<DpValue>) {
    setProperty("heatmap-radius", radius)
  }

  actual fun setHeatmapWeight(weight: CompiledExpression<FloatValue>) {
    setProperty("heatmap-weight", weight)
  }

  actual fun setHeatmapIntensity(intensity: CompiledExpression<FloatValue>) {
    setProperty("heatmap-intensity", intensity)
  }

  actual fun setHeatmapColor(color: CompiledExpression<ColorValue>) {
    setProperty("heatmap-color", color)
  }

  actual fun setHeatmapOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("heatmap-opacity", opacity)
  }
}
