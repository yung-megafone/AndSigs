package io.github.yungmegafone.opensophia.classify

/**
 * MAC OUI (first 3 octets) -> organization. SEED ONLY. Load the full IEEE registry
 * for real coverage (~35k entries) — parse it from an asset on first launch:
 *   https://standards-oui.ieee.org/oui/oui.csv
 *
 * Note: this is only meaningful for globally-administered (non-randomized) MACs.
 */
object OuiDatabase {
    private val MAP: Map<String, String> = mapOf(
        "B827EB" to "Raspberry Pi Foundation",
        "DCA632" to "Raspberry Pi (Trading) Ltd",
        "00000C" to "Cisco Systems"
    )

    fun lookup(address: String): String? {
        val prefix = address.replace(":", "").replace("-", "").uppercase().take(6)
        if (prefix.length < 6) return null
        return MAP[prefix]
    }
}
