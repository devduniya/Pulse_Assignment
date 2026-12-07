package com.pulse.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulse.app.presentation.PulseViewModel
import com.pulse.app.presentation.Screen
import com.pulse.app.ui.components.ApiLogDialog
import com.pulse.app.ui.components.ApiToastHost
import com.pulse.app.ui.components.AppHeader
import com.pulse.app.ui.components.ErrorBanner
import com.pulse.app.ui.screens.HomeScreen
import com.pulse.app.ui.screens.InCallScreen
import com.pulse.app.ui.screens.LoginScreen
import com.pulse.app.ui.theme.PulseColors

@Composable
fun PulseApp(vm: PulseViewModel = viewModel(factory = PulseViewModel.Factory)) {
    val state by vm.state.collectAsState()

    val errorText = remember { mutableStateOf("") }
    state.error?.let { errorText.value = it }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PulseColors.Ink)
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            AppHeader(busy = state.busy, logCount = state.log.size, onOpenLog = { vm.setLogVisible(true) })

            AnimatedVisibility(
                visible = state.error != null,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(text = errorText.value, onDismiss = vm::dismissError)
                }
            }

            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    (fadeIn(tween(320)) + slideInHorizontally(tween(320)) { it / 8 }) togetherWith fadeOut(tween(160))
                },
                label = "screen",
                modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            ) { screen ->
                when (screen) {
                    Screen.Login -> LoginScreen(state, vm)
                    Screen.Home -> HomeScreen(state, vm)
                    Screen.InCall -> InCallScreen(state, vm)
                }
            }
        }

        ApiToastHost(
            message = state.toast,
            onDismiss = vm::dismissToast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }

    if (state.showLog) {
        ApiLogDialog(
            log = state.log,
            onDismiss = { vm.setLogVisible(false) },
        )
    }
}
