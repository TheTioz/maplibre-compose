package org.maplibre.compose.style

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

@Immutable
public sealed interface BaseStyle {

  @Immutable public data class Uri(public val uri: String) : BaseStyle

  @Immutable
  public data class Json(public val json: String) : BaseStyle {

    public constructor(json: JsonObject) : this(json.toString())

    public constructor(
      builderAction: JsonObjectBuilder.() -> Unit
    ) : this(buildJsonObject(builderAction))
  }

  /**
   * A style loaded from a Compose resource.
   *
   * Use this to load styles from your app's `composeResources` directory.
   *
   * Example:
   * ```kotlin
   * BaseStyle.Resource { Res.readBytes("files/styles/style.json") }
   * ```
   *
   * @param loader A suspend function that returns the style JSON content as bytes. Typically this
   *   is a call to `Res.readBytes()` from your app's generated `Res` object.
   */
  @Immutable
  public class Resource(public val loader: suspend () -> ByteArray) : BaseStyle {
    override fun equals(other: Any?): Boolean = this === other

    override fun hashCode(): Int = loader.hashCode()
  }

  public companion object {
    public val Demo: Uri = Uri("https://demotiles.maplibre.org/style.json")
    public val Empty: Json = Json {
      put("version", 8)
      put("name", "MapLibre Compose")
      putJsonObject("metadata") {}
      putJsonObject("sources") {}
      putJsonArray("layers") {}
    }
  }
}

/**
 * Resolves a [BaseStyle] to a non-resource variant that can be passed to the native map.
 * - [BaseStyle.Resource] is loaded and converted to [BaseStyle.Json]
 * - Other variants are returned unchanged
 */
public suspend fun BaseStyle.resolve(): BaseStyle =
  when (this) {
    is BaseStyle.Resource -> BaseStyle.Json(loader().decodeToString())
    else -> this
  }

/**
 * Remembers and resolves a [BaseStyle], handling async loading of [BaseStyle.Resource].
 *
 * Returns [BaseStyle.Empty] while a resource-based style is loading.
 */
@Composable
internal fun rememberResolvedStyle(style: BaseStyle): BaseStyle {
  var resolvedStyle by remember { mutableStateOf<BaseStyle?>(null) }
  LaunchedEffect(style) { resolvedStyle = style.resolve() }
  return resolvedStyle ?: BaseStyle.Empty
}
