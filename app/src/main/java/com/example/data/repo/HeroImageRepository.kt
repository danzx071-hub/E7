package com.example.data.repo

import android.content.Context
import android.util.Log
import com.example.core.model.*
import com.example.data.catalog.E7Catalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

class HeroImageRepository(private val context: Context) {

    companion object {
        private const val TAG = "HeroImageRepository"
        private val HERODATA_ENDPOINTS = listOf(
            "https://e7-optimizer-game-data.s3-accelerate.amazonaws.com/herodata.json",
            "https://raw.githubusercontent.com/fribbels/Fribbels-Epic-7-Optimizer/main/data/cache/herodata.json"
        )
        private const val FRIBBELS_IMAGE_BASE =
            "https://raw.githubusercontent.com/fribbels/Fribbels-Epic-7-Optimizer/main/data/cachedimages/"
        private const val IMAGE_CACHE_FILE = "hero_image_map_cache.json"
        private const val CATALOG_CACHE_FILE = "hero_catalog_cache.json"
    }

    private val _heroImageMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val heroImageMap: StateFlow<Map<String, String>> = _heroImageMap.asStateFlow()

    private val _isSyncingHeroes = MutableStateFlow(false)
    val isSyncingHeroes: StateFlow<Boolean> = _isSyncingHeroes.asStateFlow()

    private data class ParsedHeroData(
        val imageMap: Map<String, String>,
        val catalogEntries: List<HeroCatalogEntry>
    )

    suspend fun loadOrRefresh() {
        withContext(Dispatchers.IO) {
            _isSyncingHeroes.value = true
            try {
                val imageCacheFile = File(context.filesDir, IMAGE_CACHE_FILE)
                val catalogCacheFile = File(context.filesDir, CATALOG_CACHE_FILE)

                // 1. Load cached portraits & catalog immediately if present
                if (imageCacheFile.exists()) {
                    runCatching {
                        val parsedImages = parseSimpleImageCache(imageCacheFile.readText())
                        if (parsedImages.isNotEmpty()) {
                            _heroImageMap.value = parsedImages
                        }
                    }
                }
                if (catalogCacheFile.exists()) {
                    runCatching {
                        val cachedHeroes = parseLightweightCatalogCache(catalogCacheFile.readText())
                        if (cachedHeroes.isNotEmpty()) {
                            E7Catalog.mergeSyncedHeroes(cachedHeroes)
                        }
                    }
                }

                // 2. Refresh from Fribbels endpoints (includes all heroes + latest releases)
                for (endpoint in HERODATA_ENDPOINTS) {
                    val parsed = fetchAndParseEndpoint(endpoint)
                    if (parsed != null && parsed.catalogEntries.isNotEmpty()) {
                        if (parsed.imageMap.isNotEmpty()) {
                            _heroImageMap.value = parsed.imageMap
                            runCatching {
                                val imgObj = JSONObject().apply {
                                    parsed.imageMap.forEach { (k, v) -> put(k, v) }
                                }
                                imageCacheFile.writeText(imgObj.toString())
                            }
                        }
                        E7Catalog.mergeSyncedHeroes(parsed.catalogEntries)
                        runCatching {
                            catalogCacheFile.writeText(encodeLightweightCatalogCache(parsed.catalogEntries))
                        }
                        Log.d(
                            TAG,
                            "Synced ${parsed.catalogEntries.size} heroes & ${parsed.imageMap.size} image keys from $endpoint"
                        )
                        return@withContext
                    }
                }
            } finally {
                _isSyncingHeroes.value = false
            }
        }
    }

    private fun fetchAndParseEndpoint(endpoint: String): ParsedHeroData? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val raw = connection.inputStream.bufferedReader().use { it.readText() }
                parseFribbelsHerodata(raw)
            } else {
                Log.w(TAG, "Endpoint $endpoint returned HTTP ${connection.responseCode}")
                null
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to refresh hero data from $endpoint: ${t.message}")
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            else -> ""
        }
    }

    private fun parseFribbelsHerodata(raw: String): ParsedHeroData {
        val imageMap = mutableMapOf<String, String>()
        val catalogEntries = mutableListOf<HeroCatalogEntry>()
        val root = JSONObject(raw)
        val keys = root.keys()

        while (keys.hasNext()) {
            val key = keys.next()
            val entry = root.optJSONObject(key) ?: continue
            val heroName = entry.optString("name", key).trim()
            if (heroName.isBlank()) continue

            val assets = entry.optJSONObject("assets")
            val candidateCode = entry.optString("code", "")
                .ifBlank { entry.optString("_id", "") }
                .trim()
            val iconUrl = listOfNotNull(
                assets?.optString("icon", "")?.let(::normalizeUrl)?.takeIf { it.isNotEmpty() },
                assets?.optString("thumbnail", "")?.let(::normalizeUrl)?.takeIf { it.isNotEmpty() },
                assets?.optString("image", "")?.let(::normalizeUrl)?.takeIf { it.isNotEmpty() },
                candidateCode.takeIf { it.isNotBlank() }?.let { "${FRIBBELS_IMAGE_BASE}${it}_su.png" }
            ).firstOrNull()

            if (!iconUrl.isNullOrBlank()) {
                val lower = heroName.lowercase()
                val stripped = lower.replace(Regex("[^a-z0-9]"), "")
                imageMap[lower] = iconUrl
                if (stripped.isNotBlank()) imageMap[stripped] = iconUrl
            }

            val parsedHero = parseHeroCatalogEntry(heroName, candidateCode, entry)
            if (parsedHero != null) {
                catalogEntries.add(parsedHero)
            }
        }
        return ParsedHeroData(imageMap, catalogEntries)
    }

    private fun parseHeroCatalogEntry(
        heroName: String,
        code: String,
        entry: JSONObject
    ): HeroCatalogEntry? {
        val element = parseElement(entry.optString("attribute", ""))
        val heroClass = parseHeroClass(entry.optString("role", ""))
        val rarity = entry.optInt("rarity", 5).coerceIn(3, 5)

        val calcStatus = entry.optJSONObject("calculatedStatus")
        val lv60 = calcStatus?.optJSONObject("lv60SixStarFullyAwakened")
            ?: calcStatus?.optJSONObject("lv60SixStarNoAwaken")
            ?: calcStatus?.optJSONObject("lv50FiveStarFullyAwakened")
            ?: entry.optJSONObject("stats")
            ?: return null

        val atk = lv60.optDouble("atk", 1000.0).roundToInt().coerceAtLeast(100)
        val hp = lv60.optDouble("hp", 5500.0).roundToInt().coerceAtLeast(500)
        val def = lv60.optDouble("def", 600.0).roundToInt().coerceAtLeast(100)
        val spd = lv60.optDouble("spd", 105.0).roundToInt().coerceAtLeast(70)
        val ccRaw = lv60.optDouble("chc", 15.0)
        val cdRaw = lv60.optDouble("chd", 150.0)
        val effRaw = lv60.optDouble("eff", 0.0)
        val resRaw = lv60.optDouble("efr", 0.0)
        val dacRaw = lv60.optDouble("dac", 3.0)

        val critChance = normalizePercent(ccRaw, 15.0)
        val critDmg = normalizePercent(cdRaw, 150.0)
        val eff = normalizePercent(effRaw, 0.0)
        val res = normalizePercent(resRaw, 0.0)
        val dualAtk = normalizePercent(dacRaw, 3.0)

        val baseStats = HeroBaseStats(
            atk = atk,
            hp = hp,
            def = def,
            spd = spd,
            critChance = critChance,
            critDmg = critDmg,
            eff = eff,
            res = res,
            dualAtk = dualAtk
        )

        val slug = heroName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val id = if (slug.isNotBlank()) "hero_$slug" else "hero_${code.lowercase()}"

        val (recSets, recArts, scaling, archetype, pvpRole, pveRole) = inferDefaults(heroClass, baseStats, eff, res)
        val skills = parseSkills(entry.optJSONObject("skills"))
        val passiveText = skills.firstOrNull { it.isPassive }?.description
            ?: "Sincronizado via base Fribbels ($rarity★ ${element.label} ${heroClass.label})."

        return HeroCatalogEntry(
            id = id,
            name = heroName,
            element = element,
            heroClass = heroClass,
            rarity = rarity,
            baseStats = baseStats,
            passiveSummary = passiveText,
            skills = skills,
            recommendedSets = recSets,
            recommendedArtifactIds = recArts,
            popularBuildNames = listOf("${archetype} (Fribbels Sync)"),
            pvpRole = pvpRole,
            pveRole = pveRole,
            primaryScalingStats = scaling,
            archetypeTitle = archetype
        )
    }

    private fun parseSkills(skillsObj: JSONObject?): List<HeroSkill> {
        if (skillsObj == null) return emptyList()
        val list = mutableListOf<HeroSkill>()
        for (slot in listOf("S1", "S2", "S3")) {
            val s = skillsObj.optJSONObject(slot) ?: skillsObj.optJSONObject(slot.lowercase()) ?: continue
            val sName = s.optString("name", slot).trim()
            val cd = s.optInt("cd", 0)
            val desc = s.optString("description", "").trim()
            val isPassive = s.optBoolean("passive", false) || desc.contains("passive", ignoreCase = true)
            val mult = s.optString("rate", "").let { rate ->
                if (rate.isNotBlank()) "${rate}x ATK" else "Base scaling"
            }
            val sb = s.optString("soulburn", "").takeIf { it.isNotBlank() }
            list.add(
                HeroSkill(
                    slotName = slot,
                    name = sName,
                    cooldown = cd,
                    isPassive = isPassive,
                    multiplierText = mult,
                    soulburnText = sb,
                    description = desc.ifBlank { "Habilidade sincronizada da base Fribbels." }
                )
            )
        }
        return list
    }

    private fun normalizePercent(raw: Double, defaultVal: Double): Double {
        if (raw.isNaN() || raw < 0.0) return defaultVal
        val pct = if (raw in 0.0..5.0) raw * 100.0 else raw
        return ((pct * 10.0).roundToInt() / 10.0)
    }

    private fun parseElement(raw: String): Element = when (raw.trim().lowercase()) {
        "fire" -> Element.FIRE
        "ice" -> Element.ICE
        "wind", "earth" -> Element.EARTH
        "light" -> Element.LIGHT
        "dark" -> Element.DARK
        else -> Element.FIRE
    }

    private fun parseHeroClass(raw: String): HeroClass = when (raw.trim().lowercase()) {
        "knight" -> HeroClass.KNIGHT
        "warrior" -> HeroClass.WARRIOR
        "assassin", "thief" -> HeroClass.THIEF
        "ranger" -> HeroClass.RANGER
        "mage" -> HeroClass.MAGE
        "manauser", "soulweaver", "soul_weaver", "soul weaver" -> HeroClass.SOUL_WEAVER
        else -> HeroClass.WARRIOR
    }

    private data class InferredProfile(
        val recommendedSets: List<List<GearSet>>,
        val recommendedArtifactIds: List<String>,
        val scaling: List<StatType>,
        val archetype: String,
        val pvpRole: String,
        val pveRole: String
    )

    private fun inferDefaults(
        heroClass: HeroClass,
        base: HeroBaseStats,
        eff: Double,
        res: Double
    ): InferredProfile {
        return when (heroClass) {
            HeroClass.KNIGHT -> InferredProfile(
                listOf(listOf(GearSet.SPEED, GearSet.HEALTH), listOf(GearSet.COUNTER, GearSet.IMMUNITY)),
                listOf("art_elbris", "art_aurius", "art_holy_sacrifice"),
                listOf(StatType.HP_PCT, StatType.DEF_PCT, StatType.SPD, StatType.RES),
                "Frontline Knight",
                "Mitigation & Tank Anchor",
                "Hunt / Expedition Frontline"
            )
            HeroClass.SOUL_WEAVER -> InferredProfile(
                listOf(listOf(GearSet.SPEED, GearSet.RESIST), listOf(GearSet.SPEED, GearSet.HEALTH)),
                listOf("art_magarahas", "art_sole_consolation", "art_rod_of_amaryllis"),
                listOf(StatType.SPD, StatType.HP_PCT, StatType.DEF_PCT, StatType.RES),
                "Support Weaver",
                "Cleanse, Sustain & Tempo Support",
                "Abyss / Raid / Expedition Healer"
            )
            HeroClass.THIEF -> InferredProfile(
                listOf(listOf(GearSet.SPEED, GearSet.CRITICAL), listOf(GearSet.DESTRUCTION, GearSet.PENETRATION)),
                listOf("art_rhianna_luciella", "art_alexas_basket", "art_mldb"),
                if (base.spd >= 120) listOf(StatType.SPD, StatType.ATK_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.EFF)
                else listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD),
                if (base.spd >= 120) "Speed Opener" else "Burst Assassin",
                if (base.spd >= 120) "Speed Contest & Cleave Enabler" else "Single-Target / AoE DPS",
                "Hunt / Side Story / Raid DPS"
            )
            HeroClass.RANGER -> InferredProfile(
                listOf(listOf(GearSet.SPEED, GearSet.HIT), listOf(GearSet.SPEED, GearSet.CRITICAL)),
                listOf("art_guiding_light", "art_song_of_stars", "art_reingar_drink"),
                if (eff >= 12.0 || base.spd >= 116) listOf(StatType.SPD, StatType.EFF, StatType.ATK_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG)
                else listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD),
                "Tactical Ranger",
                "Control, Strip & Guiding Light Carry",
                "Hunt / Expedition Debuffer"
            )
            HeroClass.MAGE -> InferredProfile(
                listOf(listOf(GearSet.SPEED, GearSet.CRITICAL), listOf(GearSet.DESTRUCTION, GearSet.TORRENT)),
                listOf("art_tagahels", "art_abyssal_crown"),
                listOf(StatType.SPD, StatType.ATK_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.EFF),
                "Tagahel Mage",
                "Soulburn Carry & Control Mage",
                "AoE Wave Clear & Abyss"
            )
            HeroClass.WARRIOR -> InferredProfile(
                if (base.hp >= 6500) listOf(listOf(GearSet.COUNTER, GearSet.PENETRATION), listOf(GearSet.DESTRUCTION, GearSet.IMMUNITY))
                else listOf(listOf(GearSet.SPEED, GearSet.PENETRATION), listOf(GearSet.DESTRUCTION, GearSet.TORRENT)),
                listOf("art_draco_plate", "art_sigurd_scythe", "art_proof_of_valor"),
                if (base.hp >= 6500) listOf(StatType.HP_PCT, StatType.DEF_PCT, StatType.CRIT_CHANCE, StatType.CRIT_DMG, StatType.SPD)
                else listOf(StatType.ATK_PCT, StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.SPD),
                if (base.hp >= 6500) "Bruiser Warrior" else "Nuker Warrior",
                if (base.hp >= 6500) "Sustained Bruiser Carry" else "Single-Target / AoE Nuker",
                "Hunt / Raid / Rift Attacker"
            )
        }
    }

    private fun encodeLightweightCatalogCache(entries: List<HeroCatalogEntry>): String {
        val arr = JSONArray()
        for (h in entries) {
            val obj = JSONObject().apply {
                put("id", h.id)
                put("name", h.name)
                put("element", h.element.name)
                put("heroClass", h.heroClass.name)
                put("rarity", h.rarity)
                put("atk", h.baseStats.atk)
                put("hp", h.baseStats.hp)
                put("def", h.baseStats.def)
                put("spd", h.baseStats.spd)
                put("cc", h.baseStats.critChance)
                put("cd", h.baseStats.critDmg)
                put("eff", h.baseStats.eff)
                put("res", h.baseStats.res)
                put("dac", h.baseStats.dualAtk)
                put("passive", h.passiveSummary)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseLightweightCatalogCache(raw: String): List<HeroCatalogEntry> {
        val arr = JSONArray(raw)
        val result = mutableListOf<HeroCatalogEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            if (name.isBlank()) continue
            val id = obj.optString("id", "").ifBlank { continue }
            val element = runCatching { Element.valueOf(obj.optString("element")) }.getOrDefault(Element.FIRE)
            val heroClass = runCatching { HeroClass.valueOf(obj.optString("heroClass")) }.getOrDefault(HeroClass.WARRIOR)
            val rarity = obj.optInt("rarity", 5).coerceIn(3, 5)
            val baseStats = HeroBaseStats(
                atk = obj.optInt("atk", 1000),
                hp = obj.optInt("hp", 5500),
                def = obj.optInt("def", 600),
                spd = obj.optInt("spd", 105),
                critChance = obj.optDouble("cc", 15.0),
                critDmg = obj.optDouble("cd", 150.0),
                eff = obj.optDouble("eff", 0.0),
                res = obj.optDouble("res", 0.0),
                dualAtk = obj.optDouble("dac", 3.0)
            )
            val (recSets, recArts, scaling, archetype, pvpRole, pveRole) =
                inferDefaults(heroClass, baseStats, baseStats.eff, baseStats.res)
            result.add(
                HeroCatalogEntry(
                    id = id,
                    name = name,
                    element = element,
                    heroClass = heroClass,
                    rarity = rarity,
                    baseStats = baseStats,
                    passiveSummary = obj.optString("passive", "Sincronizado via base Fribbels."),
                    skills = emptyList(),
                    recommendedSets = recSets,
                    recommendedArtifactIds = recArts,
                    popularBuildNames = listOf("$archetype (Fribbels Sync)"),
                    pvpRole = pvpRole,
                    pveRole = pveRole,
                    primaryScalingStats = scaling,
                    archetypeTitle = archetype
                )
            )
        }
        return result
    }

    private fun parseSimpleImageCache(raw: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val obj = JSONObject(raw)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = normalizeUrl(obj.optString(k, ""))
            if (v.isNotEmpty()) result[k] = v
        }
        return result
    }
}
