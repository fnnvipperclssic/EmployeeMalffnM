package com.adi.employeeapp.network

import android.content.Context
import com.adi.employeeapp.BuildConfig
import com.adi.employeeapp.util.SecureStorage
import com.adi.employeeapp.viewmodel.AuthViewModel
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor OkHttp untuk menambahkan header autentikasi ke setiap request:
 * - X-API-KEY: API Key tetap
 * - Authorization: Bearer token (jika tersedia)
 *
 * Juga menangani response 401 Unauthorized dengan membersihkan sesi lokal
 * sehingga user otomatis dialihkan ke halaman login.
 */
class AuthInterceptor(private val context: Context) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Bangun request builder dari request asli
        val requestBuilder = originalRequest.newBuilder()
            // Tambahkan API Key (selalu ada)
            .header("X-API-KEY", BuildConfig.API_KEY)

        // Jika ada token, tambahkan header Authorization
        val token = SecureStorage.getToken(context)
        if (token.isNotEmpty()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        // Lanjutkan request yang sudah dimodifikasi
        val newRequest = requestBuilder.build()
        val response = chain.proceed(newRequest)

        // === 401 Auto-Handling ===
        // Jika server mengembalikan 401, token tidak valid/expired.
        // Hapus sesi lokal agar login screen muncul di navigasi berikutnya.
        if (response.code == 401) {
            SecureStorage.clearAll(context)
            AuthViewModel.emitUnauthorized()
            RetrofitClient.resetInstance()
        }

        return response
    }
}
