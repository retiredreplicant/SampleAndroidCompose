package com.app.sampleandroidcompose.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.app.sampleandroidcompose.R
import com.app.sampleandroidcompose.domain.model.CharacterDetails
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.ui.common.message
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme

/**
 * Same stateful/stateless split as MainScreen (see the comments there): DetailsScreen connects
 * the ViewModel, DetailsScreenContent only draws a DetailsUiState.
 *
 * onBack is passed in instead of calling the NavController here: the screen doesn't know about
 * navigation, so AppNavHost decides what "back" means and tests can pass a simple lambda.
 */
@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DetailsScreenContent(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::refresh,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreenContent(
    uiState: DetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.details?.name.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            // Copied into a local val so Kotlin can smart-cast it to non-null in the branch below
            // (it can't smart-cast uiState.details, a property of another class)
            val details = uiState.details
            // Order matters: cached details win over an error, so a failed refresh still shows them
            when {
                details != null -> CharacterDetailsBody(details)

                uiState.error != null ->
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiState.error.message(),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                    }

                else -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

// FlowRow (below) is still experimental, hence the opt-in
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterDetailsBody(details: CharacterDetails) {
    Column(
        // Modifiers apply in order: fill the screen, make it scrollable, then pad the scrolled content.
        // rememberScrollState() keeps the scroll position across recompositions
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val placeholder = painterResource(R.drawable.placeholder_image)
        AsyncImage(
            model = details.imageUrl,
            contentDescription = details.name,
            placeholder = placeholder,
            error = placeholder,
            fallback = placeholder,
            modifier = Modifier.fillMaxWidth().height(320.dp),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = details.name ?: stringResource(R.string.details_unknown_name),
                style = MaterialTheme.typography.headlineMedium
            )

            // ?.takeIf { … }?.let { … }: only show the row when the value is non-null AND not blank.
            // takeIf returns null when the condition fails, so let doesn't run
            details.realName?.takeIf { it.isNotBlank() }?.let {
                DetailRow(label = stringResource(R.string.details_real_name), value = it)
            }
            details.issueAppearances?.let {
                // "%,d" formats with thousands separators (1,234), using the device's locale
                DetailRow(label = stringResource(R.string.details_issue_appearances), value = "%,d".format(it))
            }

            details.deck?.takeIf { it.isNotBlank() }?.let {
                Text(text = it.trim(), style = MaterialTheme.typography.bodyLarge)
            }

            if (details.powers.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.details_powers),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                // FlowRow places items left to right and wraps to a new line when the row is full
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    details.powers.forEach { PowerTag(it) }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.details_label, label), fontWeight = FontWeight.SemiBold)
        Text(text = value)
    }
}

@Composable
private fun PowerTag(name: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}


private val previewDetails = CharacterDetails(
    id = 1,
    name = "Lightning Lad",
    realName = "Garth Ranzz",
    deck = "Garth Ranzz is one of the three original members/founders of the Legion of Super-Heroes.",
    imageUrl = null,
    issueAppearances = 1234,
    powers = listOf(
        "Flight",
        "Blast Power",
        "Electricity Control",
        "Electronic interaction",
        "Energy-Enhanced Strike",
        "Electronic Disruption",
        "Power Item"
    )
)

@Preview(showBackground = true, name = "Loaded")
@Composable
private fun DetailsScreenLoadedPreview() {
    SampleAndroidComposeTheme {
        DetailsScreenContent(uiState = DetailsUiState(details = previewDetails), onBack = {}, onRetry = {})
    }
}

@Preview(showBackground = true, name = "Loading")
@Composable
private fun DetailsScreenLoadingPreview() {
    SampleAndroidComposeTheme {
        DetailsScreenContent(uiState = DetailsUiState(), onBack = {}, onRetry = {})
    }
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun DetailsScreenErrorPreview() {
    SampleAndroidComposeTheme {
        DetailsScreenContent(uiState = DetailsUiState(error = DataError.NotFound), onBack = {}, onRetry = {})
    }
}
