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
import com.estatia.realestate.apps.feature.settings.SettingsUiState.Loading
import com.estatia.realestate.apps.feature.settings.SettingsUiState.Success
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * ViewModel for settings and explicitly linking sign-in providers.
 */
@ViewModelMarker
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDataRepository: IUserRepository,
    private val authRepository: IAuthRepository,
) : ViewModel() {
    val settingsUiState: StateFlow<SettingsUiState> =
        userDataRepository.userData
            .map {
                Success(
                    settings = UserEditableSettings(),
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = WhileSubscribed(5.seconds.inWholeMilliseconds),
                initialValue = Loading,
            )

    private val _googleAccountLinkUiState = MutableStateFlow(
        GoogleAccountLinkUiState(
            isLinked = authRepository.getCurrentUser()
                .getOrNull()
                ?.providerIds
                ?.contains(GOOGLE_PROVIDER_ID) == true,
        ),
    )
    val googleAccountLinkUiState: StateFlow<GoogleAccountLinkUiState> =
        _googleAccountLinkUiState.asStateFlow()

    /**
     * Links the supplied Google ID token to the current Firebase user.
     * The remote adapter uses linkWithCredential and verifies UID continuity.
     */
    fun linkGoogleAccount(idToken: String) {
        if (_googleAccountLinkUiState.value.isLinking ||
            _googleAccountLinkUiState.value.isLinked
        ) {
            return
        }

        if (idToken.isBlank()) {
            onGoogleCredentialRequestFailed()
            return
        }

        viewModelScope.launch {
            _googleAccountLinkUiState.update {
                it.copy(isLinking = true, message = null, isError = false)
            }

            when (val result = authRepository.linkGoogleAccount(idToken)) {
                is AppResult.Success -> {
                    val linked = result.data.providerIds.contains(GOOGLE_PROVIDER_ID)
                    _googleAccountLinkUiState.update {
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
                    _googleAccountLinkUiState.update {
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
        _googleAccountLinkUiState.update {
            it.copy(
                isLinking = false,
                message = "Google sign-in could not be completed. No account changes were made.",
                isError = true,
            )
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
    data class Success(val settings: UserEditableSettings) : SettingsUiState
}

@UiState
data class GoogleAccountLinkUiState(
    val isLinked: Boolean = false,
    val isLinking: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)
