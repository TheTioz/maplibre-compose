package org.maplibre.compose.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** A map data source of tiled map pictures. */
public expect class RasterSource : Source {

  /**
   * @param id Unique identifier for this source
   * @param uri URI pointing to a JSON file that conforms to the
   *   [TileJSON specification](https://github.com/mapbox/tilejson-spec/)
   * @param tileSize width and height (measured in points) of each tiled image in the raster tile
   *   source
   */
  public constructor(id: String, uri: String, tileSize: Int = 512)

  /**
   * @param id Unique identifier for this source
   * @param tiles List of URIs pointing to tile images
   * @param options see [TileSetOptions]
   * @param tileSize width and height (measured in points) of each tiled image in the raster tile
   *   source
   */
  public constructor(
    id: String,
    tiles: List<String>,
    options: TileSetOptions = TileSetOptions(),
    tileSize: Int = SourceDefaults.RASTER_TILE_SIZE,
  )
}

/** Remember a new [RasterSource] with the given [tileSize] from the given [uri]. */
@Composable
public fun rememberRasterSource(
  uri: String,
  tileSize: Int = SourceDefaults.RASTER_TILE_SIZE,
): RasterSource =
  key(uri, tileSize) {
    rememberUserSource(
      factory = { RasterSource(id = it, uri = uri, tileSize = tileSize) },
      update = {},
    )
  }

/** Remember a new [RasterSource] with the given [tileSize] from the given [TileJsonData]. */
@Composable
public fun rememberRasterSource(
  data: TileJsonData,
  tileSize: Int = SourceDefaults.RASTER_TILE_SIZE,
): RasterSource {
  // Resolve resource-based data to their content
  var resolvedData by remember { mutableStateOf(data) }
  LaunchedEffect(data) { resolvedData = data.resolve() }

  return key(resolvedData, tileSize) {
    rememberUserSource(
      factory = {
        when (val d = resolvedData) {
          is TileJsonData.Uri -> RasterSource(id = it, uri = d.uri, tileSize = tileSize)
          is TileJsonData.JsonString ->
            RasterSource(id = it, uri = "data:application/json,${d.json}", tileSize = tileSize)
          is TileJsonData.Resource ->
            RasterSource(id = it, uri = "", tileSize = tileSize) // Should be resolved
        }
      },
      update = {},
    )
  }
}

@Composable
public fun rememberRasterSource(
  tiles: List<String>,
  options: TileSetOptions = TileSetOptions(),
  tileSize: Int = SourceDefaults.RASTER_TILE_SIZE,
): RasterSource =
  key(tiles, options, tileSize) {
    rememberUserSource(
      factory = { RasterSource(id = it, tiles = tiles, options = options, tileSize = tileSize) },
      update = {},
    )
  }
