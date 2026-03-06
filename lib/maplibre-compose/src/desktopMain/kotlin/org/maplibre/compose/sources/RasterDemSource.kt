package org.maplibre.compose.sources

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.maplibre.kmp.native.map.MapLibreMap

public actual class RasterDemSource : Source(), DesktopStyleSource {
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
  private val demEncoding: RasterDemEncoding
  private var isAttachedToStyleSource: Boolean = false

  public actual constructor(id: String, uri: String, tileSize: Int) : super() {
    this.id = id
    this.uri = uri
    this.tiles = emptyList()
    this.tileSize = tileSize
    this.options = TileSetOptions()
    this.demEncoding = RasterDemEncoding.Mapbox
  }

  public actual constructor(
    id: String,
    tiles: List<String>,
    options: TileSetOptions,
    tileSize: Int,
    demEncoding: RasterDemEncoding,
  ) : super() {
    this.id = id
    this.uri = ""
    this.tiles = tiles
    this.options = options
    this.tileSize = tileSize
    this.demEncoding = demEncoding
  }

  override fun addToMap(map: MapLibreMap) {
    map.addRasterDemSource(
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
      demEncoding = demEncoding.toNativeValue(),
    )
    isAttachedToStyleSource = true
  }

  override fun removeFromMap() {
    isAttachedToStyleSource = false
  }

  private fun buildSourceData(): String =
    if (tiles.isNotEmpty()) Json.encodeToString(tiles) else uri

  private fun RasterDemEncoding.toNativeValue(): Int =
    when (this) {
      RasterDemEncoding.Mapbox -> 0
      RasterDemEncoding.Terrarium -> 1
      else ->
        throw UnsupportedOperationException(
          "RasterDemEncoding.Custom is not supported on desktop."
        )
    }
}
