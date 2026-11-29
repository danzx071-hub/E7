package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.ai.GearScanUiState
import com.example.data.catalog.E7Catalog
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentScreen(
    catalogHeroes: List<HeroCatalogEntry>,
    analyses: List<GearAnalysisReport>,
    gearScanState: GearScanUiState,
    onScanGearFromUri: (Uri) -> Unit,
    onResetGearScan: () -> Unit,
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
    var editingGearPiece by remember { mutableStateOf<GearPiece?>(null) }
    var editorScanNotes by remember { mutableStateOf<String?>(null) }
    var showGearEditor by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onScanGearFromUri(uri)
        }
    }

    LaunchedEffect(gearScanState) {
        if (gearScanState is GearScanUiState.Success) {
            editingGearPiece = gearScanState.draft.piece
            editorScanNotes = gearScanState.draft.notes
            showGearEditor = true
            onResetGearScan()
        }
    }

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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    containerColor = E7MysticPurple,
                    contentColor = E7TextPrimary,
                    modifier = Modifier.testTag("scan_gear_fab")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Ler Print com IA")
                }
                FloatingActionButton(
                    onClick = {
                        editingGearPiece = null
                        editorScanNotes = null
                        showGearEditor = true
                    },
                    containerColor = E7TechBlue,
                    contentColor = E7BgPrimary,
                    modifier = Modifier.testTag("add_gear_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Novo Equipamento")
                }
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("EQUIPMENT ANALYZER", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                    Text(
                        text = "${analyses.size} itens • ${trashReports.size} candidatos a descarte",
                        style = MaterialTheme.typography.bodySmall,
                        color = E7TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = gearScanState !is GearScanUiState.Scanning,
                        colors = ButtonDefaults.buttonColors(containerColor = E7MysticPurple, contentColor = E7TextPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("scan_gear_ai_button")
                    ) {
                        Icon(Icons.Filled.DocumentScanner, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ler Print (IA)", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (trashReports.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showTrashConfirmDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = E7Red),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("trash_cleanup_button")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.trashCleanup} (${trashReports.size})", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                when (gearScanState) {
                    is GearScanUiState.Scanning -> {
                        GlassCard(borderColor = E7MysticPurple) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = E7MysticPurple, strokeWidth = 2.5.dp)
                                Text(
                                    "Lendo atributos do equipamento no print com IA...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = E7TextPrimary
                                )
                            }
                        }
                    }
                    is GearScanUiState.Error -> {
                        GlassCard(borderColor = E7Red) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    gearScanState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = E7Red,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onResetGearScan) {
                                    Icon(Icons.Filled.Close, contentDescription = "Fechar erro", tint = E7Red)
                                }
                            }
                        }
                    }
                    else -> Unit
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

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = E7TextSecondary, modifier = Modifier.size(44.dp))
                        Text(
                            "Nenhum equipamento neste filtro",
                            style = MaterialTheme.typography.titleSmall,
                            color = E7TextPrimary
                        )
                        Text(
                            "Use \"Ler Print (IA)\" para importar peças direto de screenshots do jogo ou toque em + para cadastrar manualmente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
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
    }

    // Deep Equipment Analyzer Inspector Dialog
    inspectedReport?.let { report ->
        val piece = report.piece
        val equippedHeroName = piece.equippedHeroId?.let { E7Catalog.heroById(it)?.name }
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
                    if (equippedHeroName != null) {
                        Text(
                            text = "Equipado em: $equippedHeroName",
                            style = MaterialTheme.typography.labelMedium,
                            color = E7MysticPurple
                        )
                    }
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
                    HorizontalDivider(color = E7BorderSubtle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                editingGearPiece = piece
                                editorScanNotes = null
                                inspectedReport = null
                                showGearEditor = true
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("Editar", color = E7TechBlue, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onToggleLock(piece)
                                inspectedReport = null
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(if (piece.locked) "Destravar" else "Travar", maxLines = 1)
                        }
                        if (!piece.locked) {
                            OutlinedButton(
                                onClick = {
                                    onDeleteGearPieces(listOf(piece.id))
                                    inspectedReport = null
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("Excluir", color = E7Red, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { inspectedReport = null }) {
                    Text("Fechar")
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

    if (showGearEditor) {
        GearEditorDialog(
            initialPiece = editingGearPiece,
            scanNotes = editorScanNotes,
            catalogHeroes = catalogHeroes,
            onScanWithAi = {
                showGearEditor = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = {
                showGearEditor = false
                editingGearPiece = null
                editorScanNotes = null
            },
            onSave = { piece ->
                onSaveGearPiece(piece)
                showGearEditor = false
                editingGearPiece = null
                editorScanNotes = null
            }
        )
    }
}

private data class SubstatDraftRow(
    val type: StatType?,
    val valueText: String,
    val isModded: Boolean
)

@Composable
private fun GearEditorDialog(
    initialPiece: GearPiece?,
    scanNotes: String?,
    catalogHeroes: List<HeroCatalogEntry>,
    onScanWithAi: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (GearPiece) -> Unit
) {
    val isEditingExisting = initialPiece != null && !initialPiece.id.startsWith("scan_")
    var slot by remember(initialPiece) { mutableStateOf(initialPiece?.slot ?: GearSlot.WEAPON) }
    var set by remember(initialPiece) { mutableStateOf(initialPiece?.set ?: GearSet.SPEED) }
    var rarity by remember(initialPiece) { mutableStateOf(initialPiece?.rarity ?: GearRarity.EPIC) }
    var itemLevel by remember(initialPiece) { mutableIntStateOf(initialPiece?.itemLevel ?: 90) }
    var enhance by remember(initialPiece) { mutableIntStateOf(initialPiece?.enhanceLevel ?: 15) }
    var mainType by remember(initialPiece) { mutableStateOf(initialPiece?.mainStatType ?: StatType.ATK) }
    var mainValueText by remember(initialPiece) {
        val v = initialPiece?.mainStatValue ?: EpicSevenRules.standardMainStatAtEnhance(GearSlot.WEAPON, StatType.ATK, 15, 90)
        mutableStateOf(formatPlainNumber(v))
    }
    var locked by remember(initialPiece) { mutableStateOf(initialPiece?.locked ?: false) }
    var equippedHeroId by remember(initialPiece) { mutableStateOf(initialPiece?.equippedHeroId) }
    var showHeroSelector by remember { mutableStateOf(false) }

    var subRows by remember(initialPiece) {
        val existing = initialPiece?.substats.orEmpty()
        val defaults = listOf(StatType.SPD, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.ATK_PCT)
        mutableStateOf(
            List(4) { idx ->
                val sub = existing.getOrNull(idx)
                if (sub != null) {
                    SubstatDraftRow(sub.type, formatPlainNumber(sub.value), sub.isModded)
                } else if (initialPiece == null) {
                    SubstatDraftRow(defaults[idx], "", false)
                } else {
                    SubstatDraftRow(null, "", false)
                }
            }
        )
    }

    fun allowedMainStatsFor(targetSlot: GearSlot): List<StatType> = when (targetSlot) {
        GearSlot.WEAPON -> listOf(StatType.ATK)
        GearSlot.HELMET -> listOf(StatType.HP)
        GearSlot.ARMOR -> listOf(StatType.DEF)
        GearSlot.NECKLACE -> listOf(
            StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.HP_PCT, StatType.DEF_PCT, StatType.ATK_PCT,
            StatType.HP, StatType.DEF, StatType.ATK
        )
        GearSlot.RING -> listOf(
            StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT, StatType.EFF, StatType.RES,
            StatType.ATK, StatType.HP, StatType.DEF
        )
        GearSlot.BOOTS -> listOf(
            StatType.SPD, StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT,
            StatType.ATK, StatType.HP, StatType.DEF
        )
    }

    fun recalcDefaultMainValue(s: GearSlot, mt: StatType, enh: Int, lvl: Int) {
        val std = EpicSevenRules.standardMainStatAtEnhance(s, mt, enh, lvl)
        mainValueText = formatPlainNumber(std)
    }

    val previewPiece = remember(slot, set, rarity, itemLevel, enhance, mainType, mainValueText, subRows, locked, equippedHeroId) {
        val subs = subRows.mapNotNull { row ->
            val t = row.type ?: return@mapNotNull null
            val v = row.valueText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@mapNotNull null
            SubstatEntry(t, v, row.isModded)
        }.distinctBy { it.type }
        val mainVal = mainValueText.replace(',', '.').toDoubleOrNull()
            ?: EpicSevenRules.standardMainStatAtEnhance(slot, mainType, enhance, itemLevel)
        val raw = GearPiece(
            id = initialPiece?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
            profileId = initialPiece?.profileId ?: "",
            slot = slot,
            set = set,
            rarity = rarity,
            enhanceLevel = enhance,
            itemLevel = itemLevel,
            mainStatType = mainType,
            mainStatValue = mainVal,
            substats = subs,
            locked = locked,
            equippedHeroId = equippedHeroId
        )
        val rep = EpicSevenRules.analyzeEquipment(raw, catalogHeroes)
        raw.copy(gearScore = rep.gearScore, potentialScore = rep.potentialScore, qualityTier = rep.qualityTier)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = E7CardSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        initialPiece?.id?.startsWith("scan_") == true -> "Confirmar Peça Lida (IA)"
                        isEditingExisting -> "Editar Equipamento"
                        else -> "Novo Equipamento"
                    },
                    color = E7Gold,
                    style = MaterialTheme.typography.titleMedium
                )
                QualityTierBadge(tier = previewPiece.qualityTier)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onScanWithAi,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.DocumentScanner, null, modifier = Modifier.size(16.dp), tint = E7MysticPurple)
                    Spacer(Modifier.width(6.dp))
                    Text("Preencher de Print com IA", color = E7MysticPurple)
                }

                if (!scanNotes.isNullOrBlank()) {
                    Text(
                        text = "Obs. da IA: $scanNotes",
                        style = MaterialTheme.typography.labelSmall,
                        color = E7Amber
                    )
                }

                Text("Slot:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GearSlot.entries.forEach { s ->
                        FilterChip(
                            selected = slot == s,
                            onClick = {
                                slot = s
                                val allowed = allowedMainStatsFor(s)
                                if (mainType !in allowed) mainType = allowed.first()
                                recalcDefaultMainValue(s, mainType, enhance, itemLevel)
                            },
                            label = { Text(s.shortLabel) }
                        )
                    }
                }

                Text("Set (${set.bonusSummary}):", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GearSet.entries.forEach { st ->
                        FilterChip(
                            selected = set == st,
                            onClick = { set = st },
                            label = { Text(st.displayName) }
                        )
                    }
                }

                Text("Raridade & Nível do Item:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(GearRarity.EPIC, GearRarity.HEROIC, GearRarity.RARE).forEach { r ->
                        FilterChip(selected = rarity == r, onClick = { rarity = r }, label = { Text(r.label) })
                    }
                    listOf(85, 88, 90).forEach { lvl ->
                        FilterChip(
                            selected = itemLevel == lvl,
                            onClick = {
                                itemLevel = lvl
                                recalcDefaultMainValue(slot, mainType, enhance, lvl)
                            },
                            label = { Text("i$lvl") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aprimoramento: +$enhance", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0, 9, 12, 15).forEach { lvl ->
                            FilterChip(
                                selected = enhance == lvl,
                                onClick = {
                                    enhance = lvl
                                    recalcDefaultMainValue(slot, mainType, lvl, itemLevel)
                                },
                                label = { Text("+$lvl") }
                            )
                        }
                    }
                }
                Slider(
                    value = enhance.toFloat(),
                    onValueChange = {
                        val next = it.roundToInt()
                        if (next != enhance) {
                            enhance = next
                            recalcDefaultMainValue(slot, mainType, next, itemLevel)
                        }
                    },
                    valueRange = 0f..15f
                )

                Text("Atributo Principal:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allowedMainStatsFor(slot).forEach { mt ->
                        FilterChip(
                            selected = mainType == mt,
                            onClick = {
                                mainType = mt
                                recalcDefaultMainValue(slot, mt, enhance, itemLevel)
                            },
                            label = { Text(mt.shortLabel) }
                        )
                    }
                }
                OutlinedTextField(
                    value = mainValueText,
                    onValueChange = { mainValueText = it },
                    label = { Text("Valor Principal (${mainType.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Substats (até 4):", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                subRows.forEachIndexed { idx, row ->
                    SubstatEditorRow(
                        row = row,
                        excludedMain = mainType,
                        onUpdate = { updated ->
                            subRows = subRows.toMutableList().apply { set(idx, updated) }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val heroLabel = equippedHeroId?.let { id ->
                        catalogHeroes.find { it.id == id }?.name ?: id
                    } ?: "Livre no Inventário"
                    OutlinedButton(
                        onClick = { showHeroSelector = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Person, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(heroLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = locked,
                        onClick = { locked = !locked },
                        leadingIcon = {
                            Icon(if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen, null, modifier = Modifier.size(15.dp))
                        },
                        label = { Text(if (locked) "Travado" else "Livre") }
                    )
                }

                HorizontalDivider(color = E7BorderSubtle)
                Text(
                    text = "Prévia: ${previewPiece.gearScore} GS • Potencial +15: ${previewPiece.potentialScore}",
                    style = MaterialTheme.typography.labelMedium,
                    color = E7Gold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(previewPiece) },
                modifier = Modifier.testTag("save_gear_button")
            ) {
                Text("Salvar Peça")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    if (showHeroSelector) {
        var heroQuery by remember { mutableStateOf("") }
        val filteredHeroes = remember(catalogHeroes, heroQuery) {
            val q = heroQuery.trim().lowercase()
            val matches = if (q.isBlank()) catalogHeroes else catalogHeroes.filter { it.name.lowercase().contains(q) }
            matches.take(60)
        }
        AlertDialog(
            onDismissRequest = { showHeroSelector = false },
            containerColor = E7CardSurface,
            title = { Text("Equipado em qual herói?", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heroQuery,
                        onValueChange = { heroQuery = it },
                        label = { Text("Buscar herói...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        item {
                            TextButton(
                                onClick = {
                                    equippedHeroId = null
                                    showHeroSelector = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Nenhum (Livre no Inventário)", color = E7Green)
                            }
                        }
                        items(filteredHeroes, key = { it.id }) { hero ->
                            TextButton(
                                onClick = {
                                    equippedHeroId = hero.id
                                    showHeroSelector = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${hero.name} (${hero.element.label} ${hero.heroClass.label})", color = E7TextPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHeroSelector = false }) { Text("Fechar") }
            }
        )
    }
}

@Composable
private fun SubstatEditorRow(
    row: SubstatDraftRow,
    excludedMain: StatType,
    onUpdate: (SubstatDraftRow) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1.1f)) {
            OutlinedButton(
                onClick = { expanded = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = row.type?.shortLabel ?: "Nenhum",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (row.type != null) E7TechBlue else E7TextSecondary
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Nenhum") },
                    onClick = {
                        onUpdate(row.copy(type = null, valueText = "", isModded = false))
                        expanded = false
                    }
                )
                StatType.entries.filter { it != excludedMain }.forEach { stat ->
                    DropdownMenuItem(
                        text = { Text("${stat.shortLabel} (${stat.label})") },
                        onClick = {
                            onUpdate(row.copy(type = stat))
                            expanded = false
                        }
                    )
                }
            }
        }
        OutlinedTextField(
            value = row.valueText,
            onValueChange = { onUpdate(row.copy(valueText = it)) },
            enabled = row.type != null,
            label = { Text("Valor") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = row.isModded,
            enabled = row.type != null,
            onClick = { onUpdate(row.copy(isModded = !row.isModded)) },
            label = { Text("Gema") }
        )
    }
}

private fun formatPlainNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else ((value * 10.0).roundToInt() / 10.0).toString()
}
