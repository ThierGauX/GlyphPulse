package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WallpaperPresetDao {

    @Query("SELECT * FROM wallpaper_presets ORDER BY isBuiltIn ASC, createdAt DESC")
    fun observeAllPresets(): Flow<List<WallpaperPresetEntity>>

    @Query("SELECT COUNT(*) FROM wallpaper_presets")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: WallpaperPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<WallpaperPresetEntity>)

    @Query("DELETE FROM wallpaper_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
