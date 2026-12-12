package com.estatia.realestate.apps.core.data.repositories

import com.estatia.realestate.apps.core.network.interfaces.IAuthRemoteDataSource
import com.estatia.realestate.apps.core.domain.analytics.IMetricsTracker
import com.estatia.realestate.apps.core.testing.fixtures.AuthFixtures
import com.estatia.realestate.apps.core.network.db_entities.NetworkUserEntity
import com.estatia.realestate.apps.core.common.exceptions.AppResult
import com.estatia.realestate.apps.core.common.exceptions.getOrNull
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlinx.coroutines.test.runTest

class AuthRepositoryTest {

    private lateinit var remoteDataSource: IAuthRemoteDataSource
    private lateinit var metricsTracker: IMetricsTracker
    private lateinit var repository: AuthRepository

    @Before
    fun setup() {
        remoteDataSource = mockk()
        metricsTracker = mockk(relaxed = true)
        repository = AuthRepository(remoteDataSource, metricsTracker)
    }

    @Test
    fun `linkGoogleAccount preserves the existing account and maps linked provider`() = runTest {
        val existingUid = "apple-first-estatia-user"
        coEvery { remoteDataSource.linkGoogleAccount("google-id-token") } returns
            AppResult.Success(
                NetworkUserEntity(
                    userId = existingUid,
                    displayName = "Apple User",
                    email = "relay@privaterelay.appleid.com",
                    phoneNumber = null,
                    photoUrl = null,
                    isEmailVerified = false,
                    providerIds = setOf("apple.com", "google.com")
                )
            )

        val linkedUser = repository.linkGoogleAccount("google-id-token").getOrNull()

        assertEquals(existingUid, linkedUser?.userId)
        assertTrue(linkedUser?.providerIds?.contains("apple.com") == true)
        assertTrue(linkedUser?.providerIds?.contains("google.com") == true)
    }

    @Test
    fun `getCurrentUser returns mapped domain user from remote source`() {
        val fixtureUser = AuthFixtures.default()

        every { remoteDataSource.getCurrentUser() } returns AppResult.Success(
            NetworkUserEntity(
                userId = fixtureUser.userId,
                displayName = fixtureUser.displayName,
                email = fixtureUser.email,
                phoneNumber = fixtureUser.phoneNumber,
                photoUrl = fixtureUser.photoUrl,
                isEmailVerified = fixtureUser.isEmailVerified
            )
        )

        val result = repository.getCurrentUser()
        val currentUser = result.getOrNull()

        assertEquals(fixtureUser.displayName, currentUser?.displayName)
        assertEquals(fixtureUser.userId, currentUser?.userId)
    }
}
