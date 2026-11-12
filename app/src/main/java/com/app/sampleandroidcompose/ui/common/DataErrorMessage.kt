package com.app.sampleandroidcompose.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.sampleandroidcompose.R
import com.app.sampleandroidcompose.domain.model.DataError

/** The user-facing message for a [DataError]. */
@Composable
fun DataError.message(): String = when (this) {
    DataError.Network -> stringResource(R.string.error_network)
    DataError.Unauthorized -> stringResource(R.string.error_unauthorized)
    is DataError.Server -> stringResource(R.string.error_server, code)
    DataError.NotFound -> stringResource(R.string.error_not_found)
    is DataError.Api -> stringResource(R.string.error_api, message ?: statusCode.toString())
    DataError.InvalidResponse -> stringResource(R.string.error_invalid_response)
}
