package com.example.data.repo

import androidx.room.withTransaction
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.data.io.FribbelsJsonSerializer
import com.example.data.io.ImportValidationResult
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class SmartInsight(
    val id: String,
    val title: String,
    val message: String,
    val severity: String, // "upgrade", "warning", "tip"
    val targetHeroId: String? = null
)

class AccountRepository(private val db: AppDatabase) {

    private val profileDao = db.profileDao()
    private val gearDao = db.gearDao()
    private val heroDao = db.heroDao()
    private val buildDao = db.buildDao()
    private val historyDao = db.historyDao()

    suspend fun ensureSeeded() {
        db.withTransaction {
            val existing = profileDao.getProfilesOnce()
            if (existing.isEmpty()) {
                val defaultProfile = StarterAccountSeeder.createDefaultProfile()
                profileDao.upsertProfile(defaultProfile)
                heroDao.upsertAllHeroes(StarterAccountSeeder.createStarterHeroes(defaultProfile.id))
                gearDao.upsertAllGear(StarterAccountSeeder.createStarterGear(defaultProfile.id))
                buildDao.upsertAllBuilds(StarterAccountSeeder.createStarterBuilds(defaultProfile.id))
            }
        }
    }

    fun observeProfiles(): Flow<List<AccountProfile>> = profileDao.observeProfiles().map { list ->
        list.map { AccountProfile(it.id, it.name, it.server, it.createdAt) }
    }

    fun observeGear(profileId: String): Flow<List<GearPiece>> =
        gearDao.observeGearForProfile(profileId).map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    fun observeHeroes(profileId: String): Flow<List<AccountHero>> =
        heroDao.observeHeroesForProfile(profileId).map { entities ->
            entities.map {
                AccountHero(
                    id = it.id,
                    profileId = it.profileId,
                    heroCatalogId = it.heroCatalogId,
                    level = it.level,
                    imprintText = it.imprintText,
                    artifactId = it.artifactId,
                    artifactLevel = it.artifactLevel,
                    isFavorite = it.isFavorite,
                    notes = it.notes
                )
            }
        }

    fun observeSavedBuilds(profileId: String): Flow<List<SavedBuild>> =
        buildDao.observeBuildsForProfile(profileId).map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeHistory(profileId: String): Flow<List<OptimizationHistoryEntry>> =
        historyDao.observeHistory(profileId).map { entities ->
            entities.map {
                OptimizationHistoryEntry(
                    id = it.id,
                    profileId = it.profileId,
                    heroCatalogId = it.heroCatalogId,
                    combinationsAnalyzed = it.combinationsAnalyzed,
                    durationMs = it.durationMs,
                    bestScore = it.bestScore,
                    bestSpeed = it.bestSpeed,
                    timestamp = it.timestamp
                )
            }
        }

    suspend fun createProfile(name: String, server: String, seedStarter: Boolean): String {
        val id = "profile_${UUID.randomUUID().toString().take(8)}"
        db.withTransaction {
            profileDao.upsertProfile(AccountProfileEntity(id, name.trim(), server.trim(), System.currentTimeMillis()))
            if (seedStarter) {
                heroDao.upsertAllHeroes(StarterAccountSeeder.createStarterHeroes(id))
                gearDao.upsertAllGear(StarterAccountSeeder.createStarterGear(id))
                buildDao.upsertAllBuilds(StarterAccountSeeder.createStarterBuilds(id))
            }
        }
        return id
    }

    suspend fun deleteProfile(profileId: String) {
        db.withTransaction {
            gearDao.deleteGearForProfile(profileId)
            heroDao.deleteHeroesForProfile(profileId)
            buildDao.deleteBuildsForProfile(profileId)
            historyDao.deleteHistoryForProfile(profileId)
            profileDao.deleteProfile(profileId)
        }
    }

    suspend fun toggleHeroFavorite(hero: AccountHero) {
        heroDao.upsertHero(
            AccountHeroEntity(
                id = hero.id,
                profileId = hero.profileId,
                heroCatalogId = hero.heroCatalogId,
                level = hero.level,
                imprintText = hero.imprintText,
                artifactId = hero.artifactId,
                artifactLevel = hero.artifactLevel,
                isFavorite = !hero.isFavorite,
                notes = hero.notes
            )
        )
    }

    suspend fun registerHeroToAccount(profileId: String, heroCatalogId: String) {
        val existing = heroDao.getHeroesOnce(profileId).find { it.heroCatalogId == heroCatalogId }
        if (existing == null) {
            val cat = E7Catalog.heroById(heroCatalogId)
            heroDao.upsertHero(
                AccountHeroEntity(
                    id = "${profileId}_$heroCatalogId",
                    profileId = profileId,
                    heroCatalogId = heroCatalogId,
                    level = 60,
                    imprintText = "None",
                    artifactId = cat?.recommendedArtifactIds?.firstOrNull(),
                    artifactLevel = 15,
                    isFavorite = false,
                    notes = ""
                )
            )
        }
    }

    suspend fun updateHeroArtifact(hero: AccountHero, artifactId: String?, level: Int) {
        heroDao.upsertHero(
            AccountHeroEntity(
                id = hero.id,
                profileId = hero.profileId,
                heroCatalogId = hero.heroCatalogId,
                level = hero.level,
                imprintText = hero.imprintText,
                artifactId = artifactId,
                artifactLevel = level.coerceIn(0, 30),
                isFavorite = hero.isFavorite,
                notes = hero.notes
            )
        )
    }

    suspend fun toggleGearLock(piece: GearPiece) {
        gearDao.upsertGear(piece.copy(locked = !piece.locked).toEntity())
    }

    suspend fun upsertGearPiece(piece: GearPiece) {
        gearDao.upsertGear(piece.toEntity())
    }

    suspend fun deleteGearPieces(ids: List<String>) {
        if (ids.isNotEmpty()) {
            gearDao.deleteGearByIds(ids)
        }
    }

    suspend fun equipBuildToHero(
        profileId: String,
        heroCatalogId: String,
        gearBySlot: Map<GearSlot, GearPiece>
    ) {
        db.withTransaction {
            registerHeroToAccount(profileId, heroCatalogId)
            gearDao.unequipHeroGear(profileId, heroCatalogId)
            val updated = gearBySlot.values.map { it.copy(equippedHeroId = heroCatalogId).toEntity() }
            gearDao.upsertAllGear(updated)
        }
    }

    suspend fun saveBuild(build: SavedBuild) {
        buildDao.upsertBuild(build.toEntity())
    }

    suspend fun deleteSavedBuild(buildId: String) {
        buildDao.deleteBuildById(buildId)
    }

    suspend fun recordOptimization(
        profileId: String,
        heroCatalogId: String,
        combos: Long,
        durationMs: Long,
        bestScore: Double,
        bestSpeed: Int
    ) {
        historyDao.insertHistory(
            OptimizationHistoryEntity(
                id = "opt_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                heroCatalogId = heroCatalogId,
                combinationsAnalyzed = combos,
                durationMs = durationMs,
                bestScore = bestScore,
                bestSpeed = bestSpeed,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun importFribbelsJson(
        profileId: String,
        rawJson: String,
        replaceExisting: Boolean
    ): ImportValidationResult {
        val result = FribbelsJsonSerializer.importFribbelsJson(rawJson, profileId)
        if (result.errors.isEmpty()) {
            db.withTransaction {
                if (replaceExisting) {
                    gearDao.deleteGearForProfile(profileId)
                    heroDao.deleteHeroesForProfile(profileId)
                }
                if (result.heroes.isNotEmpty()) {
                    heroDao.upsertAllHeroes(
                        result.heroes.map {
                            AccountHeroEntity(
                                it.id, it.profileId, it.heroCatalogId, it.level,
                                it.imprintText, it.artifactId, it.artifactLevel, it.isFavorite, it.notes
                            )
                        }
                    )
                }
                if (result.gearPieces.isNotEmpty()) {
                    gearDao.upsertAllGear(result.gearPieces.map { it.toEntity() })
                }
            }
        }
        return result
    }

    suspend fun exportProfileJson(profile: AccountProfile): String {
        val gear = gearDao.getGearOnce(profile.id).map { it.toDomain() }
        val heroes = heroDao.getHeroesOnce(profile.id).map {
            AccountHero(it.id, it.profileId, it.heroCatalogId, it.level, it.imprintText, it.artifactId, it.artifactLevel, it.isFavorite, it.notes)
        }
        return FribbelsJsonSerializer.exportFribbelsCompatibleJson(profile, gear, heroes)
    }

    /**
     * Computes real, dynamic Smart Recommendations based on actual account inventory & hero stats.
     */
    fun generateSmartInsights(
        heroes: List<AccountHero>,
        gear: List<GearPiece>
    ): List<SmartInsight> {
        val insights = mutableListOf<SmartInsight>()
        val unequipped = gear.filter { it.equippedHeroId == null }

        // 1. Check unequipped high-speed pieces that can upgrade Ran or fastest opener
        val ranHero = heroes.find { it.heroCatalogId == "hero_ran" }
        if (ranHero != null) {
            val ranGear = gear.filter { it.equippedHeroId == "hero_ran" }
            val fasterSpares = unequipped.count { spare ->
                val spareSpd = spare.substats.find { it.type == StatType.SPD }?.value ?: 0.0
                val currentSlotSpd = ranGear.find { it.slot == spare.slot }
                    ?.substats?.find { it.type == StatType.SPD }?.value ?: 0.0
                spareSpd > currentSlotSpd && spare.set == GearSet.SPEED
            }
            if (fasterSpares > 0) {
                insights.add(
                    SmartInsight(
                        id = "insight_ran_spd",
                        title = "Upgrade de Velocidade Disponível",
                        message = "Você possui $fasterSpares equipamentos Speed sem uso com substat de SPD maior que a build atual de Ran.",
                        severity = "upgrade",
                        targetHeroId = "hero_ran"
                    )
                )
            }
        }

        // 2. Check Crit Chance overcap or Crit Damage tuning across equipped heroes
        for (ah in heroes) {
            val cat = E7Catalog.heroById(ah.heroCatalogId) ?: continue
            val equipped = gear.filter { it.equippedHeroId == ah.heroCatalogId }
            if (equipped.size == 6) {
                val art = E7Catalog.artifactById(ah.artifactId)
                val stats = EpicSevenRules.calculateHeroStats(cat, equipped, art, ah.artifactLevel)
                if (stats.overcapCritChance >= 5.0) {
                    insights.add(
                        SmartInsight(
                            id = "insight_overcap_${cat.id}",
                            title = "${cat.name}: Crit Chance Desperdiçada",
                            message = "${cat.name} está com +${stats.overcapCritChance}% de Crit Chance acima de 100%. Redirecione via gemas para ATK%, HP% ou Speed.",
                            severity = "warning",
                            targetHeroId = cat.id
                        )
                    )
                }
            }
        }

        // 3. Check unenhanced high-potential gear
        val highPotUnequipped = unequipped.count { it.enhanceLevel < 15 && it.potentialScore >= 64.0 }
        if (highPotUnequipped > 0) {
            insights.add(
                SmartInsight(
                    id = "insight_potential",
                    title = "Peças com Alto Potencial (+0/+9)",
                    message = "$highPotUnequipped peças ainda não levadas a +15 possuem potencial estimado >= 64 GS. Analise no Equipment Analyzer.",
                    severity = "tip"
                )
            )
        }

        // 4. Trash candidates check
        val trashCount = unequipped.count {
            EpicSevenRules.analyzeEquipment(it, E7Catalog.heroes).isTrashCandidate
        }
        if (trashCount > 0) {
            insights.add(
                SmartInsight(
                    id = "insight_trash",
                    title = "Limpeza de Inventário Sugerida",
                    message = "$trashCount peças sem uso foram classificadas como candidatas a descarte (sem substats sinérgicos ou main flat).",
                    severity = "tip"
                )
            )
        }

        return insights
    }

    private fun GearPieceEntity.toDomain(): GearPiece {
        val subs = FribbelsJsonSerializer.decodeSubstats(substatsJson)
        val raw = GearPiece(
            id = id,
            profileId = profileId,
            slot = runCatching { GearSlot.valueOf(slot) }.getOrDefault(GearSlot.WEAPON),
            set = runCatching { GearSet.valueOf(gearSet) }.getOrDefault(GearSet.SPEED),
            rarity = runCatching { GearRarity.valueOf(rarity) }.getOrDefault(GearRarity.EPIC),
            enhanceLevel = enhanceLevel,
            itemLevel = itemLevel,
            mainStatType = runCatching { StatType.valueOf(mainStatType) }.getOrDefault(StatType.ATK),
            mainStatValue = mainStatValue,
            substats = subs,
            locked = locked,
            equippedHeroId = equippedHeroId
        )
        val report = EpicSevenRules.analyzeEquipment(raw, E7Catalog.heroes)
        return raw.copy(
            gearScore = report.gearScore,
            potentialScore = report.potentialScore,
            qualityTier = report.qualityTier
        )
    }

    private fun GearPiece.toEntity(): GearPieceEntity = GearPieceEntity(
        id = id,
        profileId = profileId,
        slot = slot.name,
        gearSet = set.name,
        rarity = rarity.name,
        enhanceLevel = enhanceLevel,
        itemLevel = itemLevel,
        mainStatType = mainStatType.name,
        mainStatValue = mainStatValue,
        substatsJson = FribbelsJsonSerializer.encodeSubstats(substats),
        locked = locked,
        equippedHeroId = equippedHeroId
    )

    private fun SavedBuildEntity.toDomain(): SavedBuild = SavedBuild(
        id = id,
        profileId = profileId,
        name = name,
        heroCatalogId = heroCatalogId,
        weaponId = weaponId,
        helmetId = helmetId,
        armorId = armorId,
        necklaceId = necklaceId,
        ringId = ringId,
        bootsId = bootsId,
        artifactId = artifactId,
        artifactLevel = artifactLevel,
        objective = runCatching { BuildObjective.valueOf(objective) }.getOrDefault(BuildObjective.RTA),
        finalStats = FribbelsJsonSerializer.decodeStats(statsJson),
        buildScore = buildScore,
        notes = notes,
        createdAt = createdAt
    )

    private fun SavedBuild.toEntity(): SavedBuildEntity = SavedBuildEntity(
        id = id,
        profileId = profileId,
        name = name,
        heroCatalogId = heroCatalogId,
        weaponId = weaponId,
        helmetId = helmetId,
        armorId = armorId,
        necklaceId = necklaceId,
        ringId = ringId,
        bootsId = bootsId,
        artifactId = artifactId,
        artifactLevel = artifactLevel,
        objective = objective.name,
        statsJson = FribbelsJsonSerializer.encodeStats(finalStats),
        buildScore = buildScore,
        notes = notes,
        createdAt = createdAt
    )
}
