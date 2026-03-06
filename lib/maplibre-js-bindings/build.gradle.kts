plugins {
  id("library-conventions")
  id(libs.plugins.kotlin.multiplatform.get().pluginId)
  id(libs.plugins.mavenPublish.get().pluginId)
}

mavenPublishing {
  pom {
    name = "MapLibre GL JS Bindings"
    description = "Kotlin bindings for MapLibre GL JS."
    url = "https://github.com/maplibre/maplibre-compose"
  }
}

@OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
kotlin {
  js(IR) { browser() }
  wasmJs { browser() }

  applyDefaultHierarchyTemplate()

  sourceSets {
    all { languageSettings.optIn("kotlin.js.ExperimentalWasmJsInterop") }

    // This module exposes JS/Wasm browser APIs and has no true common sources.
    // Keep the existing on-disk layout under src/commonMain for now, but compile
    // those files in platform source sets instead of metadata commonMain.
    commonMain { kotlin.setSrcDirs(emptyList<String>()) }

    jsMain {
      kotlin.srcDir("src/commonMain/kotlin")
      dependencies {
        implementation(kotlin("stdlib-js"))
        implementation(npm("maplibre-gl", libs.versions.maplibre.js.get()))
        // kotlinx-browser provides org.w3c.dom types
        api(libs.kotlinx.browser)
      }
    }

    wasmJsMain {
      kotlin.srcDir("src/commonMain/kotlin")
      dependencies {
        implementation(npm("maplibre-gl", libs.versions.maplibre.js.get()))
        // kotlinx-browser provides org.w3c.dom types
        api(libs.kotlinx.browser)
      }
    }

    commonTest.dependencies {
      implementation(kotlin("test"))
      implementation(kotlin("test-common"))
      implementation(kotlin("test-annotations-common"))
    }
  }
}
