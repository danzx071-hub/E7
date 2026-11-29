package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountProfileDao {
    @Query("SELECT * FROM account_profiles ORDER BY createdAt ASC")
    fun observeProfiles(): Flow<List<AccountProfileEntity>>

    @Query("SELECT * FROM account_profiles ORDER BY createdAt ASC")
    suspend fun getProfilesOnce(): List<AccountProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: AccountProfileEntity)

    @Query("DELETE FROM account_profiles WHERE id = :id")
    suspend fun deleteProfile(id: String)
}

@Dao
interface GearDao {
    @Query("SELECT * FROM gear_pieces WHERE profileId = :profileId")
    fun observeGearForProfile(profileId: String): Flow<List<GearPieceEntity>>

    @Query("SELECT * FROM gear_pieces WHERE profileId = :profileId")
    suspend fun getGearOnce(profileId: String): List<GearPieceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGear(gear: GearPieceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllGear(gear: List<GearPieceEntity>)

    @Query("DELETE FROM gear_pieces WHERE id IN (:ids)")
    suspend fun deleteGearByIds(ids: List<String>)

    @Query("DELETE FROM gear_pieces WHERE profileId = :profileId")
    suspend fun deleteGearForProfile(profileId: String)

    @Query("UPDATE gear_pieces SET equippedHeroId = NULL WHERE profileId = :profileId AND equippedHeroId = :heroCatalogId")
    suspend fun unequipHeroGear(profileId: String, heroCatalogId: String)
}

@Dao
interface AccountHeroDao {
    @Query("SELECT * FROM account_heroes WHERE profileId = :profileId")
    fun observeHeroesForProfile(profileId: String): Flow<List<AccountHeroEntity>>

    @Query("SELECT * FROM account_heroes WHERE profileId = :profileId")
    suspend fun getHeroesOnce(profileId: String): List<AccountHeroEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHero(hero: AccountHeroEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllHeroes(heroes: List<AccountHeroEntity>)

    @Query("DELETE FROM account_heroes WHERE profileId = :profileId")
    suspend fun deleteHeroesForProfile(profileId: String)
}

@Dao
interface SavedBuildDao {
    @Query("SELECT * FROM saved_builds WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeBuildsForProfile(profileId: String): Flow<List<SavedBuildEntity>>

    @Query("SELECT * FROM saved_builds WHERE profileId = :profileId ORDER BY createdAt DESC")
    suspend fun getBuildsOnce(profileId: String): List<SavedBuildEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBuild(build: SavedBuildEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllBuilds(builds: List<SavedBuildEntity>)

    @Query("DELETE FROM saved_builds WHERE id = :buildId")
    suspend fun deleteBuildById(buildId: String)

    @Query("DELETE FROM saved_builds WHERE profileId = :profileId")
    suspend fun deleteBuildsForProfile(profileId: String)
}

@Dao
interface OptimizationHistoryDao {
    @Query("SELECT * FROM optimization_history WHERE profileId = :profileId ORDER BY timestamp DESC")
    fun observeHistory(profileId: String): Flow<List<OptimizationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: OptimizationHistoryEntity)

    @Query("DELETE FROM optimization_history WHERE profileId = :profileId")
    suspend fun deleteHistoryForProfile(profileId: String)
}
