// The home-screen widget: what needs doing, and a shortcut to the grocery list.
plugins {
    id("choreme.android.feature")
    id("choreme.android.compose.tests")
}

android {
    namespace = "com.choreme.feature.widget"
}

dependencies {
    implementation(projects.core.push)
    // "Done" right from the widget, with the same rules as the app.
    implementation(projects.core.chores)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.startup)
    implementation(libs.androidx.lifecycle.process)
    // Checks what the widget shows at each size, on the plain JVM (Robolectric).
    testImplementation(libs.androidx.glance.appwidget.testing)
}
