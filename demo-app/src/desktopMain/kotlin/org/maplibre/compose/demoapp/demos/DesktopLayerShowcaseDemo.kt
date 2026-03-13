package org.maplibre.compose.demoapp.demos

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.demoapp.DemoState
import org.maplibre.compose.demoapp.design.CardColumn
import org.maplibre.compose.demoapp.design.Subheading
import org.maplibre.compose.demoapp.design.SwitchListItem
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.format
import org.maplibre.compose.expressions.dsl.offset
import org.maplibre.compose.expressions.dsl.span
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.BackgroundLayer
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.HeatmapLayer
import org.maplibre.compose.layers.HillshadeLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.RasterDemEncoding
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.sources.rememberRasterDemSource
import org.maplibre.compose.sources.rememberRasterSource
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Polygon
import org.maplibre.spatialk.geojson.Position

object DesktopLayerShowcaseDemo : Demo {
  override val name = "Desktop layer showcase"

  private val sceneCenter = Position(7.94, 46.64)

  override val region =
    BoundingBox(southwest = Position(7.78, 46.54), northeast = Position(8.14, 46.74))

  override val mapContentVisibilityState = mutableStateOf(false)

  private var showBackground by mutableStateOf(true)
  private var showRaster by mutableStateOf(true)
  private var showHillshade by mutableStateOf(true)
  private var showFill by mutableStateOf(true)
  private var showLine by mutableStateOf(true)
  private var showFillExtrusion by mutableStateOf(true)
  private var showHeatmap by mutableStateOf(true)
  private var showCircle by mutableStateOf(true)
  private var showSymbol by mutableStateOf(true)

  @Composable
  override fun MapContent(state: DemoState, isOpen: Boolean) {
    val rasterSource =
      rememberRasterSource(
        tiles = listOf("https://tile.openstreetmap.org/{z}/{x}/{y}.png"),
        options = TileSetOptions(maxZoom = 19, attributionHtml = "OpenStreetMap contributors"),
        tileSize = 256,
      )
    val terrainSource =
      rememberRasterDemSource(
        tiles = listOf("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"),
        options = TileSetOptions(maxZoom = 15, attributionHtml = "AWS Terrain Tiles"),
        tileSize = 256,
        encoding = RasterDemEncoding.Terrarium,
      )
    val fillSource = rememberGeoJsonSource(GeoJsonData.Features(fillFeatures))
    val routeSource = rememberGeoJsonSource(GeoJsonData.Features(routeFeatures))
    val extrusionSource = rememberGeoJsonSource(GeoJsonData.Features(extrusionFeatures))
    val pointSource = rememberGeoJsonSource(GeoJsonData.Features(labelFeatures))
    val heatSource = rememberGeoJsonSource(GeoJsonData.Features(heatmapFeatures))

    LaunchedEffect(isOpen) {
      if (isOpen) {
        state.cameraState.position =
          CameraPosition(target = sceneCenter, zoom = 11.6, bearing = -24.0, tilt = 52.0)
      }
    }

    Anchor.Top {
      if (showBackground) {
        BackgroundLayer(
          id = "desktop-showcase-background",
          color = const(Color(0xFFF0E2D1)),
          opacity = const(0.22f),
        )
      }

      if (showRaster) {
        RasterLayer(
          id = "desktop-showcase-raster",
          source = rasterSource,
          opacity = const(0.55f),
          saturation = const(-0.45f),
          contrast = const(0.12f),
        )
      }

      if (showHillshade) {
        HillshadeLayer(
          id = "desktop-showcase-hillshade",
          source = terrainSource,
          shadowColor = const(Color(0xFF24312B)),
          highlightColor = const(Color(0xFFF5EAD7)),
          accentColor = const(Color(0xFF9B6C46)),
          exaggeration = const(0.28f),
        )
      }

      if (showFill) {
        FillLayer(
          id = "desktop-showcase-fill",
          source = fillSource,
          color = const(Color(0xFF4AA5D8)),
          opacity = const(0.34f),
          outlineColor = const(Color(0xFF1B5B78)),
        )
      }

      if (showLine) {
        LineLayer(
          id = "desktop-showcase-line",
          source = routeSource,
          color = const(Color(0xFFF08C2E)),
          width = const(4.dp),
          opacity = const(0.95f),
          cap = const(LineCap.Round),
          join = const(LineJoin.Round),
        )
      }

      if (showFillExtrusion) {
        FillExtrusionLayer(
          id = "desktop-showcase-fill-extrusion",
          source = extrusionSource,
          color = const(Color(0xFFC65D3A)),
          opacity = const(0.92f),
          height = feature["height"].asNumber(),
        )
      }

      if (showHeatmap) {
        HeatmapLayer(
          id = "desktop-showcase-heatmap",
          source = heatSource,
          maxZoom = 11.7f,
          radius = const(28.dp),
          intensity = const(1.35f),
          weight = feature["weight"].asNumber(),
          opacity = const(0.78f),
        )
      }

      if (showCircle) {
        CircleLayer(
          id = "desktop-showcase-circle",
          source = pointSource,
          minZoom = 11f,
          color = const(Color(0xFFF08C2E)),
          radius = const(7.dp),
          strokeColor = const(Color.White),
          strokeWidth = const(2.dp),
        )
      }

      if (showSymbol) {
        SymbolLayer(
          id = "desktop-showcase-symbol",
          source = pointSource,
          minZoom = 11f,
          textField = format(span(feature["name"].asString())),
          textFont = const(listOf("Noto Sans Regular")),
          textColor = const(MaterialTheme.colorScheme.onSurface),
          textHaloColor = const(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
          textHaloWidth = const(1.dp),
          textOffset = offset(0.em, 1.1.em),
          textAllowOverlap = const(true),
          textIgnorePlacement = const(true),
        )
      }
    }
  }

  @Composable
  override fun SheetContent(state: DemoState, modifier: Modifier) {
    CardColumn(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      Text(
        text =
          "Desktop-only stack showing every newly wired layer family. Heatmap fades out around zoom 12; circles and labels fade in above it.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
      )

      Subheading(text = "Layer Visibility")
      SwitchListItem("Background", showBackground, onCheckedChange = { showBackground = it })
      SwitchListItem("Raster", showRaster, onCheckedChange = { showRaster = it })
      SwitchListItem("Hillshade", showHillshade, onCheckedChange = { showHillshade = it })
      SwitchListItem("Fill", showFill, onCheckedChange = { showFill = it })
      SwitchListItem("Line", showLine, onCheckedChange = { showLine = it })
      SwitchListItem(
        "Fill extrusion",
        showFillExtrusion,
        onCheckedChange = { showFillExtrusion = it },
      )
      SwitchListItem("Heatmap", showHeatmap, onCheckedChange = { showHeatmap = it })
      SwitchListItem("Circle", showCircle, onCheckedChange = { showCircle = it })
      SwitchListItem("Symbol", showSymbol, onCheckedChange = { showSymbol = it })
    }
  }

  private val fillFeatures =
    FeatureCollection(
      listOf(
        polygonFeature(
          name = "Lake Brienz",
          west = 7.90,
          south = 46.705,
          east = 8.07,
          north = 46.728,
        ),
        polygonFeature(name = "Lake Thun", west = 7.79, south = 46.675, east = 7.92, north = 46.699),
      )
    )

  private val routeFeatures =
    FeatureCollection(
      listOf(
        Feature(
          geometry =
            LineString(
              listOf(
                Position(7.80, 46.689),
                Position(7.86, 46.684),
                Position(7.92, 46.683),
                Position(7.99, 46.639),
                Position(8.05, 46.624),
              )
            ),
          properties = buildJsonObject { put("name", "Alpine traverse") },
        )
      )
    )

  private val extrusionFeatures =
    FeatureCollection(
      listOf(
        extrusionFeature(
          "Interlaken Hub",
          70,
          west = 7.848,
          south = 46.680,
          east = 7.858,
          north = 46.686,
        ),
        extrusionFeature(
          "Lauterbrunnen Lodge",
          110,
          west = 7.903,
          south = 46.590,
          east = 7.913,
          north = 46.596,
        ),
        extrusionFeature(
          "Grindelwald Station",
          85,
          west = 8.032,
          south = 46.620,
          east = 8.044,
          north = 46.628,
        ),
      )
    )

  private val labelFeatures =
    FeatureCollection(
      listOf(
        labelPoint("Interlaken", 7.855, 46.686),
        labelPoint("Lauterbrunnen", 7.907, 46.593),
        labelPoint("Wengen", 7.922, 46.605),
        labelPoint("Grindelwald", 8.041, 46.624),
        labelPoint("Brienz", 8.036, 46.754),
      )
    )

  private val heatmapFeatures =
    FeatureCollection(
      listOf(
        heatPoint("Harder Kulm", 7.869, 46.695, 2.4),
        heatPoint("Interlaken Ost", 7.879, 46.690, 1.2),
        heatPoint("Staubbach Falls", 7.907, 46.589, 2.8),
        heatPoint("Murren", 7.893, 46.559, 1.8),
        heatPoint("Wengen", 7.922, 46.605, 1.7),
        heatPoint("Mannlichen", 7.942, 46.618, 1.5),
        heatPoint("First", 8.037, 46.660, 2.3),
        heatPoint("Grindelwald", 8.041, 46.624, 2.6),
        heatPoint("Brienzer Rothorn", 8.056, 46.792, 1.9),
        heatPoint("Giessbach", 8.024, 46.728, 1.4),
      )
    )

  private fun labelPoint(
    name: String,
    longitude: Double,
    latitude: Double,
  ): Feature<Point, JsonObject> =
    Feature(
      geometry = Point(Position(longitude, latitude)),
      properties = buildJsonObject { put("name", name) },
    )

  private fun heatPoint(
    name: String,
    longitude: Double,
    latitude: Double,
    weight: Double,
  ): Feature<Point, JsonObject> =
    Feature(
      geometry = Point(Position(longitude, latitude)),
      properties =
        buildJsonObject {
          put("name", name)
          put("weight", weight)
        },
    )

  private fun polygonFeature(
    name: String,
    west: Double,
    south: Double,
    east: Double,
    north: Double,
  ): Feature<Polygon, JsonObject> =
    Feature(
      geometry = rectangle(west = west, south = south, east = east, north = north),
      properties = buildJsonObject { put("name", name) },
    )

  private fun extrusionFeature(
    name: String,
    height: Int,
    west: Double,
    south: Double,
    east: Double,
    north: Double,
  ): Feature<Polygon, JsonObject> =
    Feature(
      geometry = rectangle(west = west, south = south, east = east, north = north),
      properties =
        buildJsonObject {
          put("name", name)
          put("height", height)
        },
    )

  private fun rectangle(west: Double, south: Double, east: Double, north: Double): Polygon =
    Polygon(
      listOf(
        Position(west, south),
        Position(west, north),
        Position(east, north),
        Position(east, south),
        Position(west, south),
      )
    )
}
