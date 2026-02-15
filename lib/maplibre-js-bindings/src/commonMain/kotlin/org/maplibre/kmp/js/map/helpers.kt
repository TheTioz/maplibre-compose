package org.maplibre.kmp.js.map

import org.maplibre.kmp.js.geometry.LngLat
import org.maplibre.kmp.js.geometry.Point
import org.maplibre.kmp.js.stylespec.Expression
import org.maplibre.kmp.js.util.jso
import org.maplibre.kmp.js.util.jsNumberArrayOf
import org.maplibre.kmp.js.util.jsStringArrayOf
import org.w3c.dom.HTMLElement

public fun CameraOptions(around: LngLat? = null, pitch: Double? = null): CameraOptions = jso {
  this.around = around
  this.pitch = pitch
}

public fun CenterZoomBearing(bearing: Double?, center: LngLat?, zoom: Double?): CenterZoomBearing =
  jso {
    this.bearing = bearing
    this.center = center
    this.zoom = zoom
  }

public fun EaseToOptions(
  center: LngLat? = null,
  zoom: Double? = null,
  bearing: Double? = null,
  pitch: Double? = null,
  padding: PaddingOptions? = null,
  duration: Double? = null,
  easing: ((Double) -> Double)? = null,
): EaseToOptions = jso {
  center?.let { this.center = it }
  zoom?.let { this.zoom = it }
  bearing?.let { this.bearing = it }
  pitch?.let { this.pitch = it }
  padding?.let { this.padding = it }
  duration?.let { this.duration = it }
  easing?.let { this.easing = it }
}

public fun FitBoundsOptions(
  linear: Boolean? = null,
  maxZoom: Double? = null,
  offset: Point? = null,
  center: LngLat? = null,
  zoom: Double? = null,
  bearing: Double? = null,
  pitch: Double? = null,
  speed: Double? = null,
  curve: Double? = null,
  maxDuration: Double? = null,
  minZoom: Double? = null,
  padding: PaddingOptions? = null,
  screenSpeed: Double? = null,
): FitBoundsOptions = jso {
  linear?.let { this.linear = it }
  maxZoom?.let { this.maxZoom = it }
  offset?.let { this.offset = it }
  center?.let { this.center = it }
  zoom?.let { this.zoom = it }
  bearing?.let { this.bearing = it }
  pitch?.let { this.pitch = it }
  speed?.let { this.speed = it }
  curve?.let { this.curve = it }
  maxDuration?.let { this.maxDuration = it }
  minZoom?.let { this.minZoom = it }
  padding?.let { this.padding = it }
  screenSpeed?.let { this.screenSpeed = it }
}

public fun FlyToOptions(
  center: LngLat? = null,
  zoom: Double? = null,
  bearing: Double? = null,
  pitch: Double? = null,
  speed: Double? = null,
  curve: Double? = null,
  maxDuration: Double? = null,
  minZoom: Double? = null,
  padding: PaddingOptions? = null,
  screenSpeed: Double? = null,
): FlyToOptions = jso {
  center?.let { this.center = it }
  zoom?.let { this.zoom = it }
  bearing?.let { this.bearing = it }
  pitch?.let { this.pitch = it }
  speed?.let { this.speed = it }
  curve?.let { this.curve = it }
  maxDuration?.let { this.maxDuration = it }
  minZoom?.let { this.minZoom = it }
  padding?.let { this.padding = it }
  screenSpeed?.let { this.screenSpeed = it }
}

public fun JumpToOptions(
  center: LngLat? = null,
  zoom: Double? = null,
  bearing: Double? = null,
  pitch: Double? = null,
  padding: PaddingOptions? = null,
): JumpToOptions = jso {
  center?.let { this.center = it }
  zoom?.let { this.zoom = it }
  bearing?.let { this.bearing = it }
  pitch?.let { this.pitch = it }
  padding?.let { this.padding = it }
}

public fun MapOptions(
  container: HTMLElement,
  disableAttributionControl: Boolean = false,
): MapOptions = jso {
  this.container = container
  if (disableAttributionControl) {
    this.attributionControl = false.toJsBoolean()
  }
}

public fun PaddingOptions(
  top: Double? = null,
  bottom: Double? = null,
  left: Double? = null,
  right: Double? = null,
): PaddingOptions = jso {
  top?.let { this.top = it }
  bottom?.let { this.bottom = it }
  left?.let { this.left = it }
  right?.let { this.right = it }
}

public fun QueryRenderedFeaturesOptions(
  availableImages: JsArray<JsString>? = null,
  layers: JsArray<JsString>? = null,
  filter: Expression? = null,
  validate: Boolean? = null,
): QueryRenderedFeaturesOptions = jso {
  availableImages?.let { this.availableImages = it }
  layers?.let { this.layers = it }
  filter?.let { this.filter = it }
  validate?.let { this.validate = it }
}

/**
 * Creates a QueryRenderedFeaturesOptions with Kotlin-friendly parameters.
 *
 * @param layers List of layer IDs to query (e.g., listOf("roads", "buildings"))
 * @param filter Expression filter to apply
 */
public fun QueryRenderedFeaturesOptions(
  availableImages: List<String>? = null,
  layers: List<String>? = null,
  filter: Expression? = null,
  validate: Boolean? = null,
): QueryRenderedFeaturesOptions = QueryRenderedFeaturesOptions(
  availableImages = availableImages?.let { jsStringArrayOf(*it.toTypedArray()) },
  layers = layers?.let { jsStringArrayOf(*it.toTypedArray()) },
  filter = filter,
  validate = validate,
)

public fun CameraForBoundsOptions(
  maxZoom: Double? = null,
  offset: Point? = null,
  padding: PaddingOptions? = null,
  around: LngLat? = null,
  pitch: Double? = null,
  bearing: Double? = null,
  center: LngLat? = null,
  zoom: Double? = null,
): CameraForBoundsOptions = jso {
  maxZoom?.let { this.maxZoom = it }
  offset?.let { this.offset = it }
  padding?.let { this.padding = it }
  around?.let { this.around = it }
  pitch?.let { this.pitch = it }
  bearing?.let { this.bearing = it }
  center?.let { this.center = it }
  zoom?.let { this.zoom = it }
}

/** Sets style from a Kotlin [String] without relying on JS member overload resolution. */
public fun Map.setStyleString(style: String): Unit = setStyle(style.toJsString())

/** Backward-compatible alias kept for source compatibility. */
@Suppress("EXTENSION_SHADOWED_BY_MEMBER")
public fun Map.setStyle(style: String): Unit = setStyleString(style)

/** Sets max bounds from Kotlin arrays without requiring manual JsArray conversion. */
public fun Map.setMaxBoundsArray(bounds: Array<DoubleArray>?): Unit =
  setMaxBounds(
    bounds?.let {
      val jsBounds = JsArray<JsArray<JsNumber>>()
      it.forEachIndexed { index, pair -> jsBounds[index] = jsNumberArrayOf(*pair) }
      jsBounds
    }
  )

/** Backward-compatible alias kept for source compatibility. */
public fun Map.setMaxBounds(bounds: Array<DoubleArray>?): Unit = setMaxBoundsArray(bounds)

/** Queries rendered features with a Kotlin array box. */
public fun Map.queryRenderedFeaturesBox(
  box: Array<Point>,
  options: QueryRenderedFeaturesOptions,
): JsArray<JsAny> {
  val jsBox = JsArray<Point>()
  box.forEachIndexed { index, point -> jsBox[index] = point }
  return queryRenderedFeatures(box = jsBox, options = options)
}

/** Queries rendered features with a Kotlin array box and default options. */
public fun Map.queryRenderedFeaturesBox(box: Array<Point>): JsArray<JsAny> {
  val jsBox = JsArray<Point>()
  box.forEachIndexed { index, point -> jsBox[index] = point }
  return queryRenderedFeatures(box = jsBox)
}

/** Backward-compatible alias kept for source compatibility. */
@Suppress("EXTENSION_SHADOWED_BY_MEMBER")
public fun Map.queryRenderedFeatures(
  box: Array<Point>,
  options: QueryRenderedFeaturesOptions,
): JsArray<JsAny> = queryRenderedFeaturesBox(box, options)

/** Backward-compatible alias kept for source compatibility. */
@Suppress("EXTENSION_SHADOWED_BY_MEMBER")
public fun Map.queryRenderedFeatures(box: Array<Point>): JsArray<JsAny> =
  queryRenderedFeaturesBox(box)
