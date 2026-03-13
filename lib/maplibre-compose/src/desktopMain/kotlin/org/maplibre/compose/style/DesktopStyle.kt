package org.maplibre.compose.style

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.maplibre.compose.layers.BackgroundLayer
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.DesktopStyleLayer
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.HeatmapLayer
import org.maplibre.compose.layers.HillshadeLayer
import org.maplibre.compose.layers.Layer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.layers.UnknownLayer
import org.maplibre.compose.sources.DesktopStyleSource
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.GeoJsonOptions
import org.maplibre.compose.sources.GeoJsonSource
import org.maplibre.compose.sources.ImageSource
import org.maplibre.compose.sources.RasterDemEncoding
import org.maplibre.compose.sources.RasterDemSource
import org.maplibre.compose.sources.RasterSource
import org.maplibre.compose.sources.Source
import org.maplibre.compose.sources.SourceDefaults
import org.maplibre.compose.sources.TileCoordinateSystem
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.UnknownSource
import org.maplibre.compose.sources.VectorSource
import org.maplibre.compose.util.ImageResizeOptions
import org.maplibre.compose.util.PositionQuad
import org.maplibre.kmp.native.map.MapLibreMap
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position

internal class DesktopStyle(internal val impl: MapLibreMap) : Style {
  private val userSources = mutableMapOf<String, Source>()
  private val userLayers = mutableMapOf<String, Layer>()

  private fun getStyleSourceJsonObject(id: String): JsonObject? {
    val sourceJson = impl.getStyleSourceJSON(id) ?: return null
    return runCatching { Json.parseToJsonElement(sourceJson).jsonObject }.getOrNull()
  }

  private fun getStyleLayerJsonObject(id: String): JsonObject? {
    val layerJson = impl.getStyleLayerJSON(id) ?: return null
    return runCatching { Json.parseToJsonElement(layerJson).jsonObject }.getOrNull()
  }

  private fun getStyleSourceIds(): List<String> {
    return impl.getStyleSourceIds()?.asList() ?: emptyList()
  }

  private fun getStyleLayerIds(): List<String> {
    return impl.getStyleLayerIds()?.asList() ?: emptyList()
  }

  override fun addImage(
    id: String,
    image: ImageBitmap,
    sdf: Boolean,
    resizeOptions: ImageResizeOptions?,
  ) {}

  override fun removeImage(id: String) {}

  override fun getSource(id: String): Source? {
    userSources[id]?.let {
      return it
    }
    if (!impl.hasStyleSource(id)) return null
    val sourceJson = getStyleSourceJsonObject(id) ?: return UnknownSource(id = id)
    return createStyleSource(id = id, sourceJson = sourceJson)
  }

  override fun getSources(): List<Source> {
    val styleSourceIds = getStyleSourceIds()
    return buildList {
      styleSourceIds.forEach { sourceId ->
        add(
          userSources[sourceId]
            ?: getStyleSourceJsonObject(sourceId)?.let { sourceJson ->
              createStyleSource(id = sourceId, sourceJson = sourceJson)
            }
            ?: UnknownSource(id = sourceId)
        )
      }
      userSources.forEach { (sourceId, source) -> if (sourceId !in styleSourceIds) add(source) }
    }
  }

  override fun addSource(source: Source) {
    (source as? DesktopStyleSource)?.addToMap(impl)
    userSources[source.id] = source
  }

  override fun removeSource(source: Source) {
    (source as? DesktopStyleSource)?.let { desktopSource ->
      if (desktopSource.isStyleSourceAttached) {
        impl.removeStyleSource(source.id)
      }
      desktopSource.removeFromMap()
    }
    userSources.remove(source.id)
  }

  override fun getLayer(id: String): Layer? {
    userLayers[id]?.let {
      return it
    }
    val layerJson = getStyleLayerJsonObject(id) ?: return null
    return createStyleLayer(layerJson)
  }

  override fun getLayers(): List<Layer> {
    val styleLayers =
      getStyleLayerIds().mapNotNull { layerId ->
        getStyleLayerJsonObject(layerId)?.let(::createStyleLayer)
      }
    val baseLayerIds = styleLayers.mapTo(linkedSetOf()) { it.id }
    return buildList {
      addAll(styleLayers)
      userLayers.forEach { (layerId, layer) -> if (layerId !in baseLayerIds) add(layer) }
    }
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
    (layer as? DesktopStyleLayer)?.let {
      if (impl.getStyleLayerJSON(layer.id) != null) {
        impl.removeStyleLayer(layer.id)
      }
      it.removeFromMap()
    }
    userLayers.remove(layer.id)
  }

  private fun addLayerBefore(layer: Layer, beforeLayerId: String?) {
    (layer as? DesktopStyleLayer)?.addToMap(impl, beforeLayerId)
    userLayers[layer.id] = layer
  }

  private fun createStyleSource(id: String, sourceJson: JsonObject): Source {
    return when (sourceJson.stringOrNull("type")) {
      "geojson" -> createGeoJsonSource(id = id, sourceJson = sourceJson)
      "vector" -> createVectorSource(id = id, sourceJson = sourceJson)
      "raster" -> createRasterSource(id = id, sourceJson = sourceJson)
      "raster-dem" -> createRasterDemSource(id = id, sourceJson = sourceJson)
      "image" -> createImageSource(id = id, sourceJson = sourceJson)
      else -> UnknownSource(id = id)
    }
  }

  private fun createGeoJsonSource(id: String, sourceJson: JsonObject): Source {
    val dataElement = sourceJson["data"] ?: return UnknownSource(id = id)
    val data =
      when (dataElement) {
        is JsonElement -> {
          val stringData = dataElement.contentOrNull()
          if (stringData == null) GeoJsonData.JsonString(dataElement.toString())
          else if (
            stringData.trimStart().startsWith("{") || stringData.trimStart().startsWith("[")
          ) {
            GeoJsonData.JsonString(stringData)
          } else {
            GeoJsonData.Uri(stringData)
          }
        }
      }
    return GeoJsonSource(
      id = id,
      data = data,
      options =
        GeoJsonOptions(
          minZoom = sourceJson.intOrNull("minzoom") ?: SourceDefaults.MIN_ZOOM,
          maxZoom = sourceJson.intOrNull("maxzoom") ?: SourceDefaults.MAX_ZOOM,
          buffer = sourceJson.intOrNull("buffer") ?: 128,
          tolerance = sourceJson.floatOrNull("tolerance") ?: 0.375f,
          cluster = sourceJson.booleanOrNull("cluster") ?: false,
          clusterRadius = sourceJson.intOrNull("clusterRadius") ?: 50,
          clusterMinPoints = sourceJson.intOrNull("clusterMinPoints") ?: 2,
          clusterMaxZoom =
            sourceJson.intOrNull("clusterMaxZoom")
              ?: ((sourceJson.intOrNull("maxzoom") ?: SourceDefaults.MAX_ZOOM) - 1),
          lineMetrics = sourceJson.booleanOrNull("lineMetrics") ?: false,
        ),
    )
  }

  private fun createVectorSource(id: String, sourceJson: JsonObject): Source {
    sourceJson.stringOrNull("url")?.let {
      return VectorSource(id = id, uri = it)
    }
    val tiles = sourceJson.stringArrayOrNull("tiles") ?: return UnknownSource(id = id)
    return VectorSource(id = id, tiles = tiles, options = sourceJson.toTileSetOptions())
  }

  private fun createRasterSource(id: String, sourceJson: JsonObject): Source {
    val tileSize = sourceJson.intOrNull("tileSize") ?: SourceDefaults.RASTER_TILE_SIZE
    sourceJson.stringOrNull("url")?.let {
      return RasterSource(id = id, uri = it, tileSize = tileSize)
    }
    val tiles = sourceJson.stringArrayOrNull("tiles") ?: return UnknownSource(id = id)
    return RasterSource(
      id = id,
      tiles = tiles,
      options = sourceJson.toTileSetOptions(),
      tileSize = tileSize,
    )
  }

  private fun createRasterDemSource(id: String, sourceJson: JsonObject): Source {
    val tileSize = sourceJson.intOrNull("tileSize") ?: SourceDefaults.RASTER_TILE_SIZE
    sourceJson.stringOrNull("url")?.let {
      return RasterDemSource(id = id, uri = it, tileSize = tileSize)
    }
    val tiles = sourceJson.stringArrayOrNull("tiles") ?: return UnknownSource(id = id)
    val encoding =
      when (sourceJson.stringOrNull("encoding")) {
        null,
        RasterDemEncoding.Mapbox.value -> RasterDemEncoding.Mapbox
        RasterDemEncoding.Terrarium.value -> RasterDemEncoding.Terrarium
        else -> return UnknownSource(id = id)
      }
    return RasterDemSource(
      id = id,
      tiles = tiles,
      options = sourceJson.toTileSetOptions(),
      tileSize = tileSize,
      demEncoding = encoding,
    )
  }

  private fun createImageSource(id: String, sourceJson: JsonObject): Source {
    val url = sourceJson.stringOrNull("url") ?: return UnknownSource(id = id)
    val coordinates = sourceJson.positionQuadOrNull("coordinates") ?: return UnknownSource(id = id)
    return ImageSource(id = id, position = coordinates, uri = url)
  }

  private fun createStyleLayer(layerJson: JsonObject): Layer {
    val id = layerJson.stringOrNull("id") ?: return UnknownLayer()
    return when (layerJson.stringOrNull("type")) {
      "background" -> createBackgroundLayer(id = id, layerJson = layerJson)
      "circle" -> createCircleLayer(id = id, layerJson = layerJson)
      "fill" -> createFillLayer(id = id, layerJson = layerJson)
      "fill-extrusion" -> createFillExtrusionLayer(id = id, layerJson = layerJson)
      "heatmap" -> createHeatmapLayer(id = id, layerJson = layerJson)
      "hillshade" -> createHillshadeLayer(id = id, layerJson = layerJson)
      "line" -> createLineLayer(id = id, layerJson = layerJson)
      "raster" -> createRasterLayer(id = id, layerJson = layerJson)
      "symbol" -> createSymbolLayer(id = id, layerJson = layerJson)
      else -> createUnknownLayer(id = id, layerJson = layerJson)
    }
  }

  private fun createBackgroundLayer(id: String, layerJson: JsonObject): Layer {
    return BackgroundLayer(id = id).also { layer ->
      layer.hydrateFromStyle(
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createCircleLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return CircleLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        sourceLayer = layerJson.stringOrNull("source-layer"),
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createFillLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return FillLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        sourceLayer = layerJson.stringOrNull("source-layer"),
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createFillExtrusionLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return FillExtrusionLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        sourceLayer = layerJson.stringOrNull("source-layer"),
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createHeatmapLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return HeatmapLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        sourceLayer = layerJson.stringOrNull("source-layer"),
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createHillshadeLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return HillshadeLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createLineLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return LineLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        sourceLayer = layerJson.stringOrNull("source-layer"),
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createRasterLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return RasterLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createSymbolLayer(id: String, layerJson: JsonObject): Layer {
    val sourceId =
      layerJson.stringOrNull("source") ?: return createUnknownLayer(id = id, layerJson = layerJson)
    val source = getSource(sourceId) ?: UnknownSource(id = sourceId)
    return SymbolLayer(id = id, source = source).also { layer ->
      layer.hydrateFromStyle(
        sourceLayer = layerJson.stringOrNull("source-layer"),
        minZoom = layerJson.floatOrNull("minzoom"),
        maxZoom = layerJson.floatOrNull("maxzoom"),
        visible = layerJson.visibilityOrNull(),
        properties = layerJson.toLayerPropertyJsonMap(),
      )
      layer.attachToExistingMap(impl)
    }
  }

  private fun createUnknownLayer(id: String, layerJson: JsonObject): Layer {
    return UnknownLayer(
      id = id,
      minZoom = layerJson.floatOrNull("minzoom") ?: 0f,
      maxZoom = layerJson.floatOrNull("maxzoom") ?: 24f,
      visible = layerJson.visibilityOrNull() ?: true,
    )
  }

  private fun JsonObject.toTileSetOptions(): TileSetOptions {
    return TileSetOptions(
      minZoom = intOrNull("minzoom") ?: SourceDefaults.MIN_ZOOM,
      maxZoom = intOrNull("maxzoom") ?: SourceDefaults.MAX_ZOOM,
      tileCoordinateSystem =
        when (stringOrNull("scheme")) {
          "tms" -> TileCoordinateSystem.TMS
          else -> TileCoordinateSystem.XYZ
        },
      boundingBox = boundingBoxOrNull("bounds"),
      attributionHtml = stringOrNull("attribution"),
    )
  }

  private fun JsonObject.toLayerPropertyJsonMap(): Map<String, String> {
    val properties = linkedMapOf<String, String>()
    this["filter"]?.let { properties["filter"] = it.toString() }
    this["layout"]?.asJsonObjectOrNull()?.forEach { (propertyName, propertyValue) ->
      if (propertyName != "visibility") properties[propertyName] = propertyValue.toString()
    }
    this["paint"]?.asJsonObjectOrNull()?.forEach { (propertyName, propertyValue) ->
      properties[propertyName] = propertyValue.toString()
    }
    return properties
  }

  private fun JsonObject.visibilityOrNull(): Boolean? {
    return this["layout"]?.asJsonObjectOrNull()?.stringOrNull("visibility")?.let { it != "none" }
  }

  private fun JsonObject.positionQuadOrNull(key: String): PositionQuad? {
    val points = this[key]?.asJsonArrayOrNull() ?: return null
    if (points.size != 4) return null
    val topLeft = points.getOrNull(0)?.asJsonArrayOrNull()?.toPositionOrNull() ?: return null
    val topRight = points.getOrNull(1)?.asJsonArrayOrNull()?.toPositionOrNull() ?: return null
    val bottomRight = points.getOrNull(2)?.asJsonArrayOrNull()?.toPositionOrNull() ?: return null
    val bottomLeft = points.getOrNull(3)?.asJsonArrayOrNull()?.toPositionOrNull() ?: return null
    return PositionQuad(
      topLeft = topLeft,
      topRight = topRight,
      bottomRight = bottomRight,
      bottomLeft = bottomLeft,
    )
  }

  private fun JsonObject.boundingBoxOrNull(key: String): BoundingBox? {
    val bounds = this[key]?.asJsonArrayOrNull() ?: return null
    if (bounds.size < 4) return null
    val west = bounds.doubleOrNull(0) ?: return null
    val south = bounds.doubleOrNull(1) ?: return null
    val east = bounds.doubleOrNull(2) ?: return null
    val north = bounds.doubleOrNull(3) ?: return null
    return BoundingBox(
      southwest = Position(longitude = west, latitude = south),
      northeast = Position(longitude = east, latitude = north),
    )
  }

  private fun JsonObject.stringArrayOrNull(key: String): List<String>? {
    return this[key]?.asJsonArrayOrNull()?.mapNotNull { it.contentOrNull() }
  }

  private fun JsonObject.stringOrNull(key: String): String? = this[key].contentOrNull()

  private fun JsonObject.intOrNull(key: String): Int? = stringOrNull(key)?.toIntOrNull()

  private fun JsonObject.floatOrNull(key: String): Float? = stringOrNull(key)?.toFloatOrNull()

  private fun JsonObject.booleanOrNull(key: String): Boolean? =
    stringOrNull(key)?.lowercase()?.toBooleanStrictOrNull()

  private fun JsonArray.doubleOrNull(index: Int): Double? =
    getOrNull(index).contentOrNull()?.toDoubleOrNull()

  private fun JsonArray.toPositionOrNull(): Position? {
    val longitude = doubleOrNull(0) ?: return null
    val latitude = doubleOrNull(1) ?: return null
    return Position(longitude = longitude, latitude = latitude)
  }

  private fun JsonElement?.asJsonObjectOrNull(): JsonObject? =
    runCatching { this?.jsonObject }.getOrNull()

  private fun JsonElement?.asJsonArrayOrNull(): JsonArray? =
    runCatching { this?.jsonArray }.getOrNull()

  private fun JsonElement?.contentOrNull(): String? =
    runCatching { this?.jsonPrimitive?.content }.getOrNull()
}
