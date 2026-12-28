package com.qinglv.health

import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.qinglv.health.data.ThemeMode
import com.qinglv.health.ui.HealthViewModel
import com.qinglv.health.ui.components.AmbientBlurBackground
import com.qinglv.health.ui.components.LocalCharacterGender
import com.qinglv.health.ui.components.PrivacyGate
import com.qinglv.health.ui.screens.OnboardingScreen
import com.qinglv.health.ui.theme.QingLvTheme

@Composable
internal fun QingLvRoot(
    activity: FragmentActivity,
    viewModel: HealthViewModel,
    widgetAction: String?,
    onWidgetActionConsumed: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val useDark = when (uiState.goals.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    // Sync system status & navigation bar icon colors dynamically with Light/Dark theme
    DisposableEffect(useDark) {
        val style = if (useDark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }

    QingLvTheme(
        themeMode = uiState.goals.themeMode,
        hapticsEnabled = uiState.goals.hapticsEnabled
    ) {
      PrivacyGate(activity = activity) {
        if (!uiState.isLoaded) {
            Box(modifier = Modifier.fillMaxSize()) {
                AmbientBlurBackground()
            }
        } else if (!uiState.goals.onboardingDone) {
            OnboardingScreen(
                onComplete = { goals, initialWeightKg ->
                    viewModel.completeOnboarding(goals, initialWeightKg)
                }
            )
        } else {
            CompositionLocalProvider(LocalCharacterGender provides uiState.goals.gender) {
                QingLvMainContent(
                    viewModel = viewModel,
                    widgetAction = widgetAction,
                    onWidgetActionConsumed = onWidgetActionConsumed
                )
            }
        }
      }
    }
}
