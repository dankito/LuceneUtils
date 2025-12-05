package net.dankito.utils.lucene.extensions

import java.time.Instant

/**
 * Microsecond precision should be enough for almost all cases (there are almost no clock with nanosecond precision)
 */
fun Instant.indexedValue(): Long =
    Math.addExact(Math.multiplyExact(this.epochSecond, 1_000_000L), this.nano / 1_000L)