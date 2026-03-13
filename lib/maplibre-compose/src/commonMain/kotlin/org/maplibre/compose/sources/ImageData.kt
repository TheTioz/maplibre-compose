package org.maplibre.compose.sources

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import org.maplibre.compose.util.decodeToImageBitmap

/**
 * Represents image data that can be loaded from various sources for use with [ImageSource].
 *
 * Use this to specify the image content for an [ImageSource] overlay on the map.
 */
@Immutable
public sealed interface ImageData {

  /**
   * Image loaded from a URI.
   *
   * @param uri URI pointing to an image file
   */
  @Immutable public data class Uri(val uri: String) : ImageData

  /**
   * Image provided as an [ImageBitmap].
   *
   * @param bitmap The image bitmap
   */
  @Immutable public data class Bitmap(val bitmap: ImageBitmap) : ImageData

  /**
   * Image loaded from a Compose resource.
   *
   * Use this to load images from your app's `composeResources` directory.
   *
   * Example:
   * ```kotlin
   * ImageData.Resource("files/images/overlay.png") {
   *   Res.readBytes("files/images/overlay.png")
   * }
   * ```
   *
   * When creating a resource inline inside a composable, pass a stable [key] such as the resource
   * path. This prevents redundant reloads on recomposition.
   *
   * @param key A stable identifier for this resource load.
   * @param loader A suspend function that returns the image content as bytes. Typically this is a
   *   call to `Res.readBytes()` from your app's generated `Res` object.
   */
  @Immutable
  public class Resource(public val key: Any, public val loader: suspend () -> ByteArray) :
    ImageData {
    public constructor(loader: suspend () -> ByteArray) : this(loader, loader)

    override fun equals(other: Any?): Boolean = other is Resource && key == other.key

    override fun hashCode(): Int = key.hashCode()
  }
}

/**
 * Resolves [ImageData] to a non-resource variant that can be passed to the native map.
 * - [ImageData.Resource] is loaded and converted to [ImageData.Bitmap]
 * - Other variants are returned unchanged
 */
public suspend fun ImageData.resolve(): ImageData =
  when (this) {
    is ImageData.Resource -> ImageData.Bitmap(loader().decodeToImageBitmap())
    else -> this
  }

internal val ImageData.resolutionKey: Any
  get() =
    when (this) {
      is ImageData.Resource -> key
      else -> this
    }
