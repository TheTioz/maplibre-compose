package org.maplibre.compose.sources

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.maplibre.kmp.native.map.MapLibreMap

public actual class RasterSource : Source(), DesktopStyleSource {
  internal override val id: String
  override val impl: Any? = Unit
  override val isStyleSourceAttached: Boolean
    get() = isAttachedToStyleSource
  override val attributionHtml: String
    get() = options.attributionHtml.orEmpty()

  private val uri: String
  private val tiles: List<String>
  private val options: TileSetOptions
  private val tileSize: Int
  private var isAttachedToStyleSource: Boolean = false

  public actual constructor(id: String, uri: String, tileSize: Int) : super() {
    this.id = id
    this.uri = uri
    this.tileSize = tileSize
    this.options = TileSetOptions()
    this.tiles = emptyList()
  }

  public actual constructor(
    id: String,
    tiles: List<String>,
    options: TileSetOptions,
    tileSize: Int,
  ) : super() {
    this.id = id
    this.uri = ""
    this.options = options
    this.tiles = tiles
    this.tileSize = tileSize
  }

  override fun addToMap(map: MapLibreMap) {
    map.addRasterSource(
      id = id,
      sourceData = buildSourceData(),
      isTileSet = tiles.isNotEmpty(),
      tileSize = tileSize,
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
}
