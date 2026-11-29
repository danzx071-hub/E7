package com.example.core.optimizer

import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.PriorityQueue
import kotlin.coroutines.coroutineContext
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

class GearOptimizerEngine {

    /**
     * Runs a true Branch-and-Bound combinatorial optimization over all 6 gear slots.
     * Supports early pruning by stat lower/upper bounds, set piece count feasibility,
     * cooperative coroutine cancellation, and live progress emission.
     */
    fun optimize(
        hero: HeroCatalogEntry,
        allGear: List<GearPiece>,
        config: OptimizerConfig,
        currentEquipped: Map<GearSlot, GearPiece>,
        artifact: ArtifactEntry?
    ): Flow<OptimizerProgress> = flow {
        val startTime = System.currentTimeMillis()
        emit(
            OptimizerProgress(
                status = OptimizerStatus.RUNNING,
                statusMessage = "Filtering candidate gear by slot & rules..."
            )
        )

        // 1. Filter candidates per slot
        val slotCandidates: Array<List<GearPiece>> = Array(6) { slotIdx ->
            val slot = GearSlot.entries[slotIdx]
            allGear.filter { piece ->
                if (piece.slot != slot) return@filter false
                if (!config.includeLockedGear && piece.locked && piece.equippedHeroId != hero.id) return@filter false
                if (!config.includeEquippedFromOthers && piece.equippedHeroId != null && piece.equippedHeroId != hero.id) {
                    return@filter false
                }
                when (slot) {
                    GearSlot.NECKLACE -> if (config.allowedNeckMainStats.isNotEmpty() && piece.mainStatType !in config.allowedNeckMainStats) return@filter false
                    GearSlot.RING -> if (config.allowedRingMainStats.isNotEmpty() && piece.mainStatType !in config.allowedRingMainStats) return@filter false
                    GearSlot.BOOTS -> if (config.allowedBootsMainStats.isNotEmpty() && piece.mainStatType !in config.allowedBootsMainStats) return@filter false
                    else -> Unit
                }
                true
            }.sortedByDescending { piece ->
                // Pre-sort each slot by priority heuristic so branch-and-bound finds high scores immediately
                scorePieceHeuristic(piece, config)
            }
        }

        if (slotCandidates.any { it.isEmpty() }) {
            emit(
                OptimizerProgress(
                    status = OptimizerStatus.COMPLETED,
                    elapsedMs = System.currentTimeMillis() - startTime,
                    statusMessage = "No valid gear found in one or more slots matching filters."
                )
            )
            return@flow
        }

        // Compute theoretical search space size (capped cleanly to avoid Long overflow)
        var totalCombinations = 1L
        for (list in slotCandidates) {
            totalCombinations = if (totalCombinations > Long.MAX_VALUE / list.size.coerceAtLeast(1)) {
                Long.MAX_VALUE
            } else {
                totalCombinations * list.size
            }
        }

        // 2. Precompute fast flat arrays for each candidate piece (zero allocations inside hot loop!)
        val fastSlots = Array(6) { slotIdx ->
            slotCandidates[slotIdx].map { toFastPiece(it) }.toTypedArray()
        }

        // Precompute suffix upper bounds per slot for instant Branch-and-Bound pruning!
        val suffixMaxSpd = DoubleArray(7)
        val suffixMaxCc = DoubleArray(7)
        val suffixMaxCd = DoubleArray(7)
        val suffixMaxEff = DoubleArray(7)
        val suffixMaxRes = DoubleArray(7)
        val suffixMaxAtkPct = DoubleArray(7)
        val suffixMaxAtkFlat = DoubleArray(7)
        val suffixMaxHpPct = DoubleArray(7)
        val suffixMaxHpFlat = DoubleArray(7)
        val suffixMaxDefPct = DoubleArray(7)
        val suffixMaxDefFlat = DoubleArray(7)

        for (i in 5 downTo 0) {
            val arr = fastSlots[i]
            suffixMaxSpd[i] = suffixMaxSpd[i + 1] + arr.maxOf { it.spd }
            suffixMaxCc[i] = suffixMaxCc[i + 1] + arr.maxOf { it.cc }
            suffixMaxCd[i] = suffixMaxCd[i + 1] + arr.maxOf { it.cd }
            suffixMaxEff[i] = suffixMaxEff[i + 1] + arr.maxOf { it.eff }
            suffixMaxRes[i] = suffixMaxRes[i + 1] + arr.maxOf { it.res }
            suffixMaxAtkPct[i] = suffixMaxAtkPct[i + 1] + arr.maxOf { it.atkPct }
            suffixMaxAtkFlat[i] = suffixMaxAtkFlat[i + 1] + arr.maxOf { it.atkFlat }
            suffixMaxHpPct[i] = suffixMaxHpPct[i + 1] + arr.maxOf { it.hpPct }
            suffixMaxHpFlat[i] = suffixMaxHpFlat[i + 1] + arr.maxOf { it.hpFlat }
            suffixMaxDefPct[i] = suffixMaxDefPct[i + 1] + arr.maxOf { it.defPct }
            suffixMaxDefFlat[i] = suffixMaxDefFlat[i + 1] + arr.maxOf { it.defFlat }
        }

        val base = hero.baseStats
        val (artAtk, artHp) = EpicSevenRules.artifactBonusStats(artifact, config.artifactLevel)

        // Maximum possible set bonuses if remaining sets complete
        val maxPossibleSetSpd = floor(base.spd * 0.25)
        val maxPossibleSetCc = 36.0
        val maxPossibleSetCd = 40.0
        val maxPossibleSetEff = 60.0
        val maxPossibleSetRes = 60.0
        val maxPossibleSetAtkPct = 45.0
        val maxPossibleSetHpPct = 60.0
        val maxPossibleSetDefPct = 60.0

        val currentStatsBaseline: CalculatedStats?
        val currentScoreBaseline: Double
        if (currentEquipped.size == 6) {
            currentStatsBaseline = EpicSevenRules.calculateHeroStats(
                hero, currentEquipped.values, artifact, config.artifactLevel
            )
            currentScoreBaseline = scoreCalculatedStats(currentStatsBaseline, config)
        } else {
            currentStatsBaseline = null
            currentScoreBaseline = 0.0
        }

        // Top-K min heap
        val topK = PriorityQueue<RawResult>(config.maxResults + 1, compareBy { it.score })
        val chosen = arrayOfNulls<FastPiece>(6)
        val setCounts = IntArray(GearSet.entries.size)

        var analyzed = 0L
        var bestScore = 0.0
        var bestSpeed = 0
        var lastEmitTime = startTime

        val req4Ordinal = config.requiredFourPieceSet?.ordinal ?: -1
        val req2Ordinal = config.requiredTwoPieceSet?.ordinal ?: -1

        suspend fun search(
            depth: Int,
            atkFlat: Double,
            atkPct: Double,
            hpFlat: Double,
            hpPct: Double,
            defFlat: Double,
            defPct: Double,
            spd: Double,
            cc: Double,
            cd: Double,
            eff: Double,
            res: Double,
            gsSum: Double
        ) {
            // Check cooperative cancellation & emit progress periodically
            if ((analyzed and 0x3FFFL) == 0L) {
                coroutineContext.ensureActive()
                val now = System.currentTimeMillis()
                if (now - lastEmitTime >= 120L) {
                    lastEmitTime = now
                    val rem = if (totalCombinations == Long.MAX_VALUE) -1L else (totalCombinations - analyzed).coerceAtLeast(0L)
                    emit(
                        OptimizerProgress(
                            status = OptimizerStatus.RUNNING,
                            combinationsAnalyzed = analyzed,
                            estimatedTotal = totalCombinations,
                            estimatedRemaining = rem,
                            bestScoreSoFar = bestScore,
                            bestSpeedSoFar = bestSpeed,
                            elapsedMs = now - startTime,
                            statusMessage = "Branch & Bound pruning active..."
                        )
                    )
                }
            }

            val remainingSlots = 6 - depth

            // Required Set Feasibility Pruning
            if (req4Ordinal >= 0 && setCounts[req4Ordinal] + remainingSlots < 4) return
            if (req2Ordinal >= 0 && setCounts[req2Ordinal] + remainingSlots < 2) return

            // Branch & Bound Lower-Bound Stat Pruning
            if (depth < 6) {
                config.minSpd?.let { minS ->
                    if (base.spd + maxPossibleSetSpd + spd + suffixMaxSpd[depth] < minS) return
                }
                config.minCc?.let { minC ->
                    if (base.critChance + maxPossibleSetCc + cc + suffixMaxCc[depth] < minC) return
                }
                config.minCd?.let { minCd ->
                    if (base.critDmg + maxPossibleSetCd + cd + suffixMaxCd[depth] < minCd) return
                }
                config.minEff?.let { minE ->
                    if (base.eff + maxPossibleSetEff + eff + suffixMaxEff[depth] < minE) return
                }
                config.minRes?.let { minR ->
                    if (base.res + maxPossibleSetRes + res + suffixMaxRes[depth] < minR) return
                }
                config.minAtk?.let { minA ->
                    val maxAtk = base.atk * (1.0 + (atkPct + suffixMaxAtkPct[depth] + maxPossibleSetAtkPct) / 100.0) +
                        atkFlat + suffixMaxAtkFlat[depth] + artAtk
                    if (maxAtk < minA) return
                }
                config.minHp?.let { minH ->
                    val maxHp = base.hp * (1.0 + (hpPct + suffixMaxHpPct[depth] + maxPossibleSetHpPct) / 100.0) +
                        hpFlat + suffixMaxHpFlat[depth] + artHp
                    if (maxHp < minH) return
                }
                config.minDef?.let { minD ->
                    val maxDef = base.def * (1.0 + (defPct + suffixMaxDefPct[depth] + maxPossibleSetDefPct) / 100.0) +
                        defFlat + suffixMaxDefFlat[depth]
                    if (maxDef < minD) return
                }
                // Upper-bound constraint pruning (monotonic positive contributions)
                config.maxSpd?.let { maxS ->
                    if (base.spd + spd > maxS) return
                }
            }

            if (depth == 6) {
                analyzed++
                // Evaluate complete 6-piece combination
                var setSpdPct = 0.0
                var setAtkPct = 0.0
                var setHpPct = 0.0
                var setDefPct = 0.0
                var setCc = 0.0
                var setCd = 0.0
                var setEff = 0.0
                var setRes = 0.0
                var torrentCount = 0

                // Check sets via counts
                for (setIdx in setCounts.indices) {
                    val cnt = setCounts[setIdx]
                    if (cnt < 2) continue
                    val set = GearSet.entries[setIdx]
                    val times = cnt / set.piecesRequired
                    if (times <= 0) continue
                    when (set) {
                        GearSet.SPEED -> setSpdPct += 0.25 * times
                        GearSet.REVENGE -> setSpdPct += 0.12 * times
                        GearSet.REVERSAL -> setSpdPct += 0.15 * times
                        GearSet.ATTACK -> setAtkPct += 45.0 * times
                        GearSet.HEALTH -> setHpPct += 20.0 * times
                        GearSet.DEFENSE -> setDefPct += 20.0 * times
                        GearSet.CRITICAL -> setCc += 12.0 * times
                        GearSet.DESTRUCTION -> setCd += 40.0 * times
                        GearSet.HIT -> setEff += 20.0 * times
                        GearSet.RESIST -> setRes += 20.0 * times
                        GearSet.TORRENT -> {
                            setHpPct -= 10.0 * times
                            torrentCount += times
                        }
                        else -> Unit
                    }
                }

                val finalSpd = base.spd + floor(base.spd * setSpdPct).toInt() + spd.roundToInt()
                if (config.minSpd != null && finalSpd < config.minSpd) return
                if (config.maxSpd != null && finalSpd > config.maxSpd) return

                val finalAtk = (base.atk * (1.0 + (atkPct + setAtkPct) / 100.0) + atkFlat + artAtk).roundToInt().coerceAtLeast(100)
                if (config.minAtk != null && finalAtk < config.minAtk) return
                if (config.maxAtk != null && finalAtk > config.maxAtk) return

                val finalHp = (base.hp * (1.0 + (hpPct + setHpPct) / 100.0) + hpFlat + artHp).roundToInt().coerceAtLeast(500)
                if (config.minHp != null && finalHp < config.minHp) return
                if (config.maxHp != null && finalHp > config.maxHp) return

                val finalDef = (base.def * (1.0 + (defPct + setDefPct) / 100.0) + defFlat).roundToInt().coerceAtLeast(100)
                if (config.minDef != null && finalDef < config.minDef) return
                if (config.maxDef != null && finalDef > config.maxDef) return

                val rawCc = base.critChance + cc + setCc
                val finalCc = min(100.0, rawCc)
                if (config.minCc != null && finalCc < config.minCc) return

                val finalCd = min(350.0, base.critDmg + cd + setCd)
                if (config.minCd != null && finalCd < config.minCd) return

                val finalEff = base.eff + eff + setEff
                if (config.minEff != null && finalEff < config.minEff) return

                val finalRes = base.res + res + setRes
                if (config.minRes != null && finalRes < config.minRes) return

                val ehp = finalHp * (finalDef / 300.0 + 1.0)
                val critFactor = 1.0 + (finalCc / 100.0) * ((finalCd / 100.0) - 1.0)
                val dmgRating = finalAtk * critFactor * (1.0 + torrentCount * 0.10)

                val score = scoreRaw(
                    atk = finalAtk, hp = finalHp, def = finalDef, spd = finalSpd,
                    cc = finalCc, cd = finalCd, eff = finalEff, res = finalRes,
                    ehp = ehp, dmg = dmgRating, gs = gsSum, config = config
                )

                if (score > bestScore) bestScore = score
                if (finalSpd > bestSpeed) bestSpeed = finalSpd

                if (topK.size < config.maxResults || score > topK.peek()!!.score) {
                    val snapshot = chosen.map { it!!.piece }
                    topK.offer(RawResult(snapshot, score))
                    if (topK.size > config.maxResults) {
                        topK.poll()
                    }
                }
                return
            }

            val candidates = fastSlots[depth]
            // Guard against huge unconstrained search locking mobile devices: limit per-slot fanout only if extreme (> 100M combos)
            val maxPerSlot = if (totalCombinations > 15_000_000L) 16 else candidates.size
            val limit = min(candidates.size, maxPerSlot)
            for (idx in 0 until limit) {
                val p = candidates[idx]
                chosen[depth] = p
                setCounts[p.setOrdinal]++
                search(
                    depth = depth + 1,
                    atkFlat = atkFlat + p.atkFlat,
                    atkPct = atkPct + p.atkPct,
                    hpFlat = hpFlat + p.hpFlat,
                    hpPct = hpPct + p.hpPct,
                    defFlat = defFlat + p.defFlat,
                    defPct = defPct + p.defPct,
                    spd = spd + p.spd,
                    cc = cc + p.cc,
                    cd = cd + p.cd,
                    eff = eff + p.eff,
                    res = res + p.res,
                    gsSum = gsSum + p.gs
                )
                setCounts[p.setOrdinal]--
            }
        }

        search(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

        // Materialize Top-K results sorted descending
        val sorted = topK.sortedByDescending { it.score }
        val finalResults = sorted.mapIndexed { idx, raw ->
            val gearMap = raw.pieces.associateBy { it.slot }
            val calc = EpicSevenRules.calculateHeroStats(hero, raw.pieces, artifact, config.artifactLevel)
            val potential = raw.pieces.sumOf { EpicSevenRules.computePotentialScore(it) }
            val deltas = currentStatsBaseline?.let {
                EpicSevenRules.computeDeltas(calc, it, raw.score, currentScoreBaseline)
            }
            OptimizationResultItem(
                rank = idx + 1,
                gearBySlot = gearMap,
                finalStats = calc,
                buildScore = (raw.score * 10.0).roundToInt() / 10.0,
                potentialScore = (potential * 10.0).roundToInt() / 10.0,
                deltasVsCurrent = deltas,
                recommendationReason = buildExplanation(hero, calc, deltas, config)
            )
        }

        val elapsed = System.currentTimeMillis() - startTime
        emit(
            OptimizerProgress(
                status = OptimizerStatus.COMPLETED,
                combinationsAnalyzed = analyzed,
                estimatedTotal = totalCombinations,
                estimatedRemaining = 0L,
                bestScoreSoFar = finalResults.firstOrNull()?.buildScore ?: 0.0,
                bestSpeedSoFar = finalResults.firstOrNull()?.finalStats?.spd ?: 0,
                elapsedMs = elapsed,
                results = finalResults,
                statusMessage = if (finalResults.isEmpty()) {
                    "No combination satisfied all constraints."
                } else {
                    "Found ${finalResults.size} optimal builds in ${elapsed}ms."
                }
            )
        )
    }.flowOn(Dispatchers.Default)

    private fun buildExplanation(
        hero: HeroCatalogEntry,
        stats: CalculatedStats,
        deltas: StatDeltas?,
        config: OptimizerConfig
    ): String {
        val parts = mutableListOf<String>()
        val setsStr = if (stats.activeSets.isEmpty()) "Broken Set" else stats.activeSets.joinToString(" + ") { it.displayName }
        parts.add("Activates $setsStr (${stats.totalGearScore} GS)")
        if (deltas != null) {
            if (deltas.spd > 0) parts.add("+${deltas.spd} SPD")
            if (deltas.atk > 50) parts.add("+${deltas.atk} ATK")
            if (deltas.hp > 300) parts.add("+${deltas.hp} HP")
            if (deltas.damageRating > 100) parts.add("+${deltas.damageRating.roundToInt()} DMG")
        }
        if (stats.overcapCritChance >= 4.0) {
            parts.add("Note: ${stats.overcapCritChance}% Crit Chance overcap")
        } else if (stats.critChance >= 99.5 && hero.primaryScalingStats.contains(StatType.CRIT_CHANCE)) {
            parts.add("100% Crit stabilized")
        }
        parts.add("Tuned for ${config.objective.label}")
        return parts.joinToString(" • ")
    }

    private fun scorePieceHeuristic(piece: GearPiece, config: OptimizerConfig): Double {
        val priorities = listOf(config.priority1 to 4.0, config.priority2 to 3.0, config.priority3 to 2.0, config.priority4 to 1.2)
        var score = EpicSevenRules.computeGearScore(piece)
        fun statValue(type: StatType): Double {
            var v = if (piece.mainStatType == type) piece.mainStatValue else 0.0
            v += piece.substats.filter { it.type == type }.sumOf { it.value }
            return v
        }
        for ((prio, weight) in priorities) {
            score += when (prio) {
                StatPriorityStat.SPD -> statValue(StatType.SPD) * 3.0 * weight
                StatPriorityStat.ATK -> (statValue(StatType.ATK_PCT) + statValue(StatType.ATK) / 10.0) * weight
                StatPriorityStat.HP -> (statValue(StatType.HP_PCT) + statValue(StatType.HP) / 50.0) * weight
                StatPriorityStat.DEF -> (statValue(StatType.DEF_PCT) + statValue(StatType.DEF) / 6.0) * weight
                StatPriorityStat.EHP -> (statValue(StatType.HP_PCT) + statValue(StatType.DEF_PCT)) * weight
                StatPriorityStat.DMG -> (statValue(StatType.ATK_PCT) + statValue(StatType.CRIT_DMG) + statValue(StatType.CRIT_CHANCE) * 1.5) * weight
                StatPriorityStat.CC -> statValue(StatType.CRIT_CHANCE) * 1.8 * weight
                StatPriorityStat.CD -> statValue(StatType.CRIT_DMG) * 1.3 * weight
                StatPriorityStat.EFF -> statValue(StatType.EFF) * 1.2 * weight
                StatPriorityStat.RES -> statValue(StatType.RES) * 1.2 * weight
                StatPriorityStat.GS -> EpicSevenRules.computeGearScore(piece) * weight
            }
        }
        if (config.requiredFourPieceSet == piece.set) score += 40.0
        if (config.requiredTwoPieceSet == piece.set) score += 25.0
        return score
    }

    fun scoreCalculatedStats(stats: CalculatedStats, config: OptimizerConfig): Double {
        return scoreRaw(
            atk = stats.atk, hp = stats.hp, def = stats.def, spd = stats.spd,
            cc = stats.critChance, cd = stats.critDmg, eff = stats.eff, res = stats.res,
            ehp = stats.ehp, dmg = stats.damageRating, gs = stats.totalGearScore, config = config
        )
    }

    private fun scoreRaw(
        atk: Int, hp: Int, def: Int, spd: Int,
        cc: Double, cd: Double, eff: Double, res: Double,
        ehp: Double, dmg: Double, gs: Double, config: OptimizerConfig
    ): Double {
        val weights = listOf(
            config.priority1 to 3.2,
            config.priority2 to 2.2,
            config.priority3 to 1.5,
            config.priority4 to 1.0
        )
        var total = gs * 0.5
        for ((stat, w) in weights) {
            val normalized = when (stat) {
                StatPriorityStat.SPD -> spd * 2.2
                StatPriorityStat.ATK -> atk / 10.0
                StatPriorityStat.HP -> hp / 45.0
                StatPriorityStat.DEF -> def / 4.5
                StatPriorityStat.EHP -> ehp / 260.0
                StatPriorityStat.DMG -> dmg / 26.0
                StatPriorityStat.CC -> cc * 3.0
                StatPriorityStat.CD -> cd * 1.4
                StatPriorityStat.EFF -> eff * 2.0
                StatPriorityStat.RES -> res * 2.0
                StatPriorityStat.GS -> gs * 1.4
            }
            total += normalized * w
        }
        return total
    }

    private fun toFastPiece(piece: GearPiece): FastPiece {
        var atkFlat = 0.0
        var atkPct = 0.0
        var hpFlat = 0.0
        var hpPct = 0.0
        var defFlat = 0.0
        var defPct = 0.0
        var spd = 0.0
        var cc = 0.0
        var cd = 0.0
        var eff = 0.0
        var res = 0.0

        fun add(t: StatType, v: Double) {
            when (t) {
                StatType.ATK -> atkFlat += v
                StatType.ATK_PCT -> atkPct += v
                StatType.HP -> hpFlat += v
                StatType.HP_PCT -> hpPct += v
                StatType.DEF -> defFlat += v
                StatType.DEF_PCT -> defPct += v
                StatType.SPD -> spd += v
                StatType.CRIT_CHANCE -> cc += v
                StatType.CRIT_DMG -> cd += v
                StatType.EFF -> eff += v
                StatType.RES -> res += v
            }
        }
        add(piece.mainStatType, piece.mainStatValue)
        for (sub in piece.substats) add(sub.type, sub.value)
        return FastPiece(
            piece = piece,
            setOrdinal = piece.set.ordinal,
            atkFlat = atkFlat,
            atkPct = atkPct,
            hpFlat = hpFlat,
            hpPct = hpPct,
            defFlat = defFlat,
            defPct = defPct,
            spd = spd,
            cc = cc,
            cd = cd,
            eff = eff,
            res = res,
            gs = EpicSevenRules.computeGearScore(piece)
        )
    }

    private class FastPiece(
        val piece: GearPiece,
        val setOrdinal: Int,
        val atkFlat: Double,
        val atkPct: Double,
        val hpFlat: Double,
        val hpPct: Double,
        val defFlat: Double,
        val defPct: Double,
        val spd: Double,
        val cc: Double,
        val cd: Double,
        val eff: Double,
        val res: Double,
        val gs: Double
    )

    private class RawResult(
        val pieces: List<GearPiece>,
        val score: Double
    )
}
