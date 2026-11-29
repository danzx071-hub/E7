package com.example.data.local

import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.example.data.io.FribbelsJsonSerializer

object StarterAccountSeeder {

    const val DEFAULT_PROFILE_ID = "profile_main_global"

    fun createDefaultProfile(): AccountProfileEntity = AccountProfileEntity(
        id = DEFAULT_PROFILE_ID,
        name = "Heir Main Account",
        server = "Global",
        createdAt = System.currentTimeMillis() - 86_400_000L
    )

    fun createStarterHeroes(profileId: String = DEFAULT_PROFILE_ID): List<AccountHeroEntity> {
        val starterConfig = listOf(
            Triple("hero_ran", "art_rhianna_luciella", true),
            Triple("hero_aravi", "art_proof_of_valor", true),
            Triple("hero_ncandy", "art_elbris", true),
            Triple("hero_zio", "art_tagahels", true),
            Triple("hero_lhc", "art_draco_plate", false),
            Triple("hero_ayufine", "art_elbris", true),
            Triple("hero_stene", "art_tagahels", false),
            Triple("hero_clilias", "art_border_coin", false),
            Triple("hero_straze", "art_misfit_glutton", false),
            Triple("hero_ddr", "art_sole_consolation", false),
            Triple("hero_tamarinne", "art_magarahas", false),
            Triple("hero_sigret", "art_daydream_joker", false),
            Triple("hero_brieg", "art_proof_of_valor", false),
            Triple("hero_krau", "art_aurius", false)
        )
        return starterConfig.map { (heroId, artId, fav) ->
            AccountHeroEntity(
                id = "${profileId}_$heroId",
                profileId = profileId,
                heroCatalogId = heroId,
                level = 60,
                imprintText = "S",
                artifactId = artId,
                artifactLevel = 24,
                isFavorite = fav,
                notes = ""
            )
        }
    }

    fun createStarterGear(profileId: String = DEFAULT_PROFILE_ID): List<GearPieceEntity> {
        val rawPieces = listOf(
            // --- Ran's current Speed/Crit build (with room for upgrade!) ---
            gear(profileId, "g_ran_wpn", GearSlot.WEAPON, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.SPD, 19.0), sub(StatType.CRIT_CHANCE, 12.0), sub(StatType.ATK_PCT, 16.0), sub(StatType.CRIT_DMG, 14.0)), true, "hero_ran"),
            gear(profileId, "g_ran_hlm", GearSlot.HELMET, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.SPD, 18.0), sub(StatType.CRIT_CHANCE, 14.0), sub(StatType.ATK_PCT, 14.0), sub(StatType.EFF, 12.0)), true, "hero_ran"),
            gear(profileId, "g_ran_arm", GearSlot.ARMOR, GearSet.CRITICAL, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.SPD, 17.0), sub(StatType.CRIT_CHANCE, 15.0), sub(StatType.CRIT_DMG, 18.0), sub(StatType.HP_PCT, 9.0)), true, "hero_ran"),
            gear(profileId, "g_ran_nck", GearSlot.NECKLACE, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.CRIT_DMG, 70.0,
                listOf(sub(StatType.SPD, 16.0), sub(StatType.CRIT_CHANCE, 16.0), sub(StatType.ATK_PCT, 15.0), sub(StatType.EFF, 8.0)), true, "hero_ran"),
            gear(profileId, "g_ran_rng", GearSlot.RING, GearSet.CRITICAL, GearRarity.EPIC, 15, 90, StatType.ATK_PCT, 65.0,
                listOf(sub(StatType.SPD, 16.0), sub(StatType.CRIT_CHANCE, 15.0), sub(StatType.CRIT_DMG, 19.0), sub(StatType.HP_PCT, 7.0)), true, "hero_ran"),
            gear(profileId, "g_ran_bts", GearSlot.BOOTS, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.SPD, 45.0,
                listOf(sub(StatType.CRIT_CHANCE, 18.0), sub(StatType.CRIT_DMG, 21.0), sub(StatType.ATK_PCT, 17.0), sub(StatType.EFF, 11.0)), true, "hero_ran"),

            // --- Unequipped High-Potential Upgrades for Ran / Openers / DPS ---
            gear(profileId, "g_un_spd_wpn1", GearSlot.WEAPON, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.SPD, 22.0), sub(StatType.CRIT_CHANCE, 10.0), sub(StatType.ATK_PCT, 18.0), sub(StatType.EFF, 10.0)), true, null),
            gear(profileId, "g_un_spd_hlm1", GearSlot.HELMET, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.SPD, 21.0), sub(StatType.CRIT_CHANCE, 9.0), sub(StatType.CRIT_DMG, 16.0), sub(StatType.ATK_PCT, 13.0)), true, null),
            gear(profileId, "g_un_spd_nck1", GearSlot.NECKLACE, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.CRIT_DMG, 70.0,
                listOf(sub(StatType.SPD, 20.0), sub(StatType.CRIT_CHANCE, 12.0), sub(StatType.ATK_PCT, 18.0), sub(StatType.HP_PCT, 8.0)), true, null),
            gear(profileId, "g_un_hit_rng1", GearSlot.RING, GearSet.HIT, GearRarity.EPIC, 15, 90, StatType.ATK_PCT, 65.0,
                listOf(sub(StatType.SPD, 21.0), sub(StatType.CRIT_CHANCE, 11.0), sub(StatType.EFF, 16.0), sub(StatType.CRIT_DMG, 13.0)), false, null),
            gear(profileId, "g_un_tor_arm1", GearSlot.ARMOR, GearSet.TORRENT, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.SPD, 16.0), sub(StatType.CRIT_CHANCE, 14.0), sub(StatType.CRIT_DMG, 20.0), sub(StatType.EFF, 7.0)), false, null),
            gear(profileId, "g_un_tor_rng1", GearSlot.RING, GearSet.TORRENT, GearRarity.EPIC, 15, 90, StatType.ATK_PCT, 65.0,
                listOf(sub(StatType.SPD, 15.0), sub(StatType.CRIT_CHANCE, 13.0), sub(StatType.CRIT_DMG, 22.0), sub(StatType.HP_PCT, 6.0)), false, null),

            // --- A.Ravi Counter/Pen Build ---
            gear(profileId, "g_aravi_wpn", GearSlot.WEAPON, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.HP_PCT, 24.0), sub(StatType.CRIT_DMG, 21.0), sub(StatType.CRIT_CHANCE, 9.0), sub(StatType.SPD, 10.0)), true, "hero_aravi"),
            gear(profileId, "g_aravi_hlm", GearSlot.HELMET, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.HP_PCT, 20.0), sub(StatType.DEF_PCT, 16.0), sub(StatType.CRIT_DMG, 18.0), sub(StatType.SPD, 11.0)), true, "hero_aravi"),
            gear(profileId, "g_aravi_arm", GearSlot.ARMOR, GearSet.PENETRATION, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.HP_PCT, 22.0), sub(StatType.CRIT_DMG, 19.0), sub(StatType.CRIT_CHANCE, 10.0), sub(StatType.SPD, 9.0)), true, "hero_aravi"),
            gear(profileId, "g_aravi_nck", GearSlot.NECKLACE, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.CRIT_DMG, 70.0,
                listOf(sub(StatType.HP_PCT, 26.0), sub(StatType.DEF_PCT, 15.0), sub(StatType.CRIT_CHANCE, 11.0), sub(StatType.SPD, 8.0)), true, "hero_aravi"),
            gear(profileId, "g_aravi_rng", GearSlot.RING, GearSet.PENETRATION, GearRarity.EPIC, 15, 90, StatType.HP_PCT, 65.0,
                listOf(sub(StatType.DEF_PCT, 18.0), sub(StatType.CRIT_DMG, 20.0), sub(StatType.CRIT_CHANCE, 12.0), sub(StatType.SPD, 10.0)), true, "hero_aravi"),
            gear(profileId, "g_aravi_bts", GearSlot.BOOTS, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.SPD, 45.0,
                listOf(sub(StatType.HP_PCT, 24.0), sub(StatType.DEF_PCT, 14.0), sub(StatType.CRIT_DMG, 17.0), sub(StatType.CRIT_CHANCE, 9.0)), true, "hero_aravi"),

            // --- Navy Captain Landy Counter/Immunity Build ---
            gear(profileId, "g_nc_wpn", GearSlot.WEAPON, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.ATK_PCT, 22.0), sub(StatType.HP_PCT, 16.0), sub(StatType.CRIT_CHANCE, 14.0), sub(StatType.CRIT_DMG, 16.0)), true, "hero_ncandy"),
            gear(profileId, "g_nc_hlm", GearSlot.HELMET, GearSet.IMMUNITY, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.ATK_PCT, 18.0), sub(StatType.DEF_PCT, 14.0), sub(StatType.CRIT_CHANCE, 15.0), sub(StatType.CRIT_DMG, 19.0)), true, "hero_ncandy"),
            gear(profileId, "g_nc_arm", GearSlot.ARMOR, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.HP_PCT, 21.0), sub(StatType.DEF_PCT, 15.0), sub(StatType.CRIT_CHANCE, 14.0), sub(StatType.CRIT_DMG, 18.0)), true, "hero_ncandy"),
            gear(profileId, "g_nc_nck", GearSlot.NECKLACE, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.CRIT_DMG, 70.0,
                listOf(sub(StatType.ATK_PCT, 21.0), sub(StatType.HP_PCT, 16.0), sub(StatType.CRIT_CHANCE, 15.0), sub(StatType.DEF_PCT, 10.0)), true, "hero_ncandy"),
            gear(profileId, "g_nc_rng", GearSlot.RING, GearSet.IMMUNITY, GearRarity.EPIC, 15, 90, StatType.ATK_PCT, 65.0,
                listOf(sub(StatType.HP_PCT, 20.0), sub(StatType.DEF_PCT, 16.0), sub(StatType.CRIT_CHANCE, 13.0), sub(StatType.CRIT_DMG, 18.0)), true, "hero_ncandy"),
            gear(profileId, "g_nc_bts", GearSlot.BOOTS, GearSet.COUNTER, GearRarity.EPIC, 15, 90, StatType.HP_PCT, 65.0,
                listOf(sub(StatType.ATK_PCT, 20.0), sub(StatType.DEF_PCT, 14.0), sub(StatType.CRIT_CHANCE, 15.0), sub(StatType.SPD, 10.0)), true, "hero_ncandy"),

            // --- Zio Speed/Crit Build ---
            gear(profileId, "g_zio_wpn", GearSlot.WEAPON, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.SPD, 17.0), sub(StatType.ATK_PCT, 18.0), sub(StatType.CRIT_DMG, 16.0), sub(StatType.EFF, 14.0)), true, "hero_zio"),
            gear(profileId, "g_zio_hlm", GearSlot.HELMET, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.SPD, 16.0), sub(StatType.CRIT_CHANCE, 10.0), sub(StatType.CRIT_DMG, 18.0), sub(StatType.EFF, 15.0)), true, "hero_zio"),
            gear(profileId, "g_zio_arm", GearSlot.ARMOR, GearSet.CRITICAL, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.SPD, 16.0), sub(StatType.CRIT_CHANCE, 11.0), sub(StatType.CRIT_DMG, 20.0), sub(StatType.EFF, 12.0)), true, "hero_zio"),
            gear(profileId, "g_zio_nck", GearSlot.NECKLACE, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.CRIT_DMG, 70.0,
                listOf(sub(StatType.SPD, 15.0), sub(StatType.ATK_PCT, 16.0), sub(StatType.EFF, 18.0), sub(StatType.CRIT_CHANCE, 9.0)), true, "hero_zio"),
            gear(profileId, "g_zio_rng", GearSlot.RING, GearSet.CRITICAL, GearRarity.EPIC, 15, 90, StatType.EFF, 65.0,
                listOf(sub(StatType.SPD, 16.0), sub(StatType.ATK_PCT, 17.0), sub(StatType.CRIT_DMG, 18.0), sub(StatType.CRIT_CHANCE, 9.0)), true, "hero_zio"),
            gear(profileId, "g_zio_bts", GearSlot.BOOTS, GearSet.SPEED, GearRarity.EPIC, 15, 90, StatType.SPD, 45.0,
                listOf(sub(StatType.ATK_PCT, 20.0), sub(StatType.CRIT_DMG, 20.0), sub(StatType.CRIT_CHANCE, 11.0), sub(StatType.EFF, 12.0)), true, "hero_zio"),

            // --- Destruction / Lifesteal / Tank / Bruiser Spare Inventory ---
            gear(profileId, "g_un_dst_wpn", GearSlot.WEAPON, GearSet.DESTRUCTION, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.ATK_PCT, 22.0), sub(StatType.CRIT_CHANCE, 14.0), sub(StatType.CRIT_DMG, 21.0), sub(StatType.SPD, 12.0)), true, null),
            gear(profileId, "g_un_dst_hlm", GearSlot.HELMET, GearSet.DESTRUCTION, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.DEF_PCT, 21.0), sub(StatType.HP_PCT, 15.0), sub(StatType.CRIT_CHANCE, 12.0), sub(StatType.CRIT_DMG, 19.0)), false, null),
            gear(profileId, "g_un_dst_arm", GearSlot.ARMOR, GearSet.DESTRUCTION, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.DEF_PCT, 22.0), sub(StatType.HP_PCT, 16.0), sub(StatType.CRIT_CHANCE, 13.0), sub(StatType.SPD, 10.0)), false, null),
            gear(profileId, "g_un_dst_nck", GearSlot.NECKLACE, GearSet.DESTRUCTION, GearRarity.EPIC, 15, 90, StatType.CRIT_DMG, 70.0,
                listOf(sub(StatType.ATK_PCT, 24.0), sub(StatType.CRIT_CHANCE, 15.0), sub(StatType.SPD, 11.0), sub(StatType.HP_PCT, 8.0)), false, null),
            gear(profileId, "g_un_dst_rng", GearSlot.RING, GearSet.DESTRUCTION, GearRarity.EPIC, 15, 90, StatType.DEF_PCT, 65.0,
                listOf(sub(StatType.HP_PCT, 18.0), sub(StatType.CRIT_DMG, 21.0), sub(StatType.CRIT_CHANCE, 13.0), sub(StatType.SPD, 11.0)), false, null),
            gear(profileId, "g_un_dst_bts", GearSlot.BOOTS, GearSet.DESTRUCTION, GearRarity.EPIC, 15, 90, StatType.SPD, 45.0,
                listOf(sub(StatType.ATK_PCT, 21.0), sub(StatType.CRIT_DMG, 22.0), sub(StatType.CRIT_CHANCE, 14.0), sub(StatType.HP_PCT, 8.0)), false, null),

            // --- Lifesteal / Tank / Support Spares ---
            gear(profileId, "g_un_lfs_wpn", GearSlot.WEAPON, GearSet.LIFESTEAL, GearRarity.EPIC, 15, 90, StatType.ATK, 525.0,
                listOf(sub(StatType.DEF_PCT, 19.0), sub(StatType.HP_PCT, 17.0), sub(StatType.CRIT_CHANCE, 13.0), sub(StatType.SPD, 11.0)), false, null),
            gear(profileId, "g_un_lfs_hlm", GearSlot.HELMET, GearSet.LIFESTEAL, GearRarity.EPIC, 15, 90, StatType.HP, 2835.0,
                listOf(sub(StatType.DEF_PCT, 20.0), sub(StatType.CRIT_DMG, 19.0), sub(StatType.CRIT_CHANCE, 12.0), sub(StatType.SPD, 9.0)), false, null),
            gear(profileId, "g_un_lfs_arm", GearSlot.ARMOR, GearSet.LIFESTEAL, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.DEF_PCT, 23.0), sub(StatType.HP_PCT, 15.0), sub(StatType.CRIT_DMG, 18.0), sub(StatType.CRIT_CHANCE, 10.0)), false, null),
            gear(profileId, "g_un_lfs_bts", GearSlot.BOOTS, GearSet.LIFESTEAL, GearRarity.EPIC, 15, 90, StatType.SPD, 45.0,
                listOf(sub(StatType.DEF_PCT, 20.0), sub(StatType.HP_PCT, 18.0), sub(StatType.CRIT_DMG, 17.0), sub(StatType.CRIT_CHANCE, 11.0)), false, null),

            // --- High RES / Tank / PvE Spares ---
            gear(profileId, "g_un_res_nck", GearSlot.NECKLACE, GearSet.RESIST, GearRarity.EPIC, 15, 90, StatType.HP_PCT, 65.0,
                listOf(sub(StatType.RES, 24.0), sub(StatType.DEF_PCT, 18.0), sub(StatType.SPD, 13.0), sub(StatType.HP, 260.0)), false, null),
            gear(profileId, "g_un_res_rng", GearSlot.RING, GearSet.RESIST, GearRarity.EPIC, 15, 90, StatType.RES, 65.0,
                listOf(sub(StatType.HP_PCT, 22.0), sub(StatType.DEF_PCT, 16.0), sub(StatType.SPD, 14.0), sub(StatType.EFF, 8.0)), false, null),
            gear(profileId, "g_un_hp_arm", GearSlot.ARMOR, GearSet.HEALTH, GearRarity.EPIC, 15, 90, StatType.DEF, 310.0,
                listOf(sub(StatType.HP_PCT, 24.0), sub(StatType.RES, 20.0), sub(StatType.SPD, 12.0), sub(StatType.DEF_PCT, 12.0)), false, null),
            gear(profileId, "g_un_hp_bts", GearSlot.BOOTS, GearSet.HEALTH, GearRarity.EPIC, 15, 90, StatType.SPD, 45.0,
                listOf(sub(StatType.HP_PCT, 23.0), sub(StatType.DEF_PCT, 16.0), sub(StatType.RES, 18.0), sub(StatType.EFF, 9.0)), false, null),

            // --- Unenhanced (+0 / +6 / +9) High Potential & Trash Candidates for Analyzer! ---
            gear(profileId, "g_pot_spd_arm", GearSlot.ARMOR, GearSet.SPEED, GearRarity.EPIC, 6, 85, StatType.DEF, 148.0,
                listOf(sub(StatType.SPD, 9.0), sub(StatType.CRIT_CHANCE, 8.0), sub(StatType.HP_PCT, 7.0), sub(StatType.CRIT_DMG, 6.0)), false, null),
            gear(profileId, "g_pot_pen_nck", GearSlot.NECKLACE, GearSet.PENETRATION, GearRarity.EPIC, 9, 85, StatType.CRIT_DMG, 45.0,
                listOf(sub(StatType.ATK_PCT, 14.0), sub(StatType.CRIT_CHANCE, 10.0), sub(StatType.SPD, 8.0), sub(StatType.HP_PCT, 6.0)), false, null),
            gear(profileId, "g_trash_1", GearSlot.RING, GearSet.HIT, GearRarity.RARE, 12, 75, StatType.ATK, 290.0,
                listOf(sub(StatType.HP, 190.0), sub(StatType.DEF, 26.0), sub(StatType.RES, 7.0), sub(StatType.EFF, 6.0)), false, null),
            gear(profileId, "g_trash_2", GearSlot.NECKLACE, GearSet.HEALTH, GearRarity.RARE, 12, 70, StatType.DEF, 185.0,
                listOf(sub(StatType.ATK, 34.0), sub(StatType.EFF, 8.0), sub(StatType.CRIT_CHANCE, 4.0), sub(StatType.HP, 145.0)), false, null),
            gear(profileId, "g_trash_3", GearSlot.BOOTS, GearSet.UNITY, GearRarity.HEROIC, 15, 85, StatType.ATK, 500.0,
                listOf(sub(StatType.DEF, 35.0), sub(StatType.HP, 210.0), sub(StatType.EFF, 9.0), sub(StatType.RES, 8.0)), false, null)
        )

        return rawPieces.map { g ->
            val report = EpicSevenRules.analyzeEquipment(g, E7Catalog.heroes)
            GearPieceEntity(
                id = g.id,
                profileId = g.profileId,
                slot = g.slot.name,
                gearSet = g.set.name,
                rarity = g.rarity.name,
                enhanceLevel = g.enhanceLevel,
                itemLevel = g.itemLevel,
                mainStatType = g.mainStatType.name,
                mainStatValue = g.mainStatValue,
                substatsJson = FribbelsJsonSerializer.encodeSubstats(g.substats),
                locked = g.locked,
                equippedHeroId = g.equippedHeroId
            )
        }
    }

    fun createStarterBuilds(profileId: String = DEFAULT_PROFILE_ID): List<SavedBuildEntity> {
        val gearMap = createStarterGear(profileId).map {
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

        val ranHero = E7Catalog.heroById("hero_ran")!!
        val ranGear = gearMap.filter { it.equippedHeroId == "hero_ran" }
        val ranArt = E7Catalog.artifactById("art_rhianna_luciella")
        val ranStats = EpicSevenRules.calculateHeroStats(ranHero, ranGear, ranArt, 24)

        val araviHero = E7Catalog.heroById("hero_aravi")!!
        val araviGear = gearMap.filter { it.equippedHeroId == "hero_aravi" }
        val araviArt = E7Catalog.artifactById("art_proof_of_valor")
        val araviStats = EpicSevenRules.calculateHeroStats(araviHero, araviGear, araviArt, 24)

        return listOf(
            SavedBuildEntity(
                id = "build_ran_current",
                profileId = profileId,
                name = "Ran RTA Speed Opener",
                heroCatalogId = "hero_ran",
                weaponId = ranGear.find { it.slot == GearSlot.WEAPON }?.id,
                helmetId = ranGear.find { it.slot == GearSlot.HELMET }?.id,
                armorId = ranGear.find { it.slot == GearSlot.ARMOR }?.id,
                necklaceId = ranGear.find { it.slot == GearSlot.NECKLACE }?.id,
                ringId = ranGear.find { it.slot == GearSlot.RING }?.id,
                bootsId = ranGear.find { it.slot == GearSlot.BOOTS }?.id,
                artifactId = "art_rhianna_luciella",
                artifactLevel = 24,
                objective = BuildObjective.RTA.name,
                statsJson = FribbelsJsonSerializer.encodeStats(ranStats),
                buildScore = ranStats.totalGearScore,
                notes = "Baseline cleave opener setup ready to optimize for 300+ SPD.",
                createdAt = System.currentTimeMillis() - 3_600_000L
            ),
            SavedBuildEntity(
                id = "build_aravi_counter",
                profileId = profileId,
                name = "A.Ravi Counter/Pen Anchor",
                heroCatalogId = "hero_aravi",
                weaponId = araviGear.find { it.slot == GearSlot.WEAPON }?.id,
                helmetId = araviGear.find { it.slot == GearSlot.HELMET }?.id,
                armorId = araviGear.find { it.slot == GearSlot.ARMOR }?.id,
                necklaceId = araviGear.find { it.slot == GearSlot.NECKLACE }?.id,
                ringId = araviGear.find { it.slot == GearSlot.RING }?.id,
                bootsId = araviGear.find { it.slot == GearSlot.BOOTS }?.id,
                artifactId = "art_proof_of_valor",
                artifactLevel = 24,
                objective = BuildObjective.RTA.name,
                statsJson = FribbelsJsonSerializer.encodeStats(araviStats),
                buildScore = araviStats.totalGearScore,
                notes = "24k+ HP bruiser core with Penetration set.",
                createdAt = System.currentTimeMillis() - 7_200_000L
            )
        )
    }

    private fun sub(type: StatType, value: Double) = SubstatEntry(type, value)

    private fun gear(
        profileId: String,
        id: String,
        slot: GearSlot,
        set: GearSet,
        rarity: GearRarity,
        enhance: Int,
        ilvl: Int,
        mainType: StatType,
        mainVal: Double,
        subs: List<SubstatEntry>,
        locked: Boolean,
        equippedHeroId: String?
    ): GearPiece = GearPiece(
        id = id,
        profileId = profileId,
        slot = slot,
        set = set,
        rarity = rarity,
        enhanceLevel = enhance,
        itemLevel = ilvl,
        mainStatType = mainType,
        mainStatValue = mainVal,
        substats = subs,
        locked = locked,
        equippedHeroId = equippedHeroId
    )
}
