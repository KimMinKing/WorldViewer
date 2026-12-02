package dev.worldviewer.sync

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.util.UUID
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SupabaseSession(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
)

/** The publishable key is public; RLS and each user's JWT protect the synced rows. */
object SupabaseProject {
    const val URL = "https://fbsjrzdqpypfzbcyrtxm.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_iEhwtQVscVRBcNymCk91Qg_sgCECdkr"
}

class SupabaseSessionStore(context: Context) {
    private val file = File(context.noBackupFilesDir, "supabase-session.enc")
    private val ownerFile = File(context.noBackupFilesDir, "supabase-local-owner")

    @Synchronized fun load(): SupabaseSession? {
        if (!file.isFile) return null
        val bytes = file.readBytes()
        require(bytes.size in 13..16_384) { "저장된 로그인 정보가 올바르지 않습니다." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        val json = JSONObject(String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8))
        return SupabaseSession(
            json.getString("user_id"), json.optString("email"), json.getString("access_token"),
            json.getString("refresh_token"), json.getLong("expires_at_ms"),
        ).also { ensureOwner(it.userId) }
    }

    @Synchronized fun save(session: SupabaseSession) {
        ensureOwner(session.userId)
        val json = JSONObject().put("user_id", session.userId).put("email", session.email)
            .put("access_token", session.accessToken).put("refresh_token", session.refreshToken)
            .put("expires_at_ms", session.expiresAtMillis)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val temporary = File(file.parentFile, "${file.name}.partial")
        temporary.writeBytes(cipher.iv + cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8)))
        try {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally { temporary.delete() }
    }

    private fun ensureOwner(userId: String) {
        val owner = if (ownerFile.isFile) ownerFile.readText(Charsets.UTF_8).trim() else null
        require(runCatching { UUID.fromString(userId) }.isSuccess) { "계정 식별자가 올바르지 않습니다." }
        if (owner != null && owner != userId) {
            error("이 기기의 독서 기록은 다른 동기화 계정에 연결돼 있습니다. 계정 전환 시 기록이 섞이지 않도록 로그인을 중단했습니다.")
        }
        if (owner == null) {
            val temporaryOwner = File(ownerFile.parentFile, "${ownerFile.name}.partial")
            try {
                temporaryOwner.writeText(userId, Charsets.UTF_8)
                Files.move(temporaryOwner.toPath(), ownerFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } finally { temporaryOwner.delete() }
        }
    }

    @Synchronized fun clear() {
        if (file.exists() && !file.delete()) error("로그인 정보를 삭제하지 못했습니다.")
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or
            KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return generator.generateKey()
    }

    companion object { private const val KEY_ALIAS = "worldviewer_supabase_session_v1" }
}

class SupabaseAccount(private val sessions: SupabaseSessionStore) {
    @Synchronized fun current(): SupabaseSession? = sessions.load()

    @Synchronized fun signIn(email: String, password: String): SupabaseSession {
        val response = request("/auth/v1/token?grant_type=password", "POST",
            JSONObject().put("email", email.trim()).put("password", password))
        return saveResponse(response, email.trim())
    }

    /** Returns false when email verification is required before a session exists. */
    @Synchronized fun signUp(email: String, password: String): Boolean {
        val response = request("/auth/v1/signup", "POST",
            JSONObject().put("email", email.trim()).put("password", password))
        if (!response.has("access_token") || response.isNull("access_token")) return false
        saveResponse(response, email.trim())
        return true
    }

    @Synchronized fun validSession(): SupabaseSession? {
        val current = sessions.load() ?: return null
        if (current.expiresAtMillis > System.currentTimeMillis() + 60_000) return current
        val response = request("/auth/v1/token?grant_type=refresh_token", "POST",
            JSONObject().put("refresh_token", current.refreshToken))
        return saveResponse(response, current.email, current.userId)
    }

    @Synchronized fun signOut() {
        val session = runCatching { validSession() }.getOrNull()
        if (session != null) runCatching {
            val connection = (URL(SupabaseProject.URL + "/auth/v1/logout").openConnection()
                as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4_000
                readTimeout = 4_000
                setRequestProperty("apikey", SupabaseProject.PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer ${session.accessToken}")
            }
            try { connection.responseCode } finally { connection.disconnect() }
        }
        sessions.clear()
    }

    private fun saveResponse(response: JSONObject, email: String, previousUserId: String? = null): SupabaseSession {
        val user = response.optJSONObject("user")
        val id = user?.optString("id")?.takeIf(String::isNotBlank) ?: previousUserId
            ?: error("계정 식별자를 받지 못했습니다.")
        val session = SupabaseSession(id, user?.optString("email")?.takeIf(String::isNotBlank) ?: email,
            response.getString("access_token"), response.getString("refresh_token"),
            System.currentTimeMillis() + response.getLong("expires_in") * 1_000)
        sessions.save(session)
        return session
    }

    private fun request(path: String, method: String, body: JSONObject): JSONObject {
        val connection = (URL(SupabaseProject.URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("apikey", SupabaseProject.PUBLISHABLE_KEY)
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val response = (if (connection.responseCode in 200..299) connection.inputStream
                else connection.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (connection.responseCode !in 200..299) {
                val message = runCatching { JSONObject(response).optString("msg")
                    .ifBlank { JSONObject(response).optString("message") } }.getOrNull()
                throw IllegalStateException(message?.take(200)?.takeIf(String::isNotBlank)
                    ?: "로그인 요청 실패 (HTTP ${connection.responseCode})")
            }
            return JSONObject(response)
        } finally { connection.disconnect() }
    }
}
