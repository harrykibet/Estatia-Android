package com.estatia.realestate.apps.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estatia.realestate.apps.core.architecture.annotations.Data.UiState
import com.estatia.realestate.apps.core.architecture.annotations.Identity.ViewModelMarker
import com.estatia.realestate.apps.core.common.exceptions.AppResult
import com.estatia.realestate.apps.core.common.exceptions.AuthException
import com.estatia.realestate.apps.core.common.exceptions.getOrNull
import com.estatia.realestate.apps.core.domain.repository.IUserRepository
import com.estatia.realestate.apps.core.domain.security.IAuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for settings and explicitly linking sign-in providers.
 *
 * Exactly one StateFlow owns persistent screen state. Account-link progress,
 * provider status, errors, and the settings content are fields of that state.
 */
@ViewModelMarker
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDataRepository: IUserRepository,
    private val authRepository: IAuthRepository,
) : ViewModel() {
    private val initialGoogleAccountLinkState = GoogleAccountLinkUiState(
        isLinked = authRepository.getCurrentUser()
            .getOrNull()
            ?.providerIds
            ?.contains(GOOGLE_PROVIDER_ID) == true,
    )

    private val _settingsUiState = MutableStateFlow<SettingsUiState>(
        SettingsUiState.Loading,
    )
    val settingsUiState = _settingsUiState.asStateFlow()

    init {
        viewModelScope.launch {
            userDataRepository.userData.collect {
                _settingsUiState.update { currentState ->
                    val linkState = (currentState as? SettingsUiState.Success)
                        ?.googleAccountLink
                        ?: initialGoogleAccountLinkState
                    SettingsUiState.Success(
                        settings = UserEditableSettings(),
                        googleAccountLink = linkState,
                    )
                }
            }
        }
    }

    /**
     * Links the supplied Google ID token to the current Firebase user.
     * The remote adapter uses linkWithCredential and verifies UID continuity.
     */
    fun linkGoogleAccount(idToken: String) {
        val linkState = (_settingsUiState.value as? SettingsUiState.Success)
            ?.googleAccountLink
            ?: return

        if (linkState.isLinking || linkState.isLinked) {
            return
        }

        if (idToken.isBlank()) {
            onGoogleCredentialRequestFailed()
            return
        }

        viewModelScope.launch {
            updateGoogleAccountLinkState {
                it.copy(isLinking = true, message = null, isError = false)
            }

            when (val result = authRepository.linkGoogleAccount(idToken)) {
                is AppResult.Success -> {
                    val linked = result.data.providerIds.contains(GOOGLE_PROVIDER_ID)
                    updateGoogleAccountLinkState {
                        it.copy(
                            isLinked = linked,
                            isLinking = false,
                            message = if (linked) {
                                "Google sign-in is now linked to this Estatia account."
                            } else {
                                "Google could not be linked. Please try again."
                            },
                            isError = !linked,
                        )
                    }
                }

                is AppResult.Error -> {
                    updateGoogleAccountLinkState {
                        it.copy(
                            isLinking = false,
                            message = linkFailureMessage(result.exception),
                            isError = true,
                        )
                    }
                }
            }
        }
    }

    /** Reports a credential-picker failure without exposing provider diagnostics. */
    fun onGoogleCredentialRequestFailed() {
        updateGoogleAccountLinkState {
            it.copy(
                isLinking = false,
                message = "Google sign-in could not be completed. No account changes were made.",
                isError = true,
            )
        }
    }

    private fun updateGoogleAccountLinkState(
        transform: (GoogleAccountLinkUiState) -> GoogleAccountLinkUiState,
    ) {
        _settingsUiState.update { currentState ->
            if (currentState is SettingsUiState.Success) {
                currentState.copy(
                    googleAccountLink = transform(currentState.googleAccountLink),
                )
            } else {
                currentState
            }
        }
    }

    private fun linkFailureMessage(error: Throwable): String = when (error) {
        AuthException.UserAlreadyExists ->
            "This Google account is already linked to another Estatia account. Sign in to that account first; accounts are not merged by email."
        AuthException.UserNotAuthenticated ->
            "Your Estatia session is no longer active. Sign in again before linking Google."
        AuthException.InvalidCredentials ->
            "Google could not verify this credential. Please choose your Google account and try again."
        else ->
            "Google could not be linked. Please try again. Your current Estatia account has not been replaced."
    }

    private companion object {
        const val GOOGLE_PROVIDER_ID = "google.com"
    }
}

/** Represents the settings which the user can edit within the app. */
@UiState
data class UserEditableSettings(val placeholder: String = "")

@UiState
sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Success(
        val settings: UserEditableSettings,
        val googleAccountLink: GoogleAccountLinkUiState = GoogleAccountLinkUiState(),
    ) : SettingsUiState
}

@UiState
data class GoogleAccountLinkUiState(
    val isLinked: Boolean = false,
    val isLinking: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)
