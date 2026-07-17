package com.adi.employeeapp.repository

import android.content.Context
import com.adi.employeeapp.model.ApiResponse
import com.adi.employeeapp.model.Employee
import com.adi.employeeapp.network.RetrofitClient
import com.adi.employeeapp.util.Result
import com.adi.employeeapp.util.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/**
 * Repository untuk operasi CRUD karyawan
 * Semua fungsi memiliki error handling yang konsisten
 */
class EmployeeRepository(private val context: Context) {

    /**
     * Generic function untuk menangani error pada semua operasi API
     * Menggunakan higher-order function untuk menghindari duplikasi kode try-catch
     *
     * @param block Fungsi API yang akan dijalankan (suspend)
     * @return Result<T> Hasil operasi (Success atau Error)
     */
    private suspend fun <T> safeApiCall(block: suspend () -> ApiResponse<T>): Result<T> {
        return withContext(Dispatchers.IO) {
            try {
                // Cek apakah token masih valid sebelum melakukan request
                if (SecureStorage.isTokenExpired(context)) {
                    return@withContext Result.Error("Sesi telah berakhir, silakan login ulang", 401)
                }

                // Eksekusi block API
                val response = block()

                // Cek response dari server
                // DELETE/UPDATE return success=true dengan data=null — tetap dianggap sukses
                if (response.success) {
                    if (response.data != null) {
                        Result.Success(response.data)
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        Result.Success(Unit as T)
                    }
                } else {
                    Result.Error(response.message.ifEmpty { "Terjadi kesalahan" })
                }
            } catch (e: IOException) {
                // Error koneksi — tampilkan detail untuk debugging
                val detail = e.message ?: e.toString()
                Result.Error("Gagal konek ke server: $detail")
            } catch (e: HttpException) {
                // Error HTTP
                val errorMessage = when (e.code()) {
                    401 -> "Sesi habis, silakan login ulang"
                    404 -> "Data tidak ditemukan"
                    409 -> "Email sudah terdaftar"
                    else -> "HTTP Error: ${e.code()}"
                }
                Result.Error(errorMessage, e.code())
            } catch (e: Exception) {
                // Error tak terduga
                Result.Error(e.message ?: "Terjadi kesalahan")
            }
        }
    }

    /**
     * Mendapatkan semua karyawan (dengan fitur search dan filter department)
     * @param search Keyword pencarian (optional)
     * @param department Filter department (optional)
     * @return Result<List<Employee>>
     */
    suspend fun getAllEmployees(search: String = "", department: String = ""): Result<List<Employee>> {
        return safeApiCall {
            val apiService = RetrofitClient.getInstance(context)
            apiService.getEmployees(search, department)
        }
    }

    /**
     * Mendapatkan detail satu karyawan berdasarkan ID
     * @param id ID karyawan
     * @return Result<Employee>
     */
    suspend fun getEmployeeById(id: Int): Result<Employee> {
        return safeApiCall {
            val apiService = RetrofitClient.getInstance(context)
            apiService.getEmployee(id)
        }
    }

    /**
     * Menambah karyawan baru
     * @param employee Data karyawan yang akan ditambahkan
     * @return Result<Map<String, Int>> (berisi id karyawan baru)
     */
    suspend fun createEmployee(employee: Employee): Result<Map<String, Int>> {
        return safeApiCall {
            val apiService = RetrofitClient.getInstance(context)
            apiService.createEmployee(employee)
        }
    }

    /**
     * Mengupdate data karyawan
     * @param id ID karyawan yang akan diupdate
     * @param employee Data karyawan yang baru
     * @return Result<Unit>
     */
    suspend fun updateEmployee(id: Int, employee: Employee): Result<Unit> {
        return safeApiCall {
            val apiService = RetrofitClient.getInstance(context)
            apiService.updateEmployee(id, employee)
        }
    }

    /**
     * Menghapus karyawan (soft delete)
     * @param id ID karyawan yang akan dihapus
     * @return Result<Unit>
     */
    suspend fun deleteEmployee(id: Int): Result<Unit> {
        return safeApiCall {
            val apiService = RetrofitClient.getInstance(context)
            apiService.deleteEmployee(id)
        }
    }
}
