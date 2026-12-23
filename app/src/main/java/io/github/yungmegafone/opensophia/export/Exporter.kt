package io.github.yungmegafone.opensophia.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.github.yungmegafone.opensophia.model.Observation
import java.io.File

/**
 * Serializes the current observation set to CSV or JSON and returns a share Intent.
 * The "AI Debrief" in commercial tools is just this with a prompt wrapper — see [toDebrief].
 */
object Exporter {

    fun toCsv(observations: List<Observation>): String {
        val header = "kind,address,name,rssi,frequency_mhz,vendor,category,randomized_mac,manufacturer_data,first_seen,last_seen"
        val rows = observations.joinToString("\n") { o ->
            listOf(
                o.kind.name, o.address, o.name ?: "", o.rssi.toString(),
                o.frequencyMhz?.toString() ?: "", o.vendor ?: "", o.category.name,
                o.randomizedMac.toString(), o.manufacturerData ?: "",
                o.firstSeen.toString(), o.lastSeen.toString()
            ).joinToString(",") { csvField(it) }
        }
        return "$header\n$rows\n"
    }

    fun toJson(observations: List<Observation>): String =
        observations.joinToString(",\n", prefix = "[\n", postfix = "\n]") { o ->
            buildString {
                append("  {")
                append("\"kind\":").append(jsonStr(o.kind.name)).append(",")
                append("\"address\":").append(jsonStr(o.address)).append(",")
                append("\"name\":").append(jsonStr(o.name)).append(",")
                append("\"rssi\":").append(o.rssi).append(",")
                append("\"frequencyMhz\":").append(o.frequencyMhz ?: "null").append(",")
                append("\"vendor\":").append(jsonStr(o.vendor)).append(",")
                append("\"category\":").append(jsonStr(o.category.name)).append(",")
                append("\"randomizedMac\":").append(o.randomizedMac).append(",")
                append("\"manufacturerData\":").append(jsonStr(o.manufacturerData)).append(",")
                append("\"firstSeen\":").append(o.firstSeen).append(",")
                append("\"lastSeen\":").append(o.lastSeen)
                append("}")
            }
        }

    /** A plain-text brief you can paste into any LLM. No API key, no network. */
    fun toDebrief(observations: List<Observation>): String {
        val byCategory = observations.groupBy { it.category }
        return buildString {
            appendLine("OpenSophia passive RF debrief")
            appendLine("Observations: ${observations.size}")
            appendLine()
            byCategory.toSortedMap(compareBy { it.ordinal }).forEach { (cat, list) ->
                appendLine("${cat.label} (${list.size}):")
                list.sortedByDescending { it.rssi }.take(25).forEach { o ->
                    val tag = if (o.randomizedMac) " [randomized]" else ""
                    appendLine("  - ${o.kind.name} ${o.address} ${o.name ?: ""} ${o.vendor ?: ""} ${o.rssi}dBm$tag")
                }
                appendLine()
            }
            appendLine("Note: a vendor/signal match is context, not proof of ownership or use.")
        }
    }

    fun writeAndShare(context: Context, content: String, fileName: String, mime: String): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun csvField(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else value

    private fun jsonStr(value: String?): String {
        if (value == null) return "null"
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        return "\"$escaped\""
    }
}
