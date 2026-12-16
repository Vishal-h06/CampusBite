package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

enum class ToastType {
    SUCCESS,
    ERROR,
    INFO,
    WARNING,
}

data class AppToastNotification(
    val id: String,
    val message: String,
    val type: ToastType,
)

object ToastClassifier {
    fun inferType(message: String): ToastType {
        val lower = message.lowercase()
        return when {
            lower.contains("failed") ||
                lower.contains("invalid") ||
                lower.contains("incorrect") ||
                lower.contains("error") ||
                lower.contains("unable") ||
                lower.contains("could not") ||
                lower.contains("do not match") -> ToastType.ERROR

            lower.contains("cancelled") ||
                lower.contains("sold out") ||
                lower.contains("unavailable") ||
                lower.contains("no longer") ||
                lower.contains("expired") ||
                lower.contains("warning") -> ToastType.WARNING

            lower.contains("saved") ||
                lower.contains("uploaded") ||
                lower.contains("confirmed") ||
                lower.contains("completed") ||
                lower.contains("applied") ||
                lower.contains("signed in") ||
                lower.contains("updated") ||
                lower.contains("added") ||
                lower.contains("ready for pickup") ||
                lower.contains("deleted") ||
                lower.contains("marked available") ||
                lower.contains("success") -> ToastType.SUCCESS

            else -> ToastType.INFO
        }
    }
}

private data class ToastPalette(
    val containerColor: Color,
    val borderColor: Color,
    val contentColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
)

private fun paletteFor(type: ToastType): ToastPalette = when (type) {
    ToastType.SUCCESS -> ToastPalette(
        containerColor = Color(0xFF15803D),
        borderColor = Color(0xFF4ADE80),
        contentColor = Color.White,
        icon = Icons.Rounded.CheckCircle,
        label = "Success",
    )
    ToastType.ERROR -> ToastPalette(
        containerColor = Color(0xFFB91C1C),
        borderColor = Color(0xFFFCA5A5),
        contentColor = Color.White,
        icon = Icons.Rounded.ErrorOutline,
        label = "Error",
    )
    ToastType.WARNING -> ToastPalette(
        containerColor = Color(0xFFB45309),
        borderColor = Color(0xFFFCD34D),
        contentColor = Color.White,
        icon = Icons.Rounded.WarningAmber,
        label = "Warning",
    )
    ToastType.INFO -> ToastPalette(
        containerColor = Color(0xFF1D4ED8),
        borderColor = Color(0xFF93C5FD),
        contentColor = Color.White,
        icon = Icons.Rounded.Info,
        label = "Info",
    )
}

/**
 * Global non-blocking top-right toast notification container.
 * Renders stacked, color-coded cards in the upper-right safe area without covering
 * forms, bottom action bars, or center screen content.
 */
@Composable
fun TopRightToastHost(
    notifications: List<AppToastNotification>,
    onDismiss: (String) -> Unit,
    autoDismissMillis: Long = 3500L,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(100f),
    ) {
        val isWide = maxWidth >= 600.dp
        val maxToastWidth = if (isWide) 380.dp else 310.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 10.dp, end = 12.dp, start = 16.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 220.dp, max = maxToastWidth),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                notifications.forEach { toast ->
                    key(toast.id) {
                        ToastNotificationCard(
                            toast = toast,
                            autoDismissMillis = autoDismissMillis,
                            onDismiss = { onDismiss(toast.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToastNotificationCard(
    toast: AppToastNotification,
    autoDismissMillis: Long,
    onDismiss: () -> Unit,
) {
    var visible by remember(toast.id) { mutableStateOf(false) }
    val palette = paletteFor(toast.type)

    LaunchedEffect(toast.id) {
        visible = true
        delay(autoDismissMillis)
        visible = false
        delay(240L)
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(),
    ) {
        Surface(
            color = palette.containerColor,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.65f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("top_right_toast_${toast.type.name.lowercase()}"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = palette.icon,
                    contentDescription = palette.label,
                    tint = palette.contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = toast.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.contentColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("toast_close_button_${toast.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = palette.contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
