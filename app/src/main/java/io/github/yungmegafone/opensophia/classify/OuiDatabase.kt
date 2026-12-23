package io.github.yungmegafone.opensophia.classify

import android.content.Context

/**
 * MAC OUI (first 3 octets) -> organization.
 *
 * Ships a tiny seed, but [ensureLoaded] parses the full IEEE registry from
 * `assets/oui.csv` on first launch (merged over the seed). Drop the real file in:
 *   https://standards-oui.ieee.org/oui/oui.csv   (~35k rows)
 *
 * Only meaningful for globally-administered (non-randomized) MACs.
 */
object OuiDatabase {

    private val SEED: Map<String, String> = mapOf(
        "B827EB" to "Raspberry Pi Foundation",
        "DCA632" to "Raspberry Pi (Trading) Ltd",
        "00000C" to "Cisco Systems"
    )

    @Volatile private var table: Map<String, String>? = null

    fun lookup(address: String): String? {
        val prefix = address.replace(":", "").replace("-", "").uppercase().take(6)
        if (prefix.length < 6) return null
        return (table ?: SEED)[prefix]
    }

    /** Idempotent; safe to call from a background thread. */
    fun ensureLoaded(context: Context) {
        if (table != null) return
        synchronized(this) {
            if (table != null) return
            val merged = HashMap(SEED)
            runCatching {
                context.assets.open(ASSET).bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        parseLine(line)?.let { (oui, org) -> merged[oui] = org }
                    }
                }
            }
            table = merged
        }
    }

    /** IEEE oui.csv columns: Registry, Assignment, Organization Name, Organization Address. */
    private fun parseLine(line: String): Pair<String, String>? {
        if (line.isBlank()) return null
        val cols = splitCsv(line)
        if (cols.size < 3) return null
        val oui = cols[1].trim().uppercase()
        if (!OUI_RE.matches(oui)) return null // skips header + comment lines
        val org = cols[2].trim()
        return if (org.isEmpty()) null else oui to org
    }

    private fun splitCsv(line: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' ->
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"'); i++
                    } else inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out.add(sb.toString()); sb.setLength(0) }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    private const val ASSET = "oui.csv"
    private val OUI_RE = Regex("[0-9A-F]{6}")
}
