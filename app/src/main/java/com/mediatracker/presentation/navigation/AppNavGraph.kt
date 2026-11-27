package com.mediatracker.presentation.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mediatracker.MainActivity
import com.mediatracker.R
import com.mediatracker.domain.model.MediaItem
import com.mediatracker.domain.model.MediaType
import com.mediatracker.presentation.auth.AuthViewModel
import com.mediatracker.presentation.auth.LoginScreen
import com.mediatracker.presentation.achievements.AchievementsScreen
import com.mediatracker.presentation.onboarding.OnboardingScreen
import com.mediatracker.presentation.detail.DetailScreen
import com.mediatracker.presentation.leaderboard.LeaderboardScreen
import com.mediatracker.presentation.discover.DiscoverScreen
import com.mediatracker.presentation.fancard.FanCardScreen
import com.mediatracker.presentation.home.HomeScreen
import com.mediatracker.presentation.csvimport.ImportScreen
import com.mediatracker.presentation.stats.StatsScreen
import com.mediatracker.presentation.library.LibraryScreen
import com.mediatracker.presentation.profile.ChangePasswordScreen
import com.mediatracker.presentation.profile.NotificationsScreen
import com.mediatracker.presentation.profile.PrivacyScreen
import com.mediatracker.presentation.profile.ProfileScreen
import com.mediatracker.presentation.quickadd.QuickAddSheet
import com.mediatracker.presentation.theme.AppTheme
import com.mediatracker.presentation.theme.LocalAppTheme
import com.mediatracker.presentation.theme.ThemeScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource

@Composable
fun AppNavGraph(
    onThemeChange: (AppTheme) -> Unit = {},
    useSystemTheme: Boolean = false,
    onUseSystemThemeChange: (Boolean) -> Unit = {},
    pendingDetailDeepLink: MainActivity.DetailDeepLink? = null,
    onDetailDeepLinkConsumed: () -> Unit = {},
    onboardingNeeded: Boolean = false,
    onOnboardingComplete: () -> Unit = {},
) {
    val rootNavController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val uiState by authViewModel.state.collectAsStateWithLifecycle()

    NavHost(
        navController = rootNavController,
        startDestination = if (uiState.isLoggedIn) {
            if (onboardingNeeded) Route.Onboarding else Route.MainGraph
        } else Route.Login,
    ) {
        composable<Route.Login> {
            LoginScreen(
                onLoginSuccess = {
                    val destination = if (onboardingNeeded) Route.Onboarding else Route.MainGraph
                    rootNavController.navigate(destination) {
                        popUpTo<Route.Login> { inclusive = true }
                    }
                },
            )
        }

        composable<Route.Onboarding> {
            OnboardingScreen(
                onComplete = {
                    onOnboardingComplete()
                    rootNavController.navigate(Route.MainGraph) {
                        popUpTo<Route.Onboarding> { inclusive = true }
                    }
                },
            )
        }

        composable<Route.MainGraph> {
            MainScreen(
                authViewModel = authViewModel,
                onThemeChange = onThemeChange,
                useSystemTheme = useSystemTheme,
                onUseSystemThemeChange = onUseSystemThemeChange,
                pendingDetailDeepLink = pendingDetailDeepLink,
                onDetailDeepLinkConsumed = onDetailDeepLinkConsumed,
            )
        }
    }
}

@Composable
private fun MainScreen(
    authViewModel: AuthViewModel,
    onThemeChange: (AppTheme) -> Unit,
    useSystemTheme: Boolean,
    onUseSystemThemeChange: (Boolean) -> Unit,
    pendingDetailDeepLink: MainActivity.DetailDeepLink?,
    onDetailDeepLinkConsumed: () -> Unit,
) {
    val navController = rememberNavController()

    LaunchedEffect(pendingDetailDeepLink) {
        val link = pendingDetailDeepLink ?: return@LaunchedEffect
        navController.navigate(Route.Detail(link.apiId, link.mediaType))
        onDetailDeepLinkConsumed()
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.hasRoute(Route.Detail::class) != true &&
        currentDestination?.hasRoute(Route.Theme::class) != true &&
        currentDestination?.hasRoute(Route.Notifications::class) != true &&
        currentDestination?.hasRoute(Route.Privacy::class) != true &&
        currentDestination?.hasRoute(Route.ChangePassword::class) != true &&
        currentDestination?.hasRoute(Route.FanCard::class) != true &&
        currentDestination?.hasRoute(Route.Achievements::class) != true &&
        currentDestination?.hasRoute(Route.Leaderboard::class) != true &&
        currentDestination?.hasRoute(Route.Import::class) != true &&
        currentDestination?.hasRoute(Route.Stats::class) != true

    var showQuickAdd by remember { mutableStateOf(false) }

    val navItems = makeNavItems(
        labelResHome     = R.string.nav_home,
        labelResDiscover = R.string.nav_discover,
        labelResLibrary  = R.string.nav_library,
        labelResProfile  = R.string.nav_profile,
        iconHome         = Icons.Default.Home,
        iconDiscover     = Icons.Default.Search,
        iconLibrary      = ImageVector.vectorResource(R.drawable.ic_library_books),
        iconProfile      = Icons.Default.Person,
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = BottomNavRoute.Home,
                modifier = if (showBottomBar)
                    Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 88.dp)
                else
                    Modifier.fillMaxSize(),
                // Crossfade suave para cambios de tab
                enterTransition = { fadeIn(tween(180, easing = FastOutSlowInEasing)) },
                exitTransition = { fadeOut(tween(120, easing = FastOutSlowInEasing)) },
                popEnterTransition = { fadeIn(tween(180, easing = FastOutSlowInEasing)) },
                popExitTransition = { fadeOut(tween(120, easing = FastOutSlowInEasing)) },
            ) {
                composable<BottomNavRoute.Home> {
                    HomeScreen(
                        onItemClick = { item ->
                            navController.navigate(Route.Detail(item.apiId, item.mediaType))
                        },
                    )
                }
                composable<BottomNavRoute.Discover> {
                    DiscoverScreen(
                        onItemClick = { item ->
                            navController.navigate(Route.Detail(item.apiId, item.mediaType))
                        },
                    )
                }
                composable<BottomNavRoute.Library> {
                    LibraryScreen(
                        onItemClick = { userItem ->
                            navController.navigate(Route.Detail(userItem.apiId, userItem.mediaType))
                        },
                    )
                }
                composable<BottomNavRoute.Profile> {
        ProfileScreen(
            onLogout = { authViewModel.logout() },
            onNavigateToTheme = { navController.navigate(Route.Theme) },
            onNavigateToChangePassword = { navController.navigate(Route.ChangePassword) },
            onNavigateToNotifications = { navController.navigate(Route.Notifications) },
            onNavigateToPrivacy = { navController.navigate(Route.Privacy) },
            onNavigateToFanCard = { navController.navigate(Route.FanCard()) },
            onNavigateToAchievements = { navController.navigate(Route.Achievements) },
            onNavigateToLeaderboard = { navController.navigate(Route.Leaderboard) },
            onNavigateToImport = { navController.navigate(Route.Import) },
        onNavigateToStats = { navController.navigate(Route.Stats) },
        )
                }
                // Detail: slide desde la derecha + fade
                composable<Route.Detail>(
                    enterTransition = {
                        fadeIn(tween(280)) +
                            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 3 }
                    },
                    exitTransition = {
                        fadeOut(tween(180)) +
                            slideOutHorizontally(tween(180)) { -it / 6 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(280)) +
                            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 3 }
                    },
                    popExitTransition = {
                        fadeOut(tween(220)) +
                            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 3 }
                    },
                ) {
                    DetailScreen(
            onBack = { navController.popBackStack() },
            onNavigateToFanCard = { apiId, mediaType, rating ->
                navController.navigate(
                    Route.FanCard(
                        preset = "RATING",
                        ratingApiId = apiId,
                        ratingMediaType = mediaType.name,
                        ratingValue = rating,
                    ),
                )
            },
        )
                }
                // Sub-pantallas de Profile: slide hacia arriba (efecto sheet)
                composable<Route.Theme>(
                    enterTransition = {
                        fadeIn(tween(260)) +
                            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
                    },
                    popExitTransition = {
                        fadeOut(tween(200)) +
                            slideOutVertically(tween(200)) { it / 2 }
                    },
                ) {
                    ThemeScreen(
                        currentTheme = LocalAppTheme.current,
                        useSystemTheme = useSystemTheme,
                        onThemeSelected = { theme ->
                            onThemeChange(theme)
                            navController.popBackStack()
                        },
                        onUseSystemThemeChange = onUseSystemThemeChange,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<Route.ChangePassword>(
                    enterTransition = {
                        fadeIn(tween(260)) +
                            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
                    },
                    popExitTransition = {
                        fadeOut(tween(200)) +
                            slideOutVertically(tween(200)) { it / 2 }
                    },
                ) {
                    ChangePasswordScreen(onBack = { navController.popBackStack() })
                }
                composable<Route.Notifications>(
                    enterTransition = {
                        fadeIn(tween(260)) +
                            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
                    },
                    popExitTransition = {
                        fadeOut(tween(200)) +
                            slideOutVertically(tween(200)) { it / 2 }
                    },
                ) {
                    NotificationsScreen(onBack = { navController.popBackStack() })
                }
                composable<Route.Privacy>(
                    enterTransition = {
                        fadeIn(tween(260)) +
                            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
                    },
                    popExitTransition = {
                        fadeOut(tween(200)) +
                            slideOutVertically(tween(200)) { it / 2 }
                    },
                ) {
            PrivacyScreen(
                onBack = { navController.popBackStack() },
                onDeleteAccount = { authViewModel.logout() },
            )
        }
        composable<Route.FanCard>(
            enterTransition = {
                fadeIn(tween(260)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
            },
            popExitTransition = {
                fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 }
            },
        ) { backStackEntry ->
            val fanCardRoute = backStackEntry.toRoute<Route.FanCard>()
            val initialType = when (fanCardRoute.preset) {
                "STATS" -> com.mediatracker.presentation.fancard.FanCardType.STATS
                "RATING" -> com.mediatracker.presentation.fancard.FanCardType.RATING
                else -> com.mediatracker.presentation.fancard.FanCardType.PROFILE
            }
            FanCardScreen(
                onBack = { navController.popBackStack() },
                initialType = initialType,
            )
        }
        composable<Route.Achievements>(
            enterTransition = {
                fadeIn(tween(260)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
            },
            popExitTransition = {
                fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 }
            },
        ) {
            AchievementsScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Leaderboard>(
            enterTransition = {
                fadeIn(tween(260)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
            },
            popExitTransition = {
                fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 }
            },
        ) {
            LeaderboardScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Import>(
            enterTransition = {
                fadeIn(tween(260)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
            },
            popExitTransition = {
                fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 }
            },
        ) {
            ImportScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Stats>(
            enterTransition = {
                fadeIn(tween(260)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 2 }
            },
            popExitTransition = {
                fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 }
            },
        ) {
            StatsScreen(
                onBack = { navController.popBackStack() },
                onShareStats = { navController.navigate(Route.FanCard(preset = "STATS")) },
            )
        }
        }

            // Floating glass nav bar overlaid at the bottom
            if (showBottomBar) {
            FloatingBottomNav(
                currentDestination = currentDestination,
                onNavigate = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onAddClick = { showQuickAdd = true },
                items = navItems,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            )
        }

        if (showQuickAdd) {
            QuickAddSheet(
                onDismiss = { showQuickAdd = false },
                onItemClick = { item ->
                    showQuickAdd = false
                    navController.navigate(Route.Detail(item.media.apiId, item.media.mediaType))
                },
            )
        }
    }
    }
}

private val MediaItem.apiId: String
    get() = id.removePrefix("${mediaType.name.lowercase()}_")
