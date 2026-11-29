package com.example.core.rules

import com.example.core.model.*
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

object EpicSevenRules {

    /**
     * Computes active sets given up to 6 equipped pieces.
     * Supports multiple 2-piece sets (e.g. Crit x3, Torrent x2 + Pen) and 4-piece sets.
     */
    fun computeActiveSets(pieces: Collection<GearPiece>): List<GearSet> {
        if (pieces.isEmpty()) return emptyList()
        val counts = mutableMapOf<GearSet, Int>()
        for (p in pieces) {
            counts[p.set] = (counts[p.set] ?: 0) + 1
        }
        val active = mutableListOf<GearSet>()
        for ((set, count) in counts) {
            val req = set.piecesRequired
            val times = count / req
            repeat(times) {
                active.add(set)
            }
        }
        return active
    }

    /**
     * Computes scaled artifact bonus HP & ATK at a given enhancement level (0..30).
     */
    fun artifactBonusStats(artifact: ArtifactEntry?, level: Int): Pair<Int, Int> {
        if (artifact == null) return 0 to 0
        val clamped = level.coerceIn(0, 30)
        val ratio = clamped / 30.0
        val atk = (artifact.baseAtk + (artifact.maxAtk - artifact.baseAtk) * ratio).roundToInt()
        val hp = (artifact.baseHp + (artifact.maxHp - artifact.baseHp) * ratio).roundToInt()
        return atk to hp
    }

    fun artifactEffectValue(artifact: ArtifactEntry, level: Int): Double {
        val clamped = level.coerceIn(0, 30)
        val ratio = clamped / 30.0
        return artifact.baseEffectValue + (artifact.maxEffectValue - artifact.baseEffectValue) * ratio
    }

    /**
     * Exact Epic Seven combat stat calculation engine.
     * Combines Hero 6* Lv60 Awakened base stats + Gear main/substats + Active Set bonuses + Artifact stats.
     */
    fun calculateHeroStats(
        hero: HeroCatalogEntry,
        pieces: Collection<GearPiece>,
        artifact: ArtifactEntry? = null,
        artifactLevel: Int = 15
    ): CalculatedStats {
        val base = hero.baseStats
        val activeSets = computeActiveSets(pieces)

        var flatAtk = 0.0
        var pctAtk = 0.0
        var flatHp = 0.0
        var pctHp = 0.0
        var flatDef = 0.0
        var pctDef = 0.0
        var flatSpd = 0.0
        var cc = 0.0
        var cd = 0.0
        var eff = 0.0
        var res = 0.0
        var totalGs = 0.0

        fun addStat(type: StatType, value: Double) {
            when (type) {
                StatType.ATK -> flatAtk += value
                StatType.ATK_PCT -> pctAtk += value
                StatType.HP -> flatHp += value
                StatType.HP_PCT -> pctHp += value
                StatType.DEF -> flatDef += value
                StatType.DEF_PCT -> pctDef += value
                StatType.SPD -> flatSpd += value
                StatType.CRIT_CHANCE -> cc += value
                StatType.CRIT_DMG -> cd += value
                StatType.EFF -> eff += value
                StatType.RES -> res += value
            }
        }

        for (piece in pieces) {
            addStat(piece.mainStatType, piece.mainStatValue)
            for (sub in piece.substats) {
                addStat(sub.type, sub.value)
            }
            totalGs += computeGearScore(piece)
        }

        // Apply active set bonuses
        var setSpdPct = 0.0
        for (set in activeSets) {
            when (set) {
                GearSet.SPEED -> setSpdPct += 0.25
                GearSet.REVENGE -> setSpdPct += 0.12
                GearSet.REVERSAL -> setSpdPct += 0.15
                GearSet.ATTACK -> pctAtk += 45.0
                GearSet.HEALTH -> pctHp += 20.0
                GearSet.DEFENSE -> pctDef += 20.0
                GearSet.CRITICAL -> cc += 12.0
                GearSet.DESTRUCTION -> cd += 40.0
                GearSet.HIT -> eff += 20.0
                GearSet.RESIST -> res += 20.0
                GearSet.TORRENT -> pctHp -= 10.0
                else -> Unit // Combat proc sets (Immunity, Pen, Counter, Lifesteal, etc.)
            }
        }

        val (artAtk, artHp) = artifactBonusStats(artifact, artifactLevel)

        val finalAtk = (base.atk * (1.0 + pctAtk / 100.0) + flatAtk + artAtk).roundToInt().coerceAtLeast(100)
        val finalHp = (base.hp * (1.0 + pctHp / 100.0) + flatHp + artHp).roundToInt().coerceAtLeast(500)
        val finalDef = (base.def * (1.0 + pctDef / 100.0) + flatDef).roundToInt().coerceAtLeast(100)
        val finalSpd = base.spd + floor(base.spd * setSpdPct).toInt() + flatSpd.roundToInt()

        val rawCc = base.critChance + cc
        val finalCc = min(100.0, rawCc)
        val overcapCc = (rawCc - 100.0).coerceAtLeast(0.0)
        val finalCd = min(350.0, base.critDmg + cd)
        val finalEff = base.eff + eff
        val finalRes = base.res + res

        val ehp = finalHp * (finalDef / 300.0 + 1.0)
        val critFactor = 1.0 + (finalCc / 100.0) * ((finalCd / 100.0) - 1.0)
        val torrentMult = 1.0 + (activeSets.count { it == GearSet.TORRENT } * 0.10)
        val dmgRating = finalAtk * critFactor * torrentMult

        return CalculatedStats(
            atk = finalAtk,
            hp = finalHp,
            def = finalDef,
            spd = finalSpd,
            critChance = finalCc,
            critDmg = finalCd,
            eff = finalEff,
            res = finalRes,
            ehp = ehp,
            damageRating = dmgRating,
            activeSets = activeSets,
            totalGearScore = (totalGs * 10.0).roundToInt() / 10.0,
            overcapCritChance = (overcapCc * 10.0).roundToInt() / 10.0
        )
    }

    /**
     * Fribbels-standard Equipment Score (Gear Score) formula.
     */
    fun computeGearScore(piece: GearPiece): Double {
        var gs = 0.0
        for (sub in piece.substats) {
            gs += when (sub.type) {
                StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT,
                StatType.EFF, StatType.RES -> sub.value
                StatType.CRIT_CHANCE -> sub.value * 1.6
                StatType.CRIT_DMG -> sub.value * 1.14
                StatType.SPD -> sub.value * 2.0
                StatType.ATK -> sub.value / 10.0
                StatType.HP -> sub.value / 50.0
                StatType.DEF -> sub.value / 6.0
            }
        }
        return (gs * 10.0).roundToInt() / 10.0
    }

    /**
     * Estimates potential Gear Score at +15 based on remaining upgrade rolls and rarity.
     */
    fun computePotentialScore(piece: GearPiece): Double {
        val currentGs = computeGearScore(piece)
        val remainingEnhances = ((15 - piece.enhanceLevel) / 3).coerceAtLeast(0)
        val avgRollGs = when {
            piece.itemLevel >= 88 -> 6.5
            piece.itemLevel >= 85 -> 6.0
            else -> 4.8
        }
        val expectedGain = remainingEnhances * avgRollGs
        return ((currentGs + expectedGain) * 10.0).roundToInt() / 10.0
    }

    /**
     * Main stat value helper for simulator & gear creation (+0 to +15 for lvl 85/90).
     */
    fun standardMainStatAtEnhance(slot: GearSlot, type: StatType, enhanceLevel: Int, itemLevel: Int = 85): Double {
        val ratio = (enhanceLevel.coerceIn(0, 15)) / 15.0
        val is90 = itemLevel >= 90
        return when (slot) {
            GearSlot.WEAPON -> (if (is90) 525.0 else 500.0) * (0.20 + 0.80 * ratio)
            GearSlot.HELMET -> (if (is90) 2835.0 else 2700.0) * (0.20 + 0.80 * ratio)
            GearSlot.ARMOR -> (if (is90) 310.0 else 300.0) * (0.20 + 0.80 * ratio)
            GearSlot.NECKLACE, GearSlot.RING, GearSlot.BOOTS -> when (type) {
                StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT -> {
                    val max = if (is90) 65.0 else 60.0
                    (max * 0.20 + max * 0.80 * ratio)
                }
                StatType.CRIT_CHANCE -> {
                    val max = if (is90) 60.0 else 55.0
                    (max * 0.20 + max * 0.80 * ratio)
                }
                StatType.CRIT_DMG -> {
                    val max = if (is90) 70.0 else 65.0
                    (max * 0.20 + max * 0.80 * ratio)
                }
                StatType.EFF, StatType.RES -> {
                    val max = if (is90) 65.0 else 60.0
                    (max * 0.20 + max * 0.80 * ratio)
                }
                StatType.SPD -> {
                    val max = if (is90) 45.0 else 40.0
                    (max * 0.20 + max * 0.80 * ratio)
                }
                StatType.ATK -> (if (is90) 525.0 else 500.0) * (0.20 + 0.80 * ratio)
                StatType.HP -> (if (is90) 2835.0 else 2700.0) * (0.20 + 0.80 * ratio)
                StatType.DEF -> (if (is90) 310.0 else 300.0) * (0.20 + 0.80 * ratio)
            }
        }.let { (it * 10.0).roundToInt() / 10.0 }
    }

    /**
     * Deep Equipment Analyzer: classifies gear into EXCELLENT..TRASH_CANDIDATE
     * considering roll efficiency, substat synergy (archetype-aware, never blindly penalizing
     * specialized gear like high-speed or pure-tank pieces), and matches best hero candidates.
     */
    fun analyzeEquipment(
        piece: GearPiece,
        heroes: List<HeroCatalogEntry>
    ): GearAnalysisReport {
        val gs = computeGearScore(piece)
        val potential = computePotentialScore(piece)

        val subs = piece.substats.associate { it.type to it.value }
        val spd = subs[StatType.SPD] ?: 0.0
        val cc = subs[StatType.CRIT_CHANCE] ?: 0.0
        val cd = subs[StatType.CRIT_DMG] ?: 0.0
        val atkPct = subs[StatType.ATK_PCT] ?: 0.0
        val hpPct = subs[StatType.HP_PCT] ?: 0.0
        val defPct = subs[StatType.DEF_PCT] ?: 0.0
        val eff = subs[StatType.EFF] ?: 0.0
        val res = subs[StatType.RES] ?: 0.0

        val flatCount = piece.substats.count {
            it.type == StatType.ATK || it.type == StatType.HP || it.type == StatType.DEF
        }

        // Archetype synergy detection
        val dpsSynergy = (if (atkPct > 0) 1 else 0) + (if (cc > 0) 1 else 0) + (if (cd > 0) 1 else 0) + (if (spd > 0) 1 else 0)
        val bruiserSynergy = (if (hpPct > 0) 1 else 0) + (if (defPct > 0) 1 else 0) + (if (cc > 0) 1 else 0) + (if (cd > 0) 1 else 0) + (if (spd > 0) 1 else 0)
        val tankSupportSynergy = (if (hpPct > 0) 1 else 0) + (if (defPct > 0) 1 else 0) + (if (res > 0) 1 else 0) + (if (spd > 0) 1 else 0)
        val debufferSynergy = (if (eff > 0) 1 else 0) + (if (spd > 0) 1 else 0) + (if (hpPct > 0) 1 else 0)

        val bestSynergyScore = maxOf(dpsSynergy, bruiserSynergy, tankSupportSynergy, debufferSynergy)
        val synergyLabel = when {
            spd >= 16.0 -> "High-Speed Contester (${spd.toInt()} SPD)"
            dpsSynergy >= 3 -> "Pure DPS / Cleave Synergy"
            bruiserSynergy >= 4 -> "Bruiser / Tanky DPS Synergy"
            tankSupportSynergy >= 3 -> "Soul Weaver / Knight Tank Synergy"
            debufferSynergy >= 3 -> "Opener / Control Debuffer Synergy"
            else -> "Mixed / Niche Roll Distribution"
        }

        // Expected max GS at current enhance level (approx)
        val maxTheoreticalAtLevel = when {
            piece.enhanceLevel >= 15 -> 72.0
            piece.enhanceLevel >= 12 -> 64.0
            piece.enhanceLevel >= 9 -> 56.0
            piece.enhanceLevel >= 6 -> 48.0
            piece.enhanceLevel >= 3 -> 40.0
            else -> 32.0
        }
        val rollEffPct = ((gs / maxTheoreticalAtLevel) * 100.0).roundToInt().coerceIn(15, 100)

        // Quality Tier classification (archetype-aware: high speed saves any set!)
        val effectiveValue = potential + (bestSynergyScore * 2.0) + (if (spd >= 15) 12.0 else 0.0)
        val tier = when {
            spd >= 18.0 || (piece.enhanceLevel >= 12 && gs >= 62.0) || effectiveValue >= 72.0 -> GearQualityTier.EXCELLENT
            spd >= 14.0 || (piece.enhanceLevel >= 12 && gs >= 55.0) || effectiveValue >= 64.0 -> GearQualityTier.VERY_GOOD
            (piece.enhanceLevel >= 12 && gs >= 47.0) || effectiveValue >= 55.0 -> GearQualityTier.GOOD
            effectiveValue >= 46.0 -> GearQualityTier.AVERAGE
            effectiveValue >= 38.0 -> GearQualityTier.BAD
            else -> GearQualityTier.TRASH_CANDIDATE
        }

        val isFlatRightSideBad = piece.slot in listOf(GearSlot.NECKLACE, GearSlot.RING, GearSlot.BOOTS) &&
            piece.mainStatType in listOf(StatType.ATK, StatType.HP, StatType.DEF) &&
            spd < 12.0

        val isTrash = (tier == GearQualityTier.TRASH_CANDIDATE || (tier == GearQualityTier.BAD && piece.enhanceLevel >= 12)) &&
            !piece.locked && piece.equippedHeroId == null && spd < 12.0

        val trashReason = when {
            isFlatRightSideBad && !piece.locked -> "Flat main stat on right-side slot without high Speed."
            tier == GearQualityTier.TRASH_CANDIDATE && flatCount >= 2 -> "Multiple flat substats with low roll efficiency ($rollEffPct%)."
            tier == GearQualityTier.TRASH_CANDIDATE -> "Low Gear Score (${gs}) and weak substat synergy."
            else -> null
        }

        // Rank best hero candidates
        val candidates = heroes.map { hero ->
            var matchScore = 40
            // Set match
            if (hero.recommendedSets.flatten().contains(piece.set)) matchScore += 25
            // Scaling stat match
            for (sub in piece.substats) {
                if (hero.primaryScalingStats.contains(sub.type)) {
                    matchScore += 10
                }
            }
            if (hero.primaryScalingStats.contains(piece.mainStatType)) {
                matchScore += 15
            }
            // Speed bonus
            if (spd >= 12.0 && hero.primaryScalingStats.contains(StatType.SPD)) matchScore += 10
            hero to matchScore.coerceIn(0, 100)
        }.sortedByDescending { it.second }.take(3)

        return GearAnalysisReport(
            piece = piece,
            gearScore = gs,
            potentialScore = potential,
            qualityTier = tier,
            rollEfficiencyPct = rollEffPct,
            synergySummary = synergyLabel,
            bestHeroCandidates = candidates,
            isTrashCandidate = isTrash || isFlatRightSideBad,
            trashReason = trashReason
        )
    }

    fun computeDeltas(candidate: CalculatedStats, baseline: CalculatedStats, candScore: Double, baseScore: Double): StatDeltas {
        return StatDeltas(
            atk = candidate.atk - baseline.atk,
            hp = candidate.hp - baseline.hp,
            def = candidate.def - baseline.def,
            spd = candidate.spd - baseline.spd,
            critChance = ((candidate.critChance - baseline.critChance) * 10.0).roundToInt() / 10.0,
            critDmg = ((candidate.critDmg - baseline.critDmg) * 10.0).roundToInt() / 10.0,
            eff = ((candidate.eff - baseline.eff) * 10.0).roundToInt() / 10.0,
            res = ((candidate.res - baseline.res) * 10.0).roundToInt() / 10.0,
            ehp = candidate.ehp - baseline.ehp,
            damageRating = candidate.damageRating - baseline.damageRating,
            score = ((candScore - baseScore) * 10.0).roundToInt() / 10.0
        )
    }
}
