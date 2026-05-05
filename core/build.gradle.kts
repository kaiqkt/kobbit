dependencies {
    implementation(libs.coroutines.core)
    implementation(libs.ulid)
    implementation(libs.slf4j.api)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
}
