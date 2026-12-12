package com.estatia.realestate.apps.feature.settings

import android.content.Context
import android.content.res.Configuration
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.estatia.realestate.apps.core.architecture.annotations.Ui.UiScreen
import com.estatia.realestate.apps.core.designsystem.component.EstatiaBackground
import com.estatia.realestate.apps.core.designsystem.component.EstatiaText
import com.estatia.realestate.apps.core.designsystem.theme.EstatiaTheme
import com.estatia.realestate.apps.core.ui.DevicePreviews
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@UiScreen
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(
        viewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
            "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
        },
    ),
) {
    val settingsUiState by viewModel.settingsUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    SettingsScreen(
        settingsUiState = settingsUiState,
        onBackClick = onBackClick,
        onLogoutClick = onLogoutClick,
        onLinkGoogleClick = {
            scope.launch {
                try {
                    val idToken = requestGoogleIdToken(context)
                    viewModel.linkGoogleAccount(idToken)
                } catch (error: GetCredentialCancellationException) {
                    // A user cancellation is not an authentication failure.
                } catch (error: GetCredentialException) {
                    viewModel.onGoogleCredentialRequestFailed()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    viewModel.onGoogleCredentialRequestFailed()
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@UiScreen
@Composable
internal fun SettingsScreen(
    settingsUiState: SettingsUiState,
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onLinkGoogleClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val googleAccountLinkUiState =
        (settingsUiState as? SettingsUiState.Success)?.googleAccountLink
            ?: GoogleAccountLinkUiState()

    Scaffold(
        modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    EstatiaText(
                        text = stringResource(R.string.feature_settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            when (settingsUiState) {
                SettingsUiState.Loading -> {
                    EstatiaText(
                        text = stringResource(R.string.feature_settings_loading),
                        modifier = Modifier.padding(16.dp),
                    )
                }

                is SettingsUiState.Success -> {
                    // Content reserved for future non-theme settings.
                }
            }

            SettingsSectionTitle(text = "Support")
            SettingsNavigationRow(
                text = stringResource(R.string.feature_settings_privacy_policy),
                onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) },
            )
            SettingsNavigationRow(
                text = stringResource(R.string.feature_settings_brand_guidelines),
                onClick = { uriHandler.openUri(BRAND_GUIDELINES_URL) },
            )
            SettingsNavigationRow(
                text = stringResource(R.string.feature_settings_feedback),
                onClick = { uriHandler.openUri(FEEDBACK_URL) },
            )

            if (settingsUiState is SettingsUiState.Success) {
                SettingsSectionTitle(text = "Account")
                if (googleAccountLinkUiState.isLinked) {
                    EstatiaText(
                        text = "Google account linked to this Estatia account",
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Button(
                        onClick = onLinkGoogleClick,
                        enabled = !googleAccountLinkUiState.isLinking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        if (googleAccountLinkUiState.isLinking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Link Google account")
                        }
                    }
                }

                googleAccountLinkUiState.message?.let { message ->
                    Text(
                        text = message,
                        color = if (googleAccountLinkUiState.isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                }
            }

            SettingsNavigationRow(
                text = stringResource(R.string.feature_settings_logout),
                onClick = onLogoutClick,
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * Obtains a Google ID token for linking. The token remains in memory only and is
 * immediately passed to Firebase Auth's link-with-credential operation.
 */
private suspend fun requestGoogleIdToken(context: Context): String {
    val clientIdResource = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName,
    )
    check(clientIdResource != 0) {
        "Firebase configuration does not contain the default Google web client ID."
    }

    val option = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(context.getString(clientIdResource))
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()
    val credential = CredentialManager.create(context)
        .getCredential(context, request)
        .credential

    val googleCredential = credential as? CustomCredential
        ?: error("Google did not return a supported ID token credential.")
    check(
        googleCredential.type ==
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
    ) {
        "Google did not return a supported ID token credential."
    }

    return GoogleIdTokenCredential.createFrom(googleCredential.data).idToken
}

@UiScreen
@Composable
private fun SettingsSectionTitle(text: String) {
    EstatiaText(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        fontWeight = FontWeight.Bold,
    )
}

@UiScreen
@Composable
private fun SettingsNavigationRow(
    text: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EstatiaText(text = text, modifier = Modifier.weight(1f), fontSize = 16.sp)
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Preview(
    name = "Light Mode",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    widthDp = 400,
)
@DevicePreviews
@UiScreen
@Composable
fun SettingsScreenLightPreview() {
    EstatiaTheme {
        EstatiaBackground {
            SettingsScreen(
                settingsUiState = SettingsUiState.Success(UserEditableSettings()),
                onBackClick = {},
                onLogoutClick = {},
            )
        }
    }
}

@Preview(
    name = "Dark Mode",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    widthDp = 400,
)
@DevicePreviews
@UiScreen
@Composable
fun SettingsScreenDarkPreview() {
    EstatiaTheme {
        EstatiaBackground {
            SettingsScreen(
                settingsUiState = SettingsUiState.Success(UserEditableSettings()),
                onBackClick = {},
                onLogoutClick = {},
            )
        }
    }
}

private const val PRIVACY_POLICY_URL = "https://www.estatia.com/privacy"
private const val BRAND_GUIDELINES_URL = "https://www.estatia.com/brand"
private const val FEEDBACK_URL = "https://github.com/estatia/realestate-android/issues"
