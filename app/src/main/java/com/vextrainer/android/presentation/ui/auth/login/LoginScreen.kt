package com.vextrainer.android.presentation.ui.auth.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
// import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
// import androidx.credentials.CreatePasswordRequest
// import androidx.credentials.CredentialManager
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vextrainer.android.R
import com.vextrainer.android.presentation.ui.auth.google.GoogleSignInSection

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: (email: String) -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState          by viewModel.uiState.collectAsStateWithLifecycle()
    // val context           = LocalContext.current
    val focusManager      = LocalFocusManager.current
    var passwordVisible   by remember { mutableStateOf(false) }
    // val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.Success -> onLoginSuccess()
                /* is LoginEvent.Success -> {
                    try {
                        credentialManager.createCredential(
                            context = context,
                            request = CreatePasswordRequest(uiState.email, uiState.password)
                        )
                    } catch (_: Exception) {}
                    onLoginSuccess()
                }*/
                is LoginEvent.NavigateToRegister -> onNavigateToRegister(event.email)
            }
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(48.dp))

            // ── Logo ──────────────────────────────────────────────────────
            // painterResource() cannot load adaptive icons from mipmap (they are
            // XML wrappers, not rasters). ic_launcher_foreground is a plain vector
            // drawable and works correctly. We wrap it in a filled circle to
            // reproduce the full launcher-icon appearance.
            Image(
                painter            = painterResource(R.drawable.logo_vextrainer),
                contentDescription = stringResource(R.string.app_name),
                modifier           = Modifier.size(88.dp)
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text  = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text  = when (uiState.step) {
                    LoginStep.INITIAL    -> stringResource(R.string.login_step_email)
                    LoginStep.PASSWORD   -> stringResource(R.string.login_step_password)
                    LoginStep.RESET_SENT -> stringResource(R.string.login_step_reset_sent)
                },
                style    = MaterialTheme.typography.bodyMedium,
                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 32.dp)
            )

            when (uiState.step) {

                // ── INITIAL: email + 3 buttons ────────────────────────────
                LoginStep.INITIAL -> {
                    EmailField(
                        value         = uiState.email,
                        onValueChange = viewModel::onEmailChange,
                        isError       = uiState.error != null,
                        onDone        = { focusManager.clearFocus(); viewModel.proceedToPassword() }
                    )

                    uiState.error?.let { err ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text     = err,
                            color    = MaterialTheme.colorScheme.error,
                            style    = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (uiState.isUnconfirmed) {
                            TextButton(
                                onClick  = viewModel::resendConfirmation,
                                enabled  = !uiState.isLoading,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Default.MarkEmailRead,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text  = stringResource(R.string.login_resend_confirmation),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick  = { focusManager.clearFocus(); viewModel.proceedToPassword() },
                        enabled  = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(stringResource(R.string.login_sign_in_button), style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick  = { focusManager.clearFocus(); viewModel.resetPassword() },
                        enabled  = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (uiState.isLoading)
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else
                            Text(stringResource(R.string.login_reset_password_button), style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick  = { focusManager.clearFocus(); viewModel.navigateToRegister() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors   = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(stringResource(R.string.login_sign_up_button), style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(Modifier.height(24.dp))

                    // Signs in, or creates the account on first use.
                    GoogleSignInSection(onSignedIn = onLoginSuccess)
                }

                // ── PASSWORD: back + password field + Sign In ─────────────
                LoginStep.PASSWORD -> {
                    TextButton(
                        onClick  = viewModel::backToInitial,
                        modifier = Modifier.align(Alignment.Start).padding(bottom = 4.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            modifier           = Modifier.size(18.dp)
                        )
                        Text(
                            text  = " ${uiState.email}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value                = uiState.password,
                        onValueChange        = viewModel::onPasswordChange,
                        label                = { Text(stringResource(R.string.label_password)) },
                        singleLine           = true,
                        modifier             = Modifier.fillMaxWidth(),
                        visualTransformation = if (passwordVisible) VisualTransformation.None
                                               else PasswordVisualTransformation(),
                        keyboardOptions      = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction    = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus(); viewModel.login()
                        }),
                        trailingIcon = {
                            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                Text(
                                    text  = if (passwordVisible) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        },
                        isError = uiState.error != null
                    )

                    uiState.error?.let { err ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text     = err,
                            color    = MaterialTheme.colorScheme.error,
                            style    = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick  = { focusManager.clearFocus(); viewModel.login() },
                        enabled  = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (uiState.isLoading)
                            CircularProgressIndicator(
                                modifier    = Modifier.size(20.dp),
                                color       = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        else
                            Text(stringResource(R.string.login_sign_in_button), style = MaterialTheme.typography.labelLarge)
                    }
                }

                // ── RESET_SENT ────────────────────────────────────────────
                LoginStep.RESET_SENT -> {
                    Icon(
                        imageVector        = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint               = Color(0xFF2E7D32),
                        modifier           = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text      = uiState.resetMessage ?: "",
                        style     = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color     = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(32.dp))
                    TextButton(onClick = viewModel::backToLogin) {
                        Text(
                            text       = stringResource(R.string.login_back_to_sign_in),
                            style      = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(48.dp))
        }
    }
}

// Shared logo composable

// Private helpers

@Composable
private fun EmailField(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    onDone: () -> Unit
) {
    OutlinedTextField(
        value           = value,
        onValueChange   = onValueChange,
        label           = { Text(stringResource(R.string.label_email)) },
        singleLine      = true,
        modifier        = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction    = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        isError         = isError
    )
}
