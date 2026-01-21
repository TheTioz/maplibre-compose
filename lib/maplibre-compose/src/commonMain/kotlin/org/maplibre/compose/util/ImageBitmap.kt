package org.maplibre.compose.util

import androidx.compose.ui.graphics.ImageBitmap

internal expect fun IntArray.toImageBitmap(width: Int, height: Int): ImageBitmap

/** Decodes a [ByteArray] containing encoded image data (PNG, JPEG, etc.) to an [ImageBitmap]. */
internal expect fun ByteArray.decodeToImageBitmap(): ImageBitmap
