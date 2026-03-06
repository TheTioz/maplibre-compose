# Fork patch notes

Tracking notes for `TheTioz/maplibre-compose` (branch `jni-desktop-styling`)
divergence from `maplibre/maplibre-compose` `main`.

This file records local fixes that were **dropped during an upstream sync**
because upstream independently fixed the same problem, so we can re-apply them
if upstream's version turns out to be insufficient.

---

## 2026-06-16 sync (rebase onto upstream `main` @ commit on 2026-06-13)

### Desktop close-crash fix — partially superseded

Our commit `00e959cd "fix(desktop): prevent crash when closing map window"`
(2026-03-04) overlapped with upstream PRs:

- **#776 / #778** — "Fix desktop map removal teardown"
- **#779** — "Fix desktop map initialization at zero size"
- **#775** — "Add desktop Vulkan canvas backend"

**Kept** (native/JNI null-safety, upstream did not touch these — still active in
our branch):

- `lib/.../util/AutoCleanPointer.kt` — idempotent, thread-safe native-peer
  cleanup via `AtomicLong` (`rawPtr` returns `0` after cleanup; `destroy` runs
  at most once).
- `lib/.../cpp/maplibre_map.cpp` — `withMapWrapper` null-checks `ptr == 0` and
  `wrapper == nullptr || wrapper->map == nullptr` before dereferencing.

**Dropped in favour of upstream** (re-apply only if the close/zero-size crash
returns). The code below is what our commit had; upstream replaced each with its
own version.

#### `MapCanvas.kt` — `paint()`

```kotlin
override fun paint(g: Graphics) {
  if (!isDisplayable) return   // our guard: don't render after removal
  renderer?.render()
}
```

Upstream instead added `if (width <= 0 || height <= 0) return` (zero-size guard,
#779). These target *different* cases — if we ever see a paint-after-removal
crash, re-add the `!isDisplayable` guard alongside upstream's.

#### `MapCanvas.kt` — `removeNotify()`

```kotlin
override fun removeNotify() {
  val mapToDispose = map
  val rendererToDispose = renderer
  map = null
  renderer = null

  mapToDispose?.dispose()
  rendererToDispose?.dispose()

  super.removeNotify()

  // HACK: force repaint to avoid a ghost map on macOS
  val root = SwingUtilities.getWindowAncestor(this)
  if (root != null) {
    val oWidth = root.width
    val oHeight = root.height
    root.size = Dimension(oWidth + 1, oHeight + 1)
    root.size = Dimension(oWidth, oHeight)
  }
}
```

Upstream rewrote this with a `try { dispose… } finally { super.removeNotify() }`
structure and **removed the macOS resize HACK entirely**. If the macOS ghost-map
artifact reappears, the resize hack above is the thing to restore.

#### `CanvasRenderer.kt` — disposed guard

```kotlin
@Volatile private var disposed: Boolean = false

fun dispose() {
  if (disposed) return          // idempotent
  disposed = true
  nativePeer.clean()
}

// in the render scheduling path:
if (disposed || !canvas.isDisplayable) return
EventQueue.invokeLater {
  if (!disposed && canvas.isDisplayable) runOnce()
}
```

Upstream uses a plainer `isDisposed` flag without `@Volatile`, without the
idempotency guard, and without the `canvas.isDisplayable` recheck. If we hit a
threading race on dispose, re-add `@Volatile` + the `isDisplayable` rechecks.

#### `canvas_frontend.cpp`

### `MapWrapper` destructor — superseded by member ordering

Our commit `ce225607 "desktop: add source support and native style lookup"`
added an explicit `~MapWrapper()` that did `map.reset(); observer.reset();` to
ensure the map tears down before the observer it references. Upstream instead
declares `observer` before `map`, so reverse-declaration-order destruction
already destroys `map` first. We took upstream's version and dropped the
redundant destructor. If the member declaration order ever changes, restore:

```cpp
~MapWrapper() {
  // mbgl::Map stores the observer by reference, so the observer must stay
  // alive until the map has finished tearing down.
  map.reset();
  observer.reset();
}
```

### `canvas_frontend.cpp`

Our version cast a cached `ptr` directly:

```cpp
auto* frontend = reinterpret_cast<maplibre_jni::CanvasRenderer*>(ptr);
```

and the base code carried a `// TODO: something in here is segfaulting on Linux`
comment. Upstream removed that TODO (root-caused the segfault) and fetches the
pointer via `getNativePointer(env, renderer)`. We took upstream's version.
