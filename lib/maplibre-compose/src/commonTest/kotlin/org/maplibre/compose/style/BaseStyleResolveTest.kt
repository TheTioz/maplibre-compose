package org.maplibre.compose.style

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.maplibre.compose.test.runSuspend

class BaseStyleResolveTest {
  @Test
  fun resolvesResourceToJson() {
    val json = """{"version":8,"name":"test-style"}"""
    val style = BaseStyle.Resource { json.encodeToByteArray() }

    val resolved = runSuspend { style.resolve() }

    assertIs<BaseStyle.Json>(resolved)
    assertEquals(json, resolved.json)
  }

  @Test
  fun keepsUriUnchanged() {
    val style = BaseStyle.Uri("https://example.com/style.json")

    val resolved = runSuspend { style.resolve() }

    assertEquals(style, resolved)
  }

  @Test
  fun keepsJsonUnchanged() {
    val style = BaseStyle.Json("""{"version":8}""")

    val resolved = runSuspend { style.resolve() }

    assertEquals(style, resolved)
  }
}
