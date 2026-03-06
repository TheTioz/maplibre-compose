package org.maplibre.compose.sources

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.maplibre.kmp.native.map.MapLibreMap
import org.maplibre.compose.expressions.ast.Expression
import org.maplibre.compose.expressions.value.BooleanValue
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.Geometry

public actual class VectorSource : Source(), DesktopStyleSource {
  internal override val id: String
  override val impl: Any? = Unit
  override val isStyleSourceAttached: Boolean
    get() = isAttachedToStyleSource
  override val attributionHtml: String
    get() = options.attributionHtml.orEmpty()

  private val uri: String
  private val tiles: List<String>
  private val options: TileSetOptions
  private var isAttachedToStyleSource: Boolean = false

  public actual constructor(id: String, uri: String) : super() {
    this.id = id
    this.uri = uri
    this.tiles = emptyList()
    this.options = TileSetOptions()
  }

  public actual constructor(id: String, tiles: List<String>, options: TileSetOptions) : super() {
    this.id = id
    this.uri = ""
    this.tiles = tiles
    this.options = options
  }

  override fun addToMap(map: MapLibreMap) {
    map.addVectorSource(
      id = id,
      sourceData = buildSourceData(),
      isTileSet = tiles.isNotEmpty(),
      minZoom = options.minZoom,
      maxZoom = options.maxZoom,
      tileCoordinateSystem = options.tileCoordinateSystem.ordinal,
      attributionHtml = options.attributionHtml.orEmpty(),
      bboxNorth = options.boundingBox?.north ?: 0.0,
      bboxEast = options.boundingBox?.east ?: 0.0,
      bboxSouth = options.boundingBox?.south ?: 0.0,
      bboxWest = options.boundingBox?.west ?: 0.0,
      hasBoundingBox = options.boundingBox != null,
    )
    isAttachedToStyleSource = true
  }

  override fun removeFromMap() {
    isAttachedToStyleSource = false
  }

  private fun buildSourceData(): String =
    if (tiles.isNotEmpty()) Json.encodeToString(tiles) else uri

  public actual fun querySourceFeatures(
    sourceLayerIds: Set<String>,
    predicate: Expression<BooleanValue>,
  ): List<Feature<Geometry, JsonObject?>> {
    return emptyList()
  }
}
