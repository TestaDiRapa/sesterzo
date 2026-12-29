package org.testadirapa.sesterzo.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.StateFlow
import org.testadirapa.sesterzo.components.auth.BackendSelector
import org.testadirapa.sesterzo.components.legal.LegalFooter
import org.testadirapa.sesterzo.components.ui.OrDivider
import org.testadirapa.sesterzo.handlers.MutableStateFlowCaptchaProgressHandler
import org.testadirapa.sesterzo.screens.login.LoginScreen
import org.testadirapa.sesterzo.screens.register.RegistrationScreen
import org.testadirapa.sesterzo.utils.canSwitchDeployment

enum class AuthVariant { Login, Register}

@Composable
fun AuthScreen(
	isLoading: Boolean,
	isMobile: Boolean,
	currentBackend: String,
	onStartRegistration: (email: String, name: String, logsOptIn: Boolean) -> Unit,
	onStartLogin: (email: String) -> Unit,
	onBackendUrlSet: (url: String) -> Unit,
	onCompleteAuth: (ott: String) -> Unit,
	captchaProgressState: StateFlow<MutableStateFlowCaptchaProgressHandler.CaptchaProgress>
) {
	if (isMobile) {
		MobileAuthScreen(
			isLoading = isLoading,
			currentBackend = currentBackend,
			onStartRegistration = onStartRegistration,
			onStartLogin = onStartLogin,
			onCompleteAuth = onCompleteAuth,
			onBackendUrlSet = onBackendUrlSet,
			captchaProgressState = captchaProgressState
		)
	} else {
		Row {
			Column(
				modifier = Modifier.weight(1f).fillMaxSize(),
			) {
				PresentationScreen()
			}
			Scaffold(
				modifier = Modifier.weight(1f),
			) {
				MobileAuthScreen(
					isLoading = isLoading,
					currentBackend = currentBackend,
					onStartRegistration = onStartRegistration,
					onStartLogin = onStartLogin,
					onCompleteAuth = onCompleteAuth,
					onBackendUrlSet = onBackendUrlSet,
					captchaProgressState = captchaProgressState
				)
			}
		}
	}
}

@Composable
fun MobileAuthScreen(
	isLoading: Boolean,
	currentBackend: String,
	onStartRegistration: (email: String, name: String, logsOptIn: Boolean) -> Unit,
	onStartLogin: (email: String) -> Unit,
	onBackendUrlSet: (url: String) -> Unit,
	onCompleteAuth: (ott: String) -> Unit,
	captchaProgressState: StateFlow<MutableStateFlowCaptchaProgressHandler.CaptchaProgress>
) {
	var variant by remember { mutableStateOf(AuthVariant.Login) }
	Column(modifier = Modifier.fillMaxSize()) {
		Box(modifier = Modifier.weight(1f)) {
			when (variant) {
				AuthVariant.Login -> LoginScreen(
					isLoading = isLoading,
					onStartLogin = onStartLogin,
					onCompleteLogin = onCompleteAuth,
					captchaProgressState = captchaProgressState,
					switchToRegister = { variant = AuthVariant.Register }
				)
				AuthVariant.Register -> RegistrationScreen(
					isLoading = isLoading,
					onStartRegistration = onStartRegistration,
					onCompleteRegistration = onCompleteAuth,
					captchaProgressState = captchaProgressState,
					switchToLogin = { variant = AuthVariant.Login }
				)
			}
		}
		if (canSwitchDeployment()) {
			BackendSelector(
				currentBackend = currentBackend,
				onBackendUrlSet = onBackendUrlSet
			)
		}
		LegalFooter()
	}
}

@Composable
fun SwitchAuthButton(
	onClick: () -> Unit,
	text: String,
) {
	OrDivider()
	Button(
		onClick = onClick,
		modifier = Modifier.fillMaxWidth().height(48.dp),
		shape = RoundedCornerShape(8.dp),
		colors = ButtonColors(
			containerColor = colorScheme.primary,
			contentColor = colorScheme.onPrimary,
			disabledContainerColor = colorScheme.surfaceContainerHigh,
			disabledContentColor = colorScheme.onTertiary,
		)
	) {
		Text(text)
	}
}