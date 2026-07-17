package com.adi.employeeapp.model

/**
 * Generic response wrapper dari semua API
 * @param success true jika operasi berhasil, false jika gagal
 * @param message Pesan dari server (sukses atau error)
 * @param data Data payload (bisa berupa object, list, atau null)
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?
)
