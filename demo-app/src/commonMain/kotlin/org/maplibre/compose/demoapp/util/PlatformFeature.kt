package org.maplibre.compose.demoapp.util

enum class PlatformFeature {
  InteropBlending,
  LayerStyling,
  FeaturePicking,
  StyleImages,
  UserLocation;

  companion object {
    val Everything = entries.toSet()
  }
}
