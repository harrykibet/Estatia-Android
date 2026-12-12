package com.estatia.realestate.apps.core.model.auth

import com.estatia.realestate.apps.core.architecture.annotations.Data.DomainModel

@DomainModel
data class AuthUserDomainModel(
    val userId: String,
    val displayName: String?,
    val email: String?,
    val phoneNumber: String?,
    val photoUrl: String?,
    val isEmailVerified: Boolean,
    /** Firebase provider IDs linked to this UID (for example, password or google.com). */
    val providerIds: Set<String> = emptySet()
)
