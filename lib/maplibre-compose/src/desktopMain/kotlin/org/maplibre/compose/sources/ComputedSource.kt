package org.maplibre.compose.sources

import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.FeatureCollection

public actual class ComputedSource : Source {
  internal override val id: String
  override val impl: Any? = Unit
  private val options: ComputedSourceOptions
  private val getFeatures: (bounds: BoundingBox, zoomLevel: Int) -> FeatureCollection<*, *>

  public actual constructor(
    id: String,
    options: ComputedSourceOptions,
    getFeatures: (bounds: BoundingBox, zoomLevel: Int) -> FeatureCollection<*, *>,
  ) {
    this.id = id
    this.options = options
    this.getFeatures = getFeatures
  }

  public actual fun invalidateBounds(bounds: BoundingBox) {}

  public actual fun invalidateTile(zoomLevel: Int, x: Int, y: Int) {}

  public actual fun setData(zoomLevel: Int, x: Int, y: Int, data: FeatureCollection<*, *>) {
    // Not supported on desktop yet, keep API surface available.
  }
}
