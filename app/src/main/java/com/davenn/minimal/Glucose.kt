package com.davenn.minimal

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

/** Reads the newest stored reading from davenn.com's bg_latest endpoint. */
object Glucose {
    private const val URL_LATEST = "https://davenn.com/api.php?action=bg_latest"

    /** Older than this and the number is shown as stale, never as current. */
    const val STALE_MIN = 15

    data class Reading(val mgdl: Int, val trend: String?, val minutesAgo: Int)

    private val ARROWS = mapOf(
        "DoubleUp" to "⇈", "SingleUp" to "↑", "FortyFiveUp" to "↗", "Flat" to "→",
        "FortyFiveDown" to "↘", "SingleDown" to "↓", "DoubleDown" to "⇊",
    )

    /** Blocking; call off the main thread. Null when there is nothing to show. */
    fun fetch(token: String): Reading? {
        if (token.isBlank()) return null
        val conn = URI(URL_LATEST).toURL().openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.setRequestProperty("X-BG-Token", token)
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val r = JSONObject(body).optJSONObject("reading") ?: return null
            Reading(
                mgdl = r.getInt("mgdl"),
                trend = if (r.isNull("trend")) null else r.getString("trend"),
                minutesAgo = r.getInt("minutes_ago"),
            )
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /** e.g. "142 →  3 min ago", "54 ↓ LOW  1 min ago". Colour is never the only signal. */
    fun format(r: Reading): String {
        val arrow = ARROWS[r.trend] ?: ""
        val word = when {
            r.mgdl < 70 -> " LOW"
            r.mgdl > 180 -> " HIGH"
            else -> ""
        }
        val age = when {
            r.minutesAgo >= STALE_MIN -> "stale, ${r.minutesAgo} min old"
            r.minutesAgo <= 0 -> "now"
            else -> "${r.minutesAgo} min ago"
        }
        return "${r.mgdl} $arrow$word   $age".replace("  ", " ").trim()
    }
}
