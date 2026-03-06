package org.maplibre.compose.sources

public actual class UnknownSource(
  internal override val id: String = "unknown-source",
  override val attributionHtml: String = "",
  override val impl: Any? = null,
) : Source()
