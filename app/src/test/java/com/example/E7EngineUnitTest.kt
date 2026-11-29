package com.example

import com.example.core.model.*
import com.example.core.optimizer.GearOptimizerEngine
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.data.io.FribbelsJsonSerializer
import com.example.data.local.StarterAccountSeeder
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class E7EngineUnitTest {

    @Test
    fun `stat calculation applies speed set floor and artifact scaling accurately`() {
        val ran = E7Catalog.heroById("hero_ran")!! // Base SPD = 129, floor(129 * 0.25) = 32
        val starterGear = StarterAccountSeeder.createStarterGear("p1").map {
            GearPiece(
                id = it.id, profileId = it.profileId,
                slot = GearSlot.valueOf(it.slot), set = GearSet.valueOf(it.gearSet),
                rarity = GearRarity.valueOf(it.rarity), enhanceLevel = it.enhanceLevel,
                itemLevel = it.itemLevel, mainStatType = StatType.valueOf(it.mainStatType),
                mainStatValue = it.mainStatValue,
                substats = FribbelsJsonSerializer.decodeSubstats(it.substatsJson),
                locked = it.locked, equippedHeroId = it.equippedHeroId
            )
        }
        val ranGear = starterGear.filter { it.equippedHeroId == "hero_ran" }
        val stats = EpicSevenRules.calculateHeroStats(ran, ranGear, E7Catalog.artifactById("art_rhianna_luciella"), 30)

        assertTrue(stats.activeSets.contains(GearSet.SPEED))
        assertTrue(stats.activeSets.contains(GearSet.CRITICAL))
        // Ran base 129 + 32 (Speed set) + (19+18+17+16+16+45 = 131) = 292 SPD
        assertEquals(292, stats.spd)
        assertEquals(100.0, stats.critChance, 0.01)
    }

    @Test
    fun `optimizer finds faster ran build using unequipped speed pieces`() = runTest {
        val ran = E7Catalog.heroById("hero_ran")!!
        val starterGear = StarterAccountSeeder.createStarterGear("p1").map {
            GearPiece(
                id = it.id, profileId = it.profileId,
                slot = GearSlot.valueOf(it.slot), set = GearSet.valueOf(it.gearSet),
                rarity = GearRarity.valueOf(it.rarity), enhanceLevel = it.enhanceLevel,
                itemLevel = it.itemLevel, mainStatType = StatType.valueOf(it.mainStatType),
                mainStatValue = it.mainStatValue,
                substats = FribbelsJsonSerializer.decodeSubstats(it.substatsJson),
                locked = it.locked, equippedHeroId = it.equippedHeroId
            )
        }
        val engine = GearOptimizerEngine()
        val cfg = OptimizerConfig(
            heroCatalogId = "hero_ran",
            minSpd = 298,
            priority1 = StatPriorityStat.SPD,
            requiredFourPieceSet = GearSet.SPEED
        )
        val result = engine.optimize(ran, starterGear, cfg, emptyMap(), null).last()
        assertEquals(OptimizerStatus.COMPLETED, result.status)
        assertTrue("Expected at least one >=298 SPD build", result.results.isNotEmpty())
        assertTrue(result.results.first().finalStats.spd >= 298)
    }

    @Test
    fun `equipment analyzer detects trash candidate and high speed excellent piece`() {
        val fastPiece = GearPiece(
            id = "fast_1", profileId = "p1", slot = GearSlot.WEAPON, set = GearSet.SPEED,
            rarity = GearRarity.EPIC, enhanceLevel = 15, itemLevel = 90,
            mainStatType = StatType.ATK, mainStatValue = 525.0,
            substats = listOf(SubstatEntry(StatType.SPD, 22.0), SubstatEntry(StatType.DEF, 25.0))
        )
        val fastReport = EpicSevenRules.analyzeEquipment(fastPiece, E7Catalog.heroes)
        assertEquals(GearQualityTier.EXCELLENT, fastReport.qualityTier)
        assertFalse(fastReport.isTrashCandidate)

        val trashPiece = GearPiece(
            id = "trash_1", profileId = "p1", slot = GearSlot.RING, set = GearSet.HIT,
            rarity = GearRarity.RARE, enhanceLevel = 12, itemLevel = 70,
            mainStatType = StatType.DEF, mainStatValue = 180.0,
            substats = listOf(SubstatEntry(StatType.HP, 120.0), SubstatEntry(StatType.ATK, 25.0))
        )
        val trashReport = EpicSevenRules.analyzeEquipment(trashPiece, E7Catalog.heroes)
        assertTrue(trashReport.isTrashCandidate)
    }

    @Test
    fun `fribbels json export and reimport roundtrip preserves gear and heroes`() {
        val profile = AccountProfile("p1", "TestHeir", "Global", 1000L)
        val starterGear = StarterAccountSeeder.createStarterGear("p1").map {
            GearPiece(
                id = it.id, profileId = it.profileId,
                slot = GearSlot.valueOf(it.slot), set = GearSet.valueOf(it.gearSet),
                rarity = GearRarity.valueOf(it.rarity), enhanceLevel = it.enhanceLevel,
                itemLevel = it.itemLevel, mainStatType = StatType.valueOf(it.mainStatType),
                mainStatValue = it.mainStatValue,
                substats = FribbelsJsonSerializer.decodeSubstats(it.substatsJson),
                locked = it.locked, equippedHeroId = it.equippedHeroId
            )
        }
        val starterHeroes = StarterAccountSeeder.createStarterHeroes("p1").map {
            AccountHero(it.id, it.profileId, it.heroCatalogId, it.level, it.imprintText, it.artifactId, it.artifactLevel, it.isFavorite, it.notes)
        }
        val json = FribbelsJsonSerializer.exportFribbelsCompatibleJson(profile, starterGear, starterHeroes)
        val imported = FribbelsJsonSerializer.importFribbelsJson(json, "p2")
        assertTrue(imported.errors.isEmpty())
        assertEquals(starterGear.size, imported.gearPieces.size)
        assertEquals(starterHeroes.size, imported.heroes.size)
    }
}
