package org.maplibre.compose.demoapp.demos

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.demoapp.DemoState
import org.maplibre.compose.demoapp.design.CardColumn
import org.maplibre.compose.demoapp.util.PlatformFeature
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.step
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.sources.ComputedSourceOptions
import org.maplibre.compose.sources.rememberComputedSource
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

object ComputedSourceDemo : Demo {
  override val name = "Computed source"

  override val requiredFeatures = setOf(PlatformFeature.LayerStyling)

  override val region =
    BoundingBox(southwest = Position(-180.0, -60.0), northeast = Position(180.0, 75.0))

  override val mapContentVisibilityState = mutableStateOf(true)

  @Composable
  override fun MapContent(state: DemoState, isOpen: Boolean) {
    val computedSource =
      rememberComputedSource(options = ComputedSourceOptions(minZoom = 0, maxZoom = 8)) {
        bounds,
        zoomLevel ->
        generateGrid(bounds, zoomLevel)
      }

    Anchor.At(state.selectedStyle.anchorBelowSymbols) {
      CircleLayer(
        id = "computed-grid-points",
        source = computedSource,
        color =
          step(
            input = feature["density"].asNumber(),
            fallback = const(Color(0xFF4CAF50)),
            3 to const(Color(0xFFFFC107)),
            6 to const(Color(0xFFFF5722)),
          ),
        radius =
          step(
            input = feature["density"].asNumber(),
            fallback = const(4.dp),
            3 to const(6.dp),
            6 to const(8.dp),
          ),
        opacity = const(0.8f),
      )
    }
  }

  @Composable
  override fun SheetContent(state: DemoState, modifier: Modifier) {
    CardColumn(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      Text(
        text =
          "A ComputedSource generates features on the fly based on the visible tile bounds " +
            "and zoom level. This demo creates a procedural point grid that adapts its " +
            "density to the zoom level. Useful for large procedural datasets.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
      )
    }
  }

  private fun generateGrid(bounds: BoundingBox, zoomLevel: Int): FeatureCollection<*, *> {
    // Generate a grid of points that gets denser as you zoom in
    val step = 10.0 / (1 shl zoomLevel.coerceAtMost(5))
    val features = mutableListOf<Feature<Point, *>>()

    val west = bounds.southwest.longitude
    val south = bounds.southwest.latitude
    val east = bounds.northeast.longitude
    val north = bounds.northeast.latitude

    var lon = (west / step).toInt() * step
    while (lon <= east) {
      var lat = (south / step).toInt() * step
      while (lat <= north) {
        if (lat in -85.0..85.0) {
          // Pseudo-random density value based on position
          val density = ((sin(lon * 3.7) + cos(lat * 2.3) + 2.0) / 4.0 * 9.0).toInt()
          features.add(
            Feature(
              geometry = Point(Position(lon, lat)),
              properties = buildJsonObject { put("density", density) },
            )
          )
        }
        lat += step
      }
      lon += step
    }

    return FeatureCollection(features)
  }
}
