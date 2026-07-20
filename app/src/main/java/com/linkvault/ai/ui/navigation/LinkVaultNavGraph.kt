package com.linkvault.ai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.linkvault.ai.ui.collections.CollectionDetailScreen
import com.linkvault.ai.ui.collections.CollectionsScreen
import com.linkvault.ai.ui.details.DetailsScreen
import com.linkvault.ai.ui.edit.AddEditScreen
import com.linkvault.ai.ui.home.HomeScreen
import com.linkvault.ai.ui.settings.SettingsScreen
import com.linkvault.ai.ui.stats.StatsScreen

object Routes {
    const val HOME = "home"
    const val DETAILS = "details/{id}"
    const val EDIT = "edit?id={id}"
    const val COLLECTIONS = "collections"
    const val COLLECTION = "collection/{id}"
    const val STATS = "stats"
    const val SETTINGS = "settings"

    fun details(id: Long) = "details/$id"
    fun edit(id: Long? = null) = if (id == null) "edit?id=-1" else "edit?id=$id"
    fun collection(id: Long) = "collection/$id"
}

@Composable
fun LinkVaultNavGraph(startBookmarkId: Long = -1L) {
    val navController = rememberNavController()

    LaunchedEffect(startBookmarkId) {
        if (startBookmarkId > 0) navController.navigate(Routes.details(startBookmarkId))
    }

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenBookmark = { navController.navigate(Routes.details(it)) },
                onAdd = { navController.navigate(Routes.edit()) },
                onCollections = { navController.navigate(Routes.COLLECTIONS) },
                onStats = { navController.navigate(Routes.STATS) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(
            Routes.DETAILS,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) {
            DetailsScreen(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.edit(it)) }
            )
        }
        composable(
            Routes.EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
        ) {
            AddEditScreen(
                onDone = { savedId ->
                    navController.popBackStack()
                    if (savedId > 0) navController.navigate(Routes.details(savedId))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.COLLECTIONS) {
            CollectionsScreen(
                onBack = { navController.popBackStack() },
                onOpenCollection = { navController.navigate(Routes.collection(it)) }
            )
        }
        composable(
            Routes.COLLECTION,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) {
            CollectionDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenBookmark = { navController.navigate(Routes.details(it)) }
            )
        }
        composable(Routes.STATS) { StatsScreen(onBack = { navController.popBackStack() }) }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = { navController.popBackStack() }) }
    }
}
