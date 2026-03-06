package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.BooleanValue
import org.maplibre.compose.expressions.value.ColorValue
import org.maplibre.compose.expressions.value.DpOffsetValue
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.ImageValue
import org.maplibre.compose.expressions.value.TranslateAnchor
import org.maplibre.compose.sources.Source
import org.maplibre.compose.util.asStyleJsonStringLiteral
import org.maplibre.compose.util.toStyleFilterJson
import org.maplibre.compose.util.toStyleJsonOrNull
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class FillLayer actual constructor(id: String, source: Source) :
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
    map.addFillLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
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

  actual fun setFillSortKey(sortKey: CompiledExpression<FloatValue>) {
    setProperty("fill-sort-key", sortKey.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillAntialias(antialias: CompiledExpression<BooleanValue>) {
    setProperty("fill-antialias", antialias.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("fill-opacity", opacity.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillColor(color: CompiledExpression<ColorValue>) {
    setProperty("fill-color", color.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillOutlineColor(outlineColor: CompiledExpression<ColorValue>) {
    setProperty("fill-outline-color", outlineColor.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillTranslate(translate: CompiledExpression<DpOffsetValue>) {
    setProperty("fill-translate", translate.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillTranslateAnchor(translateAnchor: CompiledExpression<TranslateAnchor>) {
    setProperty("fill-translate-anchor", translateAnchor.toStyleJsonOrNull() ?: "null")
  }

  actual fun setFillPattern(pattern: CompiledExpression<ImageValue>) {
    setProperty("fill-pattern", pattern.toStyleJsonOrNull() ?: "null")
  }

  private fun setProperty(name: String, valueJson: String) {
    pendingProperties[name] = valueJson
    boundMap?.setStyleLayerProperty(layerId = id, propertyName = name, valueJson = valueJson)
  }
}
