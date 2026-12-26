package com.hmmodz.quran

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quranDataStore by preferencesDataStore(name = "quran_local_settings")

@Entity(tableName = "favorite_reciters")
data class FavoriteEntity(@PrimaryKey val id: String, val name: String, val origin: String)

@Entity(tableName = "listening_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0,
    val reciterId: String,
    val reciterName: String,
    val surahNumber: Int,
    val surahName: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Dao
interface LocalDao {
    @Query("SELECT * FROM favorite_reciters ORDER BY name COLLATE NOCASE")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM listening_history ORDER BY playedAt DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(item: FavoriteEntity)

    @Query("DELETE FROM favorite_reciters WHERE id = :id")
    suspend fun removeFavorite(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_reciters WHERE id = :id)")
    suspend fun isFavorite(id: String): Boolean

    @Insert
    suspend fun addHistory(item: HistoryEntity)

    @Query("DELETE FROM listening_history")
    suspend fun clearHistory()

    @Query("DELETE FROM favorite_reciters")
    suspend fun clearFavorites()
}

@Database(entities = [FavoriteEntity::class, HistoryEntity::class], version = 1, exportSchema = false)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun dao(): LocalDao
    companion object {
        @Volatile private var INSTANCE: QuranDatabase? = null
        fun get(context: Context): QuranDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context, QuranDatabase::class.java, "quran_offline.db").build().also { INSTANCE = it }
        }
    }
}

data class LocalProfile(val username: String = "", val onboardingComplete: Boolean = false)

class LocalStore(context: Context) {
    private val appContext = context.applicationContext
    private val dao = QuranDatabase.get(appContext).dao()
    private object Keys {
        val username = stringPreferencesKey("listener_username")
        val onboarded = booleanPreferencesKey("onboarding_complete")
    }

    val profile: Flow<LocalProfile> = appContext.quranDataStore.data.map {
        LocalProfile(it[Keys.username] ?: "", it[Keys.onboarded] ?: false)
    }
    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()

    suspend fun saveProfile(username: String, complete: Boolean) {
        appContext.quranDataStore.edit {
            it[Keys.username] = username
            it[Keys.onboarded] = complete
        }
    }

    suspend fun toggleFavorite(reciter: Reciter) {
        if (dao.isFavorite(reciter.id)) dao.removeFavorite(reciter.id)
        else dao.addFavorite(FavoriteEntity(reciter.id, reciter.name, reciter.origin))
    }

    suspend fun addHistory(reciter: Reciter, surah: Surah) {
        dao.addHistory(HistoryEntity(reciterId = reciter.id, reciterName = reciter.name, surahNumber = surah.number, surahName = surah.name))
    }

    suspend fun clearLibrary() {
        dao.clearHistory()
        dao.clearFavorites()
    }
}
