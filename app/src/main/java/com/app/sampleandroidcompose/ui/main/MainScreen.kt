package com.app.sampleandroidcompose.ui.main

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
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme

/**
 * The screen is split in two ("state hoisting"):
 * - MainScreen (stateful): gets the ViewModel, collects its state and passes it down
 * - MainScreenContent (stateless): only draws what it's given and reports clicks through lambdas
 * The stateless part can be previewed and tested with any state, without a ViewModel or Hilt.
 *
 * By convention, a composable takes a `modifier: Modifier = Modifier` parameter and applies it
 * to its outermost element, so the caller can control size, padding and so on.
 */
@Composable
fun MainScreen(
    onCharacterClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // hiltViewModel() returns the ViewModel scoped to this navigation destination: the same
    // instance survives rotation and returning from the details screen, and it's cleared when
    // the destination leaves the back stack. Hilt supplies its constructor parameters.
    // A default parameter value lets tests pass their own ViewModel instead
    viewModel: MainScreenViewModel = hiltViewModel()
    ){
    // Collects the StateFlow only while the screen is at least STARTED (visible), and turns it
    // into Compose State: when a new value arrives, the composables that read it recompose.
    // `by` (a property delegate) unwraps State<MainUiState> so uiState can be used directly
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MainScreenContent(
        uiState = uiState,
        // A function reference: passes the ViewModel's refresh function itself as the () -> Unit lambda
        onRetry = viewModel::refresh,
        onCharacterClick = onCharacterClick,
        modifier = modifier
    )
}

// TopAppBar is still marked experimental in Material 3; @OptIn acknowledges its API may change
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    uiState: MainUiState,
    onRetry: () -> Unit,
    onCharacterClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Scaffold provides the standard Material screen layout (top bar, content, …). innerPadding is
    // the space taken by the top bar and system bars; the content must apply it or it's drawn
    // underneath them (the app is edge-to-edge, see MainActivity)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.characters_title)) }) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {

            // weight(1f): take all the height left over after the attribution text below
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // The spinner and the error only replace the list when there's nothing cached.
                // With cached items, the list stays visible while a refresh runs or after it fails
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

                    // LazyColumn only composes the items currently on screen (like RecyclerView),
                    // so long lists stay fast
                    else ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {

                            // key gives each item a stable identity. When the list changes,
                            // Compose can tell items apart (keeping scroll position and item
                            // state) instead of matching them by position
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
            // Coil downloads (and caches) the image in the background and shows it when ready.
            // placeholder = while loading, error = if loading fails, fallback = if the URL is null
            AsyncImage(
                model = item.imageUrl,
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
        imageUrl = null
    ),
    CharacterSummary(
        id = 2,
        name = "Batman",
        bio = "Billionaire Bruce Wayne fights crime in Gotham City.",
        imageUrl = null
    )
)

// @Preview renders a composable in Android Studio's design panel without running the app.
// Because MainScreenContent is stateless, each preview just passes a different state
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
