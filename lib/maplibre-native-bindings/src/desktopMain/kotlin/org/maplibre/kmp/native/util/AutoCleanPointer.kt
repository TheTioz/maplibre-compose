package org.maplibre.kmp.native.util

import java.lang.ref.Cleaner
import java.util.concurrent.atomic.AtomicLong
import smjni.jnigen.CalledByNative
import smjni.jnigen.ExposeToNative

@ExposeToNative
internal class AutoCleanPointer internal constructor(new: () -> Long, destroy: (Long) -> Unit) {
  private val state = NativePeerState(initialPtr = new(), destroy = destroy)

  @get:CalledByNative
  val rawPtr: Long
    get() = state.get()

  private val cleanable = cleaner.register(this, state)

  internal fun clean() = cleanable.clean()

  private class NativePeerState(initialPtr: Long, private val destroy: (Long) -> Unit) : Runnable {
    private val ptr = AtomicLong(initialPtr)

    fun get(): Long = ptr.get()

    override fun run() {
      val previous = ptr.getAndSet(0L)
      if (previous != 0L) destroy(previous)
    }
  }

  private companion object Companion {
    val cleaner: Cleaner = Cleaner.create()

    init {
      SharedLibraryLoader.load()
    }
  }
}
