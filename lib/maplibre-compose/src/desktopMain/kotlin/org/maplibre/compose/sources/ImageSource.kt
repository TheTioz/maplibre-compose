package org.maplibre.compose.sources

import androidx.compose.ui.graphics.ImageBitmap
import org.maplibre.compose.util.PositionQuad
import org.maplibre.kmp.native.map.MapLibreMap

public actual class ImageSource : Source, DesktopStyleSource {
  internal override val id: String
  override val impl: Any? = Unit
  override val isStyleSourceAttached: Boolean
    get() = isAttachedToStyleSource

  private var bounds: PositionQuad
  private var image: ImageBitmap?
  private var uri: String?
  private var map: MapLibreMap? = null
  private var isAttachedToStyleSource = false

  public actual constructor(id: String, position: PositionQuad, image: ImageBitmap) {
    this.id = id
    this.bounds = position
    this.image = image
    this.uri = null
  }

  public actual constructor(id: String, position: PositionQuad, uri: String) {
    this.id = id
    this.bounds = position
    this.uri = uri
    this.image = null
  }

  override fun addToMap(map: MapLibreMap) {
    this.map = map
    map.addImageSource(
      id = id,
      topLeftLat = bounds.topLeft.latitude,
      topLeftLon = bounds.topLeft.longitude,
      topRightLat = bounds.topRight.latitude,
      topRightLon = bounds.topRight.longitude,
      bottomRightLat = bounds.bottomRight.latitude,
      bottomRightLon = bounds.bottomRight.longitude,
      bottomLeftLat = bounds.bottomLeft.latitude,
      bottomLeftLon = bounds.bottomLeft.longitude,
    )
    isAttachedToStyleSource = true
    applyCurrentContent(map)
  }

  override fun removeFromMap() {
    map = null
    isAttachedToStyleSource = false
  }

  public actual fun setBounds(bounds: PositionQuad) {
    this.bounds = bounds
    withBoundSourceOrFallback { currentMap ->
      currentMap.setImageSourceBounds(
        id = id,
        topLeftLat = bounds.topLeft.latitude,
        topLeftLon = bounds.topLeft.longitude,
        topRightLat = bounds.topRight.latitude,
        topRightLon = bounds.topRight.longitude,
        bottomRightLat = bounds.bottomRight.latitude,
        bottomRightLon = bounds.bottomRight.longitude,
        bottomLeftLat = bounds.bottomLeft.latitude,
        bottomLeftLon = bounds.bottomLeft.longitude,
      )
    }
  }

  public actual fun setImage(image: ImageBitmap) {
    this.image = image
    this.uri = null
    withBoundSourceOrFallback { currentMap ->
      currentMap.setImageSourceImage(
        id = id,
        width = image.width,
        height = image.height,
        pixels = image.toNativePixels(),
      )
    }
  }

  public actual fun setUri(uri: String) {
    this.uri = uri
    this.image = null
    withBoundSourceOrFallback { boundMap -> boundMap.setImageSourceUri(id = id, uri = uri) }
  }

  private fun mapForInteraction(): MapLibreMap? {
    val currentMap = map ?: return null
    if (isAttachedToStyleSource) return currentMap
    if (!hasSource(currentMap)) {
      return null
    }
    isAttachedToStyleSource = true
    return currentMap
  }

  private inline fun withBoundSourceOrFallback(block: (MapLibreMap) -> Unit) {
    val currentMap = mapForInteraction() ?: return
    try {
      block(currentMap)
    } catch (throwable: Throwable) {
      if (throwable.isMissingSourceError(sourceId = id)) {
        isAttachedToStyleSource = false
      } else {
        throw throwable
      }
    }
  }

  private fun applyCurrentContent(map: MapLibreMap) {
    when {
      image != null ->
        map.setImageSourceImage(
          id = id,
          width = image!!.width,
          height = image!!.height,
          pixels = image!!.toNativePixels(),
        )
      !uri.isNullOrBlank() -> map.setImageSourceUri(id = id, uri = uri!!)
    }
  }

  private fun hasSource(map: MapLibreMap): Boolean {
    return map.hasStyleSource(id)
  }

  private fun Throwable.isMissingSourceError(sourceId: String): Boolean {
    var current: Throwable? = this
    while (current != null) {
      val message = current.message.orEmpty()
      if ("Source" in message && sourceId in message && "does not exist" in message) return true
      current = current.cause
    }
    return false
  }

  private fun ImageBitmap.toNativePixels(): IntArray {
    val pixels = IntArray(width * height)
    readPixels(pixels, stride = width)
    return pixels
  }
}
