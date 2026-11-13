package com.app.sampleandroidcompose.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.sampleandroidcompose.R
import com.app.sampleandroidcompose.domain.model.DataError

/**
 * The user-facing message for a [DataError].
 *
 * An extension function: it adds `.message()` to DataError without changing DataError itself.
 * That keeps Android resources (R.string) out of the domain module, which can't see them.
 *
 * `@Composable` because stringResource reads the current Context/configuration from the
 * composition, so it can only be called from composable code. That's also why the text
 * follows a language change automatically.
 *
 * `when` is used as an expression over a sealed type, so it must cover every case. Adding a new
 * DataError subtype breaks the build here until it gets a message.
 */
@Composable
fun DataError.message(): String = when (this) {
    DataError.Network -> stringResource(R.string.error_network)
    DataError.Unauthorized -> stringResource(R.string.error_unauthorized)
    is DataError.Server -> stringResource(R.string.error_server, code)
    DataError.NotFound -> stringResource(R.string.error_not_found)
    // Comic Vine's own error text is for developers, so it isn't shown; it stays in DataError.Api
    is DataError.Api -> stringResource(R.string.error_api)
    DataError.InvalidResponse -> stringResource(R.string.error_invalid_response)
}
