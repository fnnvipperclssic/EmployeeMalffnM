package com.adi.employeeapp.util

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/**
 * Utility untuk menyimpan data sensitif secara terenkripsi
 * Menggunakan EncryptedSharedPreferences + Android Keystore (AES-256-GCM)
 *
 * PENTING: Instance SharedPreferences di-cache (singleton) dan
 * semua write menggunakan commit() (sync) agar data langsung terbaca.
 */
object SecureStorage {
    private const val PREFS_NAME = "secure_employee_prefs"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_USERNAME = "username"
    private const val KEY_ROLE = "role"
    private const val KEY_TOKEN_EXP = "token_exp"

    // Cache instance agar tidak dibuat ulang setiap panggil
    @Volatile
    private var prefs: SharedPreferences? = null

    /**
     * Mendapatkan instance EncryptedSharedPreferences (di-cache)
     * @param ctx Context aplikasi
     * @return SharedPreferences yang terenkripsi
     */
    private fun getEncryptedPrefs(ctx: Context): SharedPreferences {
        return prefs ?: synchronized(this) {
            prefs ?: run {
                val masterKey = MasterKey.Builder(ctx.applicationContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    ctx.applicationContext,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                ).also { prefs = it }
            }
        }
    }

    /** Menyimpan Bearer Token — commit() sync langsung tertulis */
    fun saveToken(ctx: Context, token: String) {
        getEncryptedPrefs(ctx).edit().putString(KEY_TOKEN, token).commit()
    }

    /** Mendapatkan Bearer Token */
    fun getToken(ctx: Context): String {
        return getEncryptedPrefs(ctx).getString(KEY_TOKEN, "") ?: ""
    }

    /** Menyimpan user info — commit() sync */
    fun saveUserInfo(ctx: Context, name: String, role: String) {
        getEncryptedPrefs(ctx).edit().apply {
            putString(KEY_USERNAME, name)
            putString(KEY_ROLE, role)
            commit() // sync!
        }
    }

    /** Mendapatkan nama user */
    fun getUsername(ctx: Context): String {
        return getEncryptedPrefs(ctx).getString(KEY_USERNAME, "User") ?: "User"
    }

    /** Menyimpan waktu expired token — commit() sync */
    fun saveTokenExp(ctx: Context, exp: String) {
        getEncryptedPrefs(ctx).edit().putString(KEY_TOKEN_EXP, exp).commit()
    }

    /** Mengecek apakah user sudah login (token ada + belum expired) */
    fun isLoggedIn(ctx: Context): Boolean {
        val token = getToken(ctx)
        return token.isNotEmpty() && !isTokenExpired(ctx)
    }

    /**
     * Mengecek apakah token sudah expired
     * @return true jika token sudah expired atau tidak ada informasi expired
     */
    fun isTokenExpired(ctx: Context): Boolean {
        val expStr = getEncryptedPrefs(ctx).getString(KEY_TOKEN_EXP, null) ?: return true
        return try {
            val expTime = LocalDateTime.parse(expStr.replace(" ", "T"))
            val now = LocalDateTime.now()
            now.isAfter(expTime)
        } catch (e: DateTimeParseException) {
            Log.w("SecureStorage", "Token expiry date parsing failed, treating as expired", e)
            true
        } catch (e: IllegalArgumentException) {
            Log.w("SecureStorage", "Token expiry date format invalid, treating as expired", e)
            true
        }
    }

    /** Menghapus semua data — commit() sync */
    fun clearAll(ctx: Context) {
        getEncryptedPrefs(ctx).edit().clear().commit()
    }
}
