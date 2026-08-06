package com.weatherapp.model

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.weatherapp.api.WeatherService
import com.weatherapp.api.toForecast
import com.weatherapp.api.toWeather
import com.weatherapp.monitor.ForecastMonitor
import com.weatherapp.repo.Repository
import com.weatherapp.ui.nav.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val repo: Repository,
    private val service: WeatherService,
    private val monitor: ForecastMonitor
) : ViewModel() {

    private val _city = mutableStateOf<String?>(null)

    var city: String?
        get() = _city.value
        set(value) {
            _city.value = value
        }

    private val _page = mutableStateOf<Route>(Route.Home)

    var page: Route
        get() = _page.value
        set(value) {
            _page.value = value
        }

    private val _cities: Flow<Map<String, City>> =
        repo.cities.map { cityList ->
            cityList.associateBy { city ->
                city.name
            }
        }

    val cities = _cities.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = emptyMap()
    )

    private val _weather =
        MutableStateFlow<Map<String, Weather>>(emptyMap())

    val weather = _weather.asSharedFlow()

    private val _forecast =
        MutableStateFlow<Map<String, List<Forecast>?>>(emptyMap())

    val forecast = _forecast.asSharedFlow()

    val user = repo.user.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = null
    )

    fun remove(city: City) {
        repo.remove(city)
        monitor.cancelCity(city)
    }

    fun update(city: City) {
        repo.update(city)
        monitor.updateCity(city)
    }

    fun addCity(name: String) =
        viewModelScope.launch(Dispatchers.IO) {
            val location = service.getLocation(name)

            if (location != null) {
                repo.add(
                    City(
                        name = name,
                        location = location
                    )
                )
            }
        }

    fun addCity(location: LatLng) =
        viewModelScope.launch(Dispatchers.IO) {
            val name = service.getName(
                lat = location.latitude,
                lng = location.longitude
            )

            if (name != null) {
                repo.add(
                    City(
                        name = name,
                        location = location
                    )
                )
            }
        }

    fun loadWeather(name: String) {
        if (_weather.value[name] != null) {
            return
        }

        viewModelScope.launch {
            _weather.update { current ->
                current + (name to Weather.LOADING)
            }

            runCatching {
                service.getWeather(name)?.toWeather()
            }.onSuccess { loadedWeather ->
                _weather.update { current ->
                    current + (
                            name to (loadedWeather ?: Weather.ERROR)
                            )
                }
            }.onFailure {
                _weather.update { current ->
                    current + (name to Weather.ERROR)
                }
            }
        }
    }

    fun loadForecast(name: String) {
        if (_forecast.value[name] != null) {
            return
        }

        viewModelScope.launch {
            _forecast.update { current ->
                current + (name to null)
            }

            runCatching {
                service.getForecast(name)?.toForecast()
            }.onSuccess { loadedForecast ->
                _forecast.update { current ->
                    current + (
                            name to (loadedForecast ?: emptyList())
                            )
                }
            }.onFailure {
                _forecast.update { current ->
                    current + (name to emptyList())
                }
            }
        }
    }

    fun loadBitmap(name: String) {
        val currentWeather = _weather.value[name]

        if (
            currentWeather == null ||
            currentWeather == Weather.LOADING ||
            currentWeather == Weather.ERROR ||
            currentWeather.bitmap != null
        ) {
            return
        }

        viewModelScope.launch {
            runCatching {
                service.getBitmap(currentWeather.imgUrl)
            }.onSuccess { bitmap ->
                _weather.update { current ->
                    current + (
                            name to currentWeather.copy(
                                bitmap = bitmap
                            )
                            )
                }
            }
        }
    }
}

class MainViewModelFactory(
    private val repository: Repository,
    private val service: WeatherService,
    private val monitor: ForecastMonitor
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(
                repo = repository,
                service = service,
                monitor = monitor
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class"
        )
    }
}