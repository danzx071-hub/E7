package com.example.data.io

import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID

@JsonClass(generateAdapter = true)
data class FribbelsStatDto(
    val type: String,
    val value: Double,
    val modified: Boolean? = false
)

@JsonClass(generateAdapter = true)
data class FribbelsItemDto(
    val id: String? = null,
    val gear: String, // Weapon, Helmet, Armor, Necklace, Ring, Boots
    val rank: String, // Epic, Heroic, Rare, Good, Normal
    val set: String,  // SpeedSet, CritSet, etc. or Speed, Critical
    val enhance: Int = 15,
    val level: Int = 85,
    val main: FribbelsStatDto,
    val substats: List<FribbelsStatDto> = emptyList(),
    val locked: Boolean = false,
    val equippedById: String? = null,
    val equippedByName: String? = null
)

@JsonClass(generateAdapter = true)
data class FribbelsHeroDto(
    val id: String? = null,
    val name: String,
    val artifactName: String? = null,
    val artifactLevel: Int? = 15,
    val imprint: String? = "None",
    val favorite: Boolean? = false
)

@JsonClass(generateAdapter = true)
data class FribbelsExportRootDto(
    val format: String? = "E7UltimateOptimizer_FribbelsCompat_v1",
    val exportedAt: Long? = null,
    val profileName: String? = null,
    val server: String? = null,
    val items: List<FribbelsItemDto> = emptyList(),
    val heroes: List<FribbelsHeroDto> = emptyList()
)

data class ImportValidationResult(
    val gearPieces: List<GearPiece>,
    val heroes: List<AccountHero>,
    val warnings: List<String>,
    val errors: List<String>
)

object FribbelsJsonSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val rootAdapter = moshi.adapter(FribbelsExportRootDto::class.java).indent("  ")
    private val substatListType = Types.newParameterizedType(List::class.java, FribbelsStatDto::class.java)
    private val substatAdapter = moshi.adapter<List<FribbelsStatDto>>(substatListType)
    private val statsAdapter = moshi.adapter(CalculatedStatsDto::class.java)

    @JsonClass(generateAdapter = true)
    data class CalculatedStatsDto(
        val atk: Int,
        val hp: Int,
        val def: Int,
        val spd: Int,
        val critChance: Double,
        val critDmg: Double,
        val eff: Double,
        val res: Double,
        val ehp: Double,
        val damageRating: Double,
        val activeSets: List<String>,
        val totalGearScore: Double,
        val overcapCritChance: Double
    )

    fun encodeSubstats(substats: List<SubstatEntry>): String {
        val dtos = substats.map { FribbelsStatDto(it.type.name, it.value, it.isModded) }
        return substatAdapter.toJson(dtos)
    }

    fun decodeSubstats(json: String): List<SubstatEntry> {
        return try {
            val dtos = substatAdapter.fromJson(json).orEmpty()
            dtos.mapNotNull { dto ->
                parseStatType(dto.type)?.let { SubstatEntry(it, dto.value, dto.modified ?: false) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeStats(stats: CalculatedStats): String {
        return statsAdapter.toJson(
            CalculatedStatsDto(
                atk = stats.atk,
                hp = stats.hp,
                def = stats.def,
                spd = stats.spd,
                critChance = stats.critChance,
                critDmg = stats.critDmg,
                eff = stats.eff,
                res = stats.res,
                ehp = stats.ehp,
                damageRating = stats.damageRating,
                activeSets = stats.activeSets.map { it.name },
                totalGearScore = stats.totalGearScore,
                overcapCritChance = stats.overcapCritChance
            )
        )
    }

    fun decodeStats(json: String): CalculatedStats {
        val dto = statsAdapter.fromJson(json)
            ?: return CalculatedStats(0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, emptyList(), 0.0)
        return CalculatedStats(
            atk = dto.atk,
            hp = dto.hp,
            def = dto.def,
            spd = dto.spd,
            critChance = dto.critChance,
            critDmg = dto.critDmg,
            eff = dto.eff,
            res = dto.res,
            ehp = dto.ehp,
            damageRating = dto.damageRating,
            activeSets = dto.activeSets.mapNotNull { runCatching { GearSet.valueOf(it) }.getOrNull() },
            totalGearScore = dto.totalGearScore,
            overcapCritChance = dto.overcapCritChance
        )
    }

    fun exportFribbelsCompatibleJson(
        profile: AccountProfile,
        gear: List<GearPiece>,
        heroes: List<AccountHero>
    ): String {
        val items = gear.map { g ->
            val heroName = g.equippedHeroId?.let { hid -> E7Catalog.heroById(hid)?.name }
            FribbelsItemDto(
                id = g.id,
                gear = g.slot.label,
                rank = g.rarity.label,
                set = "${g.set.displayName}Set",
                enhance = g.enhanceLevel,
                level = g.itemLevel,
                main = FribbelsStatDto(toFribbelsStatName(g.mainStatType), g.mainStatValue),
                substats = g.substats.map { FribbelsStatDto(toFribbelsStatName(it.type), it.value, it.isModded) },
                locked = g.locked,
                equippedById = g.equippedHeroId,
                equippedByName = heroName
            )
        }
        val heroDtos = heroes.mapNotNull { ah ->
            val cat = E7Catalog.heroById(ah.heroCatalogId) ?: return@mapNotNull null
            val art = E7Catalog.artifactById(ah.artifactId)
            FribbelsHeroDto(
                id = ah.heroCatalogId,
                name = cat.name,
                artifactName = art?.name,
                artifactLevel = ah.artifactLevel,
                imprint = ah.imprintText,
                favorite = ah.isFavorite
            )
        }
        return rootAdapter.toJson(
            FribbelsExportRootDto(
                exportedAt = System.currentTimeMillis(),
                profileName = profile.name,
                server = profile.server,
                items = items,
                heroes = heroDtos
            )
        )
    }

    fun importFribbelsJson(rawJson: String, profileId: String): ImportValidationResult {
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()

        val parsed = try {
            rootAdapter.fromJson(rawJson)
        } catch (e: Exception) {
            errors.add("Invalid JSON syntax: ${e.localizedMessage ?: "Cannot parse Fribbels export"}")
            return ImportValidationResult(emptyList(), emptyList(), warnings, errors)
        }

        if (parsed == null) {
            errors.add("Empty JSON payload.")
            return ImportValidationResult(emptyList(), emptyList(), warnings, errors)
        }

        if (parsed.items.isEmpty() && parsed.heroes.isEmpty()) {
            errors.add("No 'items' or 'heroes' arrays found in JSON.")
            return ImportValidationResult(emptyList(), emptyList(), warnings, errors)
        }

        val importedHeroes = mutableListOf<AccountHero>()
        val heroNameToCatalogId = E7Catalog.heroes.associate { it.name.lowercase() to it.id }

        for (hDto in parsed.heroes) {
            val catalogId = when {
                hDto.id != null && E7Catalog.heroById(hDto.id) != null -> hDto.id
                else -> heroNameToCatalogId[hDto.name.trim().lowercase()]
            }
            if (catalogId == null) {
                warnings.add("Skipped unknown hero '${hDto.name}' (not in local hero catalog).")
                continue
            }
            val artId = hDto.artifactName?.let { aName ->
                E7Catalog.artifacts.find { it.name.equals(aName.trim(), ignoreCase = true) }?.id
            }
            importedHeroes.add(
                AccountHero(
                    id = "${profileId}_$catalogId",
                    profileId = profileId,
                    heroCatalogId = catalogId,
                    artifactId = artId,
                    artifactLevel = (hDto.artifactLevel ?: 15).coerceIn(0, 30),
                    imprintText = hDto.imprint ?: "None",
                    isFavorite = hDto.favorite ?: false
                )
            )
        }

        val importedGear = mutableListOf<GearPiece>()
        parsed.items.forEachIndexed { idx, dto ->
            val slot = parseSlot(dto.gear)
            val set = parseSet(dto.set)
            val rarity = parseRarity(dto.rank)
            val mainType = parseStatType(dto.main.type)

            if (slot == null || set == null || mainType == null) {
                warnings.add("Item #${idx + 1}: Unsupported slot '${dto.gear}', set '${dto.set}', or main stat '${dto.main.type}'.")
                return@forEachIndexed
            }
            if (dto.enhance !in 0..15) {
                warnings.add("Item #${idx + 1}: Enhance level ${dto.enhance} clamped to 0..15.")
            }
            if (dto.main.value <= 0.0) {
                warnings.add("Item #${idx + 1}: Suspicious main stat value (${dto.main.value}).")
            }

            val subs = dto.substats.mapNotNull { subDto ->
                val st = parseStatType(subDto.type)
                if (st == null) {
                    warnings.add("Item #${idx + 1}: Unknown substat '${subDto.type}' ignored.")
                    null
                } else {
                    if (subDto.value < 0) warnings.add("Item #${idx + 1}: Negative substat corrected.")
                    SubstatEntry(st, subDto.value.coerceAtLeast(0.0), subDto.modified ?: false)
                }
            }

            val equippedCatalogId = when {
                dto.equippedById != null && E7Catalog.heroById(dto.equippedById) != null -> dto.equippedById
                dto.equippedByName != null -> heroNameToCatalogId[dto.equippedByName.trim().lowercase()]
                else -> null
            }

            val basePiece = GearPiece(
                id = dto.id ?: "gear_${UUID.randomUUID().toString().take(8)}",
                profileId = profileId,
                slot = slot,
                set = set,
                rarity = rarity ?: GearRarity.EPIC,
                enhanceLevel = dto.enhance.coerceIn(0, 15),
                itemLevel = dto.level.coerceIn(1, 90),
                mainStatType = mainType,
                mainStatValue = dto.main.value.coerceAtLeast(1.0),
                substats = subs,
                locked = dto.locked,
                equippedHeroId = equippedCatalogId
            )
            val report = EpicSevenRules.analyzeEquipment(basePiece, E7Catalog.heroes)
            importedGear.add(
                basePiece.copy(
                    gearScore = report.gearScore,
                    potentialScore = report.potentialScore,
                    qualityTier = report.qualityTier
                )
            )
        }

        return ImportValidationResult(importedGear, importedHeroes, warnings, errors)
    }

    private fun parseSlot(raw: String): GearSlot? = when (raw.trim().lowercase()) {
        "weapon" -> GearSlot.WEAPON
        "helmet", "helm" -> GearSlot.HELMET
        "armor", "chest" -> GearSlot.ARMOR
        "necklace", "neck" -> GearSlot.NECKLACE
        "ring" -> GearSlot.RING
        "boots", "boot" -> GearSlot.BOOTS
        else -> null
    }

    private fun parseRarity(raw: String): GearRarity? = when (raw.trim().lowercase()) {
        "epic" -> GearRarity.EPIC
        "heroic" -> GearRarity.HEROIC
        "rare" -> GearRarity.RARE
        "good" -> GearRarity.GOOD
        "normal" -> GearRarity.NORMAL
        else -> null
    }

    private fun parseSet(raw: String): GearSet? {
        val cleaned = raw.trim().lowercase().removeSuffix("set").trim()
        return GearSet.entries.find {
            it.displayName.lowercase() == cleaned || it.name.lowercase() == cleaned
        }
    }

    private fun parseStatType(raw: String): StatType? = when (raw.trim().lowercase()) {
        "atk", "attack" -> StatType.ATK
        "atk_pct", "attackpercent", "atk%" -> StatType.ATK_PCT
        "hp", "health" -> StatType.HP
        "hp_pct", "healthpercent", "hp%" -> StatType.HP_PCT
        "def", "defense" -> StatType.DEF
        "def_pct", "defensepercent", "def%" -> StatType.DEF_PCT
        "spd", "speed" -> StatType.SPD
        "crit_chance", "criticalhitchancepercent", "critchance", "cc", "cc%" -> StatType.CRIT_CHANCE
        "crit_dmg", "criticalhitdamagepercent", "critdamage", "cd", "cd%" -> StatType.CRIT_DMG
        "eff", "effectivenesspercent", "effectiveness", "eff%" -> StatType.EFF
        "res", "effectresistancepercent", "effectresistance", "res%" -> StatType.RES
        else -> null
    }

    private fun toFribbelsStatName(type: StatType): String = when (type) {
        StatType.ATK -> "Attack"
        StatType.ATK_PCT -> "AttackPercent"
        StatType.HP -> "Health"
        StatType.HP_PCT -> "HealthPercent"
        StatType.DEF -> "Defense"
        StatType.DEF_PCT -> "DefensePercent"
        StatType.SPD -> "Speed"
        StatType.CRIT_CHANCE -> "CriticalHitChancePercent"
        StatType.CRIT_DMG -> "CriticalHitDamagePercent"
        StatType.EFF -> "EffectivenessPercent"
        StatType.RES -> "EffectResistancePercent"
    }
}
