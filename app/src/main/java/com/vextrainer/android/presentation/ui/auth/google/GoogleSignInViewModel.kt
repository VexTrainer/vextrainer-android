package com.vextrainer.android.presentation.ui.auth.google

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vextrainer.android.domain.model.auth.ExternalLoginCodes
import com.vextrainer.android.domain.model.auth.ExternalLoginException
import com.vextrainer.android.domain.usecase.auth.ExternalLoginUseCase
import com.vextrainer.android.presentation.ui.auth.register.validateFullName
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoogleSignInUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    /** The API needs a name to create the account: show the name prompt. */
    val askForName: Boolean = false,
    val name: String = "",
    val nameError: String? = null
)

/**
 * Drives "Continue with Google" on the sign-in and sign-up screens. One flow
 * for both: the API signs in an existing account or creates a new one.
 */
@HiltViewModel
class GoogleSignInViewModel @Inject constructor(
    private val externalLogin: ExternalLoginUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(GoogleSignInUiState())
    val uiState: StateFlow<GoogleSignInUiState> = _uiState.asStateFlow()

    /** Emits once when the user is signed in. */
    private val _signedIn = Channel<Unit>()
    val signedIn = _signedIn.receiveAsFlow()

    /** Kept while the name prompt is open, to send again with the name. */
    private var pending: GoogleIdTokenResult.Success? = null

    fun signIn(activityContext: Context) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = GoogleSignIn.requestIdToken(activityContext)) {
                is GoogleIdTokenResult.Success   -> submit(result, fullName = null)
                GoogleIdTokenResult.Cancelled    -> _uiState.update { it.copy(isLoading = false) }
                GoogleIdTokenResult.NoAccount    -> _uiState.update {
                    it.copy(isLoading = false, error = "No Google account is available on this device. Add one in Settings, then try again.")
                }
                is GoogleIdTokenResult.Failed    -> _uiState.update {
                    it.copy(isLoading = false, error = "Sign in with Google failed. Please try again.")
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }

    fun submitName() {
        val token = pending ?: return
        val error = validateFullName(_uiState.value.name)
        if (error != null) {
            _uiState.update { it.copy(nameError = error) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            submit(token, fullName = _uiState.value.name.trim())
        }
    }

    fun dismissNamePrompt() {
        pending = null
        _uiState.update { GoogleSignInUiState() }
    }

    private suspend fun submit(token: GoogleIdTokenResult.Success, fullName: String?) {
        externalLogin("google", token.idToken, token.nonce, fullName)
            .onSuccess {
                pending = null
                _uiState.update { GoogleSignInUiState() }
                _signedIn.send(Unit)
            }
            .onFailure { e ->
                val code = (e as? ExternalLoginException)?.resultCode
                if (code == ExternalLoginCodes.NAME_REQUIRED) {
                    // New account without a usable name: ask, then send the same token again.
                    pending = token
                    val suggested = token.displayName?.takeIf { validateFullName(it) == null }.orEmpty()
                    _uiState.update {
                        it.copy(
                            isLoading  = false,
                            askForName = true,
                            name       = if (fullName == null) suggested else it.name,
                            nameError  = if (fullName != null) e.message else null
                        )
                    }
                } else {
                    pending = null
                    _uiState.update {
                        it.copy(
                            isLoading  = false,
                            askForName = false,
                            error      = when (code) {
                                ExternalLoginCodes.NOT_ACTIVE, ExternalLoginCodes.PROVIDER_OFF -> e.message
                                else -> "Sign in with Google failed. Please try again."
                            }
                        )
                    }
                }
            }
    }
}
