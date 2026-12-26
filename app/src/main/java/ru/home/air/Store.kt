package ru.home.air

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONObject
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ALIAS = "air.auth.v1"
private fun key(): SecretKey {
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
    val gen = KeyGenerator.getInstance("AES","AndroidKeyStore")
    gen.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
    return gen.generateKey()
}

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("climate",Context.MODE_PRIVATE)
    val connected get() = prefs.contains("auth")
    val current get() = prefs.getString("reading",null)?.let { Reading(JSONObject(it)) }
    val error: Int? get() = prefs.getString("error",null)?.let { name ->
        errors.firstOrNull { resources.getResourceEntryName(it) == name } ?: R.string.refresh_error
    }
    private val resources = context.resources
    private val errors = listOf(R.string.access, R.string.keys, R.string.params, R.string.clock,
        R.string.limit, R.string.api_error, R.string.empty_token, R.string.no_sensor,
        R.string.not_found, R.string.no_link, R.string.format_error, R.string.reconnect, R.string.refresh_error)
    fun fail(message: Int) = prefs.edit().putString("error",resources.getResourceEntryName(message)).apply()
    fun clear() { prefs.edit().clear().apply() }

    // Only the most recent measurement is stored in plain app-private preferences.
    fun save(auth: JSONObject, selected: Reading) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        val bytes = cipher.iv + cipher.doFinal(auth.toString().toByteArray())
        check(prefs.edit().putString("auth",Base64.getEncoder().encodeToString(bytes))
            .putString("reading",selected.device.toString()).remove("error").commit())
    }

    fun refresh() {
        val blob = prefs.getString("auth",null) ?: return
        val bytes = Base64.getDecoder().decode(blob)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes,0,12))
        val auth = JSONObject(String(cipher.doFinal(bytes,12,bytes.size-12),Charsets.UTF_8))
        val id = current?.id
        val chosen = Qingping.fetch(auth).find { it.id == id } ?: throw Problem(R.string.not_found)
        save(auth,chosen)
    }
}

fun message(e: Exception) = when(e) {
    is Problem -> e.reason
    is java.io.IOException -> R.string.no_link
    is org.json.JSONException -> R.string.format_error
    is java.security.GeneralSecurityException -> R.string.reconnect
    else -> R.string.refresh_error
}
