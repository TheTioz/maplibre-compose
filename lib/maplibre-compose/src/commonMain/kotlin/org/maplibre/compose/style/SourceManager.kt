package org.maplibre.compose.style

import org.maplibre.compose.sources.Source

internal class SourceManager(private val node: StyleNode) {

  private val baseSources = node.style.getSources().associateBy { it.id }
  private val counter = ReferenceCounter<Source>()
  private val sourceIds = IncrementingId("source")

  /** Receives updates on changes to the style */
  internal var state: StyleState? = null

  internal fun getBaseSource(id: String): Source? {
    return baseSources[id]
  }

  internal fun nextId(): String = sourceIds.next()

  internal fun addReference(source: Source) {
    require(source.id !in baseSources) { "Source ID '${source.id}' already exists in base style" }
    counter.increment(source) {
      if (node.style.getSource(source.id) == null) {
        node.logger?.i { "Adding source ${source.id}" }
        node.style.addSource(source)
      }
    }
  }

  internal fun ensureAttached(source: Source) {
    when (getBaseSource(source.id)) {
      null -> {
        if (node.style.getSource(source.id) == null) {
          node.logger?.i { "Attaching source ${source.id} before layer add" }
          node.style.addSource(source)
        }
      }
      source -> return
      else -> error("Source id '${source.id}' conflicts with a base source")
    }
  }

  internal fun removeReference(source: Source) {
    require(source.id !in baseSources) {
      "Source ID '${source.id}' is part of the base style and can't be removed here"
    }
    counter.decrement(source) {
      node.logger?.i { "Removing source ${source.id}" }
      node.style.removeSource(source)
      state?.reloadSources()
    }
  }

  internal fun applyChanges() {
    state?.reloadSources()
  }
}
