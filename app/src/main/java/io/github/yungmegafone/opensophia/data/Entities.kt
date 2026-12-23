package io.github.yungmegafone.opensophia.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class MatchType { ADDRESS, NAME, KEYWORD }

@Entity(tableName = "watches")
data class WatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val matchType: MatchType,
    val audioAlert: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "observations_log")
data class ObservationEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val address: String,
    val name: String?,
    val vendor: String?,
    val category: String,
    val firstSeen: Long,
    val lastSeen: Long
)

class Converters {
    @TypeConverter fun toMatchType(value: String): MatchType = MatchType.valueOf(value)
    @TypeConverter fun fromMatchType(value: MatchType): String = value.name
}
