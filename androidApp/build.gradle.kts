import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

val localProps = Properties().apply {
	val localPropsFile = rootProject.file("local.properties")
	if (localPropsFile.exists()) {
		localPropsFile.inputStream().use { load(it) }
	}
}

// Signing credentials come from local.properties (which is gitignored) and fall back to
// environment variables so CI and the Docker build can inject them.
fun signingProp(key: String, env: String): String? =
	localProps.getProperty(key) ?: System.getenv(env)

// The release workflow passes the release tag as -PreleaseVersion; other builds use the default.
val releaseVersion = providers.gradleProperty("releaseVersion").getOrElse("1.0.0").removePrefix("v")

// 1.2.3 -> 10203. Minor and patch are capped at 99 so that a newer version always gets a higher code.
val releaseVersionCode = Regex("""(\d+)\.(\d{1,2})\.(\d{1,2})(-.+)?""").matchEntire(releaseVersion)
	?.destructured
	?.let { (major, minor, patch) -> major.toInt() * 10_000 + minor.toInt() * 100 + patch.toInt() }
	?: error("Invalid version '$releaseVersion': expected major.minor.patch, with minor and patch up to 99")

plugins {
	alias(libs.plugins.androidApplication)
	alias(libs.plugins.composeMultiplatform)
	alias(libs.plugins.composeCompiler)
}

dependencies {
	implementation(projects.composeApp)
	implementation(projects.shared)
	implementation(libs.compose.uiToolingPreview)
	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.core.splashscreen)
	implementation(libs.androidx.fragment)
}

android {
	namespace = "org.testadirapa.sesterzo.android"
	compileSdk {
		version = release(libs.versions.android.compileSdk.get().toInt()) {
			minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
		}
	}

	defaultConfig {
		applicationId = "org.testadirapa.sesterzo"
		minSdk = libs.versions.android.minSdk.get().toInt()
		targetSdk = libs.versions.android.targetSdk.get().toInt()
		versionCode = releaseVersionCode
		versionName = releaseVersion
	}
	packaging {
		resources {
			excludes += "/META-INF/{AL2.0,LGPL2.1}"
			// BouncyCastle's legacy Picnic tables are ~1.1 MB of lookup data for a
			// post-quantum signature scheme nothing in this app uses.
			excludes += "/org/bouncycastle/pqc/legacy/picnic/**"
		}
	}
	signingConfigs {
		create("release") {
			signingProp("release.keystore.path", "RELEASE_KEYSTORE_PATH")?.let { path ->
				storeFile = rootProject.file(path)
				storePassword = signingProp("release.keystore.password", "RELEASE_KEYSTORE_PASSWORD")
				keyAlias = signingProp("release.key.alias", "RELEASE_KEY_ALIAS")
				keyPassword = signingProp("release.key.password", "RELEASE_KEY_PASSWORD")
			}
		}
	}
	buildTypes {
		getByName("release") {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(
				getDefaultProguardFile("proguard-android-optimize.txt"),
				"proguard-rules.pro",
			)
			// Sign only when the keystore is configured; without it the build still
			// produces the (uninstallable) unsigned APK instead of failing outright.
			// findByName, not getByName: F-Droid's builder strips the signingConfigs
			// block entirely, and this must stay valid when the config is absent.
			signingConfig = signingConfigs.findByName("release")?.takeIf { it.storeFile != null }
		}
	}
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_11
		targetCompatibility = JavaVersion.VERSION_11
	}
	dependenciesInfo {
		includeInApk = false
		includeInBundle = false
	}
}

kotlin {
	compilerOptions {
		jvmTarget = JvmTarget.JVM_11
	}
}
