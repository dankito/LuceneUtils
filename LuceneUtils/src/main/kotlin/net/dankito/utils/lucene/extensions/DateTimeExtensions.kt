package net.dankito.utils.lucene.extensions

import java.time.Instant

/**
 * Microsecond precision should be enough for almost all cases (there are almost no clock with nanosecond precision)
 */
fun Instant.indexedValue(): Long =
    Math.addExact(Math.multiplyExact(this.epochSecond, 1_000_000L), this.nano / 1_000L)

/**
 * As converting Instant to a Long in microseconds is good for querying and sorting, but not precise.
 * To be able to restore the exakt value, for storing we use its ISO-8601 representation.
 */
fun Instant.storedValue(): String =
    this.toString()