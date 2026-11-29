package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "account_profiles")
data class AccountProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val server: String,
    val createdAt: Long
)

@Entity(tableName = "gear_pieces")
data class GearPieceEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val slot: String,
    val gearSet: String,
    val rarity: String,
    val enhanceLevel: Int,
    val itemLevel: Int,
    val mainStatType: String,
    val mainStatValue: Double,
    val substatsJson: String,
    val locked: Boolean,
    val equippedHeroId: String?
)

@Entity(tableName = "account_heroes")
data class AccountHeroEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val heroCatalogId: String,
    val level: Int,
    val imprintText: String,
    val artifactId: String?,
    val artifactLevel: Int,
    val isFavorite: Boolean,
    val notes: String
)

@Entity(tableName = "saved_builds")
data class SavedBuildEntity(
    @PrimaryKey val id: String,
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
    val objective: String,
    val statsJson: String,
    val buildScore: Double,
    val notes: String,
    val createdAt: Long
)

@Entity(tableName = "optimization_history")
data class OptimizationHistoryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val heroCatalogId: String,
    val combinationsAnalyzed: Long,
    val durationMs: Long,
    val bestScore: Double,
    val bestSpeed: Int,
    val timestamp: Long
)
