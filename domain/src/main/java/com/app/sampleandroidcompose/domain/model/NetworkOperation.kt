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
 *
 * `out T` (covariance): NetworkOperation only ever gives a T out, never takes one in, so a
 * NetworkOperation<Sub> can be used where a NetworkOperation<Super> is expected.
 * Failure carries no data, so it's a NetworkOperation<Nothing>. Nothing is a subtype of every
 * type, so together with `out`, one Failure fits any NetworkOperation<X> and never has to be
 * rebuilt to change its type.
 */
sealed interface NetworkOperation<out T> {
    data class Success<T>(val data: T): NetworkOperation<T>
    data class Failure(val error: DataError): NetworkOperation<Nothing>
}
