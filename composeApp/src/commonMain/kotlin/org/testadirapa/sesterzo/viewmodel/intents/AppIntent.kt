package org.testadirapa.sesterzo.viewmodel.intents

import org.testadirapa.sesterzo.model.Base64String
import org.testadirapa.sesterzo.model.Bip39RecoveryKey
import org.testadirapa.sesterzo.model.Space
import org.testadirapa.sesterzo.styles.colors.SpaceColor

sealed interface AppIntent : Intent {
	data class StartRegistration(
		val backendUrl: String,
		val email: String,
		val name: String,
		val logsOptIn: Boolean
	) : AppIntent
	data class StartLogin(val backendUrl: String, val email: String) : AppIntent
	data class CompleteAuthentication(val token: String) : AppIntent
	data object ConfirmBackup : AppIntent
	data class RestoreWithPrivateKey(val privateKey: Base64String) : AppIntent
	data class RestoreWithRecoveryKey(val recoveryKey: Bip39RecoveryKey) : AppIntent
	data class RestoreWithRecoveryKeyIndexes(val recoveryKeyIndexes: List<Int>) : AppIntent
	class CreateSpaceIntent(val name: String, val picture: ByteArray?, val color: SpaceColor) : AppIntent
	data class NavigateToSpaceCreationIntent(val currentSpace: Space) : AppIntent
	data class NavigateToMainScreen(val space: Space) : AppIntent
}