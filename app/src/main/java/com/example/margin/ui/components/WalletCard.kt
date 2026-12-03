package com.example.margin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.Wallet
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular

@Composable
fun WalletTrackingCard(
    wallet: Wallet,
    currencyCode: String,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = cardPalette(wallet.style, MarginThemeTokens.colors.isDark)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .height(194.dp)
            .marginGlass(
                shape = shape,
                tintColor = palette.baseTint,
                borderColor = palette.borderTint,
                highlightColor = palette.highlightTint,
            )
            .clickable(onClick = onClick)
    ) {
        // Subtle editorial topographic wave texture inside the card
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(palette.gradientStart, palette.gradientEnd),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
            )
            val strokeColor = palette.accentColor.copy(alpha = 0.14f)
            for (i in 0..4) {
                val offset = i * 26f
                val path = Path().apply {
                    moveTo(size.width * 0.35f + offset, -20f)
                    cubicTo(
                        size.width * 0.55f + offset,
                        size.height * 0.35f,
                        size.width * 0.2f + offset,
                        size.height * 0.72f,
                        size.width * 0.85f + offset,
                        size.height + 20f,
                    )
                }
                drawPath(path = path, color = strokeColor, style = Stroke(width = 1.5f))
            }
            drawCircle(
                color = palette.accentColor.copy(alpha = 0.08f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.12f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: Margin wordmark + typographic bank/provider monogram
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Margin",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = palette.textPrimary.copy(alpha = 0.92f),
                    )
                    if (wallet.isArchived) {
                        Text(
                            text = "ARCHIVED",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                ProviderMonogramBadge(
                    code = wallet.badgeText,
                    accentColor = palette.accentColor,
                    textColor = palette.textPrimary,
                )
            }

            // Middle row: Chip illustration + subtle wallet descriptor
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VirtualCardChip(accentColor = palette.accentColor)
                Text(
                    text = wallet.subtitleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Bottom row: Wallet name + live balance (NO card numbers, CVV, or expiry)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = MoneyFormatter.format(
                        amountMinor = wallet.currentBalanceMinor,
                        currencyCode = currencyCode,
                        masked = hideBalances,
                    ),
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ProviderMonogramBadge(
    code: String,
    accentColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.18f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = code.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = textColor,
        )
    }
}

@Composable
private fun VirtualCardChip(accentColor: Color) {
    Canvas(modifier = Modifier.size(width = 34.dp, height = 24.dp)) {
        drawRoundRect(
            color = accentColor.copy(alpha = 0.35f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.72f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx()),
        )
        val midY = size.height / 2f
        val leftX = size.width * 0.34f
        val rightX = size.width * 0.66f
        drawLine(accentColor.copy(alpha = 0.65f), Offset(0f, midY), Offset(leftX, midY), 1.dp.toPx())
        drawLine(accentColor.copy(alpha = 0.65f), Offset(rightX, midY), Offset(size.width, midY), 1.dp.toPx())
        drawRoundRect(
            color = accentColor.copy(alpha = 0.65f),
            topLeft = Offset(leftX, size.height * 0.22f),
            size = Size(rightX - leftX, size.height * 0.56f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

private data class WalletCardPalette(
    val baseTint: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val accentColor: Color,
    val borderTint: Color,
    val highlightTint: Color,
    val textPrimary: Color,
    val textSecondary: Color,
)

private fun cardPalette(style: WalletCardStyle, isDark: Boolean): WalletCardPalette {
    val white = Color(0xFFF2EFE8)
    val mutedWhite = Color(0xFFB5C2BA)
    return when (style) {
        WalletCardStyle.DEEP_PINE -> WalletCardPalette(
            baseTint = Color(0xCC162A22),
            gradientStart = Color(0xB81B362B),
            gradientEnd = Color(0xD90E1B16),
            accentColor = Color(0xFF9DB8A3),
            borderTint = Color(0x389DB8A3),
            highlightTint = Color(0x1FF2EFE8),
            textPrimary = white,
            textSecondary = mutedWhite,
        )
        WalletCardStyle.SAGE_SLATE -> WalletCardPalette(
            baseTint = Color(0xCC1D2926),
            gradientStart = Color(0xBF283B36),
            gradientEnd = Color(0xD9151E1B),
            accentColor = Color(0xFFA7C4B5),
            borderTint = Color(0x33FFFFFF),
            highlightTint = Color(0x1CF2EFE8),
            textPrimary = white,
            textSecondary = mutedWhite,
        )
        WalletCardStyle.WARM_GOLD -> WalletCardPalette(
            baseTint = Color(0xCC262116),
            gradientStart = Color(0xBF3A301C),
            gradientEnd = Color(0xD9191610),
            accentColor = Color(0xFFD4B36A),
            borderTint = Color(0x40D4B36A),
            highlightTint = Color(0x1FD4B36A),
            textPrimary = white,
            textSecondary = Color(0xFFCDC1A7),
        )
        WalletCardStyle.CHARCOAL_MINT -> WalletCardPalette(
            baseTint = Color(0xCC161C1B),
            gradientStart = Color(0xBF1E2825),
            gradientEnd = Color(0xE00E1311),
            accentColor = Color(0xFF8BB5B0),
            borderTint = Color(0x338BB5B0),
            highlightTint = Color(0x1AFFFFFF),
            textPrimary = white,
            textSecondary = mutedWhite,
        )
        WalletCardStyle.FOREST_BRONZE -> if (isDark) {
            WalletCardPalette(
                baseTint = Color(0xCC1E261F),
                gradientStart = Color(0xBF273529),
                gradientEnd = Color(0xD9141A15),
                accentColor = Color(0xFFC9A66B),
                borderTint = Color(0x38C9A66B),
                highlightTint = Color(0x1AE5D2AC),
                textPrimary = white,
                textSecondary = Color(0xFFC5C2B4),
            )
        } else {
            WalletCardPalette(
                baseTint = Color(0xD41F4D3A),
                gradientStart = Color(0xCC255943),
                gradientEnd = Color(0xE0163729),
                accentColor = Color(0xFFD4B36A),
                borderTint = Color(0x38D4B36A),
                highlightTint = Color(0x24FFFFFF),
                textPrimary = Color(0xFFF7F5EF),
                textSecondary = Color(0xFFD2DDD5),
            )
        }
    }
}
