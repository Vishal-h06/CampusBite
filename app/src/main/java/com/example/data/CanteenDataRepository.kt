package com.example.data

import kotlinx.coroutines.flow.Flow

interface CanteenDataRepository {
    fun observeMenuDishes(): Flow<List<DishItem>>
    suspend fun seedMenuIfEmpty(): Result<Unit>
    suspend fun upsertMenuDish(dish: DishItem): Result<Unit>
    suspend fun toggleDishAvailability(dishId: String, available: Boolean): Result<Unit>
    suspend fun deleteMenuDish(dishId: String): Result<Unit>

    fun observeStudentProfile(userId: String): Flow<StudentProfile?>
    fun observeOrders(userId: String): Flow<List<CanteenOrder>>
    suspend fun ensureStudentProfile(
        userId: String,
        displayName: String,
        email: String?,
    ): Result<Unit>
    suspend fun toggleFavourite(
        userId: String,
        currentFavourites: List<String>,
        dishId: String,
    ): Result<Unit>
    suspend fun updateCampus(userId: String, campusName: String): Result<Unit>
    suspend fun updateProfileDetails(
        userId: String,
        displayName: String,
        email: String,
        phoneNumber: String,
        campusName: String,
        rollNumber: String,
        hostel: String,
    ): Result<Unit>
    suspend fun updateProfilePhoto(userId: String, photoUri: String): Result<Unit>
    suspend fun updateThemeMode(userId: String, themeMode: ThemeMode): Result<Unit>

    suspend fun placeOrder(
        userId: String,
        campusName: String,
        cartEntries: List<CartEntry>,
        pickupSlot: String,
        paymentMethod: PaymentMethod,
        couponCode: String?,
        couponDiscount: Int,
        cookingInstructions: String,
    ): Result<String>
    suspend fun updatePaymentStatus(
        userId: String,
        orderId: String,
        paymentStatus: PaymentStatus,
        paymentReference: String? = null,
    ): Result<Unit>
    suspend fun advanceOrderStage(userId: String, order: CanteenOrder): Result<Unit>
    suspend fun cancelOrder(userId: String, order: CanteenOrder): Result<Unit>
}
