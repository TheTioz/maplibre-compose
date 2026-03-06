package org.maplibre.compose.sources

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.maplibre.compose.test.runSuspend

class TileJsonDataResolveTest {
  @Test
  fun resolvesResourceToJsonString() {
    val tileJson = """{"tilejson":"3.0.0","tiles":["https://example.com/{z}/{x}/{y}.pbf"]}"""
    val data = TileJsonData.Resource { tileJson.encodeToByteArray() }

    val resolved = runSuspend { data.resolve() }

    assertIs<TileJsonData.JsonString>(resolved)
    assertEquals(tileJson, resolved.json)
  }

  @Test
  fun keepsUriUnchanged() {
    val data = TileJsonData.Uri("https://example.com/tilejson.json")

    val resolved = runSuspend { data.resolve() }

    assertEquals(data, resolved)
  }
}
