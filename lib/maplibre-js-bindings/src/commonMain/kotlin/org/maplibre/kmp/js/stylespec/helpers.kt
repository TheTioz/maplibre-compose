package org.maplibre.kmp.js.stylespec

import org.maplibre.kmp.js.util.jso

public fun TerrainSpecification(
  source: String,
  exaggeration: Double? = null,
): TerrainSpecification = jso {
  this.source = source
  exaggeration?.let { this.exaggeration = it }
}

/**
 * MapLibre expression type.
 *
 * Expressions are arrays where the first element is an operator string,
 * followed by zero or more arguments.
 *
 * See [MapLibre Expressions](https://maplibre.org/maplibre-style-spec/expressions/)
 *
 * Example:
 * ```kotlin
 * val expr = expression("==", "type".toJsString(), "hospital".toJsString())
 * // Produces: ["==", "type", "hospital"]
 * ```
 */
public typealias Expression = JsArray<JsAny?>

/**
 * Creates a MapLibre expression with the given operator and arguments.
 *
 * @param operator The expression operator (e.g., "==", "get", "literal")
 * @param args The arguments to the operator
 * @return An Expression that can be used in filters and style properties
 *
 * Example:
 * ```kotlin
 * // Simple equality filter
 * expression("==", "type".toJsString(), "hospital".toJsString())
 *
 * // Get property value
 * expression("get", "name".toJsString())
 *
 * // Complex filter
 * expression(
 *   "all",
 *   expression("==", "type".toJsString(), "hospital".toJsString()),
 *   expression(">", expression("get", "beds".toJsString()), 100.toJsNumber())
 * )
 * ```
 */
public fun expression(operator: String, vararg args: JsAny?): Expression {
  val array = JsArray<JsAny?>()
  array[0] = operator.toJsString()
  args.forEachIndexed { index, arg ->
    array[index + 1] = arg
  }
  return array
}

/**
 * Creates a property access expression ["get", propertyName].
 *
 * @param propertyName The name of the property to access
 * @return An Expression that retrieves the property value
 *
 * Example:
 * ```kotlin
 * get("name") // ["get", "name"]
 * ```
 */
public fun get(propertyName: String): Expression = expression("get", propertyName.toJsString())

/**
 * Creates a literal value expression ["literal", value].
 *
 * @param value The literal value (array, object, etc.)
 * @return An Expression that represents a literal value
 */
public fun literal(value: JsAny?): Expression = expression("literal", value)
