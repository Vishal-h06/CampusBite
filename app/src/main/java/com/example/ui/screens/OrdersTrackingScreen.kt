package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CanteenOrder
import com.example.data.OrderStatus
import com.example.data.OrderStatusRules
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.UiState
import com.example.ui.components.KitchenInstructionCallout
import com.example.ui.theme.AmberBadgeDeep
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.VegGreen
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrdersTrackingScreen(
    campusName: String,
    ordersState: UiState<List<CanteenOrder>>,
    trackedOrderId: String?,
    onSelectOrder: (String) -> Unit,
    onOpenPayment: (String) -> Unit,
    onSimulateNextStage: (CanteenOrder) -> Unit,
    onCancelOrder: (CanteenOrder) -> Unit,
    onReorder: (CanteenOrder) -> Unit,
    onBrowseMenu: () -> Unit,
    hasCartItems: Boolean,
    modifier: Modifier = Modifier,
) {
    when (ordersState) {
        UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CrimsonPrimary)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Unable to sync live orders",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = ordersState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        is UiState.Success -> {
            val orders = ordersState.data
            var pendingCancelOrder by remember { mutableStateOf<CanteenOrder?>(null) }
            val primaryOrder = orders.firstOrNull { it.id == trackedOrderId }
                ?: orders.firstOrNull { it.orderStatus.isActive() }
                ?: orders.firstOrNull()

            if (primaryOrder == null) {
                EmptyOrdersState(onBrowseMenu = onBrowseMenu, modifier = modifier)
                return
            }

            val otherOrders = orders.filter { it.id != primaryOrder.id }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (hasCartItems) 96.dp else 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header Row
                item(key = "orders_live_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.linearGradient(listOf(CrimsonPrimary, CrimsonDeep))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Order Status",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${primaryOrder.displayOrderId} • ${primaryOrder.campusName.ifBlank { campusName }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = AmberBadgeDeep,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = primaryOrder.tokenNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Pickup Token Hero Card
                item(key = "token_hero_${primaryOrder.id}") {
                    PickupTokenHeroCard(order = primaryOrder)
                }

                // Pending / Unpaid Payment Action Banner
                if (primaryOrder.orderStatus != OrderStatus.CANCELLED &&
                    primaryOrder.resolvedPaymentStatus != PaymentStatus.PAID
                ) {
                    item(key = "payment_action_${primaryOrder.id}") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (primaryOrder.payment == PaymentMethod.CASH) {
                                            "Cash Payment Pending at Counter"
                                        } else {
                                            "Payment ${primaryOrder.resolvedPaymentStatus.label}"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (primaryOrder.payment == PaymentMethod.CASH) {
                                            "Pay ₹${primaryOrder.totalPaid} when collecting ${primaryOrder.tokenNumber}"
                                        } else {
                                            "Tap to open Payments & verify ₹${primaryOrder.totalPaid}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { onOpenPayment(primaryOrder.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("reopen_payment_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (primaryOrder.payment == PaymentMethod.CASH) "Details" else "Pay Now",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }

                // Order Progress Timeline Card (Live Order Status)
                item(key = "progress_card_${primaryOrder.id}") {
                    OrderProgressCard(
                        order = primaryOrder,
                        onSimulateNextStage = { onSimulateNextStage(primaryOrder) },
                        onCancelOrder = { pendingCancelOrder = primaryOrder },
                    )
                }

                // Order Details Card
                item(key = "details_card_${primaryOrder.id}") {
                    OrderDetailsCard(
                        order = primaryOrder,
                        onCancelOrder = { pendingCancelOrder = primaryOrder },
                        onReorder = { onReorder(primaryOrder) },
                    )
                }

                // My Orders Section (All Other / Past Orders)
                if (otherOrders.isNotEmpty()) {
                    item(key = "past_orders_header") {
                        Text(
                            text = "My Orders",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(otherOrders, key = { it.id }) { pastOrder ->
                        PastOrderSummaryCard(
                            order = pastOrder,
                            onTrack = { onSelectOrder(pastOrder.id) },
                            onCancelOrder = { pendingCancelOrder = pastOrder },
                            onReorder = { onReorder(pastOrder) },
                        )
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
    }
}

@Composable
private fun PickupTokenHeroCard(order: CanteenOrder) {
    val status = order.orderStatus
    val gradientColors = when (status) {
        OrderStatus.COMPLETED -> listOf(Color(0xFF15803D), Color(0xFF166534))
        OrderStatus.CANCELLED -> listOf(Color(0xFF57534E), Color(0xFF292524))
        else -> listOf(CrimsonPrimary, CrimsonDeep)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "YOUR PICKUP TOKEN",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = Color.White.copy(alpha = 0.85f),
                )
                Surface(
                    color = if (status == OrderStatus.CANCELLED) {
                        CrimsonPrimary.copy(alpha = 0.9f)
                    } else {
                        Color.White.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = status.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("hero_order_status_badge"),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = order.tokenNumber,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 34.sp,
                ),
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (status == OrderStatus.CANCELLED) {
                    OrderStatusRules.CANCELLED_MESSAGE
                } else {
                    status.bannerText
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = Color.Black.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = "Payment Status: ${order.resolvedPaymentStatus.label}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = when (status) {
                            OrderStatus.READY -> "Pickup Counter"
                            OrderStatus.COMPLETED -> "Order Status"
                            OrderStatus.CANCELLED -> "Order Status"
                            else -> "Est. Pickup"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6B6561),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when (status) {
                            OrderStatus.READY -> "READY AT ${order.counterName.uppercase()}"
                            OrderStatus.COMPLETED -> "COMPLETED"
                            OrderStatus.CANCELLED -> "CANCELLED"
                            else -> "${order.estimatedMinutes} mins"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (status == OrderStatus.COMPLETED || status == OrderStatus.READY) VegGreen else CrimsonPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderProgressCard(
    order: CanteenOrder,
    onSimulateNextStage: () -> Unit,
    onCancelOrder: () -> Unit,
) {
    val currentStatus = order.orderStatus
    val stages = listOf(
        OrderStatus.RECEIVED,
        OrderStatus.ACCEPTED,
        OrderStatus.PREPARING,
        OrderStatus.READY,
        OrderStatus.COMPLETED,
    )
    val baseMillis = (order.createdAt ?: Timestamp.now()).toDate().time
    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Order Progress",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (currentStatus.nextStage() != null) {
                    OutlinedButton(
                        onClick = onSimulateNextStage,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("simulate_next_stage_button"),
                    ) {
                        Text(
                            text = "Simulate Next Stage",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (currentStatus == OrderStatus.CANCELLED) {
                Surface(
                    color = CrimsonPrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_cancelled_progress_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Normal order preparation stages are hidden because this order is closed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                stages.forEachIndexed { idx, stage ->
                    val isDone = currentStatus.stepIndex > stage.stepIndex ||
                        (currentStatus == OrderStatus.COMPLETED && stage == OrderStatus.COMPLETED)
                    val isCurrent = currentStatus == stage && currentStatus != OrderStatus.COMPLETED
                    val subtitleText = when (stage) {
                        OrderStatus.ACCEPTED -> "${order.counterName} confirmed your items"
                        OrderStatus.READY -> "Show token ${order.tokenNumber} at ${order.counterName}"
                        else -> stage.subtitle
                    }
                    val stageTime = when {
                        isDone || isCurrent -> timeFmt.format(Date(baseMillis + idx * 60_000L))
                        stage == OrderStatus.READY -> "Est. ${timeFmt.format(Date(baseMillis + 10 * 60_000L))}"
                        else -> "Pending"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isDone -> VegGreen
                                            isCurrent -> CrimsonPrimary
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    isDone -> Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Completed",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    isCurrent -> Icon(
                                        imageVector = Icons.Rounded.LocalDining,
                                        contentDescription = "In progress",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    stage == OrderStatus.READY -> Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    else -> Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (idx < stages.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(26.dp)
                                        .background(
                                            if (isDone) VegGreen.copy(alpha = 0.6f)
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isCurrent || isDone) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isDone || isCurrent) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stageTime,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!currentStatus.isCancelled()) {
                val canCancel = currentStatus.canBeCancelled()
                val unavailableReason = OrderStatusRules.cancellationUnavailableReason(currentStatus)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCancelOrder,
                    enabled = canCancel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_order_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canCancel) "Cancel Order" else "Cancel Order (Unavailable)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!canCancel && !unavailableReason.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = unavailableReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("cancel_unavailable_reason"),
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderDetailsCard(
    order: CanteenOrder,
    onCancelOrder: () -> Unit,
    onReorder: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order Details",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${order.payment.paidLabel} • ${order.displayOrderId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OrderStatusBadge(status = order.orderStatus)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Payment Status",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PaymentStatusBadge(status = order.resolvedPaymentStatus)
            }

            if (order.orderStatus.isCancelled()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = OrderStatusRules.CANCELLED_MESSAGE,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CrimsonPrimary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            order.items.forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${item.quantity}× ${item.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "₹${item.unitPrice * item.quantity}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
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

            if (order.couponDiscount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Coupon (${order.couponCode.ifBlank { "PROMO" }})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VegGreen,
                    )
                    Text(
                        text = "-₹${order.couponDiscount}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = VegGreen,
                    )
                }
            }

            if (order.paymentReference.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Payment Ref: ${order.paymentReference}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (order.cookingInstructions.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Chef note: ${order.cookingInstructions}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(vertical = 10.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (order.resolvedPaymentStatus == PaymentStatus.PAID) "Total Paid" else "Total Amount",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "₹${order.totalPaid}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (!order.orderStatus.isCancelled()) {
                val canCancel = order.orderStatus.canBeCancelled()
                val reason = OrderStatusRules.cancellationUnavailableReason(order.orderStatus)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCancelOrder,
                    enabled = canCancel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("order_details_cancel_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canCancel) "Cancel Order" else "Cancel Order (Unavailable)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!canCancel && !reason.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!order.orderStatus.isActive()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onReorder,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reorder Same Meal", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun PastOrderSummaryCard(
    order: CanteenOrder,
    onTrack: () -> Unit,
    onCancelOrder: () -> Unit,
    onReorder: () -> Unit,
) {
    val canCancel = order.orderStatus.canBeCancelled()
    val unavailableReason = OrderStatusRules.cancellationUnavailableReason(order.orderStatus)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTrack),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = order.tokenNumber,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        OrderStatusBadge(status = order.orderStatus)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = order.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${order.totalPaid}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(
                        onClick = onReorder,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("past_order_reorder_${order.id}"),
                    ) {
                        Text(
                            text = "Reorder",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = order.displayOrderId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PaymentStatusBadge(status = order.resolvedPaymentStatus)
            }
            if (!order.orderStatus.isCancelled()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!canCancel && !unavailableReason.isNullOrBlank()) {
                        Text(
                            text = unavailableReason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onCancelOrder,
                        enabled = canCancel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.outline,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("my_orders_cancel_button_${order.id}"),
                    ) {
                        Text(
                            text = "Cancel Order",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canCancel) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CancelOrderConfirmationDialog(
    order: CanteenOrder,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val paymentNote = if (order.resolvedPaymentStatus == PaymentStatus.PAID) {
        "Your payment of ₹${order.totalPaid} will enter our Refund Processing workflow right away."
    } else {
        "Payment is currently ${order.resolvedPaymentStatus.label}, so no charge will be processed."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cancel Order ${order.tokenNumber}?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Are you sure you want to cancel order ${order.displayOrderId} before kitchen preparation begins?",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = paymentNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_cancel_order_button"),
            ) {
                Text("Yes, Cancel Order")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_cancel_order_button"),
            ) {
                Text("Keep Order")
            }
        },
    )
}

@Composable
private fun EmptyOrdersState(
    onBrowseMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No active pickup tokens yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Place an AMC Engineering College canteen order to get your pickup token, instant payment options, and live kitchen tracking.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onBrowseMenu,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("empty_orders_browse_button"),
            ) {
                Text("Explore Canteen Menu")
            }
        }
    }
}
