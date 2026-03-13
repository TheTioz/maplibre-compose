package org.maplibre.compose.demoapp.demos

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.maplibre.compose.demoapp.DemoState
import org.maplibre.compose.demoapp.design.CardColumn
import org.maplibre.compose.demoapp.util.PlatformFeature
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.rememberVectorSource
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position

object VectorSourceDemo : Demo {
  override val name = "Vector source"

  override val requiredFeatures = setOf(PlatformFeature.LayerStyling)

  override val region =
    BoundingBox(southwest = Position(-125.0, 24.0), northeast = Position(-66.0, 49.0))

  override val mapContentVisibilityState = mutableStateOf(true)

  @Composable
  override fun MapContent(state: DemoState, isOpen: Boolean) {
    val vectorSource =
      rememberVectorSource(
        tiles = listOf("https://demotiles.maplibre.org/tiles/{z}/{x}/{y}.pbf"),
        options = TileSetOptions(maxZoom = 6),
      )

    Anchor.At(state.selectedStyle.anchorBelowSymbols) {
      FillLayer(
        id = "vector-countries-fill",
        source = vectorSource,
        sourceLayer = "countries",
        color = const(Color(0xFFD4E6F1)),
        opacity = const(0.6f),
        outlineColor = const(Color(0xFF5B9BD5)),
      )

      LineLayer(
        id = "vector-countries-border",
        source = vectorSource,
        sourceLayer = "countries",
        color = const(Color(0xFF2C3E50)),
        width = const(1.5.dp),
        opacity = const(0.8f),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
      )
    }
  }

  @Composable
  override fun SheetContent(state: DemoState, modifier: Modifier) {
    CardColumn(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      Text(
        text =
          "Vector tiles from MapLibre demo tiles rendered with FillLayer and LineLayer. " +
            "Shows country boundaries using the 'countries' source layer.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
