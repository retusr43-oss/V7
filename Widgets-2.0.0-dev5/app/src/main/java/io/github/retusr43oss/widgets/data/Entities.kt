package io.github.retusr43oss.widgets.data

import androidx.room.*

@Entity(tableName = "lessons", indices = [Index(value=["dayOfWeek","position"], unique=true)])
data class LessonEntity(@PrimaryKey(autoGenerate=true) val id: Long=0, val dayOfWeek:Int, val position:Int, val title:String, val room:String="", val start:String, val end:String, val breakAfter:Int=10, val kind:String="LESSON")

@Entity(tableName = "subjects")
data class SubjectEntity(@PrimaryKey @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName="profile")
data class ProfileEntity(@PrimaryKey val id:Int=1, val role:String="STUDENT", val name:String="", val grade:String="", val classLetter:String="", val course:String="", val groupName:String="", val school:String="")

@Dao interface LessonDao {
 @Query("SELECT * FROM lessons ORDER BY dayOfWeek, position") fun observeAll(): kotlinx.coroutines.flow.Flow<List<LessonEntity>>
 @Query("SELECT * FROM lessons ORDER BY dayOfWeek, position") suspend fun allOnce():List<LessonEntity>
 @Query("SELECT * FROM lessons WHERE dayOfWeek=:day ORDER BY position") suspend fun byDay(day:Int):List<LessonEntity>
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insert(item:LessonEntity):Long
 @Update suspend fun update(item:LessonEntity)
 @Query("SELECT * FROM lessons WHERE id=:id LIMIT 1") suspend fun byId(id:Long):LessonEntity?
 @Delete suspend fun delete(item:LessonEntity)
 @Query("DELETE FROM lessons WHERE dayOfWeek=:day") suspend fun clearDay(day:Int)
 @Query("UPDATE lessons SET position = -position - 1000 WHERE dayOfWeek=:day") suspend fun makePositionsTemporary(day:Int)
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insertAll(items:List<LessonEntity>)
 @Query("UPDATE lessons SET title = :newName WHERE title = :oldName COLLATE NOCASE") suspend fun renameSubject(oldName: String, newName: String): Int
 @Query("DELETE FROM lessons") suspend fun clearAll()
}
@Dao interface SubjectDao {
 @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE") fun observeAll(): kotlinx.coroutines.flow.Flow<List<SubjectEntity>>
 @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(item: SubjectEntity)
 @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<SubjectEntity>)
 @Query("DELETE FROM subjects") suspend fun clear()
 @Query("DELETE FROM subjects WHERE name = :name") suspend fun deleteByName(name: String)
 @Query("UPDATE OR IGNORE subjects SET name = :newName WHERE name = :oldName") suspend fun rename(oldName: String, newName: String): Int
}
@Dao interface ProfileDao {
 @Query("SELECT * FROM profile WHERE id=1") fun observe(): kotlinx.coroutines.flow.Flow<ProfileEntity?>
 @Query("SELECT * FROM profile WHERE id=1") suspend fun current():ProfileEntity?
 @Query("DELETE FROM profile") suspend fun clear()
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun save(profile:ProfileEntity)
}
@Database(entities=[LessonEntity::class,ProfileEntity::class,SubjectEntity::class], version=2, exportSchema=true)
abstract class WidgetsDatabase:RoomDatabase(){ abstract fun lessons():LessonDao; abstract fun profile():ProfileDao; abstract fun subjects():SubjectDao
 companion object { @Volatile private var INSTANCE:WidgetsDatabase?=null
 fun get(context:android.content.Context):WidgetsDatabase=INSTANCE?: synchronized(this){ INSTANCE?:Room.databaseBuilder(context.applicationContext,WidgetsDatabase::class.java,"widgets.db").addMigrations(MIGRATION_1_2).build().also{INSTANCE=it} }
 private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1,2) {
  override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) { db.execSQL("CREATE TABLE IF NOT EXISTS subjects (name TEXT NOT NULL COLLATE NOCASE, createdAt INTEGER NOT NULL, PRIMARY KEY(name))") }
 }
 }
}
