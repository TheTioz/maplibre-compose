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

internal actual class FillExtrusionLayer actual constructor(id: String, source: Source) :
  DesktopFeatureStyleLayer(source) {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addFillExtrusionLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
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

  actual fun setFillExtrusionOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("fill-extrusion-opacity", opacity)
  }

  actual fun setFillExtrusionColor(color: CompiledExpression<ColorValue>) {
    setProperty("fill-extrusion-color", color)
  }

  actual fun setFillExtrusionTranslate(translate: CompiledExpression<DpOffsetValue>) {
    setProperty("fill-extrusion-translate", translate)
  }

  actual fun setFillExtrusionTranslateAnchor(anchor: CompiledExpression<TranslateAnchor>) {
    setProperty("fill-extrusion-translate-anchor", anchor)
  }

  actual fun setFillExtrusionPattern(pattern: CompiledExpression<ImageValue>) {
    setProperty("fill-extrusion-pattern", pattern)
  }

  actual fun setFillExtrusionHeight(height: CompiledExpression<FloatValue>) {
    setProperty("fill-extrusion-height", height)
  }

  actual fun setFillExtrusionBase(base: CompiledExpression<FloatValue>) {
    setProperty("fill-extrusion-base", base)
  }

  actual fun setFillExtrusionVerticalGradient(verticalGradient: CompiledExpression<BooleanValue>) {
    setProperty("fill-extrusion-vertical-gradient", verticalGradient)
  }
}
