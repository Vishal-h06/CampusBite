package com.example.data

data class RecommendedAddon(
    val dish: DishItem,
    val pairingTag: String,
)

/**
 * Intelligent food pairing recommendation engine connected directly to the live menu database
 * and current cart state. Supports single and multi-category carts, admin-edited prices and
 * availability, and automatically excludes products already present in the cart.
 */
object MealAddonRecommender {

    private val pairingRules: Map<DishCategory, List<String>> = mapOf(
        DishCategory.PIZZA to listOf(
            "addon_cheese_dip",
            "addon_garlic_bread",
            "addon_coke",
            "addon_garlic_dip",
            "addon_mayonnaise_dip",
            "addon_peri_peri_dip",
            "addon_french_fries",
            "addon_sprite",
            "addon_tomato_ketchup",
        ),
        DishCategory.BURGERS to listOf(
            "addon_french_fries",
            "addon_coke",
            "addon_mayonnaise_dip",
            "addon_cheese_dip",
            "addon_peri_peri_dip",
            "addon_tomato_ketchup",
            "addon_mustard_sauce",
            "addon_potato_wedges",
            "addon_sprite",
        ),
        DishCategory.BIRYANI to listOf(
            "addon_boondi_raita",
            "addon_buttermilk",
            "addon_extra_gravy",
            "addon_onion_salad",
            "addon_coke",
        ),
        DishCategory.MOMOS to listOf(
            "addon_spicy_red_chutney",
            "addon_mayonnaise_dip",
            "addon_schezwan_sauce",
            "addon_coke",
            "addon_lemon_soda",
        ),
        DishCategory.SANDWICHES to listOf(
            "addon_french_fries",
            "addon_cold_coffee",
            "addon_cheese_dip",
            "addon_tomato_ketchup",
            "addon_fresh_juice",
        ),
        DishCategory.ROLLS_WRAPS to listOf(
            "addon_mint_mayonnaise",
            "addon_coke",
            "addon_french_fries",
            "addon_garlic_dip",
            "addon_peri_peri_sauce",
        ),
        DishCategory.PASTA to listOf(
            "addon_garlic_bread",
            "addon_cheese_dip",
            "addon_cold_coffee",
            "addon_coke",
        ),
        DishCategory.FRIES to listOf(
            "addon_cheese_sauce",
            "addon_mayonnaise_dip",
            "addon_peri_peri_seasoning",
            "addon_tomato_ketchup",
            "addon_coke",
        ),
        DishCategory.NORTH_INDIAN to listOf(
            "addon_boondi_raita",
            "addon_buttermilk",
            "addon_onion_salad",
            "addon_extra_gravy",
            "addon_lemon_soda",
        ),
        DishCategory.SOUTH_INDIAN to listOf(
            "addon_buttermilk",
            "addon_lemon_soda",
            "addon_cold_coffee",
            "addon_fresh_juice",
        ),
        DishCategory.BUDGET_MEALS to listOf(
            "addon_buttermilk",
            "addon_boondi_raita",
            "addon_onion_salad",
            "addon_lemon_soda",
            "addon_coke",
        ),
        DishCategory.CHINESE to listOf(
            "addon_schezwan_sauce",
            "addon_spicy_red_chutney",
            "addon_coke",
            "addon_lemon_soda",
            "addon_french_fries",
        ),
        DishCategory.MAGGI to listOf(
            "addon_cheese_dip",
            "addon_peri_peri_seasoning",
            "addon_coke",
            "addon_cold_coffee",
            "addon_french_fries",
        ),
        DishCategory.SNACKS to listOf(
            "addon_tomato_ketchup",
            "addon_mint_mayonnaise",
            "addon_peri_peri_dip",
            "addon_lemon_soda",
            "addon_coke",
        ),
        DishCategory.HEALTHY_FOOD to listOf(
            "addon_fresh_juice",
            "addon_buttermilk",
            "addon_onion_salad",
            "addon_lemon_soda",
        ),
        DishCategory.CAKES to listOf(
            "addon_cold_coffee",
            "addon_fresh_juice",
            "addon_french_fries",
            "addon_garlic_bread",
        ),
        DishCategory.ICE_CREAM to listOf(
            "addon_cold_coffee",
            "addon_french_fries",
            "addon_garlic_bread",
        ),
        DishCategory.DESSERTS to listOf(
            "addon_cold_coffee",
            "addon_fresh_juice",
            "addon_french_fries",
        ),
        DishCategory.JUICES to listOf(
            "addon_french_fries",
            "addon_potato_wedges",
            "addon_garlic_bread",
            "addon_cheese_dip",
        ),
        DishCategory.MILKSHAKES to listOf(
            "addon_french_fries",
            "addon_potato_wedges",
            "addon_garlic_bread",
            "addon_cheese_dip",
        ),
        DishCategory.TEA_COFFEE to listOf(
            "addon_french_fries",
            "addon_garlic_bread",
            "addon_potato_wedges",
            "addon_tomato_ketchup",
        ),
    )

    private val defaultAddonIds: List<String> = listOf(
        "addon_coke",
        "addon_french_fries",
        "addon_cheese_dip",
        "addon_cold_coffee",
        "addon_garlic_bread",
        "addon_lemon_soda",
    )

    /**
     * Generates smart, complementary add-on recommendations from the live [menuDishes] database
     * based on the food items currently in [cartEntries].
     *
     * @param cartEntries Resolved items currently in the cart.
     * @param menuDishes Live menu catalog from Room/Firestore (reflects Admin price & availability edits).
     * @param keepVisibleIds Optional IDs added via the Complete Your Meal carousel during the active
     *   cart view so their cards remain visible with an animated ADDED / quantity stepper.
     * @param maxItems Maximum number of recommendations to return.
     */
    fun recommendAddons(
        cartEntries: List<CartEntry>,
        menuDishes: List<DishItem>,
        keepVisibleIds: Set<String> = emptySet(),
        maxItems: Int = 12,
    ): List<RecommendedAddon> {
        if (cartEntries.isEmpty()) return emptyList()

        val menuById = menuDishes.associateBy { it.id }
        val cartIds = cartEntries.map { it.dish.id }.toSet()
        val cartCategories = cartEntries.map { it.dish.category }.toSet()

        // Avoid recommending an add-on equivalent when the main-menu counterpart is already in cart
        val redundantAddonIds = buildSet {
            if (DishCategory.FRIES in cartCategories) add("addon_french_fries")
            if (cartIds.contains("classic_thick_cold_coffee")) add("addon_cold_coffee")
            if (DishCategory.JUICES in cartCategories) add("addon_fresh_juice")
        }

        // Determine distinct non-addon food categories present in cart
        val mainCategories = cartEntries
            .filterNot { it.dish.isAddon }
            .map { it.dish.category }
            .distinct()

        // Build per-category queues so multi-category carts interleave pairings evenly
        val queues: List<Pair<DishCategory?, List<String>>> = if (mainCategories.isNotEmpty()) {
            mainCategories.map { category ->
                category to (pairingRules[category] ?: defaultAddonIds)
            }
        } else {
            listOf(null to defaultAddonIds)
        }

        val orderedCandidates = mutableListOf<Pair<String, String>>()
        val seenIds = mutableSetOf<String>()

        val maxQueueSize = queues.maxOfOrNull { it.second.size } ?: 0
        for (index in 0 until maxQueueSize) {
            for ((category, addonIds) in queues) {
                if (index < addonIds.size) {
                    val addonId = addonIds[index]
                    if (seenIds.add(addonId)) {
                        val tag = category?.let { "Pairs with ${it.label}" } ?: "Popular add-on"
                        orderedCandidates.add(addonId to tag)
                    }
                }
            }
        }

        // Also allow custom admin-added ADD_ONS items to appear if needed
        menuDishes
            .filter { it.isAddon && it.available && it.id !in seenIds }
            .forEach { customAddon ->
                if (seenIds.add(customAddon.id)) {
                    orderedCandidates.add(customAddon.id to "Canteen add-on")
                }
            }

        val results = mutableListOf<RecommendedAddon>()
        for ((addonId, tag) in orderedCandidates) {
            if (results.size >= maxItems) break

            val alreadyInCart = addonId in cartIds
            val keptForSessionStepper = addonId in keepVisibleIds
            if (alreadyInCart && !keptForSessionStepper) continue
            if (addonId in redundantAddonIds && !keptForSessionStepper) continue

            val liveDish = menuById[addonId] ?: continue
            if (!liveDish.available) continue

            results.add(RecommendedAddon(dish = liveDish, pairingTag = tag))
        }

        return results
    }

    /**
     * Generates a friendly summary line like "Best with your Pizza & Biryani" for the section header.
     */
    fun buildPairingSummary(cartEntries: List<CartEntry>): String {
        val mainCategories = cartEntries
            .filterNot { it.dish.isAddon }
            .map { it.dish.category.label }
            .distinct()
        return when {
            mainCategories.isEmpty() -> "Add something extra to make your meal better!"
            mainCategories.size == 1 -> "Add something extra to make your ${mainCategories.first().lowercase()} meal better!"
            mainCategories.size == 2 -> "Curated for your ${mainCategories[0]} & ${mainCategories[1]} order!"
            else -> "Curated extras for your ${mainCategories.first()} & ${mainCategories.size - 1} more items!"
        }
    }
}
