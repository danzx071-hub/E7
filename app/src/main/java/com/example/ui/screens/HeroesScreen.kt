package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun HeroesScreen(
    catalogHeroes: List<HeroCatalogEntry>,
    accountHeroes: List<AccountHero>,
    allGear: List<GearPiece>,
    isSyncingHeroes: Boolean,
    onRefreshCatalog: () -> Unit,
    onSelectHero: (String) -> Unit,
    onToggleFavorite: (AccountHero) -> Unit,
    onRegisterHero: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedElement by remember { mutableStateOf<Element?>(null) }
    var selectedClass by remember { mutableStateOf<HeroClass?>(null) }
    var selectedRarity by remember { mutableStateOf<Int?>(null) }
    var contentFilter by remember { mutableStateOf("ALL") } // ALL, PVP, PVE
    var onlyFavorites by remember { mutableStateOf(false) }
    var onlyUnoptimized by remember { mutableStateOf(false) }

    val accountHeroMap = remember(accountHeroes) { accountHeroes.associateBy { it.heroCatalogId } }
    val gearByHero = remember(allGear) { allGear.filter { it.equippedHeroId != null }.groupBy { it.equippedHeroId!! } }

    val filteredHeroes = remember(
        catalogHeroes, searchQuery, selectedElement, selectedClass, selectedRarity, contentFilter, onlyFavorites, onlyUnoptimized, accountHeroMap, gearByHero
    ) {
        catalogHeroes.filter { hero ->
            if (searchQuery.isNotBlank() &&
                !hero.name.contains(searchQuery, ignoreCase = true) &&
                !hero.pvpRole.contains(searchQuery, ignoreCase = true) &&
                !hero.pveRole.contains(searchQuery, ignoreCase = true)
            ) return@filter false
            if (selectedElement != null && hero.element != selectedElement) return@filter false
            if (selectedClass != null && hero.heroClass != selectedClass) return@filter false
            if (selectedRarity != null && hero.rarity != selectedRarity) return@filter false
            if (contentFilter == "PVP" && hero.pvpRole.contains("PvE Specialist", ignoreCase = true)) return@filter false
            if (contentFilter == "PVE" && hero.pveRole.contains("Niche", ignoreCase = true)) return@filter false
            val owned = accountHeroMap[hero.id]
            if (onlyFavorites && owned?.isFavorite != true) return@filter false
            val eqCount = gearByHero[hero.id]?.size ?: 0
            if (onlyUnoptimized && eqCount == 6) return@filter false
            true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(E7BgPrimary)
    ) {
        // Search + Filter Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(E7BgSecondary)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredHeroes.size} / ${catalogHeroes.size} heróis (Base Fribbels)",
                    style = MaterialTheme.typography.labelMedium,
                    color = E7Gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onRefreshCatalog,
                    enabled = !isSyncingHeroes,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (isSyncingHeroes) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = E7TechBlue)
                        Spacer(Modifier.width(6.dp))
                        Text("Sincronizando...", style = MaterialTheme.typography.labelSmall, color = E7TechBlue, maxLines = 1, softWrap = false)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Sincronizar Heróis", modifier = Modifier.size(16.dp), tint = E7TechBlue)
                        Spacer(Modifier.width(4.dp))
                        Text("Atualizar Base", style = MaterialTheme.typography.labelSmall, color = E7TechBlue, maxLines = 1, softWrap = false)
                    }
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar herói, função PvP ou PvE...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = E7TechBlue) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, "Limpar")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_search_input"),
                shape = RoundedCornerShape(12.dp)
            )

            // Element & Quick Toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = onlyFavorites,
                    onClick = { onlyFavorites = !onlyFavorites },
                    label = { Text("Favoritos") },
                    leadingIcon = { Icon(Icons.Filled.Favorite, null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = onlyUnoptimized,
                    onClick = { onlyUnoptimized = !onlyUnoptimized },
                    label = { Text("Não Otimizados") }
                )
                listOf("ALL" to "Todos", "PVP" to "PvP", "PVE" to "PvE").forEach { (key, label) ->
                    FilterChip(
                        selected = contentFilter == key,
                        onClick = { contentFilter = key },
                        label = { Text(label) }
                    )
                }
                Element.entries.forEach { el ->
                    FilterChip(
                        selected = selectedElement == el,
                        onClick = { selectedElement = if (selectedElement == el) null else el },
                        label = { Text(el.label) }
                    )
                }
            }

            // Class & Rarity filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(5, 4, 3).forEach { stars ->
                    FilterChip(
                        selected = selectedRarity == stars,
                        onClick = { selectedRarity = if (selectedRarity == stars) null else stars },
                        label = { Text("${stars}★") }
                    )
                }
                HeroClass.entries.forEach { hc ->
                    FilterChip(
                        selected = selectedClass == hc,
                        onClick = { selectedClass = if (selectedClass == hc) null else hc },
                        label = { Text(hc.label) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredHeroes, key = { it.id }) { hero ->
                val owned = accountHeroMap[hero.id]
                val equipped = gearByHero[hero.id].orEmpty()
                val art = E7Catalog.artifactById(owned?.artifactId)
                val stats = if (equipped.isNotEmpty()) {
                    EpicSevenRules.calculateHeroStats(hero, equipped, art, owned?.artifactLevel ?: 15)
                } else null

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_card_${hero.id}"),
                    borderColor = if (equipped.size == 6) E7Gold.copy(alpha = 0.45f) else E7BorderSubtle,
                    onClick = { onSelectHero(hero.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroPortraitEmblem(hero = hero, size = 56.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = hero.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = E7TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (owned != null) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = E7Green.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${equipped.size}/6",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (equipped.size == 6) E7Green else E7Amber,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${hero.element.label} • ${hero.heroClass.label} • ${hero.archetypeTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = E7TextSecondary
                            )
                            if (stats != null) {
                                Text(
                                    text = "SPD ${stats.spd} • ATK ${stats.atk} • HP ${stats.hp} • GS ${stats.totalGearScore}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = E7TechBlue
                                )
                            } else {
                                Text(
                                    text = hero.pvpRole,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = E7TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (owned != null) {
                            IconButton(onClick = { onToggleFavorite(owned) }) {
                                Icon(
                                    imageVector = if (owned.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (owned.isFavorite) E7Red else E7TextMuted
                                )
                            }
                        } else {
                            IconButton(onClick = { onRegisterHero(hero.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.AddCircleOutline,
                                    contentDescription = "Add Hero",
                                    tint = E7TechBlue
                                )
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
fun HeroDetailScreen(
    heroId: String,
    accountHero: AccountHero?,
    equippedGear: List<GearPiece>,
    onBack: () -> Unit,
    onOptimizeHero: (String) -> Unit,
    onBuildAiHero: (String) -> Unit,
    onSimulateHero: (String) -> Unit,
    onRegisterHero: (String) -> Unit,
    onUpdateArtifact: (AccountHero, String?, Int) -> Unit
) {
    BackHandler { onBack() }

    val hero = E7Catalog.heroById(heroId)
    if (hero == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Herói não encontrado", color = E7TextSecondary)
        }
        return
    }

    val artifact = E7Catalog.artifactById(accountHero?.artifactId)
    val artLevel = accountHero?.artifactLevel ?: 15
    val calcStats = EpicSevenRules.calculateHeroStats(hero, equippedGear, artifact, artLevel)
    var showArtifactPicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = E7BgPrimary,
        topBar = {
            TopAppBar(
                title = { Text(hero.name, style = MaterialTheme.typography.headlineSmall, color = E7Gold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = E7TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = E7BgSecondary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Card
            item {
                GlassCard(borderColor = elementColor(hero.element).copy(alpha = 0.6f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            HeroPortraitEmblem(hero = hero, size = 72.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(hero.name, style = MaterialTheme.typography.headlineSmall, color = E7TextPrimary)
                                Text(
                                    text = "${hero.rarity}★ ${hero.element.label} ${hero.heroClass.label} • ${hero.archetypeTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = E7Gold
                                )
                                Text("PvP: ${hero.pvpRole}", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                                Text("PvE: ${hero.pveRole}", style = MaterialTheme.typography.labelSmall, color = E7Green)
                            }
                        }
                        if (accountHero == null) {
                            OutlinedButton(
                                onClick = { onRegisterHero(hero.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Registrar Herói na Conta")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOptimizeHero(hero.id) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = E7TechBlue, contentColor = E7BgPrimary)
                            ) {
                                Icon(Icons.Filled.Tune, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Otimizar", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onBuildAiHero(hero.id) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = E7MysticPurple, contentColor = E7BgPrimary)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Build AI", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onSimulateHero(hero.id) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.Science, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Simular", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Combat Stats (Calculated vs Base)
            item {
                SectionHeader(
                    title = "ATRIBUTOS (${equippedGear.size}/6 EQUIPADOS)",
                    subtitle = "GS Total: ${calcStats.totalGearScore} • EHP: ${calcStats.ehp.roundToInt()}"
                )
                Spacer(Modifier.height(6.dp))
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (calcStats.activeSets.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                calcStats.activeSets.forEach { SetBadgeChip(it) }
                            }
                        }
                        StatBarRow("ATK (Base ${hero.baseStats.atk})", "${calcStats.atk}", calcStats.atk / 5200f, E7Red)
                        StatBarRow("HP (Base ${hero.baseStats.hp})", "${calcStats.hp}", calcStats.hp / 30000f, E7Green)
                        StatBarRow("DEF (Base ${hero.baseStats.def})", "${calcStats.def}", calcStats.def / 2600f, E7Gold)
                        StatBarRow("Speed (Base ${hero.baseStats.spd})", "${calcStats.spd}", calcStats.spd / 320f, E7TechBlue)
                        StatBarRow("Crit Chance", "${calcStats.critChance}%", (calcStats.critChance / 100.0).toFloat(), E7Amber)
                        StatBarRow("Crit Damage", "${calcStats.critDmg}%", (calcStats.critDmg / 350.0).toFloat(), E7Red)
                        StatBarRow("Effectiveness", "${calcStats.eff}%", (calcStats.eff / 200.0).toFloat(), E7MysticPurple)
                        StatBarRow("Effect Resistance", "${calcStats.res}%", (calcStats.res / 250.0).toFloat(), E7Green)
                    }
                }
            }

            // Equipped Artifact Card
            if (accountHero != null) {
                item {
                    SectionHeader(title = "ARTEFATO EQUIPADO")
                    Spacer(Modifier.height(6.dp))
                    GlassCard(onClick = { showArtifactPicker = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artifact?.name ?: "Nenhum Artefato", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                                if (artifact != null) {
                                    val valNow = EpicSevenRules.artifactEffectValue(artifact, artLevel)
                                    Text(
                                        text = "+$artLevel • ${artifact.effectTemplate.replace("{val}", String.format("%.1f", valNow))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = E7TextSecondary
                                    )
                                }
                            }
                            Icon(Icons.Filled.Edit, contentDescription = "Change Artifact", tint = E7TechBlue)
                        }
                    }
                }
            }

            // Passive & Skills with Multipliers
            item {
                SectionHeader(title = "HABILIDADES & MULTIPLICADORES")
                Spacer(Modifier.height(6.dp))
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Passiva / Mecânica Chave: ${hero.passiveSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = E7Gold
                        )
                        HorizontalDivider(color = E7BorderSubtle)
                        hero.skills.forEach { skill ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${skill.slotName}: ${skill.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = E7TechBlue
                                    )
                                    Text(
                                        text = if (skill.isPassive) "PASSIVE" else if (skill.cooldown == 0) "0T CD" else "${skill.cooldown}T CD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = E7TextMuted
                                    )
                                }
                                Text(
                                    text = "Mult: ${skill.multiplierText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = E7MysticPurple
                                )
                                Text(
                                    text = skill.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = E7TextSecondary
                                )
                                if (skill.soulburnText != null) {
                                    Text(
                                        text = "Soulburn: ${skill.soulburnText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = E7Gold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recommended Sets, Artifacts & Popular Builds
            item {
                SectionHeader(title = "RECOMENDAÇÕES & BUILDS POPULARES")
                Spacer(Modifier.height(6.dp))
                GlassCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sets Recomendados:", style = MaterialTheme.typography.labelLarge, color = E7TextPrimary)
                        hero.recommendedSets.forEach { combo ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                combo.forEach { SetBadgeChip(it) }
                            }
                        }
                        Text("Artefatos Recomendados:", style = MaterialTheme.typography.labelLarge, color = E7TextPrimary)
                        hero.recommendedArtifactIds.mapNotNull { E7Catalog.artifactById(it)?.name }.forEach { artName ->
                            Text("• $artName", style = MaterialTheme.typography.bodySmall, color = E7Gold)
                        }
                        Text("Arquétipos Populares:", style = MaterialTheme.typography.labelLarge, color = E7TextPrimary)
                        hero.popularBuildNames.forEach { buildName ->
                            Text("• $buildName", style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                        }
                    }
                }
            }

            // Equipped Gear List
            if (equippedGear.isNotEmpty()) {
                item { SectionHeader(title = "EQUIPAMENTOS ATUAIS") }
                items(equippedGear.sortedBy { it.slot.index }, key = { it.id }) { piece ->
                    GearPieceCompactCard(piece = piece)
                }
            }
        }
    }

    if (showArtifactPicker && accountHero != null) {
        val compat = E7Catalog.artifacts.filter { it.compatibleClass == null || it.compatibleClass == hero.heroClass }
        var tempLevel by remember { mutableIntStateOf(accountHero.artifactLevel) }
        AlertDialog(
            onDismissRequest = { showArtifactPicker = false },
            containerColor = E7CardSurface,
            title = { Text("Selecionar Artefato (+$tempLevel)", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Slider(
                        value = tempLevel.toFloat(),
                        onValueChange = { tempLevel = it.roundToInt() },
                        valueRange = 0f..30f
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(compat) { art ->
                            TextButton(
                                onClick = {
                                    onUpdateArtifact(accountHero, art.id, tempLevel)
                                    showArtifactPicker = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = art.name,
                                    color = if (art.id == accountHero.artifactId) E7Gold else E7TextPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showArtifactPicker = false }) { Text("Fechar") }
            }
        )
    }
}
