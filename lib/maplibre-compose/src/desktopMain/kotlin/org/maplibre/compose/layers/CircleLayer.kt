package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.CirclePitchAlignment
import org.maplibre.compose.expressions.value.CirclePitchScale
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.DpOffsetValue
import org.maplibre.compose.expressions.value.DpValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.TranslateAnchor
import org.maplibre.compose.sources.Source
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class CircleLayer actual constructor(id: String, source: Source) :
  DesktopFeatureStyleLayer(source) {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addCircleLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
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

  actual fun setCircleSortKey(sortKey: CompiledExpression<FloatValue>) {
    setProperty("circle-sort-key", sortKey)
  }

  actual fun setCircleRadius(radius: CompiledExpression<DpValue>) {
    setProperty("circle-radius", radius)
  }

  actual fun setCircleColor(color: CompiledExpression<ColorValue>) {
    setProperty("circle-color", color)
  }

  actual fun setCircleBlur(blur: CompiledExpression<FloatValue>) {
    setProperty("circle-blur", blur)
  }

  actual fun setCircleOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("circle-opacity", opacity)
  }

  actual fun setCircleTranslate(translate: CompiledExpression<DpOffsetValue>) {
    setProperty("circle-translate", translate)
  }

  actual fun setCircleTranslateAnchor(translateAnchor: CompiledExpression<TranslateAnchor>) {
    setProperty("circle-translate-anchor", translateAnchor)
  }

  actual fun setCirclePitchScale(pitchScale: CompiledExpression<CirclePitchScale>) {
    setProperty("circle-pitch-scale", pitchScale)
  }

  actual fun setCirclePitchAlignment(pitchAlignment: CompiledExpression<CirclePitchAlignment>) {
    setProperty("circle-pitch-alignment", pitchAlignment)
  }

  actual fun setCircleStrokeWidth(strokeWidth: CompiledExpression<DpValue>) {
    setProperty("circle-stroke-width", strokeWidth)
  }

  actual fun setCircleStrokeColor(strokeColor: CompiledExpression<ColorValue>) {
    setProperty("circle-stroke-color", strokeColor)
  }

  actual fun setCircleStrokeOpacity(strokeOpacity: CompiledExpression<FloatValue>) {
    setProperty("circle-stroke-opacity", strokeOpacity)
  }
}
