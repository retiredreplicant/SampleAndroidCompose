package com.app.sampleandroidcompose.domain.model

/**
 * The result of a network request: either Success with the data, or Failure with the reason.
 * Returning this instead of throwing makes failure part of the function's type, so callers
 * can't forget to handle it.
 *
 * `sealed`: every subtype must be declared in this module, so the compiler knows the complete
 * list. A `when (result)` covering Success and Failure needs no `else` branch, and adding a new
 * subtype turns every incomplete `when` into a compile error.
 *
 * <T> is a generic type parameter: the type of the data on success. For example,
 * NetworkOperation<Unit> means "succeeded, with nothing to return" (refresh… only reports
 * success; the data itself arrives through the observe… Flows).
 */
sealed interface NetworkOperation<T> {
    data class Success<T>(val data: T): NetworkOperation<T>
    // Failure carries no data, but keeps <T> so it can be returned wherever a NetworkOperation<T> is expected
    data class Failure<T>(val error: DataError): NetworkOperation<T>
}
