package org.maplibre.compose.layers

internal actual sealed class Layer {
  abstract val impl: Any?

  actual open val id: String
    get() = error("Layer.id is not implemented for ${this::class.simpleName}")

  actual open var minZoom: Float
    get() = error("Layer.minZoom is not implemented for ${this::class.simpleName}")
    set(value) {
      error("Layer.minZoom is not implemented for ${this::class.simpleName}")
    }

  actual open var maxZoom: Float
    get() = error("Layer.maxZoom is not implemented for ${this::class.simpleName}")
    set(value) {
      error("Layer.maxZoom is not implemented for ${this::class.simpleName}")
    }

  actual open var visible: Boolean
    get() = error("Layer.visible is not implemented for ${this::class.simpleName}")
    set(value) {
      error("Layer.visible is not implemented for ${this::class.simpleName}")
    }

  override fun toString() = "${this::class.simpleName}(id=\"$id\")"
}
