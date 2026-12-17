plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
  namespace = "com.icamera.app"
  compileSdk = 35
  defaultConfig { applicationId = "com.icamera.app"; minSdk = 29; targetSdk = 35; versionCode = 1; versionName = "0.1" }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
}
dependencies {
  val x = "1.4.1"
  listOf("core","camera2","lifecycle","view","video").forEach { implementation("androidx.camera:camera-$it:$x") }
  implementation("androidx.activity:activity-ktx:1.9.3")
}
