package androidx.room

import kotlin.reflect.KClass

// The shared tables carry Room's annotations, which on Android generate the database. Here they are only labels:
// the same interfaces are filled in by hand over one JSON file (see com/example/a2/data/AppDatabase.kt).

annotation class Entity(
    val tableName: String = "",
    val primaryKeys: Array<String> = [],
    val foreignKeys: Array<ForeignKey> = [],
    val indices: Array<Index> = [],
)

annotation class PrimaryKey(val autoGenerate: Boolean = false)
annotation class ForeignKey(
    val entity: KClass<*>,
    val parentColumns: Array<String>,
    val childColumns: Array<String>,
    val onDelete: Int = 0,
) {
    companion object {
        const val CASCADE = 5
    }
}
annotation class Index(vararg val value: String, val unique: Boolean = false)
annotation class Dao
annotation class Query(val value: String)
annotation class Insert(val onConflict: Int = 0)
annotation class Update
annotation class Delete
annotation class Transaction
annotation class Embedded
annotation class Relation(val parentColumn: String, val entityColumn: String)

object OnConflictStrategy {
    const val REPLACE = 1
    const val IGNORE = 5
}
