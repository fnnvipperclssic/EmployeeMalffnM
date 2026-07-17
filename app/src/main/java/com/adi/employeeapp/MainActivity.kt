package com.adi.employeeapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.adi.employeeapp.navigation.AppNavGraph
import com.adi.employeeapp.ui.theme.EmployeeAppTheme
import com.adi.employeeapp.util.SecurityUtils

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // =====================================================
        // FLAG_SECURE: Mencegah screenshot dan screen recording
        // Data gaji karyawan sensitif, tidak boleh di-screenshot
        // =====================================================
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()
        setContent {
            EmployeeAppTheme {
                // Deteksi root device
                val isRooted = remember { SecurityUtils.isDeviceRooted() }
                var userAcknowledged by remember { mutableStateOf(!isRooted) }

                if (!userAcknowledged) {
                    // Tampilkan peringatan jika device di-root
                    AlertDialog(
                        onDismissRequest = { /* Tidak bisa dismiss */ },
                        title = { Text("Peringatan Keamanan") },
                        text = {
                            Text(
                                "Device ini terdeteksi telah di-root atau dimodifikasi.\n\n" +
                                        "Keamanan data sensitif (termasuk data gaji karyawan) tidak terjamin.\n\n" +
                                        "Sangat disarankan untuk tidak menggunakan aplikasi ini di device yang sudah di-root."
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { userAcknowledged = true }
                            ) {
                                Text("Lanjutkan (Risiko Sendiri)", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )
                } else {
                    // Tampilkan aplikasi utama
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppNavGraph()
                    }
                }
            }
        }
    }
}
