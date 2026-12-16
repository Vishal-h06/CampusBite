package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DishImageKey
import com.example.ui.components.DishArtwork

private const val WELCOME_BURGER_FRIES_URL =
    "https://images.unsplash.com/photo-1561758033-d89a9ad46330?auto=format&fit=crop&w=720&q=82"
private const val WELCOME_COLD_DRINK_URL =
    "https://images.unsplash.com/photo-1622483767028-3f66f32aef97?auto=format&fit=crop&w=720&q=82"

/**
 * Screen 1 — CampusBite Welcome / Splash Screen for AMC Engineering College.
 * Matches reference proportions with large AMC Education emblem, prominent CampusBite branding
 * with original fork-and-knife icon, wide full-bleed food feast hero (pizza, burger, fries,
 * cold drinks), bright red Get Started button, 4-color Google & College Login buttons,
 * red corner curves, and AMC Education footer.
 */
@Composable
fun WelcomeScreen(
    isGoogleLoading: Boolean,
    errorMessage: String?,
    onGetStartedClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onCollegeLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AmcAuthBackground(
        showTopLeftCurve = true,
        showBottomRightCurve = true,
        modifier = modifier.testTag("welcome_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Prominent exact uploaded AMC Education logo
                AmcEducationLogo(
                    size = 148.dp,
                    modifier = Modifier.testTag("welcome_amc_logo"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Larger CampusBite branding with exact original red rounded-square icon
                CampusBiteBrandLockup(
                    fontSize = 38.sp,
                    iconSize = 42.dp,
                    showIconBadge = true,
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = "Your Campus, Your Canteen",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        letterSpacing = 0.25.sp,
                    ),
                    color = Color(0xFFE0E8F8),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Larger, wider food feast photography showing Pizza, Burger, Fries & Cold Drinks
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp)
                        .testTag("welcome_food_hero_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = AmcFieldSurface),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.18f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            // Left panel: Fresh wood-fired Pizza (instant bundled high-res photo)
                            Image(
                                painter = painterResource(id = R.drawable.img_pizza_tandoori_1797174842186),
                                contentDescription = "Fresh hot campus pizza",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1.22f)
                                    .fillMaxHeight(),
                            )
                            // Right stacked panels: Burger + Crispy Fries (top) & Chilled Cold Drink (bottom)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                DishArtwork(
                                    imageKey = DishImageKey.BURGER_VEG,
                                    imageUrl = WELCOME_BURGER_FRIES_URL,
                                    contentDescription = "Juicy burger with crispy golden french fries",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1.08f),
                                )
                                DishArtwork(
                                    imageKey = DishImageKey.COLD_COFFEE,
                                    imageUrl = WELCOME_COLD_DRINK_URL,
                                    contentDescription = "Chilled cold drink and campus beverages",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.92f),
                                )
                            }
                        }

                        // Subtle bottom dark scrim for crisp readability
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.62f to Color.Transparent,
                                            1.0f to Color(0xD906080E),
                                        ),
                                    ),
                                ),
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = AmcBrightRed.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(9.dp),
                            ) {
                                Text(
                                    text = "PIZZA • BURGERS • FRIES • COLD DRINKS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.5.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AuthInlineErrorBanner(
                        message = errorMessage,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bright red rounded "Get Started" CTA with white bold text and arrow
                Button(
                    onClick = onGetStartedClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmcBrightRed,
                        contentColor = Color.White,
                        disabledContainerColor = AmcAccentRed,
                        disabledContentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("welcome_get_started_button"),
                ) {
                    Text(
                        text = "Get Started",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.2.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Or sign in quickly with",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                    ),
                    color = AmcMutedText,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Social & College Sign-In Buttons: Google (with 4-color logo) + College Login (with graduation cap)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onGoogleSignInClick,
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.22f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AmcFieldSurface,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("welcome_google_signin_button"),
                    ) {
                        GoogleBrandCircleBadge(size = 24.dp)
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = if (isGoogleLoading) "Connecting..." else "Google",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onCollegeLoginClick,
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.22f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AmcFieldSurface,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("welcome_college_login_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "College login",
                            tint = AmcBrightRed,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "College Login",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer tightly aligned without excess empty gap
                Text(
                    text = "Powered by AMC Education ❤️",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = Color(0xFFDCE4F5),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .testTag("welcome_footer_text"),
                )
            }
        }
    }
}
