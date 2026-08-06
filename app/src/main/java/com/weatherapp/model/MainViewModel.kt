package com.weatherapp.model

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.maps.model.LatLng
import com.weatherapp.api.WeatherService
import com.weatherapp.api.toForecast
import com.weatherapp.api.toWeather
import com.weatherapp.monitor.ForecastMonitor
import com.weatherapp.repo.Repository
import com.weatherapp.ui.nav.Route

class MainViewModel(
    private val repository: Repository,
    private val service: WeatherService,
    private val monitor: ForecastMonitor
) : ViewModel(), Repository.Listener {

    private val _cities = mutableStateMapOf<String, City>()
    private val _weather = mutableStateMapOf<String, Weather>()
    private val _forecast = mutableStateMapOf<String, List<Forecast>?>()
    private val _city = mutableStateOf<String?>(null)
    private val _page = mutableStateOf<Route>(Route.Home)
    private val _user = mutableStateOf<User?>(null)

    val cities: List<City>
        get() = _cities.values
            .toList()
            .sortedBy { it.name }

    var page: Route
        get() = _page.value
        set(value) {
            _page.value = value
        }

    var city: String?
        get() = _city.value
        set(value) {
            _city.value = value
        }

    val user: User?
        get() = _user.value

    init {
        repository.setListener(this)
    }

    fun remove(city: City) {
        repository.remove(city)
    }

    fun update(city: City) {
        repository.update(city)
    }

    override fun onUserLoaded(user: User) {
        _user.value = user
    }

    override fun onUserSignOut() {
        monitor.cancelAll()

        _user.value = null
        _cities.clear()
        _weather.clear()
        _forecast.clear()
        _city.value = null
        _page.value = Route.Home
    }

    override fun onCityAdded(city: City) {
        _cities[city.name] = city
        monitor.updateCity(city)
    }

    override fun onCityUpdated(city: City) {
        _cities[city.name] = city
        monitor.updateCity(city)
    }

    override fun onCityRemoved(city: City) {
        _cities.remove(city.name)
        _weather.remove(city.name)
        _forecast.remove(city.name)

        if (_city.value == city.name) {
            _city.value = null
            _page.value = Route.Home
        }

        monitor.cancelCity(city)
    }

    fun weather(name: String): Weather {
        return _weather.getOrPut(name) {
            loadWeather(name)
            Weather.LOADING
        }
    }

    private fun loadWeather(name: String) {
        service.getWeather(name) { apiWeather ->
            apiWeather?.let {
                _weather[name] = it.toWeather()
                loadBitmap(name)
            }
        }
    }

    private fun loadBitmap(name: String) {
        _weather[name]?.let { weather ->
            service.getBitmap(weather.imgUrl) { bitmap ->
                _weather[name] = weather.copy(
                    bitmap = bitmap
                )
            }
        }
    }

    fun addCity(name: String) {
        service.getLocation(name) { lat, lng ->
            if (lat != null && lng != null) {
                val newCity = City(
                    name = name,
                    location = LatLng(lat, lng)
                )

                repository.add(newCity)
            }
        }
    }

    fun addCity(location: LatLng) {
        service.getName(
            location.latitude,
            location.longitude
        ) { name ->
            if (name != null) {
                val newCity = City(
                    name = name,
                    location = location
                )

                repository.add(newCity)
            }
        }
    }

    fun forecast(name: String): List<Forecast>? {
        return _forecast.getOrPut(name) {
            loadForecast(name)
            emptyList()
        }
    }

    private fun loadForecast(name: String) {
        service.getForecast(name) { apiForecast ->
            apiForecast?.let {
                _forecast[name] = it.toForecast()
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
                repository = repository,
                service = service,
                monitor = monitor
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class"
        )
    }
}