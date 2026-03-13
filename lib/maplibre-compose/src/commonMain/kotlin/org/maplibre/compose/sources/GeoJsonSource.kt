package org.maplibre.compose.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.JsonObject
import org.maplibre.compose.expressions.ast.Expression
import org.maplibre.compose.expressions.value.ExpressionValue
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.GeoJsonObject

/** A map data source consisting of geojson data. */
public expect class GeoJsonSource : Source {
  /**
   * @param id Unique identifier for this source
   * @param data The GeoJSON data in this source
   * @param options see [GeoJsonOptions]
   */
  public constructor(id: String, data: GeoJsonData, options: GeoJsonOptions)

  public fun setData(data: GeoJsonData)

  public fun isCluster(feature: Feature<*, JsonObject?>): Boolean

  public fun getClusterExpansionZoom(feature: Feature<*, JsonObject?>): Double

  public fun getClusterChildren(feature: Feature<*, JsonObject?>): FeatureCollection<*, JsonObject?>

  public fun getClusterLeaves(
    feature: Feature<*, JsonObject?>,
    limit: Long,
    offset: Long,
  ): FeatureCollection<*, JsonObject?>
}

public sealed interface GeoJsonData {
  public data class Uri(val uri: String) : GeoJsonData

  public data class JsonString(val json: String) : GeoJsonData

  public data class Features(val geoJson: GeoJsonObject) : GeoJsonData

  /**
   * GeoJSON data loaded from a Compose resource.
   *
   * Use this to load GeoJSON data from your app's `composeResources` directory.
   *
   * Example:
   * ```kotlin
   * GeoJsonData.Resource("files/data/stations.geojson") {
   *   Res.readBytes("files/data/stations.geojson")
   * }
   * ```
   *
   * When creating a resource inline inside a composable, pass a stable [key] such as the resource
   * path. This prevents redundant reloads on recomposition.
   *
   * @param key A stable identifier for this resource load.
   * @param loader A suspend function that returns the GeoJSON content as bytes. Typically this is a
   *   call to `Res.readBytes()` from your app's generated `Res` object.
   */
  public class Resource(public val key: Any, public val loader: suspend () -> ByteArray) :
    GeoJsonData {
    public constructor(loader: suspend () -> ByteArray) : this(loader, loader)

    override fun equals(other: Any?): Boolean = other is Resource && key == other.key

    override fun hashCode(): Int = key.hashCode()
  }
}

/**
 * Resolves [GeoJsonData] to a non-resource variant that can be passed to the native map.
 * - [GeoJsonData.Resource] is loaded and converted to [GeoJsonData.JsonString]
 * - Other variants are returned unchanged
 */
public suspend fun GeoJsonData.resolve(): GeoJsonData =
  when (this) {
    is GeoJsonData.Resource -> GeoJsonData.JsonString(loader().decodeToString())
    else -> this
  }

internal val GeoJsonData.resolutionKey: Any
  get() =
    when (this) {
      is GeoJsonData.Resource -> key
      else -> this
    }

/**
 * @param minZoom Minimum zoom level at which to create vector tiles (lower means more field of view
 *   detail at low zoom levels).
 * @param maxZoom Maximum zoom level at which to create vector tiles (higher means greater detail at
 *   high zoom levels).
 * @param buffer Size of the tile buffer on each side. A value of 0 produces no buffer. A value of
 *   512 produces a buffer as wide as the tile itself. Larger values produce fewer rendering
 *   artifacts near tile edges at the cost of slower performance.
 * @param tolerance Douglas-Peucker simplification tolerance (higher means simpler geometries and
 *   faster performance).
 * @param cluster If the data is a collection of point features, setting this to `true` clusters the
 *   points by radius into groups. Cluster groups become new `Point` features in the source with
 *   additional properties: `cluster`, `cluster_id`, `point_count`, and `point_count_abbreviated`.
 *
 *   See the [MapLibre Style Spec](https://maplibre.org/maplibre-style-spec/sources/#cluster) for
 *   details.
 *
 * @param clusterRadius Radius of each cluster when clustering points, measured in 1/512ths of a
 *   tile. I.e. a value of 512 indicates a radius equal to the width of a tile.
 * @param clusterMaxZoom Max zoom to cluster points on. Clusters are re-evaluated at integer zoom
 *   levels. So, setting the max zoom to 14 means that the clusters will still be displayed on zoom
 *   14.9.
 * @param clusterMinPoints Minimum number of points necessary to form a cluster if clustering is
 *   enabled.
 * @param clusterProperties A map defining custom properties on the generated clusters if clustering
 *   is enabled, aggregating values from clustered points. The keys are the property names, the
 *   values are an aggregation mapper and reducer.
 *
 *   See [ClusterPropertyAggregator.reducer] for an example.
 *
 * @param lineMetrics Whether to calculate line distance metrics. This is required for
 *   [LineLayer][org.maplibre.compose.layers.LineLayer]s that specify a `gradient`.
 * @param synchronousUpdate Whether in-memory GeoJSON updates should be applied synchronously. This
 *   is intended for small, frequently updated sources such as live positions. Enabling it can
 *   reduce update latency but may hurt frame rate. At the moment this has an effect only on
 *   Android; other platforms ignore it. iOS support is currently blocked by
 *   [#738](https://github.com/maplibre/maplibre-compose/issues/738#issuecomment-3716900291).
 */
@Immutable
public data class GeoJsonOptions(
  val minZoom: Int = SourceDefaults.MIN_ZOOM,
  val maxZoom: Int = SourceDefaults.MAX_ZOOM,
  val buffer: Int = 128,
  val tolerance: Float = 0.375f,
  val cluster: Boolean = false,
  val clusterRadius: Int = 50,
  val clusterMinPoints: Int = 2,
  val clusterMaxZoom: Int = maxZoom - 1,
  val clusterProperties: Map<String, ClusterPropertyAggregator<*>> = emptyMap(),
  val lineMetrics: Boolean = false,
  val synchronousUpdate: Boolean = false,
) {
  public data class ClusterPropertyAggregator<T : ExpressionValue>(
    /** Produces the value of a single point, passed to the accumulation operator. */
    val mapper: Expression<T>,

    /**
     * An expression that aggregates values produced by the [mapper]. The special function
     * [org.maplibre.compose.expressions.dsl.Feature.accumulated] will return the value accumulated
     * so far, and the feature property with the name of the property will return the next value to
     * aggregate.
     *
     * Example:
     * ```kt
     * GeoJsonOptions.ClusterPropertyAggregator(
     *   mapper = feature["current_range_meters"].asNumber(),
     *   reducer = feature["total_range"].asNumber() + feature.accumulated().asNumber(),
     * )
     * ```
     */
    val reducer: Expression<T>,
  )
}

/** Remember a new [GeoJsonSource] with the given [options] from the given [GeoJsonData]. */
@Composable
public fun rememberGeoJsonSource(
  data: GeoJsonData,
  options: GeoJsonOptions = GeoJsonOptions(),
): GeoJsonSource {
  var resolvedData by remember {
    mutableStateOf<GeoJsonData?>(data.takeUnless { it is GeoJsonData.Resource })
  }
  LaunchedEffect(data.resolutionKey) { resolvedData = data.resolve() }

  val currentData =
    when (data) {
      is GeoJsonData.Resource -> resolvedData ?: EMPTY_GEO_JSON_DATA
      else -> data
    }

  return key(options) {
    rememberUserSource(
      factory = { GeoJsonSource(id = it, data = currentData, options = options) },
      update = { resolvedData?.let(::setData) },
    )
  }
}

private val EMPTY_GEO_JSON_DATA: GeoJsonData =
  GeoJsonData.JsonString("""{"type":"FeatureCollection","features":[]}""")
