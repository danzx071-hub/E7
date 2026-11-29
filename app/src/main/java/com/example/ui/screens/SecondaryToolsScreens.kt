package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.data.catalog.MetaCatalog
import com.example.data.io.ImportValidationResult
import com.example.data.prefs.UserPreferences
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.SimulatorState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtifactsScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var selectedClass by remember { mutableStateOf<HeroClass?>(null) }
    var selectedObjective by remember { mutableStateOf<BuildObjective?>(null) }
    var previewLevel by remember { mutableIntStateOf(30) }

    val filtered = remember(selectedClass, selectedObjective) {
        E7Catalog.artifacts.filter { art ->
            if (selectedClass != null && art.compatibleClass != null && art.compatibleClass != selectedClass) return@filter false
            if (selectedObjective != null && selectedObjective !in art.recommendedObjectives) return@filter false
            true
        }
    }

    Scaffold(
        containerColor = E7BgPrimary,
        topBar = {
            TopAppBar(
                title = { Text(strings.artifactsTitle, color = E7Gold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.fillMaxWidth().background(E7BgSecondary).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Simular Nível do Artefato: +$previewLevel", style = MaterialTheme.typography.labelLarge, color = E7TechBlue)
                    Text("${filtered.size} artefatos", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                }
                Slider(value = previewLevel.toFloat(), onValueChange = { previewLevel = it.roundToInt() }, valueRange = 0f..30f)

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeroClass.entries.forEach { hc ->
                        FilterChip(
                            selected = selectedClass == hc,
                            onClick = { selectedClass = if (selectedClass == hc) null else hc },
                            label = { Text(hc.label) }
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BuildObjective.RTA, BuildObjective.ARENA, BuildObjective.GUILD_WAR, BuildObjective.HUNT).forEach { obj ->
                        FilterChip(
                            selected = selectedObjective == obj,
                            onClick = { selectedObjective = if (selectedObjective == obj) null else obj },
                            label = { Text(obj.label) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { art ->
                    val effectVal = EpicSevenRules.artifactEffectValue(art, previewLevel)
                    val (atkBonus, hpBonus) = EpicSevenRules.artifactBonusStats(art, previewLevel)
                    val heroNames = art.recommendedHeroIds.mapNotNull { E7Catalog.heroById(it)?.name }.joinToString(", ")

                    GlassCard(borderColor = E7Gold.copy(alpha = 0.4f)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(art.name, style = MaterialTheme.typography.titleSmall, color = E7Gold)
                                Text(art.compatibleClass?.label ?: "Todas Classes", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                            }
                            Text(
                                text = art.effectTemplate.replace("{val}", String.format("%.1f", effectVal)),
                                style = MaterialTheme.typography.bodySmall,
                                color = E7TextPrimary
                            )
                            Text(
                                text = "Bônus +$previewLevel: +$atkBonus ATK • +$hpBonus HP",
                                style = MaterialTheme.typography.labelSmall,
                                color = E7Green
                            )
                            if (heroNames.isNotBlank()) {
                                Text("Heróis: $heroNames", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetaAnalyzerScreen(
    onBack: () -> Unit,
    onSelectHero: (String) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var selectedModeIdx by remember { mutableIntStateOf(0) }
    val snapshot = MetaCatalog.snapshots[selectedModeIdx]

    Scaffold(
        containerColor = E7BgPrimary,
        topBar = {
            TopAppBar(
                title = { Text(strings.metaTitle, color = E7Gold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().background(E7BgSecondary).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetaCatalog.snapshots.forEachIndexed { idx, snap ->
                    FilterChip(
                        selected = selectedModeIdx == idx,
                        onClick = { selectedModeIdx = idx },
                        label = { Text(snap.mode) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(borderColor = E7TechBlue.copy(alpha = 0.5f)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(snapshot.seasonTitle, style = MaterialTheme.typography.titleSmall, color = E7Gold)
                            Text("Fonte: ${snapshot.sourceAttribution}", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                            Text("Atualizado em: ${snapshot.lastUpdated}", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                            Text(snapshot.disclaimer, style = MaterialTheme.typography.bodySmall, color = E7Amber)
                        }
                    }
                }

                item {
                    SectionHeader(title = "SETS MAIS UTILIZADOS (${snapshot.mode})")
                    Spacer(Modifier.height(6.dp))
                    GlassCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            snapshot.topSetsDistribution.forEach { (set, pct) ->
                                StatBarRow(set.displayName, "$pct%", pct / 60f, E7TechBlue)
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = "HERÓIS & VELOCIDADES POPULARES")
                }

                items(snapshot.topHeroes, key = { it.heroId }) { entry ->
                    val hero = E7Catalog.heroById(entry.heroId)
                    val art = E7Catalog.artifactById(entry.topArtifactId)
                    if (hero != null) {
                        GlassCard(onClick = { onSelectHero(hero.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeroPortraitEmblem(hero = hero, size = 50.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(hero.name, style = MaterialTheme.typography.titleSmall, color = E7TextPrimary)
                                        Text("Pick ${entry.pickRatePct}% • Win ${entry.winRatePct}%", style = MaterialTheme.typography.labelSmall, color = E7Green)
                                    }
                                    Text("Speed comum: ${entry.speedBracketLabel} (Média ${entry.avgSpeed})", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                                    Text(entry.commonStatsSummary, style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        entry.topSets.forEach { SetBadgeChip(it) }
                                        if (art != null) {
                                            Text("• ${art.name}", style = MaterialTheme.typography.labelSmall, color = E7Gold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulatorScreen(
    catalogHeroes: List<HeroCatalogEntry>,
    simState: SimulatorState,
    allGear: List<GearPiece>,
    onBack: () -> Unit,
    onSelectHero: (String) -> Unit,
    onUpdatePiece: (GearSlot, GearPiece) -> Unit,
    onUpdateArtifact: (String?, Int) -> Unit,
    onReset: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val hero = E7Catalog.heroById(simState.heroCatalogId) ?: catalogHeroes.firstOrNull() ?: E7Catalog.heroes.first()
    var showHeroPicker by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<GearSlot?>(null) }

    Scaffold(
        containerColor = E7BgPrimary,
        topBar = {
            TopAppBar(
                title = { Text(strings.simulatorTitle, color = E7Gold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                actions = {
                    TextButton(onClick = onReset, modifier = Modifier.testTag("simulator_reset_button")) {
                        Icon(Icons.Filled.RestartAlt, null, tint = E7Red)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.resetButton, color = E7Red)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(borderColor = E7Gold.copy(alpha = 0.5f), onClick = { showHeroPicker = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroPortraitEmblem(hero = hero, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${hero.name} (Sandbox Isolado)", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                            Text("Alterações aqui não modificam a conta real.", style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                        }
                        Text("Trocar", color = E7TechBlue, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Live Stats Comparison vs Original
            val base = simState.baselineStats
            val sim = simState.simulatedStats
            if (sim != null && base != null) {
                val deltas = EpicSevenRules.computeDeltas(sim, base, sim.totalGearScore, base.totalGearScore)
                item {
                    GlassCard(borderColor = E7TechBlue.copy(alpha = 0.5f)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ATRIBUTOS SIMULADOS", style = MaterialTheme.typography.titleSmall, color = E7TechBlue)
                            if (sim.activeSets.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sim.activeSets.forEach { SetBadgeChip(it) }
                                }
                            }
                            StatBarRow("ATK", "${sim.atk}", sim.atk / 5200f, E7Red, if (deltas.atk != 0) "${if (deltas.atk > 0) "+" else ""}${deltas.atk}" else null, deltas.atk >= 0)
                            StatBarRow("HP", "${sim.hp}", sim.hp / 30000f, E7Green, if (deltas.hp != 0) "${if (deltas.hp > 0) "+" else ""}${deltas.hp}" else null, deltas.hp >= 0)
                            StatBarRow("DEF", "${sim.def}", sim.def / 2600f, E7Gold, if (deltas.def != 0) "${if (deltas.def > 0) "+" else ""}${deltas.def}" else null, deltas.def >= 0)
                            StatBarRow("SPD", "${sim.spd}", sim.spd / 320f, E7TechBlue, if (deltas.spd != 0) "${if (deltas.spd > 0) "+" else ""}${deltas.spd}" else null, deltas.spd >= 0)
                            StatBarRow("CC%", "${sim.critChance}%", (sim.critChance / 100.0).toFloat(), E7Amber, if (deltas.critChance != 0.0) "${if (deltas.critChance > 0) "+" else ""}${deltas.critChance}%" else null, deltas.critChance >= 0)
                            StatBarRow("CD%", "${sim.critDmg}%", (sim.critDmg / 350.0).toFloat(), E7Red, if (deltas.critDmg != 0.0) "${if (deltas.critDmg > 0) "+" else ""}${deltas.critDmg}%" else null, deltas.critDmg >= 0)
                            StatBarRow("EFF%", "${sim.eff}%", (sim.eff / 200.0).toFloat(), E7MysticPurple, if (deltas.eff != 0.0) "${if (deltas.eff > 0) "+" else ""}${deltas.eff}%" else null, deltas.eff >= 0)
                            StatBarRow("RES%", "${sim.res}%", (sim.res / 250.0).toFloat(), E7Green, if (deltas.res != 0.0) "${if (deltas.res > 0) "+" else ""}${deltas.res}%" else null, deltas.res >= 0)
                        }
                    }
                }
            }

            // Artifact Level Simulation
            item {
                val art = E7Catalog.artifactById(simState.artifactId)
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Artefato Simulado: ${art?.name ?: "Nenhum"} (+${simState.artifactLevel})", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        Slider(
                            value = simState.artifactLevel.toFloat(),
                            onValueChange = { onUpdateArtifact(simState.artifactId, it.roundToInt()) },
                            valueRange = 0f..30f
                        )
                    }
                }
            }

            // 6 Editable Slots
            items(GearSlot.entries, key = { it.name }) { slot ->
                val piece = simState.simulatedSlots[slot]
                if (piece != null) {
                    GearPieceCompactCard(
                        piece = piece,
                        onClick = { editingSlot = slot }
                    )
                } else {
                    GlassCard(onClick = { editingSlot = slot }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${slot.label} (Vazio)", style = MaterialTheme.typography.titleSmall, color = E7TextSecondary)
                            Text("Simular Peça", color = E7TechBlue, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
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
            title = { Text("Escolher Herói no Simulador", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Buscar herói...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(pickerHeroes, key = { it.id }) { h ->
                            TextButton(onClick = { onSelectHero(h.id); showHeroPicker = false }, modifier = Modifier.fillMaxWidth()) {
                                Text(h.name, color = E7TextPrimary, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHeroPicker = false }) { Text("Fechar") } }
        )
    }

    editingSlot?.let { slot ->
        val current = simState.simulatedSlots[slot]
        val slotCandidates = allGear.filter { it.slot == slot }
        var simEnhance by remember(current) { mutableIntStateOf(current?.enhanceLevel ?: 15) }
        var simMainType by remember(current) { mutableStateOf(current?.mainStatType ?: StatType.SPD) }
        var simSet by remember(current) { mutableStateOf(current?.set ?: GearSet.SPEED) }
        var gemSpdBonus by remember { mutableStateOf("0") }

        AlertDialog(
            onDismissRequest = { editingSlot = null },
            containerColor = E7CardSurface,
            title = { Text("Simular ${slot.label}", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (current != null) {
                        Text("Enhance Simulado: +$simEnhance", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                        Slider(value = simEnhance.toFloat(), onValueChange = { simEnhance = it.roundToInt() }, valueRange = 0f..15f)
                        Text("Set:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(GearSet.SPEED, GearSet.COUNTER, GearSet.DESTRUCTION, GearSet.LIFESTEAL, GearSet.CRITICAL, GearSet.PENETRATION, GearSet.IMMUNITY, GearSet.TORRENT).forEach { s ->
                                FilterChip(selected = simSet == s, onClick = { simSet = s }, label = { Text(s.displayName) })
                            }
                        }
                        if (slot in listOf(GearSlot.NECKLACE, GearSlot.RING, GearSlot.BOOTS)) {
                            Text("Main Stat:", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT, StatType.SPD, StatType.EFF, StatType.RES).forEach { st ->
                                    FilterChip(selected = simMainType == st, onClick = { simMainType = st }, label = { Text(st.shortLabel) })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = gemSpdBonus,
                            onValueChange = { gemSpdBonus = it.filter { c -> c.isDigit() } },
                            label = { Text("Simular Gema de SPD (+)") },
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                val newMainVal = EpicSevenRules.standardMainStatAtEnhance(slot, simMainType, simEnhance, current.itemLevel)
                                val extraSpd = gemSpdBonus.toDoubleOrNull() ?: 0.0
                                val newSubs = if (extraSpd > 0) {
                                    current.substats.filter { it.type != StatType.SPD } + SubstatEntry(StatType.SPD, extraSpd, isModded = true)
                                } else current.substats
                                val updated = current.copy(
                                    set = simSet,
                                    enhanceLevel = simEnhance,
                                    mainStatType = simMainType,
                                    mainStatValue = newMainVal,
                                    substats = newSubs
                                )
                                val rep = EpicSevenRules.analyzeEquipment(updated, E7Catalog.heroes)
                                onUpdatePiece(slot, updated.copy(gearScore = rep.gearScore, potentialScore = rep.potentialScore, qualityTier = rep.qualityTier))
                                editingSlot = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Aplicar Simulação na Peça") }
                        HorizontalDivider(color = E7BorderSubtle)
                    }
                    Text("Ou Trocar por Peça da Conta:", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                    LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                        items(slotCandidates, key = { it.id }) { candidate ->
                            TextButton(onClick = { onUpdatePiece(slot, candidate); editingSlot = null }, modifier = Modifier.fillMaxWidth()) {
                                Text("${candidate.set.displayName} ${candidate.mainStatType.shortLabel} (${candidate.gearScore} GS)", color = E7TextPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editingSlot = null }) { Text("Fechar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManagerScreen(
    profiles: List<AccountProfile>,
    activeProfileId: String,
    importResult: ImportValidationResult?,
    onBack: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (String, String, Boolean) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onImportJson: (String, Boolean) -> Unit,
    onExportJson: suspend () -> String,
    onClearImportResult: () -> Unit,
    onOpenGearScanner: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showNewProfileDialog by remember { mutableStateOf(false) }
    var showPasteImportDialog by remember { mutableStateOf(false) }
    var replaceOnImport by remember { mutableStateOf(false) }

    val openJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                onImportJson(content, replaceOnImport)
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val exported = onExportJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(exported) }
                }
            }
        }
    }

    Scaffold(
        containerColor = E7BgPrimary,
        topBar = {
            TopAppBar(
                title = { Text(strings.accountManagerTitle, color = E7Gold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "PERFIS DA CONTA",
                    trailing = {
                        TextButton(onClick = { showNewProfileDialog = true }) {
                            Icon(Icons.Filled.Add, null)
                            Text("Novo Perfil")
                        }
                    }
                )
            }

            items(profiles, key = { it.id }) { p ->
                val isActive = p.id == activeProfileId
                GlassCard(
                    borderColor = if (isActive) E7Gold else E7BorderSubtle,
                    onClick = { onSelectProfile(p.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(p.name, style = MaterialTheme.typography.titleSmall, color = if (isActive) E7Gold else E7TextPrimary)
                            Text("Servidor: ${p.server}${if (isActive) " • ATIVO" else ""}", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                        }
                        if (profiles.size > 1) {
                            IconButton(onClick = { onDeleteProfile(p.id) }) {
                                Icon(Icons.Filled.DeleteOutline, "Delete Profile", tint = E7Red)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "MONTAR CONTA PELO CELULAR (SEM PC)",
                    subtitle = "Crie um perfil limpo acima e importe seus itens por print do jogo."
                )
            }

            item {
                GlassCard(borderColor = E7MysticPurple) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Adicione seus equipamentos tirando print no Epic Seven e deixando a IA preencher todos os atributos automaticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7TextSecondary
                        )
                        Button(
                            onClick = onOpenGearScanner,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = E7MysticPurple, contentColor = E7TextPrimary)
                        ) {
                            Icon(Icons.Filled.DocumentScanner, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Cadastrar Equipamentos / Ler Print (IA)")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "IMPORTAÇÃO & BACKUP (FRIBBELS COMPATÍVEL)",
                    subtitle = "Nenhuma senha da conta Epic Seven é solicitada."
                )
            }

            item {
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Substituir inventário atual ao importar", style = MaterialTheme.typography.bodySmall, color = E7TextPrimary, modifier = Modifier.weight(1f))
                            Switch(checked = replaceOnImport, onCheckedChange = { replaceOnImport = it })
                        }
                        Button(
                            onClick = { openJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = E7TechBlue, contentColor = E7BgPrimary)
                        ) {
                            Icon(Icons.Filled.FileOpen, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Importar Arquivo JSON (Fribbels / Backup)")
                        }
                        OutlinedButton(
                            onClick = { showPasteImportDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.ContentPaste, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Colar JSON Fribbels Manualmente")
                        }
                        Button(
                            onClick = { saveJsonLauncher.launch("e7_optimizer_backup.json") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = E7Gold, contentColor = E7BgPrimary)
                        ) {
                            Icon(Icons.Filled.SaveAlt, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Exportar Backup JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportJson()
                                    clipboard.setText(AnnotatedString(json))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.ContentCopy, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Copiar JSON para Área de Transferência")
                        }
                    }
                }
            }

            if (importResult != null) {
                item {
                    GlassCard(borderColor = if (importResult.errors.isEmpty()) E7Green else E7Red) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Relatório de Validação", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                                IconButton(onClick = onClearImportResult) { Icon(Icons.Filled.Close, null) }
                            }
                            Text("Importados: ${importResult.gearPieces.size} equipamentos, ${importResult.heroes.size} heróis.", style = MaterialTheme.typography.bodySmall, color = E7Green)
                            importResult.errors.forEach { Text("Erro: $it", style = MaterialTheme.typography.bodySmall, color = E7Red) }
                            importResult.warnings.take(6).forEach { Text("Aviso: $it", style = MaterialTheme.typography.labelSmall, color = E7Amber) }
                        }
                    }
                }
            }
        }
    }

    if (showNewProfileDialog) {
        var name by remember { mutableStateOf("") }
        var server by remember { mutableStateOf("Global") }
        var seedStarter by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showNewProfileDialog = false },
            containerColor = E7CardSurface,
            title = { Text("Novo Perfil de Conta", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome do Perfil") }, singleLine = true)
                    OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text("Servidor (Global / Asia / Europe)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = seedStarter, onCheckedChange = { seedStarter = it })
                        Text("Iniciar com dados modelo", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreateProfile(name, server, seedStarter)
                        showNewProfileDialog = false
                    }
                }) { Text("Criar") }
            },
            dismissButton = { TextButton(onClick = { showNewProfileDialog = false }) { Text("Cancelar") } }
        )
    }

    if (showPasteImportDialog) {
        var pasted by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteImportDialog = false },
            containerColor = E7CardSurface,
            title = { Text("Colar JSON Fribbels", color = E7Gold) },
            text = {
                OutlinedTextField(
                    value = pasted,
                    onValueChange = { pasted = it },
                    label = { Text("{\"items\": [...], \"heroes\": [...]}") },
                    minLines = 5,
                    maxLines = 8
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportJson(pasted, replaceOnImport)
                    showPasteImportDialog = false
                }) { Text("Validar & Importar") }
            },
            dismissButton = { TextButton(onClick = { showPasteImportDialog = false }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (AccentTheme) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onReplayTutorial: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current

    Scaffold(
        containerColor = E7BgPrimary,
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle, color = E7Gold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Idioma / Language / 言語", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = prefs.language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = { Text(lang.displayName) },
                                    modifier = Modifier.testTag("lang_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tema Visual", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccentTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = prefs.accentTheme == theme,
                                    onClick = { onSelectTheme(theme) },
                                    label = { Text(theme.labelKey) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Notificações de Otimização", style = MaterialTheme.typography.bodyMedium, color = E7TextPrimary, modifier = Modifier.weight(1f))
                            Switch(checked = prefs.notificationsEnabled, onCheckedChange = onToggleNotifications)
                        }
                        OutlinedButton(onClick = onReplayTutorial, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.School, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Rever Tutorial Inicial")
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Segurança & Privacidade", style = MaterialTheme.typography.titleSmall, color = E7Green)
                        Text("• Armazenamento 100% local via SQLite/Room.", style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                        Text("• Nunca solicita senha da conta Epic Seven.", style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                        Text("• Nunca descarta equipamentos sem sua confirmação explícita.", style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchDialog(
    catalogHeroes: List<HeroCatalogEntry>,
    gear: List<GearPiece>,
    builds: List<SavedBuild>,
    onDismiss: () -> Unit,
    onSelectHero: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }

    val matchingHeroes = remember(catalogHeroes, query) {
        if (query.isBlank()) catalogHeroes.take(4)
        else catalogHeroes.filter { it.name.contains(query, ignoreCase = true) }.take(8)
    }
    val matchingArtifacts = remember(query) {
        if (query.isBlank()) emptyList()
        else E7Catalog.artifacts.filter { it.name.contains(query, ignoreCase = true) }.take(4)
    }
    val matchingBuilds = remember(query, builds) {
        if (query.isBlank()) emptyList()
        else builds.filter { it.name.contains(query, ignoreCase = true) }.take(4)
    }
    val matchingGearCount = remember(query, gear) {
        if (query.isBlank()) 0
        else gear.count { it.set.displayName.contains(query, ignoreCase = true) || it.slot.label.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = E7CardSurface,
        title = { Text("Busca Global", color = E7Gold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.globalSearchHint, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(matchingHeroes, key = { it.id }) { h ->
                        TextButton(onClick = { onSelectHero(h.id); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Herói: ${h.name} (${h.element.label})", color = E7TechBlue, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    items(matchingArtifacts, key = { it.id }) { a ->
                        Text("Artefato: ${a.name}", style = MaterialTheme.typography.bodySmall, color = E7Gold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    items(matchingBuilds, key = { it.id }) { b ->
                        Text("Build: ${b.name}", style = MaterialTheme.typography.bodySmall, color = E7Green, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    if (matchingGearCount > 0) {
                        item {
                            Text("$matchingGearCount equipamento(s) correspondentes no inventário.", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } }
    )
}

@Composable
fun OnboardingTutorialDialog(
    onFinish: () -> Unit
) {
    val strings = LocalAppStrings.current
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf(
        "Motor Branch & Bound" to "Analise milhares de combinações nos 6 slots em segundo plano com poda inteligente, limites de atributos e Top 100 resultados.",
        "Equipment Analyzer & Build AI" to "Descubra automaticamente o Gear Score real de cada peça, os melhores heróis candidatos e peça recomendações à Build AI (Gemini) baseadas apenas nos seus itens reais.",
        "Offline-First & Compatível com Fribbels" to "Importe e exporte JSON do Fribbels, simule upgrades no Sandbox sem alterar sua conta e compare builds lado a lado."
    )

    AlertDialog(
        onDismissRequest = onFinish,
        containerColor = E7CardSurface,
        title = { Text(strings.tutorialTitle, color = E7Gold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(steps[step].first, style = MaterialTheme.typography.titleMedium, color = E7TechBlue)
                Text(steps[step].second, style = MaterialTheme.typography.bodyMedium, color = E7TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    steps.indices.forEach { idx ->
                        Surface(
                            modifier = Modifier.height(6.dp).weight(1f),
                            shape = RoundedCornerShape(3.dp),
                            color = if (idx <= step) E7Gold else E7BgPrimary
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (step < steps.lastIndex) step++ else onFinish()
            }) {
                Text(if (step < steps.lastIndex) strings.nextStep else strings.finishTutorial)
            }
        },
        dismissButton = {
            TextButton(onClick = onFinish) { Text(strings.skipTutorial) }
        }
    )
}
