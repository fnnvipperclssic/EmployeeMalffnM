package com.adi.employeeapp.ui.theme


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adi.employeeapp.model.Employee
import com.adi.employeeapp.ui.theme.EmployeeAppTheme
import com.adi.employeeapp.util.Result
import com.adi.employeeapp.viewmodel.EmployeeViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    employeeId: Int,
    employeeViewModel: EmployeeViewModel = viewModel(),
    onEditClick: (Int) -> Unit,
    onBack: () -> Unit
) {
    val detailState by employeeViewModel.detailState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(employeeId) {
        employeeViewModel.getEmployeeById(employeeId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Karyawan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditClick(employeeId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = detailState) {
                is Result.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is Result.Error -> {
                    ErrorView(message = state.message) {
                        employeeViewModel.getEmployeeById(employeeId)
                    }
                }
                is Result.Success -> {
                    EmployeeDetailContent(employee = state.data)
                }
                null -> {}
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Karyawan") },
            text = { Text("Apakah Anda yakin ingin menghapus karyawan ini?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        employeeViewModel.deleteEmployee(employeeId)
                        showDeleteDialog = false
                        onBack()
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun EmployeeDetailContent(employee: Employee) {
    val rupiahFormat = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("id-ID"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        DetailRow(label = "Nama", value = employee.name)
        DetailRow(label = "Email", value = employee.email)
        DetailRow(label = "No. HP", value = employee.phone.ifEmpty { "-" })
        DetailRow(label = "Jabatan", value = employee.position)
        DetailRow(label = "Departemen", value = employee.department.ifEmpty { "-" })
        DetailRow(label = "Gaji", value = rupiahFormat.format(employee.salary))
        DetailRow(label = "Tanggal Bergabung", value = employee.joinDate.ifEmpty { "-" })
        DetailRow(
            label = "Status",
            value = if (employee.isActive == 1) "Aktif" else "Tidak Aktif"
        )
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DetailScreenPreview() {
    EmployeeAppTheme {
        val sampleEmployee = Employee(
            id = 1,
            name = "Budi Santoso",
            email = "budi@co.id",
            phone = "081234567890",
            position = "Backend Dev",
            department = "Engineering",
            salary = 8500000.0,
            joinDate = "2022-01-15",
            isActive = 1
        )
        EmployeeDetailContent(employee = sampleEmployee)
    }
}
