package com.example.data.local

import com.example.data.CanteenCatalog
import com.example.data.CanteenDataRepository
import com.example.data.CanteenOrder
import com.example.data.CartEntry
import com.example.data.CustomizationHelper
import com.example.data.DishCategory
import com.example.data.DishImageKey
import com.example.data.DishItem
import com.example.data.OrderLineItem
import com.example.data.OrderStatus
import com.example.data.OrderStatusRules
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.StudentProfile
import com.example.data.ThemeMode
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID
import kotlin.random.Random

class LocalRoomCampusBiteRepository(
    private val dao: CampusBiteDao,
) : CanteenDataRepository {

    override fun observeMenuDishes(): Flow<List<DishItem>> =
        dao.observeAllDishes().map { entities ->
            if (entities.isEmpty()) CanteenCatalog.dishes else entities.map { it.toDomain() }
        }

    override suspend fun seedMenuIfEmpty(): Result<Unit> = try {
        val seedEntities = CanteenCatalog.dishes.mapIndexed { idx, dish -> dish.toEntity(sortOrder = idx) }
        if (dao.getDishCount() == 0) {
            dao.insertDishes(seedEntities)
        } else {
            dao.insertMissingDishes(seedEntities)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun upsertMenuDish(dish: DishItem): Result<Unit> = try {
        val currentCount = dao.getDishCount()
        dao.upsertDish(dish.toEntity(sortOrder = currentCount))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleDishAvailability(dishId: String, available: Boolean): Result<Unit> = try {
        dao.updateDishAvailability(dishId, available)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteMenuDish(dishId: String): Result<Unit> = try {
        dao.deleteDishById(dishId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun observeStudentProfile(userId: String): Flow<StudentProfile?> =
        dao.observeProfile(userId).map { entity -> entity?.toDomain() }

    override fun observeOrders(userId: String): Flow<List<CanteenOrder>> =
        dao.observeOrders(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun ensureStudentProfile(
        userId: String,
        displayName: String,
        email: String?,
    ): Result<Unit> = try {
        val existing = dao.getProfileOnce(userId)
        if (existing == null) {
            val now = System.currentTimeMillis()
            dao.upsertProfile(
                LocalStudentProfileEntity(
                    userId = userId,
                    displayName = displayName.trim().ifBlank { "AMC Student" }.take(80),
                    email = email?.trim().orEmpty().take(120),
                    phoneNumber = "",
                    profilePhotoUri = "",
                    themeMode = ThemeMode.DARK.name,
                    campusName = CanteenCatalog.DEFAULT_CAMPUS,
                    rollNumber = "",
                    hostel = "",
                    favouriteDishIdsJson = encodeStringList(
                        listOf("tandoori_paneer_pizza", "crispy_ghee_masala_dosa", "classic_thick_cold_coffee")
                    ),
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleFavourite(
        userId: String,
        currentFavourites: List<String>,
        dishId: String,
    ): Result<Unit> = try {
        val updated = if (dishId in currentFavourites) {
            currentFavourites.filterNot { it == dishId }
        } else {
            (currentFavourites + dishId).distinct().take(50)
        }
        dao.updateFavourites(
            userId = userId,
            favouritesJson = encodeStringList(updated),
            updatedAt = System.currentTimeMillis(),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateCampus(userId: String, campusName: String): Result<Unit> = try {
        val safeCampus = campusName.trim().ifBlank { CanteenCatalog.DEFAULT_CAMPUS }.take(100)
        dao.updateCampus(userId, safeCampus, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateProfilePhoto(userId: String, photoUri: String): Result<Unit> = try {
        val cleaned = photoUri.trim().take(500)
        if (dao.getProfileOnce(userId) == null) {
            ensureStudentProfile(userId = userId, displayName = "AMC Student", email = null)
        }
        dao.updateProfilePhoto(userId, cleaned, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateThemeMode(userId: String, themeMode: ThemeMode): Result<Unit> = try {
        dao.updateThemeMode(userId, themeMode.name, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateProfileDetails(
        userId: String,
        displayName: String,
        email: String,
        phoneNumber: String,
        campusName: String,
        rollNumber: String,
        hostel: String,
    ): Result<Unit> = try {
        dao.updateProfileDetails(
            userId = userId,
            displayName = displayName.trim().ifBlank { "AMC Student" }.take(80),
            email = email.trim().take(120),
            phoneNumber = phoneNumber.trim().take(20),
            campusName = campusName.trim().ifBlank { CanteenCatalog.DEFAULT_CAMPUS }.take(100),
            rollNumber = rollNumber.trim().take(30),
            hostel = hostel.trim().take(60),
            updatedAt = System.currentTimeMillis(),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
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
    ): Result<String> = try {
        require(cartEntries.isNotEmpty()) { "Cart cannot be empty." }
        val bounded = cartEntries.take(30)
        val subtotal = bounded.sumOf { it.lineTotal }.coerceIn(0, 50000)
        val safeDiscount = couponDiscount.coerceIn(0, subtotal)
        val totalPaid = subtotal - safeDiscount
        val orderId = UUID.randomUUID().toString()
        val randCode = Random.nextInt(1000, 9999)
        val orderCode = "ORD-AMC-$randCode"
        val tokenNum = "#AMC-${Random.nextInt(101, 899)}"
        val payRef = "AMC${System.currentTimeMillis().toString().takeLast(8)}${Random.nextInt(10, 99)}"
        val primaryCounter = bounded.first().dish.counterName.take(60)
        val estMins = (bounded.maxOfOrNull { it.dish.prepMinutes } ?: 10).coerceIn(4, 45)
        val now = System.currentTimeMillis()
        val lineItems = bounded.map { entry ->
            OrderLineItem(
                dishId = entry.dish.id,
                name = entry.dish.name,
                quantity = entry.quantity.toLong(),
                unitPrice = entry.dish.price.toLong(),
                veg = entry.dish.veg,
                specialInstructions = CustomizationHelper.sanitizeInstruction(entry.specialInstructions),
            )
        }
        dao.insertOrder(
            LocalCanteenOrderEntity(
                id = orderId,
                userId = userId,
                orderCode = orderCode,
                tokenNumber = tokenNum,
                campusName = campusName.trim().ifBlank { CanteenCatalog.DEFAULT_CAMPUS }.take(100),
                counterName = primaryCounter,
                status = OrderStatus.RECEIVED.name,
                pickupSlot = pickupSlot.trim().ifBlank { "ASAP ($estMins mins)" }.take(40),
                estimatedMinutes = estMins.toLong(),
                paymentMethod = paymentMethod.name,
                paymentStatus = PaymentStatus.PENDING.name,
                paymentReference = payRef,
                upiId = CanteenCatalog.MERCHANT_UPI_ID,
                couponCode = couponCode?.trim()?.uppercase().orEmpty().take(30),
                cookingInstructions = cookingInstructions.trim().take(240),
                itemSubtotal = subtotal.toLong(),
                couponDiscount = safeDiscount.toLong(),
                totalPaid = totalPaid.toLong(),
                itemsJson = encodeLineItems(lineItems),
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        Result.success(orderId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updatePaymentStatus(
        userId: String,
        orderId: String,
        paymentStatus: PaymentStatus,
        paymentReference: String?,
    ): Result<Unit> = try {
        val persisted = dao.getOrderById(userId, orderId)
            ?: return Result.failure(IllegalStateException("Order not found."))
        val persistedOrderStatus = OrderStatus.fromRaw(persisted.status)
        val persistedPaymentStatus = PaymentStatus.fromRaw(persisted.paymentStatus)
        if (!OrderStatusRules.isPaymentStatusTransitionAllowed(
                orderStatus = persistedOrderStatus,
                currentPaymentStatus = persistedPaymentStatus,
                targetPaymentStatus = paymentStatus,
            )
        ) {
            return Result.failure(
                IllegalStateException("Payment status cannot be changed to ${paymentStatus.label} for a cancelled order.")
            )
        }
        dao.updatePaymentStatus(
            userId = userId,
            orderId = orderId,
            paymentStatus = paymentStatus.name,
            paymentReference = paymentReference?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
            updatedAt = System.currentTimeMillis(),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun advanceOrderStage(userId: String, order: CanteenOrder): Result<Unit> = try {
        val persisted = dao.getOrderById(userId, order.id)
            ?: return Result.failure(IllegalStateException("Order not found."))
        val currentStatus = OrderStatus.fromRaw(persisted.status)
        val nextStatus = currentStatus.nextStage()
            ?: return Result.failure(IllegalStateException("Order is already in a final state."))
        dao.updateOrderStage(
            userId = userId,
            orderId = order.id,
            status = nextStatus.name,
            estimatedMinutes = currentStatus.nextEstimatedMinutes().toLong(),
            updatedAt = System.currentTimeMillis(),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun cancelOrder(userId: String, order: CanteenOrder): Result<Unit> = try {
        val persisted = dao.getOrderById(userId, order.id)
            ?: return Result.failure(IllegalStateException("Order not found."))
        val currentOrder = persisted.toDomain()
        val transition = OrderStatusRules.applyCancellation(currentOrder)
        if (transition.isFailure) {
            return Result.failure(
                transition.exceptionOrNull()
                    ?: IllegalStateException("Order can no longer be cancelled.")
            )
        }
        val rowsUpdated = dao.cancelOrderAtomically(
            userId = userId,
            orderId = order.id,
            updatedAt = System.currentTimeMillis(),
        )
        if (rowsUpdated == 0) {
            return Result.failure(IllegalStateException("Order is already cancelled or in preparation."))
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun DishItem.toEntity(sortOrder: Int) = LocalMenuDishEntity(
        id = id,
        name = name,
        counterName = counterName,
        description = description,
        price = price,
        originalPrice = originalPrice,
        prepMinutes = prepMinutes,
        rating = rating,
        veg = veg,
        category = category.name,
        badgeText = badgeText,
        imageUrl = imageUrl,
        imageKey = imageKey.name,
        specialOffer = specialOffer,
        available = available,
        sortOrder = sortOrder,
    )

    private fun LocalMenuDishEntity.toDomain(): DishItem {
        val cat = DishCategory.fromRaw(category)
        return DishItem(
            id = id,
            name = name,
            counterName = counterName,
            description = description,
            price = price,
            originalPrice = originalPrice,
            prepMinutes = prepMinutes,
            rating = rating,
            veg = veg,
            category = cat,
            badgeText = badgeText,
            imageUrl = imageUrl,
            imageKey = DishImageKey.fromRaw(imageKey),
            specialOffer = specialOffer,
            available = available,
        )
    }

    private fun LocalStudentProfileEntity.toDomain(): StudentProfile = StudentProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        email = email,
        phoneNumber = phoneNumber,
        profilePhotoUri = profilePhotoUri,
        themeMode = themeMode,
        campusName = campusName,
        rollNumber = rollNumber,
        hostel = hostel,
        favouriteDishIds = decodeStringList(favouriteDishIdsJson),
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis)),
    )

    private fun LocalCanteenOrderEntity.toDomain(): CanteenOrder = CanteenOrder(
        id = id,
        userId = userId,
        orderCode = orderCode,
        tokenNumber = tokenNumber,
        campusName = campusName,
        counterName = counterName,
        status = status,
        pickupSlot = pickupSlot,
        estimatedMinutes = estimatedMinutes,
        paymentMethod = paymentMethod,
        paymentStatus = paymentStatus,
        paymentReference = paymentReference,
        upiId = upiId,
        couponCode = couponCode,
        cookingInstructions = cookingInstructions,
        itemSubtotal = itemSubtotal,
        couponDiscount = couponDiscount,
        totalPaid = totalPaid,
        items = decodeLineItems(itemsJson),
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis)),
    )

    private fun encodeStringList(list: List<String>): String = JSONArray(list).toString()

    private fun decodeStringList(raw: String): List<String> = try {
        val arr = JSONArray(raw)
        List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }

    private fun encodeLineItems(items: List<OrderLineItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("dishId", item.dishId)
                    put("name", item.name)
                    put("quantity", item.quantity)
                    put("unitPrice", item.unitPrice)
                    put("veg", item.veg)
                    val cleaned = CustomizationHelper.sanitizeInstruction(item.specialInstructions)
                    if (cleaned.isNotEmpty()) {
                        put("specialInstructions", cleaned)
                    }
                }
            )
        }
        return arr.toString()
    }

    private fun decodeLineItems(raw: String): List<OrderLineItem> = try {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            OrderLineItem(
                dishId = obj.optString("dishId"),
                name = obj.optString("name"),
                quantity = obj.optLong("quantity", 1L),
                unitPrice = obj.optLong("unitPrice", 0L),
                veg = obj.optBoolean("veg", true),
                specialInstructions = CustomizationHelper.sanitizeInstruction(
                    obj.optString("specialInstructions", "")
                ),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
