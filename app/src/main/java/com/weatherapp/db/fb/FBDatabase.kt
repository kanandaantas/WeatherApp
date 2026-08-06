package com.weatherapp.db.fb

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

class FBDatabase {

    interface Listener {
        fun onUserLoaded(user: FBUser)
        fun onUserSignOut()
        fun onCityAdded(city: FBCity)
        fun onCityUpdated(city: FBCity)
        fun onCityRemoved(city: FBCity)
    }

    private val auth = Firebase.auth
    private val db = Firebase.firestore

    private var citiesListReg: ListenerRegistration? = null
    private var listener: Listener? = null

    init {
        auth.addAuthStateListener { auth ->
            val currentUser = auth.currentUser

            if (currentUser == null) {
                citiesListReg?.remove()
                citiesListReg = null
                listener?.onUserSignOut()
                return@addAuthStateListener
            }

            val refCurrentUser =
                db.collection("users")
                    .document(currentUser.uid)

            refCurrentUser.get()
                .addOnSuccessListener { document ->
                    document.toObject(FBUser::class.java)
                        ?.let { user ->
                            listener?.onUserLoaded(user)
                        }
                }

            citiesListReg?.remove()

            citiesListReg =
                refCurrentUser
                    .collection("cities")
                    .addSnapshotListener { snapshots, exception ->
                        if (exception != null) {
                            return@addSnapshotListener
                        }

                        snapshots?.documentChanges?.forEach { change ->
                            val fbCity =
                                change.document.toObject(
                                    FBCity::class.java
                                )

                            when (change.type) {
                                DocumentChange.Type.ADDED -> {
                                    listener?.onCityAdded(fbCity)
                                }

                                DocumentChange.Type.MODIFIED -> {
                                    listener?.onCityUpdated(fbCity)
                                }

                                DocumentChange.Type.REMOVED -> {
                                    listener?.onCityRemoved(fbCity)
                                }
                            }
                        }
                    }
        }
    }

    fun setListener(listener: Listener? = null) {
        this.listener = listener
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