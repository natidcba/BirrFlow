package com.birrflow.app.data

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(
    val id: String, val name: String, val contact: String, val role: String,
    val salt: String, val passwordHash: String, val databaseName: String
)

/** Local-only profiles. One six-digit password is used for both login and returning-account unlock. */
class AccountStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("negus_local_accounts", Context.MODE_PRIVATE)
    private val random = SecureRandom()
    private val _accounts = MutableStateFlow(readAccounts())
    private val _active = MutableStateFlow<LocalAccount?>(null)
    val accounts: StateFlow<List<LocalAccount>> = _accounts.asStateFlow()
    val active: StateFlow<LocalAccount?> = _active.asStateFlow()
    val lastAccount: LocalAccount? get() = _accounts.value.firstOrNull { it.id == prefs.getString(KEY_LAST, null) }

    @Synchronized
    fun register(name: String, contact: String, role: String, password: String): Result<LocalAccount> {
        val n = name.trim()
        val c = contact.trim()
        if (n.length < 2) return Result.failure(IllegalArgumentException("Enter your full name."))
        if (c.length < 4) return Result.failure(IllegalArgumentException("Enter a valid email or phone number."))
        if (role !in ROLES) return Result.failure(IllegalArgumentException("Choose an account type."))
        if (!password.matches(Regex("[0-9]{6}"))) return Result.failure(IllegalArgumentException("Password must be exactly 6 digits."))
        if (_accounts.value.any { it.contact.equals(c, true) }) return Result.failure(IllegalArgumentException("That email or phone already has an account on this phone."))
        val id = java.util.UUID.randomUUID().toString()
        val saltBytes = ByteArray(16).also(random::nextBytes)
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = Base64.encodeToString(hashPassword(password, saltBytes), Base64.NO_WRAP)
        // The first profile inherits the existing database so current records are preserved.
        val db = if (_accounts.value.isEmpty()) "birrflow.db" else "birrflow_$id.db"
        val account = LocalAccount(id, n, c, role, salt, hash, db)
        saveAccounts(_accounts.value + account)
        prefs.edit().putString(KEY_LAST, id).commit()
        _active.value = account
        return Result.success(account)
    }

    @Synchronized
    fun login(contact: String, password: String): Result<LocalAccount> {
        val a = _accounts.value.firstOrNull { it.contact.equals(contact.trim(), true) }
            ?: return Result.failure(IllegalArgumentException("Account not found on this phone."))
        return verify(a, password)
    }

    @Synchronized
    fun unlockLast(password: String): Result<LocalAccount> {
        val a = lastAccount ?: return Result.failure(IllegalStateException("No previous account on this phone."))
        return verify(a, password)
    }

    private fun verify(a: LocalAccount, password: String): Result<LocalAccount> {
        if (!password.matches(Regex("[0-9]{6}"))) return Result.failure(IllegalArgumentException("Enter your 6-digit password."))
        val actual = hashPassword(password, Base64.decode(a.salt, Base64.NO_WRAP))
        val expected = Base64.decode(a.passwordHash, Base64.NO_WRAP)
        if (!MessageDigest.isEqual(actual, expected)) return Result.failure(IllegalArgumentException("Incorrect password."))
        prefs.edit().putString(KEY_LAST, a.id).commit()
        _active.value = a
        return Result.success(a)
    }

    fun logout() { _active.value = null }

    private fun readAccounts(): List<LocalAccount> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_ACCOUNTS, "[]"))
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            LocalAccount(o.getString("id"), o.getString("name"), o.getString("contact"), o.getString("role"),
                o.getString("salt"), o.getString("hash"), o.getString("db"))
        }
    }.getOrDefault(emptyList())

    private fun saveAccounts(list: List<LocalAccount>) {
        val arr = JSONArray()
        list.forEach { a -> arr.put(JSONObject().put("id", a.id).put("name", a.name).put("contact", a.contact)
            .put("role", a.role).put("salt", a.salt).put("hash", a.passwordHash).put("db", a.databaseName)) }
        check(prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).commit())
        _accounts.value = list
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    companion object {
        private const val KEY_ACCOUNTS = "accounts"
        private const val KEY_LAST = "last_account"
        val ROLES = listOf("Business Owner", "Student", "Employee", "Personal User")
        @Volatile private var instance: AccountStore? = null
        fun get(context: Context): AccountStore = instance ?: synchronized(this) {
            instance ?: AccountStore(context).also { instance = it }
        }
    }
}