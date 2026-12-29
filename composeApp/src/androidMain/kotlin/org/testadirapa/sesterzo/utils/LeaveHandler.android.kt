package org.testadirapa.sesterzo.utils

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun LeaveHandler(hasUnsavedChanges: Boolean, onBack: () -> Unit) {
	BackHandler(enabled = hasUnsavedChanges, onBack = onBack)
}
