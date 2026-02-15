# MapLibre JS Bindings - Wasm Compatibility

This document describes the changes made to enable Kotlin/Wasm support for
`maplibre-js-bindings`.

## Overview

The library originally only supported Kotlin/JS. Kotlin/Wasm has stricter
JavaScript interop requirements that required significant changes to the
bindings.

## Changes Made

### 1. Build Configuration

**File:** `lib/maplibre-js-bindings/build.gradle.kts`

- Added `wasmJs { browser() }` target
- Added `kotlinx-browser` dependency for Wasm (provides `org.w3c.dom` types)
- Created intermediate `jsAndWasmJsMain` source set
- Added source-set opt-in for `kotlin.js.ExperimentalWasmJsInterop`

---

### 2. Array Type Replacements

All `Array<T>` types replaced with `JsArray<JsT>`:

| Original                | Replacement                  |
| ----------------------- | ---------------------------- |
| `Array<String>`         | `JsArray<JsString>`          |
| `Array<Double>`         | `JsArray<JsNumber>`          |
| `Array<Array<Double>>`  | `JsArray<JsArray<JsNumber>>` |
| `Array<DoubleArray>`    | `JsArray<JsArray<JsNumber>>` |
| `Array<LngLat>`         | `JsArray<LngLat>`            |
| `Array<Point>`          | `JsArray<Point>`             |
| `Array<*>` (Expression) | `JsArray<JsAny?>`            |

---

### 3. DOM Type Restoration

Originally, some DOM types were replaced with `JsAny` due to missing Wasm
support in the standard library. However, with **kotlinx-browser 0.5.0**, we
have restored full type safety for standard DOM types:

- `HTMLElement`
- `HTMLCanvasElement`
- `TouchEvent` (from `org.w3c.dom.events`)
- `MouseEvent` (from `org.w3c.dom.events`)
- `WheelEvent` (from `org.w3c.dom.events`)

These are now used directly in external interfaces and classes.

---

### 4. External Class/Interface JsAny Supertypes

In Wasm, `JsArray<T>` requires `T` to be a subtype of `JsAny`. We added explicit
`: JsAny` supertypes:

**Classes:**

- `LngLat : JsAny`
- `Point : JsAny`

**Interfaces:**

- `Event : JsAny`
- `GeoJsonDataDefinition : JsAny`
- `PromoteIdDefinition : JsAny`
- `MapLibreEvent<T : JsAny?>` (Base interface for events)

---

### 5. `js()` Function Restrictions

Kotlin/Wasm requires `js()` calls to be in top-level function bodies.

**Before:**

```kotlin
internal fun <T : Any> jso(): T = js("({})") as T
```

**After:**

```kotlin
private fun createEmptyJsObject(): JsAny = js("({})")
internal inline fun <T : JsAny> jso(): T = createEmptyJsObject().unsafeCast<T>()
```

---

### 6. Removed Dependencies

- Removed `kotlin.js.Json` and `kotlin.js.json()` (JS-only)
- Replaced with `JsAny` types

---

### 7. API Compatibility Follow-up

After introducing `JsArray`-based signatures, Kotlin/JS overload erasure caused
conflicts when trying to keep old `Array` overloads in some builders.

For `Map` helper ergonomics, we now provide:

- Explicit non-shadowing helpers:
  - `setStyleString(...)`
  - `setMaxBoundsArray(...)`
  - `queryRenderedFeaturesBox(...)`
- Backward-compatible aliases for existing call sites:
  - `setStyle(...)`
  - `setMaxBounds(...)`
  - `queryRenderedFeatures(...)`

These aliases are kept for source compatibility and intentionally suppress
`EXTENSION_SHADOWED_BY_MEMBER` where needed.

---

## Files Modified

| File                     | Changes                                          |
| ------------------------ | ------------------------------------------------ |
| `build.gradle.kts`       | Added wasmJs target, kotlinx-browser dep         |
| `geometry/LngLat.kt`     | Added `: JsAny`, changed `toArray()` return type |
| `geometry/Point.kt`      | Added `: JsAny`                                  |
| `map/Map.kt`             | Replaced Array types, restored DOM types         |
| `map/MapOptions.kt`      | Restored `HTMLElement` usage                     |
| `map/helpers.kt`         | Restored `HTMLElement`, replaced Array types     |
| `event/Event.kt`         | Added `: JsAny` supertype                        |
| `event/MapLibreEvent.kt` | Added `T : JsAny?` bound                         |
| `event/MapTouchEvent.kt` | Restored `TouchEvent` usage                      |
| `event/MapMouseEvent.kt` | Restored `MouseEvent` usage                      |
| `event/MapWheelEvent.kt` | Restored `WheelEvent` usage                      |
| `stylespec/sources/*.kt` | Replaced all `Array` types                       |
| `stylespec/helpers.kt`   | Changed Expression typealias, added helpers      |
| `util/jso.kt`            | Moved `js()` to top-level function               |
| `util/JsArrayHelpers.kt` | Added JsArray construction helpers               |
| `map/helpers.kt`         | Added explicit helper names + compatibility aliases |

---

## Migration Guide for Consumers

If you're upgrading from a JS-only version to the JS+Wasm-compatible version,
you'll need to update your code to work with the new types.

### Array Type Changes

All JavaScript array types have changed from Kotlin `Array<T>` to `JsArray<JsT>`:

**Before (JS-only):**

```kotlin
val layers: Array<String> = arrayOf("layer1", "layer2")
val bounds: Array<Array<Double>> = arrayOf(
  arrayOf(-74.0, 40.7),
  arrayOf(-73.9, 40.8)
)
```

**After (JS+Wasm):**

```kotlin
import org.maplibre.kmp.js.util.jsStringArrayOf
import org.maplibre.kmp.js.util.jsBoundsArrayOf

// Use helper functions (recommended)
val layers = jsStringArrayOf("layer1", "layer2")
val bounds = jsBoundsArrayOf(-74.0, 40.7, -73.9, 40.8)

// Or create manually
val layers2 = JsArray<JsString>()
layers2[0] = "layer1".toJsString()
layers2[1] = "layer2".toJsString()
```

### Working with Query Results

**Before:**

```kotlin
val features = map.queryRenderedFeatures(point, options)
// features: Array<*>
```

**After:**

```kotlin
val features = map.queryRenderedFeatures(point, options)
// features: JsArray<JsAny>

// Iterate directly
features.forEach { feature ->
  // process feature
}

// Or get length
val count = features.length
```

### Expression Filters

Expressions are now `JsArray<JsAny?>` instead of `Array<*>`. Helper functions
are provided for common patterns:

**Before:**

```kotlin
val filter: dynamic = arrayOf("==", "type", "hospital")
```

**After:**

```kotlin
import org.maplibre.kmp.js.stylespec.expression
import org.maplibre.kmp.js.stylespec.get

// Using helper functions
val filter = expression("==", get("type"), "hospital".toJsString())

// Or create manually
val filter = JsArray<JsAny?>()
filter[0] = "==".toJsString()
filter[1] = get("type")
filter[2] = "hospital".toJsString()
```

### DOM Types

DOM types are now properly typed (no changes needed if you were using them
correctly):

- `HTMLElement` - unchanged
- `HTMLCanvasElement` - unchanged
- `TouchEvent`, `MouseEvent`, `WheelEvent` - unchanged

These are provided by `kotlinx-browser` and work identically on both JS and
Wasm.

### Helper Functions

The library provides convenient helper functions for creating JsArrays:

```kotlin
import org.maplibre.kmp.js.util.*

// String arrays
val layerIds = jsStringArrayOf("roads", "buildings", "labels")

// Number arrays
val coordinates = jsNumberArrayOf(-74.0, 40.7)

// Int arrays
val sizes = jsIntArrayOf(10, 20, 30)

// Bounds arrays [[west, south], [east, north]]
val bounds = jsBoundsArrayOf(-74.0, 40.7, -73.9, 40.8)

// Generic JsArray
val mixed = jsArrayOf(1.toJsNumber(), "hello".toJsString())
```

### Expression Helpers

```kotlin
import org.maplibre.kmp.js.stylespec.*

// Simple filter
val filter = expression("==", get("type"), "hospital".toJsString())

// Complex filter
val complexFilter = expression(
  "all",
  expression("==", get("type"), "hospital".toJsString()),
  expression(">", get("beds"), 100.toJsNumber())
)

// Literal values
val literalArray = literal(jsStringArrayOf("a", "b", "c"))
```

---

## Trade-offs

| Benefit                  | Status                                           |
| ------------------------ | ------------------------------------------------ |
| Wasm support enabled     | ✅ Done                                          |
| DOM type safety          | ✅ Restored via kotlinx-browser 0.5.0            |
| Unified JS/Wasm codebase | ✅ Using jsAndWasmJsMain intermediate source set |
| Expression helpers       | ✅ Added type-safe builder functions             |
| JsArray helpers          | ✅ Added construction helpers (no conversion)    |

### Interop Opt-in

`kotlin.js.ExperimentalWasmJsInterop` opt-in is already configured in
`lib/maplibre-js-bindings/build.gradle.kts` for all source sets.
