package pl.sebastiankuzyk.playshelf.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.ui.collection.CollectionScreen
import pl.sebastiankuzyk.playshelf.ui.detail.GameDetailScreen
import pl.sebastiankuzyk.playshelf.ui.pulpit.PulpitScreen
import pl.sebastiankuzyk.playshelf.ui.discover.DiscoverScreen
import pl.sebastiankuzyk.playshelf.ui.profile.FriendProfileScreen
import pl.sebastiankuzyk.playshelf.ui.LocalPlnRate
import pl.sebastiankuzyk.playshelf.ui.profile.ProfileScreen
import pl.sebastiankuzyk.playshelf.ui.profile.YearScreen
import pl.sebastiankuzyk.playshelf.ui.search.SearchScreen
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.ui.lists.CustomListScreen
import pl.sebastiankuzyk.playshelf.ui.lists.DefaultListScreen
import pl.sebastiankuzyk.playshelf.ui.lists.ListsScreen
import pl.sebastiankuzyk.playshelf.ui.tiers.TierEditorScreen

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab("pulpit", R.string.nav_pulpit, Icons.Outlined.Home),
    Tab("discover", R.string.nav_discover, Icons.Outlined.Explore),
    Tab("collection", R.string.nav_collection, Icons.Outlined.GridView),
    Tab("tiers", R.string.nav_tiers, Icons.Outlined.Dashboard),
    Tab("profile", R.string.nav_profile, Icons.Outlined.Person)
)

@Composable
fun PlayShelfApp(container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val showBar = route in tabs.map { it.route } || route == "search"
    val plnRate by container.rates.usdPln.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { container.rates.refresh() }

    CompositionLocalProvider(LocalPlnRate provides plnRate) {
    Scaffold(
        containerColor = ShelfColors.bg,
        contentColor = ShelfColors.text,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = ShelfColors.surface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.label)) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ShelfColors.accent,
                                selectedTextColor = ShelfColors.accent,
                                unselectedIconColor = ShelfColors.muted,
                                unselectedTextColor = ShelfColors.muted,
                                indicatorColor = ShelfColors.surfaceHigh
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.fillMaxWidth().height(3.dp).background(ShelfColors.accent))
            NavHost(
                navController = nav,
                startDestination = "pulpit",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                composable("pulpit") {
                    PulpitScreen(
                        container = container,
                        onOpenGame = { id -> nav.navigate("game/$id") },
                        onOpenStatus = { status -> nav.navigate("shelf/${status.storageKey}") },
                        onOpenTier = { id -> nav.navigate("tier/$id") }
                    )
                }
                composable("discover") {
                    DiscoverScreen(
                        container = container,
                        onSearch = { nav.navigate("search") },
                        onOpenGame = { id -> nav.navigate("game/$id") }
                    )
                }
                composable("search") {
                    SearchScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenGame = { id -> nav.navigate("game/$id") }
                    )
                }
                composable("collection") {
                    CollectionScreen(
                        container = container,
                        onOpenGame = { id -> nav.navigate("game/$id") },
                        onOpenDiscover = {
                            nav.navigate("discover") {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable("tiers") {
                    ListsScreen(
                        container = container,
                        onOpenDefault = { status -> nav.navigate("shelf/${status.storageKey}") },
                        onOpenCustom = { id -> nav.navigate("custom/$id") },
                        onOpenTier = { id -> nav.navigate("tier/$id") }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        container = container,
                        onOpenGame = { id -> nav.navigate("game/$id") },
                        onOpenFriend = { id -> nav.navigate("friend/$id") },
                        onOpenYear = { nav.navigate("year") }
                    )
                }
                composable("year") {
                    YearScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenGame = { id -> nav.navigate("game/$id") }
                    )
                }
                composable(
                    route = "friend/{userId}",
                    arguments = listOf(navArgument("userId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("userId") ?: return@composable
                    FriendProfileScreen(
                        container = container,
                        friendId = id,
                        onBack = { nav.popBackStack() },
                        onOpenGame = { gameId -> nav.navigate("game/$gameId") }
                    )
                }
                composable(
                    route = "game/{gameId}",
                    arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("gameId")?.toLongOrNull()
                    if (id == null) {
                        Box(Modifier.fillMaxSize())
                    } else {
                        GameDetailScreen(
                            container = container,
                            gameId = id,
                            onBack = { nav.popBackStack() },
                            onOpenGame = { next -> nav.navigate("game/$next") }
                        )
                    }
                }
                composable(
                    route = "shelf/{status}",
                    arguments = listOf(navArgument("status") { type = NavType.StringType })
                ) { entry ->
                    val status = GameStatus.fromKey(entry.arguments?.getString("status").orEmpty())
                    if (status == null) {
                        Box(Modifier.fillMaxSize())
                    } else {
                        DefaultListScreen(
                            container = container,
                            status = status,
                            onBack = { nav.popBackStack() },
                            onOpenGame = { id -> nav.navigate("game/$id") }
                        )
                    }
                }
                composable(
                    route = "custom/{listId}",
                    arguments = listOf(navArgument("listId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("listId") ?: return@composable
                    CustomListScreen(
                        container = container,
                        listId = id,
                        onBack = { nav.popBackStack() },
                        onOpenGame = { gameId -> nav.navigate("game/$gameId") }
                    )
                }
                composable(
                    route = "tier/{listId}",
                    arguments = listOf(navArgument("listId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("listId") ?: return@composable
                    TierEditorScreen(container = container, listId = id, onBack = { nav.popBackStack() })
                }
            }
        }
    }
    }
}
