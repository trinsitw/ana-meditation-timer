package com.cannygrind.ana

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.cannygrind.ana.core.PendingSit
import com.cannygrind.ana.core.Sit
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

/** A deleted sit's id, kept so sync (Stage 5) deletes it everywhere and never brings it back. */
@Entity(tableName = "deleted")
data class DeletedEntity(@PrimaryKey val id: String, val atMs: Long)

fun PendingSit.toEntity() = SitEntity(id, startWallMs, zone, plannedSec, actualSec)
fun Sit.toEntity() = SitEntity(id, startWallMs, zone, plannedSec, actualSec)
fun SitEntity.toSit() = Sit(id, startWallMs, zone, plannedSec, actualSec)

@Dao
abstract class SitDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertRow(sit: SitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun mark(d: DeletedEntity)

    @Query("DELETE FROM sits WHERE id = :id")
    protected abstract suspend fun deleteRow(id: String)

    @Query("SELECT COUNT(*) FROM deleted WHERE id = :id")
    protected abstract suspend fun isDeleted(id: String): Int

    /** Adds a sit, unless it is already there or was deleted. */
    @Transaction
    open suspend fun insert(sit: SitEntity) { if (isDeleted(sit.id) == 0) insertRow(sit) }

    /** Deletes a sit and leaves a marker for sync. */
    @Transaction
    open suspend fun delete(id: String, atMs: Long) { deleteRow(id); mark(DeletedEntity(id, atMs)) }

    @Query("DELETE FROM sits")
    protected abstract suspend fun deleteAllSits()

    @Query("DELETE FROM deleted")
    protected abstract suspend fun deleteAllMarkers()

    /** Delete all history (design 3.9): every sit and every marker; sync starts a new logbook from `resetAt` (Stage 5). */
    @Transaction
    open suspend fun deleteAll() { deleteAllSits(); deleteAllMarkers() }

    @Query("SELECT * FROM sits ORDER BY startWallMs DESC")
    abstract fun all(): Flow<List<SitEntity>>

    @Query("SELECT * FROM sits")
    abstract suspend fun allOnce(): List<SitEntity>

    @Query("SELECT * FROM deleted")
    abstract suspend fun markers(): List<DeletedEntity>

    /** After a sync: this phone holds exactly what was merged. */
    @Transaction
    open suspend fun replaceAll(sits: List<SitEntity>, markers: Map<String, Long>) {
        deleteAllSits(); deleteAllMarkers()
        sits.forEach { insertRow(it) }
        markers.forEach { (id, at) -> mark(DeletedEntity(id, at)) }
    }

    @Query("SELECT id FROM deleted")
    abstract suspend fun deletedIds(): List<String>
}

@Database(entities = [SitEntity::class, DeletedEntity::class], version = 2, exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)])
abstract class AnaDb : RoomDatabase() {
    abstract fun sits(): SitDao

    companion object {
        @Volatile private var instance: AnaDb? = null
        fun get(context: Context): AnaDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AnaDb::class.java, "ana.db").build().also { instance = it }
        }
    }
}
