package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.DetectedTreasure
import com.example.data.model.DropType
import com.example.data.model.FindCategory
import com.example.data.model.FindCondition
import com.example.data.model.FindRarity
import com.example.data.model.FindStatus
import com.example.data.model.MapSticker
import com.example.data.model.PickupFrequency
import com.example.data.model.PickupZone
import com.example.data.model.PickupZoneType
import com.example.data.model.PileScanResult
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus
import com.example.data.model.PinVisibility
import com.example.data.model.ScanSummary
import com.example.data.model.StashFind
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GarbieRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to access your stash.")
    }

    fun observeFinds(userId: String): Flow<List<StashFind>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/finds"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("finds")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StashFind::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeScans(userId: String): Flow<List<ScanSummary>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/scans"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ScanSummary::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveDetectedTreasure(
        treasure: DetectedTreasure,
        initialStatus: FindStatus = FindStatus.SPOTTED,
        notes: String = ""
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/finds"
        return try {
            val uid = requireUserId()
            val safeName = treasure.name.trim().ifBlank { "Mystery Find" }.take(120)
            val safeMin = treasure.estimatedMinUsd.coerceIn(0L, 50_000L)
            val safeMax = treasure.estimatedMaxUsd.coerceIn(safeMin, 50_000L)
            val docRef = db.collection("users").document(uid).collection("finds").document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to safeName,
                "category" to treasure.category.name,
                "estimatedMinUsd" to safeMin,
                "estimatedMaxUsd" to safeMax,
                "rarity" to treasure.rarity.name,
                "condition" to treasure.condition.name,
                "status" to initialStatus.name,
                "flipTip" to treasure.flipTip.trim().take(500),
                "brandClue" to treasure.brandClue.trim().take(200),
                "safetyNote" to treasure.safetyNote.trim().take(300),
                "notes" to notes.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addManualFind(
        name: String,
        category: FindCategory,
        estimatedMinUsd: Long,
        estimatedMaxUsd: Long,
        rarity: FindRarity,
        condition: FindCondition,
        status: FindStatus,
        notes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/finds"
        return try {
            val uid = requireUserId()
            val safeName = name.trim()
            require(safeName.isNotEmpty()) { "Item name is required." }
            val safeMin = estimatedMinUsd.coerceIn(0L, 50_000L)
            val safeMax = estimatedMaxUsd.coerceIn(safeMin, 50_000L)
            val docRef = db.collection("users").document(uid).collection("finds").document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to safeName.take(120),
                "category" to category.name,
                "estimatedMinUsd" to safeMin,
                "estimatedMaxUsd" to safeMax,
                "rarity" to rarity.name,
                "condition" to condition.name,
                "status" to status.name,
                "flipTip" to "Clean gently, test function, and photograph markings before listing.",
                "brandClue" to "",
                "safetyNote" to "",
                "notes" to notes.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFind(
        findId: String,
        name: String,
        category: FindCategory,
        estimatedMinUsd: Long,
        estimatedMaxUsd: Long,
        soldPriceUsd: Long?,
        condition: FindCondition,
        status: FindStatus,
        notes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/finds/$findId"
        return try {
            val uid = requireUserId()
            require(findId.isNotBlank()) { "Find ID must not be blank." }
            val safeName = name.trim()
            require(safeName.isNotEmpty()) { "Item name is required." }
            val safeMin = estimatedMinUsd.coerceIn(0L, 50_000L)
            val safeMax = estimatedMaxUsd.coerceIn(safeMin, 50_000L)

            val docRef = db.collection("users").document(uid).collection("finds").document(findId)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any>(
                "name" to safeName.take(120),
                "category" to category.name,
                "estimatedMinUsd" to safeMin,
                "estimatedMaxUsd" to safeMax,
                "condition" to condition.name,
                "status" to status.name,
                "notes" to notes.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (soldPriceUsd != null) {
                updates["soldPriceUsd"] = soldPriceUsd.coerceIn(0L, 50_000L)
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFind(findId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/finds/$findId"
        return try {
            val uid = requireUserId()
            require(findId.isNotBlank()) { "Find ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("finds").document(findId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveScanSummary(result: PileScanResult): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans"
        return try {
            val uid = requireUserId()
            val safeMin = result.totalMinUsd.coerceIn(0L, 200_000L)
            val safeMax = result.totalMaxUsd.coerceIn(safeMin, 200_000L)
            val docRef = db.collection("users").document(uid).collection("scans").document()
            docPath = docRef.path

            val payload = mapOf<String, Any>(
                "userId" to uid,
                "pileHeadline" to result.pileHeadline.trim().ifBlank { "Curbside Scan" }.take(160),
                "summary" to result.summary.trim().take(600),
                "treasureCount" to result.treasures.size.toLong().coerceIn(0L, 50L),
                "totalMinUsd" to safeMin,
                "totalMaxUsd" to safeMax,
                "verdict" to result.verdict.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScanSummary(scanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans/$scanId"
        return try {
            val uid = requireUserId()
            require(scanId.isNotBlank()) { "Scan ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("scans").document(scanId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observePrivateDrops(userId: String): Flow<List<PinDrop>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/drops"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("drops")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PinDrop::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicPickups(): Flow<List<PinDrop>> = flow {
        val path = "pickups"
        emitAll(
            db.collection("pickups")
                .whereEqualTo("visibility", PinVisibility.PUBLIC.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PinDrop::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPinDrop(
        title: String,
        category: FindCategory,
        sticker: MapSticker = MapSticker.GEM,
        dropType: DropType,
        latitude: Double,
        longitude: Double,
        locationHint: String,
        notes: String,
        estimatedMinUsd: Long,
        estimatedMaxUsd: Long,
        posterLabel: String
    ): Result<String> {
        val isPublic = dropType == DropType.FREE_PICKUP
        var docPath = if (isPublic) "pickups" else "users/${auth.currentUser?.uid ?: "unauthenticated"}/drops"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim()
            require(safeTitle.isNotEmpty()) { "Pin title is required." }
            require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
            require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }
            val safeMin = estimatedMinUsd.coerceIn(0L, 50_000L)
            val safeMax = estimatedMaxUsd.coerceIn(safeMin, 50_000L)
            val safePoster = posterLabel.trim()
                .substringBefore("@")
                .ifBlank { "Garbie Hunter" }
                .take(60)

            val docRef = if (isPublic) {
                db.collection("pickups").document()
            } else {
                db.collection("users").document(uid).collection("drops").document()
            }
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to safeTitle.take(120),
                "category" to category.name,
                "sticker" to sticker.name,
                "dropType" to if (isPublic) DropType.FREE_PICKUP.name else DropType.RETURN_LATER.name,
                "visibility" to if (isPublic) PinVisibility.PUBLIC.name else PinVisibility.PRIVATE.name,
                "status" to PinStatus.AVAILABLE.name,
                "latitude" to latitude,
                "longitude" to longitude,
                "locationHint" to locationHint.trim().take(200),
                "notes" to notes.trim().take(600),
                "estimatedMinUsd" to safeMin,
                "estimatedMaxUsd" to safeMax,
                "posterLabel" to safePoster,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePinStatus(pin: PinDrop, newStatus: PinStatus): Result<Unit> {
        var docPath = if (pin.isPublic) "pickups/${pin.id}" else "users/${auth.currentUser?.uid ?: "unauthenticated"}/drops/${pin.id}"
        return try {
            val uid = requireUserId()
            require(pin.id.isNotBlank()) { "Pin ID must not be blank." }
            val docRef = if (pin.isPublic) {
                db.collection("pickups").document(pin.id)
            } else {
                db.collection("users").document(uid).collection("drops").document(pin.id)
            }
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimPickup(pickupId: String): Result<Unit> {
        val docPath = "pickups/$pickupId"
        return try {
            val uid = requireUserId()
            require(pickupId.isNotBlank()) { "Pickup ID must not be blank." }
            db.collection("pickups").document(pickupId).update(
                mapOf(
                    "status" to PinStatus.CLAIMED.name,
                    "claimedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unclaimPickup(pickupId: String): Result<Unit> {
        val docPath = "pickups/$pickupId"
        return try {
            requireUserId()
            require(pickupId.isNotBlank()) { "Pickup ID must not be blank." }
            db.collection("pickups").document(pickupId).update(
                mapOf(
                    "status" to PinStatus.AVAILABLE.name,
                    "claimedByUid" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePin(pin: PinDrop): Result<Unit> {
        var docPath = if (pin.isPublic) "pickups/${pin.id}" else "users/${auth.currentUser?.uid ?: "unauthenticated"}/drops/${pin.id}"
        return try {
            val uid = requireUserId()
            require(pin.id.isNotBlank()) { "Pin ID must not be blank." }
            val docRef = if (pin.isPublic) {
                db.collection("pickups").document(pin.id)
            } else {
                db.collection("users").document(uid).collection("drops").document(pin.id)
            }
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observePickupZones(userId: String): Flow<List<PickupZone>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/pickupZones"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("pickupZones")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PickupZone::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePickupZone(
        existingId: String?,
        name: String,
        zoneType: PickupZoneType,
        frequency: PickupFrequency,
        dayOfWeek: Int,
        timeWindow: String,
        notes: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Long
    ): Result<String> {
        val isEdit = !existingId.isNullOrBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pickupZones"
        return try {
            val uid = requireUserId()
            val safeName = name.trim()
            require(safeName.isNotEmpty()) { "Zone name is required." }
            require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
            require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }
            val safeDay = dayOfWeek.coerceIn(1, 7)
            val safeRadius = radiusMeters.coerceIn(50L, 5000L)

            val colRef = db.collection("users").document(uid).collection("pickupZones")
            val docRef = if (isEdit) colRef.document(existingId!!) else colRef.document()
            docPath = docRef.path

            if (isEdit) {
                docRef.update(
                    mapOf(
                        "name" to safeName.take(100),
                        "zoneType" to zoneType.name,
                        "frequency" to frequency.name,
                        "dayOfWeek" to safeDay,
                        "timeWindow" to timeWindow.trim().take(60),
                        "notes" to notes.trim().take(400),
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "radiusMeters" to safeRadius,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName.take(100),
                        "zoneType" to zoneType.name,
                        "frequency" to frequency.name,
                        "dayOfWeek" to safeDay,
                        "timeWindow" to timeWindow.trim().take(60),
                        "notes" to notes.trim().take(400),
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "radiusMeters" to safeRadius,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isEdit) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deletePickupZone(zoneId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pickupZones/$zoneId"
        return try {
            val uid = requireUserId()
            require(zoneId.isNotBlank()) { "Zone ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("pickupZones").document(zoneId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
