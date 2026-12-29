package com.example.hydrogram.data.repository

import com.example.hydrogram.data.dto.LiveLocationDto
import com.example.hydrogram.data.local.dao.LocationSessionDao
import com.example.hydrogram.data.local.entity.toDomain
import com.example.hydrogram.data.local.entity.toEntity
import com.example.hydrogram.data.source.GpsLocationDataSource
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.repository.LocationRepository
import com.example.hydrogram.presentation.util.ActiveLocationSession
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class LocationRepositoryImpl @Inject constructor(
    private val gpsDataSource: GpsLocationDataSource,
    private val locationSessionDao: LocationSessionDao,
    private val firebaseDb: FirebaseDatabase,
) : LocationRepository {

    private val rootRef = firebaseDb.getReference("live_locations")

    override fun getDeviceLocationUpdates(intervalMs: Long): Flow<Pair<Double, Double>> {
        return gpsDataSource.locationUpdates(intervalMs = intervalMs)
    }

    override suspend fun updateMyLocation(chatId: String, userId: String, location: LiveLocation) {
        val dto = LiveLocationDto(
            lat = location.latitude,
            lng = location.longitude,
            expiresAt = location.expiresTime,
            senderName = location.senderName,
            shareId = location.shareId,
        )
        rootRef.child(chatId).child(userId).setValue(dto).await()
    }

    override fun getDeviceLocation(intervalMs: Long): Flow<LiveLocation> {
        return gpsDataSource.locationUpdates(intervalMs = intervalMs).map { (lat, lng) ->
            LiveLocation(
                latitude = lat,
                longitude = lng,
                expiresTime = 0L,
                senderName = "Вы"
            )
        }
    }

    override suspend fun stopSharingLocation(chatId: String, userId: String) {
        locationSessionDao.clearSession()
        rootRef.child(chatId).child(userId).removeValue().await()
    }

    override suspend fun saveActiveSession(session: ActiveLocationSession) {
        locationSessionDao.saveSession(session.toEntity())
    }

    override suspend fun getActiveSession(): ActiveLocationSession? {
        val entity = locationSessionDao.getSession() ?: return null
        if (entity.expiresAt <= System.currentTimeMillis()) {
            locationSessionDao.clearSession()
            return null
        }
        return entity.toDomain()
    }

    override fun observeFriendLocation(chatId: String, friendId: String): Flow<LiveLocation?> =
        callbackFlow {
            val ref = rootRef.child(chatId).child(friendId)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val dto = snapshot.getValue(LiveLocationDto::class.java)
                    val domainModel = dto?.let {
                        LiveLocation(
                            latitude = it.lat,
                            longitude = it.lng,
                            expiresTime = it.expiresAt,
                            senderName = it.senderName,
                            shareId = it.shareId,
                        )
                    }
                    trySend(domainModel)
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }

    override suspend fun clearActiveSession() {
        locationSessionDao.clearSession()
    }

}