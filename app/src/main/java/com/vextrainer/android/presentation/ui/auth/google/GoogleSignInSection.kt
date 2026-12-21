package com.vextrainer.android.presentation.ui.auth.google

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vextrainer.android.R

/**
 * "or" divider plus the "Continue with Google" button, its error line and,
 * when the API needs one, a prompt for the user's full name. Drop-in for the
 * sign-in and sign-up screens; [onSignedIn] runs once the session is saved.
 */
@Composable
fun GoogleSignInSection(
    onSignedIn: () -> Unit,
    viewModel: GoogleSignInViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.signedIn.collect { onSignedIn() }
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text  = stringResource(R.string.auth_or),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick  = { viewModel.signIn(context) },
            enabled  = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (state.isLoading && !state.askForName) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Image(
                    painter            = painterResource(R.drawable.ic_google_g),
                    contentDescription = null,
                    modifier           = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.auth_continue_with_google), style = MaterialTheme.typography.labelLarge)
            }
        }

        state.error?.let { err ->
            Spacer(Modifier.height(8.dp))
            Text(
                text     = err,
                color    = MaterialTheme.colorScheme.error,
                style    = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (state.askForName) {
        AlertDialog(
            onDismissRequest = { if (!state.isLoading) viewModel.dismissNamePrompt() },
            title = { Text(stringResource(R.string.auth_google_name_title)) },
            text = {
                Column {
                    Text(
                        text  = stringResource(R.string.auth_google_name_message),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value           = state.name,
                        onValueChange   = viewModel::onNameChange,
                        label           = { Text(stringResource(R.string.label_full_name)) },
                        singleLine      = true,
                        isError         = state.nameError != null,
                        supportingText  = state.nameError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction      = ImeAction.Done
                        ),
                        modifier        = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::submitName, enabled = !state.isLoading) {
                    if (state.isLoading)
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else
                        Text(stringResource(R.string.auth_google_name_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissNamePrompt, enabled = !state.isLoading) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
