package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CanteenOrder
import com.example.data.DishCategory
import com.example.data.DishImageKey
import com.example.data.DishItem
import com.example.data.HomeQuickFilter
import com.example.data.OrderStatusRules
import com.example.data.PromoCoupon
import com.example.data.SortOption
import com.example.ui.components.DishArtwork
import com.example.ui.components.FoodGridProductCard
import com.example.ui.components.HomeSearchSection
import com.example.ui.components.PromoBannerCarousel
import com.example.ui.components.StudentAvatarCircle
import com.example.ui.theme.AmberBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.VegGreen

private data class HomeFeedSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String? = null,
    val icon: ImageVector? = null,
    val dishes: List<DishItem>,
    val targetCategory: DishCategory = DishCategory.ALL,
    val targetSort: SortOption = SortOption.POPULAR,
)

@Composable
fun HomeScreen(
    studentName: String,
    studentInitial: String,
    studentPhotoUri: String,
    latestOrder: CanteenOrder? = null,
    onTrackOrder: (String) -> Unit = {},
    onOpenProfile: () -> Unit,
    allDishes: List<DishItem>,
    dishes: List<DishItem>,
    searchQuery: String,
    recentSearches: List<String>,
    activeQuickFilter: HomeQuickFilter,
    cartEntries: Map<String, Int>,
    onSearchChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onQuickFilterSelected: (HomeQuickFilter) -> Unit,
    onCategoryClick: (DishCategory) -> Unit,
    onSectionViewAll: (DishCategory, SortOption) -> Unit,
    onPromoOrderNow: (PromoCoupon) -> Unit,
    onSeeAllMenu: () -> Unit,
    onIncrementDish: (String) -> Unit,
    onDecrementDish: (String) -> Unit,
    hasCartItems: Boolean,
    modifier: Modifier = Modifier,
) {
    // Ordered circular categories matching all requested categories
    val orderedCategories = remember {
        listOf(
            DishCategory.ALL,
            DishCategory.PIZZA,
            DishCategory.BURGERS,
            DishCategory.BIRYANI,
            DishCategory.SOUTH_INDIAN,
            DishCategory.NORTH_INDIAN,
            DishCategory.CHINESE,
            DishCategory.MOMOS,
            DishCategory.SANDWICHES,
            DishCategory.ROLLS_WRAPS,
            DishCategory.PASTA,
            DishCategory.MAGGI,
            DishCategory.SNACKS,
            DishCategory.FRIES,
            DishCategory.TEA_COFFEE,
            DishCategory.JUICES,
            DishCategory.MILKSHAKES,
            DishCategory.DESSERTS,
            DishCategory.ICE_CREAM,
            DishCategory.CAKES,
            DishCategory.HEALTHY_FOOD,
            DishCategory.BUDGET_MEALS,
        )
    }

    val categoryThumbnailMap = remember(allDishes) {
        orderedCategories.associateWith { category ->
            val dish = when (category) {
                DishCategory.BUDGET_MEALS -> allDishes.firstOrNull { it.price <= 99 }
                else -> allDishes.firstOrNull { it.category == category }
            }
            dish?.imageUrl.orEmpty()
        }
    }

    // Build all 8 curated Home sections using strictly non-repeating main dishes across the Home screen!
    val homeSections = remember(dishes) {
        val mainDishes = dishes.filterNot { it.isAddon }
        val usedIds = mutableSetOf<String>()

        fun pickUnique(candidates: List<DishItem>, limit: Int = 4): List<DishItem> {
            val fresh = candidates.filter { it.id !in usedIds }.take(limit)
            val result = if (fresh.size >= 2) fresh else candidates.take(limit)
            result.forEach { usedIds.add(it.id) }
            return result
        }

        val specialOffers = pickUnique(
            mainDishes.filter { it.specialOffer && it.available }
                .ifEmpty { mainDishes.filter { it.originalPrice > it.price } }
        )
        val popularAroundYou = pickUnique(
            mainDishes.sortedByDescending { it.rating }
        )
        val pocketFriendly = pickUnique(
            mainDishes.filter { it.price <= 99 }.sortedByDescending { it.rating }
        )
        val bestSellers = pickUnique(
            mainDishes.filter {
                it.badgeText?.contains("BESTSELLER", ignoreCase = true) == true ||
                    it.badgeText?.contains("TOP", ignoreCase = true) == true ||
                    it.rating >= 4.7
            }.sortedByDescending { it.rating }
        )
        val recommended = pickUnique(
            mainDishes.filter {
                it.category in setOf(
                    DishCategory.NORTH_INDIAN,
                    DishCategory.CHINESE,
                    DishCategory.PASTA,
                    DishCategory.ROLLS_WRAPS,
                    DishCategory.MOMOS,
                    DishCategory.SANDWICHES,
                )
            }.sortedByDescending { it.rating }
        )
        val quickBites = pickUnique(
            mainDishes.filter { it.prepMinutes <= 10 }.sortedBy { it.prepMinutes }
        )
        val recentlyAdded = pickUnique(
            mainDishes.reversed()
        )
        val beveragesAndDesserts = pickUnique(
            mainDishes.filter {
                it.category in setOf(
                    DishCategory.TEA_COFFEE,
                    DishCategory.JUICES,
                    DishCategory.MILKSHAKES,
                    DishCategory.DESSERTS,
                    DishCategory.ICE_CREAM,
                    DishCategory.CAKES,
                )
            }
        )

        listOf(
            HomeFeedSection(
                id = "special_offers",
                title = "Today's Special Offers",
                subtitle = "Student discounts & hot deals at AMC Canteen",
                badgeText = "HOT",
                icon = Icons.Rounded.LocalFireDepartment,
                dishes = specialOffers,
                targetCategory = DishCategory.ALL,
                targetSort = SortOption.POPULAR,
            ),
            HomeFeedSection(
                id = "popular_around_you",
                title = "Popular Around You",
                subtitle = "Most ordered by AMC Engineering College students",
                icon = Icons.Rounded.ThumbUp,
                dishes = popularAroundYou,
                targetCategory = DishCategory.ALL,
                targetSort = SortOption.RATING,
            ),
            HomeFeedSection(
                id = "pocket_friendly",
                title = "Pocket-Friendly Under ₹99",
                subtitle = "Filling campus favourites that fit your budget",
                icon = Icons.Rounded.Bolt,
                dishes = pocketFriendly,
                targetCategory = DishCategory.BUDGET_MEALS,
                targetSort = SortOption.PRICE_LOW,
            ),
            HomeFeedSection(
                id = "best_sellers",
                title = "Best Sellers",
                subtitle = "Top-rated signatures from every canteen counter",
                icon = Icons.Rounded.WorkspacePremium,
                dishes = bestSellers,
                targetCategory = DishCategory.ALL,
                targetSort = SortOption.RATING,
            ),
            HomeFeedSection(
                id = "recommended_for_you",
                title = "Recommended For You",
                subtitle = "Handpicked meals tailored to campus cravings",
                icon = Icons.Rounded.AutoAwesome,
                dishes = recommended,
                targetCategory = DishCategory.ALL,
                targetSort = SortOption.POPULAR,
            ),
            HomeFeedSection(
                id = "quick_bites",
                title = "Quick Bites Under 10 Minutes",
                subtitle = "Grab & go fast between college lectures",
                icon = Icons.Rounded.Schedule,
                dishes = quickBites,
                targetCategory = DishCategory.ALL,
                targetSort = SortOption.FASTEST,
            ),
            HomeFeedSection(
                id = "recently_added",
                title = "Recently Added",
                subtitle = "Fresh arrivals & newly added kitchen specials",
                icon = Icons.Rounded.NewReleases,
                dishes = recentlyAdded,
                targetCategory = DishCategory.ALL,
                targetSort = SortOption.POPULAR,
            ),
            HomeFeedSection(
                id = "beverages_desserts",
                title = "Beverages and Desserts",
                subtitle = "Chilled shakes, fresh juices, coffee, cakes & ice cream",
                icon = Icons.Rounded.Icecream,
                dishes = beveragesAndDesserts,
                targetCategory = DishCategory.TEA_COFFEE,
                targetSort = SortOption.RATING,
            ),
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_feed_list"),
        contentPadding = PaddingValues(
            top = 10.dp,
            bottom = if (hasCartItems) 104.dp else 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Compact Student Dashboard Greeting Strip with live synced Profile Avatar
        item(key = "student_dashboard_greeting") {
            val firstName = remember(studentName) {
                studentName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Student" }
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("dashboard_student_avatar_card"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenProfile)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudentAvatarCircle(
                            photoUri = studentPhotoUri,
                            initial = studentInitial,
                            sizeDp = 42,
                            modifier = Modifier.testTag("dashboard_student_avatar"),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hi, $firstName",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "AMC Engineering College • Tap to view or edit profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (latestOrder != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTrackOrder(latestOrder.id) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("student_dashboard_latest_order"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Latest Order • ${latestOrder.tokenNumber}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (latestOrder.orderStatus.isCancelled()) {
                                        OrderStatusRules.CANCELLED_MESSAGE
                                    } else {
                                        "${latestOrder.orderStatus.title} • ₹${latestOrder.totalPaid}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                OrderStatusBadge(status = latestOrder.orderStatus)
                                PaymentStatusBadge(status = latestOrder.resolvedPaymentStatus)
                            }
                        }
                    }
                }
            }
        }

        // 1. Upgraded Large Search Bar + Suggestions + Recent Searches
        item(key = "home_search_section") {
            HomeSearchSection(
                searchQuery = searchQuery,
                recentSearches = recentSearches,
                allDishes = allDishes,
                onSearchChange = onSearchChange,
                onSubmitSearch = onSubmitSearch,
                onClearRecentSearches = onClearRecentSearches,
                onCategorySuggestionClick = onCategoryClick,
                onQuickAddDish = onIncrementDish,
            )
        }

        // 2. Quick Filter Chips
        item(key = "home_quick_filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(HomeQuickFilter.entries, key = { it.name }) { filter ->
                    val selected = filter == activeQuickFilter
                    Surface(
                        color = if (selected) CrimsonPrimary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clickable { onQuickFilterSelected(filter) }
                            .testTag("home_filter_${filter.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (filter == HomeQuickFilter.PURE_VEG) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else VegGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Instant Search Results Grid when searching
        if (searchQuery.isNotBlank()) {
            item(key = "instant_search_results") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Results for \"$searchQuery\"",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${dishes.size} ${if (dishes.size == 1) "dish" else "dishes"} available",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSearchChange("") }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (dishes.isEmpty()) {
                        EmptyFilterCard(onReset = {
                            onSearchChange("")
                            onQuickFilterSelected(HomeQuickFilter.ALL)
                        })
                    } else {
                        TwoColumnDishGrid(
                            dishes = dishes,
                            cartEntries = cartEntries,
                            tagPrefix = "search",
                            onIncrementDish = onIncrementDish,
                            onDecrementDish = onDecrementDish,
                        )
                    }
                }
            }
        } else {
            // 3. Full-Width Auto-Sliding Promotional Carousel
            item(key = "home_promo_carousel") {
                PromoBannerCarousel(
                    onPromoCouponClick = onPromoOrderNow,
                    onExploreBudgetMeals = { onSectionViewAll(DishCategory.BUDGET_MEALS, SortOption.PRICE_LOW) },
                )
            }

            // 4. Circular Food Categories Strip with See All
            item(key = "home_categories_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "What's on your mind?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Explore all ${allDishes.size} freshly cooked dishes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSeeAllMenu)
                                .testTag("home_see_all_categories"),
                        ) {
                            Text(
                                text = "See All",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(orderedCategories, key = { it.name }) { category ->
                            CategoryCircleItem(
                                category = category,
                                imageUrl = categoryThumbnailMap[category].orEmpty(),
                                onClick = { onCategoryClick(category) },
                            )
                        }
                    }
                }
            }

            // 5. All 8 Curated Home Sections in Responsive 2-Column Grids
            if (dishes.isEmpty()) {
                item(key = "home_empty_filter") {
                    EmptyFilterCard(onReset = {
                        onSearchChange("")
                        onQuickFilterSelected(HomeQuickFilter.ALL)
                    })
                }
            } else {
                homeSections.forEach { section ->
                    if (section.dishes.isNotEmpty()) {
                        item(key = "section_${section.id}") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                HomeSectionHeader(
                                    title = section.title,
                                    subtitle = section.subtitle,
                                    badgeText = section.badgeText,
                                    icon = section.icon,
                                    sectionId = section.id,
                                    onViewAll = {
                                        onSectionViewAll(section.targetCategory, section.targetSort)
                                    },
                                )
                                TwoColumnDishGrid(
                                    dishes = section.dishes,
                                    cartEntries = cartEntries,
                                    tagPrefix = section.id,
                                    onIncrementDish = onIncrementDish,
                                    onDecrementDish = onDecrementDish,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    subtitle: String,
    badgeText: String?,
    icon: ImageVector?,
    sectionId: String,
    onViewAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (badgeText != null) AmberBadge else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(7.dp))
                    Surface(
                        color = AmberBadge,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = Color(0xFF1A1100),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onViewAll)
                .testTag("view_all_$sectionId"),
        ) {
            Text(
                text = "View All",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun TwoColumnDishGrid(
    dishes: List<DishItem>,
    cartEntries: Map<String, Int>,
    tagPrefix: String,
    onIncrementDish: (String) -> Unit,
    onDecrementDish: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        dishes.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { dish ->
                    FoodGridProductCard(
                        dish = dish,
                        quantity = cartEntries[dish.id] ?: 0,
                        onAdd = { onIncrementDish(dish.id) },
                        onRemove = { onDecrementDish(dish.id) },
                        testTagPrefix = "${tagPrefix}_${dish.id}",
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryCircleItem(
    category: DishCategory,
    imageUrl: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp)
            .testTag("category_circle_${category.name.lowercase()}"),
    ) {
        if (category == DishCategory.ALL) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(CrimsonPrimary)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = "All categories",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
            ) {
                DishArtwork(
                    imageKey = DishImageKey.defaultForCategory(category),
                    imageUrl = imageUrl,
                    contentDescription = category.label,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = when (category) {
                DishCategory.ROLLS_WRAPS -> "Rolls"
                DishCategory.TEA_COFFEE -> "Beverages"
                else -> category.label
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (category == DishCategory.ALL) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            ),
            color = if (category == DishCategory.ALL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyFilterCard(onReset: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "No AMC canteen dishes match this filter",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onReset,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("Show All Dishes")
            }
        }
    }
}
