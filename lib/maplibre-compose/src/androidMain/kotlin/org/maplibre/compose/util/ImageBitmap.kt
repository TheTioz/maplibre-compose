package org.maplibre.compose.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

internal actual fun IntArray.toImageBitmap(width: Int, height: Int): ImageBitmap {
  return Bitmap.createBitmap(this, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

internal actual fun ByteArray.decodeToImageBitmap(): ImageBitmap {
  return BitmapFactory.decodeByteArray(this, 0, size).asImageBitmap()
}
