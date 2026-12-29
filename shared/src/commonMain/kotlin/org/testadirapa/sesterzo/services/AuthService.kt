package org.testadirapa.sesterzo.services

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.testadirapa.sesterzo.api.AuthApi
import org.testadirapa.sesterzo.repository.PropertyRepository
import org.testadirapa.sesterzo.security.JwtPayload.Companion.isJwtExpiredOrInvalid
import kotlin.time.Duration.Companion.seconds

class AuthService(
	private val authApi: AuthApi,
	private val propertyRepository: PropertyRepository,
	initialJwt: String,
	initialRefresh: String
) {

	data class JwtState(val accessToken: String?, val refreshToken: String)
	class MissingJwtStateException : Exception()

	private val jwtMutex = Mutex()
	private val expirationPadding = 30.seconds

	val jwtState: StateFlow<JwtState?>
		field: MutableStateFlow<JwtState?> = MutableStateFlow(
			JwtState(accessToken = initialJwt, refreshToken = initialRefresh)
		)

	private suspend fun maybeRefreshTokenAndUpdateState() {
		jwtMutex.withLock {
			val (accessToken, refreshToken) = jwtState.value
				?: throw MissingJwtStateException()
			when {
				isJwtExpiredOrInvalid(jwt = refreshToken, refreshPadding = expirationPadding) -> {
					propertyRepository.resetJwt()
					propertyRepository.resetRefreshJwt()
					jwtState.value = null
				}
				accessToken == null || isJwtExpiredOrInvalid(jwt = accessToken, refreshPadding = expirationPadding) -> {
					val newStateResponse = authApi.refresh(refreshToken = refreshToken)
					if (newStateResponse.isSuccess) {
						val newState = newStateResponse.bodyOrThrow()
						propertyRepository.setJwt(newState.jwt)
						jwtState.value = JwtState(accessToken = newState.jwt, refreshToken = refreshToken)
					} else {
						propertyRepository.resetJwt()
						propertyRepository.resetRefreshJwt()
						jwtState.value = null
					}
				}
			}
		}
	}

	suspend fun getJwtOrNull(): String? {
		maybeRefreshTokenAndUpdateState()
		return jwtState.value?.accessToken
	}

	suspend fun getJwt(): String = getJwtOrNull() ?: throw MissingJwtStateException()

	suspend fun invalidateToken() {
		jwtMutex.withLock {
			jwtState.value?.let {
				propertyRepository.resetJwt()
				jwtState.value = JwtState(accessToken = null, refreshToken = it.refreshToken)
			}
		}
	}

}