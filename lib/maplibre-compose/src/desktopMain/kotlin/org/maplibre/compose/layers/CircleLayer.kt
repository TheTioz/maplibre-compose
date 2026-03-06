package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.BooleanValue
import org.maplibre.compose.expressions.value.CirclePitchAlignment
import org.maplibre.compose.expressions.value.CirclePitchScale
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.DpOffsetValue
import org.maplibre.compose.expressions.value.DpValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.TranslateAnchor
import org.maplibre.compose.sources.Source
import org.maplibre.compose.util.asStyleJsonStringLiteral
import org.maplibre.compose.util.toStyleFilterJson
import org.maplibre.compose.util.toStyleJsonOrNull
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class CircleLayer actual constructor(id: String, source: Source) :
  FeatureLayer(source) {
  override val impl: Any? = Unit
  override val id: String = id

  private val pendingProperties = linkedMapOf<String, String>()
  private var boundMap: MapLibreMap? = null

  actual override var sourceLayer: String = ""
    set(value) {
      field = value
      setProperty("source-layer", value.asStyleJsonStringLiteral())
    }

  override var minZoom: Float = 0f
    set(value) {
      field = value
      setProperty("minzoom", value.toString())
    }

  override var maxZoom: Float = 24f
    set(value) {
      field = value
      setProperty("maxzoom", value.toString())
    }

  override var visible: Boolean = true
    set(value) {
      field = value
      setProperty("visibility", if (value) "\"visible\"" else "\"none\"")
    }

  internal fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addCircleLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
    boundMap = map
    pendingProperties.forEach { (name, valueJson) ->
      map.setStyleLayerProperty(layerId = id, propertyName = name, valueJson = valueJson)
    }
  }

  internal fun removeFromMap() {
    boundMap = null
  }

  internal fun hydrateFromStyle(
    sourceLayer: String?,
    minZoom: Float?,
    maxZoom: Float?,
    visible: Boolean?,
    properties: Map<String, String>,
  ) {
    pendingProperties.putAll(properties)
    sourceLayer?.let { this.sourceLayer = it }
    minZoom?.let { this.minZoom = it }
    maxZoom?.let { this.maxZoom = it }
    visible?.let { this.visible = it }
  }

  actual override fun setFilter(filter: CompiledExpression<BooleanValue>) {
    setProperty("filter", filter.toStyleFilterJson())
  }

  actual fun setCircleSortKey(sortKey: CompiledExpression<FloatValue>) {
    setProperty("circle-sort-key", sortKey.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleRadius(radius: CompiledExpression<DpValue>) {
    setProperty("circle-radius", radius.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleColor(color: CompiledExpression<ColorValue>) {
    setProperty("circle-color", color.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleBlur(blur: CompiledExpression<FloatValue>) {
    setProperty("circle-blur", blur.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("circle-opacity", opacity.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleTranslate(translate: CompiledExpression<DpOffsetValue>) {
    setProperty("circle-translate", translate.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleTranslateAnchor(translateAnchor: CompiledExpression<TranslateAnchor>) {
    setProperty("circle-translate-anchor", translateAnchor.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCirclePitchScale(pitchScale: CompiledExpression<CirclePitchScale>) {
    setProperty("circle-pitch-scale", pitchScale.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCirclePitchAlignment(pitchAlignment: CompiledExpression<CirclePitchAlignment>) {
    setProperty("circle-pitch-alignment", pitchAlignment.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleStrokeWidth(strokeWidth: CompiledExpression<DpValue>) {
    setProperty("circle-stroke-width", strokeWidth.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleStrokeColor(strokeColor: CompiledExpression<ColorValue>) {
    setProperty("circle-stroke-color", strokeColor.toStyleJsonOrNull() ?: "null")
  }

  actual fun setCircleStrokeOpacity(strokeOpacity: CompiledExpression<FloatValue>) {
    setProperty("circle-stroke-opacity", strokeOpacity.toStyleJsonOrNull() ?: "null")
  }

  private fun setProperty(name: String, valueJson: String) {
    pendingProperties[name] = valueJson
    boundMap?.setStyleLayerProperty(layerId = id, propertyName = name, valueJson = valueJson)
  }
}
