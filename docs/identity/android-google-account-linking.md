# Android Google account linking

## Existing Google sign-in

The login screen already uses Android Credential Manager to obtain a Google ID token. The app passes that token to Firebase Authentication with `GoogleAuthProvider.getCredential` and `signInWithCredential`. Firebase establishes the authenticated account and supplies the Firebase UID used by existing Estatia records.

## Linking Google to an existing account

The Settings screen now exposes an explicit **Link Google account** action when the current Firebase user does not have the `google.com` provider linked.

1. Credential Manager displays the Google account chooser. The client obtains a fresh Google ID token for the selected account.
2. The token is held in memory and passed to `IAuthRepository.linkGoogleAccount`.
3. The Firebase remote data source requires an existing `FirebaseAuth.currentUser` and calls that user's `linkWithCredential` operation.
4. The adapter checks that the returned Firebase UID is unchanged and that `google.com` appears in the linked provider list.
5. The client updates its provider state from the returned Firebase user.

The linking path must not call `signInWithCredential`: that operation signs into a user and could replace the currently active Estatia identity. The linking path does not merge accounts based on matching email strings.

## Account collision and recovery

If Firebase reports that the Google credential is already attached to another Firebase UID, Estatia displays a generic conflict message. The user must authenticate to the existing account and explicitly link providers there. Do not automatically merge records, property ownership, payments, or social relationships by email.

This PR adds the Settings flow for linking Google to the current Firebase user. It does not implement a general cross-account merge or recovery workflow.

## Token handling and backend requests

The Google ID token obtained from Credential Manager is an input to Firebase Authentication; it is not an Estatia API bearer credential. Protected Estatia API requests must obtain a Firebase Authentication ID token from the current Firebase user and send it as:

    Authorization: Bearer <Firebase Authentication ID token>

Do not persist Google ID tokens or Firebase ID tokens in app preferences, local files, logs, URLs, or analytics. Let Firebase Authentication refresh its session tokens.

## Environment configuration

Credential Manager reads the generated `default_web_client_id` application resource, which comes from the flavor's Google Services configuration. The actual `google-services.json` is materialized from the existing CI secrets and is intentionally not committed.

Before cross-client account tests, verify that the Android Demo/Prod `google-services.json`, iOS `GoogleService-Info.plist`, web Firebase configuration, and backend project all target the same Firebase project for the selected environment.
