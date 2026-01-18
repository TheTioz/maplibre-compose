package org.maplibre.kmp.js.util

/**
 * Creates a JsArray from the given elements.
 *
 * Example:
 * ```kotlin
 * val array = jsArrayOf(1.toJsNumber(), 2.toJsNumber(), 3.toJsNumber())
 * ```
 */
public fun <T : JsAny?> jsArrayOf(vararg elements: T): JsArray<T> {
  val array = JsArray<T>()
  elements.forEachIndexed { index, element ->
    array[index] = element
  }
  return array
}

/**
 * Creates a JsArray of JsString from Kotlin Strings.
 *
 * Example:
 * ```kotlin
 * val layers = jsStringArrayOf("roads", "buildings", "labels")
 * ```
 */
public fun jsStringArrayOf(vararg strings: String): JsArray<JsString> {
  val array = JsArray<JsString>()
  strings.forEachIndexed { index, s ->
    array[index] = s.toJsString()
  }
  return array
}

/**
 * Creates a JsArray of JsNumber from Kotlin Doubles.
 *
 * Example:
 * ```kotlin
 * val coordinates = jsNumberArrayOf(-74.0, 40.7)
 * ```
 */
public fun jsNumberArrayOf(vararg numbers: Double): JsArray<JsNumber> {
  val array = JsArray<JsNumber>()
  numbers.forEachIndexed { index, n ->
    array[index] = n.toJsNumber()
  }
  return array
}

/**
 * Creates a JsArray of JsNumber from Kotlin Ints.
 *
 * Example:
 * ```kotlin
 * val sizes = jsIntArrayOf(10, 20, 30)
 * ```
 */
public fun jsIntArrayOf(vararg numbers: Int): JsArray<JsNumber> {
  val array = JsArray<JsNumber>()
  numbers.forEachIndexed { index, n ->
    array[index] = n.toJsNumber()
  }
  return array
}

/**
 * Creates a nested JsArray for coordinate bounds: [[west, south], [east, north]].
 *
 * Example:
 * ```kotlin
 * val bounds = jsBoundsArrayOf(-74.0, 40.7, -73.9, 40.8)
 * map.setMaxBounds(bounds)
 * ```
 */
public fun jsBoundsArrayOf(
  west: Double,
  south: Double,
  east: Double,
  north: Double,
): JsArray<JsArray<JsNumber>> {
  val array = JsArray<JsArray<JsNumber>>()
  array[0] = jsNumberArrayOf(west, south)
  array[1] = jsNumberArrayOf(east, north)
  return array
}
