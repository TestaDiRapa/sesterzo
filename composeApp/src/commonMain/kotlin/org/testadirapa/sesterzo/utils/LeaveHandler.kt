package org.testadirapa.sesterzo.utils

import androidx.compose.runtime.Composable

/**
 * Handles the ways to leave a screen that are outside the app: the system back on Android, and closing or reloading
 * the page on the web, where only the browser can ask for a confirmation.
 */
@Composable
expect fun LeaveHandler(hasUnsavedChanges: Boolean, onBack: () -> Unit)
