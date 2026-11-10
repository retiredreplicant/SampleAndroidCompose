package com.app.sampleandroidcompose.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.app.sampleandroidcompose.ui.presentations.details.view.DetailsScreen
import com.app.sampleandroidcompose.ui.presentations.main.view.MainScreen
import kotlinx.serialization.Serializable

/** Type-safe routes. Each destination is a @Serializable type; its properties are the arguments. */
@Serializable
object MainRoute

@Serializable
data class DetailsRoute(val characterId: Int)

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = MainRoute) {
        composable<MainRoute> {
            MainScreen(
                onCharacterClick = { id ->
                    // singleTop stops a fast double-tap from opening two detail screens
                    navController.navigate(DetailsRoute(id)) { launchSingleTop = true }
                }
            )
        }
        composable<DetailsRoute> {
            DetailsScreen(onBack = { navController.navigateUp() })
        }
    }
}
