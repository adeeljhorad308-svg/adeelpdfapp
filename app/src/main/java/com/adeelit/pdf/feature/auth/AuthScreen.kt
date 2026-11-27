package com.adeelit.pdf.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens

enum class AuthScreenMode {
    LOGIN, SIGN_UP, FORGOT_PASSWORD, VERIFICATION_SENT
}

@Composable
fun AuthScreen(
    onBackClick: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AuthScreenMode.LOGIN) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            onSuccess()
        } else if (uiState is AuthUiState.VerificationSent) {
            mode = AuthScreenMode.VERIFICATION_SENT
        }
    }

    Scaffold(
        topBar = {
            AdeelTopBar(
                title = "Sign in",
                onBackClick = onBackClick
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.SpaceXl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top branding
            Icon(
                painter = painterResource(id = R.drawable.ic_adeel_mark),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceSm))
            Text(
                text = "Adeel PDF",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceXs))
            Text(
                text = "Use your @student.uol.edu.pk account",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceXl))

            if (uiState is AuthUiState.Error) {
                Text(
                    text = (uiState as AuthUiState.Error).message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = Dimens.SpaceMd)
                )
            }

            when (mode) {
                AuthScreenMode.VERIFICATION_SENT -> {
                    Text(
                        text = "A verification email has been sent to your university email address ($email). Please check your inbox and verify your account.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceXl))
                    PrimaryButton(
                        text = "Back to Sign in",
                        onClick = {
                            mode = AuthScreenMode.LOGIN
                            viewModel.resetState()
                        }
                    )
                }
                else -> {
                    if (mode == AuthScreenMode.LOGIN) {
                        PrimaryButton(
                            text = "Continue with Google",
                            onClick = { viewModel.signInWithGoogle(context) },
                            minHeight = Dimens.ButtonHeightHero
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceLg))
                        Text(
                            text = "Or use university email",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceLg))
                    }

                    if (mode == AuthScreenMode.SIGN_UP) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("University email") },
                        supportingText = { Text("e.g. 70144738@student.uol.edu.pk") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceMd))

                    if (mode != AuthScreenMode.FORGOT_PASSWORD) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                    }

                    if (mode == AuthScreenMode.SIGN_UP) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                    }

                    if (uiState is AuthUiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    } else {
                        PrimaryButton(
                            text = when (mode) {
                                AuthScreenMode.LOGIN -> "Sign in with Email"
                                AuthScreenMode.SIGN_UP -> "Sign Up"
                                AuthScreenMode.FORGOT_PASSWORD -> "Send Reset Link"
                                else -> ""
                            },
                            onClick = {
                                when (mode) {
                                    AuthScreenMode.LOGIN -> viewModel.signIn(email.trim(), password)
                                    AuthScreenMode.SIGN_UP -> {
                                        viewModel.signUp(name.trim(), email.trim(), password)
                                    }
                                    AuthScreenMode.FORGOT_PASSWORD -> viewModel.sendPasswordReset(email.trim())
                                    else -> {}
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpaceLg))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (mode == AuthScreenMode.LOGIN) {
                            TextButton(onClick = { mode = AuthScreenMode.FORGOT_PASSWORD }) {
                                Text("Forgot password?")
                            }
                            TextButton(onClick = { mode = AuthScreenMode.SIGN_UP }) {
                                Text("Create account")
                            }
                        } else {
                            TextButton(onClick = { mode = AuthScreenMode.LOGIN }) {
                                Text("Back to Sign in")
                            }
                        }
                    }
                }
            }
        }
    }
}
