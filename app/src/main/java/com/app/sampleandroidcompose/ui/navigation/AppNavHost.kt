package com.app.sampleandroidcompose.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.app.sampleandroidcompose.ui.details.DetailsScreen
import com.app.sampleandroidcompose.ui.main.MainScreen
import kotlinx.serialization.Serializable

/** Type-safe routes. Each destination is a @Serializable type; its properties are the arguments. */
@Serializable
object MainRoute

@Serializable
data class DetailsRoute(val characterId: Int)

/**
 * The app's navigation graph. NavHost shows the composable for the destination on top of the
 * back stack, a list of routes like [MainRoute, DetailsRoute(1)]:
 * - navigate(route) pushes a destination
 * - navigateUp() / system Back pops the top one
 *
 * Each destination gets its own scope: its ViewModels (hiltViewModel()) and saved state live
 * as long as its back stack entry, which is why the list isn't reloaded when returning to it.
 *
 * NavHost also handles the system Back button and predictive back: while the back stack has more
 * than one entry, it intercepts Back and animates along with the gesture (or a press-and-hold
 * of the Back button), showing the previous screen behind the current one.
 *
 * rememberNavController() creates the NavController once and keeps it across recompositions.
 * It's a parameter so tests could pass their own.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    // Inside the braces: one composable<Route> { … } per destination
    NavHost(navController = navController, startDestination = MainRoute) {
        composable<MainRoute> {
            MainScreen(
                onCharacterClick = { id ->
                    // singleTop stops a fast double-tap from opening two detail screens
                    navController.navigate(DetailsRoute(id)) { launchSingleTop = true }
                }
            )
        }
        // The route's arguments (characterId) aren't passed here: DetailsViewModel reads them
        // from its SavedStateHandle with toRoute<DetailsRoute>()
        composable<DetailsRoute> {
            DetailsScreen(onBack = { navController.navigateUp() })
        }
    }
}
