package dev.mobileide

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import dev.mobileide.navigation.MobileIdeNavHost
import kotlinx.coroutines.launch

/**
 * App shell: one Scaffold owns the Android system insets and the snackbar host.
 *
 * There is no bottom navigation. Home is the single entry point; a project
 * opens straight into the workspace, where tools live in panels instead of
 * separate pages and tabs.
 */
@Composable
fun MobileIdeApp() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = remember(coroutineScope, snackbarHostState) {
        { message ->
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        MobileIdeNavHost(
            navController = navController,
            onShowMessage = showMessage,
            modifier = Modifier.padding(innerPadding)
        )
    }
}
