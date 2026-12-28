package com.qinglv.health

import androidx.compose.runtime.Composable
import com.qinglv.health.ui.components.AchievementCelebrationDialog
import com.qinglv.health.ui.components.AchievementEvent
import com.qinglv.health.ui.components.PrivacySettingsDialog
import com.qinglv.health.ui.components.WaterDrinkCelebrationDialog
import com.qinglv.health.ui.components.WaterDrinkEvent

@Composable
internal fun QingLvFeedbackDialogs(
    waterCelebration: WaterDrinkEvent?,
    onDismissWater: (WaterDrinkEvent) -> Unit,
    achievement: AchievementEvent?,
    onDismissAchievement: () -> Unit,
    showPrivacySettings: Boolean,
    onDismissPrivacySettings: () -> Unit
) {
    waterCelebration?.let { event ->
        WaterDrinkCelebrationDialog(event = event, onDismiss = { onDismissWater(event) })
    }
    if (waterCelebration == null) {
        achievement?.let { event ->
            AchievementCelebrationDialog(event = event, onDismiss = onDismissAchievement)
        }
    }
    if (showPrivacySettings) {
        PrivacySettingsDialog(onDismiss = onDismissPrivacySettings)
    }
}
