package org.maplibre.kmp.js.util

private fun createEmptyJsObject(): JsAny = js("({})")

internal inline fun <T : JsAny> jso(): T = createEmptyJsObject().unsafeCast<T>()

internal inline fun <T : JsAny> jso(block: T.() -> Unit): T = jso<T>().apply(block)
