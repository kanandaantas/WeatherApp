package com.weatherapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.weatherapp.model.MainViewModel
import com.weatherapp.model.Weather

@Composable
fun HomePage(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val cityName = viewModel.city

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        if (cityName == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Blue)
                    .wrapContentSize(Alignment.Center)
            ) {
                Text(
                    text = "Selecione uma cidade!",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    ),
                    textAlign = TextAlign.Center,
                    fontSize = 28.sp
                )
            }

            return@Column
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

        val forecastMap = viewModel.forecast
            .collectAsStateWithLifecycle(
                initialValue = emptyMap()
            )
            .value

        val selectedCity = cities[cityName]
        val weather = weatherMap[cityName] ?: Weather.LOADING
        val forecasts = forecastMap[cityName]

        LaunchedEffect(cityName) {
            viewModel.loadWeather(cityName)
            viewModel.loadForecast(cityName)
        }

        LaunchedEffect(weather) {
            viewModel.loadBitmap(cityName)
        }

        val notificationIcon =
            if (selectedCity?.isMonitored == true) {
                Icons.Filled.Notifications
            } else {
                Icons.Outlined.Notifications
            }

        Row {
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
                modifier = Modifier.size(150.dp),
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

            Column {
                Spacer(
                    modifier = Modifier.size(12.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedCity?.name ?: cityName,
                        fontSize = 28.sp
                    )

                    Spacer(
                        modifier = Modifier.size(8.dp)
                    )

                    Icon(
                        imageVector = notificationIcon,
                        contentDescription = "Monitorada?",
                        modifier = Modifier
                            .size(32.dp)
                            .clickable(
                                enabled = selectedCity != null
                            ) {
                                selectedCity?.let { city ->
                                    viewModel.update(
                                        city.copy(
                                            isMonitored =
                                                !city.isMonitored
                                        )
                                    )
                                }
                            }
                    )
                }

                Spacer(
                    modifier = Modifier.size(12.dp)
                )

                Text(
                    text = when (weather) {
                        Weather.LOADING -> "Carregando clima..."
                        Weather.ERROR -> "Erro ao carregar o clima."
                        else -> weather.desc
                    },
                    fontSize = 22.sp
                )

                Spacer(
                    modifier = Modifier.size(12.dp)
                )

                Text(
                    text = when (weather) {
                        Weather.LOADING -> "Temp: ..."
                        Weather.ERROR -> "Temp: indisponível"
                        else -> "Temp: ${weather.temp}℃"
                    },
                    fontSize = 22.sp
                )
            }
        }

        forecasts?.let { forecastList ->
            LazyColumn {
                items(
                    items = forecastList
                ) { forecast ->
                    ForecastItem(
                        forecast = forecast,
                        onClick = { }
                    )
                }
            }
        }
    }
}