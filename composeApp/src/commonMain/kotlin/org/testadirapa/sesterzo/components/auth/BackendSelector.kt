package org.testadirapa.sesterzo.components.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.testadirapa.sesterzo.BuildKonfig
import org.testadirapa.sesterzo.components.input.FormButton
import org.testadirapa.sesterzo.styles.colors.components.outlinedTextFieldColors
import sesterzo.composeapp.generated.resources.Res
import sesterzo.composeapp.generated.resources.change_backend_modal_confirm_choice
import sesterzo.composeapp.generated.resources.change_backend_modal_custom_deployment
import sesterzo.composeapp.generated.resources.change_backend_modal_invalid_address
import sesterzo.composeapp.generated.resources.change_backend_modal_placeholder
import sesterzo.composeapp.generated.resources.change_backend_modal_server_address
import sesterzo.composeapp.generated.resources.change_backend_modal_subtitle
import sesterzo.composeapp.generated.resources.change_backend_modal_title
import sesterzo.composeapp.generated.resources.change_current_backend
import sesterzo.composeapp.generated.resources.current_backend

private fun String.formatBackendUrl() =
	removePrefix("https://")
		.removePrefix("http://")
		.removeSuffix("/api")

private val schemeRegex = Regex("^https?://", RegexOption.IGNORE_CASE)

private fun String.formatUrlForStorage(): String {
	val url = removeSuffix("/")
	return when {
		schemeRegex.containsMatchIn(url) -> url
		'/' in url -> "https://$url"
		else -> "https://$url/api"
	}
}

private val serverRegex = Regex(
	"^(https?://)?(localhost|[a-z0-9-]+(\\.[a-z0-9-]+)+)(:\\d{1,5})?(/[a-z0-9._~%-]+)*/?$",
	RegexOption.IGNORE_CASE,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackendSelector(
	currentBackend: String,
	onBackendUrlSet: (url: String) -> Unit,
	modifier: Modifier = Modifier,
) {
	var showDialog by remember { mutableStateOf(false) }
	val sheetState = rememberBottomSheetState(
		initialValue = SheetValue.Hidden,
		enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
	)
	Row(
		modifier = modifier
			.fillMaxWidth()
			.clickable(role = Role.Button, onClick = { showDialog = true })
			.heightIn(min = 48.dp)
			.padding(horizontal = 24.dp),
		horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = stringResource(Res.string.current_backend),
			style = MaterialTheme.typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
		)
		Text(
			text = currentBackend.formatBackendUrl(),
			style = MaterialTheme.typography.bodyMedium,
			fontWeight = FontWeight.SemiBold,
			color = colorScheme.onBackground,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.weight(1f, fill = false),
		)
		Text(
			text = stringResource(Res.string.change_current_backend),
			style = MaterialTheme.typography.bodyMedium,
			fontWeight = FontWeight.Bold,
			color = colorScheme.onPrimaryContainer,
			modifier = Modifier.padding(start = 6.dp),
		)
	}
	if (showDialog) {
		ModalBottomSheet(
			onDismissRequest = { showDialog = false },
			sheetState = sheetState,
			containerColor = colorScheme.surface,
			dragHandle = { BottomSheetDefaults.DragHandle() },
			shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
		) {
			ChooseServerModal(
				currentServer = currentBackend,
				onConfirm = { url -> onBackendUrlSet(url) },
				onDismiss = { showDialog = false },
			)
		}
	}
}

@Composable
private fun ChooseServerModal(
	currentServer: String,
	onConfirm: (server: String) -> Unit,
	onDismiss: () -> Unit,
) {
	var useOwnServer by remember { mutableStateOf(currentServer != BuildKonfig.apiUrl) }
	var address by remember {
		mutableStateOf(currentServer.takeIf { it != BuildKonfig.apiUrl }.orEmpty())
	}
	val isAddressValid = serverRegex.matches(address)
	val showError = address.isNotBlank() && !isAddressValid
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.verticalScroll(rememberScrollState())
			.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
			Text(
				text = stringResource(Res.string.change_backend_modal_title),
				style = MaterialTheme.typography.labelSmall,
				color = colorScheme.onSurfaceVariant,
			)
			Text(
				text = stringResource(Res.string.change_backend_modal_subtitle),
				fontSize = 17.sp,
				lineHeight = 22.sp,
				fontWeight = FontWeight.SemiBold,
				color = colorScheme.onSurface,
			)
		}

		Column(
			modifier = Modifier.selectableGroup(),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			ServerOption(
				title = BuildKonfig.apiUrl.formatBackendUrl(),
				selected = !useOwnServer,
				onClick = { useOwnServer = false },
			)
			ServerOption(
				title = stringResource(Res.string.change_backend_modal_custom_deployment),
				selected = useOwnServer,
				onClick = { useOwnServer = true },
			)
		}

		if (useOwnServer) {
			Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(
					text = stringResource(Res.string.change_backend_modal_server_address),
					style = MaterialTheme.typography.titleMedium,
					color = colorScheme.onSurfaceVariant,
				)
				OutlinedTextField(
					value = address,
					onValueChange = { address = it },
					placeholder = { Text(stringResource(Res.string.change_backend_modal_placeholder)) },
					isError = showError,
					supportingText = if (showError) {
						{ Text(stringResource(Res.string.change_backend_modal_invalid_address), color = colorScheme.error) }
					} else null,
					singleLine = true,
					keyboardOptions = KeyboardOptions(
						keyboardType = KeyboardType.Uri,
						imeAction = ImeAction.Done,
					),
					modifier = Modifier.fillMaxWidth(),
					shape = RoundedCornerShape(8.dp),
					colors = outlinedTextFieldColors(),
				)
			}
		}

		FormButton(
			onClick = {
				onConfirm(if (useOwnServer) address.formatUrlForStorage() else BuildKonfig.apiUrl)
				onDismiss()
			},
			text = stringResource(Res.string.change_backend_modal_confirm_choice),
			enabled = !useOwnServer || isAddressValid,
		)
	}
}

@Composable
private fun ServerOption(
	title: String,
	selected: Boolean,
	onClick: () -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(12.dp))
			.background(if (selected) colorScheme.surfaceVariant else Color.Transparent)
			.selectable(
				selected = selected,
				role = Role.RadioButton,
				onClick = onClick,
			)
			.heightIn(min = 60.dp)
			.padding(horizontal = 12.dp, vertical = 6.dp),
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		RadioButton(selected = selected, onClick = null)
		Column {
			Text(
				text = title,
				fontSize = 14.5.sp,
				lineHeight = 22.sp,
				fontWeight = FontWeight.SemiBold,
				color = colorScheme.onSurface,
			)
		}
	}
}