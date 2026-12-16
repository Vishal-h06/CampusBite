package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CanteenCatalog
import com.example.data.CartEntry
import com.example.data.DishItem
import com.example.data.MealAddonRecommender
import com.example.data.PaymentMethod
import com.example.ui.CartUiState
import com.example.ui.components.CompleteYourMealSection
import com.example.ui.components.DietaryBadge
import com.example.ui.components.DishArtwork
import com.example.ui.components.FoodCustomizationDialog
import com.example.ui.theme.AmberBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.VegGreen

private val QUICK_COOKING_NOTES = listOf(
    "Less spicy",
    "Extra chutney",
    "No onion",
    "Serve piping hot",
)

@Composable
fun CartCheckoutScreen(
    campusName: String,
    menuDishes: List<DishItem>,
    cartState: CartUiState,
    onBack: () -> Unit,
    onAddMore: () -> Unit,
    onIncrementDish: (String) -> Unit,
    onDecrementDish: (String) -> Unit,
    onRemoveDish: (String) -> Unit,
    onUpdateItemInstructions: (dishId: String, instructions: String) -> Unit,
    onCookingInstructionsChange: (String) -> Unit,
    onCouponInputChange: (String) -> Unit,
    onApplyCoupon: (String?) -> Unit,
    onPickupSlotSelected: (String) -> Unit,
    onPaymentMethodSelected: (PaymentMethod) -> Unit,
    onPlaceOrder: () -> Unit,
) {
    BackHandler(onBack = onBack)

    // Track add-ons tapped inside Complete Your Meal during this cart visit so their card transitions
    // smoothly from ADD to ADDED / - qty + instead of vanishing abruptly.
    var addedViaUpsellIds by remember { mutableStateOf(setOf<String>()) }
    var editingInstructionEntry by remember { mutableStateOf<CartEntry?>(null) }

    val cartList = remember(cartState.entries, cartState.itemInstructions, menuDishes) {
        cartState.resolveCartList(menuDishes).sortedBy { it.dish.isAddon }
    }
    val totalItemCount = remember(cartList) { cartList.sumOf { it.quantity } }
    val foodSubtotal = remember(cartState.entries, menuDishes) { cartState.foodSubtotal(menuDishes) }
    val addonSubtotal = remember(cartState.entries, menuDishes) { cartState.addonSubtotal(menuDishes) }
    val addonItemCount = remember(cartState.entries, menuDishes) { cartState.addonItemCount(menuDishes) }
    val itemDiscountSavings = remember(cartState.entries, menuDishes) { cartState.itemDiscountSavings(menuDishes) }
    val couponDiscount = remember(cartState, menuDishes) { cartState.couponDiscount(menuDishes) }
    val grandTotal = remember(cartState, menuDishes) { cartState.grandTotal(menuDishes) }
    val totalSavings = itemDiscountSavings + couponDiscount

    val recommendedAddons = remember(cartList, menuDishes, addedViaUpsellIds) {
        MealAddonRecommender.recommendAddons(
            cartEntries = cartList,
            menuDishes = menuDishes,
            keepVisibleIds = addedViaUpsellIds,
        )
    }
    val pairingSummary = remember(cartList) {
        MealAddonRecommender.buildPairingSummary(cartList)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("cart_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Cart",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = campusName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "Self Pickup",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        },
        // 8. Final Place Order Button
        bottomBar = {
            if (cartList.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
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
                                .height(0.8.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Button(
                                onClick = onPlaceOrder,
                                enabled = !cartState.isPlacingOrder,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonPrimary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .widthIn(max = 648.dp)
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("place_order_button"),
                            ) {
                                if (cartState.isPlacingOrder) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Creating Order...", style = MaterialTheme.typography.labelLarge)
                                } else {
                                    val ctaText = when (cartState.selectedPaymentMethod) {
                                        PaymentMethod.CASH -> "Proceed to Payments (Cash)  •  ₹$grandTotal"
                                        PaymentMethod.UPI -> "Proceed to Payments (UPI)  •  ₹$grandTotal"
                                        PaymentMethod.ONLINE -> "Proceed to Payments  •  ₹$grandTotal"
                                    }
                                    Text(
                                        text = ctaText,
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
        },
    ) { innerPadding ->
        if (cartList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Your AMC canteen tray is empty",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Add piping hot dosa, biryani, momos, pizza, or cold coffee from the canteen menu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onAddMore,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Browse Canteen Menu")
                    }
                }
            }
        } else {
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
                // 1. Cart Items
                item(key = "cart_items_card") {
                    CheckoutSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Items in Cart ($totalItemCount)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "+ Add more",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAddMore)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("cart_add_more_button"),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        cartList.forEachIndexed { index, entry ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                            CartItemRow(
                                entry = entry,
                                onIncrement = { onIncrementDish(entry.dish.id) },
                                onDecrement = {
                                    if (entry.quantity <= 1) {
                                        addedViaUpsellIds = addedViaUpsellIds - entry.dish.id
                                    }
                                    onDecrementDish(entry.dish.id)
                                },
                                onRemove = {
                                    addedViaUpsellIds = addedViaUpsellIds - entry.dish.id
                                    onRemoveDish(entry.dish.id)
                                },
                                onEditInstructions = { editingInstructionEntry = entry },
                            )
                        }
                    }
                }

                // 2. Add Cooking Instructions
                item(key = "cart_cooking_instructions_card") {
                    CheckoutSectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add Cooking Instructions",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = cartState.cookingInstructions,
                            onValueChange = onCookingInstructionsChange,
                            placeholder = {
                                Text(
                                    text = "E.g., extra chutney, less spicy, pack dips separately",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_cooking_instructions"),
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QUICK_COOKING_NOTES, key = { it }) { note ->
                                val alreadyIncluded = cartState.cookingInstructions.contains(note, ignoreCase = true)
                                Surface(
                                    color = if (alreadyIncluded) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (alreadyIncluded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            if (!alreadyIncluded) {
                                                val updated = if (cartState.cookingInstructions.isBlank()) {
                                                    note
                                                } else {
                                                    "${cartState.cookingInstructions.trim()}, $note"
                                                }
                                                onCookingInstructionsChange(updated)
                                            }
                                        },
                                ) {
                                    Text(
                                        text = "+ $note",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (alreadyIncluded) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Complete Your Meal Recommendations
                if (recommendedAddons.isNotEmpty()) {
                    item(key = "cart_complete_your_meal") {
                        CompleteYourMealSection(
                            recommendations = recommendedAddons,
                            pairingSummary = pairingSummary,
                            cartEntries = cartState.entries,
                            onAddAddon = { addonId ->
                                addedViaUpsellIds = addedViaUpsellIds + addonId
                                onIncrementDish(addonId)
                            },
                            onDecrementAddon = { addonId ->
                                val currentQty = cartState.entries[addonId] ?: 0
                                if (currentQty <= 1) {
                                    addedViaUpsellIds = addedViaUpsellIds - addonId
                                }
                                onDecrementDish(addonId)
                            },
                        )
                    }
                }

                // 4. Apply Coupon Card
                item(key = "cart_coupon_card") {
                    CheckoutSectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalOffer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Apply Coupon",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = cartState.couponInput,
                                onValueChange = onCouponInputChange,
                                placeholder = {
                                    Text("CAMPUS50", style = MaterialTheme.typography.bodyMedium)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coupon_code_input"),
                            )
                            Button(
                                onClick = { onApplyCoupon(null) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonPrimary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("apply_coupon_button"),
                            ) {
                                Text("Apply", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (cartState.couponFeedback != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = cartState.couponFeedback,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (cartState.couponError) MaterialTheme.colorScheme.primary else VegGreen,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(CanteenCatalog.coupons, key = { it.code }) { coupon ->
                                val applied = cartState.appliedCouponCode == coupon.code
                                Surface(
                                    color = if (applied) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (applied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .clickable { onApplyCoupon(coupon.code) }
                                        .testTag("coupon_chip_${coupon.code.lowercase()}"),
                                ) {
                                    Text(
                                        text = coupon.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (applied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Select Pickup Time Card
                item(key = "cart_pickup_time_card") {
                    CheckoutSectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Select Pickup Time",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        CanteenCatalog.pickupSlots.chunked(2).forEach { rowSlots ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowSlots.forEach { slot ->
                                    val selected = slot == cartState.selectedPickupSlot
                                    Surface(
                                        color = if (selected) CrimsonPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clickable { onPickupSlotSelected(slot) }
                                            .testTag("pickup_slot_${slot.take(4).lowercase()}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = slot,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Select Payment Method Card
                item(key = "cart_payment_card") {
                    CheckoutSectionCard {
                        Text(
                            text = "Select Payment Method",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaymentMethod.entries.forEach { method ->
                                val selected = method == cartState.selectedPaymentMethod
                                val icon = when (method) {
                                    PaymentMethod.CASH -> Icons.Rounded.Payments
                                    PaymentMethod.UPI -> Icons.Rounded.PhoneAndroid
                                    PaymentMethod.ONLINE -> Icons.Rounded.CreditCard
                                }
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPaymentMethodSelected(method) }
                                        .testTag("payment_method_${method.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = method.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = method.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        RadioButton(
                                            selected = selected,
                                            onClick = { onPaymentMethodSelected(method) },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = MaterialTheme.colorScheme.primary,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Bill Details Card
                item(key = "cart_bill_details") {
                    CheckoutSectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bill Details",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        BillRow(
                            label = "Food Item Subtotal",
                            value = "₹$foodSubtotal",
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        BillRow(
                            label = if (addonItemCount > 0) "Add-on Subtotal ($addonItemCount)" else "Add-on Subtotal",
                            value = "₹$addonSubtotal",
                        )
                        if (itemDiscountSavings > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            BillRow(
                                label = "Student Menu Discounts (applied)",
                                value = "Saved ₹$itemDiscountSavings",
                                highlightGreen = true,
                            )
                        }
                        if (couponDiscount > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            BillRow(
                                label = "Coupon Discount (${cartState.appliedCouponCode})",
                                value = "-₹$couponDiscount",
                                highlightGreen = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        BillRow(
                            label = "Canteen Packaging",
                            value = "FREE",
                            highlightGreen = true,
                        )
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
                                text = "Final Payable",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "₹$grandTotal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("bill_final_payable"),
                            )
                        }

                        if (totalSavings > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = VegGreen.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, VegGreen.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Savings,
                                        contentDescription = null,
                                        tint = VegGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "You're saving ₹$totalSavings on this AMC Canteen order!",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = VegGreen,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    editingInstructionEntry?.let { entry ->
        FoodCustomizationDialog(
            dish = entry.dish,
            initialInstructions = entry.specialInstructions,
            isEditingExisting = true,
            onDismiss = { editingInstructionEntry = null },
            onConfirm = { updated ->
                onUpdateItemInstructions(entry.dish.id, updated)
                editingInstructionEntry = null
            },
        )
    }
}

@Composable
private fun CheckoutSectionCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun CartItemRow(
    entry: CartEntry,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    onEditInstructions: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Food Image Thumbnail
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                DishArtwork(
                    imageKey = entry.dish.imageKey,
                    imageUrl = entry.dish.imageUrl,
                    contentDescription = entry.dish.name,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    DietaryBadge(veg = entry.dish.veg)
                    Text(
                        text = entry.dish.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (entry.dish.isAddon) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(5.dp),
                        ) {
                            Text(
                                text = "ADD-ON",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = "₹${entry.dish.price} each  •  ₹${entry.lineTotal}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onDecrement)
                            .testTag("cart_dec_${entry.dish.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease quantity",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = entry.quantity.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 5.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onIncrement)
                            .testTag("cart_inc_${entry.dish.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase quantity",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("cart_remove_${entry.dish.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove item",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Per-item Special Instructions preview & edit trigger
        if (entry.specialInstructions.isNotBlank()) {
            Surface(
                color = AmberBadge.copy(alpha = 0.13f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AmberBadge.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onEditInstructions)
                    .testTag("cart_item_instructions_${entry.dish.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = AmberBadge,
                        modifier = Modifier.size(16.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Special Instructions",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = AmberBadge,
                        )
                        Text(
                            text = entry.specialInstructions,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("cart_edit_inst_${entry.dish.id}"),
                    ) {
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditInstructions)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("cart_add_inst_${entry.dish.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "+ Add special instructions (e.g., No onion, less spicy)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun BillRow(
    label: String,
    value: String,
    highlightGreen: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlightGreen) VegGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlightGreen) VegGreen else MaterialTheme.colorScheme.onSurface,
        )
    }
}
