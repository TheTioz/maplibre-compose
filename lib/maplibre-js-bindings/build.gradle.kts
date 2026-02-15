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

    // Create an intermediate source set for code shared between JS and WasmJS
    val jsAndWasmJsMain by creating { dependsOn(commonMain.get()) }

    jsMain {
      dependsOn(jsAndWasmJsMain)
      dependencies {
        implementation(kotlin("stdlib-js"))
        implementation(npm("maplibre-gl", libs.versions.maplibre.js.get()))
        // kotlinx-browser provides org.w3c.dom types
        api(libs.kotlinx.browser)
      }
    }

    wasmJsMain {
      dependsOn(jsAndWasmJsMain)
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
