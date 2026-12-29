package org.testadirapa.sesterzo.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.browser.window
import org.w3c.dom.events.Event

@Composable
actual fun LeaveHandler(hasUnsavedChanges: Boolean, onBack: () -> Unit) {
	DisposableEffect(hasUnsavedChanges) {
		val listener: (Event) -> Unit = { it.preventDefault() }
		if (hasUnsavedChanges) {
			window.addEventListener("beforeunload", listener)
		}
		onDispose { window.removeEventListener("beforeunload", listener) }
	}
}
