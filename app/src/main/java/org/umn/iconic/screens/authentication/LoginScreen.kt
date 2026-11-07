    package org.umn.iconic.screens.authentication

    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Email
    import androidx.compose.material.icons.filled.Lock
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.PasswordVisualTransformation
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.lifecycle.viewmodel.compose.viewModel
    import org.umn.iconic.components.IconicLogo
    import org.umn.iconic.ui.theme.*

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun LoginScreen(
        viewModel: AuthViewModel = viewModel(), // 1. Tambahkan parameter ViewModel
        onLoginSuccess: () -> Unit,
        onNavigateToSignup: () -> Unit
    ) {
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }

        // 2. Tangkap pesan error dari ViewModel
        val errorMessage by viewModel.errorMessage.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo Aplikasi
            IconicLogo()

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Welcome Back to Iconic",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = PurplePrimaryDark
            )
            Text(
                text = "Connect with UMN peers instantly",
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Tampilkan pesan error jika login gagal / input kosong
            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Input Email UMN
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Student Email (@umn.ac.id)") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = PurplePrimary) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Input Password
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = PurplePrimary) },
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 4. Tombol Login dihubungkan ke fungsi loginUser di ViewModel
            Button(
                onClick = {
                    viewModel.loginUser(
                        email = email,
                        password = password,
                        onSuccess = {
                            onLoginSuccess() // Berhasil login, pindah ke halaman utama/home
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) {
                Text("Log In", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tombol Pindah ke Sign Up
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Don't have an account?", fontSize = 12.sp, color = TextSecondary)
                TextButton(onClick = { onNavigateToSignup() }) {
                    Text("Sign Up", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                }
            }
        }
    }