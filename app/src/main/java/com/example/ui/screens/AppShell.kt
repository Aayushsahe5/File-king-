package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.repository.GameHubRepository
import com.example.ui.auth.signOut
import com.example.ui.games.GameArenaScreen
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.ForgedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TournamentGold
import com.example.ui.viewmodel.GameHubViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HUB = "hub"
const val ROUTE_VAULT = "vault"
const val ROUTE_PROFILE = "profile"
const val ROUTE_ARENA = "arena/{gameId}"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopTabs = listOf(
    NavTab(ROUTE_HUB, R.string.nav_hub, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "tab_hub"),
    NavTab(ROUTE_VAULT, R.string.nav_vault, Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard, "tab_vault"),
    NavTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "tab_profile"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    currentUserId: String,
    modifier: Modifier = Modifier,
) {
    val viewModel: GameHubViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameHubViewModel(GameHubRepository(db), currentUserId)
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val scoresState by viewModel.scoresState.collectAsStateWithLifecycle()
    val redemptionsState by viewModel.redemptionsState.collectAsStateWithLifecycle()
    val unlockedItemsState by viewModel.unlockedItemsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val redeemError by viewModel.redeemError.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isArenaActive = currentRoute?.startsWith("arena/") == true

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val profile = (profileState as? UiState.Success)?.data
    val coins = profile?.coins ?: 0L
    val region = profile?.region ?: "IN"

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isArenaActive) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = EmberCharcoal,
                            titleContentColor = Color.White,
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_hub_emblem),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "4K GAME HUB",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            }
                        },
                        actions = {
                            Surface(
                                color = ForgedSlate,
                                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (region == "IN") "🇮🇳 IN" else "🇳🇵 NP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = TournamentGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, TournamentGold),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.padding(end = 12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MonetizationOn,
                                        contentDescription = "Fire Coins",
                                        tint = TournamentGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$coins",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrightAmber,
                                    )
                                }
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (!isArenaActive && !useRail) {
                    NavigationBar(containerColor = EmberCharcoal) {
                        TopTabs.forEach { tab ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TournamentGold,
                                    selectedTextColor = TournamentGold,
                                    indicatorColor = CrimsonPrimary.copy(alpha = 0.25f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isArenaActive && useRail) {
                    NavigationRail(containerColor = EmberCharcoal) {
                        Spacer(modifier = Modifier.weight(1f))
                        TopTabs.forEach { tab ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TournamentGold,
                                    selectedTextColor = TournamentGold,
                                    indicatorColor = CrimsonPrimary.copy(alpha = 0.25f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HUB,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    composable(ROUTE_HUB) {
                        HubScreen(
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            scoresState = scoresState,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onLaunchGame = { game -> navController.navigate("arena/${game.id}") },
                        )
                    }
                    composable(ROUTE_VAULT) {
                        RedeemVaultScreen(
                            profileState = profileState,
                            redemptionsState = redemptionsState,
                            unlockedItemsState = unlockedItemsState,
                            isBusy = isBusy,
                            redeemError = redeemError,
                            onSwitchRegion = viewModel::switchRegion,
                            onSubmitRedeemCode = viewModel::submitRedeemCode,
                            onClearRedeemError = viewModel::clearRedeemError,
                            onUnlockItem = viewModel::unlockVaultItem,
                            onEquipFrame = viewModel::equipFrame,
                        )
                    }
                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            profileState = profileState,
                            scoresState = scoresState,
                            unlockedItemsState = unlockedItemsState,
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                )
                            },
                        )
                    }
                    composable(
                        route = ROUTE_ARENA,
                        arguments = listOf(navArgument("gameId") { type = NavType.StringType }),
                    ) { entry ->
                        val gameId = entry.arguments?.getString("gameId") ?: "fire_striker"
                        val game = GameCatalog.findGame(gameId) ?: GameCatalog.miniGames.first()
                        GameArenaScreen(
                            game = game,
                            onSubmitScore = { spec, score -> viewModel.submitGameScore(spec, score) },
                            onExit = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
