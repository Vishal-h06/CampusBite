package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.CanteenCatalog
import com.example.data.CanteenOrder
import com.example.data.DishImageKey
import com.example.ui.theme.AmberBadge
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.VegGreen
import com.example.util.DeviceCompatHelper
import java.io.File

@Composable
fun CampusBiteTopHeader(
    campusName: String,
    studentInitial: String,
    profilePhotoUri: String,
    cartItemCount: Int,
    activeOrderCount: Int,
    onCampusClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    collegeLogoUri: String = "",
    modifier: Modifier = Modifier,
) {
    val outletSubtitle = remember(campusName) {
        val parts = campusName.split(" - ")
        if (parts.size >= 2) parts.drop(1).joinToString(" - ") else campusName
    }
    val customLogoFile = remember(collegeLogoUri) {
        collegeLogoUri.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() && it.length() > 0L }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Official AMC Engineering College Logo in adaptive rounded-square container
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF00184D))
                        .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .padding(3.dp)
                        .testTag("header_amc_logo"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (customLogoFile != null) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(customLogoFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = "AMC Engineering College official logo",
                            contentScale = ContentScale.Fit,
                            error = {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_amc_education_logo),
                                    contentDescription = "AMC Engineering College official logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_amc_education_logo),
                            contentDescription = "AMC Engineering College official logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // CampusBite Branding + AMC College Location Dropdown
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCampusClick)
                        .padding(vertical = 2.dp)
                        .testTag("campus_selector_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Campus",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = "Bite",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = CrimsonPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Spacer(modifier = Modifier.height(1.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${CanteenCatalog.COLLEGE_NAME} • $outletSubtitle",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch campus canteen outlet",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Aligned Action Icons Cluster: Cart + Notifications + Profile
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Shopping Cart Button with Live Item Count Badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (cartItemCount > 0) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.dp,
                                if (cartItemCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            )
                            .clickable(onClick = onCartClick)
                            .testTag("header_cart_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingCart,
                            contentDescription = "Open shopping cart",
                            tint = if (cartItemCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                        if (cartItemCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 3.dp, end = 3.dp)
                                    .size(17.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonPrimary)
                                    .testTag("header_cart_badge"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (cartItemCount > 9) "9+" else cartItemCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    // Notification Bell Button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable(onClick = onNotificationsClick)
                            .testTag("notifications_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Canteen alerts and notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                        val badgeNumber = if (activeOrderCount > 0) activeOrderCount else 2
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 4.dp)
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(CrimsonPrimary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badgeNumber.coerceAtMost(9).toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = Color.White,
                            )
                        }
                    }

                    // Profile Avatar Button
                    StudentAvatarCircle(
                        photoUri = profilePhotoUri,
                        initial = studentInitial,
                        sizeDp = 40,
                        modifier = Modifier
                            .clickable(onClick = onProfileClick)
                            .testTag("header_profile_avatar"),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            )
        }
    }
}

@Composable
fun StudentAvatarCircle(
    photoUri: String,
    initial: String,
    sizeDp: Int,
    modifier: Modifier = Modifier,
    previewUri: android.net.Uri? = null,
) {
    val context = LocalContext.current
    val lowRam = remember(context) { DeviceCompatHelper.isLowRamDevice(context) }

    val resolvedDataAndKey = remember(photoUri, previewUri) {
        if (previewUri != null) {
            previewUri to "preview_${previewUri}"
        } else {
            when {
                photoUri.isBlank() -> null
                photoUri.startsWith("http", ignoreCase = true) || photoUri.startsWith("content://") -> {
                    photoUri to photoUri
                }
                else -> {
                    val file = File(photoUri)
                    if (file.isFile && file.canRead() && file.length() > 0L) {
                        file to "${file.absolutePath}_${file.lastModified()}"
                    } else {
                        null
                    }
                }
            }
        }
    }

    val defaultInitialContent: @Composable () -> Unit = {
        Text(
            text = initial.ifBlank { "A" }.uppercase(),
            style = if (sizeDp >= 72) {
                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            },
            color = MaterialTheme.colorScheme.primary,
        )
    }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (resolvedDataAndKey != null) {
            val (model, cacheKey) = resolvedDataAndKey
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(model)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .size(320, 320)
                    .precision(Precision.INEXACT)
                    .crossfade(!lowRam)
                    .build(),
                contentDescription = "Student profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { defaultInitialContent() },
                error = { defaultInitialContent() },
            )
        } else {
            defaultInitialContent()
        }
    }
}

@Composable
fun DietaryBadge(
    veg: Boolean,
    modifier: Modifier = Modifier,
) {
    val badgeColor = if (veg) VegGreen else NonVegRed
    Box(
        modifier = modifier
            .size(16.dp)
            .border(1.5.dp, badgeColor, RoundedCornerShape(4.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (veg) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
        } else {
            Canvas(modifier = Modifier.size(8.dp)) {
                val triangle = Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(triangle, color = badgeColor)
            }
        }
    }
}

@Composable
fun AddOrStepperButton(
    quantity: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    testTagPrefix: String,
    compact: Boolean = false,
    enabled: Boolean = true,
) {
    if (!enabled) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.height(36.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp),
            ) {
                Text(
                    text = "SOLD OUT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    if (quantity <= 0) {
        OutlinedButton(
            onClick = onAdd,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
            ),
            contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 18.dp, vertical = 0.dp),
            modifier = Modifier
                .height(38.dp)
                .testTag("${testTagPrefix}_add_btn"),
        ) {
            Text(
                text = "ADD",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        }
    } else {
        Surface(
            color = CrimsonPrimary,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .height(38.dp)
                .testTag("${testTagPrefix}_stepper"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRemove)
                        .testTag("${testTagPrefix}_dec_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease quantity",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = quantity.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAdd)
                        .testTag("${testTagPrefix}_inc_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase quantity",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DishArtwork(
    imageKey: DishImageKey,
    contentDescription: String,
    modifier: Modifier = Modifier,
    imageUrl: String = "",
) {
    val context = LocalContext.current
    val lowRam = remember(context) { DeviceCompatHelper.isLowRamDevice(context) }
    val lowBandwidth = remember(context) { DeviceCompatHelper.isMeteredOrSlowConnection(context) }
    val resolvedModel = remember(imageUrl, lowBandwidth, lowRam) {
        when {
            imageUrl.isBlank() -> null
            imageUrl.startsWith("http", ignoreCase = true) -> {
                DeviceCompatHelper.optimizeFoodImageUrl(
                    rawUrl = imageUrl,
                    lowBandwidth = lowBandwidth,
                    lowRam = lowRam,
                )
            }
            imageUrl.startsWith("content://") -> imageUrl
            else -> File(imageUrl).takeIf { it.exists() }
        }
    }

    if (resolvedModel != null) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(resolvedModel)
                .size(if (lowRam || lowBandwidth) 420 else 560, if (lowRam || lowBandwidth) 320 else 420)
                .precision(Precision.INEXACT)
                .crossfade(!lowRam)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            },
            error = {
                FallbackDishArtwork(
                    imageKey = imageKey,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    } else {
        FallbackDishArtwork(
            imageKey = imageKey,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

@Composable
private fun FallbackDishArtwork(
    imageKey: DishImageKey,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val drawableRes = when (imageKey) {
        DishImageKey.PIZZA -> R.drawable.img_pizza_tandoori_1797174842186
        DishImageKey.BIRYANI -> R.drawable.img_biryani_hyderabadi_1797174841436
        DishImageKey.DOSA -> R.drawable.img_dosa_masala_1797174843292
        DishImageKey.COLD_COFFEE -> R.drawable.img_cold_coffee_1797174844289
        else -> null
    }

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier) {
            when (imageKey) {
                DishImageKey.BURGER_VEG, DishImageKey.BURGER_CHICKEN -> {
                    BurgerStudioArt(spicy = imageKey == DishImageKey.BURGER_CHICKEN)
                }
                DishImageKey.BROWNIE -> {
                    BrownieStudioArt()
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun BurgerStudioArt(spicy: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val bgTop = if (spicy) Color(0xFF451A13) else Color(0xFF3E2412)
        val bgBottom = if (spicy) Color(0xFF210C08) else Color(0xFF1F120A)
        drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBottom)))

        val cx = size.width * 0.5f
        val cy = size.height * 0.56f
        val burgerW = size.width * 0.56f
        val burgerH = size.height * 0.14f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55F59E0B), Color.Transparent),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.6f,
            ),
            radius = size.minDimension * 0.6f,
            center = Offset(cx, cy),
        )
        drawOval(
            color = Color(0x70000000),
            topLeft = Offset(cx - burgerW * 0.62f, cy + burgerH * 1.45f),
            size = Size(burgerW * 1.24f, burgerH * 0.7f),
        )
        drawRoundRect(
            color = Color(0xFFD98B3A),
            topLeft = Offset(cx - burgerW * 0.48f, cy + burgerH * 0.85f),
            size = Size(burgerW * 0.96f, burgerH * 0.85f),
            cornerRadius = CornerRadius(24f, 24f),
        )
        drawRoundRect(
            color = if (spicy) Color(0xFF7C2D12) else Color(0xFF5C3317),
            topLeft = Offset(cx - burgerW * 0.52f, cy + burgerH * 0.35f),
            size = Size(burgerW * 1.04f, burgerH * 0.62f),
            cornerRadius = CornerRadius(18f, 18f),
        )
        val cheesePath = Path().apply {
            moveTo(cx - burgerW * 0.54f, cy + burgerH * 0.25f)
            lineTo(cx + burgerW * 0.54f, cy + burgerH * 0.25f)
            lineTo(cx + burgerW * 0.46f, cy + burgerH * 0.62f)
            lineTo(cx + burgerW * 0.12f, cy + burgerH * 0.45f)
            lineTo(cx - burgerW * 0.15f, cy + burgerH * 0.75f)
            lineTo(cx - burgerW * 0.48f, cy + burgerH * 0.45f)
            close()
        }
        drawPath(cheesePath, color = Color(0xFFFBBF24))
        drawRoundRect(
            color = if (spicy) Color(0xFF9A3412) else Color(0xFF6B3E1E),
            topLeft = Offset(cx - burgerW * 0.50f, cy - burgerH * 0.28f),
            size = Size(burgerW * 1.0f, burgerH * 0.58f),
            cornerRadius = CornerRadius(16f, 16f),
        )
        drawRoundRect(
            color = Color(0xFF22C55E),
            topLeft = Offset(cx - burgerW * 0.54f, cy - burgerH * 0.52f),
            size = Size(burgerW * 1.08f, burgerH * 0.35f),
            cornerRadius = CornerRadius(16f, 16f),
        )
        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(cx - burgerW * 0.44f, cy - burgerH * 0.76f),
            size = Size(burgerW * 0.88f, burgerH * 0.28f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawArc(
            brush = Brush.verticalGradient(listOf(Color(0xFFF5A642), Color(0xFFC87424))),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - burgerW * 0.50f, cy - burgerH * 2.1f),
            size = Size(burgerW, burgerH * 2.75f),
        )
        val seedColor = Color(0xFFFFF4D6)
        listOf(
            Offset(cx - burgerW * 0.22f, cy - burgerH * 1.35f),
            Offset(cx + burgerW * 0.02f, cy - burgerH * 1.55f),
            Offset(cx + burgerW * 0.24f, cy - burgerH * 1.25f),
            Offset(cx - burgerW * 0.08f, cy - burgerH * 1.15f),
            Offset(cx + burgerW * 0.14f, cy - burgerH * 1.05f),
        ).forEach { pos ->
            drawOval(
                color = seedColor,
                topLeft = pos,
                size = Size(burgerW * 0.055f, burgerH * 0.18f),
            )
        }
    }
}

@Composable
private fun BrownieStudioArt() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF3A1E15), Color(0xFF1A0C08))
            )
        )
        val cx = size.width * 0.5f
        val cy = size.height * 0.55f
        val blockW = size.width * 0.52f
        val blockH = size.height * 0.42f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x45D97706), Color.Transparent),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.6f,
            ),
            radius = size.minDimension * 0.6f,
            center = Offset(cx, cy),
        )
        drawOval(
            color = Color(0xFF2B211E),
            topLeft = Offset(cx - blockW * 0.72f, cy + blockH * 0.18f),
            size = Size(blockW * 1.44f, blockH * 0.62f),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF5A2B18), Color(0xFF2D1209))),
            topLeft = Offset(cx - blockW * 0.5f, cy - blockH * 0.45f),
            size = Size(blockW, blockH * 0.92f),
            cornerRadius = CornerRadius(18f, 18f),
        )
        drawRoundRect(
            color = Color(0xFF6B341E),
            topLeft = Offset(cx - blockW * 0.48f, cy - blockH * 0.48f),
            size = Size(blockW * 0.96f, blockH * 0.28f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        val dripPath = Path().apply {
            moveTo(cx - blockW * 0.42f, cy - blockH * 0.35f)
            lineTo(cx + blockW * 0.42f, cy - blockH * 0.35f)
            lineTo(cx + blockW * 0.36f, cy + blockH * 0.12f)
            lineTo(cx + blockW * 0.16f, cy - blockH * 0.08f)
            lineTo(cx, cy + blockH * 0.25f)
            lineTo(cx - blockW * 0.18f, cy - blockH * 0.05f)
            lineTo(cx - blockW * 0.36f, cy + blockH * 0.15f)
            close()
        }
        drawPath(dripPath, color = Color(0xFF240D05))

        val walnutColor = Color(0xFFD6A06B)
        listOf(
            Offset(cx - blockW * 0.24f, cy - blockH * 0.36f),
            Offset(cx + blockW * 0.12f, cy - blockH * 0.34f),
            Offset(cx - blockW * 0.04f, cy - blockH * 0.28f),
        ).forEach { pos ->
            drawCircle(color = walnutColor, radius = size.minDimension * 0.032f, center = pos)
        }
    }
}

@Composable
fun FloatingCartBar(
    itemCount: Int,
    totalAmount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = itemCount > 0,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = CrimsonPrimary,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(onClick = onClick)
                .testTag("floating_view_cart_bar"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = "Cart items",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "$itemCount ${if (itemCount == 1) "ITEM" else "ITEMS"}  •  ₹$totalAmount",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "AMC Engineering College • Self pickup",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View Cart",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open cart",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CampusSelectorDialog(
    currentCampus: String,
    onSelectCampus: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "AMC Engineering College Outlets",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CanteenCatalog.campusOutlets.forEach { outlet ->
                    val selected = outlet == currentCampus
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCampus(outlet)
                                onDismiss()
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = outlet,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun NotificationsDialog(
    activeOrders: List<CanteenOrder>,
    onTrackOrder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "AMC Canteen Alerts",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (activeOrders.isNotEmpty()) {
                    activeOrders.take(3).forEach { order ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onTrackOrder(order.id)
                                    onDismiss()
                                },
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${order.tokenNumber} • ${order.orderStatus.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${order.orderStatus.bannerText} (${order.counterName})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "50% OFF Today with CAMPUS50",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Save up to ₹50 on AMC Engineering College canteen orders above ₹149.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Express Pickup Active",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Dakshin Express & AMC Brew House average 5 min wait right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
            ) {
                Text("Got it")
            }
        },
    )
}
