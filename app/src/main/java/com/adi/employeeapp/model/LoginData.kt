package com.adi.employeeapp.model

import com.google.gson.annotations.SerializedName

/**
 * Data class untuk response login yang berisi token
 */
data class LoginData(
    val token: String,
    val name: String,
    val role: String,
    @SerializedName("expires_at")
    val expiresAt: String
)
