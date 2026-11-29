package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentScreen(
    analyses: List<GearAnalysisReport>,
    onToggleLock: (GearPiece) -> Unit,
    onSaveGearPiece: (GearPiece) -> Unit,
    onDeleteGearPieces: (List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedSlot by remember { mutableStateOf<GearSlot?>(null) }
    var selectedSet by remember { mutableStateOf<GearSet?>(null) }
    var selectedTier by remember { mutableStateOf<GearQualityTier?>(null) }
    var onlyUnequipped by remember { mutableStateOf(false) }
    var onlyTrash by remember { mutableStateOf(false) }

    var inspectedReport by remember { mutableStateOf<GearAnalysisReport?>(null) }
    var showTrashConfirmDialog by remember { mutableStateOf(false) }
    var showAddGearDialog by remember { mutableStateOf(false) }

    val trashReports = remember(analyses) { analyses.filter { it.isTrashCandidate } }

    val filtered = remember(analyses, selectedSlot, selectedSet, selectedTier, onlyUnequipped, onlyTrash) {
        analyses.filter { r ->
            if (selectedSlot != null && r.piece.slot != selectedSlot) return@filter false
            if (selectedSet != null && r.piece.set != selectedSet) return@filter false
            if (selectedTier != null && r.qualityTier != selectedTier) return@filter false
            if (onlyUnequipped && r.piece.equippedHeroId != null) return@filter false
            if (onlyTrash && !r.isTrashCandidate) return@filter false
            true
        }.sortedByDescending { it.gearScore }
    }

    Scaffold(
        containerColor = E7BgPrimary,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddGearDialog = true },
                containerColor = E7TechBlue,
                contentColor = E7BgPrimary,
                modifier = Modifier.testTag("add_gear_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Gear")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Analyzer Summary & Filters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(E7BgSecondary)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("EQUIPMENT ANALYZER", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        Text(
                            text = "${analyses.size} itens • ${trashReports.size} candidatos a descarte",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary
                        )
                    }
                    if (trashReports.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showTrashConfirmDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = E7Red),
                            modifier = Modifier.testTag("trash_cleanup_button")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${strings.trashCleanup} (${trashReports.size})")
                        }
                    }
                }

                // Slot & Status Filters
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = onlyUnequipped,
                        onClick = { onlyUnequipped = !onlyUnequipped },
                        label = { Text("Sem Uso") }
                    )
                    FilterChip(
                        selected = onlyTrash,
                        onClick = { onlyTrash = !onlyTrash },
                        label = { Text("Descarte (${trashReports.size})") }
                    )
                    GearSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = if (selectedSlot == slot) null else slot },
                            label = { Text(slot.shortLabel) }
                        )
                    }
                }

                // Quality Tier & Set Filters
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GearQualityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = if (selectedTier == tier) null else tier },
                            label = { Text(tier.label) }
                        )
                    }
                    GearSet.entries.forEach { set ->
                        FilterChip(
                            selected = selectedSet == set,
                            onClick = { selectedSet = if (selectedSet == set) null else set },
                            label = { Text(set.displayName) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.piece.id }) { report ->
                    val heroName = report.piece.equippedHeroId?.let { E7Catalog.heroById(it)?.name }
                    GearPieceCompactCard(
                        piece = report.piece,
                        equippedHeroName = heroName,
                        onClick = { inspectedReport = report }
                    )
                }
            }
        }
    }

    // Deep Equipment Analyzer Inspector Dialog/Sheet
    inspectedReport?.let { report ->
        val piece = report.piece
        AlertDialog(
            onDismissRequest = { inspectedReport = null },
            containerColor = E7CardSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${piece.slot.label} • ${piece.set.displayName}", color = E7Gold)
                    QualityTierBadge(tier = report.qualityTier)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Main: ${piece.mainStatType.label} ${formatStatValue(piece.mainStatType, piece.mainStatValue)} (+${piece.enhanceLevel} • i${piece.itemLevel})",
                        style = MaterialTheme.typography.titleSmall,
                        color = E7TextPrimary
                    )
                    piece.substats.forEach { sub ->
                        Text(
                            text = "• ${sub.type.label}: ${formatStatValue(sub.type, sub.value)}${if (sub.isModded) " (Gema)" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TechBlue
                        )
                    }
                    HorizontalDivider(color = E7BorderSubtle)
                    Text("Gear Score: ${report.gearScore} (Potencial +15: ${report.potentialScore})", style = MaterialTheme.typography.labelMedium, color = E7Gold)
                    Text("Eficiência dos Rolls: ${report.rollEfficiencyPct}%", style = MaterialTheme.typography.bodySmall, color = E7Green)
                    Text("Sinergia: ${report.synergySummary}", style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                    if (report.trashReason != null) {
                        Text("Alerta: ${report.trashReason}", style = MaterialTheme.typography.bodySmall, color = E7Red)
                    }
                    Text("Melhores Heróis Candidatos:", style = MaterialTheme.typography.labelLarge, color = E7TextPrimary)
                    report.bestHeroCandidates.forEach { (hero, pct) ->
                        Text("• ${hero.name} ($pct% compatível)", style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onToggleLock(piece)
                        inspectedReport = null
                    }) {
                        Text(if (piece.locked) "Desbloquear" else "Bloquear")
                    }
                    Button(onClick = { inspectedReport = null }) {
                        Text("Fechar")
                    }
                }
            }
        )
    }

    // Mandatory Confirmation Dialog for Trash Cleanup (Never auto-deletes!)
    if (showTrashConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showTrashConfirmDialog = false },
            containerColor = E7CardSurface,
            title = { Text("Confirmar Descarte", color = E7Red) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Você está prestes a remover ${trashReports.size} equipamento(s) classificados como candidatos a descarte (nenhum item bloqueado ou equipado será apagado).",
                        style = MaterialTheme.typography.bodySmall,
                        color = E7TextPrimary
                    )
                    trashReports.take(5).forEach { r ->
                        Text(
                            text = "• ${r.piece.slot.shortLabel} ${r.piece.set.displayName} +${r.piece.enhanceLevel} (${r.piece.gearScore} GS) — ${r.trashReason ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = E7TextSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGearPieces(trashReports.map { it.piece.id })
                        showTrashConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = E7Red, contentColor = E7BgPrimary)
                ) {
                    Text("Excluir Selecionados")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrashConfirmDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showAddGearDialog) {
        AddGearDialog(
            onDismiss = { showAddGearDialog = false },
            onSave = { piece ->
                onSaveGearPiece(piece)
                showAddGearDialog = false
            }
        )
    }
}

@Composable
private fun AddGearDialog(
    onDismiss: () -> Unit,
    onSave: (GearPiece) -> Unit
) {
    var slot by remember { mutableStateOf(GearSlot.WEAPON) }
    var set by remember { mutableStateOf(GearSet.SPEED) }
    var enhance by remember { mutableIntStateOf(15) }
    var mainType by remember { mutableStateOf(StatType.ATK) }
    var spdSub by remember { mutableStateOf("14") }
    var ccSub by remember { mutableStateOf("10") }
    var cdSub by remember { mutableStateOf("15") }
    var atkPctSub by remember { mutableStateOf("12") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = E7CardSurface,
        title = { Text("Novo Equipamento", color = E7Gold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Slot:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GearSlot.entries.forEach { s ->
                        FilterChip(
                            selected = slot == s,
                            onClick = {
                                slot = s
                                mainType = when (s) {
                                    GearSlot.WEAPON -> StatType.ATK
                                    GearSlot.HELMET -> StatType.HP
                                    GearSlot.ARMOR -> StatType.DEF
                                    GearSlot.NECKLACE -> StatType.CRIT_DMG
                                    GearSlot.RING -> StatType.ATK_PCT
                                    GearSlot.BOOTS -> StatType.SPD
                                }
                            },
                            label = { Text(s.shortLabel) }
                        )
                    }
                }
                Text("Set:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(GearSet.SPEED, GearSet.COUNTER, GearSet.DESTRUCTION, GearSet.LIFESTEAL, GearSet.CRITICAL, GearSet.PENETRATION, GearSet.IMMUNITY, GearSet.TORRENT).forEach { st ->
                        FilterChip(selected = set == st, onClick = { set = st }, label = { Text(st.displayName) })
                    }
                }
                Text("Enhance +$enhance", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Slider(value = enhance.toFloat(), onValueChange = { enhance = it.toInt() }, valueRange = 0f..15f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = spdSub, onValueChange = { spdSub = it }, label = { Text("SPD") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = ccSub, onValueChange = { ccSub = it }, label = { Text("CC%") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = cdSub, onValueChange = { cdSub = it }, label = { Text("CD%") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = atkPctSub, onValueChange = { atkPctSub = it }, label = { Text("ATK%") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val subs = buildList {
                    spdSub.toDoubleOrNull()?.takeIf { it > 0 }?.let { add(SubstatEntry(StatType.SPD, it)) }
                    ccSub.toDoubleOrNull()?.takeIf { it > 0 }?.let { add(SubstatEntry(StatType.CRIT_CHANCE, it)) }
                    cdSub.toDoubleOrNull()?.takeIf { it > 0 }?.let { add(SubstatEntry(StatType.CRIT_DMG, it)) }
                    atkPctSub.toDoubleOrNull()?.takeIf { it > 0 }?.let { add(SubstatEntry(StatType.ATK_PCT, it)) }
                }
                val mainVal = EpicSevenRules.standardMainStatAtEnhance(slot, mainType, enhance, 90)
                val raw = GearPiece(
                    id = "custom_${UUID.randomUUID().toString().take(8)}",
                    profileId = "",
                    slot = slot,
                    set = set,
                    rarity = GearRarity.EPIC,
                    enhanceLevel = enhance,
                    itemLevel = 90,
                    mainStatType = mainType,
                    mainStatValue = mainVal,
                    substats = subs,
                    locked = false
                )
                val report = EpicSevenRules.analyzeEquipment(raw, E7Catalog.heroes)
                onSave(raw.copy(gearScore = report.gearScore, potentialScore = report.potentialScore, qualityTier = report.qualityTier))
            }) { Text("Adicionar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
