package com.example

import com.example.data.CanteenCatalog
import com.example.data.DishCategory
import com.example.ui.CartUiState
import com.example.util.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusBiteUnitTest {

    @Test
    fun catalogHas60PlusUniqueDishesWithZeroDuplicateImages() {
        val dishes = CanteenCatalog.dishes
        assertTrue("Expected at least 60 dishes, got ${dishes.size}", dishes.size >= 60)

        val uniqueIds = dishes.map { it.id }.toSet()
        assertEquals("Every dish must have a unique ID", dishes.size, uniqueIds.size)

        val uniqueNames = dishes.map { it.name }.toSet()
        assertEquals("Every dish must have a unique name", dishes.size, uniqueNames.size)

        val uniqueImages = dishes.map { it.imageUrl }.toSet()
        assertEquals("Every dish must have its own unique image URL", dishes.size, uniqueImages.size)
        assertTrue("All dish image URLs must be non-blank HTTPS URLs", dishes.all { it.imageUrl.startsWith("https://") })
    }

    @Test
    fun catalogCoversAllEditableCategoriesAndBudgetMeals() {
        val dishes = CanteenCatalog.dishes
        DishCategory.editableCategories.forEach { category ->
            val count = dishes.count { it.category == category }
            assertTrue("Expected at least 2 dishes in ${category.label}, found $count", count >= 2)
        }
        val under99Count = dishes.count { it.price <= 99 }
        assertTrue("Expected plenty of budget meals under ₹99, found $under99Count", under99Count >= 20)
    }

    @Test
    fun brandingUsesAmcEngineeringCollegeWithZeroOldReferences() {
        assertTrue(CanteenCatalog.DEFAULT_CAMPUS.contains("AMC Engineering College"))
        assertTrue(CanteenCatalog.MERCHANT_NAME.contains("AMC Engineering College"))
        assertTrue(CanteenCatalog.campusOutlets.all { it.contains("AMC Engineering College") })
        assertTrue(CanteenCatalog.campusOutlets.none { it.contains("IIT", ignoreCase = true) })
        assertTrue(CanteenCatalog.dishes.none {
            it.name.contains("IIT", ignoreCase = true) ||
                it.description.contains("IIT", ignoreCase = true) ||
                it.counterName.contains("IIT", ignoreCase = true)
        })
    }

    @Test
    fun cartCalculationsAndCouponDiscountsAreAccurate() {
        val dishes = CanteenCatalog.dishes
        val pizza = dishes.first { it.category == DishCategory.PIZZA }
        val coffee = dishes.first { it.category == DishCategory.TEA_COFFEE }

        val cart = CartUiState(
            entries = mapOf(pizza.id to 1, coffee.id to 2),
            appliedCouponCode = "CAMPUS50",
        )
        val expectedSubtotal = pizza.price + coffee.price * 2
        assertEquals(3, cart.totalItems(dishes))
        assertEquals(expectedSubtotal, cart.itemSubtotal(dishes))

        val expectedDiscount = if (expectedSubtotal >= 149) 50 else 0
        assertEquals(expectedDiscount, cart.couponDiscount(dishes))
        assertEquals(expectedSubtotal - expectedDiscount, cart.grandTotal(dishes))
    }

    @Test
    fun dynamicUpiQrCodeGeneratesValidScannableMatrix() {
        val uri = QrCodeGenerator.buildUpiPaymentUri(
            upiId = CanteenCatalog.MERCHANT_UPI_ID,
            merchantName = CanteenCatalog.MERCHANT_NAME,
            amountInr = 249L,
            orderCode = "ORD-AMC-1024",
            paymentReference = "PAY-AMC-1024",
        )
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("am=249.00"))
        assertTrue(uri.contains("cu=INR"))

        val matrix = QrCodeGenerator.encode(uri)
        assertTrue("QR matrix size must be >= 21", matrix.size >= 21)
        assertEquals(matrix.size * matrix.size, matrix.modules.size)
        // Verify top-left 7x7 finder pattern corners are dark
        assertTrue(matrix.get(0, 0))
        assertTrue(matrix.get(6, 0))
        assertTrue(matrix.get(0, 6))
        assertTrue(matrix.get(6, 6))
        assertTrue(matrix.get(3, 3))
        // Verify white ring inside finder pattern
        assertFalse(matrix.get(1, 1))
    }

    @Test
    fun completeYourMealRecommendsAccurateCategoryPairingsAndExcludesCartItems() {
        val dishes = CanteenCatalog.dishes
        val pizza = dishes.first { it.category == DishCategory.PIZZA }
        val biryani = dishes.first { it.category == DishCategory.BIRYANI }
        val momos = dishes.first { it.category == DishCategory.MOMOS }
        val coke = dishes.first { it.id == "addon_coke" }

        // 1. Pizza pairings include dips, garlic bread, and cold drinks
        val pizzaRecs = com.example.data.MealAddonRecommender.recommendAddons(
            cartEntries = listOf(com.example.data.CartEntry(pizza, 1)),
            menuDishes = dishes,
        ).map { it.dish.id }
        assertTrue(pizzaRecs.contains("addon_cheese_dip"))
        assertTrue(pizzaRecs.contains("addon_garlic_bread"))
        assertTrue(pizzaRecs.contains("addon_coke"))
        assertTrue(pizzaRecs.contains("addon_mayonnaise_dip"))

        // 2. Biryani pairings include raita & buttermilk
        val biryaniRecs = com.example.data.MealAddonRecommender.recommendAddons(
            cartEntries = listOf(com.example.data.CartEntry(biryani, 1)),
            menuDishes = dishes,
        ).map { it.dish.id }
        assertTrue(biryaniRecs.contains("addon_boondi_raita"))
        assertTrue(biryaniRecs.contains("addon_buttermilk"))
        assertTrue(biryaniRecs.contains("addon_extra_gravy"))

        // 3. Momos pairings include spicy red chutney & cold drinks
        val momosRecs = com.example.data.MealAddonRecommender.recommendAddons(
            cartEntries = listOf(com.example.data.CartEntry(momos, 1)),
            menuDishes = dishes,
        ).map { it.dish.id }
        assertTrue(momosRecs.contains("addon_spicy_red_chutney"))
        assertTrue(momosRecs.contains("addon_schezwan_sauce"))
        assertTrue(momosRecs.contains("addon_lemon_soda"))

        // 4. Multi-category cart (Pizza + Biryani) combines pairings and excludes already-in-cart Coke
        val combinedRecs = com.example.data.MealAddonRecommender.recommendAddons(
            cartEntries = listOf(
                com.example.data.CartEntry(pizza, 1),
                com.example.data.CartEntry(biryani, 1),
                com.example.data.CartEntry(coke, 1),
            ),
            menuDishes = dishes,
        ).map { it.dish.id }
        assertTrue(combinedRecs.contains("addon_cheese_dip"))
        assertTrue(combinedRecs.contains("addon_boondi_raita"))
        assertFalse("Already-in-cart item must not be recommended", combinedRecs.contains("addon_coke"))
        assertEquals("Recommendations must have no duplicate IDs", combinedRecs.size, combinedRecs.toSet().size)
    }

    @Test
    fun billCalculationSeparatesFoodAndAddonSubtotalsWithDiscounts() {
        val dishes = CanteenCatalog.dishes
        val pizza = dishes.first { it.id == "tandoori_paneer_pizza" } // ₹129 (MRP ₹169 -> ₹40 off)
        val garlicBread = dishes.first { it.id == "addon_garlic_bread" } // ₹59 (MRP ₹79 -> ₹20 off)
        val cheeseDip = dishes.first { it.id == "addon_cheese_dip" } // ₹20 (MRP ₹25 -> ₹5 off)

        val cart = CartUiState(
            entries = mapOf(
                pizza.id to 1,
                garlicBread.id to 1,
                cheeseDip.id to 2,
            ),
            appliedCouponCode = "CAMPUS50",
        )

        assertEquals(4, cart.totalItems(dishes))
        assertEquals(3, cart.addonItemCount(dishes))
        assertEquals(129, cart.foodSubtotal(dishes))
        assertEquals(59 + 20 * 2, cart.addonSubtotal(dishes))
        assertEquals(129 + 99, cart.itemSubtotal(dishes))
        assertEquals(40 + 20 + 5 * 2, cart.itemDiscountSavings(dishes))
        assertEquals(50, cart.couponDiscount(dishes))
        assertEquals(129 + 99 - 50, cart.grandTotal(dishes))
    }

    @Test
    fun slowNetworkAndLowRamImageOptimizationGeneratesLighterWebPRequests() {
        val raw = "https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?auto=format&fit=crop&w=720&q=80"

        val lowBandwidthUrl = com.example.util.DeviceCompatHelper.optimizeFoodImageUrl(
            rawUrl = raw,
            lowBandwidth = true,
            lowRam = false,
        )
        assertTrue(lowBandwidthUrl.contains("w=420"))
        assertTrue(lowBandwidthUrl.contains("q=68"))
        assertTrue(lowBandwidthUrl.contains("fm=webp"))

        val standardUrl = com.example.util.DeviceCompatHelper.optimizeFoodImageUrl(
            rawUrl = raw,
            lowBandwidth = false,
            lowRam = false,
        )
        assertTrue(standardUrl.contains("w=600"))
        assertTrue(standardUrl.contains("q=76"))
        assertTrue(standardUrl.contains("fm=webp"))

        // Local file paths are preserved untouched
        val localPath = "/data/user/0/com.aistudio.campusbite/files/photos/student_profile_1.jpg"
        assertEquals(
            localPath,
            com.example.util.DeviceCompatHelper.optimizeFoodImageUrl(localPath, lowBandwidth = true, lowRam = true),
        )

        // Large 4000x3000 camera photo downsamples by 4x to stay safe on low-RAM Android 10 devices
        assertEquals(4, com.example.util.PhotoStorageHelper.computeInSampleSize(4000, 3000, 960))
        assertEquals(1, com.example.util.PhotoStorageHelper.computeInSampleSize(800, 600, 960))
    }

    @Test
    fun studentAuthValidationAndSaltedPasswordHashingWorks() {
        assertTrue(com.example.auth.AuthSecurityHelper.isValidEmail("student@amceducation.in"))
        assertFalse(com.example.auth.AuthSecurityHelper.isValidEmail("invalid-email"))

        // Registration validation catches mismatched or short passwords
        assertTrue(
            com.example.auth.AuthSecurityHelper.validateRegistration(
                fullName = "Riya Sharma",
                email = "riya@amceducation.in",
                password = "secret123",
                confirmPassword = "secret123",
            ) == null
        )
        assertTrue(
            com.example.auth.AuthSecurityHelper.validateRegistration(
                fullName = "Riya Sharma",
                email = "riya@amceducation.in",
                password = "secret123",
                confirmPassword = "different",
            ) != null
        )
        assertTrue(
            com.example.auth.AuthSecurityHelper.validateRegistration(
                fullName = "Riya Sharma",
                email = "riya@amceducation.in",
                password = "123",
                confirmPassword = "123",
            ) != null
        )

        // Salted PBKDF2 hashing verifies matching password and rejects wrong password
        val salt = com.example.auth.AuthSecurityHelper.generateSaltBytes()
        val hash = com.example.auth.AuthSecurityHelper.hashPasswordBytes("CampusPass#2026", salt)
        assertTrue(com.example.auth.AuthSecurityHelper.verifyPasswordBytes("CampusPass#2026", salt, hash))
        assertFalse(com.example.auth.AuthSecurityHelper.verifyPasswordBytes("WrongPass#2026", salt, hash))

        val uid1 = com.example.auth.AuthSecurityHelper.deriveStudentUid("riya@amceducation.in")
        val uid2 = com.example.auth.AuthSecurityHelper.deriveStudentUid("riya@amceducation.in")
        assertEquals(uid1, uid2)
        assertTrue(uid1.startsWith("amc_student_"))
    }

    @Test
    fun profileImageValidationAndPerStudentIsolationWorks() {
        val validator = com.example.util.ProfileImageValidator

        // 1. Magic-byte detection supports JPG/JPEG, PNG, and WEBP and rejects unsupported formats
        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0)
        val webpHeader = "RIFF1234WEBP".toByteArray(Charsets.US_ASCII)
        val gifHeader = "GIF89a123456".toByteArray(Charsets.US_ASCII)

        assertEquals(com.example.util.SupportedImageFormat.JPEG, validator.detectImageFormat(jpegHeader))
        assertEquals(com.example.util.SupportedImageFormat.PNG, validator.detectImageFormat(pngHeader))
        assertEquals(com.example.util.SupportedImageFormat.WEBP, validator.detectImageFormat(webpHeader))
        assertEquals(null, validator.detectImageFormat(gifHeader))

        // 2. Metadata validation allows valid JPG/JPEG/PNG/WEBP <= 5 MB and rejects > 5 MB or invalid types
        assertEquals(null, validator.validateMetadata("image/jpeg", "avatar.jpg", 2L * 1024 * 1024))
        assertEquals(null, validator.validateMetadata("image/png", "photo.png", validator.MAX_FILE_SIZE_BYTES))
        assertEquals(null, validator.validateMetadata("image/webp", "pic.webp", 512_000L))
        assertTrue(validator.validateMetadata("image/gif", "anim.gif", 100_000L) != null)
        assertTrue(validator.validateMetadata("application/pdf", "doc.pdf", 100_000L) != null)
        assertTrue(validator.validateMetadata("image/jpeg", "huge.jpeg", validator.MAX_FILE_SIZE_BYTES + 1L) != null)

        // 3. Per-student photo prefixes are strictly isolated and filesystem-safe
        val prefixA = validator.studentPhotoPrefix("amc_student_alice")
        val prefixB = validator.studentPhotoPrefix("amc_student_bob")
        val prefixPathTraversal = validator.studentPhotoPrefix("../../etc/passwd")
        assertTrue(prefixA != prefixB)
        assertFalse(prefixPathTraversal.contains("/"))
        assertFalse(prefixPathTraversal.contains(".."))
    }

    @Test
    fun specialInstructionsSanitizationQuickTagsAndPerCartItemStorageWork() {
        val helper = com.example.data.CustomizationHelper

        // 1. Enforces 200-char limit and cleans whitespace/newlines
        val oversized = "  No onion,\nno tomato,   " + "a".repeat(250)
        val sanitized = helper.sanitizeInstruction(oversized)
        assertEquals(helper.MAX_INSTRUCTION_LENGTH, sanitized.length)
        assertFalse(sanitized.contains("\n"))
        assertTrue(sanitized.startsWith("No onion, no tomato,"))

        // 2. Quick customization tags toggle on/off cleanly without exceeding 200 chars
        var note = ""
        note = helper.toggleQuickTag(note, "No onion")
        assertEquals("No onion", note)
        assertTrue(helper.containsQuickTag(note, "no onion"))

        note = helper.toggleQuickTag(note, "Less spicy")
        assertEquals("No onion, Less spicy", note)

        note = helper.toggleQuickTag(note, "Extra cheese")
        assertEquals("No onion, Less spicy, Extra cheese", note)

        // Toggling an existing tag removes only that tag
        note = helper.toggleQuickTag(note, "Less spicy")
        assertEquals("No onion, Extra cheese", note)
        assertFalse(helper.containsQuickTag(note, "Less spicy"))

        // 3. Per-item instructions stay strictly separate for each cart item
        val dishes = CanteenCatalog.dishes
        val pizza = dishes.first { it.category == DishCategory.PIZZA }
        val burger = dishes.first { it.category == DishCategory.BURGERS }
        val coffee = dishes.first { it.category == DishCategory.TEA_COFFEE }

        val cart = CartUiState(
            entries = mapOf(pizza.id to 1, burger.id to 2, coffee.id to 1),
            itemInstructions = mapOf(
                pizza.id to "No onion, extra cheese",
                burger.id to "No mayonnaise, less spicy",
            ),
        )
        val resolved = cart.resolveCartList(dishes).associateBy { it.dish.id }
        assertEquals("No onion, extra cheese", resolved[pizza.id]?.specialInstructions)
        assertEquals("No mayonnaise, less spicy", resolved[burger.id]?.specialInstructions)
        assertEquals("", resolved[coffee.id]?.specialInstructions)

        // 4. OrderLineItem and CanteenOrder preserve per-item customization flags for Admin & Kitchen
        val lineItems = resolved.values.map { entry ->
            com.example.data.OrderLineItem(
                dishId = entry.dish.id,
                name = entry.dish.name,
                quantity = entry.quantity.toLong(),
                unitPrice = entry.dish.price.toLong(),
                veg = entry.dish.veg,
                specialInstructions = entry.specialInstructions,
            )
        }
        val order = com.example.data.CanteenOrder(
            id = "ord_test_1",
            tokenNumber = "#AMC-205",
            items = lineItems,
        )
        assertTrue(order.hasCustomInstructions)
        assertEquals(2, order.customizedItemCount)

        val plainOrder = com.example.data.CanteenOrder(
            id = "ord_test_2",
            tokenNumber = "#AMC-206",
            items = listOf(com.example.data.OrderLineItem(dishId = coffee.id, name = coffee.name)),
        )
        assertFalse(plainOrder.hasCustomInstructions)
        assertEquals(0, plainOrder.customizedItemCount)
    }

    @Test
    fun orderCancellationSynchronizationAndSeparatePaymentRefundRulesWork() {
        val rules = com.example.data.OrderStatusRules
        val originalOrder = com.example.data.CanteenOrder(
            id = "ord_sync_101",
            userId = "amc_student_rahul",
            orderCode = "ORD-AMC-8842",
            tokenNumber = "#AMC-412",
            status = com.example.data.OrderStatus.RECEIVED.name,
            paymentStatus = com.example.data.PaymentStatus.PENDING.name,
            paymentReference = "AMC98765432",
            estimatedMinutes = 12L,
            totalPaid = 199L,
            items = listOf(
                com.example.data.OrderLineItem(
                    dishId = "tandoori_paneer_pizza",
                    name = "Tandoori Paneer Pizza",
                    quantity = 1L,
                    unitPrice = 199L,
                    veg = true,
                )
            ),
        )

        // 1. Cancelling transitions status to CANCELLED, clears ETA, preserves IDs & payment status
        val cancelledResult = rules.applyCancellation(originalOrder)
        assertTrue(cancelledResult.isSuccess)
        val cancelled = cancelledResult.getOrThrow()
        assertEquals(com.example.data.OrderStatus.CANCELLED, cancelled.orderStatus)
        assertEquals("CANCELLED", cancelled.orderStatus.badgeLabel)
        assertFalse(cancelled.orderStatus.isActive())
        assertEquals(null, cancelled.orderStatus.nextStage())
        assertEquals(0L, cancelled.estimatedMinutes)
        assertEquals("This order was cancelled before kitchen preparation began.", rules.CANCELLED_MESSAGE)
        assertEquals(originalOrder.id, cancelled.id)
        assertEquals(originalOrder.orderCode, cancelled.orderCode)
        assertEquals(originalOrder.paymentReference, cancelled.paymentReference)
        assertEquals(originalOrder.userId, cancelled.userId)
        assertEquals(originalOrder.items, cancelled.items)

        // 2. Payment status stays completely separate and is NOT automatically refunded
        assertEquals(com.example.data.PaymentStatus.PENDING, cancelled.resolvedPaymentStatus)
        assertEquals("Payment Pending", cancelled.resolvedPaymentStatus.label)
        assertEquals(null, rules.nextRefundStatus(cancelled))

        // 3. Further cancellation on an already cancelled order is blocked
        assertFalse(cancelled.orderStatus.canBeCancelled())
        assertTrue(rules.applyCancellation(cancelled).isFailure)

        // 4. Paid order cancelled keeps PaymentStatus.PAID until explicit refund initiation -> completion
        val paidOrder = originalOrder.copy(paymentStatus = com.example.data.PaymentStatus.PAID.name)
        val cancelledPaid = rules.applyCancellation(paidOrder).getOrThrow()
        assertEquals(com.example.data.OrderStatus.CANCELLED, cancelledPaid.orderStatus)
        assertEquals(com.example.data.PaymentStatus.PAID, cancelledPaid.resolvedPaymentStatus)
        assertEquals("Paid", cancelledPaid.resolvedPaymentStatus.label)

        val refundStep1 = rules.nextRefundStatus(cancelledPaid)
        assertEquals(com.example.data.PaymentStatus.REFUND_PROCESSING, refundStep1)
        assertEquals("Refund Processing", refundStep1?.label)

        val processingOrder = cancelledPaid.copy(paymentStatus = refundStep1!!.name)
        val refundStep2 = rules.nextRefundStatus(processingOrder)
        assertEquals(com.example.data.PaymentStatus.REFUNDED, refundStep2)
        assertEquals("Refunded", refundStep2?.label)

        val refundedOrder = processingOrder.copy(paymentStatus = refundStep2!!.name)
        assertEquals(null, rules.nextRefundStatus(refundedOrder))

        // 5. Cancelled orders cannot be marked Paid afterwards
        assertFalse(
            rules.isPaymentStatusTransitionAllowed(
                orderStatus = com.example.data.OrderStatus.CANCELLED,
                currentPaymentStatus = com.example.data.PaymentStatus.PENDING,
                targetPaymentStatus = com.example.data.PaymentStatus.PAID,
            )
        )
    }

    @Test
    fun adminCredentialServiceHashesPasswordsManagesSessionsAndSupportsPasswordChange() {
        var nowMillis = 1_700_000_000_000L
        var storedRecord: com.example.auth.AdminRecord? = null
        var storedSession: com.example.auth.AdminSession? = null

        val store = object : com.example.auth.AdminBackendStore {
            override fun readAdminRecord() = storedRecord
            override fun writeAdminRecord(record: com.example.auth.AdminRecord) {
                storedRecord = record
            }
            override fun readActiveSession() = storedSession
            override fun writeActiveSession(session: com.example.auth.AdminSession?) {
                storedSession = session
            }
        }

        val service = com.example.auth.AdminCredentialService(store = store, clockMillis = { nowMillis })

        // 1. Initial account provisioned with salted hash (never plaintext password)
        assertTrue(storedRecord != null)
        assertEquals("admin", storedRecord!!.username)
        assertFalse(storedRecord!!.passwordHashBase64.contains("1234"))
        assertTrue(storedRecord!!.saltBase64.length >= 32)

        // 2. Wrong password or wrong username is rejected
        assertTrue(service.authenticate("admin", "wrong") is com.example.auth.AdminAuthResult.Error)
        assertTrue(service.authenticate("student", "1234") is com.example.auth.AdminAuthResult.Error)
        assertEquals(null, service.getValidSession())

        // 3. Initial credentials authenticate and persist session token
        val loginRes = service.authenticate("admin", "1234")
        assertTrue(loginRes is com.example.auth.AdminAuthResult.Success)
        val session = (loginRes as com.example.auth.AdminAuthResult.Success).session
        assertTrue(service.isSessionValid(session))
        assertEquals(session.token, service.getValidSession()?.token)

        // 4. Password change rejects wrong current password & mismatches
        val wrongCurrent = service.changePassword(session, "0000", "Amc#2026", "Amc#2026")
        assertTrue(wrongCurrent is com.example.auth.AdminPasswordChangeResult.Error)
        val mismatch = service.changePassword(session, "1234", "Amc#2026", "Amc#9999")
        assertTrue(mismatch is com.example.auth.AdminPasswordChangeResult.Error)

        // 5. Valid password change updates hash, rotates session token, invalidates old password
        val changed = service.changePassword(session, "1234", "Amc@2026", "Amc@2026")
        assertTrue(changed is com.example.auth.AdminPasswordChangeResult.Success)
        val rotatedSession = (changed as com.example.auth.AdminPasswordChangeResult.Success).updatedSession
        assertFalse(session.token == rotatedSession.token)
        assertFalse(service.isSessionValid(session))
        assertTrue(service.isSessionValid(rotatedSession))
        assertTrue(service.authenticate("admin", "1234") is com.example.auth.AdminAuthResult.Error)
        assertTrue(service.authenticate("admin", "Amc@2026") is com.example.auth.AdminAuthResult.Success)

        // 6. Session expiration & logout revoke access cleanly
        nowMillis += com.example.auth.AdminCredentialService.SESSION_TTL_MILLIS + 1L
        assertEquals(null, service.getValidSession())
        val freshLogin = service.authenticate("admin", "Amc@2026") as com.example.auth.AdminAuthResult.Success
        assertTrue(service.isSessionValid(freshLogin.session))
        service.logout()
        assertFalse(service.isSessionValid(freshLogin.session))
    }

    @Test
    fun soundToneSynthesizerAndDeduplicatorHandleAllEventsAndVolume() {
        val dedup = com.example.util.SoundEventDeduplicator()
        assertTrue(dedup.shouldPlay("PAYMENT_SUCCESS:ord_1"))
        assertFalse("Duplicate sound for same entity/event must be blocked", dedup.shouldPlay("PAYMENT_SUCCESS:ord_1"))
        assertTrue("Distinct event for same order must play", dedup.shouldPlay("ORDER_READY:ord_1"))
        assertTrue("Same event for another order must play", dedup.shouldPlay("PAYMENT_SUCCESS:ord_2"))

        // All 8 required events generate distinct non-silent PCM waveforms at non-zero volume
        val waveforms = com.example.util.CanteenSoundEvent.entries.map { event ->
            val pcm = com.example.util.SoundToneSynthesizer.synthesizePcm(event, volume = 0.8f)
            assertTrue("Expected non-empty PCM for $event", pcm.size > 1000)
            val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Expected audible peak for $event, got $peak", peak > 3000)
            pcm.toList()
        }
        assertEquals("Every sound event should have a distinct audio signature", waveforms.size, waveforms.toSet().size)

        // Zero volume produces silence
        val muted = com.example.util.SoundToneSynthesizer.synthesizePcm(
            com.example.util.CanteenSoundEvent.ORDER_READY,
            volume = 0f,
        )
        assertTrue(muted.all { it == 0.toShort() })
    }

    @Test
    fun topRightToastClassifierDistinguishesSemanticStates() {
        assertEquals(
            com.example.ui.components.ToastType.SUCCESS,
            com.example.ui.components.ToastClassifier.inferType("Payment confirmed for #AMC-412!"),
        )
        assertEquals(
            com.example.ui.components.ToastType.ERROR,
            com.example.ui.components.ToastClassifier.inferType("Invalid admin username or password."),
        )
        assertEquals(
            com.example.ui.components.ToastType.WARNING,
            com.example.ui.components.ToastClassifier.inferType("Order #AMC-412 cancelled."),
        )
        assertEquals(
            com.example.ui.components.ToastType.INFO,
            com.example.ui.components.ToastClassifier.inferType("Switched outlet to AMC Engineering College"),
        )
    }

    @Test
    fun paymentOfferEvaluatorAndValidationFollowCheckoutRules() {
        val item = com.example.data.OrderLineItem(
            dishId = "masala_dosa",
            name = "Masala Dosa",
            unitPrice = 60L,
            quantity = 1L,
        )
        val lowOrder = com.example.data.CanteenOrder(
            id = "ord_low",
            orderCode = "#AMC-101",
            items = listOf(item),
            totalPaid = 60L,
        )
        // Below minimum coupon threshold & Cash selected => zero offers shown
        val noOffers = com.example.ui.screens.PaymentOfferEvaluator.applicableOffers(
            order = lowOrder,
            selectedOption = com.example.ui.screens.CheckoutPaymentOption.CASH_ON_PICKUP,
        )
        assertTrue(noOffers.isEmpty())

        // With applied coupon & UPI selected => both applied offer and UPI perk shown
        val discountedOrder = lowOrder.copy(
            items = listOf(item.copy(unitPrice = 150L)),
            couponCode = "CAMPUS20",
            couponDiscount = 20L,
            totalPaid = 130L,
        )
        val upiOffers = com.example.ui.screens.PaymentOfferEvaluator.applicableOffers(
            order = discountedOrder,
            selectedOption = com.example.ui.screens.CheckoutPaymentOption.UPI_PAYMENT,
        )
        assertEquals(2, upiOffers.size)
        assertEquals("APPLIED", upiOffers[0].badge)
        assertEquals("UPI PERK", upiOffers[1].badge)

        // UPI ID & card input validation
        assertTrue(com.example.ui.screens.PaymentOfferEvaluator.validateUpiId("") != null)
        assertTrue(com.example.ui.screens.PaymentOfferEvaluator.validateUpiId("invalid-upi") != null)
        assertEquals(null, com.example.ui.screens.PaymentOfferEvaluator.validateUpiId("student@okaxis"))

        assertTrue(com.example.ui.screens.PaymentOfferEvaluator.validateCardInputs("1234", "12/29", "123") != null)
        assertTrue(com.example.ui.screens.PaymentOfferEvaluator.validateCardInputs("4111111111111111", "13/29", "123") != null)
        assertTrue(com.example.ui.screens.PaymentOfferEvaluator.validateCardInputs("4111111111111111", "12/29", "1") != null)
        assertEquals(null, com.example.ui.screens.PaymentOfferEvaluator.validateCardInputs("4111 1111 1111 1111", "12/29", "123"))
    }

    @Test
    fun paymentMethodsContainZeroQrOptionsAndCancellationReasonsAreExplicit() {
        assertEquals(com.example.data.PaymentMethod.CASH, com.example.data.PaymentMethod.entries.first())
        com.example.data.PaymentMethod.entries.forEach { method ->
            assertFalse("No QR text allowed in payment methods", method.title.contains("QR", ignoreCase = true))
            assertFalse("No QR text allowed in payment subtitle", method.subtitle.contains("QR", ignoreCase = true))
        }
        com.example.ui.screens.CheckoutPaymentOption.entries.forEach { option ->
            assertFalse("No QR text allowed in checkout options", option.title.contains("QR", ignoreCase = true))
            assertFalse("No QR text allowed in checkout subtitle", option.subtitle.contains("QR", ignoreCase = true))
        }

        val rules = com.example.data.OrderStatusRules
        assertEquals(null, rules.cancellationUnavailableReason(com.example.data.OrderStatus.RECEIVED))
        assertEquals(null, rules.cancellationUnavailableReason(com.example.data.OrderStatus.ACCEPTED))
        assertTrue(rules.cancellationUnavailableReason(com.example.data.OrderStatus.PREPARING)?.contains("preparation") == true)
        assertTrue(rules.cancellationUnavailableReason(com.example.data.OrderStatus.READY)?.contains("ready") == true)
        assertTrue(rules.cancellationUnavailableReason(com.example.data.OrderStatus.COMPLETED)?.contains("collected") == true)
        assertEquals(rules.CANCELLED_MESSAGE, rules.cancellationUnavailableReason(com.example.data.OrderStatus.CANCELLED))
    }
}


