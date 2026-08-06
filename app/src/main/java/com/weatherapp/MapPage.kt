package com.weatherapp

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.getDrawable
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.weatherapp.model.MainViewModel
import com.weatherapp.model.Weather

@Composable
fun MapPage(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val recife = remember {
        MarkerState(LatLng(-8.05, -34.9))
    }

    val caruaru = remember {
        MarkerState(LatLng(-8.27, -35.98))
    }

    val joaoPessoa = remember {
        MarkerState(LatLng(-7.12, -34.84))
    }

    val cameraPositionState = rememberCameraPositionState()

    val context = LocalContext.current

    val hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cities = viewModel.cities
        .collectAsStateWithLifecycle(
            initialValue = emptyMap()
        )
        .value

    val weatherMap = viewModel.weather
        .collectAsStateWithLifecycle(
            initialValue = emptyMap()
        )
        .value

    GoogleMap(
        cameraPositionState = cameraPositionState,
        modifier = modifier.fillMaxSize(),
        onMapClick = { location ->
            viewModel.addCity(location)
        },
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission
        ),
        uiSettings = MapUiSettings(
            myLocationButtonEnabled = true
        )
    ) {
        cities.values.forEach { city ->
            val location = city.location

            if (location != null) {
                val weather =
                    weatherMap[city.name] ?: Weather.LOADING

                LaunchedEffect(city.name) {
                    viewModel.loadWeather(city.name)
                }

                LaunchedEffect(weather) {
                    viewModel.loadBitmap(city.name)
                }

                val fallbackBitmap =
                    getDrawable(
                        context,
                        R.drawable.loading
                    )?.toBitmap()

                val markerBitmap =
                    weather.bitmap ?: fallbackBitmap

                val markerIcon =
                    markerBitmap?.let { bitmap ->
                        BitmapDescriptorFactory.fromBitmap(
                            bitmap.scale(120, 120)
                        )
                    }

                val description =
                    when (weather) {
                        Weather.LOADING -> {
                            "Carregando clima..."
                        }

                        Weather.ERROR -> {
                            "Erro ao carregar clima."
                        }

                        else -> {
                            weather.desc
                        }
                    }

                Marker(
                    state = MarkerState(
                        position = location
                    ),
                    icon = markerIcon,
                    title = city.name,
                    snippet = description
                )
            }
        }

        Marker(
            state = recife,
            title = "Recife",
            snippet = "Marcador em Recife",
            icon = BitmapDescriptorFactory.defaultMarker(
                BitmapDescriptorFactory.HUE_BLUE
            )
        )

        Marker(
            state = caruaru,
            title = "Caruaru",
            snippet = "Marcador em Caruaru",
            icon = BitmapDescriptorFactory.defaultMarker(
                BitmapDescriptorFactory.HUE_VIOLET
            )
        )

        Marker(
            state = joaoPessoa,
            title = "João Pessoa",
            snippet = "Marcador em João Pessoa",
            icon = BitmapDescriptorFactory.defaultMarker(
                BitmapDescriptorFactory.HUE_YELLOW
            )
        )
    }
}