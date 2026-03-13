package org.maplibre.compose.demoapp.demos

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.demoapp.DemoState
import org.maplibre.compose.demoapp.design.CardColumn
import org.maplibre.compose.demoapp.util.PlatformFeature
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.case
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.format
import org.maplibre.compose.expressions.dsl.offset
import org.maplibre.compose.expressions.dsl.span
import org.maplibre.compose.expressions.dsl.step
import org.maplibre.compose.expressions.dsl.switch
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.sources.rememberRasterSource
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

object GeoJsonPointsDemo : Demo {
  override val name = "GeoJSON points"

  override val requiredFeatures = setOf(PlatformFeature.LayerStyling)

  override val region =
    BoundingBox(southwest = Position(5.95, 45.75), northeast = Position(10.7, 47.95))

  override val mapContentVisibilityState = mutableStateOf(true)

  private val points =
    FeatureCollection(
      listOf(
        swissPoint("Zurich", "metro", 3, 8.5417, 47.3769),
        swissPoint("Geneva", "metro", 3, 6.1432, 46.2044),
        swissPoint("Basel", "metro", 2, 7.5886, 47.5596),
        swissPoint("Bern", "capital", 2, 7.4474, 46.9480),
        swissPoint("Lausanne", "lakefront", 2, 6.6323, 46.5197),
        swissPoint("Lugano", "lakefront", 2, 8.9511, 46.0037),
        swissPoint("Zermatt", "alpine", 1, 7.7491, 46.0207),
        swissPoint("St. Moritz", "alpine", 1, 9.8370, 46.4970),
      )
    )

  @Composable
  override fun MapContent(state: DemoState, isOpen: Boolean) {
    val osmSource =
      rememberRasterSource(
        tiles = listOf("https://tile.openstreetmap.org/{z}/{x}/{y}.png"),
        options =
          TileSetOptions(maxZoom = 19, attributionHtml = "&copy; OpenStreetMap contributors"),
        tileSize = 256,
      )
    val pointSource = rememberGeoJsonSource(GeoJsonData.Features(points))

    Anchor.Bottom { RasterLayer(id = "osm-basemap", source = osmSource) }

    Anchor.At(state.selectedStyle.anchorBelowSymbols) {
      CircleLayer(
        id = "swiss-points-shadow",
        source = pointSource,
        color = const(Color.Black.copy(alpha = 0.22f)),
        radius =
          step(
            input = feature["importance"].asNumber(),
            fallback = const(7.dp),
            2 to const(9.dp),
            3 to const(11.dp),
          ),
        blur = const(0.75f),
        translate = offset(0.dp, 1.5.dp),
      )

      CircleLayer(
        id = "swiss-points",
        source = pointSource,
        color =
          switch(
            input = feature["category"].asString(),
            case("metro", const(Color(0xFF0D6EFD))),
            case("capital", const(Color(0xFFE67700))),
            case("lakefront", const(Color(0xFF2B8A3E))),
            case("alpine", const(Color(0xFF5F3DC4))),
            fallback = const(MaterialTheme.colorScheme.primary),
          ),
        radius =
          step(
            input = feature["importance"].asNumber(),
            fallback = const(5.dp),
            2 to const(7.dp),
            3 to const(9.dp),
          ),
        strokeWidth = const(2.dp),
        strokeColor = const(MaterialTheme.colorScheme.surface),
      )

      SymbolLayer(
        id = "swiss-points-labels",
        source = pointSource,
        textField = format(span(feature["name"].asString())),
        textFont = const(listOf("Noto Sans Regular")),
        textColor = const(MaterialTheme.colorScheme.onSurface),
        textHaloColor = const(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
        textHaloWidth = const(1.dp),
        textOffset = offset(0.em, 1.1.em),
        textAllowOverlap = const(false),
        textIgnorePlacement = const(false),
      )
    }
  }

  @Composable
  override fun SheetContent(state: DemoState, modifier: Modifier) {
    CardColumn(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      Text(
        text = "Bundled GeoJSON FeatureCollection rendered with styled circles and labels.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
      )
      PointLegendItem("Metro", "Blue", "Zurich, Geneva, Basel")
      PointLegendItem("Capital", "Amber", "Bern")
      PointLegendItem("Lakefront", "Green", "Lausanne, Lugano")
      PointLegendItem("Alpine", "Violet", "Zermatt, St. Moritz")
    }
  }

  private fun swissPoint(
    name: String,
    category: String,
    importance: Int,
    longitude: Double,
    latitude: Double,
  ): Feature<Point, JsonObject> =
    Feature(
      geometry = Point(Position(longitude, latitude)),
      properties =
        buildJsonObject {
          put("name", name)
          put("category", category)
          put("importance", importance)
        },
    )
}

@Composable
private fun PointLegendItem(title: String, colorName: String, examples: String) {
  ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text("$colorName markers: $examples") },
  )
}
