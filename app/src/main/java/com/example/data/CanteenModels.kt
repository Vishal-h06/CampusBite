package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val label: String) {
    LIGHT("Light Mode"),
    DARK("Dark Mode"),
    SYSTEM("System Default");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

enum class DishCategory(val label: String) {
    ALL("All"),
    PIZZA("Pizza"),
    BURGERS("Burgers"),
    BIRYANI("Biryani"),
    SOUTH_INDIAN("South Indian"),
    NORTH_INDIAN("North Indian"),
    CHINESE("Chinese"),
    MOMOS("Momos"),
    SANDWICHES("Sandwiches"),
    ROLLS_WRAPS("Rolls & Wraps"),
    PASTA("Pasta"),
    MAGGI("Maggi"),
    SNACKS("Snacks"),
    FRIES("Fries"),
    CAKES("Cakes"),
    ICE_CREAM("Ice Cream"),
    DESSERTS("Desserts"),
    JUICES("Juices"),
    MILKSHAKES("Milkshakes"),
    TEA_COFFEE("Tea & Coffee"),
    HEALTHY_FOOD("Healthy Food"),
    BUDGET_MEALS("Under ₹99"),
    ADD_ONS("Add-Ons & Dips");

    companion object {
        fun fromRaw(raw: String?): DishCategory =
            entries.firstOrNull { it.name == raw } ?: SNACKS

        val editableCategories: List<DishCategory>
            get() = entries.filter { it != ALL && it != BUDGET_MEALS }
    }
}

enum class DietaryFilter(val label: String) {
    ALL("All"),
    VEG("Veg"),
    NON_VEG("Non-Veg"),
}

enum class HomeQuickFilter(val label: String) {
    ALL("All Items"),
    PURE_VEG("Pure Veg"),
    UNDER_99("Under ₹99"),
    UNDER_10_MINS("Under 10 mins"),
}

enum class SortOption(val label: String) {
    POPULAR("Popular"),
    PRICE_LOW("Price: Low"),
    PRICE_HIGH("Price: High"),
    FASTEST("Fastest"),
    RATING("Top Rated"),
}

enum class PaymentStatus(val label: String) {
    PENDING("Payment Pending"),
    VERIFYING("Payment Verifying"),
    PAID("Paid"),
    REFUND_PROCESSING("Refund Processing"),
    REFUNDED("Refunded"),
    FAILED("Payment Failed"),
    CANCELLED("Payment Cancelled");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.name == normalized } ?: PENDING
        }
    }
}

enum class OrderStatus(
    val badgeLabel: String,
    val title: String,
    val subtitle: String,
    val bannerText: String,
    val stepIndex: Int,
) {
    RECEIVED(
        badgeLabel = "RECEIVED",
        title = "Order received",
        subtitle = "Sent to AMC Canteen kitchen",
        bannerText = "Order confirmed & sent to kitchen",
        stepIndex = 0,
    ),
    ACCEPTED(
        badgeLabel = "ACCEPTED",
        title = "Accepted by canteen",
        subtitle = "Counter confirmed your items",
        bannerText = "Canteen counter accepted your order",
        stepIndex = 1,
    ),
    PREPARING(
        badgeLabel = "PREPARING",
        title = "Food preparation started",
        subtitle = "Chef is preparing your fresh order",
        bannerText = "Chef is preparing your fresh order",
        stepIndex = 2,
    ),
    READY(
        badgeLabel = "READY",
        title = "Ready for pickup",
        subtitle = "Show your token at the pickup counter",
        bannerText = "Your food is ready! Head to pickup counter",
        stepIndex = 3,
    ),
    COMPLETED(
        badgeLabel = "COMPLETED",
        title = "Order completed",
        subtitle = "Picked up — enjoy your meal!",
        bannerText = "Picked up — enjoy your meal!",
        stepIndex = 4,
    ),
    CANCELLED(
        badgeLabel = "CANCELLED",
        title = "Cancelled",
        subtitle = OrderStatusRules.CANCELLED_MESSAGE,
        bannerText = OrderStatusRules.CANCELLED_MESSAGE,
        stepIndex = -1,
    );

    fun nextStage(): OrderStatus? = when (this) {
        RECEIVED -> ACCEPTED
        ACCEPTED -> PREPARING
        PREPARING -> READY
        READY -> COMPLETED
        COMPLETED, CANCELLED -> null
    }

    fun nextEstimatedMinutes(): Int = when (this) {
        RECEIVED -> 9
        ACCEPTED -> 6
        PREPARING -> 0
        READY -> 0
        COMPLETED, CANCELLED -> 0
    }

    fun isActive(): Boolean = this != COMPLETED && this != CANCELLED

    fun isCancelled(): Boolean = this == CANCELLED

    fun canBeCancelled(): Boolean = this == RECEIVED || this == ACCEPTED

    companion object {
        fun fromRaw(raw: String?): OrderStatus {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            if (normalized == "CANCELED") return CANCELLED
            return entries.firstOrNull { it.name == normalized } ?: RECEIVED
        }
    }
}

object OrderStatusRules {
    const val CANCELLED_MESSAGE = "This order was cancelled before kitchen preparation began."

    fun canCancel(status: OrderStatus): Boolean = status.canBeCancelled()

    /**
     * Validates and produces the cancelled order snapshot without altering paymentStatus,
     * orderId, paymentReference, customer ID, or ordered items.
     */
    fun applyCancellation(order: CanteenOrder): Result<CanteenOrder> {
        val current = order.orderStatus
        if (current == OrderStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Order is already cancelled."))
        }
        if (!current.canBeCancelled()) {
            return Result.failure(
                IllegalStateException("Order can no longer be cancelled once preparation starts.")
            )
        }
        return Result.success(
            order.copy(
                status = OrderStatus.CANCELLED.name,
                estimatedMinutes = 0L,
            )
        )
    }

    /**
     * Explicit admin-triggered refund step for cancelled orders that were already paid.
     * Never triggered automatically on cancellation.
     */
    fun nextRefundStatus(order: CanteenOrder): PaymentStatus? {
        if (!order.orderStatus.isCancelled()) return null
        return when (order.resolvedPaymentStatus) {
            PaymentStatus.PAID -> PaymentStatus.REFUND_PROCESSING
            PaymentStatus.REFUND_PROCESSING -> PaymentStatus.REFUNDED
            else -> null
        }
    }

    fun cancellationUnavailableReason(status: OrderStatus): String? = when (status) {
        OrderStatus.RECEIVED, OrderStatus.ACCEPTED -> null
        OrderStatus.PREPARING -> "Cancellation unavailable: kitchen preparation has already started."
        OrderStatus.READY -> "Cancellation unavailable: your order is ready for pickup."
        OrderStatus.COMPLETED -> "Cancellation unavailable: order has already been collected."
        OrderStatus.CANCELLED -> CANCELLED_MESSAGE
    }

    fun isPaymentStatusTransitionAllowed(
        orderStatus: OrderStatus,
        currentPaymentStatus: PaymentStatus,
        targetPaymentStatus: PaymentStatus,
    ): Boolean {
        if (orderStatus.isCancelled()) {
            return (currentPaymentStatus == PaymentStatus.PAID && targetPaymentStatus == PaymentStatus.REFUND_PROCESSING) ||
                (currentPaymentStatus == PaymentStatus.REFUND_PROCESSING && targetPaymentStatus == PaymentStatus.REFUNDED)
        }
        return true
    }
}

enum class PaymentMethod(
    val title: String,
    val subtitle: String,
    val paidLabel: String,
) {
    CASH(
        title = "Cash on Pickup (Recommended)",
        subtitle = "Pay directly at the AMC Canteen counter on pickup",
        paidLabel = "Cash on Pickup",
    ),
    UPI(
        title = "UPI Payment (GPay / PhonePe / Paytm)",
        subtitle = "Pay securely via UPI ID or installed UPI app",
        paidLabel = "UPI",
    ),
    ONLINE(
        title = "Card & NetBanking (Razorpay Test)",
        subtitle = "Credit/Debit Card & NetBanking checkout",
        paidLabel = "Card / NetBanking",
    );

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class DishImageKey {
    PIZZA,
    BIRYANI,
    DOSA,
    COLD_COFFEE,
    BURGER_VEG,
    BURGER_CHICKEN,
    BROWNIE;

    companion object {
        fun fromRaw(raw: String?): DishImageKey =
            entries.firstOrNull { it.name == raw } ?: PIZZA

        fun defaultForCategory(category: DishCategory): DishImageKey = when (category) {
            DishCategory.PIZZA, DishCategory.PASTA, DishCategory.SANDWICHES -> PIZZA
            DishCategory.BURGERS, DishCategory.ROLLS_WRAPS, DishCategory.FRIES, DishCategory.SNACKS -> BURGER_VEG
            DishCategory.BIRYANI, DishCategory.NORTH_INDIAN, DishCategory.CHINESE, DishCategory.MAGGI, DishCategory.MOMOS -> BIRYANI
            DishCategory.SOUTH_INDIAN, DishCategory.HEALTHY_FOOD -> DOSA
            DishCategory.TEA_COFFEE, DishCategory.JUICES, DishCategory.MILKSHAKES -> COLD_COFFEE
            DishCategory.CAKES, DishCategory.ICE_CREAM, DishCategory.DESSERTS -> BROWNIE
            DishCategory.ADD_ONS -> BURGER_VEG
            else -> PIZZA
        }
    }
}

data class DishItem(
    val id: String,
    val name: String,
    val counterName: String,
    val description: String,
    val price: Int,
    val originalPrice: Int,
    val prepMinutes: Int,
    val rating: Double,
    val veg: Boolean,
    val category: DishCategory,
    val badgeText: String?,
    val imageUrl: String,
    val imageKey: DishImageKey = DishImageKey.defaultForCategory(category),
    val specialOffer: Boolean = false,
    val available: Boolean = true,
) {
    val isAddon: Boolean
        get() = category == DishCategory.ADD_ONS || id.startsWith("addon_")
}

data class CartEntry(
    val dish: DishItem,
    val quantity: Int,
    val specialInstructions: String = "",
) {
    val lineTotal: Int get() = dish.price * quantity
    val mrpSavings: Int get() = (dish.originalPrice - dish.price).coerceAtLeast(0) * quantity
}

data class PromoCoupon(
    val code: String,
    val discountAmount: Int,
    val minOrderAmount: Int,
    val shortLabel: String,
    val headline: String,
    val tag: String,
)

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val profilePhotoUri: String = "",
    val themeMode: String = ThemeMode.DARK.name,
    val campusName: String = CanteenCatalog.DEFAULT_CAMPUS,
    val rollNumber: String = "",
    val hostel: String = "",
    val favouriteDishIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedThemeMode: ThemeMode get() = ThemeMode.fromRaw(themeMode)
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val dishId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPrice: Long = 0L,
    val veg: Boolean = true,
    val specialInstructions: String = "",
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("dishId", dishId)
        put("name", name)
        put("quantity", quantity)
        put("unitPrice", unitPrice)
        put("veg", veg)
        val cleaned = CustomizationHelper.sanitizeInstruction(specialInstructions)
        if (cleaned.isNotEmpty()) {
            put("specialInstructions", cleaned)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CanteenOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val tokenNumber: String = "",
    val campusName: String = "",
    val counterName: String = "",
    val status: String = OrderStatus.RECEIVED.name,
    val pickupSlot: String = "",
    val estimatedMinutes: Long = 12L,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val upiId: String = CanteenCatalog.MERCHANT_UPI_ID,
    val couponCode: String = "",
    val cookingInstructions: String = "",
    val itemSubtotal: Long = 0L,
    val couponDiscount: Long = 0L,
    val totalPaid: Long = 0L,
    val items: List<OrderLineItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val payment: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val resolvedPaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val displayOrderId: String get() = orderCode.ifBlank { "ORD-${id.take(6).uppercase()}" }
    val customizedItemCount: Int get() = items.count { it.specialInstructions.isNotBlank() }
    val hasCustomInstructions: Boolean
        get() = customizedItemCount > 0 || cookingInstructions.isNotBlank()
}

object CustomizationHelper {
    const val MAX_INSTRUCTION_LENGTH = 200

    val QUICK_CUSTOMIZATION_TAGS: List<String> = listOf(
        "No onion",
        "No tomato",
        "No cheese",
        "Less spicy",
        "Extra cheese",
        "Less oil",
        "No mayonnaise",
    )

    fun enforceLiveInputLimit(raw: String): String =
        raw.replace('\r', ' ').replace('\n', ' ').take(MAX_INSTRUCTION_LENGTH)

    fun sanitizeInstruction(raw: String): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex(" {2,}"), " ")
            .trim()
            .take(MAX_INSTRUCTION_LENGTH)

    fun containsQuickTag(current: String, tag: String): Boolean {
        val parts = current.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return parts.any { it.equals(tag, ignoreCase = true) }
    }

    fun toggleQuickTag(current: String, tag: String): String {
        val parts = current.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        val existingIdx = parts.indexOfFirst { it.equals(tag, ignoreCase = true) }
        if (existingIdx >= 0) {
            parts.removeAt(existingIdx)
            return parts.joinToString(", ").take(MAX_INSTRUCTION_LENGTH)
        }
        val candidate = (parts + tag).joinToString(", ")
        return if (candidate.length <= MAX_INSTRUCTION_LENGTH) {
            candidate
        } else {
            current.take(MAX_INSTRUCTION_LENGTH)
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
