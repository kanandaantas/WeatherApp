package com.weatherapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.weatherapp.model.City
import com.weatherapp.model.MainViewModel
import com.weatherapp.model.Weather
import com.weatherapp.ui.nav.Route

@Composable
fun ListPage(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val cityMap = viewModel.cities
        .collectAsStateWithLifecycle(
            initialValue = emptyMap()
        )
        .value

    val cityList = cityMap.values
        .toList()
        .sortedBy { city ->
            city.name
        }

    val weatherMap = viewModel.weather
        .collectAsStateWithLifecycle(
            initialValue = emptyMap()
        )
        .value

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        items(
            items = cityList,
            key = { city ->
                city.name
            }
        ) { city ->
            LaunchedEffect(city.name) {
                viewModel.loadWeather(city.name)
            }

            val weather =
                weatherMap[city.name] ?: Weather.LOADING

            CityItem(
                city = city,
                weather = weather,
                onClick = {
                    viewModel.city = city.name
                    viewModel.page = Route.Home
                },
                onClose = {
                    viewModel.remove(city)
                }
            )
        }
    }
}

@Composable
fun CityItem(
    city: City,
    weather: Weather,
    onClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    val notificationIcon =
        if (city.isMonitored) {
            Icons.Filled.Notifications
        } else {
            Icons.Outlined.Notifications
        }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable {
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model =
                if (
                    weather == Weather.LOADING ||
                    weather == Weather.ERROR
                ) {
                    null
                } else {
                    weather.imgUrl
                },
            modifier = Modifier.size(75.dp),
            placeholder = painterResource(
                id = R.drawable.loading
            ),
            error = painterResource(
                id = R.drawable.loading
            ),
            fallback = painterResource(
                id = R.drawable.loading
            ),
            contentDescription = "Imagem do clima"
        )

        Spacer(
            modifier = Modifier.size(12.dp)
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = city.name,
                    fontSize = 24.sp
                )

                Spacer(
                    modifier = Modifier.size(8.dp)
                )

                Icon(
                    imageVector = notificationIcon,
                    contentDescription =
                        if (city.isMonitored) {
                            "Cidade monitorada"
                        } else {
                            "Cidade não monitorada"
                        },
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = description,
                fontSize = 16.sp
            )
        }

        IconButton(
            onClick = onClose
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remover cidade"
            )
        }
    }
}