package org.maplibre.compose.style

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.GeoJsonOptions
import org.maplibre.compose.sources.GeoJsonSource
import org.maplibre.compose.sources.rememberGeoJsonSource

@OptIn(ExperimentalTestApi::class)
class ResourceLifecycleTest {
  private fun makeStyleNode(): StyleNode {
    return StyleNode(SafeStyle(FakeStyle(emptyList(), emptyList(), emptyList())), null)
  }

  @Test
  fun rememberResolvedStyle_reusesKeyedResourceAcrossRecompositions() = runComposeUiTest {
    var invalidation by mutableIntStateOf(0)
    var loadCount = 0
    var latest: BaseStyle? = null

    setContent {
      invalidation
      latest =
        rememberResolvedStyle(
          BaseStyle.Resource("files/style.json") {
            loadCount++
            """{"version":8,"name":"test-style"}""".encodeToByteArray()
          }
        )
    }

    waitForIdle()
    runOnUiThread {
      assertIs<BaseStyle.Json>(latest)
      assertEquals(1, loadCount)
      invalidation++
    }

    waitForIdle()
    runOnUiThread {
      assertIs<BaseStyle.Json>(latest)
      assertEquals(1, loadCount)
    }
  }

  @Test
  fun rememberGeoJsonSource_acceptsKeyedResourceOnFirstComposition() = runComposeUiTest {
    val styleNode = makeStyleNode()
    var invalidation by mutableIntStateOf(0)
    var loadCount = 0
    var source: GeoJsonSource? = null

    setContent {
      CompositionLocalProvider(LocalStyleNode provides styleNode) {
        invalidation
        source =
          rememberGeoJsonSource(
            data =
              GeoJsonData.Resource("files/data/test.geojson") {
                loadCount++
                """{"type":"FeatureCollection","features":[]}""".encodeToByteArray()
              },
            options = GeoJsonOptions(),
          )
      }
    }

    waitForIdle()
    runOnUiThread {
      assertNotNull(source)
      assertEquals(1, loadCount)
      invalidation++
    }

    waitForIdle()
    runOnUiThread { assertEquals(1, loadCount) }
  }
}
