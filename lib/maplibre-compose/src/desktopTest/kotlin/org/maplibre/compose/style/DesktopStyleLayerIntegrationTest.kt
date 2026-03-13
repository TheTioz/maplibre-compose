package org.maplibre.compose.style

import java.awt.Canvas
import java.awt.Frame
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.maplibre.compose.layers.BackgroundLayer
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.layers.HeatmapLayer
import org.maplibre.compose.layers.HillshadeLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.GeoJsonOptions
import org.maplibre.compose.sources.GeoJsonSource
import org.maplibre.compose.sources.RasterDemSource
import org.maplibre.compose.sources.RasterSource
import org.maplibre.kmp.native.camera.CameraChangeMode
import org.maplibre.kmp.native.map.CanvasRenderer
import org.maplibre.kmp.native.map.ClientOptions
import org.maplibre.kmp.native.map.MapLibreMap
import org.maplibre.kmp.native.map.MapLoadError
import org.maplibre.kmp.native.map.MapMode
import org.maplibre.kmp.native.map.MapObserver
import org.maplibre.kmp.native.map.MapOptions
import org.maplibre.kmp.native.map.RenderFrameStatus
import org.maplibre.kmp.native.map.RenderMode
import org.maplibre.kmp.native.map.ResourceOptions
import org.maplibre.kmp.native.util.Size

class DesktopStyleLayerIntegrationTest {
  @Test
  fun roundTripsNewDesktopLayerFamiliesFromNativeStyle() {
    withDesktopStyle { map, style ->
      val geoJsonSource =
        GeoJsonSource(
          id = "geojson-source",
          data = GeoJsonData.JsonString(EMPTY_FEATURE_COLLECTION_JSON),
          options = GeoJsonOptions(),
        )
      val rasterSource = RasterSource(id = "raster-source", uri = "https://example.com/raster.json")
      val rasterDemSource = RasterDemSource(id = "dem-source", uri = "https://example.com/dem.json")

      style.addSource(geoJsonSource)
      style.addSource(rasterSource)
      style.addSource(rasterDemSource)

      style.addLayer(BackgroundLayer(id = "background-layer"))
      style.addLayer(LineLayer(id = "line-layer", source = geoJsonSource))
      style.addLayer(FillExtrusionLayer(id = "fill-extrusion-layer", source = geoJsonSource))
      style.addLayer(HeatmapLayer(id = "heatmap-layer", source = geoJsonSource))
      style.addLayer(SymbolLayer(id = "symbol-layer", source = geoJsonSource))
      style.addLayer(RasterLayer(id = "raster-layer", source = rasterSource))
      style.addLayer(HillshadeLayer(id = "hillshade-layer", source = rasterDemSource))

      val reparsedStyle = DesktopStyle(map)

      assertIs<BackgroundLayer>(reparsedStyle.getLayer("background-layer"))
      assertIs<LineLayer>(reparsedStyle.getLayer("line-layer"))
      assertIs<FillExtrusionLayer>(reparsedStyle.getLayer("fill-extrusion-layer"))
      assertIs<HeatmapLayer>(reparsedStyle.getLayer("heatmap-layer"))
      assertIs<SymbolLayer>(reparsedStyle.getLayer("symbol-layer"))
      assertIs<RasterLayer>(reparsedStyle.getLayer("raster-layer"))
      assertIs<HillshadeLayer>(reparsedStyle.getLayer("hillshade-layer"))

      assertStyleType(map, "background-layer", "background")
      assertStyleType(map, "line-layer", "line")
      assertStyleType(map, "fill-extrusion-layer", "fill-extrusion")
      assertStyleType(map, "heatmap-layer", "heatmap")
      assertStyleType(map, "symbol-layer", "symbol")
      assertStyleType(map, "raster-layer", "raster")
      assertStyleType(map, "hillshade-layer", "hillshade")
    }
  }

  @Test
  fun reparsedLayerStaysBoundToNativeStyle() {
    withDesktopStyle { map, style ->
      val geoJsonSource =
        GeoJsonSource(
          id = "geojson-source",
          data = GeoJsonData.JsonString(EMPTY_FEATURE_COLLECTION_JSON),
          options = GeoJsonOptions(),
        )
      style.addSource(geoJsonSource)
      style.addLayer(LineLayer(id = "line-layer", source = geoJsonSource))

      val reparsedLayer = DesktopStyle(map).getLayer("line-layer")
      assertIs<LineLayer>(reparsedLayer)

      reparsedLayer.minZoom = 3f
      reparsedLayer.visible = false

      val layerJson = requireNotNull(map.getStyleLayerJSON("line-layer"))
      val parsed = Json.parseToJsonElement(layerJson).jsonObject
      assertEquals("3.0", parsed["minzoom"]?.jsonPrimitive?.content)
      assertEquals("none", parsed["layout"]?.jsonObject?.get("visibility")?.jsonPrimitive?.content)
    }
  }

  private fun assertStyleType(map: MapLibreMap, layerId: String, expectedType: String) {
    val layerJson = requireNotNull(map.getStyleLayerJSON(layerId))
    val parsed = Json.parseToJsonElement(layerJson).jsonObject
    assertEquals(expectedType, parsed["type"]?.jsonPrimitive?.content)
  }

  private fun withDesktopStyle(block: (MapLibreMap, DesktopStyle) -> Unit) {
    val harness = DesktopMapHarness.create()
    try {
      block(harness.map, DesktopStyle(harness.map))
    } finally {
      harness.close()
    }
  }

  private class DesktopMapHarness
  private constructor(
    private val frame: Frame,
    private val renderer: CanvasRenderer,
    internal val map: MapLibreMap,
  ) : AutoCloseable {
    override fun close() {
      map.dispose()
      renderer.dispose()
      runOnEdtAndWait { frame.dispose() }
    }

    companion object {
      fun create(): DesktopMapHarness {
        NativeBindingsTestLoader.ensureLoaded()

        val frameRef = AtomicReference<Frame>()
        val canvasRef = AtomicReference<Canvas>()
        runOnEdtAndWait {
          val frame = Frame("desktop-style-test")
          val canvas = Canvas()
          canvas.setSize(TEST_SIZE.width.toInt(), TEST_SIZE.height.toInt())
          frame.add(canvas)
          frame.setSize(TEST_SIZE.width.toInt(), TEST_SIZE.height.toInt())
          frame.isVisible = true
          frameRef.set(frame)
          canvasRef.set(canvas)
        }

        val frame = frameRef.get()
        val canvas = canvasRef.get()
        val renderer = CanvasRenderer(canvas, 1f)
        renderer.setSize(TEST_SIZE)

        val observer = TestMapObserver()
        val cacheDir = Files.createTempDirectory("desktop-style-test-cache")
        val map =
          MapLibreMap(
            frontend = renderer,
            observer = observer,
            options = MapOptions(mapMode = MapMode.STATIC, size = TEST_SIZE, pixelRatio = 1f),
            resourceOptions = ResourceOptions(cachePath = cacheDir.toString()),
            clientOptions = ClientOptions(name = "desktop-style-test", version = "1"),
          )
        map.loadStyleJSON(EMPTY_STYLE_JSON)
        observer.awaitStyleLoaded(renderer)
        return DesktopMapHarness(frame = frame, renderer = renderer, map = map)
      }
    }
  }

  private class TestMapObserver : MapObserver {
    private val styleLoaded = CountDownLatch(1)
    private val loadError = AtomicReference<String?>()

    override fun onDidFinishLoadingStyle() {
      styleLoaded.countDown()
    }

    override fun onDidFailLoadingMap(error: MapLoadError, message: String) {
      loadError.set("${error.name}: $message")
    }

    override fun onWillStartRenderingFrame() {}

    override fun onDidFinishRenderingFrame(status: RenderFrameStatus) {}

    override fun onWillStartRenderingMap() {}

    override fun onDidFinishRenderingMap(mode: RenderMode) {}

    override fun onCameraWillChange(mode: CameraChangeMode) {}

    override fun onCameraDidChange(mode: CameraChangeMode) {}

    fun awaitStyleLoaded(renderer: CanvasRenderer) {
      repeat(200) {
        if (styleLoaded.await(10, TimeUnit.MILLISECONDS)) return
        renderer.runOnce()
        renderer.render()
      }
      val failureMessage = loadError.get()?.let { " Style load failed: $it" }.orEmpty()
      assertTrue(false, "Timed out waiting for style load.$failureMessage")
    }
  }

  companion object {
    private val TEST_SIZE = Size(64, 64)
    private const val EMPTY_STYLE_JSON = """{"version":8,"sources":{},"layers":[]}"""
    private const val EMPTY_FEATURE_COLLECTION_JSON =
      """{"type":"FeatureCollection","features":[]}"""

    private fun runOnEdtAndWait(block: () -> Unit) {
      if (SwingUtilities.isEventDispatchThread()) {
        block()
      } else {
        SwingUtilities.invokeAndWait(block)
      }
    }
  }

  private object NativeBindingsTestLoader {
    @Volatile private var loaded = false

    fun ensureLoaded() {
      if (loaded) return

      val nativeDirectory = locateNativeDirectory()
      if (currentOs() != "windows") {
        System.loadLibrary("jawt")
      }
      libraryNamesForCurrentOs().forEach { fileName ->
        val path = nativeDirectory.resolve(fileName)
        if (Files.exists(path)) {
          System.load(path.toAbsolutePath().toString())
        }
      }
      markSharedLibraryLoaderLoaded()
      loaded = true
    }

    private fun locateNativeDirectory(): Path {
      val resourcesRoot = findResourcesRoot()
      val mainLibraryName = mainLibraryNameForCurrentOs()

      Files.walk(resourcesRoot).use { paths ->
        return paths
          .filter { Files.isRegularFile(it) && it.fileName.toString() == mainLibraryName }
          .findFirst()
          .orElseThrow {
            IllegalStateException(
              "Could not locate native test library '$mainLibraryName' under $resourcesRoot"
            )
          }
          .parent
      }
    }

    private fun findResourcesRoot(): Path {
      var current = Path.of(System.getProperty("user.dir")).toAbsolutePath()
      repeat(6) {
        val candidate =
          current
            .resolve("lib")
            .resolve("maplibre-native-bindings-jni")
            .resolve("build")
            .resolve("resources")
        if (Files.exists(candidate)) return candidate
        current = current.parent ?: return@repeat
      }
      throw IllegalStateException(
        "Could not locate lib/maplibre-native-bindings-jni/build/resources from ${System.getProperty("user.dir")}"
      )
    }

    private fun markSharedLibraryLoaderLoaded() {
      val loaderClass = Class.forName("org.maplibre.kmp.native.util.SharedLibraryLoader")
      val instance = loaderClass.getField("INSTANCE").get(null)
      val loadedField = loaderClass.getDeclaredField("loaded")
      loadedField.isAccessible = true
      loadedField.setBoolean(instance, true)
    }

    private fun mainLibraryNameForCurrentOs(): String {
      return when (currentOs()) {
        "windows" -> "maplibre-jni.dll"
        "macos" -> "libmaplibre-jni.dylib"
        else -> "libmaplibre-jni.so"
      }
    }

    private fun libraryNamesForCurrentOs(): List<String> {
      return when (currentOs()) {
        "windows" ->
          if (currentArch() == "aarch64") {
            listOf(
              "icudt74.dll",
              "icuuc74.dll",
              "icuin74.dll",
              "zlib1.dll",
              "libpng16.dll",
              "jpeg62.dll",
              "libwebpdecoder.dll",
              "uv.dll",
              "libcurl.dll",
              "maplibre-jni.dll",
            )
          } else {
            listOf("maplibre-jni.dll")
          }
        "macos" -> listOf("libmaplibre-jni.dylib")
        else -> listOf("libmaplibre-jni.so")
      }
    }

    private fun currentOs(): String {
      return when (val os = System.getProperty("os.name").lowercase()) {
        "mac os x" -> "macos"
        else -> os.substringBefore(' ')
      }
    }

    private fun currentArch(): String {
      return when (val arch = System.getProperty("os.arch").lowercase()) {
        "x86_64" -> "amd64"
        else -> arch
      }
    }
  }
}
