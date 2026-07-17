package com.adi.employeeapp.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adi.employeeapp.model.Employee
import com.adi.employeeapp.ui.theme.EmployeeAppTheme
import com.adi.employeeapp.util.Result
import com.adi.employeeapp.util.SecureStorage
import com.adi.employeeapp.viewmodel.EmployeeViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeListScreen(
    employeeViewModel: EmployeeViewModel = viewModel(),
    onAddClick: () -> Unit,
    onDetailClick: (Int) -> Unit,
    onLogout: () -> Unit
) {
    val employeesState by employeeViewModel.employeeState.collectAsState()
    val context = LocalContext.current
    val username = SecureStorage.getUsername(context)

    var searchQuery by remember { mutableStateOf("") }
    var selectedDepartment by remember { mutableStateOf("Semua") }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var employeeToDelete by remember { mutableStateOf<Employee?>(null) }

    val departments = listOf("Semua", "Engineering", "Design", "IT Security", "Management")
    val snackbarHostState = remember { SnackbarHostState() }

    // Handle operation state (create, update, delete)
    val operationState by employeeViewModel.operationState.collectAsState()
    val lastActionName by employeeViewModel.lastActionName.collectAsState()

    LaunchedEffect(operationState) {
        when (val state = operationState) {
            is Result.Success -> {
                snackbarHostState.showSnackbar("$lastActionName berhasil diproses")
                employeeViewModel.resetOperationState()
            }
            is Result.Error -> {
                snackbarHostState.showSnackbar(state.message)
                employeeViewModel.resetOperationState()
            }
            else -> {}
        }
    }

    // Scaffold dengan TopBar dan FloatingActionButton
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Karyawan - $username") },
                actions = {
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Karyawan")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    employeeViewModel.searchWithDebounce(it)
                },
                label = { Text("Cari karyawan...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            employeeViewModel.getAllEmployees()
                        }) {
                            Icon(Icons.Default.Clear, null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                singleLine = true
            )

            // Filter Department Dropdown
            FilterDepartmentDropdown(
                departments = departments,
                selectedDepartment = selectedDepartment,
                onDepartmentSelected = { department ->
                    selectedDepartment = department
                    val filterDept = if (department == "Semua") "" else department
                    employeeViewModel.getAllEmployees(searchQuery, filterDept)
                }
            )

            // Konten utama (Loading / Error / Success)
            when (val state = employeesState) {
                is Result.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is Result.Error -> {
                    ErrorView(message = state.message) {
                        employeeViewModel.getAllEmployees(searchQuery, if (selectedDepartment == "Semua") "" else selectedDepartment)
                    }
                }
                is Result.Success -> {
                    if (state.data.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tidak ada data karyawan")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(state.data) { employee ->
                                EmployeeListItem(
                                    employee = employee,
                                    onClick = { onDetailClick(employee.id) },
                                    onDelete = { employeeToDelete = employee }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog konfirmasi logout
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout") },
            text = { Text("Apakah Anda yakin ingin logout?") },
            confirmButton = {
                TextButton(onClick = {
                    // JANGAN dismiss dialog dulu — onLogout() akan navigasi,
                    // dialog + seluruh screen otomatis hilang saat pindah ke login
                    onLogout()
                }) {
                    Text("Ya, Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog konfirmasi hapus
    employeeToDelete?.let { employee ->
        AlertDialog(
            onDismissRequest = { employeeToDelete = null },
            title = { Text("Hapus ${employee.name}?") },
            text = { Text("Data karyawan ini akan dihapus secara permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    employeeViewModel.deleteEmployee(employee.id, employee.name)
                    employeeToDelete = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { employeeToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDepartmentDropdown(
    departments: List<String>,
    selectedDepartment: String,
    onDepartmentSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = selectedDepartment,
            onValueChange = {},
            readOnly = true,
            label = { Text("Filter Departemen") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            departments.forEach { dept ->
                DropdownMenuItem(
                    text = { Text(dept) },
                    onClick = {
                        onDepartmentSelected(dept)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun EmployeeListItem(
    employee: Employee,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val rupiahFormat = NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("id-ID"))

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = employee.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = employee.position,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = employee.department,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = rupiahFormat.format(employee.salary),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onRetry) {
                Text("Coba Lagi")
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun EmployeeListScreenPreview() {
    EmployeeAppTheme {
        EmployeeListScreen(
            onAddClick = {},
            onDetailClick = {},
            onLogout = {}
        )
    }
}
