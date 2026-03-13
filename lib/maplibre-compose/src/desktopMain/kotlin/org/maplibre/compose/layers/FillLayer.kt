package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.BooleanValue
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.DpOffsetValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.ImageValue
import org.maplibre.compose.expressions.value.TranslateAnchor
import org.maplibre.compose.sources.Source
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class FillLayer actual constructor(id: String, source: Source) :
  DesktopFeatureStyleLayer(source) {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addFillLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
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

  actual fun setFillSortKey(sortKey: CompiledExpression<FloatValue>) {
    setProperty("fill-sort-key", sortKey)
  }

  actual fun setFillAntialias(antialias: CompiledExpression<BooleanValue>) {
    setProperty("fill-antialias", antialias)
  }

  actual fun setFillOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("fill-opacity", opacity)
  }

  actual fun setFillColor(color: CompiledExpression<ColorValue>) {
    setProperty("fill-color", color)
  }

  actual fun setFillOutlineColor(outlineColor: CompiledExpression<ColorValue>) {
    setProperty("fill-outline-color", outlineColor)
  }

  actual fun setFillTranslate(translate: CompiledExpression<DpOffsetValue>) {
    setProperty("fill-translate", translate)
  }

  actual fun setFillTranslateAnchor(translateAnchor: CompiledExpression<TranslateAnchor>) {
    setProperty("fill-translate-anchor", translateAnchor)
  }

  actual fun setFillPattern(pattern: CompiledExpression<ImageValue>) {
    setProperty("fill-pattern", pattern)
  }
}
