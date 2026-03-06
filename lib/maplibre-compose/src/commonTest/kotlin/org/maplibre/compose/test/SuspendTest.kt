package org.maplibre.compose.test

import kotlin.coroutines.Continuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

internal fun <T> runSuspend(block: suspend () -> T): T {
  var value: T? = null
  var failure: Throwable? = null

  block.startCoroutine(
    object : Continuation<T> {
      override val context: CoroutineContext = EmptyCoroutineContext

      override fun resumeWith(result: Result<T>) {
        result.fold(onSuccess = { value = it }, onFailure = { failure = it })
      }
    }
  )

  failure?.let { throw it }
  @Suppress("UNCHECKED_CAST")
  return value as T
}
