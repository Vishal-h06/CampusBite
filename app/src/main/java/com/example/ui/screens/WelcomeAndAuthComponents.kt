package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Exact brand palette matching uploaded AMC Education logo (#00184D) & vibrant CampusBite red
internal val AmcNavyExact = Color(0xFF00184D)
internal val AmcNavyDeep = Color(0xFF050D26)
internal val AmcBlackBottom = Color(0xFF06080E)
internal val AmcAccentRed = Color(0xFFE5092B)
internal val AmcBrightRed = Color(0xFFFF1E3C)
internal val AmcCurveRedDark = Color(0xFFA80B26)
internal val AmcFieldSurface = Color(0xFF131B31)
internal val AmcFieldBorder = Color(0xFF334369)
internal val AmcMutedText = Color(0xFFB3C0DB)

/**
 * Full-screen deep navy-to-black gradient backdrop with sweeping bright red corner curves
 * matching the CampusBite Welcome, Login, and Sign Up reference design.
 */
@Composable
fun AmcAuthBackground(
    showTopLeftCurve: Boolean,
    showBottomRightCurve: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to AmcNavyExact,
                        0.34f to AmcNavyExact,
                        0.66f to AmcNavyDeep,
                        1.0f to AmcBlackBottom,
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (showTopLeftCurve) {
                val topOuter = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.45f, 0f)
                    cubicTo(
                        w * 0.36f, h * 0.085f,
                        w * 0.19f, h * 0.165f,
                        0f, h * 0.215f,
                    )
                    close()
                }
                drawPath(
                    path = topOuter,
                    brush = Brush.linearGradient(
                        colors = listOf(AmcBrightRed.copy(alpha = 0.32f), Color.Transparent),
                    ),
                )

                val topMain = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.37f, 0f)
                    cubicTo(
                        w * 0.29f, h * 0.075f,
                        w * 0.15f, h * 0.135f,
                        0f, h * 0.175f,
                    )
                    close()
                }
                drawPath(
                    path = topMain,
                    brush = Brush.linearGradient(
                        colors = listOf(AmcBrightRed, AmcAccentRed, AmcCurveRedDark),
                    ),
                )
            }

            if (showBottomRightCurve) {
                val bottomOuter = Path().apply {
                    moveTo(w, h)
                    lineTo(w * 0.44f, h)
                    cubicTo(
                        w * 0.57f, h * 0.915f,
                        w * 0.80f, h * 0.835f,
                        w, h * 0.765f,
                    )
                    close()
                }
                drawPath(
                    path = bottomOuter,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, AmcBrightRed.copy(alpha = 0.30f)),
                    ),
                )

                val bottomMain = Path().apply {
                    moveTo(w, h)
                    lineTo(w * 0.52f, h)
                    cubicTo(
                        w * 0.64f, h * 0.93f,
                        w * 0.84f, h * 0.86f,
                        w, h * 0.805f,
                    )
                    close()
                }
                drawPath(
                    path = bottomMain,
                    brush = Brush.linearGradient(
                        colors = listOf(AmcCurveRedDark, AmcAccentRed, AmcBrightRed),
                    ),
                )
            }
        }

        content()
    }
}

/**
 * Displays the exact uploaded AMC Education college logo preserving its original 1:1 proportions
 * via ContentScale.Fit with zero cropping, distortion, or recoloring.
 */
@Composable
fun AmcEducationLogo(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_amc_education_logo),
        contentDescription = "AMC Education official logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/**
 * Displays the exact original CampusBite red rounded-square icon (R.drawable.img_app_icon_clean)
 * beside the prominent "Campus" (white) + "Bite" (bright red) wordmark.
 */
@Composable
fun CampusBiteBrandLockup(
    fontSize: TextUnit = 36.sp,
    iconSize: Dp = 40.dp,
    showIconBadge: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (showIconBadge) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFFBC1526))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_clean),
                    contentDescription = "CampusBite original app logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                ) {
                    append("Campus")
                }
                withStyle(
                    SpanStyle(
                        color = AmcBrightRed,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                ) {
                    append("Bite")
                }
            },
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = fontSize,
                letterSpacing = (-0.7).sp,
            ),
        )
    }
}

/**
 * Crisp authentic 4-color Google "G" emblem inside a clean white circle.
 */
@Composable
fun GoogleBrandCircleBadge(
    size: Dp = 26.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.White,
        shape = CircleShape,
        modifier = modifier.size(size),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
        ) {
            val strokeWidth = this.size.minDimension * 0.22f
            val inset = strokeWidth / 2f
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Red top-left arc
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = 215f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
            // Yellow left arc
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 140f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
            // Green bottom arc
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 40f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
            // Blue right-lower arc
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -10f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
            // Blue horizontal crossbar of the "G"
            val cy = this.size.height * 0.5f
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(this.size.width * 0.52f, cy),
                end = Offset(this.size.width - inset * 0.4f, cy),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Butt,
            )
        }
    }
}

@Composable
fun AuthInlineErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = AmcAccentRed.copy(alpha = 0.20f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AmcBrightRed.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = Color(0xFFFFD8DF),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
fun amcAuthTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = AmcFieldSurface,
    unfocusedContainerColor = AmcFieldSurface,
    focusedBorderColor = AmcBrightRed,
    unfocusedBorderColor = AmcFieldBorder,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = AmcBrightRed,
    focusedLeadingIconColor = AmcBrightRed,
    unfocusedLeadingIconColor = AmcMutedText,
    focusedTrailingIconColor = Color.White,
    unfocusedTrailingIconColor = AmcMutedText,
    focusedPlaceholderColor = AmcMutedText.copy(alpha = 0.78f),
    unfocusedPlaceholderColor = AmcMutedText.copy(alpha = 0.78f),
    focusedLabelColor = Color(0xFFFFB8C6),
    unfocusedLabelColor = AmcMutedText,
)
