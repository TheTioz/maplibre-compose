package org.maplibre.compose.sources

import kotlinx.serialization.json.JsonObject
import org.maplibre.kmp.native.map.MapLibreMap
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Geometry
import org.maplibre.spatialk.geojson.toJson

public actual class GeoJsonSource : Source {
  internal override val id: String
  override val impl: Any? = Unit

  private var data: GeoJsonData
  private var boundMap: MapLibreMap? = null

  public actual constructor(id: String, data: GeoJsonData, options: GeoJsonOptions) {
    this.id = id
    this.data = data
    this.options = options
  }

  private val options: GeoJsonOptions

  internal fun addToMap(map: MapLibreMap) {
    boundMap = map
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
  }

  internal fun removeFromMap() {
    boundMap = null
  }

  public actual fun setData(data: GeoJsonData) {
    this.data = data
    val map = boundMap ?: return
    val (rawData, isUri) = data.toNativeData()
    map.setGeoJsonSourceData(id = id, data = rawData, isUri = isUri)
  }

  public actual fun isCluster(feature: Feature<*, JsonObject?>): Boolean {
    return "cluster_id" in feature.properties.orEmpty()
  }

  public actual fun getClusterExpansionZoom(feature: Feature<*, JsonObject?>): Double {
    val map = boundMap ?: return 0.0
    return map.getGeoJsonClusterExpansionZoom(sourceId = id, featureJson = feature.toJson())
  }

  public actual fun getClusterChildren(
    feature: Feature<*, JsonObject?>
  ): FeatureCollection<*, JsonObject?> {
    val map = boundMap ?: return EMPTY_FEATURE_COLLECTION
    val raw = map.getGeoJsonClusterChildren(sourceId = id, featureJson = feature.toJson())
    return parseFeatureCollection(raw)
  }

  public actual fun getClusterLeaves(
    feature: Feature<*, JsonObject?>,
    limit: Long,
    offset: Long,
  ): FeatureCollection<*, JsonObject?> {
    val map = boundMap ?: return EMPTY_FEATURE_COLLECTION
    val raw =
      map.getGeoJsonClusterLeaves(
        sourceId = id,
        featureJson = feature.toJson(),
        limit = limit,
        offset = offset,
      )
    return parseFeatureCollection(raw)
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
