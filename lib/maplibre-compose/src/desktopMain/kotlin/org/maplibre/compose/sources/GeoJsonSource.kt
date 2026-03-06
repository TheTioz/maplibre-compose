package org.maplibre.compose.sources

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.maplibre.kmp.native.map.MapLibreMap
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Geometry
import org.maplibre.spatialk.geojson.toJson

internal interface GeoJsonSourceMap {
  fun addGeoJsonSource(
    id: String,
    data: String,
    isUri: Boolean,
    minZoom: Int,
    maxZoom: Int,
    buffer: Int,
    tolerance: Double,
    lineMetrics: Boolean,
    cluster: Boolean,
    clusterRadius: Int,
    clusterMaxZoom: Int,
    clusterMinPoints: Int,
  )

  fun setGeoJsonSourceData(id: String, data: String, isUri: Boolean)

  fun getGeoJsonClusterExpansionZoom(sourceId: String, featureJson: String): Double

  fun getGeoJsonClusterChildren(sourceId: String, featureJson: String): String

  fun getGeoJsonClusterLeaves(
    sourceId: String,
    featureJson: String,
    limit: Long,
    offset: Long,
  ): String

  fun hasSource(sourceId: String): Boolean
}

internal class MapLibreGeoJsonSourceMap(private val map: MapLibreMap) : GeoJsonSourceMap {
  override fun addGeoJsonSource(
    id: String,
    data: String,
    isUri: Boolean,
    minZoom: Int,
    maxZoom: Int,
    buffer: Int,
    tolerance: Double,
    lineMetrics: Boolean,
    cluster: Boolean,
    clusterRadius: Int,
    clusterMaxZoom: Int,
    clusterMinPoints: Int,
  ) {
    map.addGeoJsonSource(
      id = id,
      data = data,
      isUri = isUri,
      minZoom = minZoom,
      maxZoom = maxZoom,
      buffer = buffer,
      tolerance = tolerance,
      lineMetrics = lineMetrics,
      cluster = cluster,
      clusterRadius = clusterRadius,
      clusterMaxZoom = clusterMaxZoom,
      clusterMinPoints = clusterMinPoints,
    )
  }

  override fun setGeoJsonSourceData(id: String, data: String, isUri: Boolean) {
    map.setGeoJsonSourceData(id = id, data = data, isUri = isUri)
  }

  override fun getGeoJsonClusterExpansionZoom(sourceId: String, featureJson: String): Double {
    return map.getGeoJsonClusterExpansionZoom(sourceId = sourceId, featureJson = featureJson)
  }

  override fun getGeoJsonClusterChildren(sourceId: String, featureJson: String): String {
    return map.getGeoJsonClusterChildren(sourceId = sourceId, featureJson = featureJson)
  }

  override fun getGeoJsonClusterLeaves(
    sourceId: String,
    featureJson: String,
    limit: Long,
    offset: Long,
  ): String {
    return map.getGeoJsonClusterLeaves(
      sourceId = sourceId,
      featureJson = featureJson,
      limit = limit,
      offset = offset,
    )
  }

  override fun hasSource(sourceId: String): Boolean {
    val sources =
      runCatching {
          Json.parseToJsonElement(map.getStyleJSON()).jsonObject["sources"]?.jsonObject
        }
        .getOrNull()
        ?: return false
    return sourceId in sources
  }
}

public actual class GeoJsonSource : Source(), DesktopStyleSource {
  internal override val id: String
  override val impl: Any? = Unit
  override val isStyleSourceAttached: Boolean
    get() = isAttachedToStyleSource

  private var data: GeoJsonData
  private var boundMap: GeoJsonSourceMap? = null
  private var isAttachedToStyleSource: Boolean = false

  public actual constructor(id: String, data: GeoJsonData, options: GeoJsonOptions) {
    this.id = id
    this.data = data
    this.options = options
  }

  private val options: GeoJsonOptions

  override fun addToMap(map: MapLibreMap) {
    addToMap(MapLibreGeoJsonSourceMap(map))
  }

  internal fun addToMap(map: GeoJsonSourceMap) {
    val (rawData, isUri) = data.toNativeData()
    map.addGeoJsonSource(
      id = id,
      data = rawData,
      isUri = isUri,
      minZoom = options.minZoom,
      maxZoom = options.maxZoom,
      buffer = options.buffer,
      tolerance = options.tolerance.toDouble(),
      lineMetrics = options.lineMetrics,
      cluster = options.cluster,
      clusterRadius = options.clusterRadius,
      clusterMaxZoom = options.clusterMaxZoom,
      clusterMinPoints = options.clusterMinPoints,
    )
    boundMap = map
    isAttachedToStyleSource = true
  }

  override fun removeFromMap() {
    isAttachedToStyleSource = false
    boundMap = null
  }

  public actual fun setData(data: GeoJsonData) {
    this.data = data
    val (rawData, isUri) = data.toNativeData()
    withBoundSourceOrFallback(Unit) { map ->
      map.setGeoJsonSourceData(id = id, data = rawData, isUri = isUri)
    }
  }

  public actual fun isCluster(feature: Feature<*, JsonObject?>): Boolean {
    return "cluster_id" in feature.properties.orEmpty()
  }

  public actual fun getClusterExpansionZoom(feature: Feature<*, JsonObject?>): Double {
    return withBoundSourceOrFallback(0.0) { map ->
      map.getGeoJsonClusterExpansionZoom(sourceId = id, featureJson = feature.toJson())
    }
  }

  public actual fun getClusterChildren(
    feature: Feature<*, JsonObject?>
  ): FeatureCollection<*, JsonObject?> {
    return withBoundSourceOrFallback(EMPTY_FEATURE_COLLECTION) { map ->
      val raw = map.getGeoJsonClusterChildren(sourceId = id, featureJson = feature.toJson())
      parseFeatureCollection(raw)
    }
  }

  public actual fun getClusterLeaves(
    feature: Feature<*, JsonObject?>,
    limit: Long,
    offset: Long,
  ): FeatureCollection<*, JsonObject?> {
    return withBoundSourceOrFallback(EMPTY_FEATURE_COLLECTION) { map ->
      val raw =
        map.getGeoJsonClusterLeaves(
          sourceId = id,
          featureJson = feature.toJson(),
          limit = limit,
          offset = offset,
        )
      parseFeatureCollection(raw)
    }
  }

  private fun mapForInteraction(): GeoJsonSourceMap? {
    val map = boundMap ?: return null
    if (isAttachedToStyleSource) return map
    if (!map.hasSource(id)) return null
    isAttachedToStyleSource = true
    return map
  }

  private inline fun <T> withBoundSourceOrFallback(
    fallback: T,
    block: (GeoJsonSourceMap) -> T,
  ): T {
    val map = mapForInteraction() ?: return fallback
    return try {
      block(map)
    } catch (throwable: Throwable) {
      if (throwable.isMissingSourceError(sourceId = id)) {
        isAttachedToStyleSource = false
        fallback
      } else {
        throw throwable
      }
    }
  }

  private fun Throwable.isMissingSourceError(sourceId: String): Boolean {
    var current: Throwable? = this
    while (current != null) {
      val message = current.message.orEmpty()
      if ("Source" in message && sourceId in message && "does not exist" in message) return true
      current = current.cause
    }
    return false
  }

  private fun GeoJsonData.toNativeData(): Pair<String, Boolean> =
    when (this) {
      is GeoJsonData.Features -> geoJson.toJson() to false
      is GeoJsonData.JsonString -> json to false
      is GeoJsonData.Uri -> uri to true
      is GeoJsonData.Resource ->
        error(
          "GeoJsonData.Resource must be resolved before binding on desktop. " +
            "Use rememberGeoJsonSource(...) or GeoJsonData.resolve()."
        )
    }

  private fun parseFeatureCollection(json: String): FeatureCollection<Geometry, JsonObject?> {
    return FeatureCollection.fromJson(json)
  }

  private companion object {
    private val EMPTY_FEATURE_COLLECTION: FeatureCollection<Geometry, JsonObject?> =
      FeatureCollection.fromJson("""{"type":"FeatureCollection","features":[]}""")
  }
}
