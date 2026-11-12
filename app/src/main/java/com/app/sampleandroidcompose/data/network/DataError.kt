package com.app.sampleandroidcompose.data.network

/** Why a data request failed. The UI layer decides how to describe each case to the user. */
sealed interface DataError {
    /** No connection, timeout, DNS failure… */
    data object Network : DataError

    /** The request was rejected as unauthorized (HTTP 401/403), e.g. an invalid API key. */
    data object Unauthorized : DataError

    /** The server responded with a non-2xx HTTP status. */
    data class Server(val code: Int) : DataError

    /** The requested item doesn't exist. */
    data object NotFound : DataError

    /** Comic Vine returned an error status_code other than "not found" (e.g. 100 = invalid API key). */
    data class Api(val statusCode: Int?, val message: String?) : DataError

    /** The body was missing or didn't match our models. */
    data object InvalidResponse : DataError
}
