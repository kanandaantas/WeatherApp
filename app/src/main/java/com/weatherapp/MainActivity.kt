package com.weatherapp

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.util.Consumer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.weatherapp.api.WeatherService
import com.weatherapp.db.fb.FBDatabase
import com.weatherapp.db.local.LocalDatabase
import com.weatherapp.model.MainViewModel
import com.weatherapp.model.MainViewModelFactory
import com.weatherapp.monitor.ForecastMonitor
import com.weatherapp.repo.Repository
import com.weatherapp.ui.CityDialog
import com.weatherapp.ui.nav.BottomNavBar
import com.weatherapp.ui.nav.BottomNavItem
import com.weatherapp.ui.nav.MainNavHost
import com.weatherapp.ui.nav.Route
import com.weatherapp.ui.theme.WeatherAppTheme

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            val currentUser = Firebase.auth.currentUser

            if (currentUser == null) {
                Text(text = "Usuário não autenticado.")
                return@setContent
            }

            val uid = currentUser.uid

            val fbDB = remember {
                FBDatabase()
            }

            val localDB = remember(uid) {
                LocalDatabase(
                    context = this@MainActivity,
                    databaseName = "weather_app_$uid"
                )
            }

            val repository = remember(uid) {
                Repository(
                    fbDB = fbDB,
                    localDB = localDB
                )
            }

            val weatherService = remember {
                WeatherService(this@MainActivity)
            }

            val forecastMonitor = remember {
                ForecastMonitor(this@MainActivity)
            }

            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(
                    repository = repository,
                    service = weatherService,
                    monitor = forecastMonitor
                )
            )

            val user = viewModel.user
                .collectAsStateWithLifecycle(
                    initialValue = null
                )
                .value

            DisposableEffect(Unit) {
                val listener = Consumer<Intent> { newIntent ->
                    val cityName = newIntent.getStringExtra("city")

                    if (cityName != null) {
                        viewModel.city = cityName
                        viewModel.page = Route.Home
                    }
                }

                addOnNewIntentListener(listener)

                onDispose {
                    removeOnNewIntentListener(listener)
                }
            }

            LaunchedEffect(Unit) {
                intent.getStringExtra("city")?.let { cityName ->
                    viewModel.city = cityName
                    viewModel.page = Route.Home
                }
            }

            val navController = rememberNavController()

            val currentBackStackEntry by
            navController.currentBackStackEntryAsState()

            val showButton =
                currentBackStackEntry
                    ?.destination
                    ?.hasRoute(Route.List::class) == true

            var showDialog by remember {
                mutableStateOf(false)
            }

            val locationPermissionLauncher =
                rememberLauncherForActivityResult(
                    contract =
                        ActivityResultContracts.RequestPermission(),
                    onResult = { }
                )

            val notificationPermissionLauncher =
                rememberLauncherForActivityResult(
                    contract =
                        ActivityResultContracts.RequestPermission(),
                    onResult = { }
                )

            LaunchedEffect(Unit) {
                locationPermissionLauncher.launch(
                    Manifest.permission.ACCESS_FINE_LOCATION
                )

                if (
                    Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.TIRAMISU
                ) {
                    notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                }
            }

            WeatherAppTheme {
                if (showDialog) {
                    CityDialog(
                        onDismiss = {
                            showDialog = false
                        },
                        onConfirm = { city ->
                            if (city.isNotBlank()) {
                                viewModel.addCity(city)
                            }

                            showDialog = false
                        }
                    )
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                val name =
                                    user?.name
                                        ?: "[carregando...]"

                                Text(
                                    text = "Bem-vindo/a! $name"
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        Firebase.auth.signOut()
                                    }
                                ) {
                                    Icon(
                                        imageVector =
                                            Icons.AutoMirrored
                                                .Filled.ExitToApp,
                                        contentDescription = "Sair"
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        val items = listOf(
                            BottomNavItem.HomeButton,
                            BottomNavItem.ListButton,
                            BottomNavItem.MapButton
                        )

                        BottomNavBar(
                            viewModel = viewModel,
                            navController = navController,
                            items = items
                        )
                    },
                    floatingActionButton = {
                        if (showButton) {
                            FloatingActionButton(
                                onClick = {
                                    showDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription =
                                        "Adicionar cidade"
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        MainNavHost(
                            navController = navController,
                            viewModel = viewModel
                        )
                    }

                    LaunchedEffect(viewModel.page) {
                        navController.navigate(viewModel.page) {
                            navController.graph
                                .startDestinationRoute
                                ?.let { startRoute ->
                                    popUpTo(startRoute) {
                                        saveState = true
                                    }
                                }

                            restoreState = true
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
    }
}