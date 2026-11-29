package com.example.data.catalog

import com.example.core.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

object E7Catalog {

    val artifacts: List<ArtifactEntry> = listOf(
        ArtifactEntry("art_guiding_light", "Guiding Light", HeroClass.RANGER, 5, 21, 273, 32, 416, "Stealth at start & +{val}% Crit Chance", 12.0, 24.0, "%", listOf("hero_ran", "hero_landy", "hero_flidica"), listOf(BuildObjective.RTA, BuildObjective.ARENA)),
        ArtifactEntry("art_rhianna_luciella", "Rhianna & Luciella", HeroClass.THIEF, 5, 21, 273, 32, 416, "{val}% chance to grant Extra Turn", 10.0, 20.0, "%", listOf("hero_ran", "hero_peira", "hero_celine"), listOf(BuildObjective.RTA, BuildObjective.GUILD_WAR)),
        ArtifactEntry("art_alexas_basket", "Alexa's Basket", HeroClass.THIEF, 5, 21, 273, 32, 416, "{val}% chance for Greater Attack & Crit buff", 20.0, 40.0, "%", listOf("hero_arby", "hero_ran"), listOf(BuildObjective.ARENA, BuildObjective.RTA)),
        ArtifactEntry("art_goblet_of_oath", "Goblet of Oath", HeroClass.THIEF, 5, 21, 273, 32, 416, "+{val}% Effectiveness & stealth mitigation", 15.0, 30.0, "%", listOf("hero_peira", "hero_ran"), listOf(BuildObjective.RTA, BuildObjective.PVP_OFFENSE)),
        ArtifactEntry("art_draco_plate", "Draco Plate", HeroClass.WARRIOR, 5, 15, 195, 60, 780, "+{val}% Crit DMG & crit damage reduction", 15.0, 30.0, "%", listOf("hero_aravi", "hero_lhc", "hero_choux"), listOf(BuildObjective.RTA, BuildObjective.GUILD_WAR)),
        ArtifactEntry("art_sigurd_scythe", "Sigurd Scythe", HeroClass.WARRIOR, 5, 21, 273, 32, 416, "Below 50% HP: +25% ATK & {val}% Lifesteal", 25.0, 50.0, "%", listOf("hero_aravi", "hero_maken", "hero_rem"), listOf(BuildObjective.RTA, BuildObjective.ARENA)),
        ArtifactEntry("art_elbris", "Elbris Ritual Sword", HeroClass.KNIGHT, 5, 15, 195, 60, 780, "{val}% chance to counter when ally is attacked", 10.0, 20.0, "%", listOf("hero_belian", "hero_ayufine", "hero_ncandy"), listOf(BuildObjective.RTA, BuildObjective.PVP_DEFENSE)),
        ArtifactEntry("art_aurius", "Aurius", HeroClass.KNIGHT, 4, 12, 156, 48, 624, "+10% team DEF & {val}% damage transfer", 10.0, 20.0, "%", listOf("hero_krau", "hero_atwin"), listOf(BuildObjective.RTA, BuildObjective.GUILD_WAR)),
        ArtifactEntry("art_holy_sacrifice", "Holy Sacrifice", HeroClass.KNIGHT, 5, 15, 195, 60, 780, "{val}% chance to Revive with 25% HP & barrier", 50.0, 100.0, "%", listOf("hero_krau", "hero_ayufine"), listOf(BuildObjective.RTA, BuildObjective.PVP_DEFENSE)),
        ArtifactEntry("art_rocket_punch", "Rocket Punch Gauntlet", HeroClass.KNIGHT, 5, 15, 195, 60, 780, "+{val}% DEF & extra DEF-scaling splash damage", 15.0, 30.0, "%", listOf("hero_karina", "hero_ayufine"), listOf(BuildObjective.RTA, BuildObjective.GUILD_WAR)),
        ArtifactEntry("art_tagahels", "Tagahel's Ancient Book", HeroClass.MAGE, 4, 15, 195, 36, 468, "Gain {val} Souls at start of battle", 10.0, 20.0, " Souls", listOf("hero_stene", "hero_zio", "hero_clilias"), listOf(BuildObjective.RTA, BuildObjective.ARENA)),
        ArtifactEntry("art_abyssal_crown", "Abyssal Crown", HeroClass.MAGE, 5, 21, 273, 32, 416, "{val}% chance to Stun on attack", 12.0, 24.0, "%", listOf("hero_stene", "hero_zio"), listOf(BuildObjective.RTA, BuildObjective.ABYSS)),
        ArtifactEntry("art_reingar_drink", "Reingar's Special Drink", HeroClass.RANGER, 5, 21, 273, 32, 416, "{val}% chance AoE extra damage (ATK scaling)", 50.0, 100.0, "%", listOf("hero_ssb", "hero_brw"), listOf(BuildObjective.ARENA, BuildObjective.HUNT)),
        ArtifactEntry("art_misfit_glutton", "Merciless Glutton", HeroClass.WARRIOR, 5, 21, 273, 32, 416, "+{val}% Single-Target Damage & team CR push on kill", 8.0, 16.0, "%", listOf("hero_straze", "hero_choux"), listOf(BuildObjective.HUNT, BuildObjective.PVP_OFFENSE)),
        ArtifactEntry("art_portrait", "Portrait of the Saviors", null, 4, 15, 195, 36, 468, "+{val}% damage when target HP > 50%", 10.0, 20.0, "%", listOf("hero_straze", "hero_arby", "hero_landy"), listOf(BuildObjective.ARENA, BuildObjective.HUNT)),
        ArtifactEntry("art_proof_of_valor", "Proof of Valor", null, 5, 9, 117, 75, 975, "Reduce damage taken by {val}% (decays per hit)", 15.0, 30.0, "%", listOf("hero_aravi", "hero_lhc", "hero_brieg"), listOf(BuildObjective.RTA, BuildObjective.GUILD_WAR)),
        ArtifactEntry("art_daydream_joker", "Daydream Joker", null, 3, 12, 156, 20, 260, "Deals +{val}% of target Max HP as extra damage", 1.5, 3.0, "%", listOf("hero_sigret", "hero_muwi", "hero_furious"), listOf(BuildObjective.HUNT, BuildObjective.ABYSS)),
        ArtifactEntry("art_magarahas", "Magaraha's Tome", HeroClass.SOUL_WEAVER, 4, 9, 117, 60, 780, "+{val}% Combat Readiness after non-attack skill", 15.0, 30.0, "%", listOf("hero_tamarinne", "hero_ddr"), listOf(BuildObjective.PVE_GENERAL, BuildObjective.RTA)),
        ArtifactEntry("art_sole_consolation", "Sole Consolation", HeroClass.SOUL_WEAVER, 5, 9, 117, 75, 975, "+{val}% CR push & heal when enemy uses non-attack", 10.0, 20.0, "%", listOf("hero_ddr", "hero_angelica"), listOf(BuildObjective.RTA, BuildObjective.PVP_DEFENSE)),
        ArtifactEntry("art_rod_of_amaryllis", "Rod of Amaryllis", HeroClass.SOUL_WEAVER, 5, 9, 117, 75, 975, "Heal lowest HP ally by {val}% on non-attack skill", 12.0, 24.0, "%", listOf("hero_tamarinne", "hero_angelica"), listOf(BuildObjective.RAID, BuildObjective.EXPEDITION)),
        ArtifactEntry("art_border_coin", "Border Coin", HeroClass.WARRIOR, 5, 21, 273, 32, 416, "+{val}% ATK & SPD per non-attack skill (stacks 3x)", 7.5, 15.0, "%", listOf("hero_clilias", "hero_lhc"), listOf(BuildObjective.RTA, BuildObjective.PVE_GENERAL)),
        ArtifactEntry("art_mldb", "Moonlight Dreamblade", HeroClass.THIEF, 4, 15, 195, 36, 468, "+{val}% Evasion & ATK buff on evade", 10.0, 20.0, "%", listOf("hero_violet", "hero_arby"), listOf(BuildObjective.RTA, BuildObjective.GUILD_WAR)),
        ArtifactEntry("art_secret_art", "Secret Art - Storm Sword", HeroClass.THIEF, 5, 21, 273, 32, 416, "+{val}% CR & ATK buff when enemy uses non-attack", 12.0, 24.0, "%", listOf("hero_celine"), listOf(BuildObjective.RTA, BuildObjective.ARENA)),
        ArtifactEntry("art_song_of_stars", "Song of Stars", HeroClass.RANGER, 5, 21, 273, 32, 416, "{val}% chance to inflict Target on Single Attack", 50.0, 100.0, "%", listOf("hero_furious", "hero_brw"), listOf(BuildObjective.HUNT, BuildObjective.EXPEDITION))
    )

    val curatedHeroes: List<HeroCatalogEntry> = listOf(
        HeroCatalogEntry(
            id = "hero_ran",
            name = "Ran",
            element = Element.ICE,
            heroClass = HeroClass.THIEF,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1228, hp = 5340, def = 522, spd = 129, critChance = 23.0, critDmg = 150.0, eff = 12.0, res = 0.0),
            passiveSummary = "Soulburn S3 ignores Effect Resistance and strips 2 buffs while inflicting Defense Break & Stigma.",
            skills = listOf(
                HeroSkill("S1", "Sword Tempest", 0, false, "1.0x ATK, 1.0x SPD scaling", null, "Attacks with sword energy; boosts CR by 15% on crit."),
                HeroSkill("S2", "Mental Focus", 4, false, "Non-attack buff", null, "Grants Team Immunity (2T) + Attack Buff (2T) and gains Extra Turn."),
                HeroSkill("S3", "Instantaneous Slash", 5, false, "0.9x ATK + SPD mult", "10 Souls: Ignore Effect Resistance", "AoE strip 2 buffs, inflicts Defense Break & Stigma for 2 turns.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.CRITICAL), listOf(GearSet.SPEED, GearSet.HIT)),
            recommendedArtifactIds = listOf("art_rhianna_luciella", "art_alexas_basket", "art_goblet_of_oath"),
            popularBuildNames = listOf("300+ SPD Cleave Opener", "High-EFF Control Cleaver"),
            pvpRole = "Supreme Speed Opener & Cleave Enabler",
            pveRole = "Fast Def Breaker / Azimanak Wave Clear",
            primaryScalingStats = listOf(StatType.SPD, StatType.ATK_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.EFF),
            archetypeTitle = "Fastest Opener"
        ),
        HeroCatalogEntry(
            id = "hero_clilias",
            name = "Conqueror Lilias",
            element = Element.LIGHT,
            heroClass = HeroClass.WARRIOR,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 966, hp = 6563, def = 655, spd = 121, critChance = 15.0, critDmg = 150.0, eff = 18.0, res = 0.0),
            passiveSummary = "Grants Vigor (undispellable +30% ATK/DEF) to all allies and reduces enemy buffs by 1 turn.",
            skills = listOf(
                HeroSkill("S1", "Strike of Conquest", 0, false, "1.0x ATK", null, "Attacks enemy and triggers guaranteed Dual Attack from random ally."),
                HeroSkill("S2", "Iron Will", 3, false, "Non-damage control", null, "Redirects Provoke for 2 turns, pushes CR back by 25%, grants Barrier."),
                HeroSkill("S3", "Invasion Command", 5, false, "Non-attack buff/debuff", "10 Souls: -2T Cooldown", "Strips 1 turn of buffs, inflicts ATK Down, grants team Vigor & Extra Turn.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.IMMUNITY), listOf(GearSet.SPEED, GearSet.HEALTH)),
            recommendedArtifactIds = listOf("art_border_coin", "art_proof_of_valor"),
            popularBuildNames = listOf("300 SPD Tanky Opener", "High EFF Control Bruiser"),
            pvpRole = "Tempo Opener & Vigor Support",
            pveRole = "Hall of Trials / Raid Dual-Attack Enabler",
            primaryScalingStats = listOf(StatType.SPD, StatType.HP_PCT, StatType.DEF_PCT, StatType.EFF),
            archetypeTitle = "Tempo Opener"
        ),
        HeroCatalogEntry(
            id = "hero_peira",
            name = "Peira",
            element = Element.ICE,
            heroClass = HeroClass.THIEF,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1039, hp = 5466, def = 562, spd = 128, critChance = 23.0, critDmg = 150.0, eff = 24.0, res = 0.0),
            passiveSummary = "Escort shares 30% damage taken by allies while Peira hides in Stealth with high Speed.",
            skills = listOf(
                HeroSkill("S1", "Frost Fang", 0, false, "1.0x ATK", null, "Attacks enemy with 50% chance to Stun for 1 turn."),
                HeroSkill("S2", "Goblin's Strike", 4, false, "0.75x ATK AoE", "10 Souls: Ignore ER", "AoE strip 1 buff, inflicts Unbuffable & Restrict, grants Extra Turn."),
                HeroSkill("S3", "Absolute Authority", 5, false, "Non-attack mitigation", null, "Grants Escort + Stealth to self and Attack Buff + Barrier to team.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.HIT), listOf(GearSet.SPEED, GearSet.HEALTH)),
            recommendedArtifactIds = listOf("art_goblet_of_oath", "art_rhianna_luciella"),
            popularBuildNames = listOf("305 SPD Escort Opener", "High EFF Anti-Cleave"),
            pvpRole = "Mitigation Speed Opener",
            pveRole = "Niche Buff Stripper",
            primaryScalingStats = listOf(StatType.SPD, StatType.HP_PCT, StatType.DEF_PCT, StatType.EFF),
            archetypeTitle = "Escort Opener"
        ),
        HeroCatalogEntry(
            id = "hero_zio",
            name = "Zio",
            element = Element.DARK,
            heroClass = HeroClass.MAGE,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1238, hp = 5138, def = 652, spd = 106, critChance = 15.0, critDmg = 150.0, eff = 30.0, res = 0.0),
            passiveSummary = "Always starts combat with +20% Combat Readiness (Guarantees Turn 1 vs 310+ SPD openers at ~255 SPD!).",
            skills = listOf(
                HeroSkill("S1", "Tyrant's Grasp", 0, false, "1.0x ATK (Deity bonus)", null, "Bonus damage & CR push when Deity buff is active."),
                HeroSkill("S2", "False Ruler", 0, true, "Passive: +20% Start CR", null, "Starts battle with +20% CR and gains 50% crit/dmg mitigation under Deity."),
                HeroSkill("S3", "Command of the Conqueror", 4, false, "1.5x ATK + ER ignore SB", "20 Souls: Extra Turn", "Strips all buffs, Silences, pushes CR back 30%, grants Deity buff.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.CRITICAL), listOf(GearSet.SPEED, GearSet.TORRENT)),
            recommendedArtifactIds = listOf("art_tagahels", "art_abyssal_crown"),
            popularBuildNames = listOf("260 SPD Anti-Cleave DPS", "265 SPD Hybrid Book Holder"),
            pvpRole = "Guaranteed Turn-1 Anti-Opener",
            pveRole = "Niche Single-Target Strip",
            primaryScalingStats = listOf(StatType.SPD, StatType.ATK_PCT, StatType.CRIT_DMG, StatType.EFF),
            archetypeTitle = "Turn-1 Anchor"
        ),
        HeroCatalogEntry(
            id = "hero_aravi",
            name = "Apocalypse Ravi",
            element = Element.DARK,
            heroClass = HeroClass.WARRIOR,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 975, hp = 7054, def = 652, spd = 100, critChance = 23.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Gains 30% Crit Chance passively & heals 6% Max HP + 15% CR whenever attacked (using Fighting Spirit).",
            skills = listOf(
                HeroSkill("S1", "Darkness Sever", 0, false, "1.0x ATK + 12% Max HP", "10 Souls: +50% DMG", "Deals HP-scaling damage and inflicts Injury up to 20%."),
                HeroSkill("S2", "War God's Might", 0, true, "Passive: +30% Crit Chance", null, "Permanently +30% Crit Chance; heals & boosts CR when hit."),
                HeroSkill("S3", "Deliverance", 5, false, "1.3x ATK + 20% Max HP", null, "Massive HP-scaling nuke; revives random fallen ally with Skill Nullifier on kill.")
            ),
            recommendedSets = listOf(listOf(GearSet.COUNTER, GearSet.PENETRATION), listOf(GearSet.DESTRUCTION, GearSet.PENETRATION)),
            recommendedArtifactIds = listOf("art_proof_of_valor", "art_draco_plate", "art_sigurd_scythe"),
            popularBuildNames = listOf("Counter/Pen 24k HP Bruiser", "Destruction/Pen Nuke Anchor"),
            pvpRole = "Self-Sustaining Bruiser & Revive Anchor",
            pveRole = "Solo Abyss / Raid Bruiser",
            primaryScalingStats = listOf(StatType.HP_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.DEF_PCT, StatType.SPD),
            archetypeTitle = "HP Bruiser"
        ),
        HeroCatalogEntry(
            id = "hero_lhc",
            name = "Lionheart Cermia",
            element = Element.LIGHT,
            heroClass = HeroClass.WARRIOR,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 957, hp = 6405, def = 711, spd = 106, critChance = 27.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Activates Full-Cleanse + Defense Buff + 25% CR + S3 reset whenever enemy triggers Counter/Extra/Dual attack.",
            skills = listOf(
                HeroSkill("S1", "Fierce Strike", 0, false, "0.6x ATK + 1.0x DEF", null, "Scales heavily with Defense; heals self based on damage."),
                HeroSkill("S2", "I'll Take You All On!", 0, true, "Passive: Anti-Counter", null, "On enemy Extra/Counter/Dual attack: self-cleanse, DEF buff, Reset S3."),
                HeroSkill("S3", "Roar of the Lion", 3, false, "0.3x ATK + 1.45x DEF AoE", null, "AoE Defense-scaling nuke that penetrates 50% Defense & heals self.")
            ),
            recommendedSets = listOf(listOf(GearSet.DESTRUCTION, GearSet.IMMUNITY), listOf(GearSet.LIFESTEAL, GearSet.CRITICAL)),
            recommendedArtifactIds = listOf("art_draco_plate", "art_proof_of_valor", "art_border_coin"),
            popularBuildNames = listOf("Destruction 2.2k DEF Nuke", "Lifesteal Anti-Counter Carry"),
            pvpRole = "Premier Anti-Counter / Anti-Dual Attack Carry",
            pveRole = "Azimanak / Caides / Raid AoE",
            primaryScalingStats = listOf(StatType.DEF_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.HP_PCT, StatType.SPD),
            archetypeTitle = "DEF Scaling Carry"
        ),
        HeroCatalogEntry(
            id = "hero_ncandy",
            name = "Navy Captain Landy",
            element = Element.LIGHT,
            heroClass = HeroClass.KNIGHT,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1029, hp = 6751, def = 648, spd = 100, critChance = 15.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Grants team Anti-Crit buff, immune to Stun/Sleep, ramps Attack up to +50%, and fires Salvo AoE extra attack.",
            skills = listOf(
                HeroSkill("S1", "Fire!", 0, false, "0.85x ATK (+ Salvo 0.6x AoE)", null, "40% chance (double when buffed) to trigger AoE Salvo & heal."),
                HeroSkill("S2", "Ruler of the Sea", 0, true, "Passive: Anti-Crit & Ramp", null, "Team +50% Crit Resistance; immune to Stun/Sleep; +10% ATK per attack."),
                HeroSkill("S3", "All Ships, Fire!", 5, false, "1.35x ATK AoE (60% Pen)", null, "At 100 Spirit: massive AoE nuke penetrating 60% DEF + Stun.")
            ),
            recommendedSets = listOf(listOf(GearSet.COUNTER, GearSet.IMMUNITY), listOf(GearSet.SPEED, GearSet.CRITICAL)),
            recommendedArtifactIds = listOf("art_elbris", "art_holy_sacrifice"),
            popularBuildNames = listOf("Counter/Immunity Elbris Anchor", "Destruction High-Bulk Carry"),
            pvpRole = "Dominant Bruiser Anchor & Anti-Crit Wall",
            pveRole = "Sustained AoE Cleave / Abyss",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG),
            archetypeTitle = "Counter Bruiser"
        ),
        HeroCatalogEntry(
            id = "hero_ayufine",
            name = "Abyssal Yufine",
            element = Element.DARK,
            heroClass = HeroClass.KNIGHT,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1008, hp = 6814, def = 676, spd = 104, critChance = 15.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Halves enemy Combat Readiness gains, builds Fighting Spirit to unleash Trauma (70% DEF Pen AoE + 100% Speed/ATK surge).",
            skills = listOf(
                HeroSkill("S1", "Dragon's Fang", 0, false, "0.6x ATK + 0.8x DEF", null, "Attacks & strips 1 buff; hits all enemies when Trauma is active."),
                HeroSkill("S2", "Corrupted Blood", 0, true, "Passive: -50% Enemy CR", null, "Halves all enemy CR pushes and gains Spirit when hit."),
                HeroSkill("S3", "Release", 4, false, "0.6x ATK + 1.15x DEF AoE", null, "Strips buffs, pushes enemies back 50%, activates Trauma (70% DEF -> ATK/SPD).")
            ),
            recommendedSets = listOf(listOf(GearSet.LIFESTEAL, GearSet.CRITICAL), listOf(GearSet.COUNTER, GearSet.IMMUNITY)),
            recommendedArtifactIds = listOf("art_elbris", "art_holy_sacrifice", "art_rocket_punch"),
            popularBuildNames = listOf("2.0k DEF Lifesteal Elbris", "Holy Sac Anti-Cleave Tank"),
            pvpRole = "Anti-CR Anchor & Late-Game Sweeper",
            pveRole = "Bruiser Tank",
            primaryScalingStats = listOf(StatType.DEF_PCT, StatType.HP_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.SPD),
            archetypeTitle = "Trauma Knight"
        ),
        HeroCatalogEntry(
            id = "hero_stene",
            name = "Specter Tenebria",
            element = Element.DARK,
            heroClass = HeroClass.MAGE,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1197, hp = 4370, def = 683, spd = 106, critChance = 23.0, critDmg = 150.0, eff = 12.0, res = 0.0),
            passiveSummary = "Cannot be targeted by single-target attacks while an ally lives; ramps ATK & DEF up to +50% on deaths.",
            skills = listOf(
                HeroSkill("S1", "Poison Blast", 0, false, "1.2x ATK (hits 2 targets)", "20 Souls: Extra Turn", "Cannot trigger counterattacks; hits 2 targets when S3 is on cooldown."),
                HeroSkill("S2", "Illusion", 0, true, "Passive: Untargetable", null, "Permanent Stealth-like untargetability + stacking ATK/DEF."),
                HeroSkill("S3", "Endless Nightmare", 4, false, "1.8x ATK (+20%/debuff)", null, "Massive single-target nuke + Stun; pushes enemy CR back on kill.")
            ),
            recommendedSets = listOf(listOf(GearSet.DESTRUCTION, GearSet.PENETRATION), listOf(GearSet.LIFESTEAL, GearSet.CRITICAL)),
            recommendedArtifactIds = listOf("art_tagahels", "art_abyssal_crown"),
            popularBuildNames = listOf("Speed/Pen Soulburn DPS", "Lifesteal Anti-AoE Carry"),
            pvpRole = "Untargetable Hyper-Carry & Book Holder",
            pveRole = "Abyss / Nightmare Raid Queen",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD, StatType.DEF_PCT),
            archetypeTitle = "Stealth Mage"
        ),
        HeroCatalogEntry(
            id = "hero_arby",
            name = "Arbiter Vildred",
            element = Element.DARK,
            heroClass = HeroClass.THIEF,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1283, hp = 5138, def = 522, spd = 115, critChance = 23.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Revives once with 70% HP, 100% CR, Attack Buff, and fully resets S3 cooldown upon lethal hit.",
            skills = listOf(
                HeroSkill("S1", "Sweep", 0, false, "0.975x ATK (2 targets)", null, "Hits 2 targets and reduces their Combat Readiness by 15%."),
                HeroSkill("S2", "Dark Contract", 0, true, "Passive: Revive 100% CR", null, "Revives upon death with 100% CR & Attack Buff, resetting S3."),
                HeroSkill("S3", "Dark Blade", 5, false, "1.04x ATK AoE (1.23x full focus)", "20 Souls: +0.25x Mult", "AoE cleave inflicting Decrease Hit Chance for 2 turns.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.CRITICAL), listOf(GearSet.DESTRUCTION, GearSet.TORRENT)),
            recommendedArtifactIds = listOf("art_alexas_basket", "art_mldb", "art_portrait"),
            popularBuildNames = listOf("240 SPD Basket Cleaver", "Slow Counter/Degen MLDB"),
            pvpRole = "Revive Anti-Cleave & Fast Farmer",
            pveRole = "Story / Side Story / Azimanak Farmer",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD),
            archetypeTitle = "Revive Cleaver"
        ),
        HeroCatalogEntry(
            id = "hero_straze",
            name = "Straze",
            element = Element.DARK,
            heroClass = HeroClass.WARRIOR,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1252, hp = 5784, def = 553, spd = 109, critChance = 23.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "S3 penetrates up to 100% Defense on the highest-HP enemy based on Attack difference!",
            skills = listOf(
                HeroSkill("S1", "Star Extinction", 0, false, "1.0x ATK", null, "Attacks & boosts own Combat Readiness by 20%."),
                HeroSkill("S2", "Destroyer's Gaze", 3, false, "1.1x ATK AoE (50% Pen)", null, "AoE attack stripping 2 buffs and inflicting Unbuffable when ATK > target."),
                HeroSkill("S3", "Starlit Sever", 5, false, "1.4x ATK AoE (100% Pen max HP)", "10 Souls: +0.3x DMG", "Deletes highest-HP tank with up to 100% DEF penetration & grants Invincible.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.TORRENT), listOf(GearSet.RAGE, GearSet.TORRENT)),
            recommendedArtifactIds = listOf("art_misfit_glutton", "art_portrait", "art_daydream_joker"),
            popularBuildNames = listOf("240 SPD PvP Tank Buster", "Rage/Torrent Hunt One-Shot"),
            pvpRole = "Universal Tank Buster & Cleaver",
            pveRole = "All Hunt 13 One-Shot King",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD),
            archetypeTitle = "Tank Buster"
        ),
        HeroCatalogEntry(
            id = "hero_belian",
            name = "Belian",
            element = Element.LIGHT,
            heroClass = HeroClass.KNIGHT,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 821, hp = 6751, def = 711, spd = 105, critChance = 15.0, critDmg = 150.0, eff = 12.0, res = 0.0),
            passiveSummary = "Completely blocks enemies from gaining or using Souls (shutting down Tagahel's Book cleaves!).",
            skills = listOf(
                HeroSkill("S1", "Light of Destruction", 0, false, "0.6x ATK + 12% Max HP AoE", null, "AoE basic attack with chance for extra AoE Incursion (strips 1 buff)."),
                HeroSkill("S2", "Shackles of Suppression", 0, true, "Passive: No Enemy Souls", null, "Prevents enemy Soul acquisition; grants random buff each turn."),
                HeroSkill("S3", "Devastation", 5, false, "0.5x ATK + 15% Max HP AoE", null, "AoE Provoke + CR pushback & gains Defense Buff.")
            ),
            recommendedSets = listOf(listOf(GearSet.INJURY, GearSet.IMMUNITY), listOf(GearSet.COUNTER, GearSet.HEALTH)),
            recommendedArtifactIds = listOf("art_elbris", "art_holy_sacrifice"),
            popularBuildNames = listOf("Injury/Immunity 25k HP", "Counter/Elbris Disruptor"),
            pvpRole = "Anti-Soulburn Control Knight",
            pveRole = "Arena Defense / AoE Injury",
            primaryScalingStats = listOf(StatType.HP_PCT, StatType.DEF_PCT, StatType.SPD, StatType.EFF, StatType.CRIT_CHANCE),
            archetypeTitle = "Soul Denier"
        ),
        HeroCatalogEntry(
            id = "hero_ddr",
            name = "Death Dealer Ray",
            element = Element.DARK,
            heroClass = HeroClass.SOUL_WEAVER,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 995, hp = 5624, def = 641, spd = 113, critChance = 15.0, critDmg = 150.0, eff = 18.0, res = 0.0),
            passiveSummary = "Applies Venom (max-HP detonate + Injury!) through team attacks via Pestilence buff.",
            skills = listOf(
                HeroSkill("S1", "Sedative", 0, false, "1.0x ATK", null, "Attacks & puts target to Sleep (50% chance) while pushing highest ATK ally."),
                HeroSkill("S2", "Spreading Plague", 4, false, "Non-attack team buff", null, "Grants Pestilence to team & 2-turn Sleep immunity."),
                HeroSkill("S3", "Silent Nightmare", 5, false, "AoE Sleep + Venom", "10 Souls: Ignore ER", "Strips buffs, AoE Sleep & Venom, detonates Venom on targets.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.RESIST), listOf(GearSet.SPEED, GearSet.HIT)),
            recommendedArtifactIds = listOf("art_sole_consolation", "art_magarahas"),
            popularBuildNames = listOf("250 SPD 130+ EFF Control", "235 SPD High-RES Bulk"),
            pvpRole = "Anti-Tank Venom & Sleep Disruptor",
            pveRole = "Abyss / Venom Boss Shredder",
            primaryScalingStats = listOf(StatType.SPD, StatType.HP_PCT, StatType.DEF_PCT, StatType.EFF, StatType.RES),
            archetypeTitle = "Venom Weaver"
        ),
        HeroCatalogEntry(
            id = "hero_brw",
            name = "Briar Witch Iseria",
            element = Element.DARK,
            heroClass = HeroClass.RANGER,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1182, hp = 5138, def = 585, spd = 114, critChance = 23.0, critDmg = 150.0, eff = 18.0, res = 0.0),
            passiveSummary = "Blocks ALL enemy Revives while alive, grants +50% Hit Chance, and survives lethal damage with Immortality.",
            skills = listOf(
                HeroSkill("S1", "Thorn Whip", 0, false, "1.0x ATK (+extra fixed DMG)", null, "Inflicts Defense Break for 1 turn + fixed extra damage."),
                HeroSkill("S2", "Witch's Curse", 0, true, "Passive: Anti-Revive + Hit%", null, "Prevents revives on field; +50% Hit Chance; Immortality on fatal hit."),
                HeroSkill("S3", "Cursed Thorns", 5, false, "0.95x ATK AoE", "10 Souls: Ignore ER", "AoE full strip + Defense Break + Unbuffable.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.CRITICAL), listOf(GearSet.SPEED, GearSet.HIT)),
            recommendedArtifactIds = listOf("art_guiding_light", "art_song_of_stars"),
            popularBuildNames = listOf("260 SPD DPS/Strip Hybrid", "Fast High-EFF Anti-Evasion"),
            pvpRole = "Anti-Revive & Anti-Evasion Stripper",
            pveRole = "Azimanak / Caides Stripper",
            primaryScalingStats = listOf(StatType.SPD, StatType.ATK_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.EFF),
            archetypeTitle = "Anti-Revive Ranger"
        ),
        HeroCatalogEntry(
            id = "hero_choux",
            name = "Urban Shadow Choux",
            element = Element.DARK,
            heroClass = HeroClass.WARRIOR,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 957, hp = 6814, def = 634, spd = 117, critChance = 15.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Inflicts massive Injury every turn and deals fixed AoE damage scaling off target Injury.",
            skills = listOf(
                HeroSkill("S1", "Battering Blow", 0, false, "0.65x ATK + 10% Max HP", null, "HP-scaling hit that boosts Choux's Speed & deals Injury."),
                HeroSkill("S2", "Rat Gang Leader", 3, false, "AoE Injury + Fixed DMG", null, "Triggers automatically on Focus: AoE Injury + fixed damage to team."),
                HeroSkill("S3", "Take This!", 4, false, "0.9x ATK + 18% Max HP", null, "Massive HP nuke inflicting 25% Injury + grants Barrier & Speed buff.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.HEALTH), listOf(GearSet.INJURY, GearSet.PENETRATION)),
            recommendedArtifactIds = listOf("art_proof_of_valor", "art_draco_plate", "art_sigurd_scythe"),
            popularBuildNames = listOf("250 SPD 24k HP Injury", "High-Bulk Bruiser"),
            pvpRole = "Fast HP-Scaling Injury Bruiser",
            pveRole = "Niche HP Bruiser",
            primaryScalingStats = listOf(StatType.HP_PCT, StatType.SPD, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.DEF_PCT),
            archetypeTitle = "Injury Bruiser"
        ),
        HeroCatalogEntry(
            id = "hero_celine",
            name = "Celine",
            element = Element.EARTH,
            heroClass = HeroClass.THIEF,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1228, hp = 5340, def = 473, spd = 113, critChance = 27.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "Automatically uses Blink to snipe highest-ATK enemy whenever ANY enemy casts a non-attack skill!",
            skills = listOf(
                HeroSkill("S1", "Lightning Slash", 0, false, "1.0x ATK (+Crit DMG boost)", null, "Increases damage if target is buffed."),
                HeroSkill("S2", "Intuition", 2, true, "Passive: Punish Non-Attack", null, "Triggers Blink on highest-ATK enemy + Stealth when enemy uses non-attack."),
                HeroSkill("S3", "Thunderclap", 4, false, "1.8x ATK (Stealth + Evasion)", "10 Souls: +0.5x DMG", "Massive single-target nuke + self-cleanse + 2-turn Evasion.")
            ),
            recommendedSets = listOf(listOf(GearSet.DESTRUCTION, GearSet.TORRENT), listOf(GearSet.SPEED, GearSet.PENETRATION)),
            recommendedArtifactIds = listOf("art_secret_art", "art_portrait"),
            popularBuildNames = listOf("200 SPD High-ATK Anti-Cleave", "Destruction/Torrent One-Tap"),
            pvpRole = "Anti-Non-Attack Cleave Punisher",
            pveRole = "Banshee / Water Expedition DPS",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD),
            archetypeTitle = "Anti-Opener Assassin"
        ),
        HeroCatalogEntry(
            id = "hero_violet",
            name = "Violet",
            element = Element.EARTH,
            heroClass = HeroClass.THIEF,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1158, hp = 5784, def = 473, spd = 115, critChance = 23.0, critDmg = 150.0, eff = 12.0, res = 0.0),
            passiveSummary = "35% innate Evasion + guaranteed Counterattack & +20% CR on every successful dodge.",
            skills = listOf(
                HeroSkill("S1", "Butterfly Cut", 0, false, "1.0x ATK", null, "Inflicts Decrease Attack for 1 turn."),
                HeroSkill("S2", "Graceful Touch", 4, false, "Passive +35% Evasion", null, "When S2 is on cooldown, gains 35% Evasion and counters on every dodge."),
                HeroSkill("S3", "Butterfly Slash", 4, false, "1.5x ATK (+35% per Focus)", null, "Resets cooldown on kill; pierces harder at max Focus.")
            ),
            recommendedSets = listOf(listOf(GearSet.LIFESTEAL, GearSet.PENETRATION), listOf(GearSet.LIFESTEAL, GearSet.CRITICAL)),
            recommendedArtifactIds = listOf("art_mldb"),
            popularBuildNames = listOf("Lifesteal/Pen 16k HP Evasion", "Fast Solo Counter"),
            pvpRole = "Evasion Counter Solo Carry",
            pveRole = "Automaton Tower / Labyrinth",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG),
            archetypeTitle = "Evasion Duelist"
        ),
        HeroCatalogEntry(
            id = "hero_krau",
            name = "Krau",
            element = Element.ICE,
            heroClass = HeroClass.KNIGHT,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 839, hp = 6846, def = 752, spd = 100, critChance = 15.0, critDmg = 150.0, eff = 0.0, res = 18.0),
            passiveSummary = "S3 Summon Ziegfried deals true damage ignoring 100% Defense proportional to Krau's missing HP!",
            skills = listOf(
                HeroSkill("S1", "Sword Storm", 0, false, "0.7x ATK + 8% Max HP", null, "75% chance to Provoke for 1 turn."),
                HeroSkill("S2", "Charge!", 3, false, "0.8x ATK + 1.3x DEF", null, "Grants 2-turn Team Defense Buff and pushes target CR back."),
                HeroSkill("S3", "Summon Ziegfried", 5, false, "True DMG (Missing HP)", null, "Ignores 100% Defense based on missing HP + huge Barrier.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.RESIST), listOf(GearSet.SPEED, GearSet.HEALTH)),
            recommendedArtifactIds = listOf("art_aurius", "art_holy_sacrifice"),
            popularBuildNames = listOf("26k HP 150+ RES Aurius", "Holy Sac Guild War Bait"),
            pvpRole = "True-Damage Mitigation Knight",
            pveRole = "Wyvern / Fire Expedition Frontline",
            primaryScalingStats = listOf(StatType.HP_PCT, StatType.DEF_PCT, StatType.RES, StatType.SPD),
            archetypeTitle = "Missing-HP Tank"
        ),
        HeroCatalogEntry(
            id = "hero_tamarinne",
            name = "Tamarinne",
            element = Element.FIRE,
            heroClass = HeroClass.SOUL_WEAVER,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 957, hp = 4370, def = 652, spd = 111, critChance = 15.0, critDmg = 150.0, eff = 0.0, res = 12.0),
            passiveSummary = "Idol Form grants AoE cleanse, 50% Team CR push, Attack Buff, AoE Buff Strip, and guaranteed Dual Attack!",
            skills = listOf(
                HeroSkill("S1", "Serene Tune", 0, false, "Heals lowest HP ally", null, "In Idol Form: AoE Buff Strip + triggers Dual Attack from highest ATK ally."),
                HeroSkill("S2", "Song of the Forest", 2, false, "Team Heal", null, "In Idol Form: Grants Team Attack Buff + up to 50% CR push + Heal."),
                HeroSkill("S3", "Shining Star!", 9, false, "Full Cleanse + Idol Form", null, "Cooldown reduced by 1 per skill; transforms into Idol Form with 100% CR.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.HEALTH), listOf(GearSet.SPEED, GearSet.RESIST)),
            recommendedArtifactIds = listOf("art_magarahas", "art_rod_of_amaryllis"),
            popularBuildNames = listOf("230+ SPD 100 RES PvE Queen", "85+ EFF Raid Stripper"),
            pvpRole = "Niche Iseria+Tama Arena Offense",
            pveRole = "#1 PvE Queen (Abyss, Raid, Expeditions)",
            primaryScalingStats = listOf(StatType.SPD, StatType.HP_PCT, StatType.DEF_PCT, StatType.RES, StatType.EFF),
            archetypeTitle = "PvE Idol Support"
        ),
        HeroCatalogEntry(
            id = "hero_sigret",
            name = "Sigret",
            element = Element.ICE,
            heroClass = HeroClass.WARRIOR,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1228, hp = 5784, def = 553, spd = 104, critChance = 23.0, critDmg = 150.0, eff = 0.0, res = 0.0),
            passiveSummary = "S3 penetrates 30% Defense (+10% per debuff on target) and applies Extinction on kill.",
            skills = listOf(
                HeroSkill("S1", "Sever", 0, false, "1.0x ATK", null, "Attacks & inflicts 2 Bleeds; triggers S2 Smash if enemy <50% HP."),
                HeroSkill("S2", "Smash", 3, false, "1.25x ATK + S1 follow-up", null, "Inflicts Unhealable & Bleed; chains S1 when target below 50% HP."),
                HeroSkill("S3", "Guillotine", 4, false, "1.7x ATK (up to 100% Pen)", "10 Souls: +2 Bleeds", "Penetrates 30% + 10%/debuff Defense and inflicts Extinction.")
            ),
            recommendedSets = listOf(listOf(GearSet.RAGE, GearSet.CRITICAL), listOf(GearSet.DESTRUCTION, GearSet.CRITICAL)),
            recommendedArtifactIds = listOf("art_daydream_joker", "art_portrait"),
            popularBuildNames = listOf("Wyvern 13 DDJ Rage/Destruction", "Extinction PvP Nuke"),
            pvpRole = "Extinction Anti-Revive Nuke",
            pveRole = "Wyvern 13 Queen",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.EFF),
            archetypeTitle = "Wyvern Slayer"
        ),
        HeroCatalogEntry(
            id = "hero_brieg",
            name = "Brieg",
            element = Element.ICE,
            heroClass = HeroClass.KNIGHT,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 894, hp = 6266, def = 711, spd = 106, critChance = 15.0, critDmg = 150.0, eff = 18.0, res = 0.0),
            passiveSummary = "Combines Defense Break, Slow, Buff Strip, Barrier, and HP-scaling damage in one PvE powerhouse.",
            skills = listOf(
                HeroSkill("S1", "Lance Thrust", 0, false, "0.65x ATK + 7% Max HP", null, "Attacks & inflicts Decrease Speed; gains Fighting Spirit."),
                HeroSkill("S2", "Guardian's Vow", 3, false, "Team Barrier + Dispel", null, "Grants hefty Max-HP Barrier to allies; fires automatically at 100 Spirit."),
                HeroSkill("S3", "Raging Tempest", 4, false, "0.7x ATK + 12% Max HP AoE", null, "Strips 1 buff and inflicts Defense Break on all enemies.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.HIT), listOf(GearSet.SPEED, GearSet.HEALTH)),
            recommendedArtifactIds = listOf("art_proof_of_valor", "art_aurius"),
            popularBuildNames = listOf("210 SPD 22k HP 85 EFF PvE Tank", "Expedition & Rift Frontline"),
            pvpRole = "Niche Def-Break Bruiser",
            pveRole = "Top Expedition, Rift & Wyvern Tank",
            primaryScalingStats = listOf(StatType.HP_PCT, StatType.DEF_PCT, StatType.SPD, StatType.EFF),
            archetypeTitle = "PvE Omni-Tank"
        ),
        HeroCatalogEntry(
            id = "hero_muwi",
            name = "Muwi",
            element = Element.ICE,
            heroClass = HeroClass.THIEF,
            rarity = 3,
            baseStats = HeroBaseStats(atk = 1039, hp = 4815, def = 466, spd = 113, critChance = 23.0, critDmg = 150.0, eff = 12.0, res = 0.0),
            passiveSummary = "Pushes entire team's Combat Readiness by 30% whenever the frontline Ice hero is attacked!",
            skills = listOf(
                HeroSkill("S1", "Claw Swipe", 0, false, "1.0x ATK", null, "Attacks & inflicts Bleed."),
                HeroSkill("S2", "Protective Instinct", 0, true, "Passive: 30% Team CR", null, "When all allies are Ice & frontline is hit: +30% team CR & Attack Down."),
                HeroSkill("S3", "Furious Slash", 4, false, "1.5x ATK", null, "Inflicts Defense Break for 2 turns.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.HIT), listOf(GearSet.DESTRUCTION, GearSet.HIT)),
            recommendedArtifactIds = listOf("art_daydream_joker"),
            popularBuildNames = listOf("65% EFF Wyvern 13 Sub-DPS", "Budget DDJ Speed Build"),
            pvpRole = "PvE Specialist",
            pveRole = "Mandatory Wyvern 13 Speed Enabler",
            primaryScalingStats = listOf(StatType.EFF, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.ATK_PCT, StatType.SPD),
            archetypeTitle = "Wyvern Enabler"
        ),
        HeroCatalogEntry(
            id = "hero_furious",
            name = "Furious",
            element = Element.ICE,
            heroClass = HeroClass.RANGER,
            rarity = 4,
            baseStats = HeroBaseStats(atk = 957, hp = 4936, def = 532, spd = 109, critChance = 15.0, critDmg = 150.0, eff = 12.0, res = 0.0),
            passiveSummary = "Grants +50% Crit Chance buff to the entire team with 100% uptime and 2-turn Defense Break.",
            skills = listOf(
                HeroSkill("S1", "Aimed Shot", 0, false, "1.0x ATK", null, "Inflicts Burn for 2 turns."),
                HeroSkill("S2", "Battle Command", 3, false, "Team +50% Crit Chance", null, "Grants Crit Chance buff (2T) + Extra Turn!"),
                HeroSkill("S3", "Devastating Fire", 3, false, "1.35x ATK", null, "100% chance to inflict Defense Break for 2 turns.")
            ),
            recommendedSets = listOf(listOf(GearSet.SPEED, GearSet.HIT)),
            recommendedArtifactIds = listOf("art_song_of_stars", "art_daydream_joker"),
            popularBuildNames = listOf("200 SPD 65% EFF Wyvern Buffer", "Song of Stars Debuffer"),
            pvpRole = "PvE Specialist",
            pveRole = "Wyvern 13 Crit Buffer & Def Breaker",
            primaryScalingStats = listOf(StatType.SPD, StatType.EFF, StatType.HP_PCT),
            archetypeTitle = "Crit & Def-Break Support"
        ),
        HeroCatalogEntry(
            id = "hero_ssb",
            name = "Seaside Bellona",
            element = Element.ICE,
            heroClass = HeroClass.RANGER,
            rarity = 5,
            baseStats = HeroBaseStats(atk = 1144, hp = 5624, def = 585, spd = 114, critChance = 15.0, critDmg = 150.0, eff = 18.0, res = 0.0),
            passiveSummary = "Shares 30% damage to frontline ally and unleashes AoE Defense Break counterattack at 5 Focus!",
            skills = listOf(
                HeroSkill("S1", "You're Not Cute", 0, false, "1.0x ATK", null, "Attacks & inflicts Target debuff."),
                HeroSkill("S2", "I'm With My Friends", 0, true, "Passive: AoE Counter @ 5 Focus", null, "30% damage transfer to frontline; counters all enemies with Def Break at 5 Focus."),
                HeroSkill("S3", "Welcome to Paradise!", 5, false, "1.0x ATK AoE", null, "AoE attack inflicting Unhealable & Unbuffable.")
            ),
            recommendedSets = listOf(listOf(GearSet.LIFESTEAL, GearSet.IMMUNITY), listOf(GearSet.RAGE, GearSet.CRITICAL)),
            recommendedArtifactIds = listOf("art_reingar_drink", "art_daydream_joker"),
            popularBuildNames = listOf("Zero-Speed Bulk Reingar Drink", "Wyvern 13 One-Shot Wave Clear"),
            pvpRole = "Counter AoE Anti-AoE Bruiser",
            pveRole = "Wyvern Wave Clear & Caides/Abyss",
            primaryScalingStats = listOf(StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG),
            archetypeTitle = "Focus Counter Ranger"
        )
    )

    private val _heroesFlow = MutableStateFlow(curatedHeroes)
    val heroesFlow: StateFlow<List<HeroCatalogEntry>> = _heroesFlow.asStateFlow()

    val heroes: List<HeroCatalogEntry>
        get() = _heroesFlow.value

    private val heroLookupById = ConcurrentHashMap<String, HeroCatalogEntry>().apply {
        curatedHeroes.forEach { put(it.id, it) }
    }

    @Synchronized
    fun mergeSyncedHeroes(remoteHeroes: List<HeroCatalogEntry>) {
        if (remoteHeroes.isEmpty()) return
        val curatedByLowerName = curatedHeroes.associateBy { it.name.lowercase() }
        val curatedByNormName = curatedHeroes.associateBy { normalizeName(it.name) }

        val extras = remoteHeroes
            .filter { remote ->
                val lower = remote.name.lowercase()
                val norm = normalizeName(remote.name)
                curatedByLowerName[lower] == null && curatedByNormName[norm] == null
            }
            .distinctBy { it.name.lowercase() }
            .sortedWith(compareByDescending<HeroCatalogEntry> { it.rarity }.thenBy { it.name })

        val merged = curatedHeroes + extras
        heroLookupById.clear()
        merged.forEach { heroLookupById[it.id] = it }
        _heroesFlow.value = merged
    }

    private fun normalizeName(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]"), "")

    fun heroById(id: String): HeroCatalogEntry? =
        heroLookupById[id] ?: heroes.find { it.id == id }

    fun artifactById(id: String?): ArtifactEntry? = id?.let { target -> artifacts.find { it.id == target } }
}
