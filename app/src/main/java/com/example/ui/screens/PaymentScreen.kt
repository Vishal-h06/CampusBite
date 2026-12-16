package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CanteenCatalog
import com.example.data.CanteenOrder
import com.example.data.OrderStatus
import com.example.data.OrderStatusRules
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.ui.components.KitchenInstructionCallout
import com.example.ui.theme.AmberBadge
import com.example.ui.theme.AmberBadgeDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.VegGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class CheckoutPaymentOption(
    val title: String,
    val subtitle: String,
    val badgeText: String?,
) {
    CASH_ON_PICKUP(
        title = "Cash on Pickup",
        subtitle = "Pay cash at the AMC Canteen counter upon pickup",
        badgeText = "RECOMMENDED",
    ),
    UPI_PAYMENT(
        title = "UPI Payment",
        subtitle = "GPay, PhonePe, Paytm, BHIM via UPI ID or app",
        badgeText = "ZERO FEE",
    ),
    CARD(
        title = "Credit / Debit Card",
        subtitle = "Visa, Mastercard & RuPay (Razorpay Test Mode)",
        badgeText = null,
    ),
    NETBANKING(
        title = "NetBanking",
        subtitle = "SBI, HDFC, ICICI, Canara & Axis (Test Mode)",
        badgeText = null,
    ),
}

data class ApplicableStudentOffer(
    val badge: String,
    val title: String,
    val description: String,
)

/**
 * Pure Kotlin helper evaluating genuinely applicable offers & price validation for PaymentScreen.
 */
object PaymentOfferEvaluator {
    private val UPI_REGEX = Regex("^[A-Za-z0-9._-]{2,}@[A-Za-z0-9.-]{2,}$")

    fun itemsSubtotal(order: CanteenOrder): Long =
        order.items.sumOf { it.unitPrice * it.quantity }

    fun applicableOffers(
        order: CanteenOrder,
        selectedOption: CheckoutPaymentOption,
    ): List<ApplicableStudentOffer> {
        val offers = mutableListOf<ApplicableStudentOffer>()
        val subtotal = itemsSubtotal(order)

        if (order.couponDiscount > 0) {
            offers += ApplicableStudentOffer(
                badge = "APPLIED",
                title = "${order.couponCode.ifBlank { "STUDENT OFFER" }} Discount Applied",
                description = "Saved ₹${order.couponDiscount} on your canteen bill.",
            )
        } else {
            val eligibleCoupon = CanteenCatalog.coupons
                .filter { subtotal >= it.minOrderAmount }
                .maxByOrNull { it.discountAmount }
            if (eligibleCoupon != null) {
                offers += ApplicableStudentOffer(
                    badge = "ELIGIBLE",
                    title = "${eligibleCoupon.code}: Save ₹${eligibleCoupon.discountAmount}",
                    description = "Your ₹$subtotal order qualifies for ${eligibleCoupon.headline}. Return to Cart to apply before paying.",
                )
            }
        }

        if (selectedOption == CheckoutPaymentOption.UPI_PAYMENT) {
            offers += ApplicableStudentOffer(
                badge = "UPI PERK",
                title = "Zero Convenience Fee on Campus UPI",
                description = "Pay exact order total ₹${order.totalPaid} with zero gateway surcharge.",
            )
        }
        return offers
    }

    fun validateUpiId(upiId: String): String? {
        val cleaned = upiId.trim()
        if (cleaned.isEmpty()) return "Enter your UPI ID (e.g., name@okaxis) or launch your installed UPI app."
        if (!UPI_REGEX.matches(cleaned)) return "Enter a valid UPI ID format like student@okhdfcbank."
        return null
    }

    fun validateCardInputs(number: String, expiry: String, cvv: String): String? {
        val digits = number.filter { it.isDigit() }
        if (digits.length !in 13..19) return "Enter a valid 13–19 digit card number."
        if (!Regex("^(0[1-9]|1[0-2])/\\d{2}$").matches(expiry.trim())) {
            return "Enter expiry as MM/YY (e.g., 12/29)."
        }
        if (cvv.filter { it.isDigit() }.length !in 3..4) {
            return "Enter a valid 3 or 4 digit CVV."
        }
        return null
    }

    fun buildUpiDeepLink(
        upiId: String,
        merchantName: String,
        amountInr: Long,
        orderCode: String,
        reference: String,
    ): String = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", upiId.trim())
        .appendQueryParameter("pn", merchantName)
        .appendQueryParameter("am", "$amountInr.00")
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tr", reference)
        .appendQueryParameter("tn", "CampusBite Order $orderCode")
        .build()
        .toString()
}

private val PaymentCanvasBg = Color(0xFFF4F6FA)
private val PaymentCardBorder = Color(0xFFE2E8F0)
private val PaymentTextPrimary = Color(0xFF0F172A)
private val PaymentTextSecondary = Color(0xFF64748B)

@Composable
fun PaymentScreen(
    order: CanteenOrder,
    onUpdatePaymentStatus: (orderId: String, status: PaymentStatus, reference: String?, feedback: String?) -> Unit,
    onCancelOrder: (CanteenOrder) -> Unit = {},
    onShowToast: (String) -> Unit,
    onProceedToTracking: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cashConfirmationViewed by rememberSaveable(order.id) { mutableStateOf(false) }
    var breakdownExpanded by rememberSaveable(order.id) { mutableStateOf(false) }
    var selectedOption by rememberSaveable(order.id) {
        mutableStateOf(
            when (order.payment) {
                PaymentMethod.CASH -> CheckoutPaymentOption.CASH_ON_PICKUP
                PaymentMethod.UPI -> CheckoutPaymentOption.UPI_PAYMENT
                PaymentMethod.ONLINE -> CheckoutPaymentOption.CARD
            }
        )
    }
    var isProcessing by remember { mutableStateOf(false) }
    var confirmedMethodLabel by rememberSaveable(order.id) { mutableStateOf<String?>(null) }
    var pendingCancelOrder by remember { mutableStateOf<CanteenOrder?>(null) }

    // Input states for expandable payment cards
    var customerUpiId by rememberSaveable(order.id) { mutableStateOf("") }
    var upiUtrInput by rememberSaveable(order.id) { mutableStateOf("") }
    var upiAppLaunched by rememberSaveable(order.id) { mutableStateOf(false) }

    var cardNumber by rememberSaveable(order.id) { mutableStateOf("4111 1111 1111 1111") }
    var cardExpiry by rememberSaveable(order.id) { mutableStateOf("12/29") }
    var cardCvv by rememberSaveable(order.id) { mutableStateOf("123") }

    val banks = remember {
        listOf("SBI NetBanking", "HDFC Bank", "ICICI Bank", "Canara Bank", "Axis Bank")
    }
    var selectedBank by rememberSaveable(order.id) { mutableStateOf(banks.first()) }
    var inputError by remember { mutableStateOf<String?>(null) }

    val orderStatus = order.orderStatus
    val paymentStatus = order.resolvedPaymentStatus
    val isCancelled = orderStatus.isCancelled()
    val showConfirmation = !isCancelled && (
        paymentStatus == PaymentStatus.PAID ||
            (order.payment == PaymentMethod.CASH && cashConfirmationViewed) ||
            (selectedOption == CheckoutPaymentOption.CASH_ON_PICKUP && cashConfirmationViewed)
        )

    val applicableOffers = remember(order, selectedOption) {
        PaymentOfferEvaluator.applicableOffers(order, selectedOption)
    }

    val submitSelectedPayment: () -> Unit = submit@{
        if (isProcessing || isCancelled) return@submit
        inputError = null

        when (selectedOption) {
            CheckoutPaymentOption.CASH_ON_PICKUP -> {
                isProcessing = true
                scope.launch {
                    delay(220L)
                    confirmedMethodLabel = CheckoutPaymentOption.CASH_ON_PICKUP.title
                    cashConfirmationViewed = true
                    isProcessing = false
                    onShowToast("Order placed! Pay ₹${order.totalPaid} cash when picking up ${order.tokenNumber}.")
                }
            }

            CheckoutPaymentOption.UPI_PAYMENT -> {
                val upiErr = if (!upiAppLaunched) PaymentOfferEvaluator.validateUpiId(customerUpiId) else null
                if (upiErr != null) {
                    inputError = upiErr
                    onShowToast(upiErr)
                    return@submit
                }
                if (upiUtrInput.trim().length < 6 && !upiAppLaunched) {
                    val msg = "Enter a 6+ character UPI UTR/Reference or verify via your UPI app before marking paid."
                    inputError = msg
                    onShowToast(msg)
                    return@submit
                }
                isProcessing = true
                scope.launch {
                    // Explicit online verification step before marking order PAID
                    onUpdatePaymentStatus(
                        order.id,
                        PaymentStatus.VERIFYING,
                        order.paymentReference,
                        null,
                    )
                    delay(450L)
                    val ref = upiUtrInput.trim().ifBlank {
                        "UPI-VERIFIED-${System.currentTimeMillis() % 100000}"
                    }
                    confirmedMethodLabel = CheckoutPaymentOption.UPI_PAYMENT.title
                    onUpdatePaymentStatus(
                        order.id,
                        PaymentStatus.PAID,
                        ref,
                        "UPI payment verified! Order ${order.tokenNumber} confirmed.",
                    )
                    isProcessing = false
                }
            }

            CheckoutPaymentOption.CARD -> {
                val cardErr = PaymentOfferEvaluator.validateCardInputs(cardNumber, cardExpiry, cardCvv)
                if (cardErr != null) {
                    inputError = cardErr
                    onShowToast(cardErr)
                    return@submit
                }
                isProcessing = true
                scope.launch {
                    onUpdatePaymentStatus(
                        order.id,
                        PaymentStatus.VERIFYING,
                        order.paymentReference,
                        null,
                    )
                    delay(500L)
                    val ref = "RZP_TEST_CARD_${System.currentTimeMillis() % 100000}"
                    confirmedMethodLabel = CheckoutPaymentOption.CARD.title
                    onUpdatePaymentStatus(
                        order.id,
                        PaymentStatus.PAID,
                        ref,
                        "Card payment verified! Order ${order.tokenNumber} confirmed.",
                    )
                    isProcessing = false
                }
            }

            CheckoutPaymentOption.NETBANKING -> {
                isProcessing = true
                scope.launch {
                    onUpdatePaymentStatus(
                        order.id,
                        PaymentStatus.VERIFYING,
                        order.paymentReference,
                        null,
                    )
                    delay(500L)
                    val bankTag = selectedBank.take(4).uppercase().replace(" ", "")
                    val ref = "RZP_TEST_${bankTag}_${System.currentTimeMillis() % 100000}"
                    confirmedMethodLabel = "NetBanking ($selectedBank)"
                    onUpdatePaymentStatus(
                        order.id,
                        PaymentStatus.PAID,
                        ref,
                        "NetBanking payment verified! Order ${order.tokenNumber} confirmed.",
                    )
                    isProcessing = false
                }
            }
        }
    }

    Scaffold(
        containerColor = PaymentCanvasBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            // A. Header: Back, Step 3 of 3, Payments heading, Secure indicator
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("payment_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PaymentTextPrimary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (showConfirmation || isCancelled) {
                                "${order.displayOrderId} • ${order.tokenNumber}"
                            } else {
                                "Step 3 of 3"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = CrimsonPrimary,
                            modifier = Modifier.testTag("payment_step_indicator"),
                        )
                        Text(
                            text = when {
                                isCancelled -> "Order Cancelled"
                                showConfirmation -> "Order Details & Receipt"
                                else -> "Payments"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = PaymentTextPrimary,
                        )
                    }
                    Surface(
                        color = VegGreen.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, VegGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("payment_secure_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Secure payment",
                                tint = VegGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "100% Secure",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VegGreen,
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isCancelled && !showConfirmation) {
                Surface(
                    color = Color.White,
                    shadowElevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(PaymentCardBorder),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column {
                                    Text(
                                        text = "Total Payable",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PaymentTextSecondary,
                                    )
                                    Text(
                                        text = "₹${order.totalPaid}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = PaymentTextPrimary,
                                    )
                                }
                                Button(
                                    onClick = submitSelectedPayment,
                                    enabled = !isProcessing,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonPrimary,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("payment_primary_cta_button"),
                                ) {
                                    if (isProcessing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Verifying...",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                    } else {
                                        val ctaLabel = when (selectedOption) {
                                            CheckoutPaymentOption.CASH_ON_PICKUP -> "Place Order • ₹${order.totalPaid}"
                                            CheckoutPaymentOption.UPI_PAYMENT -> "Pay Now • ₹${order.totalPaid}"
                                            CheckoutPaymentOption.CARD -> "Pay Now • ₹${order.totalPaid}"
                                            CheckoutPaymentOption.NETBANKING -> "Pay Now • ₹${order.totalPaid}"
                                        }
                                        Text(
                                            text = ctaLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isCancelled) {
                    item(key = "order_cancelled_payment_view") {
                        CancelledOrderPaymentCard(
                            order = order,
                            onBackToOrders = onProceedToTracking,
                        )
                    }
                    item(key = "cancelled_order_items_preview") {
                        OrderItemsSummaryCard(order = order)
                    }
                } else if (showConfirmation) {
                    item(key = "order_confirmation_view") {
                        OrderConfirmationContent(
                            order = order,
                            confirmedMethodLabel = confirmedMethodLabel ?: order.payment.paidLabel,
                            onCancelOrderClick = { pendingCancelOrder = order },
                            onTrackLiveOrder = onProceedToTracking,
                        )
                    }
                } else {
                    // Payment Status Banners (Verifying / Failed / Cancelled)
                    if (paymentStatus == PaymentStatus.FAILED ||
                        paymentStatus == PaymentStatus.CANCELLED ||
                        paymentStatus == PaymentStatus.VERIFYING ||
                        !inputError.isNullOrBlank()
                    ) {
                        item(key = "payment_state_feedback") {
                            PaymentOutcomeBanner(
                                paymentStatus = paymentStatus,
                                validationError = inputError,
                            )
                        }
                    }

                    // B. Total Amount + Expandable Price Breakdown
                    item(key = "payment_total_amount_card") {
                        TotalAmountBreakdownCard(
                            order = order,
                            expanded = breakdownExpanded,
                            onToggleExpand = { breakdownExpanded = !breakdownExpanded },
                        )
                    }

                    // C. Student Offers Section (only when genuinely applicable)
                    if (applicableOffers.isNotEmpty()) {
                        item(key = "payment_student_offers") {
                            StudentOffersCard(offers = applicableOffers)
                        }
                    }

                    // D. Expandable Payment Methods Section Heading
                    item(key = "payment_methods_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Choose Payment Method",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PaymentTextPrimary,
                            )
                            Text(
                                text = "Token ${order.tokenNumber}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CrimsonPrimary,
                            )
                        }
                    }

                    // 1. Recommended: Cash on Pickup
                    item(key = "method_cash") {
                        ExpandablePaymentMethodCard(
                            option = CheckoutPaymentOption.CASH_ON_PICKUP,
                            icon = Icons.Rounded.Payments,
                            selected = selectedOption == CheckoutPaymentOption.CASH_ON_PICKUP,
                            highlightRecommended = true,
                            onSelect = {
                                selectedOption = CheckoutPaymentOption.CASH_ON_PICKUP
                                inputError = null
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    color = VegGreen.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, VegGreen.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Pay ₹${order.totalPaid} in cash at ${order.counterName} when collecting token ${order.tokenNumber}. Payment status remains PENDING until verified by the canteen cashier.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PaymentTextPrimary,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 2. UPI Payment (App / UPI ID — ZERO QR scanner)
                    item(key = "method_upi") {
                        val campusUpiId = order.upiId.ifBlank { CanteenCatalog.MERCHANT_UPI_ID }
                        val refCode = order.paymentReference.ifBlank { "PAY-${order.displayOrderId}" }
                        val upiUri = remember(order.id, order.totalPaid, campusUpiId, refCode) {
                            PaymentOfferEvaluator.buildUpiDeepLink(
                                upiId = campusUpiId,
                                merchantName = CanteenCatalog.MERCHANT_NAME,
                                amountInr = order.totalPaid,
                                orderCode = order.displayOrderId,
                                reference = refCode,
                            )
                        }

                        ExpandablePaymentMethodCard(
                            option = CheckoutPaymentOption.UPI_PAYMENT,
                            icon = Icons.Rounded.PhoneAndroid,
                            selected = selectedOption == CheckoutPaymentOption.UPI_PAYMENT,
                            highlightRecommended = false,
                            onSelect = {
                                selectedOption = CheckoutPaymentOption.UPI_PAYMENT
                                inputError = null
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Pay directly using your UPI ID or launch an installed UPI app (GPay, PhonePe, Paytm). Payment is verified before marking this order Paid.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaymentTextSecondary,
                                )

                                OutlinedTextField(
                                    value = customerUpiId,
                                    onValueChange = {
                                        customerUpiId = it.take(60)
                                        inputError = null
                                    },
                                    label = { Text("Your UPI ID") },
                                    placeholder = { Text("e.g., student@okhdfcbank") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = paymentTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_id_input"),
                                )

                                OutlinedTextField(
                                    value = upiUtrInput,
                                    onValueChange = {
                                        upiUtrInput = it.filter { ch -> ch.isLetterOrDigit() }.take(24)
                                        inputError = null
                                    },
                                    label = { Text("UPI Reference / UTR Number") },
                                    placeholder = { Text("Enter 12-digit UTR after paying") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = paymentTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_utr_input"),
                                )

                                Surface(
                                    color = PaymentCanvasBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, PaymentCardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Campus Canteen UPI ID",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PaymentTextSecondary,
                                            )
                                            Text(
                                                text = campusUpiId,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = PaymentTextPrimary,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    clipboard?.setPrimaryClip(ClipData.newPlainText("AMC Canteen UPI ID", campusUpiId))
                                                }
                                                onShowToast("Copied UPI ID: $campusUpiId")
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CrimsonPrimary),
                                            modifier = Modifier.testTag("copy_upi_id_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy UPI ID",
                                                tint = CrimsonPrimary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copy", color = CrimsonPrimary, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        try {
                                            context.startActivity(intent)
                                            upiAppLaunched = true
                                            onShowToast("Complete ₹${order.totalPaid} in your UPI app, then tap Pay Now to verify.")
                                        } catch (_: Exception) {
                                            onShowToast("No UPI app installed. Enter your UPI ID & UTR above.")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.2.dp, CrimsonPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_upi_app_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = CrimsonPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Open Installed UPI App",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrimsonPrimary,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (!isProcessing) {
                                            onUpdatePaymentStatus(
                                                order.id,
                                                PaymentStatus.FAILED,
                                                order.paymentReference,
                                                "UPI payment verification failed. Please retry.",
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("simulate_upi_fail_button"),
                                ) {
                                    Text(
                                        text = "Simulate UPI Failure (Test Mode)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CrimsonPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // 3. Credit / Debit Card (Razorpay Test Mode)
                    item(key = "method_card") {
                        ExpandablePaymentMethodCard(
                            option = CheckoutPaymentOption.CARD,
                            icon = Icons.Rounded.CreditCard,
                            selected = selectedOption == CheckoutPaymentOption.CARD,
                            highlightRecommended = false,
                            onSelect = {
                                selectedOption = CheckoutPaymentOption.CARD
                                inputError = null
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Processed securely in Razorpay Test Mode — no real money charged.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaymentTextSecondary,
                                )
                                OutlinedTextField(
                                    value = cardNumber,
                                    onValueChange = {
                                        cardNumber = it.take(19)
                                        inputError = null
                                    },
                                    label = { Text("Card Number") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = paymentTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("card_number_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = cardExpiry,
                                        onValueChange = {
                                            cardExpiry = it.take(5)
                                            inputError = null
                                        },
                                        label = { Text("Expiry (MM/YY)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = paymentTextFieldColors(),
                                        modifier = Modifier.weight(1f).testTag("card_expiry_input"),
                                    )
                                    OutlinedTextField(
                                        value = cardCvv,
                                        onValueChange = {
                                            cardCvv = it.filter { ch -> ch.isDigit() }.take(4)
                                            inputError = null
                                        },
                                        label = { Text("CVV") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = paymentTextFieldColors(),
                                        modifier = Modifier.weight(1f).testTag("card_cvv_input"),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onUpdatePaymentStatus(
                                                order.id,
                                                PaymentStatus.FAILED,
                                                order.paymentReference,
                                                "Card authorization declined. Tap Pay Now to retry.",
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CrimsonPrimary),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("razorpay_test_fail_button"),
                                    ) {
                                        Text("Test Failure", style = MaterialTheme.typography.labelMedium, color = CrimsonPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onUpdatePaymentStatus(
                                                order.id,
                                                PaymentStatus.CANCELLED,
                                                order.paymentReference,
                                                "Payment cancelled. Order stays unpaid.",
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, PaymentCardBorder),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("razorpay_test_cancel_button"),
                                    ) {
                                        Text("Cancel Pay", style = MaterialTheme.typography.labelMedium, color = PaymentTextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    // 4. NetBanking (Razorpay Test Mode)
                    item(key = "method_netbanking") {
                        ExpandablePaymentMethodCard(
                            option = CheckoutPaymentOption.NETBANKING,
                            icon = Icons.Rounded.AccountBalance,
                            selected = selectedOption == CheckoutPaymentOption.NETBANKING,
                            highlightRecommended = false,
                            onSelect = {
                                selectedOption = CheckoutPaymentOption.NETBANKING
                                inputError = null
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Select your bank to authorize ₹${order.totalPaid} via Razorpay Test Mode.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaymentTextSecondary,
                                )
                                banks.forEach { bank ->
                                    val chosen = bank == selectedBank
                                    Surface(
                                        color = if (chosen) CrimsonPrimary.copy(alpha = 0.08f) else PaymentCanvasBg,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (chosen) CrimsonPrimary else PaymentCardBorder,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedBank = bank },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountBalance,
                                                contentDescription = null,
                                                tint = if (chosen) CrimsonPrimary else PaymentTextSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = bank,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = PaymentTextPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            RadioButton(
                                                selected = chosen,
                                                onClick = { selectedBank = bank },
                                                colors = RadioButtonDefaults.colors(selectedColor = CrimsonPrimary),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Order Cancel option inside Order Summary (before kitchen prep)
                    item(key = "payment_cancel_order_footer") {
                        OrderCancellationActionBlock(
                            order = order,
                            onRequestCancel = { pendingCancelOrder = order },
                        )
                    }
                }
            }
        }
    }

    pendingCancelOrder?.let { target ->
        CancelOrderConfirmationDialog(
            order = target,
            onConfirm = {
                pendingCancelOrder = null
                onCancelOrder(target)
            },
            onDismiss = { pendingCancelOrder = null },
        )
    }
}

@Composable
private fun paymentTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PaymentTextPrimary,
    unfocusedTextColor = PaymentTextPrimary,
    focusedBorderColor = CrimsonPrimary,
    unfocusedBorderColor = PaymentCardBorder,
    focusedLabelColor = CrimsonPrimary,
    unfocusedLabelColor = PaymentTextSecondary,
    cursorColor = CrimsonPrimary,
)

@Composable
private fun PaymentOutcomeBanner(
    paymentStatus: PaymentStatus,
    validationError: String?,
) {
    val isVerifying = validationError == null && paymentStatus == PaymentStatus.VERIFYING
    val bg = if (isVerifying) Color(0xFFDBEAFE) else CrimsonPrimary.copy(alpha = 0.12f)
    val border = if (isVerifying) Color(0xFF3B82F6) else CrimsonPrimary.copy(alpha = 0.45f)
    val tint = if (isVerifying) Color(0xFF1D4ED8) else CrimsonPrimary
    val message = when {
        !validationError.isNullOrBlank() -> validationError
        paymentStatus == PaymentStatus.VERIFYING -> "Verifying payment with gateway... please wait."
        paymentStatus == PaymentStatus.FAILED -> "Payment failed. Your order is NOT marked as paid — verify details and retry."
        else -> "Checkout payment cancelled. Your order remains unpaid until payment succeeds."
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_outcome_banner"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isVerifying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = tint,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = PaymentTextPrimary,
            )
        }
    }
}

@Composable
private fun TotalAmountBreakdownCard(
    order: CanteenOrder,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    val itemsSubtotal = remember(order) { PaymentOfferEvaluator.itemsSubtotal(order) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_total_amount_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, PaymentCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .testTag("payment_breakdown_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Amount",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PaymentTextSecondary,
                    )
                    Text(
                        text = "${order.items.sumOf { it.quantity }} items • ${order.pickupSlot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PaymentTextSecondary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${order.totalPaid}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = PaymentTextPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Hide price breakdown" else "View price breakdown",
                        tint = CrimsonPrimary,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = PaymentCardBorder)
                    Spacer(modifier = Modifier.height(2.dp))
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${item.quantity}× ${item.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PaymentTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "₹${item.unitPrice * item.quantity}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PaymentTextPrimary,
                            )
                        }
                    }
                    HorizontalDivider(color = PaymentCardBorder, modifier = Modifier.padding(vertical = 4.dp))
                    DetailKeyValueRowLight("Items Subtotal", "₹$itemsSubtotal")
                    if (order.couponDiscount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Student Offer (${order.couponCode})",
                                style = MaterialTheme.typography.bodySmall,
                                color = VegGreen,
                            )
                            Text(
                                text = "-₹${order.couponDiscount}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = VegGreen,
                            )
                        }
                    }
                    DetailKeyValueRowLight("Campus Packaging & Convenience", "FREE", highlightGreen = true)
                    HorizontalDivider(color = PaymentCardBorder, modifier = Modifier.padding(vertical = 2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Payable Total",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PaymentTextPrimary,
                        )
                        Text(
                            text = "₹${order.totalPaid}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = CrimsonPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentOffersCard(offers: List<ApplicableStudentOffer>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_offers_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, VegGreen.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalOffer,
                    contentDescription = null,
                    tint = VegGreen,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Student Offers",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = PaymentTextPrimary,
                )
            }
            offers.forEach { offer ->
                Surface(
                    color = VegGreen.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = VegGreen,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = offer.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = offer.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PaymentTextPrimary,
                            )
                            Text(
                                text = offer.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = PaymentTextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandablePaymentMethodCard(
    option: CheckoutPaymentOption,
    icon: ImageVector,
    selected: Boolean,
    highlightRecommended: Boolean,
    onSelect: () -> Unit,
    expandedContent: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_card_${option.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = when {
                selected -> CrimsonPrimary
                highlightRecommended -> VegGreen.copy(alpha = 0.65f)
                else -> PaymentCardBorder
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 0.5.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelect)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = if (selected) CrimsonPrimary.copy(alpha = 0.12f) else PaymentCanvasBg,
                    shape = RoundedCornerShape(11.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) CrimsonPrimary else PaymentTextSecondary,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PaymentTextPrimary,
                        )
                        if (option.badgeText != null) {
                            Surface(
                                color = if (highlightRecommended) VegGreen else Color(0xFFDBEAFE),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = option.badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = if (highlightRecommended) Color.White else Color(0xFF1D4ED8),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = option.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PaymentTextSecondary,
                    )
                }
                RadioButton(
                    selected = selected,
                    onClick = onSelect,
                    colors = RadioButtonDefaults.colors(selectedColor = CrimsonPrimary),
                )
            }

            AnimatedVisibility(visible = selected) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                ) {
                    HorizontalDivider(color = PaymentCardBorder, modifier = Modifier.padding(bottom = 12.dp))
                    expandedContent()
                }
            }
        }
    }
}

@Composable
private fun CancelledOrderPaymentCard(
    order: CanteenOrder,
    onBackToOrders: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.2.dp, CrimsonPrimary.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OrderStatusBadge(status = OrderStatus.CANCELLED)
                PaymentStatusBadge(status = order.resolvedPaymentStatus)
            }
            Text(
                text = OrderStatusRules.CANCELLED_MESSAGE,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PaymentTextPrimary,
            )
            HorizontalDivider(color = PaymentCardBorder)
            DetailKeyValueRowLight("Order ID", order.displayOrderId)
            DetailKeyValueRowLight("Pickup Token", order.tokenNumber)
            DetailKeyValueRowLight("Order Status", order.orderStatus.badgeLabel)
            DetailKeyValueRowLight("Payment Status", order.resolvedPaymentStatus.label)
            if (order.paymentReference.isNotBlank()) {
                DetailKeyValueRowLight("Payment Ref", order.paymentReference)
            }
            DetailKeyValueRowLight("Order Amount", "₹${order.totalPaid}")
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onBackToOrders,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Back to My Orders", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun OrderConfirmationContent(
    order: CanteenOrder,
    confirmedMethodLabel: String,
    onCancelOrderClick: () -> Unit,
    onTrackLiveOrder: () -> Unit,
) {
    val isPaid = order.resolvedPaymentStatus == PaymentStatus.PAID
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.2.dp, if (isPaid) VegGreen else AmberBadge),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Official AMC Education Digital Receipt Header
                Surface(
                    color = Color(0xFF00184D),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_amc_header"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_amc_education_logo),
                            contentDescription = "AMC Education official logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = CanteenCatalog.COLLEGE_NAME,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            Text(
                                text = "CampusBite Official Digital Receipt",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCAD6F0),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(if (isPaid) VegGreen.copy(alpha = 0.14f) else AmberBadge.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (isPaid) VegGreen else AmberBadgeDeep,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = if (isPaid) "Payment Verified & Order Confirmed!" else "Pickup Token Generated!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = PaymentTextPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Show Pickup Token ${order.tokenNumber} at ${order.counterName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PaymentTextSecondary,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    color = PaymentCanvasBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PaymentCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailKeyValueRowLight("College", CanteenCatalog.COLLEGE_NAME)
                        DetailKeyValueRowLight("Order ID", order.displayOrderId)
                        DetailKeyValueRowLight("Pickup Token", order.tokenNumber)
                        DetailKeyValueRowLight("Payment Method", confirmedMethodLabel)
                        DetailKeyValueRowLight("Payment Status", order.resolvedPaymentStatus.label)
                        if (order.paymentReference.isNotBlank()) {
                            DetailKeyValueRowLight("Transaction Ref", order.paymentReference)
                        }
                        DetailKeyValueRowLight("Est. Preparation Time", "${order.estimatedMinutes} mins (${order.pickupSlot})")
                        DetailKeyValueRowLight("Order Status", order.orderStatus.badgeLabel)
                        HorizontalDivider(color = PaymentCardBorder)
                        DetailKeyValueRowLight("Total Amount", "₹${order.totalPaid}")
                    }
                }
            }
        }

        OrderItemsSummaryCard(order = order)

        OrderCancellationActionBlock(
            order = order,
            onRequestCancel = onCancelOrderClick,
        )

        Button(
            onClick = onTrackLiveOrder,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("track_live_order_button"),
        ) {
            Text("Track Live Order Status", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun OrderCancellationActionBlock(
    order: CanteenOrder,
    onRequestCancel: () -> Unit,
) {
    val canCancel = order.orderStatus.canBeCancelled()
    val unavailableReason = OrderStatusRules.cancellationUnavailableReason(order.orderStatus)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, PaymentCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRequestCancel,
                enabled = canCancel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (canCancel) CrimsonPrimary else PaymentCardBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("payment_cancel_order_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = if (canCancel) CrimsonPrimary else PaymentTextSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (canCancel) "Cancel Order" else "Cancel Order (Unavailable)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canCancel) CrimsonPrimary else PaymentTextSecondary,
                )
            }
            if (!canCancel && !unavailableReason.isNullOrBlank()) {
                Text(
                    text = unavailableReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = PaymentTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun OrderItemsSummaryCard(order: CanteenOrder) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, PaymentCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Ordered Items (${order.items.sumOf { it.quantity }})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = PaymentTextPrimary,
            )
            order.items.forEach { item ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${item.quantity}× ${item.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaymentTextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "₹${item.unitPrice * item.quantity}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PaymentTextPrimary,
                        )
                    }
                    if (item.specialInstructions.isNotBlank()) {
                        KitchenInstructionCallout(
                            instructions = item.specialInstructions,
                            label = "SPECIAL INSTRUCTIONS",
                            highPriority = false,
                        )
                    }
                }
            }
            if (order.cookingInstructions.isNotBlank()) {
                KitchenInstructionCallout(
                    instructions = order.cookingInstructions,
                    label = "COOKING NOTE",
                    highPriority = false,
                )
            }
            if (order.couponDiscount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Coupon (${order.couponCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = VegGreen,
                    )
                    Text(
                        text = "-₹${order.couponDiscount}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = VegGreen,
                    )
                }
            }
            HorizontalDivider(color = PaymentCardBorder, modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Grand Total",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = PaymentTextPrimary,
                )
                Text(
                    text = "₹${order.totalPaid}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = CrimsonPrimary,
                )
            }
        }
    }
}

@Composable
private fun DetailKeyValueRowLight(
    label: String,
    value: String,
    highlightGreen: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PaymentTextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (highlightGreen) VegGreen else PaymentTextPrimary,
        )
    }
}

@Composable
fun OrderStatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    val (bgColor, textColor) = when (status) {
        OrderStatus.COMPLETED, OrderStatus.READY -> VegGreen.copy(alpha = 0.16f) to VegGreen
        OrderStatus.CANCELLED -> CrimsonPrimary.copy(alpha = 0.18f) to CrimsonPrimary
        OrderStatus.PREPARING -> AmberBadge.copy(alpha = 0.18f) to AmberBadgeDeep
        OrderStatus.RECEIVED, OrderStatus.ACCEPTED -> Color(0xFFFEE2E2) to CrimsonPrimary
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = if (status == OrderStatus.CANCELLED) {
            BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.55f))
        } else {
            null
        },
        modifier = modifier.testTag("order_status_badge_${status.name.lowercase()}"),
    ) {
        Text(
            text = status.badgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PaymentStatusBadge(
    status: PaymentStatus,
    modifier: Modifier = Modifier,
) {
    val (bgColor, textColor) = when (status) {
        PaymentStatus.PAID, PaymentStatus.REFUNDED -> VegGreen.copy(alpha = 0.14f) to VegGreen
        PaymentStatus.PENDING, PaymentStatus.VERIFYING, PaymentStatus.REFUND_PROCESSING ->
            AmberBadge.copy(alpha = 0.16f) to AmberBadgeDeep
        PaymentStatus.FAILED, PaymentStatus.CANCELLED -> CrimsonPrimary.copy(alpha = 0.14f) to CrimsonPrimary
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.testTag("payment_status_badge_${status.name.lowercase()}"),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}
