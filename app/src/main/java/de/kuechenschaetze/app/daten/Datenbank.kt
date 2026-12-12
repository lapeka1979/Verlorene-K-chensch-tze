package de.kuechenschaetze.app.daten

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "rezepte")
data class Rezept(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titel: String,
    val kategorie: String = "",
    val herkunft: String = "",
    val portionen: Int = 4,
    val zubereitung: String = "",
    val notiz: String = "",
    /** Geschützte Originale lassen sich nur nach doppelter Bestätigung ändern oder löschen. */
    val istOriginal: Boolean = true,
    val erstellt: Long = System.currentTimeMillis(),
    val geaendert: Long = System.currentTimeMillis(),
    /** Weltweit eindeutige Kennung: erkennt dasselbe Rezept beim Import und beim Abgleich wieder. */
    @ColumnInfo(defaultValue = "")
    val uid: String = UUID.randomUUID().toString(),
    /** Back- oder Gartemperatur als Text, z. B. „180 °C Umluft“. */
    @ColumnInfo(defaultValue = "")
    val temperatur: String = "",
    /** Back- oder Garzeit als Text, z. B. „45 Min.“ (später für einen Kurzzeitwecker nutzbar). */
    @ColumnInfo(defaultValue = "")
    val garzeit: String = "",
)

@Entity(
    tableName = "zutaten",
    foreignKeys = [
        ForeignKey(
            entity = Rezept::class,
            parentColumns = ["id"],
            childColumns = ["rezeptId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("rezeptId")],
)
data class Zutat(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rezeptId: Long = 0,
    val position: Int = 0,
    /** Als Zahl gespeichert, damit der Zutatenrechner später umrechnen kann. */
    val menge: Double? = null,
    val einheit: String = "",
    val name: String,
    /** Zwischenüberschrift wie „Für den Boden“ statt einer Zutat (dann steht der Text in [name]). */
    @ColumnInfo(defaultValue = "0")
    val istUeberschrift: Boolean = false,
)

data class RezeptMitZutaten(
    @Embedded val rezept: Rezept,
    @Relation(parentColumn = "id", entityColumn = "rezeptId")
    val zutaten: List<Zutat>,
)

@Dao
abstract class RezeptDao {
    @Query("SELECT * FROM rezepte ORDER BY kategorie COLLATE NOCASE, titel COLLATE NOCASE")
    abstract fun alleRezepte(): Flow<List<Rezept>>

    @Transaction
    @Query("SELECT * FROM rezepte WHERE id = :id")
    abstract fun beobachteRezept(id: Long): Flow<RezeptMitZutaten?>

    @Transaction
    @Query("SELECT * FROM rezepte WHERE id = :id")
    abstract suspend fun ladeRezept(id: Long): RezeptMitZutaten?

    @Transaction
    @Query("SELECT * FROM rezepte ORDER BY kategorie COLLATE NOCASE, titel COLLATE NOCASE")
    abstract suspend fun alleMitZutaten(): List<RezeptMitZutaten>

    @Transaction
    @Query("SELECT * FROM rezepte WHERE uid = :uid LIMIT 1")
    abstract suspend fun nachUid(uid: String): RezeptMitZutaten?

    @Insert
    abstract suspend fun rezeptEinfuegen(rezept: Rezept): Long

    @Update
    abstract suspend fun rezeptAktualisieren(rezept: Rezept)

    @Insert
    abstract suspend fun zutatenEinfuegen(zutaten: List<Zutat>)

    @Query("DELETE FROM zutaten WHERE rezeptId = :rezeptId")
    abstract suspend fun zutatenLoeschen(rezeptId: Long)

    @Query("DELETE FROM rezepte WHERE id = :id")
    abstract suspend fun rezeptLoeschen(id: Long)

    /** Speichert Rezept und Zutaten in einem Rutsch. Gibt die ID des Rezepts zurück. */
    @Transaction
    open suspend fun speichern(rezept: Rezept, zutaten: List<Zutat>): Long {
        val id = if (rezept.id == 0L) {
            rezeptEinfuegen(rezept)
        } else {
            rezeptAktualisieren(rezept)
            rezept.id
        }
        zutatenLoeschen(id)
        zutatenEinfuegen(zutaten.mapIndexed { i, z -> z.copy(id = 0, rezeptId = id, position = i) })
        return id
    }

    @Transaction
    open suspend fun loeschen(id: Long) {
        zutatenLoeschen(id)
        rezeptLoeschen(id)
    }
}

@Database(entities = [Rezept::class, Zutat::class], version = 4, exportSchema = false)
abstract class KuechenDatenbank : RoomDatabase() {
    abstract fun rezepte(): RezeptDao

    companion object {
        @Volatile
        private var instanz: KuechenDatenbank? = null

        fun get(context: Context): KuechenDatenbank =
            instanz ?: synchronized(this) {
                instanz ?: Room.databaseBuilder(
                    context.applicationContext,
                    KuechenDatenbank::class.java,
                    "kuechenschaetze.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instanz = it }
            }
    }
}

/** Version 2: jede Rezeptzeile bekommt eine eindeutige Kennung (uid). Vorhandene Rezepte bleiben erhalten. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE rezepte ADD COLUMN uid TEXT NOT NULL DEFAULT ''")
        db.execSQL("UPDATE rezepte SET uid = lower(hex(randomblob(16))) WHERE uid = ''")
    }
}

/** Version 3: Zutatenzeilen können Zwischenüberschriften sein. Vorhandene Zeilen bleiben normale Zutaten. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE zutaten ADD COLUMN istUeberschrift INTEGER NOT NULL DEFAULT 0")
    }
}

/** Version 4: Back-/Gartemperatur und -zeit. Vorhandene Rezepte bekommen leere Angaben. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE rezepte ADD COLUMN temperatur TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE rezepte ADD COLUMN garzeit TEXT NOT NULL DEFAULT ''")
    }
}
