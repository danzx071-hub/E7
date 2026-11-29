package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.*
import com.example.data.catalog.E7Catalog
import com.example.data.repo.SmartInsight
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    activeProfile: AccountProfile?,
    heroes: List<AccountHero>,
    gear: List<GearPiece>,
    builds: List<SavedBuild>,
    history: List<OptimizationHistoryEntry>,
    insights: List<SmartInsight>,
    batchStatus: String?,
    onDismissBatchStatus: () -> Unit,
    onQuickOptimizeHero: (String?) -> Unit,
    onQuickOptimizeAll: () -> Unit,
    onQuickAnalyzeGear: () -> Unit,
    onQuickCompareBuilds: () -> Unit,
    onQuickHeroDatabase: () -> Unit,
    onQuickSimulateGear: () -> Unit,
    onOpenAccountManager: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lockedCount = gear.count { it.locked }
    val unequippedCount = gear.count { it.equippedHeroId == null }
    val highPotentialCount = gear.count { it.potentialScore >= 64.0 }
    val optimizedHeroCount = heroes.count { h ->
        gear.count { it.equippedHeroId == h.heroCatalogId } == 6
    }
    val lastOpt = history.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(E7BgPrimary),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Heroic Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(E7CardSurface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "Epic Seven Tactical War Room",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    E7BgPrimary.copy(alpha = 0.25f),
                                    E7BgPrimary.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenAccountManager,
                            shape = RoundedCornerShape(50),
                            color = E7BgSecondary.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, E7Gold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.AccountCircle, null, tint = E7Gold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${activeProfile?.name ?: "Heir"} • ${activeProfile?.server ?: "Global"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = E7TextPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = E7TechBlue.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, E7TechBlue.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "ENGINE v2.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = E7TechBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "EPIC SEVEN ULTIMATE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = E7Gold
                        )
                        Text(
                            text = strings.appTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary
                        )
                    }
                }
            }
        }

        // Batch Optimization Banner if active
        if (batchStatus != null) {
            item {
                GlassCard(borderColor = E7Green.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = E7Green)
                            Text(batchStatus, style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                        }
                        IconButton(onClick = onDismissBatchStatus) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = E7TextSecondary)
                        }
                    }
                }
            }
        }

        // 2. Account KPI Overview Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.registeredHeroes, "${heroes.size}", E7TechBlue, Icons.Filled.Groups, Modifier.weight(1f))
                    KpiStatTile(strings.totalEquipment, "${gear.size}", E7MysticPurple, Icons.Filled.Shield, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.lockedEquipment, "$lockedCount", E7Gold, Icons.Filled.Lock, Modifier.weight(1f))
                    KpiStatTile(strings.savedBuilds, "${builds.size}", E7Green, Icons.Filled.Bookmarks, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.optimizedHeroes, "$optimizedHeroCount", E7TechBlue, Icons.Filled.CheckCircle, Modifier.weight(1f))
                    KpiStatTile(strings.unequippedGear, "$unequippedCount", E7TextSecondary, Icons.Filled.Inventory2, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.highPotentialGear, "$highPotentialCount", E7Gold, Icons.Filled.TrendingUp, Modifier.weight(1f))
                    val lastOptText = if (lastOpt != null) {
                        val heroName = E7Catalog.heroById(lastOpt.heroCatalogId)?.name ?: "Hero"
                        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastOpt.timestamp))
                        "$heroName ($timeStr)"
                    } else {
                        strings.noOptimizationYet
                    }
                    KpiStatTile(strings.lastOptimization, lastOptText, E7MysticPurple, Icons.Filled.History, Modifier.weight(1f), compactValue = true)
                }
            }
        }

        // 3. QUICK ACTIONS
        item {
            SectionHeader(title = strings.quickActionsTitle)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(strings.optimizeHero, Icons.Filled.Tune, E7TechBlue, "qa_optimize_hero", Modifier.weight(1f)) {
                        onQuickOptimizeHero(null)
                    }
                    QuickActionCard(strings.optimizeAll, Icons.Filled.Bolt, E7Gold, "qa_optimize_all", Modifier.weight(1f)) {
                        onQuickOptimizeAll()
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(strings.analyzeGear, Icons.Filled.Analytics, E7Green, "qa_analyze_gear", Modifier.weight(1f)) {
                        onQuickAnalyzeGear()
                    }
                    QuickActionCard(strings.compareBuilds, Icons.AutoMirrored.Filled.CompareArrows, E7MysticPurple, "qa_compare_builds", Modifier.weight(1f)) {
                        onQuickCompareBuilds()
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(strings.heroDatabase, Icons.Filled.MenuBook, E7TechBlue, "qa_hero_database", Modifier.weight(1f)) {
                        onQuickHeroDatabase()
                    }
                    QuickActionCard(strings.simulateGear, Icons.Filled.Science, E7Gold, "qa_simulate_gear", Modifier.weight(1f)) {
                        onQuickSimulateGear()
                    }
                }
            }
        }

        // 4. SMART RECOMMENDATIONS
        item {
            SectionHeader(
                title = strings.smartInsightsTitle,
                subtitle = "Baseado nos equipamentos reais da sua conta"
            )
        }

        if (insights.isEmpty()) {
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Verified, null, tint = E7Green)
                        Text(
                            text = "Sua conta está equilibrada! Continue farmando Wyvern/Rift ou execute o otimizador.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = E7TextSecondary
                        )
                    }
                }
            }
        } else {
            items(insights, key = { it.id }) { insight ->
                val accent = when (insight.severity) {
                    "upgrade" -> E7Green
                    "warning" -> E7Amber
                    else -> E7TechBlue
                }
                val icon = when (insight.severity) {
                    "upgrade" -> Icons.Filled.ArrowCircleUp
                    "warning" -> Icons.Filled.WarningAmber
                    else -> Icons.Filled.Lightbulb
                }
                GlassCard(
                    borderColor = accent.copy(alpha = 0.5f),
                    onClick = {
                        if (insight.targetHeroId != null) {
                            onQuickOptimizeHero(insight.targetHeroId)
                        } else {
                            onQuickAnalyzeGear()
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = accent
                            )
                            Text(
                                text = insight.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = E7TextPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Inspect",
                            tint = E7TextMuted
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun KpiStatTile(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    compactValue: Boolean = false
) {
    GlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = E7TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value,
                    style = if (compactValue) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    },
                    color = E7TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.15f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier
            .heightIn(min = 64.dp)
            .testTag(testTag),
        borderColor = accent.copy(alpha = 0.45f),
        containerColor = E7BgSecondary,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.18f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = E7TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
