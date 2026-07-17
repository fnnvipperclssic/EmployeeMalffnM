package com.adi.employeeapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adi.employeeapp.repository.AuthRepository
import com.adi.employeeapp.util.Result
import com.adi.employeeapp.util.SecureStorage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel untuk menangani autentikasi (login/logout)
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private val _unauthorizedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        /** Dipanggil oleh AuthInterceptor ketika menerima 401, agar ViewModel menyadari perubahan */
        fun emitUnauthorized() {
            _unauthorizedEvent.tryEmit(Unit)
        }
    }

    private val repository = AuthRepository(getApplication())

    // State untuk login (default null = belum melakukan aksi)
    private val _loginState = MutableStateFlow<Result<String>?>(null)
    val loginState: StateFlow<Result<String>?> = _loginState.asStateFlow()

    // State untuk logout
    private val _logoutState = MutableStateFlow<Result<Unit>?>(null)
    val logoutState: StateFlow<Result<Unit>?> = _logoutState.asStateFlow()

    // State login — diamati NavGraph untuk redirect otomatis
    private val _isLoggedIn = MutableStateFlow(SecureStorage.isLoggedIn(getApplication()))
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    init {
        // Dengarkan event unauthorized dari AuthInterceptor
        viewModelScope.launch {
            _unauthorizedEvent.collect {
                refreshAuthState()
            }
        }
    }

    /** Re-read login status dari SecureStorage */
    fun refreshAuthState() {
        _isLoggedIn.value = SecureStorage.isLoggedIn(getApplication())
    }

    /**
     * Melakukan proses login
     * @param email Email user
     * @param password Password user
     */
    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = Result.Loading
            val result = repository.login(email, password)
            _loginState.value = result
            // Jika login berhasil, token sudah tersimpan — refresh state
            if (result is Result.Success) {
                refreshAuthState()
            }
        }
    }

    /**
     * Melakukan proses logout
     */
    fun logout() {
        viewModelScope.launch {
            _logoutState.value = Result.Loading
            val result = repository.logout()
            _logoutState.value = result
            // Logout berhasil → refresh state agar NavGraph redirect
            if (result is Result.Success) {
                refreshAuthState()
            }
        }
    }

    /**
     * Reset state login (dipanggil setelah snackbar ditampilkan)
     */
    fun resetLoginState() {
        _loginState.value = null
    }

    /**
     * Reset state logout
     */
    fun resetLogoutState() {
        _logoutState.value = null
    }
}
