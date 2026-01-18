package org.maplibre.compose.map

import org.maplibre.kmp.js.geometry.Point

internal actual fun jsonStringify(obj: JsAny): String = js("JSON.stringify(obj)")

internal actual fun jsonParse(str: String): JsAny = js("JSON.parse(str)")

internal actual fun Array<String>.toJsStringArray(): JsArray<JsString> =
  this.unsafeCast<JsArray<JsString>>()

internal actual fun Array<Point>.toJsPointArray(): JsArray<Point> =
  this.unsafeCast<JsArray<Point>>()

internal actual fun createBoundsArray(
  west: Double,
  south: Double,
  east: Double,
  north: Double,
): JsArray<JsArray<JsNumber>> {
  return arrayOf(arrayOf(west, south), arrayOf(east, north))
    .unsafeCast<JsArray<JsArray<JsNumber>>>()
}
