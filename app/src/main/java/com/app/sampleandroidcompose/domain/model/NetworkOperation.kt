package com.app.sampleandroidcompose.domain.model

sealed interface NetworkOperation<T> {
    data class Success<T>(val data: T): NetworkOperation<T>
    data class Failure<T>(val error: DataError): NetworkOperation<T>
}