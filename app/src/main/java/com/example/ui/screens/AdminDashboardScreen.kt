package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CanteenOrder
import com.example.data.DishCategory
import com.example.data.DishImageKey
import com.example.data.DishItem
import com.example.data.OrderStatus
import com.example.data.OrderStatusRules
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.local.SoundPreferences
import com.example.ui.components.DietaryBadge
import com.example.ui.components.DishArtwork
import com.example.ui.components.KitchenInstructionCallout
import com.example.ui.components.ToastType
import com.example.ui.theme.AmberBadge
import com.example.ui.theme.AmberBadgeDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.VegGreen
import com.example.util.DeviceCompatHelper
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AdminTab(val label: String) {
    KITCHEN("Kitchen Prep"),
    ORDERS("Orders"),
    MENU("Menu"),
    SETTINGS("Settings"),
}

@Composable
fun AdminDashboardScreen(
    menuDishes: List<DishItem>,
    orders: List<CanteenOrder>,
    adminUsername: String,
    collegeLogoUri: String = "",
    onUpdateCollegeLogo: (String) -> Unit = {},
    onResetCollegeLogo: () -> Unit = {},
    soundPreferences: SoundPreferences,
    onToggleSoundEnabled: (Boolean) -> Unit,
    onChangeSoundVolume: (Float) -> Unit,
    onTestSound: () -> Unit,
    onChangeAdminPassword: (current: String, newPass: String, confirmPass: String) -> String?,
    onAdminLogout: () -> Unit,
    onShowMessage: (String, ToastType) -> Unit,
    onUpsertDish: (DishItem) -> Unit,
    onToggleAvailability: (DishItem) -> Unit,
    onDeleteDish: (DishItem) -> Unit,
    onAdvanceOrderStage: (CanteenOrder) -> Unit,
    onCancelOrder: (CanteenOrder) -> Unit,
    onConfirmPayment: (orderId: String, status: PaymentStatus, ref: String?, msg: String?) -> Unit,
    onAdvanceRefundStatus: (CanteenOrder) -> Unit = {},
    onBack: () -> Unit,
    initialTab: AdminTab = AdminTab.ORDERS,
) {
    BackHandler(onBack = onBack)

    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var kitchenCustomizedOnly by rememberSaveable { mutableStateOf(false) }
    var menuSearch by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(DishCategory.ALL) }
    var editingDish by remember { mutableStateOf<DishItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val paidRevenue = remember(orders) {
        orders.filter { it.resolvedPaymentStatus == PaymentStatus.PAID && !it.orderStatus.isCancelled() }
            .sumOf { it.totalPaid }
    }
    val pendingRevenue = remember(orders) {
        orders.filter { it.resolvedPaymentStatus == PaymentStatus.PENDING && !it.orderStatus.isCancelled() }
            .sumOf { it.totalPaid }
    }
    val activeOrders = remember(orders) {
        orders.filter { it.orderStatus.isActive() }
    }
    val cancelledOrders = remember(orders) {
        orders.filter { it.orderStatus.isCancelled() }
    }
    val activeOrdersCount = activeOrders.size
    val customizedActiveCount = remember(activeOrders) {
        activeOrders.count { it.hasCustomInstructions }
    }
    val kitchenQueue = remember(activeOrders, kitchenCustomizedOnly) {
        if (kitchenCustomizedOnly) activeOrders.filter { it.hasCustomInstructions } else activeOrders
    }
    val availableDishesCount = remember(menuDishes) { menuDishes.count { it.available } }

    val filteredAdminMenu = remember(menuDishes, menuSearch, selectedCategory) {
        val q = menuSearch.trim().lowercase()
        menuDishes.filter { dish ->
            val matchCat = when (selectedCategory) {
                DishCategory.ALL -> true
                DishCategory.BUDGET_MEALS -> dish.price <= 99
                else -> dish.category == selectedCategory
            }
            val matchQuery = q.isEmpty() ||
                dish.name.lowercase().contains(q) ||
                dish.counterName.lowercase().contains(q) ||
                dish.category.label.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit admin dashboard",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (selectedTab) {
                                AdminTab.KITCHEN -> "AMC Kitchen Dashboard"
                                AdminTab.SETTINGS -> "Admin Settings & Security"
                                else -> "AMC Canteen Admin"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (selectedTab) {
                                AdminTab.KITCHEN ->
                                    "Live Kitchen Prep & Customizations • $customizedActiveCount Customized"
                                AdminTab.SETTINGS ->
                                    "Signed in as $adminUsername • Sound & Credential Controls"
                                else ->
                                    "AMC Engineering College • Live DB Connected"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onAdminLogout,
                        modifier = Modifier.testTag("admin_topbar_logout_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Logout from admin dashboard",
                            tint = CrimsonPrimary,
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == AdminTab.MENU) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = CrimsonPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_dish_fab"),
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add new food item")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Daily Revenue & Operations KPI Grid
            item(key = "admin_kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminKpiCard(
                            label = "Paid Revenue",
                            value = "₹$paidRevenue",
                            accentColor = VegGreen,
                            modifier = Modifier.weight(1f),
                        )
                        AdminKpiCard(
                            label = "Pending Cash/UPI",
                            value = "₹$pendingRevenue",
                            accentColor = AmberBadgeDeep,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminKpiCard(
                            label = "Active Orders",
                            value = activeOrdersCount.toString(),
                            accentColor = CrimsonPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        AdminKpiCard(
                            label = "Menu Available",
                            value = "$availableDishesCount / ${menuDishes.size}",
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Tab Switcher
            item(key = "admin_tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdminTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        Surface(
                            color = if (active) CrimsonPrimary else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = tab }
                                .testTag("admin_tab_${tab.name.lowercase()}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == AdminTab.KITCHEN) {
                item(key = "kitchen_header_controls") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (customizedActiveCount > 0) AmberBadgeDeep else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = CrimsonPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "Live Kitchen Prep Queue",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "$activeOrdersCount active • $customizedActiveCount with special instructions",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (customizedActiveCount > 0) {
                                    Surface(
                                        color = AmberBadge.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AmberBadgeDeep),
                                    ) {
                                        Text(
                                            text = "$customizedActiveCount CUSTOM",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = AmberBadge,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    color = if (!kitchenCustomizedOnly) CrimsonPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { kitchenCustomizedOnly = false }
                                        .testTag("kitchen_filter_all"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = "All Active ($activeOrdersCount)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (!kitchenCustomizedOnly) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                Surface(
                                    color = if (kitchenCustomizedOnly) AmberBadgeDeep else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { kitchenCustomizedOnly = true }
                                        .testTag("kitchen_filter_customized"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = "Customized Only ($customizedActiveCount)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (kitchenCustomizedOnly) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (kitchenQueue.isEmpty()) {
                    item(key = "kitchen_queue_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (kitchenCustomizedOnly) {
                                        "No active customized orders right now"
                                    } else {
                                        "Kitchen queue is clear!"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "New student orders with item-by-item customization notes will pop up here immediately for kitchen staff.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(kitchenQueue, key = { "kitchen_${it.id}" }) { order ->
                        KitchenOrderTicketCard(
                            order = order,
                            onAdvanceStage = { onAdvanceOrderStage(order) },
                        )
                    }
                }

                if (cancelledOrders.isNotEmpty()) {
                    item(key = "kitchen_cancelled_header") {
                        Text(
                            text = "Cancelled Orders — Do Not Prepare (${cancelledOrders.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = CrimsonPrimary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(cancelledOrders, key = { "kitchen_cancelled_${it.id}" }) { cancelledOrder ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.2.dp, CrimsonPrimary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kitchen_cancelled_card_${cancelledOrder.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${cancelledOrder.tokenNumber}  •  ${cancelledOrder.displayOrderId}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    OrderStatusBadge(status = OrderStatus.CANCELLED)
                                }
                                Text(
                                    text = OrderStatusRules.CANCELLED_MESSAGE,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CrimsonPrimary,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = cancelledOrder.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    PaymentStatusBadge(status = cancelledOrder.resolvedPaymentStatus)
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == AdminTab.ORDERS) {
                if (orders.isEmpty()) {
                    item(key = "admin_orders_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "No incoming student orders yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Orders placed from the student app appear here instantly for payment confirmation & status updates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        AdminOrderCard(
                            order = order,
                            onConfirmPayment = {
                                val ref = if (order.payment == PaymentMethod.CASH) {
                                    "CASH-CONFIRMED-${order.tokenNumber}"
                                } else {
                                    order.paymentReference.ifBlank { "ADMIN-VERIFIED-${order.displayOrderId}" }
                                }
                                onConfirmPayment(
                                    order.id,
                                    PaymentStatus.PAID,
                                    ref,
                                    "Payment confirmed for ${order.tokenNumber}!",
                                )
                            },
                            onAdvanceStage = { onAdvanceOrderStage(order) },
                            onCancelOrder = { onCancelOrder(order) },
                            onAdvanceRefund = { onAdvanceRefundStatus(order) },
                        )
                    }
                }
            } else if (selectedTab == AdminTab.MENU) {
                // Menu Search + Category Filter
                item(key = "admin_menu_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = menuSearch,
                            onValueChange = { menuSearch = it },
                            placeholder = { Text("Search AMC menu items...") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_menu_search"),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DishCategory.entries, key = { it.name }) { cat ->
                                val active = cat == selectedCategory
                                Surface(
                                    color = if (active) CrimsonPrimary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clickable { selectedCategory = cat },
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                items(filteredAdminMenu, key = { it.id }) { dish ->
                    AdminMenuDishRow(
                        dish = dish,
                        onToggleAvailable = { onToggleAvailability(dish) },
                        onEdit = { editingDish = dish },
                        onDelete = { onDeleteDish(dish) },
                    )
                }
            } else {
                item(key = "admin_settings_section") {
                    AdminSettingsSection(
                        adminUsername = adminUsername,
                        collegeLogoUri = collegeLogoUri,
                        onUpdateCollegeLogo = onUpdateCollegeLogo,
                        onResetCollegeLogo = onResetCollegeLogo,
                        soundPreferences = soundPreferences,
                        onToggleSoundEnabled = onToggleSoundEnabled,
                        onChangeSoundVolume = onChangeSoundVolume,
                        onTestSound = onTestSound,
                        onChangeAdminPassword = onChangeAdminPassword,
                        onAdminLogout = onAdminLogout,
                        onShowMessage = onShowMessage,
                    )
                }
            }
        }
    }

    if (showCreateDialog || editingDish != null) {
        AdminDishEditorDialog(
            initialDish = editingDish,
            onDismiss = {
                showCreateDialog = false
                editingDish = null
            },
            onSave = { savedDish ->
                onUpsertDish(savedDish)
                showCreateDialog = false
                editingDish = null
            },
        )
    }
}

@Composable
private fun AdminSettingsSection(
    adminUsername: String,
    collegeLogoUri: String,
    onUpdateCollegeLogo: (String) -> Unit,
    onResetCollegeLogo: () -> Unit,
    soundPreferences: SoundPreferences,
    onToggleSoundEnabled: (Boolean) -> Unit,
    onChangeSoundVolume: (Float) -> Unit,
    onTestSound: () -> Unit,
    onChangeAdminPassword: (current: String, newPass: String, confirmPass: String) -> String?,
    onAdminLogout: () -> Unit,
    onShowMessage: (String, ToastType) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedPath = PhotoStorageHelper.copyImageToInternalStorage(
                context = context,
                sourceUri = uri,
                prefix = "amc_college_logo",
            )
            if (!savedPath.isNullOrBlank()) {
                onUpdateCollegeLogo(savedPath)
                onShowMessage("Official college logo updated!", ToastType.SUCCESS)
            } else {
                onShowMessage("Failed to save selected logo image.", ToastType.ERROR)
            }
        }
    }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var inlineFeedback by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Sound Notification System Settings
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (soundPreferences.enabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = if (soundPreferences.enabled) VegGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sound Notification System",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (soundPreferences.enabled) {
                                    "Audio alerts enabled for live canteen events"
                                } else {
                                    "All notification sounds are muted"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = soundPreferences.enabled,
                        onCheckedChange = { enabled ->
                            onToggleSoundEnabled(enabled)
                            onShowMessage(
                                if (enabled) "Sound notifications turned ON" else "Sound notifications muted",
                                ToastType.INFO,
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VegGreen,
                        ),
                        modifier = Modifier.testTag("admin_sound_toggle"),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Notification Volume",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${(soundPreferences.volume * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = CrimsonPrimary,
                        )
                    }
                    Slider(
                        value = soundPreferences.volume,
                        onValueChange = onChangeSoundVolume,
                        valueRange = 0f..1f,
                        enabled = soundPreferences.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = CrimsonPrimary,
                            activeTrackColor = CrimsonPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_sound_volume_slider"),
                    )
                }

                OutlinedButton(
                    onClick = {
                        onTestSound()
                        onShowMessage("Played sample canteen alert tone", ToastType.INFO)
                    },
                    enabled = soundPreferences.enabled && soundPreferences.volume > 0.01f,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_sound_test_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Notification Sound")
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Active Sound Events (Deduplicated)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "• Payment Confirmed  • New Order Bell  • Order Accepted\n• Preparation Started  • Ready for Pickup Alert  • Order Cancelled\n• New Dish Added  • Refund Completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // College Logo Management (Fallback / Official Branding Override)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Official College Header Logo",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (collegeLogoUri.isBlank()) {
                        "Using bundled AMC Engineering College emblem in the student header."
                    } else {
                        "Using custom uploaded college logo in the student header."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_upload_college_logo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Logo", maxLines = 1)
                    }
                    if (collegeLogoUri.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onResetCollegeLogo()
                                onShowMessage("Restored official AMC College logo.", ToastType.INFO)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CrimsonPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_reset_college_logo_button"),
                        ) {
                            Text("Reset Official", color = CrimsonPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Admin Account Security & Password Change
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = CrimsonPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Admin Account Security",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Authenticated username: $adminUsername",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!inlineFeedback.isNullOrBlank()) {
                    Text(
                        text = inlineFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CrimsonPrimary,
                    )
                }

                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        inlineFeedback = null
                    },
                    label = { Text("Current Password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showCurrent = !showCurrent },
                            modifier = Modifier.testTag("admin_change_current_pw_toggle"),
                        ) {
                            Icon(
                                imageVector = if (showCurrent) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showCurrent) "Hide password" else "Show password",
                            )
                        }
                    },
                    visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_current_password_input"),
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        inlineFeedback = null
                    },
                    label = { Text("New Password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showNew = !showNew },
                            modifier = Modifier.testTag("admin_change_new_pw_toggle"),
                        ) {
                            Icon(
                                imageVector = if (showNew) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showNew) "Hide password" else "Show password",
                            )
                        }
                    },
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_password_input"),
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        inlineFeedback = null
                    },
                    label = { Text("Confirm New Password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showConfirm = !showConfirm },
                            modifier = Modifier.testTag("admin_change_confirm_pw_toggle"),
                        ) {
                            Icon(
                                imageVector = if (showConfirm) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showConfirm) "Hide password" else "Show password",
                            )
                        }
                    },
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_confirm_password_input"),
                )

                Button(
                    onClick = {
                        val error = onChangeAdminPassword(currentPassword, newPassword, confirmPassword)
                        if (error == null) {
                            currentPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                            inlineFeedback = null
                            onShowMessage("Admin password updated securely!", ToastType.SUCCESS)
                        } else {
                            inlineFeedback = error
                            onShowMessage(error, ToastType.ERROR)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_update_password_button"),
                ) {
                    Text("Update Admin Password")
                }

                OutlinedButton(
                    onClick = onAdminLogout,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CrimsonPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_settings_logout_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logout from Admin Dashboard")
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor,
            )
        }
    }
}

@Composable
private fun KitchenOrderTicketCard(
    order: CanteenOrder,
    onAdvanceStage: () -> Unit,
) {
    val hasCustom = order.hasCustomInstructions
    val nextActionLabel = when (order.orderStatus) {
        OrderStatus.RECEIVED -> "Accept & Send to Kitchen"
        OrderStatus.ACCEPTED -> "Start Preparing"
        OrderStatus.PREPARING -> "Mark Ready for Pickup"
        OrderStatus.READY -> "Mark Collected"
        else -> null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kitchen_ticket_${order.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (hasCustom) 2.dp else 1.dp,
            color = if (hasCustom) AmberBadgeDeep else MaterialTheme.colorScheme.outline,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hasCustom) 4.dp else 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Token & Customization Alert Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = order.tokenNumber,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = CrimsonPrimary,
                        )
                        Surface(
                            color = when (order.orderStatus) {
                                OrderStatus.READY -> VegGreen.copy(alpha = 0.16f)
                                OrderStatus.PREPARING -> CrimsonPrimary.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = order.orderStatus.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when (order.orderStatus) {
                                    OrderStatus.READY -> VegGreen
                                    OrderStatus.PREPARING -> CrimsonPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "${order.counterName} • Slot: ${order.pickupSlot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (hasCustom) {
                    Surface(
                        color = AmberBadge.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, AmberBadgeDeep),
                        modifier = Modifier.testTag("kitchen_custom_badge_${order.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Customized order",
                                tint = AmberBadge,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "CUSTOMIZED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = AmberBadge,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

            // Item-by-item prep checklist with unmistakable special instruction callouts
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                order.items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DietaryBadge(veg = item.veg)
                            Surface(
                                color = CrimsonPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "${item.quantity}×",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CrimsonPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (item.specialInstructions.isNotBlank()) {
                            KitchenInstructionCallout(
                                instructions = item.specialInstructions,
                                label = "PREP NOTE FOR ${item.name.uppercase()}",
                                highPriority = true,
                                modifier = Modifier.testTag("kitchen_item_note_${order.id}_${item.dishId}"),
                            )
                        }
                    }
                }
            }

            if (order.cookingInstructions.isNotBlank()) {
                KitchenInstructionCallout(
                    instructions = order.cookingInstructions,
                    label = "OVERALL ORDER COOKING NOTE",
                    highPriority = true,
                )
            }

            if (nextActionLabel != null) {
                Button(
                    onClick = onAdvanceStage,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (order.orderStatus == OrderStatus.PREPARING) VegGreen else CrimsonPrimary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("kitchen_advance_${order.id}"),
                ) {
                    Text(
                        text = nextActionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: CanteenOrder,
    onConfirmPayment: () -> Unit,
    onAdvanceStage: () -> Unit,
    onCancelOrder: () -> Unit,
    onAdvanceRefund: () -> Unit,
) {
    val hasCustom = order.hasCustomInstructions
    val isCancelled = order.orderStatus.isCancelled()
    val nextRefund = OrderStatusRules.nextRefundStatus(order)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_card_${order.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isCancelled || hasCustom) 1.5.dp else 1.dp,
            color = when {
                isCancelled -> CrimsonPrimary.copy(alpha = 0.65f)
                hasCustom -> AmberBadgeDeep
                else -> MaterialTheme.colorScheme.outline
            },
        ),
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${order.tokenNumber}  •  ${order.displayOrderId}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (hasCustom) {
                            Surface(
                                color = AmberBadge.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, AmberBadgeDeep),
                            ) {
                                Text(
                                    text = "CUSTOMIZED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = AmberBadge,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "${order.payment.paidLabel} • ${order.counterName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OrderStatusBadge(status = order.orderStatus)
            }

            // Separate Payment Status row (never conflated with Order Status)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Payment Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PaymentStatusBadge(status = order.resolvedPaymentStatus)
            }

            if (isCancelled) {
                Surface(
                    color = CrimsonPrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = OrderStatusRules.CANCELLED_MESSAGE,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CrimsonPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            // Itemized list with prominent per-item Special Instructions
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                order.items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                DietaryBadge(veg = item.veg)
                                Text(
                                    text = "${item.quantity}× ${item.name}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = "₹${item.unitPrice * item.quantity}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.specialInstructions.isNotBlank()) {
                            KitchenInstructionCallout(
                                instructions = item.specialInstructions,
                                label = "CUSTOMER CUSTOMIZATION",
                                highPriority = true,
                                modifier = Modifier.testTag("admin_item_note_${order.id}_${item.dishId}"),
                            )
                        }
                    }
                }
            }

            if (order.cookingInstructions.isNotBlank()) {
                KitchenInstructionCallout(
                    instructions = order.cookingInstructions,
                    label = "ORDER COOKING NOTE",
                    highPriority = false,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Total: ₹${order.totalPaid}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Slot: ${order.pickupSlot}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isCancelled) {
                if (nextRefund != null) {
                    Button(
                        onClick = onAdvanceRefund,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (nextRefund == PaymentStatus.REFUNDED) VegGreen else AmberBadgeDeep,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("admin_refund_${order.id}"),
                    ) {
                        Text(
                            text = if (nextRefund == PaymentStatus.REFUND_PROCESSING) {
                                "Initiate Refund (₹${order.totalPaid})"
                            } else {
                                "Mark Refund Completed (Refunded)"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (order.resolvedPaymentStatus != PaymentStatus.PAID) {
                        Button(
                            onClick = onConfirmPayment,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VegGreen, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("admin_confirm_pay_${order.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (order.payment == PaymentMethod.CASH) "Confirm Cash" else "Verify Pay",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    if (order.orderStatus.nextStage() != null) {
                        OutlinedButton(
                            onClick = onAdvanceStage,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("admin_advance_${order.id}"),
                        ) {
                            Text(
                                text = "Next: ${order.orderStatus.nextStage()?.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (order.orderStatus.canBeCancelled()) {
                        TextButton(
                            onClick = onCancelOrder,
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("admin_cancel_${order.id}"),
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelSmall, color = CrimsonPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMenuDishRow(
    dish: DishItem,
    onToggleAvailable: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                DishArtwork(
                    imageKey = dish.imageKey,
                    imageUrl = dish.imageUrl,
                    contentDescription = dish.name,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DietaryBadge(veg = dish.veg)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${dish.category.label} • ₹${dish.price} • ${dish.prepMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = dish.available,
                onCheckedChange = { onToggleAvailable() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VegGreen),
                modifier = Modifier.testTag("admin_avail_${dish.id}"),
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(36.dp).testTag("admin_edit_${dish.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit dish",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp).testTag("admin_delete_${dish.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete dish",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun AdminDishEditorDialog(
    initialDish: DishItem?,
    onDismiss: () -> Unit,
    onSave: (DishItem) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialDish?.name.orEmpty()) }
    var counterName by remember { mutableStateOf(initialDish?.counterName ?: "AMC Main Counter") }
    var description by remember { mutableStateOf(initialDish?.description.orEmpty()) }
    var priceText by remember { mutableStateOf((initialDish?.price ?: 89).toString()) }
    var originalPriceText by remember { mutableStateOf((initialDish?.originalPrice ?: 110).toString()) }
    var prepMinutesText by remember { mutableStateOf((initialDish?.prepMinutes ?: 10).toString()) }
    var category by remember { mutableStateOf(initialDish?.category ?: DishCategory.SNACKS) }
    var veg by remember { mutableStateOf(initialDish?.veg ?: true) }
    var available by remember { mutableStateOf(initialDish?.available ?: true) }
    var imageUrl by remember { mutableStateOf(initialDish?.imageUrl.orEmpty()) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val handlePickedDishPhoto: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                val saved = PhotoStorageHelper.copyImageToInternalStorage(
                    context = context,
                    sourceUri = uri,
                    prefix = "dish",
                )
                if (saved != null) imageUrl = saved
            }
        }
    }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handlePickedDishPhoto,
    )
    val legacyImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handlePickedDishPhoto,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialDish == null) "Add AMC Menu Item" else "Edit Menu Item",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Live Image Preview + Upload Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    ) {
                        DishArtwork(
                            imageKey = DishImageKey.defaultForCategory(category),
                            imageUrl = imageUrl,
                            contentDescription = name.ifBlank { "Dish preview" },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            DeviceCompatHelper.launchImagePickerWithFallback(
                                photoPickerLauncher = imagePicker,
                                legacyPickerLauncher = legacyImagePicker,
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Dish Photo")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Dish Name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = counterName,
                    onValueChange = { counterName = it.take(60) },
                    label = { Text("AMC Counter Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(180) },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Price (₹)*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = originalPriceText,
                        onValueChange = { originalPriceText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("MRP (₹)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = prepMinutesText,
                        onValueChange = { prepMinutesText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Mins") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }

                // Category Picker
                Box {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoryExpanded = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Category: ${category.label}", style = MaterialTheme.typography.bodyMedium)
                            Icon(imageVector = Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                    ) {
                        DishCategory.editableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.take(500) },
                    label = { Text("Image URL or Uploaded File Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Pure Veg", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = veg, onCheckedChange = { veg = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Available", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = available, onCheckedChange = { available = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) return@Button
                    val parsedPrice = (priceText.toIntOrNull() ?: 80).coerceAtLeast(5)
                    val parsedMrp = (originalPriceText.toIntOrNull() ?: parsedPrice).coerceAtLeast(parsedPrice)
                    val parsedMins = (prepMinutesText.toIntOrNull() ?: 10).coerceIn(1, 60)
                    val dish = DishItem(
                        id = initialDish?.id ?: "amc_custom_${System.currentTimeMillis()}",
                        name = trimmedName,
                        counterName = counterName.trim().ifBlank { "AMC Main Counter" },
                        description = description.trim().ifBlank { "Freshly prepared at AMC Engineering College Canteen." },
                        price = parsedPrice,
                        originalPrice = parsedMrp,
                        prepMinutes = parsedMins,
                        rating = initialDish?.rating ?: 4.7,
                        veg = veg,
                        category = category,
                        badgeText = initialDish?.badgeText ?: if (parsedPrice <= 99) "UNDER ₹99" else "AMC SPECIAL",
                        imageUrl = imageUrl.trim(),
                        imageKey = DishImageKey.defaultForCategory(category),
                        specialOffer = initialDish?.specialOffer ?: (parsedMrp > parsedPrice),
                        available = available,
                    )
                    onSave(dish)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
            ) {
                Text("Save Dish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
