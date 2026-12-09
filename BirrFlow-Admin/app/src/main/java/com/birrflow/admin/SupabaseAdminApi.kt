package com.birrflow.admin

import android.os.Handler
import android.os.Looper
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AdminSession(
    val accessToken: String,
    val userId: String,
    val email: String,
    val role: String
)

data class AdminUser(
    val id: String,
    val displayName: String,
    val accountStatus: String,
    val createdAt: String
)

object SupabaseAdminApi {
    private const val BASE_URL = "https://wfrznthoiuwtdsrujohq.supabase.co"
    private const val PUBLISHABLE_KEY = "sb_publishable_fxt8-6JffUpNvUY0IJhGYw_tPb3wYaW"
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val main = Handler(Looper.getMainLooper())
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    fun signUp(email: String, password: String, callback: (Result<String>) -> Unit) {
        val body = JSONObject().put("email", email.trim()).put("password", password)
            .toString().toRequestBody(jsonType)
        val request = Request.Builder().url("$BASE_URL/auth/v1/signup")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Content-Type", "application/json")
            .post(body).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                    } else {
                        val message = runCatching {
                            val data = JSONObject(raw)
                            if (data.optString("access_token").isNotBlank()) {
                                "Account created. You can now sign in."
                            } else {
                                "Account created. Check your email if confirmation is enabled, then sign in."
                            }
                        }.getOrDefault("Account created. Sign in to continue.")
                        deliver(callback, Result.success(message))
                    }
                }
            }
        })
    }

    fun signIn(email: String, password: String, callback: (Result<AdminSession>) -> Unit) {
        val body = JSONObject().put("email", email.trim()).put("password", password)
            .toString().toRequestBody(jsonType)
        val request = Request.Builder().url("$BASE_URL/auth/v1/token?grant_type=password")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Content-Type", "application/json")
            .post(body).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                        return
                    }
                    val data = runCatching { JSONObject(raw) }.getOrElse {
                        deliver(callback, Result.failure(IllegalStateException("The authentication response was invalid.")))
                        return
                    }
                    val token = data.optString("access_token")
                    val user = data.optJSONObject("user")
                    val userId = user?.optString("id").orEmpty()
                    if (token.isBlank() || userId.isBlank()) {
                        deliver(callback, Result.failure(IllegalStateException("Sign-in did not return a valid session.")))
                        return
                    }
                    verifyAdminRole(token, userId, email.trim(), callback)
                }
            }
        })
    }

    private fun verifyAdminRole(token: String, userId: String, email: String, callback: (Result<AdminSession>) -> Unit) {
        val request = Request.Builder()
            .url("$BASE_URL/rest/v1/admin_roles?select=role&user_id=eq.$userId")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $token")
            .get().build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                        return
                    }
                    val role = runCatching { JSONArray(raw).optJSONObject(0)?.optString("role").orEmpty() }.getOrDefault("")
                    if (role !in setOf("owner", "admin", "support", "analyst")) {
                        deliver(callback, Result.failure(IllegalAccessException("This account does not have BirrFlow Admin access yet.")))
                    } else {
                        deliver(callback, Result.success(AdminSession(token, userId, email, role)))
                    }
                }
            }
        })
    }

    fun fetchOverview(session: AdminSession, callback: (Result<Map<String, String>>) -> Unit) {
        val request = Request.Builder().url("$BASE_URL/rest/v1/rpc/admin_platform_overview")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .post("{}".toRequestBody(jsonType)).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                    } else {
                        val values = runCatching {
                            val obj = JSONObject(raw)
                            obj.keys().asSequence().associateWith { key -> obj.optString(key, "—") }
                        }.getOrElse { emptyMap() }
                        deliver(callback, Result.success(values))
                    }
                }
            }
        })
    }

    fun publishAnnouncement(
        session: AdminSession,
        title: String,
        bodyText: String,
        platform: String,
        callback: (Result<String>) -> Unit
    ) {
        val payload = JSONObject()
            .put("p_title", title.trim())
            .put("p_body", bodyText.trim())
            .put("p_platform", platform)
        val request = Request.Builder().url("$BASE_URL/rest/v1/rpc/admin_publish_announcement")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .post(payload.toString().toRequestBody(jsonType)).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                    else deliver(callback, Result.success("Published announcement: ${raw.trim('"')}"))
                }
            }
        })
    }


    fun fetchUsers(session: AdminSession, search: String, callback: (Result<List<AdminUser>>) -> Unit) {
        val payload = JSONObject().put("p_search", search).put("p_limit", 50).put("p_offset", 0)
        val request = Request.Builder().url("$BASE_URL/rest/v1/rpc/admin_list_users")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .post(payload.toString().toRequestBody(jsonType)).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                    } else {
                        val users = runCatching {
                            val array = JSONArray(raw)
                            (0 until array.length()).mapNotNull { index ->
                                val item = array.optJSONObject(index) ?: return@mapNotNull null
                                AdminUser(
                                    id = item.optString("id"),
                                    displayName = item.optString("display_name").ifBlank { "Unnamed account" },
                                    accountStatus = item.optString("account_status"),
                                    createdAt = item.optString("created_at")
                                )
                            }
                        }.getOrElse { emptyList() }
                        deliver(callback, Result.success(users))
                    }
                }
            }
        })
    }

    fun setUserStatus(session: AdminSession, userId: String, status: String, callback: (Result<Unit>) -> Unit) {
        val payload = JSONObject().put("p_user_id", userId).put("p_status", status)
        val request = Request.Builder().url("$BASE_URL/rest/v1/rpc/admin_set_user_status")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .post(payload.toString().toRequestBody(jsonType)).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                    else deliver(callback, Result.success(Unit))
                }
            }
        })
    }


    fun saveRelease(
        session: AdminSession, platform: String, version: String, buildNumber: Int,
        minimumVersion: String, notes: String, storeUrl: String, callback: (Result<String>) -> Unit
    ) {
        val payload = JSONObject()
            .put("p_platform", platform).put("p_version", version.trim())
            .put("p_build_number", buildNumber).put("p_channel", "production")
            .put("p_status", "draft").put("p_minimum_version", minimumVersion.ifBlank { JSONObject.NULL })
            .put("p_recommended_version", version.trim()).put("p_rollout_percentage", 0)
            .put("p_release_notes", notes).put("p_store_url", storeUrl.ifBlank { JSONObject.NULL })
        rpc(session, "admin_save_release", payload, callback)
    }

    fun upsertRemoteConfig(
        session: AdminSession, key: String, platform: String, valueJson: String, enabled: Boolean,
        callback: (Result<String>) -> Unit
    ) {
        val value = runCatching { JSONObject(valueJson) }.getOrElse {
            deliver(callback, Result.failure(IllegalArgumentException("Config value must be a valid JSON object.")))
            return
        }
        val payload = JSONObject().put("p_key", key.trim()).put("p_platform", platform)
            .put("p_value", value).put("p_enabled", enabled)
        rpc(session, "admin_upsert_remote_config", payload, callback)
    }

    fun saveCampaignDraft(
        session: AdminSession, title: String, creativeUrl: String, destinationUrl: String,
        platform: String, callback: (Result<String>) -> Unit
    ) {
        val payload = JSONObject()
            .put("p_title", title.trim()).put("p_creative_url", creativeUrl.trim())
            .put("p_destination_url", destinationUrl.trim()).put("p_platform", platform)
            .put("p_target_language", JSONObject.NULL).put("p_minimum_app_version", JSONObject.NULL)
            .put("p_frequency_cap", 3).put("p_status", "draft")
            .put("p_starts_at", JSONObject.NULL).put("p_ends_at", JSONObject.NULL)
        rpc(session, "admin_save_campaign", payload, callback)
    }

    private fun rpc(
        session: AdminSession, function: String, payload: JSONObject, callback: (Result<String>) -> Unit
    ) {
        val request = Request.Builder().url("$BASE_URL/rest/v1/rpc/$function")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .post(payload.toString().toRequestBody(jsonType)).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = deliver(callback, Result.failure(e))
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val raw = it.body?.string().orEmpty()
                    if (!it.isSuccessful) deliver(callback, Result.failure(IllegalStateException(errorMessage(raw, it.code))))
                    else deliver(callback, Result.success("Saved: ${raw.trim('"')}"))
                }
            }
        })
    }

    private fun errorMessage(raw: String, code: Int): String {
        val detail = runCatching {
            val obj = JSONObject(raw)
            obj.optString("message").ifBlank { obj.optString("msg") }.ifBlank { obj.optString("error_description") }
        }.getOrDefault("")
        return detail.ifBlank { "Request failed ($code). Please try again." }
    }

    private fun <T> deliver(callback: (Result<T>) -> Unit, result: Result<T>) {
        main.post { callback(result) }
    }
}
