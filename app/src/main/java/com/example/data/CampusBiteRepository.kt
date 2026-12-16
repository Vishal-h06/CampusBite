package com.example.data

import android.content.Context
import com.example.R
import com.example.data.local.CampusBiteDao
import com.example.data.local.LocalMenuDishEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class CampusBiteRepository(
    private val db: FirebaseFirestore,
    private val localMenuDao: CampusBiteDao,
    private val auth: FirebaseAuth = Firebase.auth,
) : CanteenDataRepository {

    constructor(context: Context, localMenuDao: CampusBiteDao) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localMenuDao = localMenuDao,
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing CampusBite cloud data."
        }
        return uid
    }

    override fun observeMenuDishes(): Flow<List<DishItem>> =
        localMenuDao.observeAllDishes().map { entities ->
            if (entities.isEmpty()) CanteenCatalog.dishes else entities.map { e ->
                DishItem(
                    id = e.id,
                    name = e.name,
                    counterName = e.counterName,
                    description = e.description,
                    price = e.price,
                    originalPrice = e.originalPrice,
                    prepMinutes = e.prepMinutes,
                    rating = e.rating,
                    veg = e.veg,
                    category = DishCategory.fromRaw(e.category),
                    badgeText = e.badgeText,
                    imageUrl = e.imageUrl,
                    imageKey = DishImageKey.fromRaw(e.imageKey),
                    specialOffer = e.specialOffer,
                    available = e.available,
                )
            }
        }

    override suspend fun seedMenuIfEmpty(): Result<Unit> = try {
        val seedEntities = CanteenCatalog.dishes.mapIndexed { idx, d ->
            LocalMenuDishEntity(
                id = d.id,
                name = d.name,
                counterName = d.counterName,
                description = d.description,
                price = d.price,
                originalPrice = d.originalPrice,
                prepMinutes = d.prepMinutes,
                rating = d.rating,
                veg = d.veg,
                category = d.category.name,
                badgeText = d.badgeText,
                imageUrl = d.imageUrl,
                imageKey = d.imageKey.name,
                specialOffer = d.specialOffer,
                available = d.available,
                sortOrder = idx,
            )
        }
        if (localMenuDao.getDishCount() == 0) {
            localMenuDao.insertDishes(seedEntities)
        } else {
            localMenuDao.insertMissingDishes(seedEntities)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun upsertMenuDish(dish: DishItem): Result<Unit> = try {
        val idx = localMenuDao.getDishCount()
        localMenuDao.upsertDish(
            LocalMenuDishEntity(
                id = dish.id,
                name = dish.name,
                counterName = dish.counterName,
                description = dish.description,
                price = dish.price,
                originalPrice = dish.originalPrice,
                prepMinutes = dish.prepMinutes,
                rating = dish.rating,
                veg = dish.veg,
                category = dish.category.name,
                badgeText = dish.badgeText,
                imageUrl = dish.imageUrl,
                imageKey = dish.imageKey.name,
                specialOffer = dish.specialOffer,
                available = dish.available,
                sortOrder = idx,
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleDishAvailability(dishId: String, available: Boolean): Result<Unit> = try {
        localMenuDao.updateDishAvailability(dishId, available)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteMenuDish(dishId: String): Result<Unit> = try {
        localMenuDao.deleteDishById(dishId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun observeStudentProfile(userId: String): Flow<StudentProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch while observing profile." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        StudentProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeOrders(userId: String): Flow<List<CanteenOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch while observing orders." }
        val path = "users/$userId/orders"
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CanteenOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    override suspend fun ensureStudentProfile(
        userId: String,
        displayName: String,
        email: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while creating profile." }
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "AMC Student" }.take(80)
                val safeEmail = email?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("themeMode", ThemeMode.DARK.name)
                    put("campusName", CanteenCatalog.DEFAULT_CAMPUS)
                    put("favouriteDishIds", listOf("tandoori_paneer_pizza", "crispy_ghee_masala_dosa"))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleFavourite(
        userId: String,
        currentFavourites: List<String>,
        dishId: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while updating favourites." }
            val updated = if (dishId in currentFavourites) {
                currentFavourites.filterNot { it == dishId }
            } else {
                (currentFavourites + dishId).distinct().take(50)
            }
            db.collection("users").document(userId).update(
                mapOf(
                    "favouriteDishIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateCampus(userId: String, campusName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while updating campus." }
            val safeCampus = campusName.trim().take(100)
            require(safeCampus.isNotEmpty()) { "Campus name must not be empty." }
            db.collection("users").document(userId).update(
                mapOf(
                    "campusName" to safeCampus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfilePhoto(userId: String, photoUri: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while updating profile photo." }
            db.collection("users").document(userId).update(
                mapOf(
                    "profilePhotoUri" to photoUri.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateThemeMode(userId: String, themeMode: ThemeMode): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while updating theme." }
            db.collection("users").document(userId).update(
                mapOf(
                    "themeMode" to themeMode.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfileDetails(
        userId: String,
        displayName: String,
        email: String,
        phoneNumber: String,
        campusName: String,
        rollNumber: String,
        hostel: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while updating profile." }
            val safeName = displayName.trim().ifBlank { "AMC Student" }.take(80)
            val safeEmail = email.trim().take(120)
            val safePhone = phoneNumber.trim().take(20)
            val safeCampus = campusName.trim().ifBlank { CanteenCatalog.DEFAULT_CAMPUS }.take(100)
            val safeRoll = rollNumber.trim().take(30)
            val safeHostel = hostel.trim().take(60)
            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "phoneNumber" to safePhone,
                    "campusName" to safeCampus,
                    "rollNumber" to safeRoll,
                    "hostel" to safeHostel,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun placeOrder(
        userId: String,
        campusName: String,
        cartEntries: List<CartEntry>,
        pickupSlot: String,
        paymentMethod: PaymentMethod,
        couponCode: String?,
        couponDiscount: Int,
        cookingInstructions: String,
    ): Result<String> {
        var path = "users/$userId/orders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while placing order." }
            require(cartEntries.isNotEmpty()) { "Cart cannot be empty." }
            val boundedItems = cartEntries.take(30)
            val subtotal = boundedItems.sumOf { it.lineTotal }.coerceIn(0, 50000)
            val safeDiscount = couponDiscount.coerceIn(0, subtotal)
            val totalPaid = subtotal - safeDiscount
            val orderCode = "ORD-AMC-${Random.nextInt(1000, 9999)}"
            val tokenNum = "#AMC-${Random.nextInt(101, 899)}"
            val payRef = "AMC${System.currentTimeMillis().toString().takeLast(8)}${Random.nextInt(10, 99)}"
            val primaryCounter = boundedItems.first().dish.counterName.take(60)
            val estMins = (boundedItems.maxOfOrNull { it.dish.prepMinutes } ?: 10).coerceIn(4, 45)
            val docRef = db.collection("users").document(userId).collection("orders").document()
            path = docRef.path

            val safeCoupon = couponCode?.trim()?.uppercase()?.take(30)?.takeIf { it.isNotEmpty() }
            val safeInstructions = cookingInstructions.trim().take(240).takeIf { it.isNotEmpty() }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("orderCode", orderCode)
                put("tokenNumber", tokenNum)
                put("campusName", campusName.trim().ifBlank { CanteenCatalog.DEFAULT_CAMPUS }.take(100))
                put("counterName", primaryCounter)
                put("status", OrderStatus.RECEIVED.name)
                put("pickupSlot", pickupSlot.trim().ifBlank { "ASAP ($estMins mins)" }.take(40))
                put("estimatedMinutes", estMins)
                put("paymentMethod", paymentMethod.name)
                put("paymentStatus", PaymentStatus.PENDING.name)
                put("paymentReference", payRef)
                put("upiId", CanteenCatalog.MERCHANT_UPI_ID)
                if (safeCoupon != null) put("couponCode", safeCoupon)
                if (safeInstructions != null) put("cookingInstructions", safeInstructions)
                put("itemSubtotal", subtotal)
                put("couponDiscount", safeDiscount)
                put("totalPaid", totalPaid)
                put(
                    "items",
                    boundedItems.map { entry ->
                        OrderLineItem(
                            dishId = entry.dish.id,
                            name = entry.dish.name,
                            quantity = entry.quantity.toLong(),
                            unitPrice = entry.dish.price.toLong(),
                            veg = entry.dish.veg,
                            specialInstructions = CustomizationHelper.sanitizeInstruction(entry.specialInstructions),
                        ).toMap()
                    }
                )
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePaymentStatus(
        userId: String,
        orderId: String,
        paymentStatus: PaymentStatus,
        paymentReference: String?,
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while verifying payment." }
            require(orderId.isNotBlank()) { "Order ID must not be blank." }
            val updateMap = buildMap<String, Any> {
                put("paymentStatus", paymentStatus.name)
                if (!paymentReference.isNullOrBlank()) {
                    put("paymentReference", paymentReference.trim().take(60))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(userId)
                .collection("orders").document(orderId)
                .update(updateMap)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun advanceOrderStage(userId: String, order: CanteenOrder): Result<Unit> {
        val path = "users/$userId/orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while advancing order." }
            require(order.id.isNotBlank()) { "Order ID must not be blank." }
            val currentStatus = order.orderStatus
            val nextStatus = currentStatus.nextStage()
                ?: return Result.failure(IllegalStateException("Order is already in a final state."))
            val nextMinutes = currentStatus.nextEstimatedMinutes()
            db.collection("users").document(userId)
                .collection("orders").document(order.id)
                .update(
                    mapOf(
                        "status" to nextStatus.name,
                        "estimatedMinutes" to nextMinutes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun cancelOrder(userId: String, order: CanteenOrder): Result<Unit> {
        val path = "users/$userId/orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch while cancelling order." }
            require(order.id.isNotBlank()) { "Order ID must not be blank." }
            val currentStatus = order.orderStatus
            if (currentStatus != OrderStatus.RECEIVED && currentStatus != OrderStatus.ACCEPTED) {
                return Result.failure(IllegalStateException("Order can no longer be cancelled once preparation starts."))
            }
            db.collection("users").document(userId)
                .collection("orders").document(order.id)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "estimatedMinutes" to 0,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
