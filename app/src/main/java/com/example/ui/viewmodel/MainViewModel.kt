package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.model.*
import com.example.core.optimizer.GearOptimizerEngine
import com.example.core.rules.EpicSevenRules
import com.example.data.ai.BuildAiRepository
import com.example.data.ai.BuildAiUiState
import com.example.data.ai.GearScanUiState
import com.example.data.ai.GearScannerRepository
import com.example.data.catalog.E7Catalog
import com.example.data.io.ImportValidationResult
import com.example.data.local.AppDatabase
import com.example.data.prefs.AppPreferencesRepository
import com.example.data.prefs.UserPreferences
import com.example.data.repo.AccountRepository
import com.example.data.repo.HeroImageRepository
import com.example.data.repo.SmartInsight
import com.example.ui.theme.AccentTheme
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID

data class SimulatorState(
    val heroCatalogId: String = "hero_ran",
    val artifactId: String? = "art_rhianna_luciella",
    val artifactLevel: Int = 24,
    val simulatedSlots: Map<GearSlot, GearPiece> = emptyMap(),
    val baselineStats: CalculatedStats? = null,
    val simulatedStats: CalculatedStats? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MainViewModel"
    }

    private val db = AppDatabase.getInstance(application)
    private val accountRepo = AccountRepository(db)
    private val prefsRepo = AppPreferencesRepository(application)
    private val heroImageRepo = HeroImageRepository(application)
    private val optimizerEngine = GearOptimizerEngine()
    private val buildAiRepo = BuildAiRepository()
    private val gearScannerRepo = GearScannerRepository()

    val heroImageMap: StateFlow<Map<String, String>> = heroImageRepo.heroImageMap
    val catalogHeroes: StateFlow<List<HeroCatalogEntry>> = E7Catalog.heroesFlow
    val isSyncingHeroes: StateFlow<Boolean> = heroImageRepo.isSyncingHeroes

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        viewModelScope, SharingStarted.Eagerly, UserPreferences()
    )

    val profiles: StateFlow<List<AccountProfile>> = accountRepo.observeProfiles().stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val gearList: StateFlow<List<GearPiece>> = preferences
        .map { it.activeProfileId }
        .distinctUntilChanged()
        .flatMapLatest { profileId -> accountRepo.observeGear(profileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val accountHeroes: StateFlow<List<AccountHero>> = preferences
        .map { it.activeProfileId }
        .distinctUntilChanged()
        .flatMapLatest { profileId -> accountRepo.observeHeroes(profileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val savedBuilds: StateFlow<List<SavedBuild>> = preferences
        .map { it.activeProfileId }
        .distinctUntilChanged()
        .flatMapLatest { profileId -> accountRepo.observeSavedBuilds(profileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val optimizationHistory: StateFlow<List<OptimizationHistoryEntry>> = preferences
        .map { it.activeProfileId }
        .distinctUntilChanged()
        .flatMapLatest { profileId -> accountRepo.observeHistory(profileId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val smartInsights: StateFlow<List<SmartInsight>> = combine(accountHeroes, gearList) { heroes, gear ->
        accountRepo.generateSmartInsights(heroes, gear)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gearAnalyses: StateFlow<List<GearAnalysisReport>> = combine(gearList, catalogHeroes) { list, heroesCat ->
        list.map { EpicSevenRules.analyzeEquipment(it, heroesCat) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _optimizerConfig = MutableStateFlow(OptimizerConfig(heroCatalogId = "hero_ran"))
    val optimizerConfig: StateFlow<OptimizerConfig> = _optimizerConfig.asStateFlow()

    private val _optimizerProgress = MutableStateFlow(OptimizerProgress())
    val optimizerProgress: StateFlow<OptimizerProgress> = _optimizerProgress.asStateFlow()

    private val _batchOptimizeStatus = MutableStateFlow<String?>(null)
    val batchOptimizeStatus: StateFlow<String?> = _batchOptimizeStatus.asStateFlow()

    private val _buildAiState = MutableStateFlow<BuildAiUiState>(BuildAiUiState.Idle)
    val buildAiState: StateFlow<BuildAiUiState> = _buildAiState.asStateFlow()

    private val _gearScanState = MutableStateFlow<GearScanUiState>(GearScanUiState.Idle)
    val gearScanState: StateFlow<GearScanUiState> = _gearScanState.asStateFlow()

    private val _simulatorState = MutableStateFlow(SimulatorState())
    val simulatorState: StateFlow<SimulatorState> = _simulatorState.asStateFlow()

    private val _comparisonPair = MutableStateFlow<Pair<SavedBuild?, SavedBuild?>>(null to null)
    val comparisonPair: StateFlow<Pair<SavedBuild?, SavedBuild?>> = _comparisonPair.asStateFlow()

    private val _importResult = MutableStateFlow<ImportValidationResult?>(null)
    val importResult: StateFlow<ImportValidationResult?> = _importResult.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private var optimizerJob: Job? = null

    init {
        viewModelScope.launch {
            accountRepo.ensureSeeded()
            launch { heroImageRepo.loadOrRefresh() }
            // Initialize simulator with Ran's current gear once seeded
            withTimeoutOrNull(1500L) {
                gearList.first { it.isNotEmpty() }
            }
            loadSimulatorForHero("hero_ran")
        }
    }

    // --- Preferences & Profiles ---
    fun refreshHeroCatalog() {
        viewModelScope.launch {
            heroImageRepo.loadOrRefresh()
            _snackbarMessage.tryEmit("Catálogo atualizado: ${E7Catalog.heroes.size} heróis carregados.")
        }
    }

    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(lang) }
    fun setAccentTheme(theme: AccentTheme) = viewModelScope.launch { prefsRepo.setAccentTheme(theme) }
    fun setOnboardingCompleted(completed: Boolean) = viewModelScope.launch { prefsRepo.setOnboardingCompleted(completed) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setNotificationsEnabled(enabled) }
    fun setActiveProfile(profileId: String) = viewModelScope.launch { prefsRepo.setActiveProfileId(profileId) }

    fun createProfile(name: String, server: String, seedStarter: Boolean) {
        viewModelScope.launch {
            val newId = accountRepo.createProfile(name, server, seedStarter)
            prefsRepo.setActiveProfileId(newId)
            _snackbarMessage.tryEmit("Perfil '$name' criado.")
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            val remaining = profiles.value.filter { it.id != profileId }
            if (remaining.isNotEmpty()) {
                if (preferences.value.activeProfileId == profileId) {
                    prefsRepo.setActiveProfileId(remaining.first().id)
                }
                accountRepo.deleteProfile(profileId)
                _snackbarMessage.tryEmit("Perfil removido.")
            }
        }
    }

    // --- Heroes ---
    fun toggleHeroFavorite(hero: AccountHero) = viewModelScope.launch {
        accountRepo.toggleHeroFavorite(hero)
    }

    fun registerHero(heroCatalogId: String) = viewModelScope.launch {
        accountRepo.registerHeroToAccount(preferences.value.activeProfileId, heroCatalogId)
        _snackbarMessage.tryEmit("Herói adicionado à conta.")
    }

    fun updateHeroArtifact(hero: AccountHero, artifactId: String?, level: Int) = viewModelScope.launch {
        accountRepo.updateHeroArtifact(hero, artifactId, level)
    }

    // --- Gear Management ---
    fun toggleGearLock(piece: GearPiece) = viewModelScope.launch {
        accountRepo.toggleGearLock(piece)
    }

    fun saveGearPiece(piece: GearPiece) = viewModelScope.launch {
        val profileId = preferences.value.activeProfileId
        piece.equippedHeroId?.let { heroId ->
            accountRepo.registerHeroToAccount(profileId, heroId)
        }
        val withProfile = piece.copy(profileId = profileId)
        accountRepo.upsertGearPiece(withProfile)
        _snackbarMessage.tryEmit("Equipamento salvo.")
    }

    fun scanGearFromUri(uri: Uri) {
        viewModelScope.launch {
            _gearScanState.value = GearScanUiState.Scanning
            try {
                val draft = gearScannerRepo.scanGearScreenshot(getApplication(), uri)
                _gearScanState.value = GearScanUiState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gear scan timed out", e)
                _gearScanState.value = GearScanUiState.Error("A leitura do print expirou após 60 segundos. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gear scan failed", e)
                val rawMsg = e.localizedMessage ?: "Não foi possível ler o print do equipamento."
                val msg = if (rawMsg.contains("Default FirebaseApp is not initialized", ignoreCase = true)) {
                    "Firebase não inicializado neste APK: confirme que o arquivo app/google-services.json foi enviado ao GitHub antes de gerar o APK.\n($rawMsg)"
                } else {
                    rawMsg
                }
                _gearScanState.value = GearScanUiState.Error(msg)
            }
        }
    }

    fun resetGearScan() {
        _gearScanState.value = GearScanUiState.Idle
    }

    fun deleteGearPieces(ids: List<String>) = viewModelScope.launch {
        accountRepo.deleteGearPieces(ids)
        _snackbarMessage.tryEmit("${ids.size} equipamento(s) descartado(s).")
    }

    // --- Optimizer ---
    fun updateOptimizerConfig(transform: (OptimizerConfig) -> OptimizerConfig) {
        _optimizerConfig.update(transform)
    }

    fun selectHeroForOptimizer(heroCatalogId: String) {
        val accountHero = accountHeroes.value.find { it.heroCatalogId == heroCatalogId }
        val heroCat = E7Catalog.heroById(heroCatalogId)
        val recommendedSet = heroCat?.recommendedSets?.firstOrNull()
        val p4 = recommendedSet?.firstOrNull { it.piecesRequired == 4 }
        val p2 = recommendedSet?.firstOrNull { it.piecesRequired == 2 }
        _optimizerConfig.value = OptimizerConfig(
            heroCatalogId = heroCatalogId,
            requiredFourPieceSet = p4,
            requiredTwoPieceSet = p2,
            artifactId = accountHero?.artifactId ?: heroCat?.recommendedArtifactIds?.firstOrNull(),
            artifactLevel = accountHero?.artifactLevel ?: 24
        )
    }

    fun startOptimization() {
        val cfg = _optimizerConfig.value
        val hero = E7Catalog.heroById(cfg.heroCatalogId) ?: return
        val allGear = gearList.value
        val currentEquipped = allGear.filter { it.equippedHeroId == hero.id }.associateBy { it.slot }
        val artifact = E7Catalog.artifactById(cfg.artifactId)

        optimizerJob?.cancel()
        optimizerJob = viewModelScope.launch {
            try {
                optimizerEngine.optimize(hero, allGear, cfg, currentEquipped, artifact)
                    .collect { progress ->
                        _optimizerProgress.value = progress
                        if (progress.status == OptimizerStatus.COMPLETED && progress.results.isNotEmpty()) {
                            val top = progress.results.first()
                            accountRepo.recordOptimization(
                                profileId = preferences.value.activeProfileId,
                                heroCatalogId = hero.id,
                                combos = progress.combinationsAnalyzed,
                                durationMs = progress.elapsedMs,
                                bestScore = top.buildScore,
                                bestSpeed = top.finalStats.spd
                            )
                        }
                    }
            } catch (_: CancellationException) {
                _optimizerProgress.update {
                    it.copy(
                        status = OptimizerStatus.CANCELLED,
                        statusMessage = "Otimização interrompida pelo usuário."
                    )
                }
            }
        }
    }

    fun cancelOptimization() {
        optimizerJob?.cancel()
    }

    fun optimizeAllAccountHeroes() {
        viewModelScope.launch {
            val heroes = accountHeroes.value
            if (heroes.isEmpty()) return@launch
            _batchOptimizeStatus.value = "Otimizando ${heroes.size} heróis em lote..."
            var optimizedCount = 0
            val allGear = gearList.value
            val usedGearIds = mutableSetOf<String>()

            for (ah in heroes) {
                val cat = E7Catalog.heroById(ah.heroCatalogId) ?: continue
                val availableGear = allGear.filter { it.id !in usedGearIds }
                val cfg = OptimizerConfig(
                    heroCatalogId = cat.id,
                    artifactId = ah.artifactId,
                    artifactLevel = ah.artifactLevel,
                    maxResults = 1
                )
                val finalProgress = optimizerEngine.optimize(
                    hero = cat,
                    allGear = availableGear,
                    config = cfg,
                    currentEquipped = emptyMap(),
                    artifact = E7Catalog.artifactById(ah.artifactId)
                ).lastOrNull()

                val best = finalProgress?.results?.firstOrNull()
                if (best != null) {
                    usedGearIds.addAll(best.gearBySlot.values.map { it.id })
                    accountRepo.saveBuild(
                        SavedBuild(
                            id = "batch_${cat.id}_${System.currentTimeMillis()}",
                            profileId = preferences.value.activeProfileId,
                            name = "${cat.name} (Batch Auto)",
                            heroCatalogId = cat.id,
                            weaponId = best.gearBySlot[GearSlot.WEAPON]?.id,
                            helmetId = best.gearBySlot[GearSlot.HELMET]?.id,
                            armorId = best.gearBySlot[GearSlot.ARMOR]?.id,
                            necklaceId = best.gearBySlot[GearSlot.NECKLACE]?.id,
                            ringId = best.gearBySlot[GearSlot.RING]?.id,
                            bootsId = best.gearBySlot[GearSlot.BOOTS]?.id,
                            artifactId = ah.artifactId,
                            artifactLevel = ah.artifactLevel,
                            objective = BuildObjective.RTA,
                            finalStats = best.finalStats,
                            buildScore = best.buildScore,
                            notes = "Gerada pelo modo Otimizar Todos sem conflito de peças.",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    optimizedCount++
                }
            }
            _batchOptimizeStatus.value = "Lote concluído: $optimizedCount builds salvas sem conflito de peças."
            _snackbarMessage.tryEmit("Otimização em lote finalizada ($optimizedCount builds).")
        }
    }

    fun clearBatchStatus() {
        _batchOptimizeStatus.value = null
    }

    fun equipOptimizationResult(heroCatalogId: String, gearBySlot: Map<GearSlot, GearPiece>) {
        viewModelScope.launch {
            accountRepo.equipBuildToHero(preferences.value.activeProfileId, heroCatalogId, gearBySlot)
            _snackbarMessage.tryEmit("Equipamentos aplicados em ${E7Catalog.heroById(heroCatalogId)?.name ?: heroCatalogId}.")
        }
    }

    fun saveOptimizationResultAsBuild(
        name: String,
        heroCatalogId: String,
        result: OptimizationResultItem,
        objective: BuildObjective,
        artifactId: String?,
        artifactLevel: Int,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val build = SavedBuild(
                id = "build_${UUID.randomUUID().toString().take(8)}",
                profileId = preferences.value.activeProfileId,
                name = name.ifBlank { "${E7Catalog.heroById(heroCatalogId)?.name ?: "Hero"} Build" },
                heroCatalogId = heroCatalogId,
                weaponId = result.gearBySlot[GearSlot.WEAPON]?.id,
                helmetId = result.gearBySlot[GearSlot.HELMET]?.id,
                armorId = result.gearBySlot[GearSlot.ARMOR]?.id,
                necklaceId = result.gearBySlot[GearSlot.NECKLACE]?.id,
                ringId = result.gearBySlot[GearSlot.RING]?.id,
                bootsId = result.gearBySlot[GearSlot.BOOTS]?.id,
                artifactId = artifactId,
                artifactLevel = artifactLevel,
                objective = objective,
                finalStats = result.finalStats,
                buildScore = result.buildScore,
                notes = notes.ifBlank { result.recommendationReason },
                createdAt = System.currentTimeMillis()
            )
            accountRepo.saveBuild(build)
            _snackbarMessage.tryEmit("Build '${build.name}' salva!")
        }
    }

    // --- Saved Builds & Comparison ---
    fun saveOrUpdateBuild(build: SavedBuild) = viewModelScope.launch {
        accountRepo.saveBuild(build)
        _snackbarMessage.tryEmit("Build salva.")
    }

    fun duplicateBuild(build: SavedBuild) = viewModelScope.launch {
        accountRepo.saveBuild(
            build.copy(
                id = "build_${UUID.randomUUID().toString().take(8)}",
                name = "${build.name} (Cópia)",
                createdAt = System.currentTimeMillis()
            )
        )
        _snackbarMessage.tryEmit("Build duplicada.")
    }

    fun deleteBuild(buildId: String) = viewModelScope.launch {
        accountRepo.deleteSavedBuild(buildId)
        _snackbarMessage.tryEmit("Build excluída.")
    }

    fun setComparisonBuilds(first: SavedBuild?, second: SavedBuild?) {
        _comparisonPair.value = first to second
    }

    fun compareOptimizationWithCurrent(heroCatalogId: String, result: OptimizationResultItem) {
        val currentGear = gearList.value.filter { it.equippedHeroId == heroCatalogId }.associateBy { it.slot }
        val heroCat = E7Catalog.heroById(heroCatalogId) ?: return
        val accountHero = accountHeroes.value.find { it.heroCatalogId == heroCatalogId }
        val art = E7Catalog.artifactById(accountHero?.artifactId)
        val artLvl = accountHero?.artifactLevel ?: 15
        val currentStats = EpicSevenRules.calculateHeroStats(heroCat, currentGear.values, art, artLvl)

        val currentVirtual = SavedBuild(
            id = "virtual_current",
            profileId = preferences.value.activeProfileId,
            name = "${heroCat.name} (Atual)",
            heroCatalogId = heroCatalogId,
            weaponId = currentGear[GearSlot.WEAPON]?.id,
            helmetId = currentGear[GearSlot.HELMET]?.id,
            armorId = currentGear[GearSlot.ARMOR]?.id,
            necklaceId = currentGear[GearSlot.NECKLACE]?.id,
            ringId = currentGear[GearSlot.RING]?.id,
            bootsId = currentGear[GearSlot.BOOTS]?.id,
            artifactId = accountHero?.artifactId,
            artifactLevel = artLvl,
            objective = _optimizerConfig.value.objective,
            finalStats = currentStats,
            buildScore = currentStats.totalGearScore,
            notes = "Build equipada atualmente",
            createdAt = System.currentTimeMillis()
        )
        val optimizedVirtual = SavedBuild(
            id = "virtual_opt",
            profileId = preferences.value.activeProfileId,
            name = "${heroCat.name} (Otimizada #${result.rank})",
            heroCatalogId = heroCatalogId,
            weaponId = result.gearBySlot[GearSlot.WEAPON]?.id,
            helmetId = result.gearBySlot[GearSlot.HELMET]?.id,
            armorId = result.gearBySlot[GearSlot.ARMOR]?.id,
            necklaceId = result.gearBySlot[GearSlot.NECKLACE]?.id,
            ringId = result.gearBySlot[GearSlot.RING]?.id,
            bootsId = result.gearBySlot[GearSlot.BOOTS]?.id,
            artifactId = _optimizerConfig.value.artifactId,
            artifactLevel = _optimizerConfig.value.artifactLevel,
            objective = _optimizerConfig.value.objective,
            finalStats = result.finalStats,
            buildScore = result.buildScore,
            notes = result.recommendationReason,
            createdAt = System.currentTimeMillis()
        )
        _comparisonPair.value = currentVirtual to optimizedVirtual
    }

    // --- Build AI (Firebase AI Logic Gemini) ---
    fun runBuildAi(heroCatalogId: String, objective: BuildObjective) {
        val hero = E7Catalog.heroById(heroCatalogId) ?: return
        val allGear = gearList.value
        val currentGear = allGear.filter { it.equippedHeroId == heroCatalogId }.associateBy { it.slot }
        val accountHero = accountHeroes.value.find { it.heroCatalogId == heroCatalogId }
        val artifact = E7Catalog.artifactById(accountHero?.artifactId)
        val artLevel = accountHero?.artifactLevel ?: 15
        val langCode = preferences.value.language.code

        viewModelScope.launch {
            _buildAiState.value = BuildAiUiState.Loading
            try {
                val recommendation = buildAiRepo.analyzeAndRecommendBuild(
                    hero = hero,
                    objective = objective,
                    accountGear = allGear,
                    currentEquipped = currentGear,
                    currentArtifact = artifact,
                    currentArtifactLevel = artLevel,
                    languageCode = langCode
                )
                _buildAiState.value = BuildAiUiState.Success(recommendation)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Build AI timed out", e)
                _buildAiState.value = BuildAiUiState.Error("A análise da Build AI expirou após 60 segundos. Verifique sua conexão e tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Build AI failed", e)
                val rawMsg = e.localizedMessage ?: "Falha na comunicação com Build AI."
                val msg = if (rawMsg.contains("Default FirebaseApp is not initialized", ignoreCase = true)) {
                    "Firebase não inicializado neste APK: confirme que o arquivo app/google-services.json foi enviado ao GitHub antes de gerar o APK.\n($rawMsg)"
                } else {
                    rawMsg
                }
                _buildAiState.value = BuildAiUiState.Error(msg)
            }
        }
    }

    fun resetBuildAi() {
        _buildAiState.value = BuildAiUiState.Idle
    }

    // --- Equipment Simulator (Non-destructive sandbox) ---
    fun loadSimulatorForHero(heroCatalogId: String) {
        val hero = E7Catalog.heroById(heroCatalogId) ?: return
        val accountHero = accountHeroes.value.find { it.heroCatalogId == heroCatalogId }
        val equipped = gearList.value.filter { it.equippedHeroId == heroCatalogId }.associateBy { it.slot }
        val artId = accountHero?.artifactId ?: hero.recommendedArtifactIds.firstOrNull()
        val artLvl = accountHero?.artifactLevel ?: 24
        val art = E7Catalog.artifactById(artId)
        val baseline = EpicSevenRules.calculateHeroStats(hero, equipped.values, art, artLvl)
        _simulatorState.value = SimulatorState(
            heroCatalogId = heroCatalogId,
            artifactId = artId,
            artifactLevel = artLvl,
            simulatedSlots = equipped,
            baselineStats = baseline,
            simulatedStats = baseline
        )
    }

    fun updateSimulatorPiece(slot: GearSlot, piece: GearPiece) {
        val current = _simulatorState.value
        val updatedSlots = current.simulatedSlots.toMutableMap().apply { put(slot, piece) }
        recalculateSimulator(current.copy(simulatedSlots = updatedSlots))
    }

    fun updateSimulatorArtifact(artifactId: String?, level: Int) {
        val current = _simulatorState.value
        recalculateSimulator(current.copy(artifactId = artifactId, artifactLevel = level.coerceIn(0, 30)))
    }

    fun resetSimulator() {
        loadSimulatorForHero(_simulatorState.value.heroCatalogId)
    }

    private fun recalculateSimulator(state: SimulatorState) {
        val hero = E7Catalog.heroById(state.heroCatalogId) ?: return
        val art = E7Catalog.artifactById(state.artifactId)
        val calc = EpicSevenRules.calculateHeroStats(hero, state.simulatedSlots.values, art, state.artifactLevel)
        _simulatorState.value = state.copy(simulatedStats = calc)
    }

    // --- Account Import / Export ---
    fun importJson(rawJson: String, replaceExisting: Boolean) {
        viewModelScope.launch {
            val res = accountRepo.importFribbelsJson(preferences.value.activeProfileId, rawJson, replaceExisting)
            _importResult.value = res
            if (res.errors.isEmpty()) {
                _snackbarMessage.tryEmit("Importados ${res.gearPieces.size} itens e ${res.heroes.size} heróis.")
            }
        }
    }

    fun clearImportResult() {
        _importResult.value = null
    }

    suspend fun exportActiveProfileJson(): String {
        val activeId = preferences.value.activeProfileId
        val profile = profiles.value.find { it.id == activeId }
            ?: AccountProfile(activeId, "Heir Account", "Global", System.currentTimeMillis())
        return accountRepo.exportProfileJson(profile)
    }
}
