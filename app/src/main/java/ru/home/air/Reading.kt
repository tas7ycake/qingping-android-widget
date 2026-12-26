package ru.home.air

import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

enum class Air(val title: String, val color: Int) {
    GOOD("Воздух в норме", 0xff4b9b48.toInt()),
    WARN("Стоит проветрить", 0xffdeb021.toInt()),
    HIGH("Пора проветрить", 0xffdf4949.toInt()),
    STALE("Данные устарели", 0xff90969c.toInt()),
    OFFLINE("Датчик офлайн", 0xff90969c.toInt()),
    UNKNOWN("Нет данных CO₂", 0xff90969c.toInt())
}

class Reading(val device: JSONObject) {
    private val info = device.optJSONObject("info") ?: JSONObject()
    val id = info.optString("mac")
    val name = info.optString("name").ifBlank { "Qingping" }
    private val data = device.optJSONObject("data") ?: JSONObject()
    private fun number(key: String): Double? {
        val v = data.opt(key)
        return (if (v is JSONObject) v.opt("value") else v)?.toString()
            ?.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
    val observed = number("timestamp")?.toLong()?.let { if (it > 100000000000L) it/1000 else it } ?: 0L
    val co2 = number("co2")?.takeIf { it > 0 }?.roundToInt()
    val temp = number("temperature")?.let { String.format(Locale.FRANCE, "%.1f°", it) } ?: "—"
    val rh = percent("humidity")
    val charge = percent("battery")
    private fun percent(key: String) = number(key)?.takeIf { it in 0.0..100.0 }
        ?.let { "${it.roundToInt()}%" } ?: "—"

    fun air(now: Long = System.currentTimeMillis()/1000): Air {
        val interval = info.optJSONObject("setting")?.optLong("report_interval") ?: 0
        val ttl = (interval.coerceIn(0, 86400)*2).coerceAtLeast(2700)
        return when {
            info.optJSONObject("status")?.optBoolean("offline") == true -> Air.OFFLINE
            co2 == null -> Air.UNKNOWN
            observed <= 0 || now - observed !in -300L..ttl -> Air.STALE
            co2 < 800 -> Air.GOOD
            co2 < 1200 -> Air.WARN
            else -> Air.HIGH
        }
    }
}

fun readings(json: JSONObject): List<Reading> {
    val list = json.getJSONArray("devices")
    return (0 until list.length()).map { Reading(list.getJSONObject(it)) }
        .filter { it.id.isNotBlank() }.sortedByDescending { it.co2 != null }
}
