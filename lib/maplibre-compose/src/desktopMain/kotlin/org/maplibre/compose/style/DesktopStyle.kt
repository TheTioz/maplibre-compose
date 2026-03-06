package org.maplibre.compose.style

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.Layer
import org.maplibre.compose.layers.UnknownLayer
import org.maplibre.compose.sources.GeoJsonSource
import org.maplibre.compose.sources.Source
import org.maplibre.compose.sources.UnknownSource
import org.maplibre.compose.util.ImageResizeOptions
import org.maplibre.kmp.native.map.MapLibreMap

internal class DesktopStyle(internal val impl: MapLibreMap) : Style {
  private val userSources = mutableMapOf<String, Source>()
  private val userLayers = mutableMapOf<String, Layer>()

  private fun getStyleJsonObject(): JsonObject? {
    return runCatching { Json.parseToJsonElement(impl.getStyleJSON()).jsonObject }.getOrNull()
  }

  private fun getStyleSources(): JsonObject {
    return getStyleJsonObject()?.get("sources")?.jsonObject ?: JsonObject(emptyMap())
  }

  private fun getStyleLayers(): JsonArray {
    return getStyleJsonObject()?.get("layers")?.jsonArray ?: JsonArray(emptyList())
  }

  private fun getStyleSourceIds(): List<String> {
    return getStyleSources().keys.toList()
  }

  private fun getStyleLayerIds(): List<String> {
    return getStyleLayers()
      .mapNotNull { element ->
        runCatching { element.jsonObject["id"]?.jsonPrimitive?.content }.getOrNull()
      }
  }

  override fun addImage(
    id: String,
    image: ImageBitmap,
    sdf: Boolean,
    resizeOptions: ImageResizeOptions?,
  ) {}

  override fun removeImage(id: String) {}

  override fun getSource(id: String): Source? {
    userSources[id]?.let { return it }
    return if (id in getStyleSourceIds()) UnknownSource(id = id) else null
  }

  override fun getSources(): List<Source> {
    val orderedIds = getStyleSourceIds().toMutableList()
    userSources.keys.filterNot { it in orderedIds }.forEach(orderedIds::add)
    return orderedIds.map { sourceId -> userSources[sourceId] ?: UnknownSource(id = sourceId) }
  }

  override fun addSource(source: Source) {
    when (source) {
      is GeoJsonSource -> source.addToMap(impl)
      else -> {}
    }
    userSources[source.id] = source
  }

  override fun removeSource(source: Source) {
    when (source) {
      is GeoJsonSource -> {
        impl.removeStyleSource(source.id)
        source.removeFromMap()
      }
      else -> {}
    }
    userSources.remove(source.id)
  }

  override fun getLayer(id: String): Layer? {
    userLayers[id]?.let { return it }
    return if (id in getStyleLayerIds()) UnknownLayer(id = id) else null
  }

  override fun getLayers(): List<Layer> {
    val orderedIds = getStyleLayerIds().toMutableList()
    userLayers.keys.filterNot { it in orderedIds }.forEach(orderedIds::add)
    return orderedIds.map { layerId -> userLayers[layerId] ?: UnknownLayer(id = layerId) }
  }

  override fun addLayer(layer: Layer) {
    addLayerBefore(layer = layer, beforeLayerId = null)
  }

  override fun addLayerAbove(id: String, layer: Layer) {
    val layerIds = getStyleLayerIds()
    val index = layerIds.indexOf(id)
    val beforeLayerId = if (index == -1) null else layerIds.getOrNull(index + 1)
    addLayerBefore(layer = layer, beforeLayerId = beforeLayerId)
  }

  override fun addLayerBelow(id: String, layer: Layer) {
    addLayerBefore(layer = layer, beforeLayerId = id)
  }

  override fun addLayerAt(index: Int, layer: Layer) {
    val beforeLayerId = getStyleLayerIds().getOrNull(index)
    addLayerBefore(layer = layer, beforeLayerId = beforeLayerId)
  }

  override fun removeLayer(layer: Layer) {
    when (layer) {
      is CircleLayer -> {
        impl.removeStyleLayer(layer.id)
        layer.removeFromMap()
      }
      is FillLayer -> {
        impl.removeStyleLayer(layer.id)
        layer.removeFromMap()
      }
      else -> {}
    }
    userLayers.remove(layer.id)
  }

  private fun addLayerBefore(layer: Layer, beforeLayerId: String?) {
    when (layer) {
      is CircleLayer -> layer.addToMap(impl, beforeLayerId)
      is FillLayer -> layer.addToMap(impl, beforeLayerId)
      else -> {}
    }
    userLayers[layer.id] = layer
  }
}
