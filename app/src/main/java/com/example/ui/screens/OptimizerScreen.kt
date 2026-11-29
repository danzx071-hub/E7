package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.*
import com.example.data.ai.BuildAiUiState
import com.example.data.catalog.E7Catalog
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun OptimizerScreen(
    catalogHeroes: List<HeroCatalogEntry>,
    config: OptimizerConfig,
    progress: OptimizerProgress,
    buildAiState: BuildAiUiState,
    allGear: List<GearPiece>,
    initialAiMode: Boolean = false,
    onUpdateConfig: ((OptimizerConfig) -> OptimizerConfig) -> Unit,
    onSelectHero: (String) -> Unit,
    onStartOptimization: () -> Unit,
    onCancelOptimization: () -> Unit,
    onSaveResult: (String, OptimizationResultItem) -> Unit,
    onEquipResult: (Map<GearSlot, GearPiece>) -> Unit,
    onCompareResult: (OptimizationResultItem) -> Unit,
    onRunBuildAi: (String, BuildObjective) -> Unit,
    onEquipAiBuild: (String, Map<GearSlot, GearPiece>) -> Unit
) {
    val strings = LocalAppStrings.current
    var isAiTab by remember(initialAiMode) { mutableStateOf(initialAiMode) }
    var showHeroPicker by remember { mutableStateOf(false) }
    var saveDialogResult by remember { mutableStateOf<OptimizationResultItem?>(null) }

    val selectedHero = E7Catalog.heroById(config.heroCatalogId) ?: catalogHeroes.firstOrNull() ?: E7Catalog.heroes.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(E7BgPrimary)
    ) {
        // Mode Switcher: Gear Optimizer vs Build AI
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(E7BgSecondary)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = !isAiTab,
                onClick = { isAiTab = false },
                label = { Text("Gear Optimizer") },
                leadingIcon = { Icon(Icons.Filled.Tune, null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_gear_optimizer")
            )
            FilterChip(
                selected = isAiTab,
                onClick = { isAiTab = true },
                label = { Text("Build AI (Gemini)") },
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_build_ai")
            )
        }

        if (isAiTab) {
            BuildAiPanel(
                selectedHero = selectedHero,
                objective = config.objective,
                buildAiState = buildAiState,
                allGear = allGear,
                onOpenHeroPicker = { showHeroPicker = true },
                onSelectObjective = { obj -> onUpdateConfig { it.copy(objective = obj) } },
                onRunBuildAi = { onRunBuildAi(selectedHero.id, config.objective) },
                onEquipAiBuild = onEquipAiBuild
            )
        } else {
            GearOptimizerPanel(
                selectedHero = selectedHero,
                config = config,
                progress = progress,
                startLabel = strings.startOptimization,
                cancelLabel = strings.cancelOptimization,
                onOpenHeroPicker = { showHeroPicker = true },
                onUpdateConfig = onUpdateConfig,
                onStartOptimization = onStartOptimization,
                onCancelOptimization = onCancelOptimization,
                onOpenSaveDialog = { saveDialogResult = it },
                onEquipResult = onEquipResult,
                onCompareResult = onCompareResult
            )
        }
    }

    if (showHeroPicker) {
        var pickerQuery by remember { mutableStateOf("") }
        val pickerHeroes = remember(catalogHeroes, pickerQuery) {
            if (pickerQuery.isBlank()) catalogHeroes
            else catalogHeroes.filter { it.name.contains(pickerQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showHeroPicker = false },
            containerColor = E7CardSurface,
            title = { Text("Selecionar Herói (${catalogHeroes.size})", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Buscar herói...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(pickerHeroes, key = { it.id }) { hero ->
                            Surface(
                                onClick = {
                                    onSelectHero(hero.id)
                                    showHeroPicker = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (hero.id == selectedHero.id) E7TechBlue.copy(alpha = 0.2f) else E7BgSecondary
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroPortraitEmblem(hero = hero, size = 40.dp)
                                    Column {
                                        Text(hero.name, style = MaterialTheme.typography.titleSmall, color = E7TextPrimary)
                                        Text("${hero.element.label} ${hero.heroClass.label} • Base ${hero.baseStats.spd} SPD", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHeroPicker = false }) { Text("Fechar") }
            }
        )
    }

    saveDialogResult?.let { result ->
        var buildName by remember { mutableStateOf("${selectedHero.name} #${result.rank} (${config.objective.label})") }
        AlertDialog(
            onDismissRequest = { saveDialogResult = null },
            containerColor = E7CardSurface,
            title = { Text("Salvar Build Otimizada", color = E7Gold) },
            text = {
                OutlinedTextField(
                    value = buildName,
                    onValueChange = { buildName = it },
                    label = { Text("Nome da Build") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveResult(buildName, result)
                    saveDialogResult = null
                }) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { saveDialogResult = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun GearOptimizerPanel(
    selectedHero: HeroCatalogEntry,
    config: OptimizerConfig,
    progress: OptimizerProgress,
    startLabel: String,
    cancelLabel: String,
    onOpenHeroPicker: () -> Unit,
    onUpdateConfig: ((OptimizerConfig) -> OptimizerConfig) -> Unit,
    onStartOptimization: () -> Unit,
    onCancelOptimization: () -> Unit,
    onOpenSaveDialog: (OptimizationResultItem) -> Unit,
    onEquipResult: (Map<GearSlot, GearPiece>) -> Unit,
    onCompareResult: (OptimizationResultItem) -> Unit
) {
    var expandFilters by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Selector Card
        item {
            GlassCard(
                borderColor = elementColor(selectedHero.element).copy(alpha = 0.6f),
                onClick = onOpenHeroPicker
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroPortraitEmblem(hero = selectedHero, size = 50.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedHero.name, style = MaterialTheme.typography.titleMedium, color = E7Gold)
                        Text(
                            text = "${selectedHero.pvpRole} • Base ${selectedHero.baseStats.spd} SPD / ${selectedHero.baseStats.atk} ATK",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("Trocar", style = MaterialTheme.typography.labelLarge, color = E7TechBlue)
                }
            }
        }

        // Collapsible Optimizer Configuration Card
        item {
            GlassCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CONFIGURAÇÃO & RESTRIÇÕES", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        TextButton(onClick = { expandFilters = !expandFilters }) {
                            Text(if (expandFilters) "Recolher" else "Expandir")
                        }
                    }

                    if (expandFilters) {
                        // Objective Chips
                        Text("Objetivo:", style = MaterialTheme.typography.labelMedium, color = E7TextSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BuildObjective.entries.forEach { obj ->
                                FilterChip(
                                    selected = config.objective == obj,
                                    onClick = { onUpdateConfig { it.copy(objective = obj) } },
                                    label = { Text(obj.label) }
                                )
                            }
                        }

                        // Priority 1..4 Pickers
                        Text("Prioridades (P1 > P2 > P3 > P4):", style = MaterialTheme.typography.labelMedium, color = E7TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PriorityDropdown("P1", config.priority1, Modifier.weight(1f)) { s ->
                                onUpdateConfig { it.copy(priority1 = s) }
                            }
                            PriorityDropdown("P2", config.priority2, Modifier.weight(1f)) { s ->
                                onUpdateConfig { it.copy(priority2 = s) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PriorityDropdown("P3", config.priority3, Modifier.weight(1f)) { s ->
                                onUpdateConfig { it.copy(priority3 = s) }
                            }
                            PriorityDropdown("P4", config.priority4, Modifier.weight(1f)) { s ->
                                onUpdateConfig { it.copy(priority4 = s) }
                            }
                        }

                        // Set Filters
                        Text("Sets Obrigatórios (Opcional):", style = MaterialTheme.typography.labelMedium, color = E7TextSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = config.requiredFourPieceSet == null,
                                onClick = { onUpdateConfig { it.copy(requiredFourPieceSet = null) } },
                                label = { Text("Qualquer 4pc") }
                            )
                            GearSet.entries.filter { it.piecesRequired == 4 }.forEach { set ->
                                FilterChip(
                                    selected = config.requiredFourPieceSet == set,
                                    onClick = { onUpdateConfig { it.copy(requiredFourPieceSet = if (it.requiredFourPieceSet == set) null else set) } },
                                    label = { Text(set.displayName) }
                                )
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = config.requiredTwoPieceSet == null,
                                onClick = { onUpdateConfig { it.copy(requiredTwoPieceSet = null) } },
                                label = { Text("Qualquer 2pc") }
                            )
                            GearSet.entries.filter { it.piecesRequired == 2 }.forEach { set ->
                                FilterChip(
                                    selected = config.requiredTwoPieceSet == set,
                                    onClick = { onUpdateConfig { it.copy(requiredTwoPieceSet = if (it.requiredTwoPieceSet == set) null else set) } },
                                    label = { Text(set.displayName) }
                                )
                            }
                        }

                        // Min/Max Stat Constraints Grid
                        Text("Restrições Mín / Máx:", style = MaterialTheme.typography.labelMedium, color = E7TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatBoundField("Min SPD", config.minSpd?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minSpd = v.toIntOrNull()) }
                            }
                            StatBoundField("Max SPD", config.maxSpd?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(maxSpd = v.toIntOrNull()) }
                            }
                            StatBoundField("Min CC%", config.minCc?.toInt()?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minCc = v.toDoubleOrNull()) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatBoundField("Min ATK", config.minAtk?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minAtk = v.toIntOrNull()) }
                            }
                            StatBoundField("Min HP", config.minHp?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minHp = v.toIntOrNull()) }
                            }
                            StatBoundField("Min DEF", config.minDef?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minDef = v.toIntOrNull()) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatBoundField("Min CD%", config.minCd?.toInt()?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minCd = v.toDoubleOrNull()) }
                            }
                            StatBoundField("Min EFF%", config.minEff?.toInt()?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minEff = v.toDoubleOrNull()) }
                            }
                            StatBoundField("Min RES%", config.minRes?.toInt()?.toString() ?: "", Modifier.weight(1f)) { v ->
                                onUpdateConfig { it.copy(minRes = v.toDoubleOrNull()) }
                            }
                        }

                        // Toggles
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Incluir itens equipados em outros", style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                            Switch(
                                checked = config.includeEquippedFromOthers,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(includeEquippedFromOthers = v) } }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Incluir itens bloqueados (Lock)", style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                            Switch(
                                checked = config.includeLockedGear,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(includeLockedGear = v) } }
                            )
                        }
                    }

                    // Action Buttons (Start / Cancel)
                    if (progress.status == OptimizerStatus.RUNNING) {
                        Button(
                            onClick = onCancelOptimization,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cancel_optimizer_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = E7Red, contentColor = E7BgPrimary)
                        ) {
                            Icon(Icons.Filled.Stop, null)
                            Spacer(Modifier.width(8.dp))
                            Text(cancelLabel)
                        }
                    } else {
                        Button(
                            onClick = {
                                expandFilters = false
                                onStartOptimization()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_optimizer_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = E7TechBlue, contentColor = E7BgPrimary)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text(startLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Live Progress Telemetry Card
        if (progress.status != OptimizerStatus.IDLE) {
            item {
                GlassCard(borderColor = E7TechBlue.copy(alpha = 0.6f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STATUS: ${progress.status.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = when (progress.status) {
                                    OptimizerStatus.RUNNING -> E7TechBlue
                                    OptimizerStatus.COMPLETED -> E7Green
                                    OptimizerStatus.CANCELLED -> E7Amber
                                    else -> E7TextSecondary
                                }
                            )
                            Text(
                                text = "${progress.elapsedMs} ms",
                                style = MaterialTheme.typography.labelMedium,
                                color = E7Gold
                            )
                        }
                        if (progress.status == OptimizerStatus.RUNNING) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = E7TechBlue, trackColor = E7BgPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Analisadas: ${progress.combinationsAnalyzed}", style = MaterialTheme.typography.labelSmall, color = E7TextPrimary)
                            Text(
                                text = if (progress.estimatedRemaining >= 0) "Restantes: ${progress.estimatedRemaining}" else "Poda B&B ativa",
                                style = MaterialTheme.typography.labelSmall,
                                color = E7TextSecondary
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Melhor Score: ${progress.bestScoreSoFar.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = E7Gold)
                            Text("Melhor SPD: ${progress.bestSpeedSoFar}", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                        }
                        if (progress.statusMessage.isNotBlank()) {
                            Text(progress.statusMessage, style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                        }
                    }
                }
            }
        }

        // Top 100 Results List
        if (progress.results.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "TOP ${progress.results.size} RESULTADOS",
                    subtitle = "Ordenados por prioridades e Branch & Bound"
                )
            }
            items(progress.results, key = { "${it.rank}_${it.buildScore}" }) { item ->
                OptimizerResultCard(
                    item = item,
                    onSave = { onOpenSaveDialog(item) },
                    onEquip = { onEquipResult(item.gearBySlot) },
                    onCompare = { onCompareResult(item) }
                )
            }
        }
    }
}

@Composable
private fun OptimizerResultCard(
    item: OptimizationResultItem,
    onSave: () -> Unit,
    onEquip: () -> Unit,
    onCompare: () -> Unit
) {
    val stats = item.finalStats
    val deltas = item.deltasVsCurrent
    GlassCard(
        borderColor = if (item.rank == 1) E7Gold.copy(alpha = 0.7f) else E7BorderSubtle
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = E7Gold.copy(alpha = 0.2f)) {
                        Text(
                            text = "#${item.rank}",
                            style = MaterialTheme.typography.titleSmall,
                            color = E7Gold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text("Score ${item.buildScore}", style = MaterialTheme.typography.titleSmall, color = E7TextPrimary)
                }
                Text("GS ${stats.totalGearScore}", style = MaterialTheme.typography.labelMedium, color = E7TechBlue)
            }

            if (stats.activeSets.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    stats.activeSets.forEach { SetBadgeChip(it) }
                }
            }

            // Stat Matrix
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatDeltaChip("SPD", "${stats.spd}", deltas?.spd)
                StatDeltaChip("ATK", "${stats.atk}", deltas?.atk)
                StatDeltaChip("HP", "${stats.hp}", deltas?.hp)
                StatDeltaChip("DEF", "${stats.def}", deltas?.def)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatDeltaChip("CC", "${stats.critChance.toInt()}%", deltas?.critChance?.toInt())
                StatDeltaChip("CD", "${stats.critDmg.toInt()}%", deltas?.critDmg?.toInt())
                StatDeltaChip("EFF", "${stats.eff.toInt()}%", deltas?.eff?.toInt())
                StatDeltaChip("RES", "${stats.res.toInt()}%", deltas?.res?.toInt())
            }

            Text(
                text = item.recommendationReason,
                style = MaterialTheme.typography.bodySmall,
                color = E7TextSecondary
            )

            // 6 Slot IDs summary
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GearSlot.entries.forEach { slot ->
                    val piece = item.gearBySlot[slot]
                    if (piece != null) {
                        Surface(shape = RoundedCornerShape(6.dp), color = E7BgSecondary) {
                            Text(
                                text = "${slot.shortLabel}:${piece.set.shortCode}(${piece.gearScore})",
                                style = MaterialTheme.typography.labelSmall,
                                color = E7TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salvar", maxLines = 1)
                }
                OutlinedButton(onClick = onCompare, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.CompareArrows, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Comparar", maxLines = 1)
                }
                Button(
                    onClick = onEquip,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = E7Green, contentColor = E7BgPrimary)
                ) {
                    Text("Equipar", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StatDeltaChip(label: String, value: String, delta: Int?) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = E7TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = E7TextPrimary)
        if (delta != null && delta != 0) {
            Text(
                text = if (delta > 0) "+$delta" else "$delta",
                style = MaterialTheme.typography.labelSmall,
                color = if (delta > 0) E7Green else E7Red
            )
        }
    }
}

@Composable
private fun PriorityDropdown(
    label: String,
    current: StatPriorityStat,
    modifier: Modifier = Modifier,
    onSelect: (StatPriorityStat) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("$label: ${current.label}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            StatPriorityStat.entries.forEach { stat ->
                DropdownMenuItem(
                    text = { Text(stat.label) },
                    onClick = {
                        onSelect(stat)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun StatBoundField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun BuildAiPanel(
    selectedHero: HeroCatalogEntry,
    objective: BuildObjective,
    buildAiState: BuildAiUiState,
    allGear: List<GearPiece>,
    onOpenHeroPicker: () -> Unit,
    onSelectObjective: (BuildObjective) -> Unit,
    onRunBuildAi: () -> Unit,
    onEquipAiBuild: (String, Map<GearSlot, GearPiece>) -> Unit
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(borderColor = E7MysticPurple.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_build_ai_core),
                        contentDescription = "Build AI Core",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.buildAiTitle, style = MaterialTheme.typography.titleMedium, color = E7MysticPurple)
                        Text(
                            text = "Analisa seus ${allGear.size} itens reais, skills de ${selectedHero.name} e metas do modo escolhido via Gemini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary
                        )
                    }
                }
            }
        }

        item {
            GlassCard(onClick = onOpenHeroPicker) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroPortraitEmblem(hero = selectedHero, size = 48.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedHero.name, style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        Text(selectedHero.pvpRole, style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                    }
                    Text("Trocar", style = MaterialTheme.typography.labelLarge, color = E7TechBlue)
                }
            }
        }

        item {
            Text("Escolha o Objetivo:", style = MaterialTheme.typography.labelLarge, color = E7TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BuildObjective.entries.forEach { obj ->
                    FilterChip(
                        selected = objective == obj,
                        onClick = { onSelectObjective(obj) },
                        label = { Text(obj.label) }
                    )
                }
            }
        }

        item {
            Button(
                onClick = onRunBuildAi,
                enabled = buildAiState !is BuildAiUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_build_ai_button"),
                colors = ButtonDefaults.buttonColors(containerColor = E7MysticPurple, contentColor = E7BgPrimary)
            ) {
                Icon(Icons.Filled.AutoAwesome, null)
                Spacer(Modifier.width(8.dp))
                Text(strings.askBuildAi, fontWeight = FontWeight.Bold)
            }
        }

        when (buildAiState) {
            BuildAiUiState.Idle -> {
                item {
                    GlassCard {
                        Text(
                            text = "Selecione um herói e objetivo e toque em Analisar. A Build AI nunca inventa equipamentos: cada peça recomendada existe no seu inventário real.",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            BuildAiUiState.Loading -> {
                item {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = E7MysticPurple)
                            Text("Build AI analisando inventário real e sinergias...", style = MaterialTheme.typography.bodyMedium, color = E7TextPrimary)
                        }
                    }
                }
            }
            is BuildAiUiState.Error -> {
                item {
                    GlassCard(borderColor = E7Red.copy(alpha = 0.7f)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Erro na Build AI", style = MaterialTheme.typography.titleSmall, color = E7Red)
                            Text(buildAiState.message, style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                        }
                    }
                }
            }
            is BuildAiUiState.Success -> {
                val rec = buildAiState.recommendation
                item {
                    GlassCard(borderColor = E7Gold.copy(alpha = 0.7f)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("${rec.heroName} • ${rec.objectiveLabel}", style = MaterialTheme.typography.titleMedium, color = E7Gold)
                            Text("Artefato Sugerido: ${rec.recommendedArtifactName}", style = MaterialTheme.typography.labelLarge, color = E7TechBlue)
                            Text(rec.intelligenceExplanation, style = MaterialTheme.typography.bodyMedium, color = E7TextPrimary)
                            if (rec.statTargetsSummary.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(8.dp), color = E7BgSecondary) {
                                    Text(
                                        text = rec.statTargetsSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = E7Green,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            rec.resultingStats?.let { st ->
                                HorizontalDivider(color = E7BorderSubtle)
                                Text(
                                    text = "ATK ${st.atk} • HP ${st.hp} • DEF ${st.def} • SPD ${st.spd} • CC ${st.critChance.toInt()}% • CD ${st.critDmg.toInt()}% • EFF ${st.eff.toInt()}% • RES ${st.res.toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = E7TechBlue
                                )
                            }
                            rec.improvementHighlights.forEach { hl ->
                                Text("✓ $hl", style = MaterialTheme.typography.bodySmall, color = E7Green)
                            }
                            rec.tradeoffsOrWarnings.forEach { warn ->
                                Text("⚠ $warn", style = MaterialTheme.typography.bodySmall, color = E7Amber)
                            }

                            val gearLookup = allGear.associateBy { it.id }
                            val mappedGear = rec.selectedGearIds.mapNotNull { (slot, id) ->
                                gearLookup[id]?.let { slot to it }
                            }.toMap()
                            if (mappedGear.isNotEmpty()) {
                                Button(
                                    onClick = { onEquipAiBuild(selectedHero.id, mappedGear) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = E7Green, contentColor = E7BgPrimary)
                                ) {
                                    Text("Equipar Combinação Recomendada")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
