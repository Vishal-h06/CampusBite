package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AdminAuthManager
import com.example.auth.AdminAuthResult
import com.example.auth.AdminPasswordChangeResult
import com.example.auth.StudentAuthManager
import com.example.auth.StudentAuthSession
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutFromCampusBite
import com.example.data.CampusBiteRepository
import com.example.data.CanteenCatalog
import com.example.data.CanteenDataRepository
import com.example.data.DishItem
import com.example.data.StudentProfile
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.local.CampusBiteDatabase
import com.example.data.local.CollegeLogoStore
import com.example.data.local.LocalProfilePhotoStore
import com.example.data.local.LocalRoomCampusBiteRepository
import com.example.data.local.SoundPreferencesStore
import com.example.ui.CampusBiteViewModel
import com.example.ui.components.CampusBiteTopHeader
import com.example.ui.components.CampusSelectorDialog
import com.example.ui.components.FloatingCartBar
import com.example.ui.components.FoodCustomizationDialog
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.ToastType
import com.example.ui.components.TopRightToastHost
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AdminTab
import com.example.ui.screens.AuthFlowScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OrdersTrackingScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CampusBiteTheme
import com.example.ui.theme.CrimsonPrimary
import com.example.util.CanteenSoundPlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class CampusTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("Menu", Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu),
    ORDERS("Orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    FAVOURITES("Favourites", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val studentAuthManager = remember(context) { StudentAuthManager(context) }

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var localSession by remember { mutableStateOf(studentAuthManager.getRememberedSession()) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var googleErrorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val activeFirebaseUser = firebaseUser
    val activeLocalSession = localSession

    if (activeFirebaseUser == null && activeLocalSession == null) {
        LaunchedEffect(Unit) {
            val activity = context as? ComponentActivity ?: return@LaunchedEffect
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            )
        }
        CampusBiteTheme(darkTheme = true) {
            AuthFlowScreen(
                initialEmail = studentAuthManager.getLastUsedEmail(),
                isGoogleLoading = isGoogleLoading,
                googleErrorMessage = googleErrorMessage,
                onClearGoogleError = {
                    isGoogleLoading = false
                    googleErrorMessage = null
                },
                onGoogleSignInClick = {
                    if (isGoogleLoading) return@AuthFlowScreen
                    isGoogleLoading = true
                    googleErrorMessage = null
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isGoogleLoading = false
                            googleErrorMessage = null
                            firebaseUser = Firebase.auth.currentUser
                        },
                        onAuthError = { msg ->
                            isGoogleLoading = false
                            googleErrorMessage = msg
                        },
                        onAuthCancelled = {
                            isGoogleLoading = false
                        },
                        scope = scope,
                    )
                },
                onEmailLogin = { email, password, rememberMe ->
                    studentAuthManager.login(email, password, rememberMe)
                },
                onEmailSignUp = { fullName, email, password, confirmPassword ->
                    studentAuthManager.register(fullName, email, password, confirmPassword)
                },
                onResetPassword = { email, newPassword, confirmPassword ->
                    val localErr = studentAuthManager.resetPassword(email, newPassword, confirmPassword)
                    if (localErr == null) {
                        runCatching { Firebase.auth.sendPasswordResetEmail(email.trim()) }
                    }
                    localErr
                },
                onAuthAuthenticated = { session ->
                    localSession = session
                },
            )
        }
        return
    }

    val isCloudSignedIn = activeFirebaseUser != null
    val sessionKey = if (activeFirebaseUser != null) {
        "cloud_${activeFirebaseUser.uid}"
    } else {
        "local_${activeLocalSession!!.uid}"
    }
    val resolvedUid = activeFirebaseUser?.uid ?: activeLocalSession!!.uid
    val resolvedName = activeFirebaseUser?.displayName?.ifBlank { null }
        ?: activeLocalSession?.fullName?.ifBlank { null }
        ?: "AMC Student"
    val resolvedEmail = activeFirebaseUser?.email ?: activeLocalSession?.email

    key(sessionKey) {
        CampusBiteMainApp(
            sessionKey = sessionKey,
            currentUserId = resolvedUid,
            isCloudSignedIn = isCloudSignedIn,
            displayName = resolvedName,
            email = resolvedEmail,
            onSignedInRefresh = { firebaseUser = Firebase.auth.currentUser },
            onSignOutSession = {
                studentAuthManager.clearSession()
                localSession = null
                if (Firebase.auth.currentUser != null) {
                    signOutFromCampusBite(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { firebaseUser = Firebase.auth.currentUser },
                    )
                } else {
                    firebaseUser = null
                }
            },
        )
    }
}

@Composable
private fun CampusBiteMainApp(
    sessionKey: String,
    currentUserId: String,
    isCloudSignedIn: Boolean,
    displayName: String,
    email: String?,
    onSignedInRefresh: () -> Unit,
    onSignOutSession: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val adminAuthManager = remember(context) { AdminAuthManager.getInstance(context) }
    val soundPreferencesStore = remember(context) { SoundPreferencesStore.getInstance(context) }
    val collegeLogoStore = remember(context) { CollegeLogoStore.getInstance(context) }
    val soundPlayer = remember(soundPreferencesStore) {
        CanteenSoundPlayer(preferencesProvider = { soundPreferencesStore.preferences.value })
    }

    val viewModel: CampusBiteViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = CampusBiteDatabase.getInstance(app).campusBiteDao()
                // Single persistent local Room database source of truth (zero Firebase dependency)
                val repository: CanteenDataRepository = LocalRoomCampusBiteRepository(dao)
                CampusBiteViewModel(
                    repository = repository,
                    profilePhotoStore = LocalProfilePhotoStore.getInstance(app),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    soundNotifier = soundPlayer,
                )
            }
        },
    )

    val menuDishes by viewModel.menuDishes.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val trackedOrderId by viewModel.trackedOrderId.collectAsStateWithLifecycle()
    val activePaymentOrderId by viewModel.activePaymentOrderId.collectAsStateWithLifecycle()
    val toastNotifications by viewModel.toastNotifications.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val soundPreferences by soundPreferencesStore.preferences.collectAsStateWithLifecycle()
    val collegeLogoUri by collegeLogoStore.logoPath.collectAsStateWithLifecycle()

    var adminSession by remember { mutableStateOf(adminAuthManager.getActiveSession()) }
    var currentTab by rememberSaveable { mutableStateOf(CampusTab.HOME) }
    var showCartScreen by rememberSaveable { mutableStateOf(false) }
    var showAdminDashboard by rememberSaveable { mutableStateOf(false) }
    var adminInitialTab by rememberSaveable { mutableStateOf(AdminTab.ORDERS) }
    var customizingDish by remember { mutableStateOf<DishItem?>(null) }
    var showCampusDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data ?: StudentProfile(
        id = currentUserId,
        userId = currentUserId,
        displayName = displayName.ifBlank { "AMC Student" },
        email = email.orEmpty(),
        campusName = CanteenCatalog.DEFAULT_CAMPUS,
    )

    val useDarkTheme = when (profile.resolvedThemeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(useDarkTheme) {
        val activity = context as? ComponentActivity ?: return@LaunchedEffect
        if (useDarkTheme) {
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            )
        } else {
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            )
        }
    }

    CampusBiteTheme(darkTheme = useDarkTheme) {
        val ordersList = (ordersState as? UiState.Success)?.data ?: emptyList()
        val activeOrders = remember(ordersList) { ordersList.filter { it.orderStatus.isActive() } }
        val studentInitial = remember(profile.displayName) {
            profile.displayName.trim().firstOrNull()?.toString() ?: "A"
        }
        val cartTotalItems = remember(cartState.entries, menuDishes) { cartState.totalItems(menuDishes) }
        val cartGrandTotal = remember(cartState, menuDishes) { cartState.grandTotal(menuDishes) }

        val activePaymentOrder = remember(activePaymentOrderId, ordersList) {
            activePaymentOrderId?.let { id -> ordersList.firstOrNull { it.id == id } }
        }

        BackHandler(
            enabled = !showCartScreen && !showAdminDashboard && activePaymentOrder == null && currentTab != CampusTab.HOME
        ) {
            currentTab = CampusTab.HOME
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Admin & Kitchen Dashboard Full-Screen Route (Strictly Gated Behind Admin Session)
            if (showAdminDashboard) {
                val activeVerifiedSession = adminSession?.takeIf { adminAuthManager.isSessionValid(it) }
                if (activeVerifiedSession == null) {
                    AdminLoginScreen(
                        onAuthenticate = { username, password ->
                            val authResult = adminAuthManager.login(username, password)
                            if (authResult is AdminAuthResult.Error) {
                                viewModel.showMessage(authResult.message, ToastType.ERROR)
                            }
                            authResult
                        },
                        onAuthenticated = { session ->
                            adminSession = session
                            viewModel.showMessage(
                                "Signed in as Canteen Admin (${session.username})",
                                ToastType.SUCCESS,
                            )
                        },
                        onBack = { showAdminDashboard = false },
                    )
                } else {
                    AdminDashboardScreen(
                        menuDishes = menuDishes,
                        orders = ordersList,
                        adminUsername = activeVerifiedSession.username,
                        collegeLogoUri = collegeLogoUri,
                        onUpdateCollegeLogo = collegeLogoStore::saveLogoPath,
                        onResetCollegeLogo = collegeLogoStore::clearLogoPath,
                        soundPreferences = soundPreferences,
                        onToggleSoundEnabled = soundPreferencesStore::setSoundEnabled,
                        onChangeSoundVolume = soundPreferencesStore::setSoundVolume,
                        onTestSound = viewModel::playTestNotificationSound,
                        onChangeAdminPassword = { current, newPass, confirmPass ->
                            when (
                                val res = adminAuthManager.changePassword(
                                    activeSession = adminSession,
                                    currentPassword = current,
                                    newPassword = newPass,
                                    confirmPassword = confirmPass,
                                )
                            ) {
                                is AdminPasswordChangeResult.Success -> {
                                    adminSession = res.updatedSession
                                    null
                                }
                                is AdminPasswordChangeResult.Error -> res.message
                            }
                        },
                        onAdminLogout = {
                            adminAuthManager.logout()
                            adminSession = null
                            showAdminDashboard = false
                            viewModel.showMessage("Signed out of AMC Canteen Admin", ToastType.INFO)
                        },
                        onShowMessage = viewModel::showMessage,
                        onUpsertDish = viewModel::adminUpsertDish,
                        onToggleAvailability = viewModel::adminToggleAvailability,
                        onDeleteDish = viewModel::adminDeleteDish,
                        onAdvanceOrderStage = viewModel::simulateNextStage,
                        onCancelOrder = viewModel::cancelOrder,
                        onConfirmPayment = viewModel::updateOrderPaymentStatus,
                        onAdvanceRefundStatus = viewModel::advanceOrderRefundStatus,
                        onBack = { showAdminDashboard = false },
                        initialTab = adminInitialTab,
                    )
                }
            } else if (activePaymentOrder != null) {
                // 2. Payments & Order Confirmation Full-Screen Route
                PaymentScreen(
                    order = activePaymentOrder,
                    onUpdatePaymentStatus = viewModel::updateOrderPaymentStatus,
                    onCancelOrder = viewModel::cancelOrder,
                    onShowToast = viewModel::showMessage,
                    onProceedToTracking = {
                        viewModel.selectTrackedOrder(activePaymentOrder.id)
                        viewModel.dismissPaymentScreen()
                        currentTab = CampusTab.ORDERS
                    },
                    onBack = {
                        viewModel.selectTrackedOrder(activePaymentOrder.id)
                        viewModel.dismissPaymentScreen()
                        currentTab = CampusTab.ORDERS
                    },
                )
            } else if (showCartScreen) {
                // 3. Cart & Checkout Full-Screen Route
                CartCheckoutScreen(
                    campusName = profile.campusName.ifBlank { CanteenCatalog.DEFAULT_CAMPUS },
                    menuDishes = menuDishes,
                    cartState = cartState,
                    onBack = { showCartScreen = false },
                    onAddMore = {
                        showCartScreen = false
                        currentTab = CampusTab.EXPLORE
                    },
                    onIncrementDish = viewModel::incrementDish,
                    onDecrementDish = viewModel::decrementDish,
                    onRemoveDish = viewModel::removeDishFromCart,
                    onUpdateItemInstructions = viewModel::updateItemInstructions,
                    onCookingInstructionsChange = viewModel::updateCookingInstructions,
                    onCouponInputChange = viewModel::updateCouponInput,
                    onApplyCoupon = viewModel::applyCoupon,
                    onPickupSlotSelected = viewModel::selectPickupSlot,
                    onPaymentMethodSelected = viewModel::selectPaymentMethod,
                    onPlaceOrder = {
                        viewModel.placeOrder {
                            showCartScreen = false
                        }
                    },
                )
            } else {

        // Open Special Instructions dialog when first adding a main food item to the cart
                val handleAddOrIncrementDish: (String) -> Unit = { dishId ->
                    val currentQty = cartState.entries[dishId] ?: 0
                    val dish = CanteenCatalog.findDishById(dishId, menuDishes)
                    if (currentQty == 0 && dish != null && dish.available && !dish.isAddon) {
                        customizingDish = dish
                    } else {
                        viewModel.incrementDish(dishId)
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    val useNavRail = maxWidth >= 600.dp

                    val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
                        Box(modifier = contentModifier.fillMaxSize()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (currentTab != CampusTab.ORDERS) {
                                    CampusBiteTopHeader(
                                        campusName = profile.campusName.ifBlank { CanteenCatalog.DEFAULT_CAMPUS },
                                        studentInitial = studentInitial,
                                        profilePhotoUri = profile.profilePhotoUri,
                                        cartItemCount = cartTotalItems,
                                        activeOrderCount = activeOrders.size,
                                        onCampusClick = { showCampusDialog = true },
                                        onCartClick = { showCartScreen = true },
                                        onNotificationsClick = { showNotificationsDialog = true },
                                        onProfileClick = { currentTab = CampusTab.PROFILE },
                                        collegeLogoUri = collegeLogoUri,
                                    )
                                }

                                val homeDishes = remember(filterState, menuDishes) {
                                    viewModel.filteredHomeDishes(menuDishes)
                                }
                                val filteredMenu = remember(filterState, menuDishes) {
                                    viewModel.filteredMenuDishes(menuDishes)
                                }
                                val favouriteDishes = remember(profile.favouriteDishIds, menuDishes) {
                                    menuDishes.filter { it.id in profile.favouriteDishIds }
                                }

                                when (currentTab) {
                                    CampusTab.HOME -> HomeScreen(
                                        studentName = profile.displayName,
                                        studentInitial = studentInitial,
                                        studentPhotoUri = profile.profilePhotoUri,
                                        latestOrder = ordersList.firstOrNull(),
                                        onTrackOrder = { orderId ->
                                            viewModel.selectTrackedOrder(orderId)
                                            currentTab = CampusTab.ORDERS
                                        },
                                        onOpenProfile = { currentTab = CampusTab.PROFILE },
                                        allDishes = menuDishes,
                                        dishes = homeDishes,
                                        searchQuery = filterState.searchQuery,
                                        recentSearches = recentSearches,
                                        activeQuickFilter = filterState.homeQuickFilter,
                                        cartEntries = cartState.entries,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSubmitSearch = viewModel::submitSearchQuery,
                                        onClearRecentSearches = viewModel::clearRecentSearches,
                                        onQuickFilterSelected = viewModel::selectHomeQuickFilter,
                                        onCategoryClick = { category ->
                                            viewModel.selectCategory(category)
                                            currentTab = CampusTab.EXPLORE
                                        },
                                        onSectionViewAll = { category, sort ->
                                            viewModel.selectCategory(category)
                                            viewModel.selectSort(sort)
                                            currentTab = CampusTab.EXPLORE
                                        },
                                        onPromoOrderNow = { coupon ->
                                            viewModel.updateCouponInput(coupon.code)
                                            currentTab = CampusTab.EXPLORE
                                            viewModel.showMessage("Add items worth ₹${coupon.minOrderAmount}+ to apply ${coupon.code}")
                                        },
                                        onSeeAllMenu = {
                                            viewModel.selectCategory(com.example.data.DishCategory.ALL)
                                            currentTab = CampusTab.EXPLORE
                                        },
                                        onIncrementDish = handleAddOrIncrementDish,
                                        onDecrementDish = viewModel::decrementDish,
                                        hasCartItems = cartTotalItems > 0,
                                    )

                                    CampusTab.EXPLORE -> MenuScreen(
                                        dishes = filteredMenu,
                                        searchQuery = filterState.searchQuery,
                                        selectedCategory = filterState.selectedCategory,
                                        selectedDietary = filterState.selectedDietary,
                                        selectedSort = filterState.selectedSort,
                                        cartEntries = cartState.entries,
                                        favouriteDishIds = profile.favouriteDishIds,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onCategorySelected = viewModel::selectCategory,
                                        onDietarySelected = viewModel::selectDietary,
                                        onSortSelected = viewModel::selectSort,
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onIncrementDish = handleAddOrIncrementDish,
                                        onDecrementDish = viewModel::decrementDish,
                                        hasCartItems = cartTotalItems > 0,
                                    )

                                    CampusTab.ORDERS -> OrdersTrackingScreen(
                                        campusName = profile.campusName.ifBlank { CanteenCatalog.DEFAULT_CAMPUS },
                                        ordersState = ordersState,
                                        trackedOrderId = trackedOrderId,
                                        onSelectOrder = viewModel::selectTrackedOrder,
                                        onOpenPayment = viewModel::openPaymentForOrder,
                                        onSimulateNextStage = viewModel::simulateNextStage,
                                        onCancelOrder = viewModel::cancelOrder,
                                        onReorder = { pastOrder ->
                                            viewModel.reorderFromPastOrder(pastOrder) {
                                                showCartScreen = true
                                            }
                                        },
                                        onBrowseMenu = { currentTab = CampusTab.EXPLORE },
                                        hasCartItems = cartTotalItems > 0,
                                    )

                                    CampusTab.FAVOURITES -> FavouritesScreen(
                                        favouriteDishes = favouriteDishes,
                                        cartEntries = cartState.entries,
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onIncrementDish = handleAddOrIncrementDish,
                                        onDecrementDish = viewModel::decrementDish,
                                        onExploreMenu = { currentTab = CampusTab.EXPLORE },
                                        hasCartItems = cartTotalItems > 0,
                                    )

                                    CampusTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        orders = ordersList,
                                        isSignedIn = isCloudSignedIn,
                                        onSaveProfile = viewModel::saveStudentProfile,
                                        onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                                        onShowMessage = viewModel::showMessage,
                                        onThemeModeSelected = viewModel::updateThemeMode,
                                        onOpenCampusSelector = { showCampusDialog = true },
                                        onOpenAdminDashboard = {
                                            adminInitialTab = AdminTab.ORDERS
                                            showAdminDashboard = true
                                        },
                                        onOpenKitchenDashboard = {
                                            adminInitialTab = AdminTab.KITCHEN
                                            showAdminDashboard = true
                                        },
                                        onSignInWithGoogle = {
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    onSignedInRefresh()
                                                    viewModel.showMessage("Signed in with Google — Cloud sync enabled")
                                                },
                                                onAuthError = { msg -> viewModel.showMessage(msg) },
                                                scope = scope,
                                            )
                                        },
                                        onSignOut = onSignOutSession,
                                        hasCartItems = cartTotalItems > 0,
                                    )
                                }
                            }

                            FloatingCartBar(
                                itemCount = cartTotalItems,
                                totalAmount = cartGrandTotal,
                                onClick = { showCartScreen = true },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }

                    if (useNavRail) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .statusBarsPadding(),
                            ) {
                                CampusTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                activeOrderCount = activeOrders.size,
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                modifier = Modifier.weight(1f),
                            ) { innerPadding ->
                                mainContent(Modifier.padding(innerPadding))
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.8.dp)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
                                    )
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        CampusTab.entries.forEach { tab ->
                                            val selected = tab == currentTab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    TabIconWithBadge(
                                                        tab = tab,
                                                        selected = selected,
                                                        activeOrderCount = activeOrders.size,
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = tab.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            mainContent(Modifier.padding(innerPadding))
                        }
                    }
                }

                if (showCampusDialog) {
                    CampusSelectorDialog(
                        currentCampus = profile.campusName.ifBlank { CanteenCatalog.DEFAULT_CAMPUS },
                        onSelectCampus = viewModel::selectCampus,
                        onDismiss = { showCampusDialog = false },
                    )
                }

                if (showNotificationsDialog) {
                    NotificationsDialog(
                        activeOrders = activeOrders,
                        onTrackOrder = { orderId ->
                            viewModel.selectTrackedOrder(orderId)
                            currentTab = CampusTab.ORDERS
                        },
                        onDismiss = { showNotificationsDialog = false },
                    )
                }

                customizingDish?.let { dish ->
                    FoodCustomizationDialog(
                        dish = dish,
                        initialInstructions = cartState.itemInstructions[dish.id].orEmpty(),
                        isEditingExisting = false,
                        onDismiss = { customizingDish = null },
                        onConfirm = { instructions ->
                            viewModel.addDishWithInstructions(dish.id, instructions)
                            customizingDish = null
                        },
                    )
                }
            }

            // Global TOP-RIGHT Toast Notification Overlay visible on all screens
            TopRightToastHost(
                notifications = toastNotifications,
                onDismiss = viewModel::dismissToast,
            )
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: CampusTab,
    selected: Boolean,
    activeOrderCount: Int,
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == CampusTab.ORDERS && activeOrderCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = CrimsonPrimary) {
                    Text(activeOrderCount.coerceAtMost(9).toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
