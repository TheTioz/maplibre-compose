package org.maplibre.compose.sources

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.maplibre.compose.test.runSuspend

class GeoJsonDataResolveTest {
  @Test
  fun resolvesResourceToJsonString() {
    val geoJson = """{"type":"FeatureCollection","features":[]}"""
    val data = GeoJsonData.Resource { geoJson.encodeToByteArray() }

    val resolved = runSuspend { data.resolve() }

    assertIs<GeoJsonData.JsonString>(resolved)
    assertEquals(geoJson, resolved.json)
  }

  @Test
  fun keepsUriUnchanged() {
    val data = GeoJsonData.Uri("https://example.com/data.geojson")

    val resolved = runSuspend { data.resolve() }

    assertEquals(data, resolved)
  }
}
