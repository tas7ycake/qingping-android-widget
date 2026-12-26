package ru.home.air

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ReadingTest {
    private val now = 1766630000L
    private fun sample(ppm: Int=684, at: Long=now, offline: Boolean=false) =
        JSONObject("""{"info":{"mac":"ABC","name":"Дом","status":{"offline":$offline}},
        "data":{"temperature":{"value":23.4},"humidity":{"value":46.1},"co2":{"value":$ppm},
        "battery":{"value":86},"timestamp":{"value":$at}}}""")

    @Test fun formatting() {
        val x=Reading(sample())
        assertEquals("23,4°",x.temperature(java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals("46%",x.rh)
        assertEquals("86%",x.charge)
        assertEquals("Дом",x.name)
    }
    @Test fun englishTemperature() {
        assertEquals("23.4°", Reading(sample()).temperature(java.util.Locale.US))
    }
    @Test fun boundaries() {
        listOf(799 to Air.GOOD,800 to Air.WARN,1199 to Air.WARN,1200 to Air.HIGH)
            .forEach { (v,s) -> assertEquals(s,Reading(sample(v)).air(now)) }
    }
    @Test fun sensorOffline() = assertEquals(Air.OFFLINE,Reading(sample(offline=true)).air(now))
    @Test fun badTimes() {
        for(t in listOf(0L,now+600,now-2701)) assertEquals(Air.STALE,Reading(sample(at=t)).air(now))
    }
    @Test fun millisecondTime() = assertEquals(Air.GOOD,Reading(sample(at=now*1000)).air(now))
    @Test fun noMeasurements() {
        val blank=Reading(JSONObject())
        assertEquals("—",blank.temperature(java.util.Locale.US))
        assertEquals("—",blank.charge)
        assertEquals(Air.UNKNOWN,blank.air(now))
        assertEquals(Air.UNKNOWN,Reading(sample(0)).air(now))
    }
    @Test fun deviceSelection() {
        val data=JSONObject("""{"devices":[{"info":{"mac":"XYZ"}},{},${sample()}]}""")
        assertEquals(listOf("ABC","XYZ"), readings(data).map { it.id })
    }
    @Test fun slowReporting() {
        val obj=sample(at=now-3000)
        obj.getJSONObject("info").put("setting",JSONObject().put("report_interval",1800))
        assertEquals(Air.GOOD,Reading(obj).air(now))
    }
}
