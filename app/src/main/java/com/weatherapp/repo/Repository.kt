package com.weatherapp.repo

import com.weatherapp.db.fb.FBDatabase
import com.weatherapp.db.fb.toFBCity
import com.weatherapp.db.local.LocalDatabase
import com.weatherapp.db.local.toCity
import com.weatherapp.db.local.toLocalCity
import com.weatherapp.model.City
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class Repository(
    private val fbDB: FBDatabase,
    private val localDB: LocalDatabase
) {

    private val ioScope = CoroutineScope(Dispatchers.IO)

    private var cityMap = emptyMap<String, City>()

    val cities = localDB.getCities().map { localCityList ->
        localCityList.map { localCity ->
            localCity.toCity()
        }
    }

    val user = fbDB.user.map { fbUser ->
        fbUser.toUser()
    }

    init {
        ioScope.launch {
            fbDB.cities.collect { fbCityList ->
                val cityList = fbCityList.map { fbCity ->
                    fbCity.toCity()
                }

                val nameList = cityList.map { city ->
                    city.name
                }

                val deletedCities = cityMap.filter { entry ->
                    entry.key !in nameList
                }

                val updatedCities = cityList.filter { city ->
                    city.name in cityMap.keys
                }

                val newCities = cityList.filter { city ->
                    city.name !in cityMap.keys
                }

                newCities.forEach { city ->
                    localDB.insert(city.toLocalCity())
                }

                updatedCities.forEach { city ->
                    localDB.update(city.toLocalCity())
                }

                deletedCities.forEach { entry ->
                    localDB.delete(entry.value.toLocalCity())
                }

                cityMap = cityList.associateBy { city ->
                    city.name
                }
            }
        }
    }

    fun add(city: City) {
        ioScope.launch {
            fbDB.add(city.toFBCity())
        }
    }

    fun remove(city: City) {
        ioScope.launch {
            fbDB.remove(city.toFBCity())
        }
    }

    fun update(city: City) {
        ioScope.launch {
            fbDB.update(city.toFBCity())
        }
    }
}