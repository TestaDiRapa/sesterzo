package org.testadirapa.sesterzo.viewmodel.state

import kotlinx.coroutines.flow.MutableStateFlow
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.BuildKonfig
import org.testadirapa.sesterzo.api.SesterzoApi
import org.testadirapa.sesterzo.api.processes.Process
import org.testadirapa.sesterzo.config.PlatformContext
import org.testadirapa.sesterzo.handlers.MutableStateFlowCaptchaProgressHandler
import org.testadirapa.sesterzo.model.dto.AuthResponse
import org.testadirapa.sesterzo.storage.StorageFacade
import kotlin.time.Duration.Companion.minutes

class AuthenticateState : AppState {

	private lateinit var process: Process
	val captchaStateFlow = MutableStateFlow<MutableStateFlowCaptchaProgressHandler.CaptchaProgress>(
		MutableStateFlowCaptchaProgressHandler.CaptchaProgress.Uninitialized
	)

	suspend fun startRegistrationProcess(
		backendUrl: String,
		email: String,
		name: String,
		optIn: Boolean
	) {
		process = SesterzoApi.initializeRegistrationProcess(
			baseUrl = backendUrl,
			email = email,
			name = name,
			optIn = optIn,
			captchaHandler = MutableStateFlowCaptchaProgressHandler(captchaStateFlow)
		)
	}

	suspend fun startLoginProcess(backendUrl: String, email: String) {
		process = SesterzoApi.initializeLoginProcess(
			baseUrl = backendUrl,
			email = email,
			captchaHandler = MutableStateFlowCaptchaProgressHandler(captchaStateFlow)
		)
	}

	suspend fun completeProcess(token: String, storageFacade: StorageFacade): Pair<AuthResponse, SesterzoApi> =
		process.complete(
			token = token,
			storage = storageFacade,
			cache = PlatformContext.persistentCache(),
			cacheTtl = BuildKonfig.cacheTtl.minutes,
		)
}
