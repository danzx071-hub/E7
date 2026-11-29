package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun BuildsScreen(
    builds: List<SavedBuild>,
    comparisonPair: Pair<SavedBuild?, SavedBuild?>,
    initialCompareTab: Boolean = false,
    onDuplicateBuild: (SavedBuild) -> Unit,
    onUpdateBuild: (SavedBuild) -> Unit,
    onDeleteBuild: (String) -> Unit,
    onSetComparisonPair: (SavedBuild?, SavedBuild?) -> Unit
) {
    var isCompareTab by remember(initialCompareTab, comparisonPair) {
        mutableStateOf(initialCompareTab || (comparisonPair.first != null && comparisonPair.second != null))
    }
    var searchQuery by remember { mutableStateOf("") }
    var editingBuild by remember { mutableStateOf<SavedBuild?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(E7BgPrimary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(E7BgSecondary)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = !isCompareTab,
                onClick = { isCompareTab = false },
                label = { Text("Builds Salvas (${builds.size})") },
                leadingIcon = { Icon(Icons.Filled.Bookmarks, null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_saved_builds")
            )
            FilterChip(
                selected = isCompareTab,
                onClick = { isCompareTab = true },
                label = { Text("Comparação") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_build_comparison")
            )
        }

        if (!isCompareTab) {
            val filtered = remember(builds, searchQuery) {
                if (searchQuery.isBlank()) builds
                else builds.filter {
                    it.name.contains(searchQuery, ignoreCase = true) ||
                        (E7Catalog.heroById(it.heroCatalogId)?.name?.contains(searchQuery, ignoreCase = true) == true)
                }
            }
            val context = LocalContext.current

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar build salva...") },
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = E7TechBlue) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                items(filtered, key = { it.id }) { build ->
                    val hero = E7Catalog.heroById(build.heroCatalogId)
                    val st = build.finalStats
                    GlassCard(borderColor = E7BorderSubtle) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (hero != null) HeroPortraitEmblem(hero = hero, size = 42.dp)
                                    Column {
                                        Text(build.name, style = MaterialTheme.typography.titleSmall, color = E7Gold)
                                        Text("${hero?.name ?: build.heroCatalogId} • ${build.objective.label}", style = MaterialTheme.typography.labelSmall, color = E7TextSecondary)
                                    }
                                }
                                Text("Score ${build.buildScore.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = E7TechBlue)
                            }
                            if (st.activeSets.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    st.activeSets.forEach { SetBadgeChip(it) }
                                }
                            }
                            Text(
                                text = "ATK ${st.atk} • HP ${st.hp} • DEF ${st.def} • SPD ${st.spd} • CC ${st.critChance.toInt()}% • CD ${st.critDmg.toInt()}% • EFF ${st.eff.toInt()}% • RES ${st.res.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = E7TextPrimary
                            )
                            if (build.notes.isNotBlank()) {
                                Text(build.notes, style = MaterialTheme.typography.bodySmall, color = E7TextSecondary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(onClick = { editingBuild = build }) {
                                    Icon(Icons.Filled.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Editar")
                                }
                                OutlinedButton(onClick = { onDuplicateBuild(build) }) {
                                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Duplicar")
                                }
                                OutlinedButton(onClick = {
                                    val other = builds.firstOrNull { it.id != build.id } ?: build
                                    onSetComparisonPair(build, other)
                                    isCompareTab = true
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.CompareArrows, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Comparar")
                                }
                                OutlinedButton(onClick = {
                                    val shareText = "${build.name} (${hero?.name})\nATK ${st.atk} | HP ${st.hp} | DEF ${st.def} | SPD ${st.spd} | CC ${st.critChance.toInt()}% | CD ${st.critDmg.toInt()}%"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Compartilhar Build"))
                                }) {
                                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Compartilhar")
                                }
                                IconButton(onClick = { onDeleteBuild(build.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = E7Red)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            BuildComparisonPanel(
                builds = builds,
                comparisonPair = comparisonPair,
                onSelectPair = onSetComparisonPair
            )
        }
    }

    editingBuild?.let { b ->
        var name by remember { mutableStateOf(b.name) }
        var notes by remember { mutableStateOf(b.notes) }
        AlertDialog(
            onDismissRequest = { editingBuild = null },
            containerColor = E7CardSurface,
            title = { Text("Editar Build", color = E7Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observações") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBuild(b.copy(name = name, notes = notes))
                    editingBuild = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { editingBuild = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun BuildComparisonPanel(
    builds: List<SavedBuild>,
    comparisonPair: Pair<SavedBuild?, SavedBuild?>,
    onSelectPair: (SavedBuild?, SavedBuild?) -> Unit
) {
    val buildA = comparisonPair.first ?: builds.getOrNull(0)
    val buildB = comparisonPair.second ?: builds.getOrNull(1) ?: buildA

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (buildA == null || buildB == null) {
            item {
                GlassCard {
                    Text(
                        text = "Salve pelo menos uma build ou compare a build atual com um resultado do otimizador.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = E7TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BuildSelectorButton("Build A", buildA, builds, Modifier.weight(1f)) { selected ->
                        onSelectPair(selected, buildB)
                    }
                    BuildSelectorButton("Build B", buildB, builds, Modifier.weight(1f)) { selected ->
                        onSelectPair(buildA, selected)
                    }
                }
            }

            item {
                BuildComparisonChart(
                    buildAName = buildA.name,
                    buildBName = buildB.name,
                    statsA = buildA.finalStats,
                    statsB = buildB.finalStats
                )
            }

            item {
                val deltas = EpicSevenRules.computeDeltas(
                    buildB.finalStats, buildA.finalStats, buildB.buildScore, buildA.buildScore
                )
                GlassCard(borderColor = E7Gold.copy(alpha = 0.5f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("RESUMO DE DIFERENÇAS (A → B)", style = MaterialTheme.typography.titleSmall, color = E7Gold)
                        Text("Score: ${buildA.buildScore.roundToInt()} → ${buildB.buildScore.roundToInt()} (${if (deltas.score >= 0) "+" else ""}${deltas.score})", style = MaterialTheme.typography.labelMedium, color = if (deltas.score >= 0) E7Green else E7Red)
                        Text("EHP: ${buildA.finalStats.ehp.roundToInt()} → ${buildB.finalStats.ehp.roundToInt()} (${if (deltas.ehp >= 0) "+" else ""}${deltas.ehp.roundToInt()})", style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                        Text("Dano Ponderado: ${buildA.finalStats.damageRating.roundToInt()} → ${buildB.finalStats.damageRating.roundToInt()} (${if (deltas.damageRating >= 0) "+" else ""}${deltas.damageRating.roundToInt()})", style = MaterialTheme.typography.bodySmall, color = E7TextPrimary)
                        Text("Sets A: ${buildA.finalStats.activeSets.joinToString { it.displayName }.ifBlank { "Broken" }}", style = MaterialTheme.typography.labelSmall, color = E7TechBlue)
                        Text("Sets B: ${buildB.finalStats.activeSets.joinToString { it.displayName }.ifBlank { "Broken" }}", style = MaterialTheme.typography.labelSmall, color = E7Gold)

                        val diffs = listOf(
                            "Weapon" to (buildA.weaponId != buildB.weaponId),
                            "Helmet" to (buildA.helmetId != buildB.helmetId),
                            "Armor" to (buildA.armorId != buildB.armorId),
                            "Necklace" to (buildA.necklaceId != buildB.necklaceId),
                            "Ring" to (buildA.ringId != buildB.ringId),
                            "Boots" to (buildA.bootsId != buildB.bootsId)
                        ).filter { it.second }.map { it.first }
                        Text(
                            text = if (diffs.isEmpty()) "Mesmos equipamentos nos 6 slots." else "Slots alterados: ${diffs.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = E7MysticPurple
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildSelectorButton(
    prefix: String,
    current: SavedBuild,
    allBuilds: List<SavedBuild>,
    modifier: Modifier = Modifier,
    onSelect: (SavedBuild) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$prefix: ${current.name}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            allBuilds.forEach { b ->
                DropdownMenuItem(
                    text = { Text(b.name) },
                    onClick = {
                        onSelect(b)
                        expanded = false
                    }
                )
            }
        }
    }
}
