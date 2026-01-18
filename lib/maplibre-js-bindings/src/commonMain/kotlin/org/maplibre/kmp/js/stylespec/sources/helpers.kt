package org.maplibre.kmp.js.stylespec.sources

import org.maplibre.kmp.js.stylespec.Expression
import org.maplibre.kmp.js.util.jso
import org.maplibre.kmp.js.util.jsNumberArrayOf
import org.maplibre.kmp.js.util.jsStringArrayOf

public fun GeoJSONSourceSpecification(
  data: GeoJsonDataDefinition,
  cluster: Boolean? = null,
  clusterRadius: Int? = null,
  clusterMaxZoom: Int? = null,
  clusterMinPoints: Int? = null,
  maxzoom: Int? = null,
  attribution: String? = null,
  buffer: Int? = null,
  filter: Expression? = null,
  tolerance: Double? = null,
  clusterProperties: JsAny? = null,
  lineMetrics: Boolean? = null,
  generateId: Boolean? = null,
  promoteId: PromoteIdDefinition? = null,
): GeoJSONSourceSpecification = jso {
  this.type = "geojson"
  this.data = data
  cluster?.let { this.cluster = it }
  clusterRadius?.let { this.clusterRadius = it }
  clusterMaxZoom?.let { this.clusterMaxZoom = it }
  clusterMinPoints?.let { this.clusterMinPoints = it }
  maxzoom?.let { this.maxzoom = it }
  attribution?.let { this.attribution = it }
  buffer?.let { this.buffer = it }
  filter?.let { this.filter = it }
  tolerance?.let { this.tolerance = it }
  clusterProperties?.let { this.clusterProperties = it }
  lineMetrics?.let { this.lineMetrics = it }
  generateId?.let { this.generateId = it }
  promoteId?.let { this.promoteId = it }
}

public fun VectorSourceSpecification(
  url: String? = null,
  tiles: JsArray<JsString>? = null,
  bounds: JsArray<JsNumber>? = null,
  scheme: String? = null,
  minzoom: Int? = null,
  maxzoom: Int? = null,
  attribution: String? = null,
  promoteId: PromoteIdDefinition? = null,
  volatile: Boolean? = null,
  encoding: String? = null,
): VectorSourceSpecification = jso {
  this.type = "vector"
  url?.let { this.url = it }
  tiles?.let { this.tiles = it }
  bounds?.let { this.bounds = it }
  scheme?.let { this.scheme = it }
  minzoom?.let { this.minzoom = it }
  maxzoom?.let { this.maxzoom = it }
  attribution?.let { this.attribution = it }
  promoteId?.let { this.promoteId = it }
  volatile?.let { this.volatile = it }
  encoding?.let { this.encoding = it }
}

/**
 * Creates a VectorSourceSpecification with Kotlin-friendly parameters.
 *
 * @param tiles List of tile URLs (e.g., listOf("https://example.com/{z}/{x}/{y}.pbf"))
 * @param bounds Bounding box as [west, south, east, north]
 */
public fun VectorSourceSpecification(
  url: String? = null,
  tiles: List<String>? = null,
  bounds: List<Double>? = null,
  scheme: String? = null,
  minzoom: Int? = null,
  maxzoom: Int? = null,
  attribution: String? = null,
  promoteId: PromoteIdDefinition? = null,
  volatile: Boolean? = null,
  encoding: String? = null,
): VectorSourceSpecification = VectorSourceSpecification(
  url = url,
  tiles = tiles?.let { jsStringArrayOf(*it.toTypedArray()) },
  bounds = bounds?.let { jsNumberArrayOf(*it.toDoubleArray()) },
  scheme = scheme,
  minzoom = minzoom,
  maxzoom = maxzoom,
  attribution = attribution,
  promoteId = promoteId,
  volatile = volatile,
  encoding = encoding,
)

public fun RasterSourceSpecification(
  url: String? = null,
  tiles: JsArray<JsString>? = null,
  bounds: JsArray<JsNumber>? = null,
  minzoom: Int? = null,
  maxzoom: Int? = null,
  tileSize: Int? = null,
  scheme: String? = null,
  attribution: String? = null,
  volatile: Boolean? = null,
): RasterSourceSpecification = jso {
  this.type = "raster"
  url?.let { this.url = it }
  tiles?.let { this.tiles = it }
  bounds?.let { this.bounds = it }
  minzoom?.let { this.minzoom = it }
  maxzoom?.let { this.maxzoom = it }
  tileSize?.let { this.tileSize = it }
  scheme?.let { this.scheme = it }
  attribution?.let { this.attribution = it }
  volatile?.let { this.volatile = it }
}

/**
 * Creates a RasterSourceSpecification with Kotlin-friendly parameters.
 *
 * @param tiles List of tile URLs
 * @param bounds Bounding box as [west, south, east, north]
 */
public fun RasterSourceSpecification(
  url: String? = null,
  tiles: List<String>? = null,
  bounds: List<Double>? = null,
  minzoom: Int? = null,
  maxzoom: Int? = null,
  tileSize: Int? = null,
  scheme: String? = null,
  attribution: String? = null,
  volatile: Boolean? = null,
): RasterSourceSpecification = RasterSourceSpecification(
  url = url,
  tiles = tiles?.let { jsStringArrayOf(*it.toTypedArray()) },
  bounds = bounds?.let { jsNumberArrayOf(*it.toDoubleArray()) },
  minzoom = minzoom,
  maxzoom = maxzoom,
  tileSize = tileSize,
  scheme = scheme,
  attribution = attribution,
  volatile = volatile,
)

public fun RasterDEMSourceSpecification(
  url: String? = null,
  tiles: JsArray<JsString>? = null,
  bounds: JsArray<JsNumber>? = null,
  minzoom: Int? = null,
  maxzoom: Int? = null,
  tileSize: Int? = null,
  attribution: String? = null,
  encoding: String? = null,
  redFactor: Double? = null,
  blueFactor: Double? = null,
  greenFactor: Double? = null,
  baseShift: Double? = null,
): RasterDEMSourceSpecification = jso {
  this.type = "raster-dem"
  url?.let { this.url = it }
  tiles?.let { this.tiles = it }
  bounds?.let { this.bounds = it }
  minzoom?.let { this.minzoom = it }
  maxzoom?.let { this.maxzoom = it }
  tileSize?.let { this.tileSize = it }
  attribution?.let { this.attribution = it }
  encoding?.let { this.encoding = it }
  redFactor?.let { this.redFactor = it }
  blueFactor?.let { this.blueFactor = it }
  greenFactor?.let { this.greenFactor = it }
  baseShift?.let { this.baseShift = it }
}

/**
 * Creates a RasterDEMSourceSpecification with Kotlin-friendly parameters.
 *
 * @param tiles List of tile URLs
 * @param bounds Bounding box as [west, south, east, north]
 */
public fun RasterDEMSourceSpecification(
  url: String? = null,
  tiles: List<String>? = null,
  bounds: List<Double>? = null,
  minzoom: Int? = null,
  maxzoom: Int? = null,
  tileSize: Int? = null,
  attribution: String? = null,
  encoding: String? = null,
  redFactor: Double? = null,
  blueFactor: Double? = null,
  greenFactor: Double? = null,
  baseShift: Double? = null,
): RasterDEMSourceSpecification = RasterDEMSourceSpecification(
  url = url,
  tiles = tiles?.let { jsStringArrayOf(*it.toTypedArray()) },
  bounds = bounds?.let { jsNumberArrayOf(*it.toDoubleArray()) },
  minzoom = minzoom,
  maxzoom = maxzoom,
  tileSize = tileSize,
  attribution = attribution,
  encoding = encoding,
  redFactor = redFactor,
  blueFactor = blueFactor,
  greenFactor = greenFactor,
  baseShift = baseShift,
)

public fun ImageSourceSpecification(
  url: String,
  coordinates: JsArray<JsArray<JsNumber>>,
): ImageSourceSpecification = jso {
  this.type = "image"
  this.url = url
  this.coordinates = coordinates
}

/**
 * Creates an ImageSourceSpecification with Kotlin-friendly parameters.
 *
 * @param url URL of the image
 * @param coordinates Corner coordinates as [[lng, lat], [lng, lat], [lng, lat], [lng, lat]]
 *                    representing top-left, top-right, bottom-right, bottom-left corners
 */
public fun ImageSourceSpecification(
  url: String,
  coordinates: List<List<Double>>,
): ImageSourceSpecification = ImageSourceSpecification(
  url = url,
  coordinates = coordinates.toJsCoordinates(),
)

private fun List<List<Double>>.toJsCoordinates(): JsArray<JsArray<JsNumber>> {
  val array = JsArray<JsArray<JsNumber>>()
  forEachIndexed { index, coord ->
    array[index] = jsNumberArrayOf(*coord.toDoubleArray())
  }
  return array
}

public fun VideoSourceSpecification(
  urls: JsArray<JsString>,
  coordinates: JsArray<JsArray<JsNumber>>,
): VideoSourceSpecification = jso {
  this.type = "video"
  this.urls = urls
  this.coordinates = coordinates
}

/**
 * Creates a VideoSourceSpecification with Kotlin-friendly parameters.
 *
 * @param urls List of video URLs
 * @param coordinates Corner coordinates as [[lng, lat], [lng, lat], [lng, lat], [lng, lat]]
 */
public fun VideoSourceSpecification(
  urls: List<String>,
  coordinates: List<List<Double>>,
): VideoSourceSpecification = VideoSourceSpecification(
  urls = jsStringArrayOf(*urls.toTypedArray()),
  coordinates = coordinates.toJsCoordinates(),
)

public fun GeoJsonDataDefinition(url: String): GeoJsonDataDefinition =
  url.toJsString().unsafeCast<GeoJsonDataDefinition>()

public fun GeoJsonDataDefinition(geojson: JsAny): GeoJsonDataDefinition =
  geojson.unsafeCast<GeoJsonDataDefinition>()

public fun PromoteIdDefinition(property: String): PromoteIdDefinition =
  property.toJsString().unsafeCast<PromoteIdDefinition>()

public fun PromoteIdDefinition(layerToProperty: Map<String, String>): PromoteIdDefinition {
  val obj = createEmptyObject()
  layerToProperty.forEach { (key, value) -> setProperty(obj, key, value.toJsString()) }
  return obj.unsafeCast<PromoteIdDefinition>()
}

private fun createEmptyObject(): JsAny = js("({})")

private fun setProperty(obj: JsAny, key: String, value: JsAny): Unit = js("obj[key] = value")
