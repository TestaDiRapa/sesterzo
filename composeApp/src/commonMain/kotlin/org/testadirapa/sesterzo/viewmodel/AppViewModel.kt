package org.testadirapa.sesterzo.viewmodel

import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.testadirapa.sesterzo.AppCtx
import org.testadirapa.sesterzo.BuildKonfig
import org.testadirapa.sesterzo.api.FullSesterzoApi
import org.testadirapa.sesterzo.api.RecoverableSesterzoApi
import org.testadirapa.sesterzo.api.SesterzoApi
import org.testadirapa.sesterzo.config.PlatformContext
import org.testadirapa.sesterzo.exceptions.ResponseStatusException
import org.testadirapa.sesterzo.model.Space
import org.testadirapa.sesterzo.model.toErrorReport
import org.testadirapa.sesterzo.repository.PropertyRepository
import org.testadirapa.sesterzo.screens.main.mobile.Page
import org.testadirapa.sesterzo.security.JwtPayload.Companion.isJwtExpiredOrInvalid
import org.testadirapa.sesterzo.utils.expectStateAs
import org.testadirapa.sesterzo.viewmodel.errors.ErrorState
import org.testadirapa.sesterzo.viewmodel.errors.toErrorState
import org.testadirapa.sesterzo.viewmodel.intents.AppIntent
import org.testadirapa.sesterzo.viewmodel.state.AppState
import org.testadirapa.sesterzo.viewmodel.state.AuthenticateState
import org.testadirapa.sesterzo.viewmodel.state.BackupPrivateKeyState
import org.testadirapa.sesterzo.viewmodel.state.CreateSpaceState
import org.testadirapa.sesterzo.viewmodel.state.MainScreenState
import org.testadirapa.sesterzo.viewmodel.state.RecoverKeyState
import org.testadirapa.sesterzo.viewmodel.state.StartupState
import kotlin.time.Duration.Companion.minutes

class AppViewModel : AbstractViewModel<AppIntent>() {
	override val logger = Logger.withTag("AppViewModel")

	val appState: StateFlow<AppState>
		field: MutableStateFlow<AppState> = MutableStateFlow<AppState>(StartupState)

	val errorState: StateFlow<ErrorState?>
		field: MutableStateFlow<ErrorState?> = MutableStateFlow<ErrorState?>(null)

	val backendUrlState: StateFlow<String>
		field: MutableStateFlow<String> = MutableStateFlow(BuildKonfig.apiUrl)

	private var jwtMonitorJob: Job? = null

	init {
		checkStorageAndMaybeInit()
	}

	override suspend fun processIntent(intent: AppIntent) {
		when (intent) {
			is AppIntent.StartRegistration -> {
				expectStateAs<AuthenticateState>(appState.value) {
					it.startRegistrationProcess(
						backendUrl = intent.backendUrl,
						email = intent.email,
						name = intent.name,
						optIn = intent.logsOptIn
					)
				}
			}
			is AppIntent.StartLogin -> {
				expectStateAs<AuthenticateState>(appState.value) {
					it.startLoginProcess(
						backendUrl = intent.backendUrl,
						email = intent.email
					)
				}
			}
			is AppIntent.CompleteAuthentication -> {
				expectStateAs<AuthenticateState>(appState.value) {
					val [tokens, api] = it.completeProcess(
						token = intent.token,
						storageFacade = PlatformContext.storageFacade()
					)
					AppCtx.propertyRepository.setJwt(tokens.jwt)
					AppCtx.propertyRepository.setRefreshJwt(tokens.refreshJwt)
					updateStateOnKeyState(api)
				}
			}
			AppIntent.ConfirmBackup -> {
				AppCtx.api.user.setBackupConfirmation()
				appState.update { mainScreenOrCreateSpace() }
			}
			is AppIntent.RestoreWithPrivateKey -> {
				expectStateAs<RecoverKeyState>(appState.value) {
					AppCtx.api = it.api.toFullApiWithPrivateKey(
						storage = PlatformContext.storageFacade(),
						cache = PlatformContext.persistentCache(),
						cacheTtl = BuildKonfig.cacheTtl.minutes,
						privateKey = intent.privateKey,
					)
					appState.update { mainScreenOrCreateSpace() }
				}
			}
			is AppIntent.RestoreWithRecoveryKey -> {
				expectStateAs<RecoverKeyState>(appState.value) {
					AppCtx.api = it.api.toFullApiWithRecoveryKey(
						storage = PlatformContext.storageFacade(),
						cache = PlatformContext.persistentCache(),
						cacheTtl = BuildKonfig.cacheTtl.minutes,
						recoveryKey = intent.recoveryKey,
					)
					appState.update { mainScreenOrCreateSpace() }
				}
			}
			is AppIntent.RestoreWithRecoveryKeyIndexes -> {
				expectStateAs<RecoverKeyState>(appState.value) {
					val recoveryKey = it.api.recovery.bip39IndexesToKey(intent.recoveryKeyIndexes)
					AppCtx.api = it.api.toFullApiWithRecoveryKey(
						storage = PlatformContext.storageFacade(),
						cache = PlatformContext.persistentCache(),
						cacheTtl = BuildKonfig.cacheTtl.minutes,
						recoveryKey = recoveryKey,
					)
					appState.update { mainScreenOrCreateSpace() }
				}
			}
			is AppIntent.CreateSpaceIntent -> {
				val space = AppCtx.api.space.createSpace(
					name = intent.name,
					picture = intent.picture,
					fallbackColor = intent.color.rgbColor
				)
				AppCtx.propertyRepository.setDefaultSpace(space.id)
				appState.update { MainScreenState(initialSpace = space, initialPage = Page.Template) }
			}
			is AppIntent.NavigateToSpaceCreationIntent -> {
				appState.update {
					CreateSpaceState(currentSpace = intent.currentSpace)
				}
			}
			is AppIntent.NavigateToMainScreen -> {
				val hasTemplate = spaceHasNonBlankTemplate(intent.space)
				appState.update {
					MainScreenState(
						initialSpace = intent.space,
						initialPage = if (hasTemplate) Page.Budget else Page.Template
					)
				}
			}
		}
	}

	override fun onError(error: Throwable) {
		viewModelScope.launch {
			if (error is ResponseStatusException && error.status == 401) {
				AppCtx.api.authService.invalidateToken()
			}
			errorState.update { error.toErrorState() }
			if (AppCtx.sendErrors) {
				AppCtx.api.errorReport.sendErrorReport(error.toErrorReport())
			}
		}
	}

	fun setBackendUrl(url: String) {
		viewModelScope.launch {
			AppCtx.propertyRepository.setBackendUrl(url)
			backendUrlState.update { url }
		}
	}

	fun dismissError() {
		errorState.update { null }
	}

	fun checkStorageAndMaybeInit() {
		viewModelScope.launch {
			val propertyRepository = PropertyRepository(
				datastore = PlatformContext.storageFacade()
			)
			AppCtx.propertyRepository = propertyRepository
			val jwt = propertyRepository.getJwt()
			val refreshJwt = propertyRepository.getRefreshJwt()
			val backendUrl = propertyRepository.getBackendUrl() ?: BuildKonfig.apiUrl
			backendUrlState.update { backendUrl }
			if (jwt != null &&
					refreshJwt != null &&
					!isJwtExpiredOrInvalid(refreshJwt)
			) {
				val api = SesterzoApi.initializeWithTokens(
					baseUrl = backendUrl,
					jwt = jwt,
					refreshJwt = refreshJwt,
					storage = PlatformContext.storageFacade(),
					cache = PlatformContext.persistentCache(),
					cacheTtl = BuildKonfig.cacheTtl.minutes,
				)
				updateStateOnKeyState(api)
			} else {
				appState.update { AuthenticateState() }
			}

		}
	}

	private fun startMonitoringJwt(api: SesterzoApi) {
		jwtMonitorJob?.cancel()
		jwtMonitorJob = viewModelScope.launch {
			api.authService.jwtState.collect { state ->
				if (state == null) returnToLogin()
			}
		}
	}

	fun returnToLogin() {
		jwtMonitorJob?.cancel()
		jwtMonitorJob = null
		viewModelScope.launch {
			AppCtx.propertyRepository.clear()
			appState.update { AuthenticateState() }
		}
	}

	private suspend fun updateStateOnKeyState(api: SesterzoApi) {
		val currentUser = api.user.getCurrentUser()
		appState.update {
			when (api) {
				is RecoverableSesterzoApi -> RecoverKeyState(api)
				is FullSesterzoApi -> {
					startMonitoringJwt(api)
					AppCtx.api = api
					if (currentUser.hasBackup) {
						mainScreenOrCreateSpace()
					} else {
						BackupPrivateKeyState
					}
				}
				else -> it
			}
		}
	}

	private suspend fun mainScreenOrCreateSpace() : AppState {
		val spaces = AppCtx.api.space.getSpaces()
		return if (spaces.isEmpty()) {
			CreateSpaceState(currentSpace = null)
		} else {
			val initialSpace = AppCtx.propertyRepository.getDefaultSpace()?.let {
				AppCtx.api.space.getSpace(spaceId = it, bypassCache = false)
			} ?: spaces.first()
			val hasTemplate = spaceHasNonBlankTemplate(initialSpace)
			MainScreenState(
				initialSpace = initialSpace,
				initialPage = if (hasTemplate) Page.Budget else Page.Template
			)
		}
	}

	private suspend fun spaceHasNonBlankTemplate(space: Space): Boolean = listOf(
		space.fixedExpensesTemplateId,
		space.incomeSourcesTemplateId,
		space.incomeSourcesTemplateId,
	).any {
		AppCtx.api.budgetElement.getLatestBudgetElementById(
			spaceId = space.id,
			budgetElementId = it
		).version > 0
	}

}