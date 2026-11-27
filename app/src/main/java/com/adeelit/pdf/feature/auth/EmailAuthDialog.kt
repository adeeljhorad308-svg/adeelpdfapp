package com.adeelit.pdf.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.adeelit.pdf.core.designsystem.component.AdeelBottomSheet
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens

enum class AuthMode {
    LOG_IN, SIGN_UP, FORGOT_PASSWORD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailAuthDialog(
    onDismiss: () -> Unit,
    onSignIn: (email: String, pass: String) -> Unit,
    onSignUp: (name: String, email: String, pass: String) -> Unit,
    onPasswordReset: (email: String) -> Unit
) {
    var mode by remember { mutableStateOf(AuthMode.LOG_IN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val titleText = when (mode) {
        AuthMode.LOG_IN -> "Log In with Email"
        AuthMode.SIGN_UP -> "Create Account"
        AuthMode.FORGOT_PASSWORD -> "Reset Password"
    }

    AdeelBottomSheet(
        onDismissRequest = onDismiss,
        title = titleText
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
        ) {
            errorMessage?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (mode == AuthMode.SIGN_UP) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (mode != AuthMode.FORGOT_PASSWORD) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (mode == AuthMode.SIGN_UP) {
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceSm))

            PrimaryButton(
                text = when (mode) {
                    AuthMode.LOG_IN -> "Log In"
                    AuthMode.SIGN_UP -> "Sign Up"
                    AuthMode.FORGOT_PASSWORD -> "Send Reset Link"
                },
                onClick = {
                    errorMessage = null
                    when (mode) {
                        AuthMode.LOG_IN -> {
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = "Please enter email and password"
                            } else {
                                onSignIn(email.trim(), password)
                            }
                        }
                        AuthMode.SIGN_UP -> {
                            if (name.isBlank() || email.isBlank() || password.length < 8) {
                                errorMessage = "Password must be at least 8 characters"
                            } else if (password != confirmPassword) {
                                errorMessage = "Passwords do not match"
                            } else {
                                onSignUp(name.trim(), email.trim(), password)
                            }
                        }
                        AuthMode.FORGOT_PASSWORD -> {
                            if (email.isBlank()) {
                                errorMessage = "Please enter email address"
                            } else {
                                onPasswordReset(email.trim())
                            }
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == AuthMode.LOG_IN) {
                    TextButton(onClick = { mode = AuthMode.FORGOT_PASSWORD }) {
                        Text("Forgot password?")
                    }
                    TextButton(onClick = { mode = AuthMode.SIGN_UP }) {
                        Text("Create account")
                    }
                } else {
                    TextButton(onClick = { mode = AuthMode.LOG_IN }) {
                        Text("Back to Log In")
                    }
                }
            }
        }
    }
}
