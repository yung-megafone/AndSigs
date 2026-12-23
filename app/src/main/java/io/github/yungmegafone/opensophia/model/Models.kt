package io.github.yungmegafone.opensophia.model

/** What radio produced the observation. */
enum class SignalKind { WIFI, BLE, BLUETOOTH_CLASSIC }

/**
 * Coarse category assigned by the [io.github.yungmegafone.opensophia.classify.Classifier].
 * This is the part worth curating — the categories and the rules that feed them are
 * where a passive-awareness tool earns its keep.
 */
enum class Category(val label: String) {
    INFRASTRUCTURE("Infrastructure"),
    VEHICLE("Connected Vehicle"),
    SURVEILLANCE("Surveillance"),
    DRONE("Drone / UAV"),
    FLEET("Fleet Equipment"),
    AUDIO("Audio / Wearable"),
    CONSUMER("Consumer Device"),
    UNKNOWN("Unknown")
}

/**
 * A single de-duplicated signal the phone can currently see. Keyed by [id]
 * ("WIFI:<bssid>" or "BLE:<mac>") so repeat sightings update one row.
 */
data class Observation(
    val id: String,
    val kind: SignalKind,
    val address: String,
    val name: String? = null,
    val rssi: Int = -127,
    val frequencyMhz: Int? = null,
    val vendor: String? = null,
    val category: Category = Category.UNKNOWN,
    val manufacturerData: String? = null,
    val randomizedMac: Boolean = false,
    val firstSeen: Long = System.currentTimeMillis(),
    val lastSeen: Long = System.currentTimeMillis()
)
