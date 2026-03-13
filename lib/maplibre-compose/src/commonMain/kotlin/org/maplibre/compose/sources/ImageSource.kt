package org.maplibre.compose.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import org.maplibre.compose.util.PositionQuad
import org.maplibre.compose.util.toImageBitmap

/** A map data source of an image placed at a given position. */
public expect class ImageSource : Source {
  /** Create an ImageSource from coordinates and a bitmap image. */
  public constructor(id: String, position: PositionQuad, image: ImageBitmap)

  /** Create an ImageSource from coordinates and an image URI. */
  public constructor(id: String, position: PositionQuad, uri: String)

  /** Updates the latitude and longitude of the four corners of the image. */
  public fun setBounds(bounds: PositionQuad)

  /** Updates the source image to a bitmap. */
  public fun setImage(image: ImageBitmap)

  /** Updates the source image URI. */
  public fun setUri(uri: String)
}

/** Remember a new [ImageSource] from the given [uri]. */
@Composable
public fun rememberImageSource(position: PositionQuad, uri: String): ImageSource =
  rememberUserSource(
    factory = { ImageSource(id = it, position = position, uri = uri) },
    update = {
      setBounds(position)
      setUri(uri)
    },
  )

/** Remember a new [ImageSource] from the given [bitmap]. */
@Composable
public fun rememberImageSource(position: PositionQuad, bitmap: ImageBitmap): ImageSource =
  rememberUserSource(
    factory = { ImageSource(id = it, position = position, image = bitmap) },
    update = {
      setBounds(position)
      setImage(bitmap)
    },
  )

/** Remember a new [ImageSource] from the given [ImageData]. */
@Composable
public fun rememberImageSource(position: PositionQuad, data: ImageData): ImageSource {
  var resolvedData by remember {
    mutableStateOf<ImageData?>(data.takeUnless { it is ImageData.Resource })
  }
  LaunchedEffect(data.resolutionKey) { resolvedData = data.resolve() }

  val currentData =
    when (data) {
      is ImageData.Resource -> resolvedData ?: EMPTY_IMAGE_DATA
      else -> data
    }

  return rememberUserSource(
    factory = {
      when (val d = currentData) {
        is ImageData.Uri -> ImageSource(id = it, position = position, uri = d.uri)
        is ImageData.Bitmap -> ImageSource(id = it, position = position, image = d.bitmap)
        is ImageData.Resource -> error("ImageData.Resource must be resolved before use.")
      }
    },
    update = {
      setBounds(position)
      when (val d = currentData) {
        is ImageData.Uri -> setUri(d.uri)
        is ImageData.Bitmap -> setImage(d.bitmap)
        is ImageData.Resource -> error("ImageData.Resource must be resolved before use.")
      }
    },
  )
}

private val EMPTY_IMAGE_DATA: ImageData = ImageData.Bitmap(intArrayOf(0).toImageBitmap(1, 1))
