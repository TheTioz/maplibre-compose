package org.maplibre.compose.demoapp

import androidx.compose.ui.window.singleWindowApplication
import java.nio.file.Paths

// Not working with heavyweight AWT components
// Try this later when we have off screen rendering
// System.setProperty("compose.interop.blending", "true")
// System.setProperty("compose.swing.render.on.graphics", "true")

private const val DESKTOP_ASSET_PATH_PROPERTY = "org.maplibre.compose.desktop.assetPath"

private fun resolveDemoAssetPath(): String {
  val cwd = Paths.get(System.getProperty("user.dir"))
  val repoRelative = cwd.resolve("demo-app/src/commonMain/composeResources")
  if (repoRelative.toFile().isDirectory) return repoRelative.toAbsolutePath().normalize().toString()
  val moduleRelative = cwd.resolve("src/commonMain/composeResources")
  return moduleRelative.toAbsolutePath().normalize().toString()
}

// -8<- [start:main]
fun main() {
  System.setProperty(DESKTOP_ASSET_PATH_PROPERTY, resolveDemoAssetPath())
  singleWindowApplication { DemoApp() }
}

// -8<- [end:main]
