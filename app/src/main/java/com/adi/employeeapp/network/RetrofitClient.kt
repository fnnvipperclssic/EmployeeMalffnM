package com.adi.employeeapp.network

import android.content.Context
import android.os.Build
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Object singleton untuk membuat instance Retrofit
 * Singleton memastikan hanya ada satu instance Retrofit sepanjang aplikasi berjalan
 */
object RetrofitClient {

    // ====================================================
    // BASE URL — Auto-detect emulator vs perangkat fisik
    // ====================================================
    private val BASE_URL: String by lazy {
        val isEmulator = (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MODEL.contains("sdk_gphone")           // AVD modern (Pixel 6+)
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.DEVICE.startsWith("emu")                // device emu64*, emulator64*, dll
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk" == Build.PRODUCT)
        if (isEmulator) {
            // Emulator: http saja karena 10.0.2.2 adalah localhost host
            "http://10.0.2.2/employee_api/"
        } else {
            // Perangkat fisik: HTTPS untuk keamanan data dalam transit
            // HTTP cleartext tidak boleh digunakan di jaringan publik
            // Ganti dengan IP WiFi / domain server production Anda
            "https://10.81.172.103/employee_api/"
        }
    }

    // Volatile memastikan perubahan instance terlihat oleh semua thread
    @Volatile
    private var instance: ApiService? = null

    /**
     * Mendapatkan instance ApiService
     * @param context Context aplikasi (untuk SecureStorage)
     * @return ApiService yang sudah siap pakai
     */
    fun getInstance(context: Context): ApiService {
        return instance ?: synchronized(this) {
            instance ?: createApiService(context).also { instance = it }
        }
    }

    /**
     * Mereset instance (dipanggil saat logout/token berubah)
     * Memaksa pembuatan instance baru dengan token terbaru
     * @Synchronized mencegah race condition antara reset dan getInstance dari thread berbeda
     */
    @Synchronized
    fun resetInstance() {
        instance = null
    }

    /**
     * Membuat instance ApiService baru
     * @param context Context aplikasi
     * @return ApiService yang sudah dikonfigurasi
     */
    private fun createApiService(context: Context): ApiService {
        // ====================================================
        // LOGGING INTERCEPTOR (untuk debugging)
        // ====================================================
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            val isDebug = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
            // Di debug mode, log semua request dan response
            // Di production, set ke NONE untuk keamanan
            level = if (isDebug) {
                HttpLoggingInterceptor.Level.BODY // Log body request/response
            } else {
                HttpLoggingInterceptor.Level.NONE // Tidak log apapun
            }
        }

        // ====================================================
        // OKHTTP CLIENT
        // ====================================================
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(context)) // Interceptor untuk autentikasi
            .addInterceptor(loggingInterceptor) // Interceptor untuk logging
            .connectTimeout(30, TimeUnit.SECONDS) // Timeout koneksi: 30 detik
            .readTimeout(30, TimeUnit.SECONDS) // Timeout baca: 30 detik
            .writeTimeout(30, TimeUnit.SECONDS) // Timeout tulis: 30 detik
            .build()

        // ====================================================
        // RETROFIT BUILDER
        // ====================================================
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL) // Base URL semua endpoint
            .client(okHttpClient) // OkHttp client
            .addConverterFactory(GsonConverterFactory.create()) // Parser JSON ke Object
            .build()

        // Buat dan kembalikan implementasi ApiService
        return retrofit.create(ApiService::class.java)
    }
}
