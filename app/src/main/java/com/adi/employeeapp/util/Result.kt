package com.adi.employeeapp.util

/**
 * Sealed class untuk merepresentasikan hasil operasi network
 * @param T Tipe data yang dikembalikan jika sukses
 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String, val code: Int = -1) : Result<Nothing>()
    data object Loading : Result<Nothing>()
}
