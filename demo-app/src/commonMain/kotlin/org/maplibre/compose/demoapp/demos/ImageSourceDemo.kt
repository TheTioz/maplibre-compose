package org.maplibre.compose.demoapp.demos

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.maplibre.compose.demoapp.DemoState
import org.maplibre.compose.demoapp.design.CardColumn
import org.maplibre.compose.demoapp.util.PlatformFeature
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.sources.rememberImageSource
import org.maplibre.compose.util.PositionQuad
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position

object ImageSourceDemo : Demo {
  override val name = "Image source"

  override val requiredFeatures = setOf(PlatformFeature.LayerStyling)

  override val region =
    BoundingBox(southwest = Position(-80.5, 25.6), northeast = Position(-79.7, 25.9))

  override val mapContentVisibilityState = mutableStateOf(true)

  @Composable
  override fun MapContent(state: DemoState, isOpen: Boolean) {
    // NOAA weather radar image over south Florida
    val imageSource =
      rememberImageSource(
        position =
          PositionQuad(
            topLeft = Position(-80.425, 25.860),
            topRight = Position(-79.875, 25.860),
            bottomRight = Position(-79.875, 25.620),
            bottomLeft = Position(-80.425, 25.620),
          ),
        uri =
          "https://upload.wikimedia.org/wikipedia/commons/thumb/4/47/PNG_transparency_demonstration_1.png/280px-PNG_transparency_demonstration_1.png",
      )

    Anchor.At(state.selectedStyle.anchorBelowSymbols) {
      RasterLayer(id = "image-overlay", source = imageSource, opacity = const(0.75f))
    }
  }

  @Composable
  override fun SheetContent(state: DemoState, modifier: Modifier) {
    CardColumn(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      Text(
        text =
          "An ImageSource georeferenced over Miami, rendered with a RasterLayer. " +
            "ImageSource is useful for overlaying static images like radar, " +
            "satellite imagery, or historic maps at specific coordinates.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
