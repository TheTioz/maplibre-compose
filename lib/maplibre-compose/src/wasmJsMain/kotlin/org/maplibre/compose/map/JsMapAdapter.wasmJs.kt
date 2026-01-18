package org.maplibre.compose.map

import org.maplibre.kmp.js.geometry.Point

@JsFun("(obj) => JSON.stringify(obj)") private external fun jsonStringifyWasm(obj: JsAny): String

@JsFun("(str) => JSON.parse(str)") private external fun jsonParseWasm(str: String): JsAny

@JsFun("() => []") private external fun createJsArray(): JsArray<JsAny>

@JsFun("(arr, item) => { arr.push(item); return arr; }")
private external fun jsArrayPush(arr: JsArray<JsAny>, item: JsAny): JsArray<JsAny>

internal actual fun jsonStringify(obj: JsAny): String = jsonStringifyWasm(obj)

internal actual fun jsonParse(str: String): JsAny = jsonParseWasm(str)

internal actual fun Array<String>.toJsStringArray(): JsArray<JsString> {
  val jsArray = createJsArray().unsafeCast<JsArray<JsString>>()
  for (s in this) {
    jsArrayPush(jsArray.unsafeCast<JsArray<JsAny>>(), s.toJsString())
  }
  return jsArray
}

internal actual fun Array<Point>.toJsPointArray(): JsArray<Point> {
  val jsArray = createJsArray().unsafeCast<JsArray<Point>>()
  for (p in this) {
    jsArrayPush(jsArray.unsafeCast<JsArray<JsAny>>(), p)
  }
  return jsArray
}

internal actual fun createBoundsArray(
  west: Double,
  south: Double,
  east: Double,
  north: Double,
): JsArray<JsArray<JsNumber>> {
  val sw = createJsArray().unsafeCast<JsArray<JsNumber>>()
  jsArrayPush(sw.unsafeCast<JsArray<JsAny>>(), west.toJsNumber())
  jsArrayPush(sw.unsafeCast<JsArray<JsAny>>(), south.toJsNumber())

  val ne = createJsArray().unsafeCast<JsArray<JsNumber>>()
  jsArrayPush(ne.unsafeCast<JsArray<JsAny>>(), east.toJsNumber())
  jsArrayPush(ne.unsafeCast<JsArray<JsAny>>(), north.toJsNumber())

  val result = createJsArray().unsafeCast<JsArray<JsArray<JsNumber>>>()
  jsArrayPush(result.unsafeCast<JsArray<JsAny>>(), sw.unsafeCast<JsAny>())
  jsArrayPush(result.unsafeCast<JsArray<JsAny>>(), ne.unsafeCast<JsAny>())
  return result
}
