package com.adi.employeeapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adi.employeeapp.model.Employee
import com.adi.employeeapp.repository.EmployeeRepository
import com.adi.employeeapp.util.Result
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel untuk mengelola state operasi CRUD karyawan
 */
class EmployeeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EmployeeRepository(getApplication())

    // State untuk daftar karyawan (default Loading)
    private val _employeeState = MutableStateFlow<Result<List<Employee>>>(Result.Loading)
    val employeeState: StateFlow<Result<List<Employee>>> = _employeeState.asStateFlow()

    // State untuk detail karyawan (null = belum ada operasi detail)
    private val _detailState = MutableStateFlow<Result<Employee>?>(null)
    val detailState: StateFlow<Result<Employee>?> = _detailState.asStateFlow()

    // State untuk hasil operasi (Create, Update, Delete)
    private val _operationState = MutableStateFlow<Result<Unit>?>(null)
    val operationState: StateFlow<Result<Unit>?> = _operationState.asStateFlow()

    // Job untuk debounce search (mencegah request terlalu sering)
    private var searchJob: Job? = null

    // State untuk menyimpan nama karyawan terakhir yang diproses (untuk snackbar)
    private val _lastActionName = MutableStateFlow("")
    val lastActionName: StateFlow<String> = _lastActionName.asStateFlow()

    /**
     * Inisialisasi: ambil semua karyawan saat ViewModel pertama kali dibuat
     */
    init {
        getAllEmployees()
    }

    /**
     * Mengambil semua karyawan (dengan filter)
     * @param search Keyword pencarian
     * @param department Filter departemen
     */
    fun getAllEmployees(search: String = "", department: String = "") {
        viewModelScope.launch {
            _employeeState.value = Result.Loading
            val result = repository.getAllEmployees(search, department)
            _employeeState.value = result
        }
    }

    /**
     * Pencarian dengan debounce (menunggu user berhenti mengetik selama 500ms)
     * Mencegah request API setiap kali user mengetik 1 huruf
     * @param query Keyword pencarian
     */
    fun searchWithDebounce(query: String) {
        // Batalkan job pencarian sebelumnya jika masih berjalan
        searchJob?.cancel()

        // Mulai job pencarian baru dengan delay 500ms
        searchJob = viewModelScope.launch {
            delay(500L) // Tunggu 500ms setelah user berhenti mengetik
            getAllEmployees(query)
        }
    }

    /**
     * Mendapatkan detail karyawan berdasarkan ID
     * @param id ID karyawan
     */
    fun getEmployeeById(id: Int) {
        viewModelScope.launch {
            _detailState.value = Result.Loading
            val result = repository.getEmployeeById(id)
            _detailState.value = result
        }
    }

    /**
     * Menambah karyawan baru
     * @param employee Data karyawan baru
     * @param onSuccess Callback yang dipanggil setelah create sukses
     */
    fun createEmployee(employee: Employee, onSuccess: () -> Unit) {
        viewModelScope.launch {
            // Simpan nama untuk ditampilkan di Snackbar
            _lastActionName.value = employee.name

            _operationState.value = Result.Loading

            // Simpan hasil ke variabel sementara
            val result = repository.createEmployee(employee)

            // Transformasikan Result<Map<String, Int>> menjadi Result<Unit>
            val transformedResult: Result<Unit> = when (result) {
                is Result.Success -> Result.Success(Unit)
                is Result.Error -> Result.Error(result.message, result.code)
                is Result.Loading -> Result.Loading
            }

            if (transformedResult is Result.Success) {
                // Refresh daftar karyawan setelah create berhasil
                getAllEmployees()
                onSuccess()
            }
            _operationState.value = transformedResult
        }
    }

    /**
     * Mengupdate data karyawan
     * @param id ID karyawan yang akan diupdate
     * @param employee Data karyawan baru
     * @param onSuccess Callback yang dipanggil setelah update sukses
     */
    fun updateEmployee(id: Int, employee: Employee, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _lastActionName.value = employee.name

            _operationState.value = Result.Loading
            val result = repository.updateEmployee(id, employee)

            if (result is Result.Success) {
                getAllEmployees() // Refresh daftar
                onSuccess()
            }
            _operationState.value = result
        }
    }

    /**
     * Menghapus karyawan
     * @param id ID karyawan yang akan dihapus
     */
    fun deleteEmployee(id: Int, employeeName: String = "") {
        viewModelScope.launch {
            if (employeeName.isNotEmpty()) {
                _lastActionName.value = employeeName
            }
            _operationState.value = Result.Loading
            val result = repository.deleteEmployee(id)

            if (result is Result.Success) {
                getAllEmployees() // Refresh daftar
            }
            _operationState.value = result
        }
    }

    /**
     * Reset state operasi (dipanggil setelah Snackbar ditampilkan)
     */
    fun resetOperationState() {
        _operationState.value = null
    }

    /**
     * Reset state detail (dipanggil saat keluar dari screen detail)
     */
    fun resetDetailState() {
        _detailState.value = null
    }
}
