package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.core.model.*
import com.example.core.rules.EpicSevenRules
import com.example.data.catalog.E7Catalog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max

data class ScannedGearDraft(
    val piece: GearPiece,
    val notes: String? = null
)

sealed interface GearScanUiState {
    data object Idle : GearScanUiState
    data object Scanning : GearScanUiState
    data class Success(val draft: ScannedGearDraft) : GearScanUiState
    data class Error(val message: String) : GearScanUiState
}

class GearScannerRepository {

    companion object {
        private const val TAG = "GearScannerRepository"
        private const val MAX_IMAGE_DIMENSION = 1440
    }

    private val gearSchema = Schema.obj(
        properties = mapOf(
            "slot" to Schema.enumeration(
                values = GearSlot.entries.map { it.name },
                description = "Equipment slot: WEAPON, HELMET, ARMOR, NECKLACE, RING, or BOOTS"
            ),
            "set" to Schema.enumeration(
                values = GearSet.entries.map { it.name },
                description = "Equipment set name matching Epic Seven sets"
            ),
            "rarity" to Schema.enumeration(
                values = GearRarity.entries.map { it.name },
                description = "Item rarity: EPIC (red), HEROIC (purple), RARE (blue), GOOD (green), NORMAL (grey)"
            ),
            "itemLevel" to Schema.integer(
                description = "Equipment level number shown on top-left of icon, typically 85, 88, or 90"
            ),
            "enhanceLevel" to Schema.integer(
                description = "Enhancement level +0 to +15 shown on top-right of icon"
            ),
            "mainStatType" to Schema.enumeration(
                values = StatType.entries.map { it.name },
                description = "Main stat type. Use _PCT suffix for percentage stats like ATK_PCT, HP_PCT, DEF_PCT."
            ),
            "mainStatValue" to Schema.double(
                description = "Numeric value of the main stat without % sign"
            ),
            "substats" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = StatType.entries.map { it.name },
                            description = "Substat type. CRITICAL: Distinguish flat ATK/HP/DEF vs percentage ATK_PCT/HP_PCT/DEF_PCT by presence of %."
                        ),
                        "value" to Schema.double(
                            description = "Numeric value of the substat without % sign"
                        ),
                        "isModded" to Schema.boolean(
                            description = "True if the substat shows the modification gem icon next to it"
                        )
                    )
                ),
                description = "List of up to 4 substats shown on the item"
            ),
            "notes" to Schema.string(
                description = "Short note if any number or text was partially obscured",
                nullable = true
            )
        ),
        optionalProperties = listOf("notes")
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = gearSchema
                temperature = 0.1f
            }
        )
    }

    suspend fun scanGearScreenshot(context: Context, imageUri: Uri): ScannedGearDraft {
        val bitmap = withContext(Dispatchers.IO) {
            decodeScaledBitmap(context, imageUri)
        } ?: throw IllegalArgumentException("Não foi possível abrir a imagem selecionada.")

        val prompt = """
            You are an expert Epic Seven equipment OCR & parser.
            Read the Epic Seven gear tooltip shown in this screenshot (UI may be in Portuguese, English, Spanish, Japanese, or Korean).
            Extract all attributes accurately:
            - Slot mapping: Weapon/Arma -> WEAPON, Helmet/Elmo -> HELMET, Armor/Armadura -> ARMOR, Necklace/Colar -> NECKLACE, Ring/Anel -> RING, Boots/Botas -> BOOTS.
            - Distinguish percentage vs flat stats carefully:
              * Attack / Ataque with '%' -> ATK_PCT; without '%' -> ATK
              * Health / Vida with '%' -> HP_PCT; without '%' -> HP
              * Defense / Defesa with '%' -> DEF_PCT; without '%' -> DEF
              * Speed / Velocidade -> SPD
              * Critical Hit Chance / Chance de Crítico -> CRIT_CHANCE
              * Critical Hit Damage / Dano Crítico -> CRIT_DMG
              * Effectiveness / Eficácia -> EFF
              * Effect Resistance / Resistência a Efeitos -> RES
            - Weapon main stat is always ATK; Helmet is always HP; Armor is always DEF.
            - Extract exact numbers (remove '%' and '+' signs).
            - Identify the Set (e.g., Speed/Velocidade -> SPEED, Counter/Contra-ataque -> COUNTER, Destruction/Destruição -> DESTRUCTION, Lifesteal/Roubo de Vida -> LIFESTEAL, Critical/Crítico -> CRITICAL, Penetration/Penetração -> PENETRATION, Immunity/Imunidade -> IMMUNITY, Torrent/Torrente -> TORRENT, Health/Vida -> HEALTH, Defense/Defesa -> DEFENSE, Hit/Acerto -> HIT, Resist/Resistência -> RESIST, Injury/Ferimento -> INJURY, Protection/Proteção -> PROTECTION, Rage/Fúria -> RAGE, Revenge/Vingança -> REVENGE, Reversal/Reversão -> REVERSAL, Riposte/Riposta -> RIPOSTE, Unity/União -> UNITY, Attack/Ataque -> ATTACK).
            - Return only clean JSON matching the schema.
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            }
            val jsonText = response.text ?: throw IllegalStateException("A IA retornou uma resposta vazia.")
            val json = JSONObject(jsonText)

            val slot = parseEnum<GearSlot>(json.optString("slot")) ?: GearSlot.WEAPON
            val set = parseEnum<GearSet>(json.optString("set")) ?: GearSet.SPEED
            val rarity = parseEnum<GearRarity>(json.optString("rarity")) ?: GearRarity.EPIC
            val itemLevel = json.optInt("itemLevel", 85).coerceIn(1, 99)
            val enhanceLevel = json.optInt("enhanceLevel", 15).coerceIn(0, 15)

            val rawMainType = parseEnum<StatType>(json.optString("mainStatType")) ?: defaultMainStat(slot)
            val validMainType = enforceValidMainStat(slot, rawMainType)
            val parsedMainVal = json.optDouble("mainStatValue", 0.0)
            val mainVal = if (parsedMainVal > 0.0) {
                parsedMainVal
            } else {
                EpicSevenRules.standardMainStatAtEnhance(slot, validMainType, enhanceLevel, itemLevel)
            }

            val subsArr = json.optJSONArray("substats")
            val substats = mutableListOf<SubstatEntry>()
            if (subsArr != null) {
                for (i in 0 until subsArr.length()) {
                    val obj = subsArr.optJSONObject(i) ?: continue
                    val subType = parseEnum<StatType>(obj.optString("type")) ?: continue
                    val subVal = obj.optDouble("value", 0.0)
                    val isModded = obj.optBoolean("isModded", false)
                    if (subVal > 0.0 && substats.none { it.type == subType } && subType != validMainType) {
                        substats.add(SubstatEntry(subType, subVal, isModded))
                    }
                    if (substats.size >= 4) break
                }
            }

            val rawPiece = GearPiece(
                id = "scan_${UUID.randomUUID().toString().take(8)}",
                profileId = "",
                slot = slot,
                set = set,
                rarity = rarity,
                enhanceLevel = enhanceLevel,
                itemLevel = itemLevel,
                mainStatType = validMainType,
                mainStatValue = mainVal,
                substats = substats,
                locked = false
            )
            val report = EpicSevenRules.analyzeEquipment(rawPiece, E7Catalog.heroes)
            val enriched = rawPiece.copy(
                gearScore = report.gearScore,
                potentialScore = report.potentialScore,
                qualityTier = report.qualityTier
            )
            val notes = json.optString("notes", "").takeIf { it.isNotBlank() && it != "null" }
            return ScannedGearDraft(piece = enriched, notes = notes)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gear scan timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gear scan failed", e)
            throw e
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        val maxDim = max(origW, origH)
        while (maxDim / sampleSize > MAX_IMAGE_DIMENSION) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?): T? {
        if (raw.isNullOrBlank()) return null
        return enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }

    private fun defaultMainStat(slot: GearSlot): StatType = when (slot) {
        GearSlot.WEAPON -> StatType.ATK
        GearSlot.HELMET -> StatType.HP
        GearSlot.ARMOR -> StatType.DEF
        GearSlot.NECKLACE -> StatType.CRIT_DMG
        GearSlot.RING -> StatType.ATK_PCT
        GearSlot.BOOTS -> StatType.SPD
    }

    private fun enforceValidMainStat(slot: GearSlot, candidate: StatType): StatType = when (slot) {
        GearSlot.WEAPON -> StatType.ATK
        GearSlot.HELMET -> StatType.HP
        GearSlot.ARMOR -> StatType.DEF
        GearSlot.NECKLACE -> if (candidate in listOf(
                StatType.CRIT_DMG, StatType.CRIT_CHANCE, StatType.HP_PCT, StatType.DEF_PCT, StatType.ATK_PCT,
                StatType.HP, StatType.DEF, StatType.ATK
            )
        ) candidate else StatType.CRIT_DMG
        GearSlot.RING -> if (candidate in listOf(
                StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT, StatType.EFF, StatType.RES,
                StatType.ATK, StatType.HP, StatType.DEF
            )
        ) candidate else StatType.ATK_PCT
        GearSlot.BOOTS -> if (candidate in listOf(
                StatType.SPD, StatType.ATK_PCT, StatType.HP_PCT, StatType.DEF_PCT,
                StatType.ATK, StatType.HP, StatType.DEF
            )
        ) candidate else StatType.SPD
    }
}
