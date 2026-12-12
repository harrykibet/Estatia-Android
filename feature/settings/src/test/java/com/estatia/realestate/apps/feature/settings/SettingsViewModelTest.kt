package com.estatia.realestate.apps.feature.settings

import app.cash.turbine.test
import com.estatia.realestate.apps.core.common.exceptions.AppResult
import com.estatia.realestate.apps.core.domain.repository.IUserRepository
import com.estatia.realestate.apps.core.domain.security.IAuthRepository
import com.estatia.realestate.apps.core.testing.fixtures.AuthFixtures
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SettingsViewModelTest {

    private lateinit var userRepository: IUserRepository
    private lateinit var authRepository: IAuthRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        userRepository = mockk()
        authRepository = mockk()
        every { userRepository.userData } returns MutableStateFlow(mockk(relaxed = true))
        every { authRepository.getCurrentUser() } returns AppResult.Success(null)
    }

    @Test
    fun `Google provider state reflects the current Firebase user`() = runTest {
        every { authRepository.getCurrentUser() } returns AppResult.Success(
            AuthFixtures.default().copy(providerIds = setOf("google.com"))
        )

        viewModel = SettingsViewModel(userRepository, authRepository)

        viewModel.settingsUiState.test {
            assertTrue(awaitItem() is SettingsUiState.Loading)
            val state = awaitItem() as SettingsUiState.Success
            assertTrue(state.googleAccountLink.isLinked)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `link result updates the single Settings UI state`() = runTest {
        val linkedUser = AuthFixtures.default().copy(
            providerIds = setOf("apple.com", "google.com")
        )
        coEvery {
            authRepository.linkGoogleAccount("google-id-token")
        } returns AppResult.Success(linkedUser)

        viewModel = SettingsViewModel(userRepository, authRepository)
        advanceUntilIdle()

        viewModel.linkGoogleAccount("google-id-token")
        advanceUntilIdle()

        val state = viewModel.settingsUiState.value as SettingsUiState.Success
        assertTrue(state.googleAccountLink.isLinked)
        assertTrue(!state.googleAccountLink.isLinking)
    }

    @Test
    fun `settingsUiState eventually becomes Success`() = runTest {
        viewModel = SettingsViewModel(userRepository, authRepository)

        viewModel.settingsUiState.test {
            assertTrue(awaitItem() is SettingsUiState.Loading)
            assertTrue(awaitItem() is SettingsUiState.Success)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
