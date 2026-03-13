package org.maplibre.compose.util

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.expressions.ast.BooleanLiteral
import org.maplibre.compose.expressions.ast.ColorLiteral
import org.maplibre.compose.expressions.ast.CompiledExpression
import org.maplibre.compose.expressions.ast.CompiledFunctionCall
import org.maplibre.compose.expressions.ast.CompiledListLiteral
import org.maplibre.compose.expressions.ast.CompiledMapLiteral
import org.maplibre.compose.expressions.ast.CompiledOptions
import org.maplibre.compose.expressions.ast.DpPaddingLiteral
import org.maplibre.compose.expressions.ast.FloatLiteral
import org.maplibre.compose.expressions.ast.NullLiteral
import org.maplibre.compose.expressions.ast.OffsetLiteral
import org.maplibre.compose.expressions.ast.StringLiteral
import org.maplibre.compose.expressions.value.BooleanValue

private val json = Json

internal fun CompiledExpression<*>.toStyleJsonOrNull(): String? =
  if (this == NullLiteral) null
  else json.encodeToString(JsonElement.serializer(), normalizeJsonLike(false))

private const val MATCH_NONE_FILTER_JSON = """["==","${'$'}type","__never__"]"""
internal const val MATCH_ALL_FILTER_JSON = """["all"]"""

internal fun CompiledExpression<BooleanValue>.toStyleFilterJson(): String =
  when (this) {
    NullLiteral -> MATCH_ALL_FILTER_JSON
    is BooleanLiteral -> if (value) MATCH_ALL_FILTER_JSON else MATCH_NONE_FILTER_JSON
    else -> toStyleJsonOrNull() ?: MATCH_ALL_FILTER_JSON
  }

private fun buildLiteralArray(
  inLiteral: Boolean,
  block: MutableList<JsonElement>.() -> Unit,
): JsonElement =
  if (inLiteral) {
    JsonArray(buildList(block))
  } else {
    JsonArray(listOf(JsonPrimitive("literal"), JsonArray(buildList(block))))
  }

private fun buildLiteralObject(
  inLiteral: Boolean,
  block: MutableMap<String, JsonElement>.() -> Unit,
): JsonElement =
  if (inLiteral) {
    JsonObject(buildMap(block))
  } else {
    JsonArray(listOf(JsonPrimitive("literal"), JsonObject(buildMap(block))))
  }

private fun CompiledExpression<*>.normalizeJsonLike(inLiteral: Boolean): JsonElement =
  when (this) {
    NullLiteral -> JsonNull
    is BooleanLiteral -> JsonPrimitive(value)
    is FloatLiteral -> JsonPrimitive(value)
    is StringLiteral -> JsonPrimitive(value)
    is OffsetLiteral ->
      buildLiteralArray(inLiteral) {
        add(JsonPrimitive(value.x))
        add(JsonPrimitive(value.y))
      }

    is ColorLiteral ->
      JsonPrimitive(
        value.toArgb().let {
          "rgba(${(it shr 16) and 0xFF}, ${(it shr 8) and 0xFF}, ${it and 0xFF}, ${value.alpha})"
        }
      )

    is DpPaddingLiteral ->
      buildLiteralArray(inLiteral) {
        add(JsonPrimitive(value.calculateTopPadding().value))
        add(JsonPrimitive(value.calculateRightPadding(LayoutDirection.Ltr).value))
        add(JsonPrimitive(value.calculateBottomPadding().value))
        add(JsonPrimitive(value.calculateLeftPadding(LayoutDirection.Ltr).value))
      }

    is CompiledFunctionCall ->
      buildJsonArray {
        add(JsonPrimitive(name))
        args.forEachIndexed { i, arg -> add(arg.normalizeJsonLike(inLiteral || isLiteralArg(i))) }
      }

    is CompiledListLiteral<*> ->
      buildLiteralArray(inLiteral) { value.forEach { add(it.normalizeJsonLike(true)) } }

    is CompiledMapLiteral<*> ->
      buildLiteralObject(inLiteral) {
        value.forEach { (key, entry) -> put(key, entry.normalizeJsonLike(true)) }
      }

    is CompiledOptions<*> ->
      buildJsonObject {
        value.forEach { (key, entry) -> put(key, entry.normalizeJsonLike(inLiteral)) }
      }
  }

internal fun String.asStyleJsonStringLiteral(): String = JsonPrimitive(this).toString()
