package org.maplibre.compose.sources

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GeoJsonSourceDesktopTest {
  @Test
  fun setDataBeforeBindingUsesLatestPayloadOnFirstAdd() {
    val source = GeoJsonSource("source-id", GeoJsonData.JsonString(INITIAL_DATA), GeoJsonOptions())
    source.setData(GeoJsonData.JsonString(SECOND_DATA))

    val map = FakeGeoJsonSourceMap()
    source.addToMap(map)

    assertEquals(1, map.addSourceCalls)
    assertEquals(SECOND_DATA, map.lastAddedData)
    assertEquals(0, map.setDataCalls)
  }

  @Test
  fun setDataIgnoresMissingSourceRaceAndRecoversWhenSourceReturns() {
    val source = GeoJsonSource("source-id", GeoJsonData.JsonString(INITIAL_DATA), GeoJsonOptions())
    val map = FakeGeoJsonSourceMap()
    source.addToMap(map)

    map.styleHasSource = false
    source.setData(GeoJsonData.JsonString(SECOND_DATA))

    assertEquals(1, map.setDataCalls)
    assertNull(map.lastSetData)

    source.setData(GeoJsonData.JsonString(THIRD_DATA))
    assertEquals(1, map.setDataCalls)
    assertNull(map.lastSetData)

    map.styleHasSource = true
    source.setData(GeoJsonData.JsonString(THIRD_DATA))

    assertEquals(2, map.setDataCalls)
    assertEquals(THIRD_DATA, map.lastSetData)
  }

  private class FakeGeoJsonSourceMap : GeoJsonSourceMap {
    var styleHasSource: Boolean = false
    var addSourceCalls: Int = 0
    var setDataCalls: Int = 0
    var lastAddedData: String? = null
    var lastSetData: String? = null

    override fun addGeoJsonSource(
      id: String,
      data: String,
      isUri: Boolean,
      minZoom: Int,
      maxZoom: Int,
      buffer: Int,
      tolerance: Double,
      lineMetrics: Boolean,
      cluster: Boolean,
      clusterRadius: Int,
      clusterMaxZoom: Int,
      clusterMinPoints: Int,
    ) {
      addSourceCalls += 1
      lastAddedData = data
      styleHasSource = true
    }

    override fun setGeoJsonSourceData(id: String, data: String, isUri: Boolean) {
      setDataCalls += 1
      if (!styleHasSource) error("Source '$id' does not exist")
      lastSetData = data
    }

    override fun getGeoJsonClusterExpansionZoom(sourceId: String, featureJson: String): Double = 0.0

    override fun getGeoJsonClusterChildren(sourceId: String, featureJson: String): String =
      EMPTY_FEATURE_COLLECTION

    override fun getGeoJsonClusterLeaves(
      sourceId: String,
      featureJson: String,
      limit: Long,
      offset: Long,
    ): String = EMPTY_FEATURE_COLLECTION

    override fun hasSource(sourceId: String): Boolean = styleHasSource
  }

  private companion object {
    private const val INITIAL_DATA =
      """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":null,"properties":{"v":1}}]}"""
    private const val SECOND_DATA =
      """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":null,"properties":{"v":2}}]}"""
    private const val THIRD_DATA =
      """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":null,"properties":{"v":3}}]}"""
    private const val EMPTY_FEATURE_COLLECTION = """{"type":"FeatureCollection","features":[]}"""
  }
}
