plugins {
    alias(libs.plugins.estatia.android.feature)
}

android {
    namespace = "com.estatia.realestate.apps.feature.settings"
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(projects.core.analytics)

    // Credential Manager obtains a Google ID token; Firebase Auth links it
    // to the current account in CoreNetwork.
    implementation(libs.androidx.credential.manager)
    implementation(libs.google.id)
}
