package com.example.data.catalog

import com.example.core.model.GearSet

data class MetaHeroSnapshot(
    val heroId: String,
    val pickRatePct: Double,
    val winRatePct: Double,
    val avgSpeed: Int,
    val topSets: List<GearSet>,
    val topArtifactId: String,
    val speedBracketLabel: String,
    val commonStatsSummary: String
)

data class MetaSeasonSnapshot(
    val seasonId: String,
    val seasonTitle: String,
    val mode: String, // RTA, Arena, Guild War
    val sourceAttribution: String,
    val lastUpdated: String,
    val disclaimer: String,
    val topHeroes: List<MetaHeroSnapshot>,
    val topSetsDistribution: List<Pair<GearSet, Int>>
)

object MetaCatalog {
    val snapshots: List<MetaSeasonSnapshot> = listOf(
        MetaSeasonSnapshot(
            seasonId = "rta_ambition",
            seasonTitle = "RTA — World Arena (Emperor+ Reference)",
            mode = "RTA",
            sourceAttribution = "Curated E7 Community & Fribbels Library Reference",
            lastUpdated = "2026-11-15",
            disclaimer = "Community reference benchmark snapshot (not live Smilegate server telemetry). Use alongside your actual account gear.",
            topHeroes = listOf(
                MetaHeroSnapshot("hero_ayufine", 44.2, 53.6, 178, listOf(GearSet.LIFESTEAL, GearSet.CRITICAL), "art_elbris", "170–195 SPD", "2.0k DEF • 16k HP • 100% CC • 260% CD"),
                MetaHeroSnapshot("hero_ncandy", 41.8, 52.9, 142, listOf(GearSet.COUNTER, GearSet.IMMUNITY), "art_elbris", "130–160 SPD", "3.4k ATK • 17k HP • 1.3k DEF • 260% CD"),
                MetaHeroSnapshot("hero_zio", 36.5, 54.1, 256, listOf(GearSet.SPEED, GearSet.CRITICAL), "art_tagahels", "250–265 SPD", "3.2k ATK • 85% EFF • 260% CD"),
                MetaHeroSnapshot("hero_ddr", 34.0, 52.4, 244, listOf(GearSet.SPEED, GearSet.RESIST), "art_sole_consolation", "235–255 SPD", "17k HP • 1.4k DEF • 130% EFF/RES"),
                MetaHeroSnapshot("hero_ran", 28.7, 51.8, 304, listOf(GearSet.SPEED, GearSet.CRITICAL), "art_rhianna_luciella", "298–312 SPD", "3.1k ATK • 100% CC • 240% CD"),
                MetaHeroSnapshot("hero_lhc", 26.4, 53.2, 188, listOf(GearSet.DESTRUCTION, GearSet.IMMUNITY), "art_draco_plate", "175–200 SPD", "2.2k DEF • 14.5k HP • 280% CD")
            ),
            topSetsDistribution = listOf(
                GearSet.SPEED to 52,
                GearSet.COUNTER to 16,
                GearSet.DESTRUCTION to 13,
                GearSet.LIFESTEAL to 11,
                GearSet.INJURY to 8
            )
        ),
        MetaSeasonSnapshot(
            seasonId = "arena_legend",
            seasonTitle = "Arena — Champion / Legend",
            mode = "Arena",
            sourceAttribution = "Curated E7 Community & Fribbels Library Reference",
            lastUpdated = "2026-11-15",
            disclaimer = "Community reference benchmark snapshot (not live Smilegate server telemetry).",
            topHeroes = listOf(
                MetaHeroSnapshot("hero_ncandy", 51.4, 54.0, 145, listOf(GearSet.COUNTER, GearSet.IMMUNITY), "art_elbris", "130–155 SPD", "3.5k ATK • 17.5k HP • 1.3k DEF"),
                MetaHeroSnapshot("hero_belian", 43.9, 51.7, 196, listOf(GearSet.INJURY, GearSet.IMMUNITY), "art_elbris", "185–210 SPD", "25k HP • 1.5k DEF • 85% CC"),
                MetaHeroSnapshot("hero_ayufine", 40.2, 52.8, 175, listOf(GearSet.LIFESTEAL, GearSet.CRITICAL), "art_holy_sacrifice", "165–185 SPD", "2.0k DEF • 16.5k HP"),
                MetaHeroSnapshot("hero_ran", 31.1, 55.2, 306, listOf(GearSet.SPEED, GearSet.HIT), "art_alexas_basket", "300–315 SPD", "3.0k ATK • 100% CC • 100% EFF"),
                MetaHeroSnapshot("hero_straze", 24.5, 57.4, 240, listOf(GearSet.SPEED, GearSet.TORRENT), "art_misfit_glutton", "230–250 SPD", "4.3k ATK • 100% CC • 285% CD")
            ),
            topSetsDistribution = listOf(
                GearSet.SPEED to 46,
                GearSet.COUNTER to 21,
                GearSet.INJURY to 14,
                GearSet.LIFESTEAL to 10,
                GearSet.DESTRUCTION to 9
            )
        ),
        MetaSeasonSnapshot(
            seasonId = "gw_top30",
            seasonTitle = "Guild War — Top 30 Fortresses",
            mode = "Guild War",
            sourceAttribution = "Curated E7 Community & Fribbels Library Reference",
            lastUpdated = "2026-11-15",
            disclaimer = "Community reference benchmark snapshot (not live Smilegate server telemetry).",
            topHeroes = listOf(
                MetaHeroSnapshot("hero_clilias", 46.8, 53.5, 294, listOf(GearSet.SPEED, GearSet.IMMUNITY), "art_border_coin", "288–302 SPD", "16k HP • 1.4k DEF • 110% EFF"),
                MetaHeroSnapshot("hero_choux", 38.4, 54.3, 242, listOf(GearSet.SPEED, GearSet.HEALTH), "art_proof_of_valor", "235–252 SPD", "24k HP • 1.3k DEF • 100% CC"),
                MetaHeroSnapshot("hero_krau", 35.2, 56.1, 212, listOf(GearSet.SPEED, GearSet.RESIST), "art_holy_sacrifice", "205–222 SPD", "27k HP • 1.5k DEF • 160% RES"),
                MetaHeroSnapshot("hero_celine", 29.7, 55.8, 204, listOf(GearSet.DESTRUCTION, GearSet.TORRENT), "art_secret_art", "195–215 SPD", "4.1k ATK • 100% CC • 310% CD")
            ),
            topSetsDistribution = listOf(
                GearSet.SPEED to 54,
                GearSet.DESTRUCTION to 17,
                GearSet.COUNTER to 15,
                GearSet.PROTECTION to 14
            )
        )
    )
}
