package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CanteenCatalog
import com.example.data.DishImageKey
import com.example.data.PromoCoupon
import com.example.ui.theme.AmberBadge
import com.example.ui.theme.CrimsonPrimary
import kotlinx.coroutines.delay

private data class PromoBannerSlide(
    val id: String,
    val tag: String,
    val discountHeadline: String,
    val subheadline: String,
    val ctaLabel: String,
    val imageUrl: String,
    val fallbackKey: DishImageKey,
    val coupon: PromoCoupon?,
)

private val PROMO_BANNER_SLIDES = listOf(
    PromoBannerSlide(
        id = "campus50_slide",
        tag = "AMC STUDENT EXCLUSIVE",
        discountHeadline = "50% OFF UPTO ₹50",
        subheadline = "Use code CAMPUS50 on orders above ₹149 • Hot stone-baked pizzas & combos",
        ctaLabel = "Order Now",
        imageUrl = "https://images.unsplash.com/photo-1604382354936-07c5d9983bd3?auto=format&fit=crop&w=960&q=80",
        fallbackKey = DishImageKey.PIZZA,
        coupon = CanteenCatalog.coupons.firstOrNull { it.code == "CAMPUS50" },
    ),
    PromoBannerSlide(
        id = "hostel30_slide",
        tag = "LECTURE BREAK FEAST",
        discountHeadline = "FLAT ₹30 OFF",
        subheadline = "Use code HOSTEL30 above ₹99 • Dum biryani, north Indian bowls & rolls",
        ctaLabel = "Order Now",
        imageUrl = "https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=960&q=80",
        fallbackKey = DishImageKey.BIRYANI,
        coupon = CanteenCatalog.coupons.firstOrNull { it.code == "HOSTEL30" },
    ),
    PromoBannerSlide(
        id = "amc20_slide",
        tag = "EVENING SNACK RUSH",
        discountHeadline = "₹20 OFF SNACKS",
        subheadline = "Use code AMC20 above ₹75 • Crispy burgers, fries, momos & masala chai",
        ctaLabel = "Order Now",
        imageUrl = "https://images.unsplash.com/photo-1476224203421-9ac39bcb3327?auto=format&fit=crop&w=960&q=80",
        fallbackKey = DishImageKey.BURGER_VEG,
        coupon = CanteenCatalog.coupons.firstOrNull { it.code == "AMC20" },
    ),
    PromoBannerSlide(
        id = "under99_slide",
        tag = "ZERO PACKAGING FEE",
        discountHeadline = "MEALS UNDER ₹99",
        subheadline = "Express 5–10 min counter pickup across AMC Engineering College outlets",
        ctaLabel = "Explore Deals",
        imageUrl = "https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=960&q=80",
        fallbackKey = DishImageKey.DOSA,
        coupon = null,
    ),
)

@Composable
fun PromoBannerCarousel(
    onPromoCouponClick: (PromoCoupon) -> Unit,
    onExploreBudgetMeals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { PROMO_BANNER_SLIDES.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    // Smooth auto-sliding every 4 seconds (pauses while user drags)
    LaunchedEffect(pagerState, isDragged) {
        if (!isDragged) {
            while (true) {
                delay(4000L)
                val nextPage = (pagerState.currentPage + 1) % PROMO_BANNER_SLIDES.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("promo_banner_pager"),
        ) { page ->
            val slide = PROMO_BANNER_SLIDES[page]
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DishArtwork(
                        imageKey = slide.fallbackKey,
                        imageUrl = slide.imageUrl,
                        contentDescription = slide.discountHeadline,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Deep editorial dark-crimson gradient scrim for crisp contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xF20D0A0B),
                                        Color(0xD91A090D),
                                        Color(0x55120B0D),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            color = AmberBadge,
                            shape = RoundedCornerShape(7.dp),
                        ) {
                            Text(
                                text = slide.tag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = Color(0xFF1A1100),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = slide.discountHeadline,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    lineHeight = 28.sp,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = Color.White,
                            )
                            Text(
                                text = slide.subheadline,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(0.78f),
                            )
                        }

                        Button(
                            onClick = {
                                if (slide.coupon != null) {
                                    onPromoCouponClick(slide.coupon)
                                } else {
                                    onExploreBudgetMeals()
                                }
                            },
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonPrimary,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("promo_order_now_${slide.id}"),
                        ) {
                            Text(
                                text = slide.ctaLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        // Animated Page Indicator Dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(PROMO_BANNER_SLIDES.size) { index ->
                val isSelected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 22.dp else 7.dp,
                    label = "promo_dot_width",
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    label = "promo_dot_color",
                )
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}
