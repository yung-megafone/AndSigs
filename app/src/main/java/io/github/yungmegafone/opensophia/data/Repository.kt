package io.github.yungmegafone.opensophia.data

import io.github.yungmegafone.opensophia.model.Observation

class Repository(
    private val watchDao: WatchDao,
    private val observationDao: ObservationDao
) {
    val watches = watchDao.watches()

    suspend fun addWatch(pattern: String, matchType: MatchType, audioAlert: Boolean): Long =
        watchDao.insert(
            WatchEntity(pattern = pattern.trim(), matchType = matchType, audioAlert = audioAlert)
        )

    suspend fun removeWatch(watch: WatchEntity) = watchDao.delete(watch)

    /** True if [obs] satisfies [watch] (case-insensitive substring match). */
    fun matches(obs: Observation, watch: WatchEntity): Boolean {
        val needle = watch.pattern.trim().lowercase()
        if (needle.isEmpty()) return false
        return when (watch.matchType) {
            MatchType.ADDRESS -> obs.address.lowercase().contains(needle)
            MatchType.NAME -> (obs.name ?: "").lowercase().contains(needle)
            MatchType.KEYWORD -> {
                val hay = "${obs.name ?: ""} ${obs.vendor ?: ""} ${obs.category.label}".lowercase()
                hay.contains(needle)
            }
        }
    }
}
