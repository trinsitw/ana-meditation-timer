package com.cannygrind.ana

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
import com.cannygrind.ana.core.PendingSit
import kotlinx.coroutines.flow.Flow

/** A saved sit (design section 5): unique id, start (UTC epoch ms) with its time zone, planned and actual seconds. */
@Entity(tableName = "sits")
data class SitEntity(
    @PrimaryKey val id: String,
    val startWallMs: Long,
    val zone: String,
    val plannedSec: Int,
    val actualSec: Int,
)

fun PendingSit.toEntity() = SitEntity(id, startWallMs, zone, plannedSec, actualSec)

@Dao
interface SitDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(sit: SitEntity)

    @Query("SELECT * FROM sits ORDER BY startWallMs DESC")
    fun all(): Flow<List<SitEntity>>

    @Query("SELECT * FROM sits")
    suspend fun allOnce(): List<SitEntity>
}

@Database(entities = [SitEntity::class], version = 1, exportSchema = true)
abstract class AnaDb : RoomDatabase() {
    abstract fun sits(): SitDao

    companion object {
        @Volatile private var instance: AnaDb? = null
        fun get(context: Context): AnaDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AnaDb::class.java, "ana.db").build().also { instance = it }
        }
    }
}
