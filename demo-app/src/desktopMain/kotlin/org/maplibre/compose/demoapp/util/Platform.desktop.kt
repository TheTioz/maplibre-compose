package org.maplibre.compose.demoapp.util

import androidx.compose.foundation.layout.PaddingValues
import org.maplibre.compose.demoapp.demos.Demo
import org.maplibre.compose.demoapp.demos.DesktopLayerShowcaseDemo
import org.maplibre.compose.demoapp.demos.GestureOptionsDemo
import org.maplibre.compose.map.OrnamentOptions

actual object Platform {
  actual val name = System.getProperty("os.name")!!

  actual val version = System.getProperty("os.version")!!

  actual val supportedFeatures = setOf(PlatformFeature.LayerStyling)

  actual val extraDemos: List<Demo> = listOf(GestureOptionsDemo, DesktopLayerShowcaseDemo)

  // Ornaments not supported on desktop
  actual fun padOrnaments(options: OrnamentOptions, padding: PaddingValues) = options
}
