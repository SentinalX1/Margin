package com.example.margin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.Wallet
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular

@Composable
fun WalletTrackingCard(
    wallet: Wallet,
    currencyCode: String,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = cardPalette(wallet.style)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .height(if (compact) 168.dp else 192.dp)
            .marginGlass(
                shape = shape,
                tintColor = palette.baseTint,
                borderColor = palette.borderTint,
                highlightColor = palette.highlightTint,
            )
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(palette.gradientStart, palette.gradientEnd),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
            )
            drawWalletCardArt(wallet.style, palette.accentColor)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = if (compact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: Provider/account title (replacing repetitive "Margin") + consistent badge pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = wallet.subtitleLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = palette.textPrimary.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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

            // Middle row: Chip illustration + wallet nickname
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VirtualCardChip(accentColor = palette.accentColor)
                Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Bottom row: Balance + clean account role subtitle
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = MoneyFormatter.format(
                        amountMinor = wallet.currentBalanceMinor,
                        currencyCode = currencyCode,
                        masked = hideBalances,
                    ),
                    style = MaterialTheme.typography.headlineMedium.tabular().copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    Text(
                        text = wallet.roleLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawWalletCardArt(style: WalletCardStyle, accentColor: Color) {
    val stroke = accentColor.copy(alpha = 0.18f)
    when (style) {
        // Topographic contour lines on the right
        WalletCardStyle.DEEP_PINE -> {
            for (i in 0..5) {
                val offset = i * 22f
                val path = Path().apply {
                    moveTo(size.width * 0.48f + offset, -20f)
                    cubicTo(
                        size.width * 0.65f + offset,
                        size.height * 0.32f,
                        size.width * 0.42f + offset,
                        size.height * 0.68f,
                        size.width * 0.88f + offset,
                        size.height + 20f,
                    )
                }
                drawPath(path = path, color = stroke, style = Stroke(width = 1.4f))
            }
            drawCircle(
                color = accentColor.copy(alpha = 0.10f),
                radius = size.height * 0.55f,
                center = Offset(size.width * 0.92f, size.height * 0.16f),
            )
        }
        // Intersecting orbital arcs on the right
        WalletCardStyle.SAGE_SLATE -> {
            drawCircle(
                color = accentColor.copy(alpha = 0.08f),
                radius = size.height * 0.72f,
                center = Offset(size.width * 0.88f, size.height * 0.30f),
            )
            drawCircle(
                color = stroke,
                radius = size.height * 0.68f,
                center = Offset(size.width * 0.84f, size.height * 0.28f),
                style = Stroke(width = 1.5f),
            )
            drawCircle(
                color = stroke,
                radius = size.height * 0.52f,
                center = Offset(size.width * 0.68f, size.height * 0.85f),
                style = Stroke(width = 1.4f),
            )
        }
        // Flowing diagonal ribbon mesh on the right
        WalletCardStyle.WARM_GOLD -> {
            for (i in 0..7) {
                val shift = i * 11f
                val path = Path().apply {
                    moveTo(size.width * 0.42f, -10f + shift * 0.4f)
                    cubicTo(
                        size.width * 0.68f,
                        size.height * 0.55f - shift * 0.3f,
                        size.width * 0.78f,
                        size.height * 0.42f + shift * 0.5f,
                        size.width + 20f,
                        size.height * 0.82f - shift * 0.4f,
                    )
                }
                drawPath(path = path, color = accentColor.copy(alpha = 0.14f), style = Stroke(width = 1.2f))
            }
        }
        // Vertical & radial prism ribs on the right
        WalletCardStyle.CHARCOAL_MINT -> {
            for (i in 0..9) {
                val x = size.width * 0.56f + i * 16f
                drawLine(
                    color = accentColor.copy(alpha = (0.16f - i * 0.01f).coerceAtLeast(0.04f)),
                    start = Offset(x, -10f),
                    end = Offset(x - 28f, size.height + 10f),
                    strokeWidth = 1.3f,
                )
            }
            drawCircle(
                color = accentColor.copy(alpha = 0.10f),
                radius = size.height * 0.50f,
                center = Offset(size.width * 0.90f, size.height * 0.80f),
            )
        }
        // Concentric radar rings on the right
        WalletCardStyle.FOREST_BRONZE -> {
            val center = Offset(size.width * 0.88f, size.height * 0.50f)
            for (i in 1..4) {
                drawCircle(
                    color = stroke,
                    radius = size.height * (0.24f * i),
                    center = center,
                    style = Stroke(width = 1.3f),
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
            .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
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
            color = accentColor.copy(alpha = 0.32f),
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

private fun cardPalette(style: WalletCardStyle): WalletCardPalette {
    val white = Color(0xFFF5F3EC)
    val mutedWhite = Color(0xFFD0DAD4)
    return when (style) {
        // Emerald Forest
        WalletCardStyle.DEEP_PINE -> WalletCardPalette(
            baseTint = Color(0xE0144432),
            gradientStart = Color(0xEB154A36),
            gradientEnd = Color(0xF5256B4E),
            accentColor = Color(0xFFA7D3B8),
            borderTint = Color(0x3DA7D3B8),
            highlightTint = Color(0x22FFFFFF),
            textPrimary = white,
            textSecondary = mutedWhite,
        )
        // Midnight Indigo
        WalletCardStyle.SAGE_SLATE -> WalletCardPalette(
            baseTint = Color(0xE021224F),
            gradientStart = Color(0xEB1E2252),
            gradientEnd = Color(0xF53B2F6E),
            accentColor = Color(0xFFB4B6F0),
            borderTint = Color(0x3DB4B6F0),
            highlightTint = Color(0x20FFFFFF),
            textPrimary = white,
            textSecondary = Color(0xFFC9CBEB),
        )
        // Amber Bronze
        WalletCardStyle.WARM_GOLD -> WalletCardPalette(
            baseTint = Color(0xE06E4618),
            gradientStart = Color(0xEB6B4417),
            gradientEnd = Color(0xF5A86E29),
            accentColor = Color(0xFFF0CA8A),
            borderTint = Color(0x45F0CA8A),
            highlightTint = Color(0x22FFF3DB),
            textPrimary = white,
            textSecondary = Color(0xFFEBD9BE),
        )
        // Ocean Teal
        WalletCardStyle.CHARCOAL_MINT -> WalletCardPalette(
            baseTint = Color(0xE00E4B5A),
            gradientStart = Color(0xEB0D4B59),
            gradientEnd = Color(0xF51A798A),
            accentColor = Color(0xFF93DCE6),
            borderTint = Color(0x3D93DCE6),
            highlightTint = Color(0x22FFFFFF),
            textPrimary = white,
            textSecondary = Color(0xFFC4E4E8),
        )
        // Obsidian Charcoal
        WalletCardStyle.FOREST_BRONZE -> WalletCardPalette(
            baseTint = Color(0xE6181F1D),
            gradientStart = Color(0xF0171D1B),
            gradientEnd = Color(0xF52A3531),
            accentColor = Color(0xFF9DB8A3),
            borderTint = Color(0x33FFFFFF),
            highlightTint = Color(0x1CFFFFFF),
            textPrimary = white,
            textSecondary = mutedWhite,
        )
    }
}
