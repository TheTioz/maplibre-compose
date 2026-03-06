package org.maplibre.compose.sources

public actual sealed class Source {
  internal abstract val impl: Any?

  internal actual open val id: String
    get() = error("Source.id is not implemented for ${this::class.simpleName}")

  public actual open val attributionHtml: String
    get() = ""

  override fun toString(): String = "${this::class.simpleName}(id=\"$id\")"
}
