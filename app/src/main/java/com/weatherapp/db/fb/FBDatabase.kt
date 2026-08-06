package com.weatherapp.db.fb

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

class FBDatabase {

    private val auth = Firebase.auth
    private val db = Firebase.firestore

    val user: Flow<FBUser>
        get() {
            val currentUser = auth.currentUser
                ?: return emptyFlow()

            return db.collection("users")
                .document(currentUser.uid)
                .snapshots()
                .map { document ->
                    document.toObject(FBUser::class.java)!!
                }
        }

    val cities: Flow<List<FBCity>>
        get() {
            val currentUser = auth.currentUser
                ?: return emptyFlow()

            return db.collection("users")
                .document(currentUser.uid)
                .collection("cities")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FBCity::class.java)
                }
        }

    fun register(user: FBUser) {
        val currentUser = auth.currentUser
            ?: throw RuntimeException("User not logged in!")

        db.collection("users")
            .document(currentUser.uid)
            .set(user)
    }

    fun add(city: FBCity) {
        val currentUser = auth.currentUser
            ?: throw RuntimeException("User not logged in!")

        val cityName = city.name

        if (cityName.isNullOrBlank()) {
            throw RuntimeException(
                "City with null or empty name!"
            )
        }

        db.collection("users")
            .document(currentUser.uid)
            .collection("cities")
            .document(cityName)
            .set(city)
    }

    fun remove(city: FBCity) {
        val currentUser = auth.currentUser
            ?: throw RuntimeException("User not logged in!")

        val cityName = city.name

        if (cityName.isNullOrBlank()) {
            throw RuntimeException(
                "City with null or empty name!"
            )
        }

        db.collection("users")
            .document(currentUser.uid)
            .collection("cities")
            .document(cityName)
            .delete()
    }

    fun update(city: FBCity) {
        val currentUser = auth.currentUser
            ?: throw RuntimeException("Not logged in!")

        val cityName = city.name

        if (cityName.isNullOrBlank()) {
            throw RuntimeException(
                "City with null or empty name!"
            )
        }

        val changes = mapOf(
            "lat" to city.lat,
            "lng" to city.lng,
            "monitored" to city.monitored
        )

        db.collection("users")
            .document(currentUser.uid)
            .collection("cities")
            .document(cityName)
            .update(changes)
    }
}