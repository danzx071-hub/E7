package com.example.data.ai

import android.util.Log
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class BuildAiRecommendation(
    val heroName: String,
    val objectiveLabel: String,
    val recommendedArtifactId: String?,
    val recommendedArtifactName: String,
    val selectedGearIds: Map<GearSlot, String>,
    val resultingStats: CalculatedStats?,
    val intelligenceExplanation: String,
    val statTargetsSummary: String,
    val improvementHighlights: List<String>,
    val tradeoffsOrWarnings: List<String>
)

sealed interface BuildAiUiState {
    data object Idle : BuildAiUiState
    data object Loading : BuildAiUiState
    data class Success(val recommendation: BuildAiRecommendation) : BuildAiUiState
    data class Error(val message: String) : BuildAiUiState
}

class BuildAiRepository {

    companion object {
        private const val TAG = "BuildAiRepository"
    }

    private val buildSchema = Schema.obj(
        properties = mapOf(
            "weaponId" to Schema.string(description = "Exact ID of selected Weapon from provided inventory"),
            "helmetId" to Schema.string(description = "Exact ID of selected Helmet from provided inventory"),
            "armorId" to Schema.string(description = "Exact ID of selected Armor from provided inventory"),
            "necklaceId" to Schema.string(description = "Exact ID of selected Necklace from provided inventory"),
            "ringId" to Schema.string(description = "Exact ID of selected Ring from provided inventory"),
            "bootsId" to Schema.string(description = "Exact ID of selected Boots from provided inventory"),
            "recommendedArtifactId" to Schema.string(description = "Exact ID of recommended Artifact from provided catalog"),
            "explanation" to Schema.string(description = "Clear tactical explanation citing exact stat improvements, set bonuses, hero skills, and content fit"),
            "statTargetsSummary" to Schema.string(description = "Concise summary of target thresholds achieved for this objective"),
            "highlights" to Schema.array(
                items = Schema.string(),
                description = "2-4 bullet highlights explaining why this real gear combination outperforms alternatives"
            ),
            "warnings" to Schema.array(
                items = Schema.string(),
                description = "1-2 honest account limitations or gear gaps observed in the real inventory"
            )
        ),
        optionalProperties = listOf("warnings")
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = buildSchema
                temperature = 0.2f
            }
        )
    }

    /**
     * Calls Gemini via Firebase AI Logic using ONLY verified real account gear and catalog heroes/artifacts.
     * Never invents non-existent items; validates returned IDs against the real inventory before computing stats.
     */
    suspend fun analyzeAndRecommendBuild(
        hero: HeroCatalogEntry,
        objective: BuildObjective,
        accountGear: List<GearPiece>,
        currentEquipped: Map<GearSlot, GearPiece>,
        currentArtifact: ArtifactEntry?,
        currentArtifactLevel: Int,
        languageCode: String
    ): BuildAiRecommendation {
        val currentStats = if (currentEquipped.isNotEmpty()) {
            EpicSevenRules.calculateHeroStats(hero, currentEquipped.values, currentArtifact, currentArtifactLevel)
        } else null

        // Summarize top 8 gear pieces per slot (sorted by GS + hero stat synergy) to keep prompt focused & fast
        val candidatesBySlot = GearSlot.entries.associateWith { slot ->
            accountGear
                .filter { it.slot == slot }
                .sortedByDescending { piece ->
                    var s = piece.gearScore
                    if (piece.equippedHeroId == hero.id) s += 8.0
                    if (hero.recommendedSets.flatten().contains(piece.set)) s += 10.0
                    for (sub in piece.substats) {
                        if (hero.primaryScalingStats.contains(sub.type)) s += 4.0
                    }
                    s
                }
                .take(8)
        }

        val compatibleArtifacts = E7Catalog.artifacts.filter {
            it.compatibleClass == null || it.compatibleClass == hero.heroClass
        }

        val inventoryPrompt = buildString {
            appendLine("You are Build AI inside Epic Seven Ultimate Optimizer.")
            appendLine("Respond in language code: $languageCode (pt=Portuguese, en=English, jp=Japanese).")
            appendLine("CRITICAL RULE: You MUST ONLY select gear IDs and artifact IDs verbatim from the REAL INVENTORY lists below. NEVER invent IDs, stats, or gear.")
            appendLine()
            appendLine("HERO: ${hero.name} (${hero.element.label} ${hero.heroClass.label}, ${hero.rarity}*)")
            appendLine("ROLE: ${if (objective.isPvp) hero.pvpRole else hero.pveRole}")
            appendLine("OBJECTIVE: ${objective.label}")
            appendLine("PASSIVE: ${hero.passiveSummary}")
            appendLine("PRIMARY SCALING STATS: ${hero.primaryScalingStats.joinToString { it.shortLabel }}")
            appendLine("BASE STATS (Lv60): ATK=${hero.baseStats.atk}, HP=${hero.baseStats.hp}, DEF=${hero.baseStats.def}, SPD=${hero.baseStats.spd}, CC=${hero.baseStats.critChance}%, CD=${hero.baseStats.critDmg}%, EFF=${hero.baseStats.eff}%, RES=${hero.baseStats.res}%")
            if (currentStats != null) {
                appendLine("CURRENT BUILD STATS (${currentEquipped.size}/6 equipped): ATK=${currentStats.atk}, HP=${currentStats.hp}, DEF=${currentStats.def}, SPD=${currentStats.spd}, CC=${currentStats.critChance}%, CD=${currentStats.critDmg}%, EFF=${currentStats.eff}%, RES=${currentStats.res}%, Sets=${currentStats.activeSets.joinToString { it.displayName }}")
            } else {
                appendLine("CURRENT BUILD: Hero currently has no gear equipped.")
            }
            appendLine()
            appendLine("COMPATIBLE ARTIFACTS:")
            for (a in compatibleArtifacts) {
                appendLine("- id=${a.id} | ${a.name} | ${a.effectTemplate}")
            }
            appendLine()
            appendLine("REAL ACCOUNT GEAR CANDIDATES BY SLOT:")
            for (slot in GearSlot.entries) {
                appendLine("[${slot.label}]")
                val list = candidatesBySlot[slot].orEmpty()
                if (list.isEmpty()) {
                    appendLine("  (NONE AVAILABLE)")
                } else {
                    for (g in list) {
                        val subsStr = g.substats.joinToString(", ") { "${it.type.shortLabel}:${it.value}" }
                        val eqNote = if (g.equippedHeroId != null) " [equipped:${g.equippedHeroId}]" else " [free]"
                        appendLine("  - id=${g.id} | set=${g.set.displayName} | +${g.enhanceLevel} | main=${g.mainStatType.shortLabel}:${g.mainStatValue} | subs=[$subsStr] | GS=${g.gearScore}$eqNote")
                    }
                }
            }
        }

        val response = try {
            withTimeout(60_000L) {
                model.generateContent(inventoryPrompt)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Build AI timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Build AI Gemini request failed", e)
            throw e
        }

        val jsonText = response.text ?: throw IllegalStateException("Gemini returned an empty response.")
        val json = JSONObject(jsonText)

        // Strictly map & validate returned gear IDs against real account gear!
        val gearLookup = accountGear.associateBy { it.id }
        val selectedMap = mutableMapOf<GearSlot, String>()
        val selectedPieces = mutableListOf<GearPiece>()

        val slotFieldMap = mapOf(
            GearSlot.WEAPON to "weaponId",
            GearSlot.HELMET to "helmetId",
            GearSlot.ARMOR to "armorId",
            GearSlot.NECKLACE to "necklaceId",
            GearSlot.RING to "ringId",
            GearSlot.BOOTS to "bootsId"
        )
        for ((slot, field) in slotFieldMap) {
            val candidateId = json.optString(field, "")
            val realPiece = gearLookup[candidateId]?.takeIf { it.slot == slot }
                ?: candidatesBySlot[slot]?.firstOrNull()
            if (realPiece != null) {
                selectedMap[slot] = realPiece.id
                selectedPieces.add(realPiece)
            }
        }

        val rawArtId = json.optString("recommendedArtifactId", "")
        val realArtifact = E7Catalog.artifactById(rawArtId)
            ?: compatibleArtifacts.firstOrNull { it.id in hero.recommendedArtifactIds }
            ?: compatibleArtifacts.firstOrNull()

        val computedStats = if (selectedPieces.isNotEmpty()) {
            EpicSevenRules.calculateHeroStats(hero, selectedPieces, realArtifact, currentArtifactLevel)
        } else null

        val highlightsArr = json.optJSONArray("highlights")
        val highlights = if (highlightsArr != null) {
            (0 until highlightsArr.length()).mapNotNull { highlightsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else emptyList()

        val warningsArr = json.optJSONArray("warnings")
        val warnings = if (warningsArr != null) {
            (0 until warningsArr.length()).mapNotNull { warningsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else emptyList()

        return BuildAiRecommendation(
            heroName = hero.name,
            objectiveLabel = objective.label,
            recommendedArtifactId = realArtifact?.id,
            recommendedArtifactName = realArtifact?.name ?: "None",
            selectedGearIds = selectedMap,
            resultingStats = computedStats,
            intelligenceExplanation = json.optString("explanation", ""),
            statTargetsSummary = json.optString("statTargetsSummary", ""),
            improvementHighlights = highlights,
            tradeoffsOrWarnings = warnings
        )
    }
}
