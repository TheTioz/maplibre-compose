package org.maplibre.compose.sources

import androidx.compose.runtime.Immutable

/**
 * Represents TileJSON data that can be loaded from various sources.
 *
 * TileJSON is a specification for describing map tilesets. It's used by [VectorSource] and
 * [RasterSource] to define where tile data comes from and how it should be accessed.
 *
 * @see <a href="https://github.com/mapbox/tilejson-spec/">TileJSON Specification</a>
 */
@Immutable
public sealed interface TileJsonData {

  /**
   * TileJSON loaded from a URI.
   *
   * @param uri URI pointing to a JSON file that conforms to the TileJSON specification
   */
  @Immutable public data class Uri(val uri: String) : TileJsonData

  /**
   * TileJSON provided as a JSON string.
   *
   * @param json The TileJSON content as a string
   */
  @Immutable public data class JsonString(val json: String) : TileJsonData

  /**
   * TileJSON loaded from a Compose resource.
   *
   * Use this to load TileJSON from your app's `composeResources` directory.
   *
   * Example:
   * ```kotlin
   * TileJsonData.Resource { Res.readBytes("files/tiles/openmaptiles.json") }
   * ```
   *
   * @param loader A suspend function that returns the TileJSON content as bytes. Typically this is a
   *   call to `Res.readBytes()` from your app's generated `Res` object.
   */
  @Immutable
  public class Resource(public val loader: suspend () -> ByteArray) : TileJsonData {
    override fun equals(other: Any?): Boolean = this === other

    override fun hashCode(): Int = loader.hashCode()
  }
}

/**
 * Resolves [TileJsonData] to a non-resource variant that can be passed to the native map.
 *
 * - [TileJsonData.Resource] is loaded and converted to [TileJsonData.JsonString]
 * - Other variants are returned unchanged
 */
public suspend fun TileJsonData.resolve(): TileJsonData =
  when (this) {
    is TileJsonData.Resource -> TileJsonData.JsonString(loader().decodeToString())
    else -> this
  }
