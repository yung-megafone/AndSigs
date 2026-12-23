package io.github.yungmegafone.opensophia.classify

/**
 * Bluetooth SIG assigned company identifiers (little-endian 16-bit) seen in BLE
 * manufacturer-specific data. SEED ONLY — for production, ship the full assigned-numbers
 * list as an asset and load it once on first run:
 *   https://www.bluetooth.com/specifications/assigned-numbers/
 */
object CompanyIds {
    private val MAP: Map<Int, String> = mapOf(
        0x004C to "Apple, Inc.",
        0x0006 to "Microsoft",
        0x0075 to "Samsung Electronics",
        0x00E0 to "Google",
        0x0171 to "Amazon.com Services",
        0x0157 to "Huami (Amazfit)"
    )

    fun lookup(companyId: Int): String? = MAP[companyId]
}
