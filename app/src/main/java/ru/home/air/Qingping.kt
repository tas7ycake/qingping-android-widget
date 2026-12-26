package ru.home.air

import org.json.JSONObject
import java.net.URL
import java.util.Base64
import javax.net.ssl.HttpsURLConnection

class Problem(val reason: String, val code: Int = 0) : Exception(reason)

object Qingping {
    private val client = QingpingClient(::request)
    fun fetch(credentials: JSONObject) = client.fetch(credentials)

    private fun request(url: String, auth: String, form: String? = null): JSONObject {
        val c = URL(url).openConnection() as HttpsURLConnection
        try {
            c.connectTimeout = 9000
            c.readTimeout = 12000
            c.instanceFollowRedirects = false
            c.useCaches = false
            c.setRequestProperty("Authorization", auth)
            c.setRequestProperty("Accept", "application/json")
            if (form != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type","application/x-www-form-urlencoded")
                c.outputStream.use { it.write(form.toByteArray()) }
            }
            val code = c.responseCode
            if (code !in 200..299) throw Problem(when (code) {
                401,403 -> "Проверь ключи и доступ к API"
                400 -> if (form != null) "Проверь App Key и App Secret" else "Ошибка параметров запроса"
                408 -> "Проверь время телефона"
                429 -> "Лимит запросов. Повтори позже"
                else -> "Ошибка Qingping ($code)"
            }, code)
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally { c.disconnect() }
    }

}

// A test transport can respond without sending credentials to any server.
internal class QingpingClient(
    private val request: (url: String, authorization: String, form: String?) -> JSONObject,
    private val now: () -> Long = System::currentTimeMillis
) {
    private fun token(credentials: JSONObject): String {
        val basic = credentials.getString("key") + ":" + credentials.getString("secret")
        val response = request("https://oauth.cleargrass.com/oauth2/token",
            "Basic " + Base64.getEncoder().encodeToString(basic.toByteArray()),
            "grant_type=client_credentials&scope=device_full_access")
        val token = response.getString("access_token")
        if (token.isBlank()) throw Problem("Пустой токен Qingping")
        credentials.put("token", token).put("expiry", now() +
            (response.optLong("expires_in",7200) - 120)*1000)
        return token
    }

    fun fetch(credentials: JSONObject): List<Reading> {
        val valid = credentials.optLong("expiry") > now()
        val bearer = if (valid) credentials.getString("token") else token(credentials)
        fun get(access: String): List<Reading> {
            val url = "https://apis.cleargrass.com/v1/apis/devices?limit=50&timestamp=" + now()
            return readings(request(url, "Bearer $access", null)).ifEmpty {
                throw Problem("Нет датчиков в аккаунте")
            }
        }
        return try { get(bearer) } catch(e: Problem) {
            if (e.code == 401 && valid) get(token(credentials)) else throw e
        }
    }
}
