package org.maplibre.compose.sources

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.maplibre.compose.test.runSuspend

@OptIn(ExperimentalEncodingApi::class)
class ImageDataResolveTest {
  @Test
  fun resolvesResourceToBitmap() {
    val pngBytes =
      Base64.Default.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+iX8QAAAAASUVORK5CYII="
      )
    val data = ImageData.Resource("files/images/pixel.png") { pngBytes }

    val resolved = runSuspend { data.resolve() }

    assertIs<ImageData.Bitmap>(resolved)
    assertEquals(1, resolved.bitmap.width)
    assertEquals(1, resolved.bitmap.height)
  }
}
