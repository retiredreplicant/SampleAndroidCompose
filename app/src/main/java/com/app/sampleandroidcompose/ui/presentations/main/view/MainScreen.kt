package com.app.sampleandroidcompose.ui.presentations.main.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.app.sampleandroidcompose.R
import com.app.sampleandroidcompose.domain.model.CharacterSummary
import com.app.sampleandroidcompose.domain.model.DataError
import com.app.sampleandroidcompose.ui.common.message
import com.app.sampleandroidcompose.ui.presentations.main.viewmodel.MainScreenViewModel
import com.app.sampleandroidcompose.ui.presentations.main.viewmodel.MainUiState
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme


@Composable
fun MainScreen(
    onCharacterClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = hiltViewModel()
    ){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MainScreenContent(
        uiState = uiState,
        onRetry = viewModel::getCharacters,
        onCharacterClick = onCharacterClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    uiState: MainUiState,
    onRetry: () -> Unit,
    onCharacterClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.characters_title)) }) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    uiState.isLoading && uiState.items.isEmpty() ->
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                    uiState.error != null && uiState.items.isEmpty() ->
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

                    else ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {

                            items(uiState.items, key = { it.id }) { item ->
                                ListItem(item, onClick = { onCharacterClick(item.id) })
                            }

                        }
                }
            }

            Text(
                text = stringResource(R.string.characters_attribution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            )

        }
    }

}



@Composable
fun ListItem(item: CharacterSummary, onClick: () -> Unit = {}){
    // ElevatedCard supplies the themed surface color, elevation, rounded shape, clipping
    // and a ripple clipped to that shape, replacing the hand-built shadow + white background
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val placeholder = painterResource(R.drawable.placeholder_image)
            AsyncImage(
                model = item.imageurl,
                contentDescription = stringResource(R.string.character_image_description),
                placeholder = placeholder,
                error = placeholder,
                fallback = placeholder,
                modifier = Modifier.fillMaxWidth().height(240.dp),
                contentScale = ContentScale.Crop
            )

            Text(text = item.name ?: stringResource(R.string.character_no_name),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Text(text = item.bio?.trim() ?: stringResource(R.string.character_no_bio),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}


private val previewItems = listOf(
    CharacterSummary(
        id = 1,
        name = "Spider-Man",
        bio = "Bitten by a radioactive spider, Peter Parker gained amazing powers.",
        imageurl = null
    ),
    CharacterSummary(
        id = 2,
        name = "Batman",
        bio = "Billionaire Bruce Wayne fights crime in Gotham City.",
        imageurl = null
    )
)

@Preview(showBackground = true, name = "Loaded")
@Composable
private fun MainScreenLoadedPreview() {
    SampleAndroidComposeTheme {
        MainScreenContent(uiState = MainUiState(items = previewItems), onRetry = {}, onCharacterClick = {})
    }
}

@Preview(showBackground = true, name = "Loading")
@Composable
private fun MainScreenLoadingPreview() {
    SampleAndroidComposeTheme {
        MainScreenContent(uiState = MainUiState(isLoading = true), onRetry = {}, onCharacterClick = {})
    }
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun MainScreenErrorPreview() {
    SampleAndroidComposeTheme {
        MainScreenContent(uiState = MainUiState(error = DataError.Network), onRetry = {}, onCharacterClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ListItemPreview() {
    SampleAndroidComposeTheme {
        ListItem(previewItems.first())
    }
}
