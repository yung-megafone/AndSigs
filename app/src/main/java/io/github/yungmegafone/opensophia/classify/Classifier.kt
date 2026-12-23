package io.github.yungmegafone.opensophia.classify

import io.github.yungmegafone.opensophia.model.Category

data class ClassificationResult(
    val vendor: String?,
    val category: Category,
    val randomizedMac: Boolean
)

/**
 * Turns a raw sighting into (vendor, category, randomized?). Vendor comes from the
 * BLE company id when present, else the MAC OUI (skipped for randomized MACs, where it
 * would be noise). Category comes from keyword rules over name + vendor — extend
 * [KEYWORD_RULES] with your own curation; that list is the real product.
 */
class Classifier {

    fun classify(
        address: String,
        name: String?,
        manufacturerData: ByteArray?
    ): ClassificationResult {
        val randomized = isRandomized(address)

        var vendor: String? = null
        if (manufacturerData != null && manufacturerData.size >= 2) {
            val companyId = (manufacturerData[0].toInt() and 0xFF) or
                ((manufacturerData[1].toInt() and 0xFF) shl 8)
            vendor = CompanyIds.lookup(companyId)
        }
        if (vendor == null && !randomized) {
            vendor = OuiDatabase.lookup(address)
        }

        return ClassificationResult(vendor, categorize(name, vendor), randomized)
    }

    /** Locally-administered bit (bit 1 of the first octet) ~= randomized MAC. */
    private fun isRandomized(address: String): Boolean {
        val firstOctet = address.replace(":", "").take(2).toIntOrNull(16) ?: return false
        return (firstOctet and 0x02) != 0
    }

    private fun categorize(name: String?, vendor: String?): Category {
        val hay = ((name ?: "") + " " + (vendor ?: "")).lowercase()
        if (hay.isBlank()) return Category.UNKNOWN
        return KEYWORD_RULES.firstOrNull { rule ->
            rule.keywords.any { hay.contains(it) }
        }?.category ?: Category.UNKNOWN
    }

    private data class Rule(val category: Category, val keywords: List<String>)

    companion object {
        // Order matters: first match wins.
        private val KEYWORD_RULES = listOf(
            Rule(Category.DRONE, listOf("dji", "mavic", "skydio", "parrot anafi", "drone")),
            Rule(Category.SURVEILLANCE, listOf(
                "flock", "axon", "verkada", "hikvision", "dahua", "bodycam", "body cam"
            )),
            Rule(Category.VEHICLE, listOf(
                "tesla", "uconnect", "sync 3", "ford sync", "onstar", "carplay", "android auto"
            )),
            Rule(Category.FLEET, listOf(
                "opex", "zebra", "honeywell", "crown", "raymond", "jungheinrich", "conveyor"
            )),
            Rule(Category.AUDIO, listOf(
                "airpods", "galaxy buds", "jbl", "bose", "beats", "soundcore", "earbud"
            )),
            Rule(Category.INFRASTRUCTURE, listOf(
                "cisco", "ubiquiti", "unifi", "aruba", "ruckus", "meraki", "mikrotik"
            ))
        )
    }
}
