package org.maplibre.compose.layers

internal actual class UnknownLayer(
  override val id: String = "unknown-layer",
  override var minZoom: Float = 0f,
  override var maxZoom: Float = 24f,
  override var visible: Boolean = true,
  override val impl: Any? = null,
) : Layer()
