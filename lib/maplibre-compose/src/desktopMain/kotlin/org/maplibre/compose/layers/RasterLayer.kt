package org.maplibre.compose.layers

import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.value.FloatValue
import org.maplibre.compose.expressions.value.MillisecondsValue
import org.maplibre.compose.expressions.value.RasterResampling
import org.maplibre.compose.sources.Source
import org.maplibre.kmp.native.map.MapLibreMap

internal actual class RasterLayer actual constructor(id: String, actual val source: Source) :
  DesktopLayer() {
  override val id: String = id

  override fun addToMap(map: MapLibreMap, beforeLayerId: String?) {
    map.addRasterLayer(id = id, sourceId = source.id, beforeLayerId = beforeLayerId)
    bindAfterAdd(map)
  }

  internal fun hydrateFromStyle(
    minZoom: Float?,
    maxZoom: Float?,
    visible: Boolean?,
    properties: Map<String, String>,
  ) {
    hydrateStyle(minZoom, maxZoom, visible, properties)
  }

  actual fun setRasterOpacity(opacity: CompiledExpression<FloatValue>) {
    setProperty("raster-opacity", opacity)
  }

  actual fun setRasterHueRotate(hueRotate: CompiledExpression<FloatValue>) {
    setProperty("raster-hue-rotate", hueRotate)
  }

  actual fun setRasterBrightnessMin(brightnessMin: CompiledExpression<FloatValue>) {
    setProperty("raster-brightness-min", brightnessMin)
  }

  actual fun setRasterBrightnessMax(brightnessMax: CompiledExpression<FloatValue>) {
    setProperty("raster-brightness-max", brightnessMax)
  }

  actual fun setRasterSaturation(saturation: CompiledExpression<FloatValue>) {
    setProperty("raster-saturation", saturation)
  }

  actual fun setRasterContrast(contrast: CompiledExpression<FloatValue>) {
    setProperty("raster-contrast", contrast)
  }

  actual fun setRasterResampling(resampling: CompiledExpression<RasterResampling>) {
    setProperty("raster-resampling", resampling)
  }

  actual fun setRasterFadeDuration(fadeDuration: CompiledExpression<MillisecondsValue>) {
    setProperty("raster-fade-duration", fadeDuration)
  }
}
