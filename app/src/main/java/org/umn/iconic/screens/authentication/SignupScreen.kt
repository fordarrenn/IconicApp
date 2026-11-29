package org.umn.iconic.screens.authentication

import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.iconic.components.IconicLogo
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SignupScreen(
    viewModel: AuthViewModel = viewModel(),
    onSignupSuccess: (String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val errorMessage by viewModel.errorMessage.collectAsState()

    val isEmailError =
        errorMessage?.contains("Email", ignoreCase = true) == true

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val context = LocalContext.current

    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    var nameFocused by remember { mutableStateOf(false) }
    var studentIdFocused by remember { mutableStateOf(false) }
    var emailFocused by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }

    val nameBringIntoViewRequester = remember {
        BringIntoViewRequester()
    }
    val studentIdBringIntoViewRequester = remember {
        BringIntoViewRequester()
    }
    val emailBringIntoViewRequester = remember {
        BringIntoViewRequester()
    }
    val passwordBringIntoViewRequester = remember {
        BringIntoViewRequester()
    }

    LaunchedEffect(Unit) {
        viewModel.clearError()
    }

    LaunchedEffect(imeVisible, nameFocused) {
        if (imeVisible && nameFocused) {
            nameBringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(imeVisible, studentIdFocused) {
        if (imeVisible && studentIdFocused) {
            studentIdBringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(imeVisible, emailFocused) {
        if (imeVisible && emailFocused) {
            emailBringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(imeVisible, passwordFocused) {
        if (imeVisible && passwordFocused) {
            passwordBringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(imeVisible) {
        if (!imeVisible) {
            scrollState.scrollTo(0)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(AppBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .heightIn(min = maxHeight)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IconicLogo()

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Create Iconic Account",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = PurplePrimaryDark
            )

            Text(
                text = "Multimedia Nusantara University Student Platform",
                fontSize = 11.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                },
                label = {
                    Text("Full Name")
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = PurplePrimary
                    )
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(nameBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        nameFocused = focusState.isFocused

                        if (focusState.isFocused) {
                            view.post {
                                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showSoftInput(view, InputMethodManager.SHOW_FORCED)
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = studentId,
                onValueChange = {
                    studentId = it
                },
                label = {
                    Text("Student ID (NIM)")
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Badge,
                        contentDescription = null,
                        tint = PurplePrimary
                    )
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(studentIdBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        studentIdFocused = focusState.isFocused

                        if (focusState.isFocused) {
                            view.post {
                                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showSoftInput(view, InputMethodManager.SHOW_FORCED)
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                },
                label = {
                    Text("Email (UMN / Gmail / Yahoo)")
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Email,
                        contentDescription = null,
                        tint = PurplePrimary
                    )
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                isError = isEmailError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(emailBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        emailFocused = focusState.isFocused

                        if (focusState.isFocused) {
                            view.post {
                                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showSoftInput(view, InputMethodManager.SHOW_FORCED)
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                },
                label = {
                    Text("Password")
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = PurplePrimary
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = PurplePrimary
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(passwordBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        passwordFocused = focusState.isFocused

                        if (focusState.isFocused) {
                            view.post {
                                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showSoftInput(view, InputMethodManager.SHOW_FORCED)
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val registeredEmail = email.trim()

                    keyboardController?.hide()

                    viewModel.registerUser(
                        name = name,
                        studentId = studentId,
                        email = registeredEmail,
                        password = password,
                        onSuccess = {
                            onSignupSuccess(registeredEmail)
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurplePrimary
                )
            ) {
                Text(
                    "Create Account",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Already have an account?",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                TextButton(
                    onClick = {
                        keyboardController?.hide()
                        viewModel.clearError()
                        onNavigateToLogin()
                    }
                ) {
                    Text(
                        "Log In",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PurplePrimary
                    )
                }
            }
        }
    }
}