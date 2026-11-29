package com.example.core.model

enum class Element(val label: String) {
    FIRE("Fire"),
    ICE("Ice"),
    EARTH("Earth"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class HeroClass(val label: String) {
    KNIGHT("Knight"),
    WARRIOR("Warrior"),
    THIEF("Thief"),
    RANGER("Ranger"),
    MAGE("Mage"),
    SOUL_WEAVER("Soul Weaver")
}

enum class GearSlot(val label: String, val shortLabel: String, val index: Int) {
    WEAPON("Weapon", "WPN", 0),
    HELMET("Helmet", "HLM", 1),
    ARMOR("Armor", "ARM", 2),
    NECKLACE("Necklace", "NCK", 3),
    RING("Ring", "RNG", 4),
    BOOTS("Boots", "BTS", 5)
}

enum class GearRarity(val label: String, val initialRolls: Int) {
    EPIC("Epic", 4),
    HEROIC("Heroic", 3),
    RARE("Rare", 2),
    GOOD("Good", 1),
    NORMAL("Normal", 0)
}

enum class StatType(val label: String, val shortLabel: String, val isPercent: Boolean) {
    ATK("Attack", "ATK", false),
    ATK_PCT("Attack %", "ATK%", true),
    HP("Health", "HP", false),
    HP_PCT("Health %", "HP%", true),
    DEF("Defense", "DEF", false),
    DEF_PCT("Defense %", "DEF%", true),
    SPD("Speed", "SPD", false),
    CRIT_CHANCE("Crit Chance", "CC%", true),
    CRIT_DMG("Crit Damage", "CD%", true),
    EFF("Effectiveness", "EFF%", true),
    RES("Effect Resistance", "RES%", true)
}

enum class GearSet(
    val displayName: String,
    val piecesRequired: Int,
    val shortCode: String,
    val bonusSummary: String
) {
    SPEED("Speed", 4, "SPD", "+25% Base SPD"),
    ATTACK("Attack", 4, "ATK", "+45% Base ATK"),
    DESTRUCTION("Destruction", 4, "DST", "+40% Crit DMG"),
    LIFESTEAL("Lifesteal", 4, "LFS", "20% DMG healed"),
    COUNTER("Counter", 4, "CNT", "30% Counter chance"),
    RAGE("Rage", 4, "RAG", "+30% DMG vs debuffed"),
    REVENGE("Revenge", 4, "REV", "+12% SPD + missing HP scaling"),
    INJURY("Injury", 4, "INJ", "Up to 12% max HP injury"),
    PROTECTION("Protection", 4, "PRT", "15% max HP ally barrier"),
    REVERSAL("Reversal", 4, "RVS", "+15% SPD & revive buff"),
    RIPOSTE("Riposte", 4, "RPS", "20% evade counter"),
    HEALTH("Health", 2, "HP", "+20% Base HP"),
    DEFENSE("Defense", 2, "DEF", "+20% Base DEF"),
    CRITICAL("Critical", 2, "CRT", "+12% Crit Chance"),
    HIT("Hit", 2, "HIT", "+20% Effectiveness"),
    RESIST("Resist", 2, "RES", "+20% Effect Resistance"),
    IMMUNITY("Immunity", 2, "IMM", "1-turn Immunity at start"),
    UNITY("Unity", 2, "UNI", "+8% Dual Attack chance"),
    PENETRATION("Penetration", 2, "PEN", "15% DEF penetration (single target)"),
    TORRENT("Torrent", 2, "TOR", "+10% DMG, -10% Base HP")
}

data class SubstatEntry(
    val type: StatType,
    val value: Double,
    val isModded: Boolean = false
)

enum class GearQualityTier(val label: String) {
    EXCELLENT("EXCELLENT"),
    VERY_GOOD("VERY GOOD"),
    GOOD("GOOD"),
    AVERAGE("AVERAGE"),
    BAD("BAD"),
    TRASH_CANDIDATE("TRASH CANDIDATE")
}

data class GearPiece(
    val id: String,
    val profileId: String,
    val slot: GearSlot,
    val set: GearSet,
    val rarity: GearRarity,
    val enhanceLevel: Int,
    val itemLevel: Int,
    val mainStatType: StatType,
    val mainStatValue: Double,
    val substats: List<SubstatEntry>,
    val locked: Boolean = false,
    val equippedHeroId: String? = null,
    val gearScore: Double = 0.0,
    val potentialScore: Double = 0.0,
    val qualityTier: GearQualityTier = GearQualityTier.AVERAGE
)

data class HeroBaseStats(
    val atk: Int,
    val hp: Int,
    val def: Int,
    val spd: Int,
    val critChance: Double,
    val critDmg: Double,
    val eff: Double,
    val res: Double,
    val dualAtk: Double = 3.0
)

data class HeroSkill(
    val slotName: String, // S1, S2, S3
    val name: String,
    val cooldown: Int,
    val isPassive: Boolean = false,
    val multiplierText: String,
    val soulburnText: String? = null,
    val description: String
)

enum class BuildObjective(val label: String, val isPvp: Boolean) {
    PVP_OFFENSE("PvP Offense", true),
    PVP_DEFENSE("PvP Defense", true),
    RTA("RTA", true),
    ARENA("Arena", true),
    GUILD_WAR("Guild War", true),
    HUNT("Hunt", false),
    ABYSS("Abyss", false),
    EXPEDITION("Expeditions", false),
    RAID("Labyrinth / Raid", false),
    PVE_GENERAL("PvE General", false)
}

data class HeroCatalogEntry(
    val id: String,
    val name: String,
    val element: Element,
    val heroClass: HeroClass,
    val rarity: Int,
    val baseStats: HeroBaseStats,
    val specialtyChange: String? = null,
    val passiveSummary: String,
    val skills: List<HeroSkill>,
    val recommendedSets: List<List<GearSet>>,
    val recommendedArtifactIds: List<String>,
    val popularBuildNames: List<String>,
    val pvpRole: String,
    val pveRole: String,
    val primaryScalingStats: List<StatType>,
    val archetypeTitle: String
)

data class AccountHero(
    val id: String,
    val profileId: String,
    val heroCatalogId: String,
    val level: Int = 60,
    val imprintText: String = "None",
    val artifactId: String? = null,
    val artifactLevel: Int = 15,
    val isFavorite: Boolean = false,
    val notes: String = ""
)

data class ArtifactEntry(
    val id: String,
    val name: String,
    val compatibleClass: HeroClass?, // null means All Classes
    val rarity: Int,
    val baseAtk: Int,
    val maxAtk: Int,
    val baseHp: Int,
    val maxHp: Int,
    val effectTemplate: String,
    val baseEffectValue: Double,
    val maxEffectValue: Double,
    val effectUnit: String,
    val recommendedHeroIds: List<String>,
    val recommendedObjectives: List<BuildObjective>
)

data class CalculatedStats(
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
    val activeSets: List<GearSet>,
    val totalGearScore: Double,
    val overcapCritChance: Double = 0.0
)

data class SavedBuild(
    val id: String,
    val profileId: String,
    val name: String,
    val heroCatalogId: String,
    val weaponId: String?,
    val helmetId: String?,
    val armorId: String?,
    val necklaceId: String?,
    val ringId: String?,
    val bootsId: String?,
    val artifactId: String?,
    val artifactLevel: Int,
    val objective: BuildObjective,
    val finalStats: CalculatedStats,
    val buildScore: Double,
    val notes: String,
    val createdAt: Long
)

data class AccountProfile(
    val id: String,
    val name: String,
    val server: String,
    val createdAt: Long
)

data class OptimizationHistoryEntry(
    val id: String,
    val profileId: String,
    val heroCatalogId: String,
    val combinationsAnalyzed: Long,
    val durationMs: Long,
    val bestScore: Double,
    val bestSpeed: Int,
    val timestamp: Long
)

enum class StatPriorityStat(val label: String) {
    SPD("Speed"),
    ATK("Attack"),
    HP("HP"),
    DEF("Defense"),
    EHP("Effective HP"),
    DMG("Damage Output"),
    CC("Crit Chance"),
    CD("Crit Damage"),
    EFF("Effectiveness"),
    RES("Effect Resistance"),
    GS("Gear Score")
}

data class OptimizerConfig(
    val heroCatalogId: String,
    val objective: BuildObjective = BuildObjective.RTA,
    val minSpd: Int? = null,
    val maxSpd: Int? = null,
    val minHp: Int? = null,
    val maxHp: Int? = null,
    val minAtk: Int? = null,
    val maxAtk: Int? = null,
    val minDef: Int? = null,
    val maxDef: Int? = null,
    val minCc: Double? = null,
    val minCd: Double? = null,
    val minEff: Double? = null,
    val minRes: Double? = null,
    val priority1: StatPriorityStat = StatPriorityStat.SPD,
    val priority2: StatPriorityStat = StatPriorityStat.ATK,
    val priority3: StatPriorityStat = StatPriorityStat.CC,
    val priority4: StatPriorityStat = StatPriorityStat.CD,
    val requiredFourPieceSet: GearSet? = null,
    val requiredTwoPieceSet: GearSet? = null,
    val includeEquippedFromOthers: Boolean = true,
    val includeLockedGear: Boolean = true,
    val allowedNeckMainStats: Set<StatType> = emptySet(),
    val allowedRingMainStats: Set<StatType> = emptySet(),
    val allowedBootsMainStats: Set<StatType> = emptySet(),
    val artifactId: String? = null,
    val artifactLevel: Int = 15,
    val maxResults: Int = 100
)

data class OptimizationResultItem(
    val rank: Int,
    val gearBySlot: Map<GearSlot, GearPiece>,
    val finalStats: CalculatedStats,
    val buildScore: Double,
    val potentialScore: Double,
    val deltasVsCurrent: StatDeltas?,
    val recommendationReason: String
)

data class StatDeltas(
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
    val score: Double
)

enum class OptimizerStatus {
    IDLE,
    RUNNING,
    CANCELLED,
    COMPLETED
}

data class OptimizerProgress(
    val status: OptimizerStatus = OptimizerStatus.IDLE,
    val combinationsAnalyzed: Long = 0L,
    val estimatedTotal: Long = 0L,
    val estimatedRemaining: Long = 0L,
    val bestScoreSoFar: Double = 0.0,
    val bestSpeedSoFar: Int = 0,
    val elapsedMs: Long = 0L,
    val results: List<OptimizationResultItem> = emptyList(),
    val statusMessage: String = ""
)

data class GearAnalysisReport(
    val piece: GearPiece,
    val gearScore: Double,
    val potentialScore: Double,
    val qualityTier: GearQualityTier,
    val rollEfficiencyPct: Int,
    val synergySummary: String,
    val bestHeroCandidates: List<Pair<HeroCatalogEntry, Int>>,
    val isTrashCandidate: Boolean,
    val trashReason: String?
)
