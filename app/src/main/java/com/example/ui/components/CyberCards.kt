package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AegisCardBackground
import com.example.ui.theme.AegisCardBorder
import com.example.ui.theme.AegisChampagneGold
import com.example.ui.theme.AegisChampagneSoft
import com.example.ui.theme.AegisElectricBlue
import com.example.ui.theme.AegisEmeraldBorder
import com.example.ui.theme.AegisEmeraldBright
import com.example.ui.theme.AegisEmeraldSoft
import com.example.ui.theme.AegisEmeraldSurface
import com.example.ui.theme.AegisEmeraldTeal
import com.example.ui.theme.AegisGoldBorder
import com.example.ui.theme.AegisGoldBright
import com.example.ui.theme.AegisGoldDeepTint
import com.example.ui.theme.AegisIndigo
import com.example.ui.theme.AegisIndigoBorder
import com.example.ui.theme.AegisIndigoBright
import com.example.ui.theme.AegisIndigoSoft
import com.example.ui.theme.AegisIndigoSurface
import com.example.ui.theme.AegisLavenderBorder
import com.example.ui.theme.AegisLavenderLight
import com.example.ui.theme.AegisLavenderSoft
import com.example.ui.theme.AegisLavenderSurface
import com.example.ui.theme.AegisOnPrimaryWhite
import com.example.ui.theme.AegisPrimaryCyan
import com.example.ui.theme.AegisPurple
import com.example.ui.theme.AegisSecondaryBackground
import com.example.ui.theme.AegisSkySoft
import com.example.ui.theme.AegisTextMuted
import com.example.ui.theme.AegisTextPrimary
import com.example.ui.theme.AegisTextSecondary
import com.example.ui.theme.AegisVoidBackground
import com.example.ui.theme.ClassicalBodyFont
import com.example.ui.theme.ClassicalDisplayFont

enum class CyberCardTone {
    SKY,
    LAVENDER,
    GOLD,
    EMERALD,
    INDIGO,
    HERO
}

/**
 * Clean slate-white application canvas for crisp readability and calm visual hierarchy.
 */
@Composable
fun SheildlenzBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AegisVoidBackground),
        content = content
    )
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AegisCardBorder,
    tone: CyberCardTone? = null,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedTone = tone ?: when {
        borderColor == AegisChampagneGold || borderColor == AegisGoldBorder -> CyberCardTone.GOLD
        borderColor == AegisEmeraldTeal || borderColor == AegisEmeraldBorder -> CyberCardTone.EMERALD
        borderColor == AegisPrimaryCyan || borderColor == AegisIndigoBorder -> CyberCardTone.INDIGO
        else -> CyberCardTone.SKY
    }

    val (surfaceColor, resolvedBorder) = remember(resolvedTone, borderColor) {
        when (resolvedTone) {
            CyberCardTone.GOLD -> AegisChampagneSoft to AegisGoldBorder
            CyberCardTone.EMERALD -> AegisEmeraldSoft to AegisEmeraldBorder
            CyberCardTone.HERO -> AegisCardBackground to AegisCardBorder
            CyberCardTone.LAVENDER -> AegisCardBackground to AegisCardBorder
            CyberCardTone.INDIGO -> AegisCardBackground to AegisCardBorder
            CyberCardTone.SKY -> {
                val safeBorder = if (borderColor == AegisCardBorder) AegisCardBorder else borderColor
                AegisCardBackground to safeBorder
            }
        }
    }

    val shape = remember { RoundedCornerShape(16.dp) }
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(surfaceColor)
        .border(BorderStroke(1.dp, resolvedBorder), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(modifier = cardModifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * Kept as a clean zero-overhead no-op in the flat Material 3 redesign so all call sites stay intact
 * without distracting animated corner glows or extra GPU overdraw.
 */
@Composable
fun Modifier.vipAnimatedCorners(
    cornerRadius: Dp = 16.dp,
    accentStart: Color = AegisPrimaryCyan,
    accentEnd: Color = AegisPrimaryCyan,
    strokeWidth: Dp = 1.dp
): Modifier = this

@Composable
fun LuxurySectionHeader(
    title: String,
    accentColor: Color = AegisTextMuted,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            color = AegisTextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ClassicalBodyFont,
            letterSpacing = 0.9.sp
        )
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = AegisPrimaryCyan,
    modifier: Modifier = Modifier,
    caption: String? = null
) {
    CyberCard(
        modifier = modifier,
        borderColor = AegisCardBorder,
        tone = CyberCardTone.SKY,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                color = AegisTextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = ClassicalBodyFont,
                letterSpacing = 0.7.sp
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = value,
            color = AegisTextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = ClassicalDisplayFont,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (caption != null) {
            Text(
                text = caption,
                color = AegisTextSecondary,
                fontSize = 12.sp,
                fontFamily = ClassicalBodyFont,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
