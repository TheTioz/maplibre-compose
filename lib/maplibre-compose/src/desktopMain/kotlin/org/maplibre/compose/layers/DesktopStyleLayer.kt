package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.BooleanValue
import org.maplibre.compose.sources.Source
import org.maplibre.compose.util.asStyleJsonStringLiteral
import org.maplibre.compose.util.toStyleFilterJson
import org.maplibre.compose.util.toStyleJsonOrNull
import org.maplibre.kmp.native.map.MapLibreMap

internal interface DesktopStyleLayer {
  fun addToMap(map: MapLibreMap, beforeLayerId: String? = null)

  fun attachToExistingMap(map: MapLibreMap)

  fun removeFromMap()
}

private class DesktopStyleLayerState(private val layerId: () -> String) {
  private val pendingProperties = linkedMapOf<String, String>()
  private var boundMap: MapLibreMap? = null

  fun setProperty(name: String, valueJson: String) {
    pendingProperties[name] = valueJson
    boundMap?.setStyleLayerProperty(layerId = layerId(), propertyName = name, valueJson = valueJson)
  }

  fun hydrate(properties: Map<String, String>) {
    pendingProperties.putAll(properties)
  }

  fun bindAfterAdd(map: MapLibreMap) {
    boundMap = map
    pendingProperties.forEach { (name, valueJson) ->
      map.setStyleLayerProperty(layerId = layerId(), propertyName = name, valueJson = valueJson)
    }
  }

  fun attachToExistingMap(map: MapLibreMap) {
    boundMap = map
  }

  fun removeFromMap() {
    boundMap = null
  }
}

internal abstract class DesktopLayer : Layer(), DesktopStyleLayer {
  final override val impl: Any? = Unit
  abstract override val id: String

  private val state = DesktopStyleLayerState { id }

  final override var minZoom: Float = 0f
    set(value) {
      field = value
      setRawProperty("minzoom", value.toString())
    }

  final override var maxZoom: Float = 24f
    set(value) {
      field = value
      setRawProperty("maxzoom", value.toString())
    }

  final override var visible: Boolean = true
    set(value) {
      field = value
      setRawProperty("visibility", if (value) "\"visible\"" else "\"none\"")
    }

  final override fun attachToExistingMap(map: MapLibreMap) {
    state.attachToExistingMap(map)
  }

  final override fun removeFromMap() {
    state.removeFromMap()
  }

  protected fun bindAfterAdd(map: MapLibreMap) {
    state.bindAfterAdd(map)
  }

  protected fun setProperty(name: String, value: CompiledExpression<*>) {
    setRawProperty(name, value.toStyleJsonOrNull() ?: "null")
  }

  protected fun setRawProperty(name: String, valueJson: String) {
    state.setProperty(name, valueJson)
  }

  protected fun hydrateStyle(
    minZoom: Float?,
    maxZoom: Float?,
    visible: Boolean?,
    properties: Map<String, String>,
  ) {
    state.hydrate(properties)
    minZoom?.let { this.minZoom = it }
    maxZoom?.let { this.maxZoom = it }
    visible?.let { this.visible = it }
  }
}

internal abstract class DesktopFeatureStyleLayer(source: Source) :
  FeatureLayer(source), DesktopStyleLayer {
  final override val impl: Any? = Unit
  abstract override val id: String

  private val state = DesktopStyleLayerState { id }

  final override var sourceLayer: String = ""
    set(value) {
      field = value
      setRawProperty("source-layer", value.asStyleJsonStringLiteral())
    }

  final override var minZoom: Float = 0f
    set(value) {
      field = value
      setRawProperty("minzoom", value.toString())
    }

  final override var maxZoom: Float = 24f
    set(value) {
      field = value
      setRawProperty("maxzoom", value.toString())
    }

  final override var visible: Boolean = true
    set(value) {
      field = value
      setRawProperty("visibility", if (value) "\"visible\"" else "\"none\"")
    }

  final override fun setFilter(filter: CompiledExpression<BooleanValue>) {
    setRawProperty("filter", filter.toStyleFilterJson())
  }

  final override fun attachToExistingMap(map: MapLibreMap) {
    state.attachToExistingMap(map)
  }

  final override fun removeFromMap() {
    state.removeFromMap()
  }

  protected fun bindAfterAdd(map: MapLibreMap) {
    state.bindAfterAdd(map)
  }

  protected fun setProperty(name: String, value: CompiledExpression<*>) {
    setRawProperty(name, value.toStyleJsonOrNull() ?: "null")
  }

  protected fun setRawProperty(name: String, valueJson: String) {
    state.setProperty(name, valueJson)
  }

  protected fun hydrateStyle(
    sourceLayer: String?,
    minZoom: Float?,
    maxZoom: Float?,
    visible: Boolean?,
    properties: Map<String, String>,
  ) {
    state.hydrate(properties)
    sourceLayer?.let { this.sourceLayer = it }
    minZoom?.let { this.minZoom = it }
    maxZoom?.let { this.maxZoom = it }
    visible?.let { this.visible = it }
  }
}
