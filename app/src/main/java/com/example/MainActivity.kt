package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.DocketViewModel
import com.example.ui.RecordTabScope
import com.example.ui.screens.DatabasesScreen
import com.example.ui.screens.DossierDetailScreen
import com.example.ui.screens.RecordsFeedScreen
import com.example.ui.theme.DocketPulseTheme

object DocketRoutes {
  const val ROUTE_RECORDS = "records"
  const val ROUTE_WARRANTS = "warrants"
  const val ROUTE_INVESTIGATIONS = "investigations"
  const val ROUTE_DATABASES = "databases"
  const val ROUTE_DOSSIER = "dossier/{recordId}"

  fun dossierRoute(recordId: String): String = "dossier/${Uri.encode(recordId)}"
}

private data class TopLevelNavItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val TOP_LEVEL_ITEMS = listOf(
  TopLevelNavItem(
    route = DocketRoutes.ROUTE_RECORDS,
    labelRes = R.string.nav_feed,
    selectedIcon = Icons.Filled.FolderOpen,
    unselectedIcon = Icons.Outlined.FolderOpen,
  ),
  TopLevelNavItem(
    route = DocketRoutes.ROUTE_WARRANTS,
    labelRes = R.string.nav_warrants,
    selectedIcon = Icons.Filled.Gavel,
    unselectedIcon = Icons.Outlined.Gavel,
  ),
  TopLevelNavItem(
    route = DocketRoutes.ROUTE_INVESTIGATIONS,
    labelRes = R.string.nav_investigations,
    selectedIcon = Icons.Filled.Policy,
    unselectedIcon = Icons.Outlined.Policy,
  ),
  TopLevelNavItem(
    route = DocketRoutes.ROUTE_DATABASES,
    labelRes = R.string.nav_sources,
    selectedIcon = Icons.Filled.Storage,
    unselectedIcon = Icons.Outlined.Storage,
  ),
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      DocketPulseTheme {
        DocketPulseApp()
      }
    }
  }
}

@Composable
fun DocketPulseApp(
  viewModel: DocketViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val isTopLevel = TOP_LEVEL_ITEMS.any { it.route == currentRoute }

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 700.dp

    if (useNavRail) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (isTopLevel) {
            NavigationRail {
              TOP_LEVEL_ITEMS.forEach { item ->
                val selected = currentRoute == item.route
                val label = stringResource(item.labelRes)
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag("nav_rail_${item.route}"),
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f)) {
            DocketNavHost(
              navController = navController,
              uiState = uiState,
              viewModel = viewModel,
            )
          }
        }
      }
    } else {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          if (isTopLevel) {
            NavigationBar {
              TOP_LEVEL_ITEMS.forEach { item ->
                val selected = currentRoute == item.route
                val label = stringResource(item.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag("nav_bar_${item.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          DocketNavHost(
            navController = navController,
            uiState = uiState,
            viewModel = viewModel,
          )
        }
      }
    }
  }
}

@Composable
private fun DocketNavHost(
  navController: androidx.navigation.NavHostController,
  uiState: com.example.ui.DocketUiState,
  viewModel: DocketViewModel,
) {
  NavHost(
    navController = navController,
    startDestination = DocketRoutes.ROUTE_RECORDS,
  ) {
    composable(DocketRoutes.ROUTE_RECORDS) {
      RecordsFeedScreen(
        scope = RecordTabScope.ALL,
        uiState = uiState,
        viewModel = viewModel,
        onOpenDossier = { id -> navController.navigate(DocketRoutes.dossierRoute(id)) },
      )
    }
    composable(DocketRoutes.ROUTE_WARRANTS) {
      RecordsFeedScreen(
        scope = RecordTabScope.WARRANTS,
        uiState = uiState,
        viewModel = viewModel,
        onOpenDossier = { id -> navController.navigate(DocketRoutes.dossierRoute(id)) },
      )
    }
    composable(DocketRoutes.ROUTE_INVESTIGATIONS) {
      RecordsFeedScreen(
        scope = RecordTabScope.INVESTIGATIONS,
        uiState = uiState,
        viewModel = viewModel,
        onOpenDossier = { id -> navController.navigate(DocketRoutes.dossierRoute(id)) },
      )
    }
    composable(DocketRoutes.ROUTE_DATABASES) {
      DatabasesScreen(
        uiState = uiState,
        viewModel = viewModel,
      )
    }
    composable(
      route = DocketRoutes.ROUTE_DOSSIER,
      arguments = listOf(navArgument("recordId") { type = NavType.StringType }),
    ) { backStackEntry ->
      val encoded = backStackEntry.arguments?.getString("recordId").orEmpty()
      val recordId = Uri.decode(encoded)
      DossierDetailScreen(
        recordId = recordId,
        viewModel = viewModel,
        showBackNavigation = true,
        onBack = { navController.popBackStack() },
      )
    }
  }
}
