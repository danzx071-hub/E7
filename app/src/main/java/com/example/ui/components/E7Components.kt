package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.*
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

val LocalHeroImageUrls = compositionLocalOf<Map<String, String>> { emptyMap() }

fun elementColor(element: Element): Color = when (element) {
    Element.FIRE -> ElementFire
    Element.ICE -> ElementIce
    Element.EARTH -> ElementEarth
    Element.LIGHT -> ElementLight
    Element.DARK -> ElementDark
}

fun rarityColor(rarity: GearRarity): Color = when (rarity) {
    GearRarity.EPIC -> RarityEpic
    GearRarity.HEROIC -> RarityHeroic
    GearRarity.RARE -> RarityRare
    GearRarity.GOOD -> RarityGood
    GearRarity.NORMAL -> RarityNormal
}

fun qualityTierColor(tier: GearQualityTier): Color = when (tier) {
    GearQualityTier.EXCELLENT -> E7Gold
    GearQualityTier.VERY_GOOD -> E7Green
    GearQualityTier.GOOD -> E7TechBlue
    GearQualityTier.AVERAGE -> E7TextSecondary
    GearQualityTier.BAD -> E7Amber
    GearQualityTier.TRASH_CANDIDATE -> E7Red
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = E7BorderSubtle.copy(alpha = 0.7f),
    containerColor: Color = E7CardSurface.copy(alpha = 0.92f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            content = content
        )
    }
}

@Composable
fun HeroPortraitEmblem(
    hero: HeroCatalogEntry,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val elColor = elementColor(hero.element)
    val urlMap = LocalHeroImageUrls.current
    val normalizedName = hero.name.lowercase().replace(Regex("[^a-z0-9]"), "")
    val imageUrl = urlMap[hero.name.lowercase()] ?: urlMap[normalizedName]
    val initials = hero.name.split(" ")
        .take(2)
        .joinToString("") { it.firstOrNull()?.uppercase() ?: "" }
    var imageLoaded by remember(imageUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        elColor.copy(alpha = 0.34f),
                        E7BgSecondary,
                        E7MysticPurple.copy(alpha = 0.22f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(elColor, E7Gold.copy(alpha = 0.7f))),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!imageLoaded) {
            HeroFallbackRune(initials = initials, elColor = elColor, size = size)
        }
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = hero.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { imageLoaded = true },
                onError = { imageLoaded = false }
            )
        }
        // Element dot top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(elColor)
        )
        // Rarity stars bottom
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy((-2).dp)
        ) {
            repeat(hero.rarity) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = E7Gold,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroFallbackRune(
    initials: String,
    elColor: Color,
    size: Dp
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension * 0.38f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val path = Path()
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 30).toDouble())
                val x = cx + r * cos(angle).toFloat()
                val y = cy + r * sin(angle).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = elColor.copy(alpha = 0.25f), style = Stroke(width = 2f))
        }
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.32f).sp
            ),
            color = E7TextPrimary
        )
    }
}

@Composable
fun SetBadgeChip(
    set: GearSet,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = E7TechBlue.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, E7TechBlue.copy(alpha = 0.4f))
    ) {
        Text(
            text = set.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = E7TechBlue,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun QualityTierBadge(tier: GearQualityTier, modifier: Modifier = Modifier) {
    val color = qualityTierColor(tier)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StatBarRow(
    label: String,
    valueText: String,
    progress: Float,
    barColor: Color = E7TechBlue,
    deltaText: String? = null,
    deltaPositive: Boolean? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "stat_bar"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = E7TextSecondary
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (deltaText != null && deltaPositive != null) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (deltaPositive) E7Green else E7Red
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = E7TextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(E7BgPrimary)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.7f), barColor))
                    )
            )
        }
    }
}

@Composable
fun GearPieceCompactCard(
    piece: GearPiece,
    equippedHeroName: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val rColor = rarityColor(piece.rarity)
    GlassCard(
        modifier = modifier,
        borderColor = rColor.copy(alpha = 0.5f),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = rColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "${piece.slot.shortLabel} +${piece.enhanceLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = rColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    SetBadgeChip(set = piece.set)
                    Text(
                        text = "i${piece.itemLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = E7TextMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (piece.locked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = E7Gold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "${piece.gearScore} GS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = E7Gold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${piece.mainStatType.shortLabel} ${formatStatValue(piece.mainStatType, piece.mainStatValue)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = E7TextPrimary
                )
                QualityTierBadge(tier = piece.qualityTier)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                piece.substats.chunked(2).forEach { col ->
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        col.forEach { sub ->
                            Text(
                                text = "${sub.type.shortLabel} ${formatStatValue(sub.type, sub.value)}${if (sub.isModded) " ◆" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sub.type == StatType.SPD && sub.value >= 16) E7TechBlue else E7TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (!equippedHeroName.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Equipped: $equippedHeroName",
                    style = MaterialTheme.typography.labelSmall,
                    color = E7MysticPurple
                )
            }
        }
    }
}

fun formatStatValue(type: StatType, value: Double): String {
    return if (type.isPercent) {
        if (value % 1.0 == 0.0) "${value.toInt()}%" else "${String.format("%.1f", value)}%"
    } else {
        "${value.toInt()}"
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = CinzelFontFamily,
                    letterSpacing = 1.sp
                ),
                color = E7Gold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = E7TextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * Custom Canvas dual-build stat comparison bar chart for visual Build Comparison.
 */
@Composable
fun BuildComparisonChart(
    buildAName: String,
    buildBName: String,
    statsA: CalculatedStats,
    statsB: CalculatedStats,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        Triple("ATK", statsA.atk.toFloat() to statsB.atk.toFloat(), 5500f),
        Triple("HP", statsA.hp.toFloat() to statsB.hp.toFloat(), 32000f),
        Triple("DEF", statsA.def.toFloat() to statsB.def.toFloat(), 2800f),
        Triple("SPD", statsA.spd.toFloat() to statsB.spd.toFloat(), 330f),
        Triple("CC%", statsA.critChance.toFloat() to statsB.critChance.toFloat(), 100f),
        Triple("CD%", statsA.critDmg.toFloat() to statsB.critDmg.toFloat(), 350f),
        Triple("EFF%", statsA.eff.toFloat() to statsB.eff.toFloat(), 250f),
        Triple("RES%", statsA.res.toFloat() to statsB.res.toFloat(), 250f)
    )

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(E7TechBlue))
                    Text(buildAName, style = MaterialTheme.typography.labelSmall, color = E7TechBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(E7Gold))
                    Text(buildBName, style = MaterialTheme.typography.labelSmall, color = E7Gold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            rows.forEach { (label, pair, maxVal) ->
                val (aVal, bVal) = pair
                val diff = bVal - aVal
                val diffColor = when {
                    diff > 0.05f -> E7Green
                    diff < -0.05f -> E7Red
                    else -> E7TextMuted
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = E7TextSecondary)
                        Text(
                            text = "${aVal.toInt()} → ${bVal.toInt()} (${if (diff >= 0) "+" else ""}${diff.toInt()})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = diffColor
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                        val w = size.width
                        drawLine(E7BgPrimary, Offset(0f, 2.dp.toPx()), Offset(w, 2.dp.toPx()), strokeWidth = 3.dp.toPx())
                        drawLine(E7TechBlue, Offset(0f, 2.dp.toPx()), Offset(w * (aVal / maxVal).coerceIn(0f, 1f), 2.dp.toPx()), strokeWidth = 3.dp.toPx())
                        drawLine(E7BgPrimary, Offset(0f, 7.dp.toPx()), Offset(w, 7.dp.toPx()), strokeWidth = 3.dp.toPx())
                        drawLine(E7Gold, Offset(0f, 7.dp.toPx()), Offset(w * (bVal / maxVal).coerceIn(0f, 1f), 7.dp.toPx()), strokeWidth = 3.dp.toPx())
                    }
                }
            }
        }
    }
}
