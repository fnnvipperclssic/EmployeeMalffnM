package com.adi.employeeapp.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adi.employeeapp.model.Employee
import com.adi.employeeapp.ui.theme.EmployeeAppTheme
import com.adi.employeeapp.util.Result
import com.adi.employeeapp.viewmodel.EmployeeViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    employeeViewModel: EmployeeViewModel = viewModel(),
    employeeId: Int = -1, // -1 = mode tambah, > 0 = mode edit
    onBack: () -> Unit
) {
    val isEditMode = employeeId > 0

    // State dari ViewModel
    val detailState by employeeViewModel.detailState.collectAsState()
    val operationState by employeeViewModel.operationState.collectAsState()
    val lastActionName by employeeViewModel.lastActionName.collectAsState()

    // State untuk input form
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var salary by remember { mutableStateOf("") }
    var joinDate by remember { mutableStateOf("") }

    // State untuk error validasi
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var positionError by remember { mutableStateOf<String?>(null) }
    var departmentError by remember { mutableStateOf<String?>(null) }
    var salaryError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    var isFormInitialized by rememberSaveable { mutableStateOf(false) }

    // Jika mode edit, ambil data dari API dan reset form
    LaunchedEffect(employeeId) {
        isFormInitialized = false
        if (isEditMode) {
            employeeViewModel.getEmployeeById(employeeId)
        }
    }

    // Jika data detail sudah didapat, isi form
    LaunchedEffect(detailState) {
        if (detailState is Result.Success && !isFormInitialized) {
            val emp = (detailState as Result.Success).data
            name = emp.name
            email = emp.email
            phone = emp.phone
            position = emp.position
            department = emp.department
            // Hapus .0 di belakang jika nilai bulat (contoh: 8500000.0 -> 8500000)
            salary = if (emp.salary % 1.0 == 0.0) {
                emp.salary.toLong().toString()
            } else {
                "%.2f".format(emp.salary)
            }
            joinDate = emp.joinDate
            isFormInitialized = true
        }
    }

    // Handle hasil operasi (simpan)
    LaunchedEffect(operationState) {
        when (val state = operationState) {
            is Result.Success -> {
                // Jangan tampilkan snackbar di sini — navigasi balik ke list screen,
                // dan EmployeeListScreen akan menampilkan snackbar dari operationState
                // yang belum di-reset. Ini memastikan snackbar terlihat penuh.
                onBack()
            }
            is Result.Error -> {
                snackbarHostState.showSnackbar(state.message)
                employeeViewModel.resetOperationState()
            }
            else -> { /* Loading atau null */ }
        }
    }

    // Validasi semua field
    fun validateAll(): Boolean {
        nameError = validateName(name)
        emailError = validateEmail(email)
        phoneError = validatePhone(phone)
        positionError = validatePosition(position)
        departmentError = validateDepartment(department)
        salaryError = validateSalary(salary)
        dateError = validateJoinDate(joinDate)

        return listOf(nameError, emailError, phoneError, positionError, departmentError, salaryError, dateError)
            .all { it == null }
    }

    val isLoading = operationState is Result.Loading
    val isLoadingDetail = isEditMode && detailState is Result.Loading

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Karyawan" else "Tambah Karyawan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (isLoadingDetail) {
            // Loading state: tampilkan indikator loading saat mengambil data edit
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = validateName(it) },
                label = { Text("Nama*") },
                isError = nameError != null,
                supportingText = { if (nameError != null) Text(nameError!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; emailError = validateEmail(it) },
                label = { Text("Email*") },
                isError = emailError != null,
                supportingText = { if (emailError != null) Text(emailError!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; phoneError = validatePhone(it) },
                label = { Text("No. HP") },
                isError = phoneError != null,
                supportingText = { if (phoneError != null) Text(phoneError!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = position,
                onValueChange = { position = it; positionError = validatePosition(it) },
                label = { Text("Jabatan*") },
                isError = positionError != null,
                supportingText = { if (positionError != null) Text(positionError!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = department,
                onValueChange = { department = it; departmentError = validateDepartment(it) },
                label = { Text("Departemen*") },
                isError = departmentError != null,
                supportingText = { if (departmentError != null) Text(departmentError!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = salary,
                onValueChange = { salary = it; salaryError = validateSalary(it) },
                label = { Text("Gaji (Rp)") },
                isError = salaryError != null,
                supportingText = { if (salaryError != null) Text(salaryError!!, color = MaterialTheme.colorScheme.error) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = joinDate,
                onValueChange = { joinDate = it; dateError = validateJoinDate(it) },
                label = { Text("Tanggal Bergabung (YYYY-MM-DD)") },
                isError = dateError != null,
                supportingText = { if (dateError != null) Text(dateError!!, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (validateAll()) {
                        val employee = Employee(
                            id = if (isEditMode) employeeId else 0,
                            name = name.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            position = position.trim(),
                            department = department.trim(),
                            salary = salary.replace(",", ".").toDoubleOrNull() ?: 0.0,
                            joinDate = joinDate.trim()
                        )
                        if (isEditMode) {
                            employeeViewModel.updateEmployee(employeeId, employee) {}
                        } else {
                            employeeViewModel.createEmployee(employee) {}
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isEditMode) "Update Karyawan" else "Tambah Karyawan")
            }
        }
        } // akhir else (loadingDetail)
    }
}

// Validator functions
fun validateName(value: String): String? {
    if (value.isBlank()) return "Nama tidak boleh kosong"
    if (value.trim().length < 3) return "Nama minimal 3 karakter"
    return null
}

fun validateEmail(value: String): String? {
    if (value.isBlank()) return "Email tidak boleh kosong"
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(value).matches()) return "Format email tidak valid"
    return null
}

fun validatePhone(value: String): String? {
    if (value.isBlank()) return null
    if (!value.matches(Regex("^[0-9+\\-\\s]{10,15}$"))) return "Nomor telepon tidak valid"
    return null
}

fun validatePosition(value: String): String? {
    if (value.isBlank()) return "Jabatan tidak boleh kosong"
    if (value.trim().length < 2) return "Jabatan minimal 2 karakter"
    return null
}

fun validateDepartment(value: String): String? {
    if (value.isBlank()) return "Departemen tidak boleh kosong"
    if (value.trim().length < 2) return "Departemen minimal 2 karakter"
    return null
}

fun validateSalary(value: String): String? {
    if (value.isBlank()) return null // Salary optional
    val number = value.replace(",", ".").toDoubleOrNull() ?: return "Gaji harus berupa angka"
    if (number < 0) return "Gaji tidak boleh negatif"
    if (number > 99_999_999_999.0) return "Melebihi batas maksimum (Rp 99.999.999.999)"
    return null
}

fun validateJoinDate(value: String): String? {
    if (value.isBlank()) return null // Join date optional
    return try {
        val date = LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE)
        if (date.isAfter(LocalDate.now())) {
            "Tanggal bergabung tidak boleh masa depan"
        } else null
    } catch (e: DateTimeParseException) {
        "Format harus YYYY-MM-DD (contoh: 2024-01-15)"
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddEditScreenPreview() {
    EmployeeAppTheme {
        AddEditScreen(onBack = {})
    }
}
