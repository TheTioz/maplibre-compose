package org.maplibre.compose.util

import kotlin.test.Test
import kotlin.test.assertEquals
import org.maplibre.compose.expressions.ast.BooleanLiteral
import org.maplibre.compose.expressions.ast.NullLiteral
import org.maplibre.compose.expressions.value.BooleanValue

class ExpressionJsonTest {
  @Test
  fun nullFilterFallsBackToMatchAllArray() {
    assertEquals(MATCH_ALL_FILTER_JSON, NullLiteral.cast<BooleanValue>().toStyleFilterJson())
  }

  @Test
  fun booleanFilterLiteralsSerializeToValidArrayFilters() {
    assertEquals(MATCH_ALL_FILTER_JSON, BooleanLiteral.of(true).toStyleFilterJson())
    assertEquals(
      """["==","${'$'}type","__never__"]""",
      BooleanLiteral.of(false).toStyleFilterJson(),
    )
  }
}
