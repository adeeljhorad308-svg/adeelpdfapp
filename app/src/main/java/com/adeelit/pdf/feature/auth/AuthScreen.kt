package com.adeelit.pdf.feature.auth

import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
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
import com.adeelit.pdf.data.repository.AllowedDomainsProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AuthScreenMode {
    LOGIN, SIGN_UP, FORGOT_PASSWORD, VERIFICATION_SENT
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthScreen(
    onBackClick: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var mode by remember { mutableStateOf(AuthScreenMode.LOGIN) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var resendCooldown by remember { mutableStateOf(60) }

    val nameRequester = remember { BringIntoViewRequester() }
    val emailRequester = remember { BringIntoViewRequester() }
    val passwordRequester = remember { BringIntoViewRequester() }
    val confirmPasswordRequester = remember { BringIntoViewRequester() }

    val isEmailAllowed = remember(email) { email.isBlank() || AllowedDomainsProvider.isDomainAllowed(email) }
    val inlineEmailError = if (email.isNotBlank() && !isEmailAllowed) {
        "Use your university email (…@student.uol.edu.pk)"
    } else null

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            onSuccess()
        } else if (uiState is AuthUiState.VerificationSent) {
            mode = AuthScreenMode.VERIFICATION_SENT
            resendCooldown = 60
        }
    }

    LaunchedEffect(resendCooldown, mode) {
        if (mode == AuthScreenMode.VERIFICATION_SENT && resendCooldown > 0) {
            delay(1000L)
            resendCooldown--
        }
    }

    Scaffold(
        topBar = {
            AdeelTopBar(
                title = when (mode) {
                    AuthScreenMode.LOGIN -> "Sign in"
                    AuthScreenMode.SIGN_UP -> "Create Account"
                    AuthScreenMode.FORGOT_PASSWORD -> "Forgot Password"
                    AuthScreenMode.VERIFICATION_SENT -> "Check your inbox"
                },
                onBackClick = onBackClick
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(Dimens.SpaceXl),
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
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceXs))
            Text(
                text = stringResource(R.string.s_use_your_student_uol_edu_pk_account),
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
                        text = "We sent a verification link to $email. Please check your inbox and click the link to verify your account.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceXl))

                    if (uiState is AuthUiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    } else {
                        PrimaryButton(
                            text = stringResource(R.string.s_i_verified_continue),
                            onClick = {
                                viewModel.checkEmailVerification()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))

                        SecondaryButton(
                            text = if (resendCooldown > 0) "Resend (${resendCooldown}s)" else "Resend verification email",
                            onClick = {
                                if (resendCooldown == 0) {
                                    viewModel.resendVerificationEmail {
                                        resendCooldown = 60
                                        Toast.makeText(context, context.getString(R.string.msg_verification_resent), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = resendCooldown == 0,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpaceLg))

                    TextButton(onClick = {
                        mode = AuthScreenMode.LOGIN
                        viewModel.resetState()
                    }) {
                        Text(stringResource(R.string.s_back_to_sign_in))
                    }
                }
                else -> {
                    if (mode == AuthScreenMode.LOGIN) {
                        PrimaryButton(
                            text = stringResource(R.string.s_continue_with_google),
                            onClick = { viewModel.signInWithGoogle(context) },
                            minHeight = Dimens.ButtonHeightHero
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceLg))
                        Text(
                            text = stringResource(R.string.s_or_use_university_email),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceLg))
                    }

                    if (mode == AuthScreenMode.SIGN_UP) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.s_full_name)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(nameRequester)
                                .onFocusChanged { if (it.isFocused) coroutineScope.launch { nameRequester.bringIntoView() } }
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.s_university_email)) },
                        isError = inlineEmailError != null,
                        supportingText = { Text(inlineEmailError ?: "e.g. 70144738@student.uol.edu.pk") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = if (mode == AuthScreenMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            onDone = {
                                if (mode == AuthScreenMode.FORGOT_PASSWORD && email.isNotBlank()) {
                                    if (AllowedDomainsProvider.isDomainAllowed(email.trim())) {
                                        viewModel.sendPasswordReset(email.trim())
                                    }
                                }
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(emailRequester)
                            .onFocusChanged { if (it.isFocused) coroutineScope.launch { emailRequester.bringIntoView() } }
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceMd))

                    if (mode != AuthScreenMode.FORGOT_PASSWORD) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(R.string.s_password)) },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (mode == AuthScreenMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                onDone = {
                                    if (mode == AuthScreenMode.LOGIN && email.isNotBlank() && password.isNotBlank()) {
                                        val enteredPass = password
                                        password = ""
                                        confirmPassword = ""
                                        viewModel.signIn(email.trim(), enteredPass)
                                    }
                                }
                            ),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        painter = painterResource(id = if (passwordVisible) com.adeelit.pdf.R.drawable.ic_sym_visibility_off else com.adeelit.pdf.R.drawable.ic_sym_visibility),
                                        contentDescription = stringResource(if (passwordVisible) com.adeelit.pdf.R.string.a11y_hide_password else com.adeelit.pdf.R.string.a11y_show_password)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(passwordRequester)
                                .onFocusChanged { if (it.isFocused) coroutineScope.launch { passwordRequester.bringIntoView() } }
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                    }

                    if (mode == AuthScreenMode.SIGN_UP) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(stringResource(R.string.s_confirm_password)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (mode == AuthScreenMode.SIGN_UP && email.isNotBlank() && password.isNotBlank()) {
                                        val enteredPass = password
                                        password = ""
                                        confirmPassword = ""
                                        viewModel.signUp(name.trim(), email.trim(), enteredPass)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(confirmPasswordRequester)
                                .onFocusChanged { if (it.isFocused) coroutineScope.launch { confirmPasswordRequester.bringIntoView() } }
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
                                    AuthScreenMode.LOGIN -> {
                                        val enteredPass = password
                                        password = ""
                                        confirmPassword = ""
                                        viewModel.signIn(email.trim(), enteredPass)
                                    }
                                    AuthScreenMode.SIGN_UP -> {
                                        val enteredPass = password
                                        password = ""
                                        confirmPassword = ""
                                        viewModel.signUp(name.trim(), email.trim(), enteredPass)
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
                            TextButton(onClick = {
                                mode = AuthScreenMode.FORGOT_PASSWORD
                                viewModel.resetState()
                            }) {
                                Text(stringResource(R.string.s_forgot_password))
                            }
                            TextButton(onClick = {
                                mode = AuthScreenMode.SIGN_UP
                                viewModel.resetState()
                            }) {
                                Text(stringResource(R.string.s_create_account))
                            }
                        } else {
                            TextButton(onClick = {
                                mode = AuthScreenMode.LOGIN
                                viewModel.resetState()
                            }) {
                                Text(stringResource(R.string.s_back_to_sign_in))
                            }
                        }
                    }
                }
            }
        }
    }
}
