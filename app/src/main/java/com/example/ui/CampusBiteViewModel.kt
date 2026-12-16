package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CanteenCatalog
import com.example.data.CanteenDataRepository
import com.example.data.CanteenOrder
import com.example.data.CartEntry
import com.example.data.CustomizationHelper
import com.example.data.DietaryFilter
import com.example.data.DishCategory
import com.example.data.DishItem
import com.example.data.HomeQuickFilter
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.SortOption
import com.example.data.StudentProfile
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.local.LocalProfilePhotoStore
import com.example.ui.components.AppToastNotification
import com.example.ui.components.ToastClassifier
import com.example.ui.components.ToastType
import com.example.util.CanteenSoundEvent
import com.example.util.CanteenSoundNotifier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class CartUiState(
    val entries: Map<String, Int> = emptyMap(),
    val itemInstructions: Map<String, String> = emptyMap(),
    val couponInput: String = "",
    val appliedCouponCode: String? = null,
    val couponFeedback: String? = null,
    val couponError: Boolean = false,
    val cookingInstructions: String = "",
    val selectedPickupSlot: String = CanteenCatalog.pickupSlots.first(),
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val isPlacingOrder: Boolean = false,
) {
    fun resolveCartList(menuDishes: List<DishItem>): List<CartEntry> =
        entries.mapNotNull { (dishId, qty) ->
            if (qty <= 0) null
            else CanteenCatalog.findDishById(dishId, menuDishes)?.let { dish ->
                CartEntry(
                    dish = dish,
                    quantity = qty,
                    specialInstructions = itemInstructions[dishId].orEmpty(),
                )
            }
        }

    fun totalItems(menuDishes: List<DishItem>): Int = resolveCartList(menuDishes).sumOf { it.quantity }

    fun foodSubtotal(menuDishes: List<DishItem>): Int =
        resolveCartList(menuDishes).filterNot { it.dish.isAddon }.sumOf { it.lineTotal }

    fun addonSubtotal(menuDishes: List<DishItem>): Int =
        resolveCartList(menuDishes).filter { it.dish.isAddon }.sumOf { it.lineTotal }

    fun addonItemCount(menuDishes: List<DishItem>): Int =
        resolveCartList(menuDishes).filter { it.dish.isAddon }.sumOf { it.quantity }

    fun itemDiscountSavings(menuDishes: List<DishItem>): Int =
        resolveCartList(menuDishes).sumOf { it.mrpSavings }

    fun itemSubtotal(menuDishes: List<DishItem>): Int = resolveCartList(menuDishes).sumOf { it.lineTotal }

    val activeCoupon
        get() = appliedCouponCode?.let { code ->
            CanteenCatalog.coupons.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }

    fun couponDiscount(menuDishes: List<DishItem>): Int {
        val coupon = activeCoupon ?: return 0
        val subtotal = itemSubtotal(menuDishes)
        return if (subtotal >= coupon.minOrderAmount) {
            coupon.discountAmount.coerceAtMost(subtotal)
        } else {
            0
        }
    }

    fun grandTotal(menuDishes: List<DishItem>): Int =
        (itemSubtotal(menuDishes) - couponDiscount(menuDishes)).coerceAtLeast(0)
}

data class MenuFilterState(
    val searchQuery: String = "",
    val homeQuickFilter: HomeQuickFilter = HomeQuickFilter.ALL,
    val selectedCategory: DishCategory = DishCategory.ALL,
    val selectedDietary: DietaryFilter = DietaryFilter.ALL,
    val selectedSort: SortOption = SortOption.POPULAR,
)

class CampusBiteViewModel(
    private val repository: CanteenDataRepository,
    private val profilePhotoStore: LocalProfilePhotoStore,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    private val soundNotifier: CanteenSoundNotifier? = null,
) : ViewModel() {

    val menuDishes: StateFlow<List<DishItem>> = repository
        .observeMenuDishes()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing menu dishes", error)
            emit(CanteenCatalog.dishes)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CanteenCatalog.dishes,
        )

    val profileState: StateFlow<UiState<StudentProfile>> = combine(
        repository.observeStudentProfile(currentUserId),
        profilePhotoStore.observePhotoPath(currentUserId),
    ) { profile, localPhotoPath ->
        val baseProfile = profile ?: StudentProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "AMC Student" },
            email = initialEmail.orEmpty(),
            campusName = CanteenCatalog.DEFAULT_CAMPUS,
        )
        // Always prioritize the student's verified local persisted photo (zero Firebase dependency)
        val resolvedPhoto = localPhotoPath.ifBlank {
            baseProfile.profilePhotoUri.takeIf { it.startsWith("http", ignoreCase = true) }.orEmpty()
        }
        UiState.Success(baseProfile.copy(profilePhotoUri = resolvedPhoto)) as UiState<StudentProfile>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing student profile", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load student profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(
                StudentProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "AMC Student" },
                    email = initialEmail.orEmpty(),
                    profilePhotoUri = profilePhotoStore.getPhotoPath(currentUserId),
                    campusName = CanteenCatalog.DEFAULT_CAMPUS,
                )
            ),
        )

    val ordersState: StateFlow<UiState<List<CanteenOrder>>> = repository
        .observeOrders(currentUserId)
        .map<List<CanteenOrder>, UiState<List<CanteenOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing orders", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load live orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _cartState = MutableStateFlow(CartUiState())
    val cartState: StateFlow<CartUiState> = _cartState.asStateFlow()

    private val _filterState = MutableStateFlow(MenuFilterState())
    val filterState: StateFlow<MenuFilterState> = _filterState.asStateFlow()

    private val _trackedOrderId = MutableStateFlow<String?>(null)
    val trackedOrderId: StateFlow<String?> = _trackedOrderId.asStateFlow()

    private val _activePaymentOrderId = MutableStateFlow<String?>(null)
    val activePaymentOrderId: StateFlow<String?> = _activePaymentOrderId.asStateFlow()

    private val toastIdCounter = AtomicLong(0L)
    private val cancellingOrderIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val _toastNotifications = MutableStateFlow<List<AppToastNotification>>(emptyList())
    val toastNotifications: StateFlow<List<AppToastNotification>> = _toastNotifications.asStateFlow()

    private val _recentSearches = MutableStateFlow(
        listOf("Biryani", "Masala Dosa", "Tandoori Pizza", "Momos", "Cold Coffee")
    )
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedMenuIfEmpty()
            repository.ensureStudentProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
            )
        }
    }

    fun dismissToast(id: String) {
        _toastNotifications.update { list -> list.filterNot { it.id == id } }
    }

    fun showMessage(message: String) {
        showMessage(message, null)
    }

    fun showMessage(message: String, type: ToastType? = null) {
        val cleaned = message.trim()
        if (cleaned.isEmpty()) return
        val resolvedType = type ?: ToastClassifier.inferType(cleaned)
        val toast = AppToastNotification(
            id = "toast_${toastIdCounter.incrementAndGet()}",
            message = cleaned,
            type = resolvedType,
        )
        _toastNotifications.update { current ->
            (current + toast).takeLast(4)
        }
    }

    fun playTestNotificationSound() {
        soundNotifier?.playTestTone()
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun submitSearchQuery(query: String) {
        val trimmed = query.trim()
        _filterState.update { it.copy(searchQuery = trimmed) }
        if (trimmed.length >= 2) {
            _recentSearches.update { current ->
                (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) }).take(8)
            }
        }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
    }

    fun selectHomeQuickFilter(filter: HomeQuickFilter) {
        _filterState.update { it.copy(homeQuickFilter = filter) }
    }

    fun selectCategory(category: DishCategory) {
        _filterState.update { it.copy(selectedCategory = category) }
    }

    fun selectDietary(dietary: DietaryFilter) {
        _filterState.update { it.copy(selectedDietary = dietary) }
    }

    fun selectSort(sort: SortOption) {
        _filterState.update { it.copy(selectedSort = sort) }
    }

    fun incrementDish(dishId: String) {
        val currentMenu = menuDishes.value
        val targetDish = CanteenCatalog.findDishById(dishId, currentMenu)
        if (targetDish != null && !targetDish.available) {
            showMessage("${targetDish.name} is currently sold out.", ToastType.WARNING)
            return
        }
        _cartState.update { state ->
            val current = state.entries[dishId] ?: 0
            val updated = state.entries + (dishId to (current + 1).coerceAtMost(20))
            revalidateCoupon(state.copy(entries = updated), currentMenu)
        }
    }

    fun addDishWithInstructions(dishId: String, instructions: String) {
        val currentMenu = menuDishes.value
        val targetDish = CanteenCatalog.findDishById(dishId, currentMenu)
        if (targetDish != null && !targetDish.available) {
            showMessage("${targetDish.name} is currently sold out.", ToastType.WARNING)
            return
        }
        val cleaned = CustomizationHelper.sanitizeInstruction(instructions)
        _cartState.update { state ->
            val current = state.entries[dishId] ?: 0
            val updatedEntries = state.entries + (dishId to (current + 1).coerceAtMost(20))
            val updatedInstructions = if (cleaned.isNotEmpty()) {
                state.itemInstructions + (dishId to cleaned)
            } else {
                state.itemInstructions - dishId
            }
            revalidateCoupon(
                state.copy(entries = updatedEntries, itemInstructions = updatedInstructions),
                currentMenu,
            )
        }
        if (targetDish != null) {
            if (cleaned.isNotEmpty()) {
                showMessage("Added ${targetDish.name} with special instructions", ToastType.SUCCESS)
            } else {
                showMessage("Added ${targetDish.name} to cart", ToastType.SUCCESS)
            }
        }
    }

    fun updateItemInstructions(dishId: String, instructions: String) {
        val cleaned = CustomizationHelper.sanitizeInstruction(instructions)
        _cartState.update { state ->
            val updatedInstructions = if (cleaned.isNotEmpty()) {
                state.itemInstructions + (dishId to cleaned)
            } else {
                state.itemInstructions - dishId
            }
            state.copy(itemInstructions = updatedInstructions)
        }
        if (cleaned.isNotEmpty()) {
            showMessage("Special instructions updated", ToastType.SUCCESS)
        } else {
            showMessage("Special instructions cleared", ToastType.INFO)
        }
    }

    fun decrementDish(dishId: String) {
        val currentMenu = menuDishes.value
        _cartState.update { state ->
            val current = state.entries[dishId] ?: 0
            val updatedEntries = if (current <= 1) {
                state.entries - dishId
            } else {
                state.entries + (dishId to (current - 1))
            }
            val updatedInstructions = if (current <= 1) {
                state.itemInstructions - dishId
            } else {
                state.itemInstructions
            }
            revalidateCoupon(
                state.copy(entries = updatedEntries, itemInstructions = updatedInstructions),
                currentMenu,
            )
        }
    }

    fun removeDishFromCart(dishId: String) {
        val currentMenu = menuDishes.value
        _cartState.update { state ->
            revalidateCoupon(
                state.copy(
                    entries = state.entries - dishId,
                    itemInstructions = state.itemInstructions - dishId,
                ),
                currentMenu,
            )
        }
    }

    fun updateCookingInstructions(instructions: String) {
        _cartState.update { it.copy(cookingInstructions = instructions.take(240)) }
    }

    fun selectPickupSlot(slot: String) {
        _cartState.update { it.copy(selectedPickupSlot = slot) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        _cartState.update { it.copy(selectedPaymentMethod = method) }
    }

    fun updateCouponInput(input: String) {
        _cartState.update { it.copy(couponInput = input.uppercase().take(30)) }
    }

    fun applyCoupon(explicitCode: String? = null) {
        val currentMenu = menuDishes.value
        _cartState.update { state ->
            val codeToTry = (explicitCode ?: state.couponInput).trim().uppercase()
            if (codeToTry.isEmpty()) {
                return@update state.copy(
                    appliedCouponCode = null,
                    couponFeedback = "Enter a campus coupon code like CAMPUS50, HOSTEL30, or AMC20",
                    couponError = true,
                )
            }
            val coupon = CanteenCatalog.coupons.firstOrNull {
                it.code.equals(codeToTry, ignoreCase = true)
            }
            val subtotal = state.itemSubtotal(currentMenu)
            if (coupon == null) {
                state.copy(
                    couponInput = codeToTry,
                    appliedCouponCode = null,
                    couponFeedback = "Invalid coupon. Try CAMPUS50, HOSTEL30, or AMC20.",
                    couponError = true,
                )
            } else if (subtotal < coupon.minOrderAmount) {
                val needed = coupon.minOrderAmount - subtotal
                state.copy(
                    couponInput = coupon.code,
                    appliedCouponCode = null,
                    couponFeedback = "Add ₹$needed more to unlock ${coupon.code} (min ₹${coupon.minOrderAmount})",
                    couponError = true,
                )
            } else {
                state.copy(
                    couponInput = coupon.code,
                    appliedCouponCode = coupon.code,
                    couponFeedback = "${coupon.code} applied — you saved ₹${coupon.discountAmount}!",
                    couponError = false,
                )
            }
        }
    }

    private fun revalidateCoupon(state: CartUiState, currentMenu: List<DishItem>): CartUiState {
        val code = state.appliedCouponCode ?: return state
        val coupon = CanteenCatalog.coupons.firstOrNull { it.code == code } ?: return state
        val subtotal = state.itemSubtotal(currentMenu)
        return if (subtotal < coupon.minOrderAmount) {
            val needed = coupon.minOrderAmount - subtotal
            state.copy(
                appliedCouponCode = null,
                couponFeedback = "Add ₹$needed more to re-apply ${coupon.code}",
                couponError = true,
            )
        } else {
            state.copy(
                couponFeedback = "${coupon.code} applied — you saved ₹${coupon.discountAmount}!",
                couponError = false,
            )
        }
    }

    fun toggleFavourite(dishId: String) {
        val currentFavs = (profileState.value as? UiState.Success)?.data?.favouriteDishIds ?: emptyList()
        viewModelScope.launch {
            val result = repository.toggleFavourite(currentUserId, currentFavs, dishId)
            result.onFailure {
                showMessage("Could not update favourites. Please try again.", ToastType.ERROR)
            }
        }
    }

    fun selectCampus(campusName: String) {
        viewModelScope.launch {
            val result = repository.updateCampus(currentUserId, campusName)
            result.onSuccess {
                showMessage("Switched outlet to $campusName", ToastType.INFO)
            }.onFailure {
                showMessage("Could not update campus outlet.", ToastType.ERROR)
            }
        }
    }

    fun updateProfilePhoto(photoUri: String) {
        val cleaned = photoUri.trim()
        // Persist immediately in per-student local storage (works without Firebase & survives restarts/logins)
        if (cleaned.isBlank()) {
            profilePhotoStore.clearPhotoPath(currentUserId)
        } else {
            profilePhotoStore.savePhotoPath(currentUserId, cleaned)
        }
        if (cleaned.isBlank()) {
            showMessage("Profile photo removed.", ToastType.INFO)
        } else {
            showMessage("Profile photo uploaded and saved!", ToastType.SUCCESS)
        }
        // Mirror locally into Room DB when using local storage (never depends on Firebase)
        if (repository is com.example.data.local.LocalRoomCampusBiteRepository) {
            viewModelScope.launch {
                repository.updateProfilePhoto(currentUserId, cleaned)
            }
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            val result = repository.updateThemeMode(currentUserId, themeMode)
            result.onSuccess {
                showMessage("Theme set to ${themeMode.label}", ToastType.INFO)
            }.onFailure {
                showMessage("Could not save theme preference.", ToastType.ERROR)
            }
        }
    }

    fun saveStudentProfile(
        displayName: String,
        email: String,
        phoneNumber: String,
        campusName: String,
        rollNumber: String,
        hostel: String,
    ) {
        viewModelScope.launch {
            val result = repository.updateProfileDetails(
                userId = currentUserId,
                displayName = displayName,
                email = email,
                phoneNumber = phoneNumber,
                campusName = campusName,
                rollNumber = rollNumber,
                hostel = hostel,
            )
            result.onSuccess {
                showMessage("Student profile saved", ToastType.SUCCESS)
            }.onFailure {
                showMessage("Failed to save profile details.", ToastType.ERROR)
            }
        }
    }

    fun placeOrder(onOrderCreated: (String) -> Unit) {
        val cart = _cartState.value
        val currentMenu = menuDishes.value
        val entries = cart.resolveCartList(currentMenu)
        if (entries.isEmpty() || cart.isPlacingOrder) return
        val campus = (profileState.value as? UiState.Success)?.data?.campusName
            ?: CanteenCatalog.DEFAULT_CAMPUS

        val discount = cart.couponDiscount(currentMenu)
        _cartState.update { it.copy(isPlacingOrder = true) }
        viewModelScope.launch {
            val result = repository.placeOrder(
                userId = currentUserId,
                campusName = campus,
                cartEntries = entries,
                pickupSlot = cart.selectedPickupSlot,
                paymentMethod = cart.selectedPaymentMethod,
                couponCode = if (discount > 0) cart.appliedCouponCode else null,
                couponDiscount = discount,
                cookingInstructions = cart.cookingInstructions,
            )
            result.onSuccess { orderId ->
                _trackedOrderId.value = orderId
                _activePaymentOrderId.value = orderId
                _cartState.value = CartUiState()
                soundNotifier?.playEvent(CanteenSoundEvent.NEW_ORDER, orderId)
                showMessage("New order received! Complete payment or track status.", ToastType.INFO)
                onOrderCreated(orderId)
            }.onFailure { error ->
                _cartState.update { it.copy(isPlacingOrder = false) }
                showMessage(error.localizedMessage ?: "Failed to place order.", ToastType.ERROR)
            }
        }
    }

    fun openPaymentForOrder(orderId: String) {
        _activePaymentOrderId.value = orderId
    }

    fun dismissPaymentScreen() {
        _activePaymentOrderId.value = null
    }

    fun updateOrderPaymentStatus(
        orderId: String,
        paymentStatus: PaymentStatus,
        paymentReference: String? = null,
        feedbackMessage: String? = null,
    ) {
        viewModelScope.launch {
            val result = repository.updatePaymentStatus(
                userId = currentUserId,
                orderId = orderId,
                paymentStatus = paymentStatus,
                paymentReference = paymentReference,
            )
            result.onSuccess {
                when (paymentStatus) {
                    PaymentStatus.PAID ->
                        soundNotifier?.playEvent(CanteenSoundEvent.PAYMENT_SUCCESS, orderId)
                    PaymentStatus.REFUNDED ->
                        soundNotifier?.playEvent(CanteenSoundEvent.REFUND_COMPLETED, orderId)
                    else -> Unit
                }
                if (!feedbackMessage.isNullOrBlank()) {
                    val toastType = when (paymentStatus) {
                        PaymentStatus.PAID, PaymentStatus.REFUNDED -> ToastType.SUCCESS
                        PaymentStatus.VERIFYING, PaymentStatus.REFUND_PROCESSING -> ToastType.INFO
                        PaymentStatus.PENDING -> ToastType.WARNING
                        PaymentStatus.FAILED, PaymentStatus.CANCELLED -> ToastType.ERROR
                    }
                    showMessage(feedbackMessage, toastType)
                }
            }.onFailure { error ->
                showMessage(error.localizedMessage ?: "Unable to update payment status.", ToastType.ERROR)
            }
        }
    }

    fun selectTrackedOrder(orderId: String) {
        _trackedOrderId.value = orderId
    }

    fun simulateNextStage(order: CanteenOrder) {
        viewModelScope.launch {
            val result = repository.advanceOrderStage(currentUserId, order)
            result.onSuccess {
                val next = order.orderStatus.nextStage()
                if (next != null) {
                    val soundEvent = when (next) {
                        OrderStatus.ACCEPTED -> CanteenSoundEvent.ORDER_ACCEPTED
                        OrderStatus.PREPARING -> CanteenSoundEvent.PREPARING_STARTED
                        OrderStatus.READY -> CanteenSoundEvent.ORDER_READY
                        else -> null
                    }
                    if (soundEvent != null) {
                        soundNotifier?.playEvent(soundEvent, "${order.id}_${next.name}")
                    }
                    val toastType = if (next == OrderStatus.READY) ToastType.SUCCESS else ToastType.INFO
                    showMessage("Order ${order.tokenNumber}: ${next.title}", toastType)
                }
            }.onFailure { error ->
                showMessage(error.localizedMessage ?: "Unable to advance order stage.", ToastType.ERROR)
            }
        }
    }

    fun cancelOrder(order: CanteenOrder) {
        if (order.orderStatus.isCancelled()) {
            showMessage("Order ${order.tokenNumber} is already cancelled.", ToastType.WARNING)
            return
        }
        if (!order.orderStatus.canBeCancelled()) {
            val reason = com.example.data.OrderStatusRules.cancellationUnavailableReason(order.orderStatus)
                ?: "Order can no longer be cancelled once preparation starts."
            showMessage(reason, ToastType.WARNING)
            return
        }
        if (!cancellingOrderIds.add(order.id)) {
            return
        }
        viewModelScope.launch {
            try {
                val result = repository.cancelOrder(currentUserId, order)
                result.onSuccess {
                    _trackedOrderId.value = order.id
                    if (_activePaymentOrderId.value == order.id) {
                        _activePaymentOrderId.value = null
                    }
                    soundNotifier?.playEvent(CanteenSoundEvent.ORDER_CANCELLED, order.id)
                    if (order.resolvedPaymentStatus == PaymentStatus.PAID) {
                        // Initiate refund workflow (REFUND_PROCESSING) without ever auto-marking REFUNDED
                        repository.updatePaymentStatus(
                            userId = currentUserId,
                            orderId = order.id,
                            paymentStatus = PaymentStatus.REFUND_PROCESSING,
                            paymentReference = order.paymentReference,
                        )
                        showMessage(
                            "Order ${order.tokenNumber} cancelled. Refund initiated (Refund Processing).",
                            ToastType.WARNING,
                        )
                    } else {
                        showMessage("Order ${order.tokenNumber} cancelled.", ToastType.WARNING)
                    }
                }.onFailure { error ->
                    showMessage(error.localizedMessage ?: "Order can no longer be cancelled.", ToastType.ERROR)
                }
            } finally {
                cancellingOrderIds.remove(order.id)
            }
        }
    }

    fun advanceOrderRefundStatus(order: CanteenOrder) {
        val nextRefund = com.example.data.OrderStatusRules.nextRefundStatus(order) ?: return
        val feedback = when (nextRefund) {
            PaymentStatus.REFUND_PROCESSING -> "Refund initiated for ${order.tokenNumber} (Refund Processing)."
            PaymentStatus.REFUNDED -> "Refund completed for ${order.tokenNumber} (Refunded)."
            else -> null
        }
        updateOrderPaymentStatus(
            orderId = order.id,
            paymentStatus = nextRefund,
            paymentReference = order.paymentReference,
            feedbackMessage = feedback,
        )
    }

    fun reorderFromPastOrder(order: CanteenOrder, onReadyToCheckout: () -> Unit) {
        val currentMenu = menuDishes.value
        val mappedEntries = mutableMapOf<String, Int>()
        val mappedInstructions = mutableMapOf<String, String>()
        order.items.forEach { item ->
            val found = CanteenCatalog.findDishById(item.dishId, currentMenu)
            if (found != null && found.available) {
                mappedEntries[item.dishId] = item.quantity.toInt().coerceIn(1, 20)
                val cleanedNote = CustomizationHelper.sanitizeInstruction(item.specialInstructions)
                if (cleanedNote.isNotEmpty()) {
                    mappedInstructions[item.dishId] = cleanedNote
                }
            }
        }
        if (mappedEntries.isEmpty()) {
            showMessage("Items from this order are currently unavailable.", ToastType.WARNING)
            return
        }
        _cartState.value = CartUiState(
            entries = mappedEntries,
            itemInstructions = mappedInstructions,
            cookingInstructions = order.cookingInstructions,
        )
        showMessage("Added ${mappedEntries.values.sum()} items from ${order.tokenNumber} to cart", ToastType.SUCCESS)
        onReadyToCheckout()
    }

    // ==================== ADMIN DASHBOARD OPERATIONS ====================
    fun adminUpsertDish(dish: DishItem) {
        val isNewDish = menuDishes.value.none { it.id == dish.id }
        viewModelScope.launch {
            val result = repository.upsertMenuDish(dish)
            result.onSuccess {
                if (isNewDish) {
                    soundNotifier?.playEvent(CanteenSoundEvent.DISH_ADDED, dish.id)
                    showMessage("Added \"${dish.name}\" to AMC Canteen Menu", ToastType.SUCCESS)
                } else {
                    showMessage("Saved \"${dish.name}\" to AMC Canteen Menu", ToastType.SUCCESS)
                }
            }.onFailure {
                showMessage("Failed to save dish.", ToastType.ERROR)
            }
        }
    }

    fun adminToggleAvailability(dish: DishItem) {
        viewModelScope.launch {
            val next = !dish.available
            val result = repository.toggleDishAvailability(dish.id, next)
            result.onSuccess {
                showMessage(
                    "${dish.name} marked ${if (next) "Available" else "Sold Out"}",
                    if (next) ToastType.SUCCESS else ToastType.WARNING,
                )
            }.onFailure {
                showMessage("Failed to update availability.", ToastType.ERROR)
            }
        }
    }

    fun adminDeleteDish(dish: DishItem) {
        viewModelScope.launch {
            val result = repository.deleteMenuDish(dish.id)
            result.onSuccess {
                removeDishFromCart(dish.id)
                showMessage("Deleted \"${dish.name}\" from menu", ToastType.SUCCESS)
            }.onFailure {
                showMessage("Failed to delete dish.", ToastType.ERROR)
            }
        }
    }

    fun filteredHomeDishes(dishes: List<DishItem>): List<DishItem> {
        val f = _filterState.value
        val q = f.searchQuery.trim().lowercase()
        return dishes.filter { dish ->
            val matchesQuery = q.isEmpty() ||
                dish.name.lowercase().contains(q) ||
                dish.counterName.lowercase().contains(q) ||
                dish.category.label.lowercase().contains(q)
            val matchesQuick = when (f.homeQuickFilter) {
                HomeQuickFilter.ALL -> true
                HomeQuickFilter.PURE_VEG -> dish.veg
                HomeQuickFilter.UNDER_99 -> dish.price <= 99
                HomeQuickFilter.UNDER_10_MINS -> dish.prepMinutes <= 10
            }
            matchesQuery && matchesQuick
        }
    }

    fun filteredMenuDishes(dishes: List<DishItem>): List<DishItem> {
        val f = _filterState.value
        val q = f.searchQuery.trim().lowercase()
        val filtered = dishes.filter { dish ->
            val matchesQuery = q.isEmpty() ||
                dish.name.lowercase().contains(q) ||
                dish.counterName.lowercase().contains(q) ||
                dish.description.lowercase().contains(q) ||
                dish.category.label.lowercase().contains(q)
            val matchesCategory = when (f.selectedCategory) {
                DishCategory.ALL -> true
                DishCategory.BUDGET_MEALS -> dish.price <= 99 || dish.category == DishCategory.BUDGET_MEALS
                else -> dish.category == f.selectedCategory
            }
            val matchesDietary = when (f.selectedDietary) {
                DietaryFilter.ALL -> true
                DietaryFilter.VEG -> dish.veg
                DietaryFilter.NON_VEG -> !dish.veg
            }
            matchesQuery && matchesCategory && matchesDietary
        }
        return when (f.selectedSort) {
            SortOption.POPULAR -> filtered
            SortOption.PRICE_LOW -> filtered.sortedBy { it.price }
            SortOption.PRICE_HIGH -> filtered.sortedByDescending { it.price }
            SortOption.FASTEST -> filtered.sortedBy { it.prepMinutes }
            SortOption.RATING -> filtered.sortedByDescending { it.rating }
        }
    }

    private companion object {
        const val TAG = "CampusBiteVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
